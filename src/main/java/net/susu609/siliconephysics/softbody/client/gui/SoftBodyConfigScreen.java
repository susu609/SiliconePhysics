package net.susu609.siliconephysics.softbody.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.susu609.siliconephysics.softbody.client.render.PlayerSoftBodyPreview;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.Entity;
import net.susu609.siliconephysics.softbody.client.camera.ConfigOrbitCamera;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.Util;
import net.susu609.siliconephysics.character.*;
import net.susu609.siliconephysics.softbody.client.skin.CharacterSkinCache;
import javax.imageio.ImageIO;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Option;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Tab;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfigManager;
import java.io.IOException;
import java.util.*;

/** Non-pausing, staged configuration screen using vanilla widgets. */
public final class SoftBodyConfigScreen extends Screen {
    private final Screen parent;
    private SoftBodyConfig draft=SoftBodyConfigManager.saved();
    private CharacterProfile draftProfile=SoftBodyConfigManager.selectedProfile();
    private Tab tab=Tab.CHARACTER;
    private int navPage;
    private String profileTarget,profileName="",deleteConfirm,searchText="",skinFilter="";
    private record Thumb(int x,int y,int[] pixels){}
    private final List<Thumb> thumbnails=new ArrayList<>();
    private final Map<SkinProfile,int[]> thumbnailCache=new HashMap<>();
    private int page;
    private int pageSize=1;
    private int rows;
    private int left,top,navWidth,settingsX,settingsWidth,panelHeight,navHeight;
    private int previewDelay;
    private CameraType originalCamera;
    private boolean cameraCaptured;
    private ConfigOrbitCamera orbit;
    private Entity orbitEntity;
    private Object orbitLevel;
    private long lastOrbitFrame;
    private boolean orbitDragging,orbitMoved;
    private double dragStartX,dragStartY,lastClickX,lastClickY;
    private long lastClick;
    private Button apply,revert;
    private final Map<Option,Slider> sliders=new EnumMap<>(Option.class);
    private String status="";
    private static final int ROW=24;
    private record Planned(Tab tab,String name){}
    private static final List<Planned> PLANNED=List.of(
        new Planned(Tab.GENERAL,"Other entities"),
        new Planned(Tab.GEOMETRY,"Adaptive lattice (always on)"),
        new Planned(Tab.GEOMETRY,"Recalculate normals (always on)"),
        new Planned(Tab.MOTION,"Landing impulse"),
        new Planned(Tab.COLLISION,"World collision"),
        new Planned(Tab.COLLISION,"Armor resistance"),
        new Planned(Tab.COLLISION,"Maximum deformation"),
        new Planned(Tab.PERFORMANCE,"Automatic LOD")
    );
    public SoftBodyConfigScreen(Screen parent){
        super(Component.literal("Silicone Physics"));
        this.parent=parent;
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override protected void init(){
        if(!cameraCaptured&&minecraft!=null&&minecraft.player!=null&&minecraft.level!=null
            &&minecraft.getCameraEntity()==minecraft.player&&!minecraft.player.isSpectator()){
            originalCamera=minecraft.options.getCameraType();cameraCaptured=true;
            orbitEntity=minecraft.player;orbitLevel=minecraft.level;
            orbit=new ConfigOrbitCamera(minecraft.player.getYRot());
            lastOrbitFrame=System.nanoTime();
            // Keep the real player render enabled while the mixin controls the camera.
            minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        orbitDragging=false;lastClick=0;
        rebuild();
    }
    @Override public void tick(){
        super.tick();
        if(cameraCaptured&&!orbitAvailable())releaseCamera();
        if(previewDelay>0&&--previewDelay==0)try{
            SoftBodyConfigManager.preview(draftProfile,draft);
            status=dirty()?"Live / unsaved":"Saved";
        }catch(RuntimeException ex){
            SoftBodyConfigManager.clearPreview();status="Invalid preview";
        }
    }
    private boolean orbitAvailable(){
        return cameraCaptured&&orbit!=null&&minecraft!=null&&minecraft.screen==this
            &&minecraft.level==orbitLevel&&minecraft.player==orbitEntity
            &&minecraft.getCameraEntity()==orbitEntity&&!minecraft.player.isSpectator();
    }
    /** Called only by CameraMixin. Frame-time smoothing is render-rate independent. */
    public ConfigOrbitCamera.View orbitView(Entity entity){
        if(!orbitAvailable()||entity!=orbitEntity)return null;
        long now=System.nanoTime();
        double seconds=Math.max(0,(now-lastOrbitFrame)*1e-9);
        lastOrbitFrame=now;
        return orbit.advance(seconds);
    }
    private void releaseCamera(){
        orbitDragging=false;lastClick=0;orbit=null;orbitEntity=null;orbitLevel=null;
        if(cameraCaptured&&minecraft!=null)minecraft.options.setCameraType(originalCamera);
        cameraCaptured=false;
    }
    private boolean center(double x,double y){
        return x>=left+navWidth&&x<settingsX-4&&y>=0&&y<height;
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button==0&&orbitAvailable()&&center(x,y)){
            orbitDragging=true;orbitMoved=false;dragStartX=x;dragStartY=y;
            setFocused(null);return true;
        }
        lastClick=0;
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){
        if(button==0&&orbitDragging){
            if(orbitAvailable()){
                if(Math.hypot(x-dragStartX,y-dragStartY)>3)orbitMoved=true;
                orbit.drag(dx,dy);
            }
            return true;
        }
        return super.mouseDragged(x,y,button,dx,dy);
    }
    @Override public boolean mouseReleased(double x,double y,int button){
        if(button==0&&orbitDragging){
            orbitDragging=false;
            long now=System.nanoTime();
            if(orbitAvailable()&&!orbitMoved&&center(x,y)){
                if(lastClick!=0&&now-lastClick<=300_000_000L&&Math.hypot(x-lastClickX,y-lastClickY)<=5){
                    orbit.reset();lastClick=0;
                }else{lastClick=now;lastClickX=x;lastClickY=y;}
            }else lastClick=0;
            return true;
        }
        return super.mouseReleased(x,y,button);
    }
    private void rebuild(){
        clearWidgets();sliders.clear();thumbnails.clear();
        left=4;top=4;
        SidePanelLayout layout=SidePanelLayout.of(width,height,Tab.values().length);
        navWidth=layout.leftWidth();settingsWidth=layout.rightWidth()-8;
        settingsX=layout.rightX()+4;panelHeight=layout.panelHeight();
        int navRow=layout.navRow();navHeight=layout.navHeight();
        Tab[] tabs=Tab.values();
        int navPages=(tabs.length+layout.navVisible()-1)/layout.navVisible();
        navPage=Math.min(navPage,navPages-1);
        int index=0;
        for(int i=navPage*layout.navVisible();i<Math.min(tabs.length,(navPage+1)*layout.navVisible());i++){
            Tab t=tabs[i];
            Button b=Button.builder(Component.literal(label(t)),btn->{tab=t;page=0;deleteConfirm=null;rebuild();})
                .bounds(left+4,top+20+index*navRow,navWidth-8,navRow-2).build();
            b.active=t!=tab;addRenderableWidget(b);index++;
        }
        int controls=top+20+layout.navVisible()*navRow;
        if(layout.navPager()){
            int halfNav=(navWidth-10)/2;
            Button back=button("<",left+4,controls,halfNav,16,()->{navPage--;rebuild();});
            Button more=button(">",left+6+halfNav,controls,navWidth-10-halfNav,16,()->{navPage++;rebuild();});
            back.active=navPage>0;more.active=navPage+1<navPages;controls+=18;
        }
        Button camera=Button.builder(Component.literal("Reset camera"),b->{if(orbitAvailable())orbit.reset();})
            .bounds(left+4,controls,navWidth-8,18).build();
        camera.active=cameraCaptured;addRenderableWidget(camera);
        int half=(navWidth-10)/2;
        apply=Button.builder(Component.literal("Apply"),b->save()).bounds(left+4,controls+21,half,18).build();
        addRenderableWidget(apply);
        revert=Button.builder(Component.literal("Revert"),b->{
            previewDelay=0;SoftBodyConfigManager.clearPreview();
            draft=SoftBodyConfigManager.saved();draftProfile=SoftBodyConfigManager.selectedProfile();profileTarget=null;deleteConfirm=null;status="Reverted";rebuild();
        }).bounds(left+6+half,controls+21,navWidth-10-half,18).build();
        addRenderableWidget(revert);
        addRenderableWidget(Button.builder(Component.literal("Defaults"),b->{draft=new SoftBodyConfig();if(draftProfile!=null)draftProfile=draftProfile.withBody(BodyMorph.DEFAULT).withSkin(SkinProfile.ACCOUNT);changed();rebuild();})
            .bounds(left+4,controls+42,navWidth-8,18).build());
        addRenderableWidget(Button.builder(Component.literal("Close"),b->onClose())
            .bounds(left+4,controls+63,navWidth-8,18).build());
        if(tab==Tab.CHARACTER||tab==Tab.SKIN||tab==Tab.MORPH){
            if(draftProfile==null){rows=0;pageSize=1;page=0;status="Profile store unavailable";}
            else if(tab==Tab.CHARACTER)buildProfiles();
            else if(tab==Tab.SKIN)buildSkins();
            else buildMorph();
            updateButtons();return;
        }
        var options=Arrays.stream(Option.values()).filter(o->o.tab==tab&&draft.visible(o)).toList();
        var planned=PLANNED.stream().filter(p->p.tab()==tab).toList();
        int testRows=tab==Tab.JIGGLE?1:0;
        rows=options.size()+planned.size()+testRows;
        pageSize=Math.max(1,(panelHeight-76)/ROW);
        int pages=Math.max(1,(rows+pageSize-1)/pageSize);
        page=Math.min(page,pages-1);
        int y=top+28;
        for(int i=page*pageSize;i<Math.min(rows,(page+1)*pageSize);i++){
            int optionIndex=i-testRows;
            if(optionIndex<0){
                Button test=Button.builder(Component.literal("Test jiggle"),btn->{
                    try{
                        SoftBodyConfigManager.preview(draftProfile,draft);previewDelay=0;
                        PlayerSoftBodyPreview.requestJiggleTest();status="Test jiggle";
                    }catch(RuntimeException ex){error(ex);}
                }).bounds(settingsX,y,settingsWidth,20).build();
                test.active=draft.on(Option.ENABLED)&&draft.on(Option.PLAYER)&&draft.on(Option.CHEST)&&draft.on(Option.JIGGLE_ENABLED);
                addRenderableWidget(test);
            }else if(optionIndex<options.size()){
                Option o=options.get(optionIndex);
                if(o==Option.TEXTURE_MODE){
                    Button b=Button.builder(message(o),btn->{draft.set(o,(draft.get(o)+1)%(o.max+1));btn.setMessage(message(o));changed();rebuild();})
                        .bounds(settingsX,y,settingsWidth,20).build();
                    addRenderableWidget(b);
                }else if(o.toggle){
                    Button b=Button.builder(message(o),btn->{
                        draft.set(o,draft.on(o)?0:1);
                        btn.setMessage(message(o));changed();
                        if(o==Option.ADAPTIVE_CHEST||o==Option.JIGGLE_ENABLED||o==Option.AUTO_ASPECT){page=0;rebuild();}
                    }).bounds(settingsX,y,settingsWidth,20).build();
                    addRenderableWidget(b);
                }else{
                    Slider s=new Slider(settingsX,y,settingsWidth,o);sliders.put(o,s);addRenderableWidget(s);
                }
            }else{
                String name=planned.get(optionIndex-options.size()).name();
                Button b=Button.builder(Component.literal(name+(name.contains("always on")?"":" [Planned]")),btn->{})
                    .bounds(settingsX,y,settingsWidth,20).build();
                b.active=false;addRenderableWidget(b);
            }
            y+=ROW;
        }
        int pageY=top+panelHeight-42;
        int small=24;
        Button prev=Button.builder(Component.literal("<"),b->{page--;rebuild();}).bounds(settingsX,pageY,small,18).build();
        Button next=Button.builder(Component.literal(">"),b->{page++;rebuild();}).bounds(settingsX+settingsWidth-small,pageY,small,18).build();
        prev.active=page>0;next.active=page+1<pages;
        addRenderableWidget(prev);addRenderableWidget(next);
        int resetW=Math.min(88,settingsWidth-54);
        if(resetW>=36)addRenderableWidget(Button.builder(Component.literal("Reset tab"),b->{draft.reset(tab);changed();rebuild();})
            .bounds(settingsX+(settingsWidth-resetW)/2,pageY,resetW,18).build());
        updateButtons();
    }
    private Button button(String text,int x,int y,int w,int h,Runnable action){
        return addRenderableWidget(Button.builder(Component.literal(text),b->action.run()).bounds(x,y,Math.max(1,w),h).build());
    }
    private EditBox textBox(String value,int x,int y,int w,int max,java.util.function.Consumer<String> changed){
        EditBox box=new EditBox(font,x,y,Math.max(1,w),18,Component.literal("Text"));
        box.setMaxLength(max);box.setValue(value);box.setResponder(changed);return addRenderableWidget(box);
    }
    private void error(Exception ex){
        status="Operation failed; see log";
        com.mojang.logging.LogUtils.getLogger().warn("Character configuration operation failed",ex);
    }
    private void customPages(int count,int firstY){
        rows=count;pageSize=Math.max(1,(top+panelHeight-42-firstY)/ROW);
        page=Math.min(page,Math.max(0,(rows-1)/pageSize));
        int y=top+panelHeight-42;
        Button prev=button("<",settingsX,y,24,18,()->{page--;rebuild();});
        Button next=button(">",settingsX+settingsWidth-24,y,24,18,()->{page++;rebuild();});
        prev.active=page>0;next.active=page<Math.max(0,(rows-1)/pageSize);
    }
    private void buildProfiles(){
        try{
            var catalog=SoftBodyConfigManager.profiles();
            var profiles=catalog.profiles();
            if(profileTarget==null||profiles.stream().noneMatch(p->p.id().equals(profileTarget))){
                profileTarget=draftProfile.id();profileName=draftProfile.name();
            }
            CharacterProfile target=profiles.stream().filter(p->p.id().equals(profileTarget)).findFirst().orElse(draftProfile);
            int y=top+28;
            textBox(profileName,settingsX,y,settingsWidth,80,s->profileName=s);y+=22;
            int third=(settingsWidth-4)/3;
            Button create=button("New",settingsX,y,third,18,()->{
                try{var p=SoftBodyConfigManager.createProfile(profileName.isBlank()?"Character":profileName.strip());
                    profileTarget=p.id();profileName=p.name();status="Created";rebuild();}catch(IOException|RuntimeException ex){error(ex);}
            });
            Button copy=button("Copy",settingsX+third+2,y,third,18,()->{
                try{var p=SoftBodyConfigManager.duplicateProfile(target.id(),profileName.isBlank()?target.name()+" copy":profileName.strip());
                    profileTarget=p.id();profileName=p.name();status="Copied";rebuild();}catch(IOException|RuntimeException ex){error(ex);}
            });
            Button rename=button("Rename",settingsX+2*third+4,y,settingsWidth-2*third-4,18,()->{
                try{var p=SoftBodyConfigManager.renameProfile(target.id(),profileName.strip());
                    if(draftProfile.id().equals(p.id()))draftProfile=p;
                    deleteConfirm=null;status="Renamed";rebuild();}catch(IOException|RuntimeException ex){error(ex);}
            });
            create.active=copy.active=rename.active=!dirty();y+=22;
            int half=(settingsWidth-2)/2;
            Button select=button("Preview",settingsX,y,half,18,()->{
                try{
                    draftProfile=target;draft=SoftBodyConfig.fromSavedValues(target.physics());
                    changed();rebuild();
                }catch(RuntimeException ex){error(ex);}
            });
            select.active=!dirty()&&!target.id().equals(draftProfile.id());
            Button delete=button(target.id().equals(deleteConfirm)?"Confirm?":"Delete",settingsX+half+2,y,settingsWidth-half-2,18,()->{
                if(!target.id().equals(deleteConfirm)){deleteConfirm=target.id();rebuild();return;}
                try{SoftBodyConfigManager.deleteProfile(target.id());profileTarget=null;deleteConfirm=null;status="Deleted";rebuild();}
                catch(IOException|RuntimeException ex){error(ex);}
            });
            delete.active=!dirty()&&!target.id().equals("default")&&!target.id().equals(SoftBodyConfigManager.selectedProfile().id());
            y+=24;customPages(profiles.size(),y);
            for(int i=page*pageSize;i<Math.min(rows,(page+1)*pageSize);i++){
                var p=profiles.get(i);
                String name=(p.id().equals(profileTarget)?"> ":"")+(p.id().equals(draftProfile.id())?"* ":"")+p.name();
                button(name,settingsX,y,settingsWidth,20,()->{profileTarget=p.id();profileName=p.name();deleteConfirm=null;rebuild();});y+=ROW;
            }
            if(!catalog.rejected().isEmpty()&&status.isEmpty())status="Skipped "+catalog.rejected().size()+" invalid profiles";
        }catch(IOException|RuntimeException ex){rows=0;pageSize=1;page=0;error(ex);}
    }
    private static String skinName(SkinProfile skin){
        return switch(skin.source()){
            case ACCOUNT -> "Account";
            case DEFAULT -> skin.key().substring(0,1).toUpperCase(Locale.ROOT)+skin.key().substring(1);
            case LOCAL -> skin.key();
        };
    }
    private void buildSkins(){
        int y=top+28,searchW=Math.max(30,settingsWidth-54);
        textBox(searchText,settingsX,y,searchW,128,s->searchText=s);
        button("Find",settingsX+searchW+2,y,settingsWidth-searchW-2,18,()->{skinFilter=searchText;page=0;rebuild();});y+=22;
        int half=(settingsWidth-2)/2;
        button("Refresh",settingsX,y,half,18,()->{thumbnailCache.clear();CharacterSkinCache.refresh();page=0;rebuild();});
        button("Folder",settingsX+half+2,y,settingsWidth-half-2,18,()->{
            try{Util.getPlatform().openFile(CharacterSkinCache.library().directory().toFile());}catch(IOException|RuntimeException ex){error(ex);}
        });y+=22;
        var current=draftProfile.skin();
        Button arm=button("Arms: "+current.arms().name(),settingsX,y,settingsWidth,18,()->{
            var modes=SkinProfile.ArmModel.values();
            draftProfile=draftProfile.withSkin(new SkinProfile(current.source(),current.key(),modes[(current.arms().ordinal()+1)%modes.length]));changed();rebuild();
        });
        arm.active=current.source()!=SkinProfile.Source.ACCOUNT;
        y+=24;
        List<SkinProfile> skins=new ArrayList<>();skins.add(SkinProfile.ACCOUNT);
        SkinProfile.DEFAULTS.stream().sorted().forEach(s->skins.add(new SkinProfile(SkinProfile.Source.DEFAULT,s,SkinProfile.ArmModel.AUTO)));
        try{for(String s:CharacterSkinCache.library().names())skins.add(new SkinProfile(SkinProfile.Source.LOCAL,s,SkinProfile.ArmModel.AUTO));}
        catch(IOException|RuntimeException ex){error(ex);}
        String filter=skinFilter.toLowerCase(Locale.ROOT);
        var visible=skins.stream().filter(s->skinName(s).toLowerCase(Locale.ROOT).contains(filter)).toList();
        customPages(visible.size(),y);
        for(int i=page*pageSize;i<Math.min(rows,(page+1)*pageSize);i++){
            SkinProfile s=visible.get(i);boolean selected=s.source()==current.source()&&s.key().equals(current.key());
            SkinProfile actual=selected?current:s;
            int[] thumb=thumbnail(actual);
            if(thumb!=null)thumbnails.add(new Thumb(settingsX+1,y+2,thumb));
            String name=(selected?"* ":"")+skinName(s);
            button(name,settingsX+20,y,settingsWidth-20,20,()->{draftProfile=draftProfile.withSkin(s);changed();rebuild();});y+=ROW;
        }
    }
    private int[] thumbnail(SkinProfile skin){
        if(skin.source()==SkinProfile.Source.ACCOUNT)return null;
        if(thumbnailCache.containsKey(skin))return thumbnailCache.get(skin);
        int[] pixels=null;
        try{
            if(skin.source()==SkinProfile.Source.LOCAL)pixels=SkinThumbnail.head(CharacterSkinCache.library().read(skin.key()).image());
            else {
                var resource=minecraft.getResourceManager().getResource(CharacterSkinCache.defaultTexture(skin));
                if(resource.isPresent())try(var in=resource.get().open()){pixels=SkinThumbnail.head(ImageIO.read(in));}
            }
        }catch(IOException|RuntimeException ignored){}
        if(thumbnailCache.size()>=128)thumbnailCache.clear();
        thumbnailCache.put(skin,pixels);return pixels;
    }
    private void buildMorph(){
        int y=top+28;BodyMorph body=draftProfile.body();
        String preset="Custom";
        int presetIndex=-1;var presets=BodyMorph.Preset.values();
        for(int i=0;i<presets.length;i++)if(presets[i].morph().equals(body)){preset=presets[i].name();presetIndex=i;break;}
        int next=(presetIndex+1)%presets.length;
        button("Preset: "+preset,settingsX,y,settingsWidth,18,()->{draftProfile=draftProfile.withBody(presets[next].morph());changed();rebuild();});y+=22;
        button("Mode: "+body.mode().name(),settingsX,y,settingsWidth,18,()->{
            var b=draftProfile.body();var mode=b.mode()==BodyMorph.Mode.UNIFORM?BodyMorph.Mode.PROPORTIONAL:BodyMorph.Mode.UNIFORM;
            draftProfile=draftProfile.withBody(new BodyMorph(mode,b.height(),b.head(),b.torso(),b.arms(),b.legs(),b.width()));changed();rebuild();
        });y+=24;
        var fields=Arrays.stream(BodyMorphField.values()).filter(f->body.mode()!=BodyMorph.Mode.UNIFORM||f==BodyMorphField.HEIGHT||f==BodyMorphField.WIDTH).toList();
        customPages(fields.size(),y);
        for(int i=page*pageSize;i<Math.min(rows,(page+1)*pageSize);i++){
            addRenderableWidget(new MorphSlider(settingsX,y,settingsWidth,fields.get(i)));y+=ROW;
        }
    }
    private final class MorphSlider extends AbstractSliderButton{
        private final BodyMorphField field;
        MorphSlider(int x,int y,int w,BodyMorphField f){
            super(x,y,w,20,Component.empty(),(f.get(draftProfile.body())-f.min)/(double)(f.max-f.min));field=f;updateMessage();
        }
        @Override protected void updateMessage(){if(field!=null)setMessage(Component.literal(field.label+": "+field.get(draftProfile.body())+"%"));}
        @Override protected void applyValue(){
            if(field==null)return;
            draftProfile=draftProfile.withBody(field.set(draftProfile.body(),(int)Math.round(field.min+value*(field.max-field.min))));
            value=(field.get(draftProfile.body())-field.min)/(double)(field.max-field.min);changed();
        }
    }
    private static String label(Tab t){
        if(t==Tab.BODY)return "Chest";
        if(t==Tab.MORPH)return "Body";
        String s=t.name().toLowerCase(Locale.ROOT);return Character.toUpperCase(s.charAt(0))+s.substring(1);
    }
    private Component message(Option o){return Component.literal(o.label+": "+o.display(draft.get(o)));}
    private void changed(){status="Preview pending";previewDelay=5;updateButtons();}
    private boolean dirty(){
        return !draft.equals(SoftBodyConfigManager.saved())||!Objects.equals(draftProfile,SoftBodyConfigManager.selectedProfile());
    }
    private void updateButtons(){
        boolean dirty=dirty();
        if(apply!=null)apply.active=dirty;
        if(revert!=null)revert.active=dirty;
    }
    private void save(){
        try{SoftBodyConfigManager.apply(draftProfile,draft);draftProfile=SoftBodyConfigManager.selectedProfile();previewDelay=0;status="Saved";rebuild();}
        catch(IOException|RuntimeException ex){
            status="Save failed; see log";
            com.mojang.logging.LogUtils.getLogger().error("SiliconePhysics config save failed",ex);
        }
        updateButtons();
    }
    @Override public boolean mouseScrolled(double mx,double my,double amount){
        if(orbitAvailable()&&center(mx,my)&&amount!=0){orbit.zoom(amount);return true;}
        if(mx<settingsX-4||mx>settingsX+settingsWidth+4||my<top||my>top+panelHeight||amount==0)
            return super.mouseScrolled(mx,my,amount);
        int next=Math.max(0,Math.min(Math.max(0,(rows-1)/pageSize),page+(amount>0?-1:1)));
        if(next!=page){page=next;rebuild();return true;}
        return super.mouseScrolled(mx,my,amount);
    }
    @Override public void onClose(){if(minecraft!=null)minecraft.setScreen(parent);}
    @Override public void removed(){
        previewDelay=0;SoftBodyConfigManager.clearPreview();PlayerSoftBodyPreview.cancelJiggleTest();
        releaseCamera();
        super.removed();
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        // Never dim or draw over the center of the world.
        g.fill(left,top,left+navWidth,top+navHeight,0xD916191D);
        int right=settingsX-4;
        g.fill(right,top,right+settingsWidth+8,top+panelHeight,0xD916191D);
        g.drawCenteredString(font,"Silicone",left+navWidth/2,top+6,0xFFFFFF);
        g.drawCenteredString(font,label(tab)+" Settings",right+(settingsWidth+8)/2,top+6,0xD9E7F2);
        String state=status.isEmpty()?(dirty()?"Live / unsaved":"Saved"):status;
        g.drawCenteredString(font,state,right+(settingsWidth+8)/2,top+17,0xBFC7CD);
        g.drawCenteredString(font,(page+1)+"/"+Math.max(1,(rows+pageSize-1)/pageSize),
            right+(settingsWidth+8)/2,top+panelHeight-16,0xBFC7CD);
        super.render(g,mx,my,partial);
        for(Thumb thumb:thumbnails)for(int y=0;y<8;y++)for(int x=0;x<8;x++)
            g.fill(thumb.x()+x*2,thumb.y()+y*2,thumb.x()+x*2+2,thumb.y()+y*2+2,thumb.pixels()[y*8+x]);
    }
    private final class Slider extends AbstractSliderButton{
        private final Option option;
        Slider(int x,int y,int width,Option o){
            super(x,y,width,20,Component.empty(),SoftBodyConfigScreen.this.fraction(o));
            option=o;updateMessage();
        }
        @Override protected void updateMessage(){if(option!=null)setMessage(message(option));}
        @Override protected void applyValue(){
            if(option==null)return;
            int max=draft.upper(option);
            draft.set(option,(int)Math.round(option.min+value*(max-option.min)));
            for(var slider:sliders.values()){
                slider.value=fraction(slider.option);
                slider.updateMessage();
            }
            changed();
        }
    }
    private double fraction(Option option){
        int max=draft.upper(option);
        return max==option.min?0:(draft.get(option)-option.min)/(double)(max-option.min);
    }
}
