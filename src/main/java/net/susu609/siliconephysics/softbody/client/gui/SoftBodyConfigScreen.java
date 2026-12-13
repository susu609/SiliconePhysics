package net.susu609.siliconephysics.softbody.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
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
    private Tab tab=Tab.GENERAL;
    private int page;
    private int pageSize=1;
    private int rows;
    private int left,top,navWidth,settingsX,settingsWidth,panelHeight,navHeight;
    private int previewDelay;
    private CameraType originalCamera;
    private boolean cameraCaptured;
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
        new Planned(Tab.COLLISION,"Self-collision"),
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
        if(!cameraCaptured&&minecraft!=null&&minecraft.player!=null){
            originalCamera=minecraft.options.getCameraType();cameraCaptured=true;
            minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }
        rebuild();
    }
    @Override public void tick(){
        super.tick();
        if(previewDelay>0&&--previewDelay==0)try{
            SoftBodyConfigManager.preview(draft);
            status=draft.equals(SoftBodyConfigManager.saved())?"Saved":"Live / unsaved";
        }catch(RuntimeException ex){
            SoftBodyConfigManager.clearPreview();status="Invalid preview";
        }
    }
    private void cycleCamera(Button button){
        if(minecraft==null||!cameraCaptured)return;
        CameraType next=minecraft.options.getCameraType()==CameraType.THIRD_PERSON_FRONT
            ?CameraType.THIRD_PERSON_BACK:CameraType.THIRD_PERSON_FRONT;
        minecraft.options.setCameraType(next);
        button.setMessage(cameraMessage());
    }
    private Component cameraMessage(){
        return Component.literal(minecraft!=null&&minecraft.options.getCameraType()==CameraType.THIRD_PERSON_BACK?"View: Back":"View: Front");
    }
    private void rebuild(){
        clearWidgets();sliders.clear();
        left=4;top=4;
        SidePanelLayout layout=SidePanelLayout.of(width,height);
        navWidth=layout.leftWidth();settingsWidth=layout.rightWidth()-8;
        settingsX=layout.rightX()+4;panelHeight=layout.panelHeight();
        int navRow=layout.navRow();navHeight=layout.navHeight();
        int index=0;
        for(Tab t:Tab.values()){
            Button b=Button.builder(Component.literal(label(t)),btn->{tab=t;page=0;rebuild();})
                .bounds(left+4,top+20+index*navRow,navWidth-8,navRow-2).build();
            b.active=t!=tab;addRenderableWidget(b);index++;
        }
        int controls=top+20+Tab.values().length*navRow;
        Button camera=Button.builder(cameraMessage(),this::cycleCamera)
            .bounds(left+4,controls,navWidth-8,18).build();
        camera.active=cameraCaptured;addRenderableWidget(camera);
        int half=(navWidth-10)/2;
        apply=Button.builder(Component.literal("Apply"),b->save()).bounds(left+4,controls+21,half,18).build();
        addRenderableWidget(apply);
        revert=Button.builder(Component.literal("Revert"),b->{
            previewDelay=0;SoftBodyConfigManager.clearPreview();
            draft=SoftBodyConfigManager.saved();status="Reverted";rebuild();
        }).bounds(left+6+half,controls+21,navWidth-10-half,18).build();
        addRenderableWidget(revert);
        addRenderableWidget(Button.builder(Component.literal("Defaults"),b->{draft=new SoftBodyConfig();changed();rebuild();})
            .bounds(left+4,controls+42,navWidth-8,18).build());
        addRenderableWidget(Button.builder(Component.literal("Close"),b->onClose())
            .bounds(left+4,controls+63,navWidth-8,18).build());
        var options=Arrays.stream(Option.values()).filter(o->o.tab==tab&&draft.visible(o)).toList();
        var planned=PLANNED.stream().filter(p->p.tab()==tab).toList();
        rows=options.size()+planned.size();
        pageSize=Math.max(1,(panelHeight-76)/ROW);
        int pages=Math.max(1,(rows+pageSize-1)/pageSize);
        page=Math.min(page,pages-1);
        int y=top+28;
        for(int i=page*pageSize;i<Math.min(rows,(page+1)*pageSize);i++){
            if(i<options.size()){
                Option o=options.get(i);
                if(o==Option.TEXTURE_MODE){
                    Button b=Button.builder(message(o),btn->{draft.set(o,(draft.get(o)+1)%3);btn.setMessage(message(o));changed();})
                        .bounds(settingsX,y,settingsWidth,20).build();
                    addRenderableWidget(b);
                }else if(o.toggle){
                    Button b=Button.builder(message(o),btn->{
                        draft.set(o,draft.on(o)?0:1);
                        btn.setMessage(message(o));changed();
                        if(o==Option.ADAPTIVE_CHEST){page=0;rebuild();}
                    }).bounds(settingsX,y,settingsWidth,20).build();
                    addRenderableWidget(b);
                }else{
                    Slider s=new Slider(settingsX,y,settingsWidth,o);sliders.put(o,s);addRenderableWidget(s);
                }
            }else{
                String name=planned.get(i-options.size()).name();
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
    private static String label(Tab t){
        String s=t.name().toLowerCase(Locale.ROOT);return Character.toUpperCase(s.charAt(0))+s.substring(1);
    }
    private Component message(Option o){return Component.literal(o.label+": "+o.display(draft.get(o)));}
    private void changed(){status="Preview pending";previewDelay=5;updateButtons();}
    private void updateButtons(){
        boolean dirty=!draft.equals(SoftBodyConfigManager.saved());
        if(apply!=null)apply.active=dirty;
        if(revert!=null)revert.active=dirty;
    }
    private void save(){
        try{SoftBodyConfigManager.apply(draft);previewDelay=0;status="Saved";}
        catch(IOException|RuntimeException ex){
            status="Save failed; see log";
            com.mojang.logging.LogUtils.getLogger().error("SiliconePhysics config save failed",ex);
        }
        updateButtons();
    }
    @Override public boolean mouseScrolled(double mx,double my,double amount){
        if(mx<settingsX-4||mx>settingsX+settingsWidth+4||my<top||my>top+panelHeight||amount==0)
            return super.mouseScrolled(mx,my,amount);
        int next=Math.max(0,Math.min(Math.max(0,(rows-1)/pageSize),page+(amount>0?-1:1)));
        if(next!=page){page=next;rebuild();return true;}
        return super.mouseScrolled(mx,my,amount);
    }
    @Override public void onClose(){if(minecraft!=null)minecraft.setScreen(parent);}
    @Override public void removed(){
        previewDelay=0;SoftBodyConfigManager.clearPreview();
        if(cameraCaptured&&minecraft!=null){
            minecraft.options.setCameraType(originalCamera);cameraCaptured=false;
        }
        super.removed();
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        // Never dim or draw over the center of the world.
        g.fill(left,top,left+navWidth,top+navHeight,0xD916191D);
        int right=settingsX-4;
        g.fill(right,top,right+settingsWidth+8,top+panelHeight,0xD916191D);
        g.drawCenteredString(font,"Silicone",left+navWidth/2,top+6,0xFFFFFF);
        g.drawCenteredString(font,label(tab)+" Settings",right+(settingsWidth+8)/2,top+6,0xD9E7F2);
        String state=status.isEmpty()?(draft.equals(SoftBodyConfigManager.saved())?"Saved":"Live / unsaved"):status;
        g.drawCenteredString(font,state,right+(settingsWidth+8)/2,top+17,0xBFC7CD);
        g.drawCenteredString(font,(page+1)+"/"+Math.max(1,(rows+pageSize-1)/pageSize),
            right+(settingsWidth+8)/2,top+panelHeight-16,0xBFC7CD);
        super.render(g,mx,my,partial);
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
