package net.susu609.siliconephysics.softbody.client.gui;

import net.minecraft.client.gui.GuiGraphics;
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
    private SoftBodyConfig draft=SoftBodyConfigManager.current();
    private Tab tab=Tab.GENERAL;
    private int page;
    private int pageSize=1;
    private int rows;
    private int left,top,panelWidth,panelHeight,navWidth,settingsX,settingsWidth,previewWidth;
    private Button apply,revert;
    private final Map<Option,Slider> sliders=new EnumMap<>(Option.class);
    private String status="";
    private SoftBodyConfig previewSnapshot;
    private ChestGeometryPanel.Preview adaptivePreview;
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
    @Override protected void init(){rebuild();}
    private void rebuild(){
        clearWidgets();sliders.clear();
        panelWidth=Math.min(650,width-12);panelHeight=Math.min(440,height-12);
        left=(width-panelWidth)/2;top=(height-panelHeight)/2;
        navWidth=panelWidth>=420?105:78;
        previewWidth=panelWidth>=480&&panelHeight>=260?145:0;
        settingsX=left+navWidth+10;
        settingsWidth=panelWidth-navWidth-previewWidth-22;
        int navRow=Math.max(12,Math.min(21,(panelHeight-52)/Tab.values().length));
        int index=0;
        for(Tab t:Tab.values()){
            Button b=Button.builder(Component.literal(label(t)),btn->{tab=t;page=0;status="";rebuild();})
                .bounds(left+5,top+26+index*navRow,navWidth-10,navRow-2).build();
            b.active=t!=tab;addRenderableWidget(b);index++;
        }
        var options=Arrays.stream(Option.values()).filter(o->o.tab==tab).toList();
        var planned=PLANNED.stream().filter(p->p.tab()==tab).toList();
        rows=options.size()+planned.size();
        pageSize=Math.max(1,(panelHeight-100)/ROW);
        int pages=Math.max(1,(rows+pageSize-1)/pageSize);
        page=Math.min(page,pages-1);
        int y=top+44;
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
        int pageY=top+panelHeight-54;
        int small=24;
        Button prev=Button.builder(Component.literal("<"),b->{page--;rebuild();}).bounds(settingsX,pageY,small,18).build();
        Button next=Button.builder(Component.literal(">"),b->{page++;rebuild();}).bounds(settingsX+settingsWidth-small,pageY,small,18).build();
        prev.active=page>0;next.active=page+1<pages;
        addRenderableWidget(prev);addRenderableWidget(next);
        int resetW=Math.min(88,settingsWidth-54);
        if(resetW>=36)addRenderableWidget(Button.builder(Component.literal("Reset tab"),b->{draft.reset(tab);changed();rebuild();})
            .bounds(settingsX+(settingsWidth-resetW)/2,pageY,resetW,18).build());
        int footer=top+panelHeight-23,btnW=(panelWidth-20)/4;
        addRenderableWidget(Button.builder(Component.literal("Defaults"),b->{draft=new SoftBodyConfig();changed();rebuild();}).bounds(left+4,footer,btnW,20).build());
        revert=Button.builder(Component.literal("Revert"),b->{draft=SoftBodyConfigManager.current();status="Reverted";rebuild();}).bounds(left+8+btnW,footer,btnW,20).build();
        addRenderableWidget(revert);
        apply=Button.builder(Component.literal("Apply"),b->save()).bounds(left+12+2*btnW,footer,btnW,20).build();
        addRenderableWidget(apply);
        addRenderableWidget(Button.builder(Component.literal("Close"),b->onClose()).bounds(left+16+3*btnW,footer,btnW,20).build());
        updateButtons();
    }
    private static String label(Tab t){
        String s=t.name().toLowerCase(Locale.ROOT);return Character.toUpperCase(s.charAt(0))+s.substring(1);
    }
    private Component message(Option o){return Component.literal(o.label+": "+o.display(draft.get(o)));}
    private void changed(){status="Unsaved changes";updateButtons();}
    private void updateButtons(){
        boolean dirty=!draft.equals(SoftBodyConfigManager.current());
        if(apply!=null)apply.active=dirty;
        if(revert!=null)revert.active=dirty;
    }
    private void save(){
        try{SoftBodyConfigManager.apply(draft);status="Applied and saved";}
        catch(IOException|RuntimeException ex){
            status="Save failed; see log";
            com.mojang.logging.LogUtils.getLogger().error("SiliconePhysics config save failed",ex);
        }
        updateButtons();
    }
    @Override public boolean mouseScrolled(double mx,double my,double amount){
        int next=Math.max(0,Math.min(Math.max(0,(rows-1)/pageSize),page+(amount>0?-1:1)));
        if(next!=page){page=next;rebuild();return true;}
        return super.mouseScrolled(mx,my,amount);
    }
    @Override public void onClose(){if(minecraft!=null)minecraft.setScreen(parent);}
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        g.fill(left,top,left+panelWidth,top+panelHeight,0xE916191D);
        g.fill(left,top,left+panelWidth,top+23,0xF02B333C);
        g.drawString(font,"Silicone Physics",left+7,top+7,0xFFFFFF);
        g.drawString(font,draft.on(Option.ENABLED)?"ENABLED":"DISABLED",left+panelWidth-57,top+7,draft.on(Option.ENABLED)?0x8BC89D:0xAAAAAA);
        g.fill(left+navWidth,top+25,left+navWidth+1,top+panelHeight-28,0xFF444A50);
        g.drawString(font,label(tab)+" Settings",settingsX,top+29,0xD9E7F2);
        if(previewWidth>0)drawPreview(g);
        String footer=status.isEmpty()?(draft.equals(SoftBodyConfigManager.current())?"All changes applied":"Unsaved changes"):status;
        g.drawString(font,footer,left+6,top+panelHeight-33,0xBFC7CD);
        super.render(g,mx,my,partial);
    }
    private void drawPreview(GuiGraphics g){
        int x=left+panelWidth-previewWidth-6,y=top+28;
        g.fill(x,y,x+previewWidth,y+Math.min(panelHeight-88,184),0xB0111418);
        g.drawCenteredString(font,"MODEL PREVIEW",x+previewWidth/2,y+5,0xCCD9E4);
        if(draft.on(Option.ADAPTIVE_CHEST)){drawAdaptivePreview(g,x,y);return;}
        int cx=x+previewWidth/2,py=y+22;
        int c=draft.on(Option.ENABLED)?0xFF647C90:0xFF52555A;
        g.fill(cx-14,py,cx+14,py+28,c);
        g.fill(cx-14,py+29,cx+14,py+70,c);
        g.fill(cx-27,py+29,cx-15,py+69,c);g.fill(cx+15,py+29,cx+27,py+69,c);
        g.fill(cx-14,py+71,cx-1,py+110,c);g.fill(cx+1,py+71,cx+14,py+110,c);
        if(draft.on(Option.CHEST)){
            int w=Math.max(2,28*draft.get(Option.WIDTH)/100);
            int h=Math.max(2,41*draft.get(Option.HEIGHT)/100);
            int start=py+29+41*draft.get(Option.TOP)/100;
            int gap=Math.max(1,28*draft.get(Option.GAP)/200);
            g.fill(cx-gap-w,start,cx-gap,start+h,0xFF9BAFBE);
            g.fill(cx+gap,start,cx+gap+w,start+h,0xFF9BAFBE);
        }
        if(draft.on(Option.NODES)||draft.on(Option.WIREFRAME)){
            int spacing=Math.max(3,draft.get(Option.NODE)*2);
            for(int i=cx-13;i<cx+14;i+=spacing)
                for(int j=py+30;j<py+70;j+=spacing)g.fill(i,j,i+1,j+1,0xFF9AD8FF);
        }
        g.drawCenteredString(font,"Schematic",cx,py+117,0x9CA7B1);
        g.drawCenteredString(font,draft.get(Option.HZ)+" Hz / "+draft.get(Option.MAX_NODES)+" nodes",cx,py+130,0xBFC7CD);
    }
    private void drawAdaptivePreview(GuiGraphics g,int x,int y){
        if(previewSnapshot==null||!draft.equals(previewSnapshot)){
            previewSnapshot=new SoftBodyConfig(draft);
            try{adaptivePreview=ChestGeometryPanel.create(draft);}
            catch(RuntimeException ex){adaptivePreview=null;}
        }
        int cx=x+previewWidth/2;
        if(adaptivePreview==null){g.drawCenteredString(font,"Invalid geometry",cx,y+32,0xFFB277);return;}
        int w=(previewWidth-8)/2;
        int h=Math.min(118,panelHeight-140);
        double scale=Math.min(projectionScale(adaptivePreview.front(),w,h),projectionScale(adaptivePreview.side(),w,h));
        drawProjection(g,adaptivePreview.front(),x+2,y+22,w,h,scale);
        drawProjection(g,adaptivePreview.side(),x+w+6,y+22,w,h,scale);
        g.drawCenteredString(font,"Front",x+2+w/2,y+24+h,0xBFC7CD);
        g.drawCenteredString(font,"Side",x+w+6+w/2,y+24+h,0xBFC7CD);
        g.drawCenteredString(font,adaptivePreview.status(),cx,y+36+h,0xBFC7CD);
        g.drawCenteredString(font,"Rest geometry",cx,y+48+h,0x9CA7B1);
    }
    private record Bounds(double minX,double maxX,double minY,double maxY){}
    private static Bounds bounds(List<ChestGeometryPanel.Shape> shapes){
        var p=shapes.stream().flatMap(s->s.points().stream()).toList();
        return new Bounds(p.stream().mapToDouble(ChestGeometryPanel.Point::x).min().orElseThrow(),
            p.stream().mapToDouble(ChestGeometryPanel.Point::x).max().orElseThrow(),
            p.stream().mapToDouble(ChestGeometryPanel.Point::y).min().orElseThrow(),
            p.stream().mapToDouble(ChestGeometryPanel.Point::y).max().orElseThrow());
    }
    private static double projectionScale(List<ChestGeometryPanel.Shape> shapes,int w,int h){
        Bounds b=bounds(shapes);return Math.min((w-4)/Math.max(.01,b.maxX()-b.minX()),(h-4)/Math.max(.01,b.maxY()-b.minY()));
    }
    private static void drawProjection(GuiGraphics g,List<ChestGeometryPanel.Shape> shapes,int x,int y,int w,int h,double scale){
        Bounds b=bounds(shapes);double ox=x+w/2.0-(b.minX()+b.maxX())*.5*scale,oy=y+2-b.minY()*scale;
        for(var shape:shapes){
            var p=shape.points();
            // Small scanline rasterizer for convex projected cuboids, no custom shader needed.
            for(int row=y;row<y+h;row++){
                double yy=(row+.5-oy)/scale;double lo=Double.POSITIVE_INFINITY,hi=Double.NEGATIVE_INFINITY;
                for(int i=0;i<p.size();i++){
                    var a=p.get(i);var c=p.get((i+1)%p.size());
                    if((a.y()<=yy&&c.y()>yy)||(c.y()<=yy&&a.y()>yy)){
                        double xx=a.x()+(c.x()-a.x())*(yy-a.y())/(c.y()-a.y());
                        lo=Math.min(lo,xx);hi=Math.max(hi,xx);
                    }
                }
                if(lo<hi){
                    int l=Math.max(x,(int)Math.floor(ox+lo*scale)),r=Math.min(x+w,(int)Math.ceil(ox+hi*scale));
                    if(l<r)g.fill(l,row,r,row+1,shape.color());
                }
            }
        }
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
