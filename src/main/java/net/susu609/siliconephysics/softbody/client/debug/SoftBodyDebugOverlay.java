package net.susu609.siliconephysics.softbody.client.debug;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfigManager;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Option;
import net.susu609.siliconephysics.softbody.client.render.PlayerSoftBodyPreview;
import java.util.Locale;

@Mod.EventBusSubscriber(modid="siliconephysics",value=Dist.CLIENT)
public final class SoftBodyDebugOverlay {
    private SoftBodyDebugOverlay(){}
    @SubscribeEvent public static void render(RenderGuiEvent.Post event){
        Minecraft mc=Minecraft.getInstance();
        if(mc.player==null||mc.options.hideGui||mc.screen!=null)return;
        var config=SoftBodyConfigManager.current();
        if(!config.on(Option.ENABLED)||!config.on(Option.PLAYER)||!config.on(Option.METRICS))return;
        var snapshot=PlayerSoftBodyPreview.debugSnapshot();
        if(snapshot.isEmpty()||mc.options.getCameraType().isFirstPerson())return;
        var m=snapshot.get().metrics();
        String[] lines={
            "SILICONE PHYSICS",
            "Nodes: "+m.nodes()+" / "+config.get(Option.MAX_NODES),
            "Constraints: "+m.constraints(),
            String.format(Locale.ROOT,"Volume: %.2f%%",m.volumeRatio()*100),
            String.format(Locale.ROOT,"Max strain: %.2f%%",m.maxStrain()*100),
            String.format(Locale.ROOT,"Pose error: %.4f b",m.maxPoseError()),
            String.format(Locale.ROOT,"Step time: %.2f ms",snapshot.get().solverMillis()),
            "Solver: "+config.get(Option.HZ)+" Hz",
            "F8: Config"
        };
        GuiGraphics g=event.getGuiGraphics();
        int w=0;for(String line:lines)w=Math.max(w,mc.font.width(line));
        int x=mc.getWindow().getGuiScaledWidth()-w-14,y=7;
        g.fill(x-4,y-4,x+w+4,y+lines.length*10+2,0xC916191D);
        for(int i=0;i<lines.length;i++)g.drawString(mc.font,lines[i],x,y+i*10,i==0?0x8BC89D:0xDDE4EA);
    }
}
