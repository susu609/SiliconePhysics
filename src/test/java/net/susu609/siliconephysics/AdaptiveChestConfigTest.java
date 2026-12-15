package net.susu609.siliconephysics;

import java.util.*;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Option;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Tab;
import net.susu609.siliconephysics.softbody.geometry.AdaptiveChestProfile;
import net.susu609.siliconephysics.softbody.client.render.uv.ChestUVMapper;
import net.susu609.siliconephysics.softbody.client.gui.ChestGeometryPanel;

public final class AdaptiveChestConfigTest {
    public static void main(String[] args){run();System.out.println("Adaptive chest configuration tests passed");}
    public static void run(){
        var c=new SoftBodyConfig();
        check(c.on(Option.ADAPTIVE_CHEST),"fresh adaptive default");
        check(c.adaptiveProfile().equals(AdaptiveChestProfile.DEFAULT),"V2 compatibility defaults");
        check(c.pixelProfile().equals(AdaptiveChestProfile.PIXEL_DEFAULT.withAutoAspect(true).withWedge(AdaptiveChestProfile.WedgeOptions.DEFAULT)),"V3 profile defaults");
        check(c.textureMode()==ChestUVMapper.Mode.SEGMENTED,"UV default");
        var old=SoftBodyConfig.fromSavedValues(Map.of("width",30,"height",40,"gap",10));
        check(!old.on(Option.ADAPTIVE_CHEST)&&old.get(Option.WIDTH)==30&&old.get(Option.HEIGHT)==40&&old.get(Option.GAP)==10,"legacy migration");
        var migratedUV=SoftBodyConfig.fromSavedValues(Map.of("adaptive_chest",1,"texture_mode",1,"growth_curve",1));
        check(migratedUV.textureMode()==ChestUVMapper.Mode.SEGMENTED,"old adaptive UV migration");
        c.set(Option.UV_SOURCE_Y,8);check(c.get(Option.UV_SOURCE_HEIGHT)==1,"source height coupled");
        c.set(Option.UV_SOURCE_Y,1);c.set(Option.UV_SOURCE_HEIGHT,5);
        check(c.jiggleTuning().equals(net.susu609.siliconephysics.softbody.simulation.ChestJiggle.DEFAULT),"jiggle defaults");
        var jiggleCopy=new SoftBodyConfig(c);jiggleCopy.set(Option.JIGGLE_FREQUENCY,60);
        check(c.sameTemplate(jiggleCopy),"jiggle controls keep lattice");
        var previous=new SoftBodyConfig(c);
        c.set(Option.SIZE_PX,1200);c.set(Option.INNER_TILT,700);c.set(Option.OUTER_TILT,450);
        c.set(Option.TEXTURE_MODE,2);c.set(Option.OUTER_GAP,0);
        check(c.get(Option.INNER_GAP)==0,"coupled gaps");
        c.set(Option.INNER_GAP,50);check(c.get(Option.INNER_GAP)==0,"inner gap bound");
        check(!c.sameTemplate(previous),"adaptive changes invalidate template");
        var values=new HashMap<String,Integer>();for(var o:Option.values())values.put(o.key(),c.get(o));
        check(c.equals(SoftBodyConfig.fromSavedValues(values)),"adaptive scalar round trip");
        var preview=ChestGeometryPanel.create(c);
        check(preview.front().size()==3&&preview.side().size()==2,"XL wedge projection");
        c.set(Option.WEDGE_CHEST,0);var rect=ChestGeometryPanel.create(c);
        check(rect.front().size()==5&&rect.side().size()==3,"XL rect compatibility");
        c.set(Option.WEDGE_CHEST,1);
        c.set(Option.FRONT,1);var mirrored=ChestGeometryPanel.create(c);
        check(mirrored.front().size()==3&&mirrored.side().size()==2,"positive front wedge projection");
        c.set(Option.SIZE_PX,0);check(ChestGeometryPanel.create(c).front().size()==1,"zero chest size");
        c.reset(Tab.BODY);check(c.pixelProfile().equals(AdaptiveChestProfile.PIXEL_DEFAULT.withAutoAspect(true).withWedge(AdaptiveChestProfile.WedgeOptions.DEFAULT)),"reset adaptive profile");
        var migrated=SoftBodyConfig.fromSavedValues(Map.of("adaptive_chest",1,"chest_size",100));
        check(migrated.get(Option.SIZE_PX)==400,"V2 percentage migration");
        check(c.visible(Option.SIZE_PX)&&!c.visible(Option.WIDTH),"adaptive UI options");
        c.set(Option.HIDE_ARMOR,0);c.set(Option.SKIN,0);check(c.sameTemplate(previous),"visibility changes do not rebuild");
    }
    private static void check(boolean c,String message){if(!c)throw new AssertionError(message);}
}
