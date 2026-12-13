package net.susu609.siliconephysics.softbody.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import net.susu609.siliconephysics.softbody.client.gui.SoftBodyConfigScreen;

@Mod.EventBusSubscriber(modid="siliconephysics",value=Dist.CLIENT)
public final class SoftBodyKeyMappings {
    private static final KeyMapping CONFIG=new KeyMapping("key.siliconephysics.config",InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_F8,"key.categories.siliconephysics");
    private SoftBodyKeyMappings(){}
    @Mod.EventBusSubscriber(modid="siliconephysics",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent public static void register(RegisterKeyMappingsEvent event){event.register(CONFIG);}
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.getInstance();
        while(CONFIG.consumeClick())if(mc.screen==null)mc.setScreen(new SoftBodyConfigScreen(null));
    }
}
