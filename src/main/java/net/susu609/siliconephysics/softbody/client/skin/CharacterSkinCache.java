package net.susu609.siliconephysics.softbody.client.skin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import net.susu609.siliconephysics.character.*;
import java.io.IOException;
import java.util.Set;

/** One active local texture; cached failures are retried only on selection or refresh. */
@Mod.EventBusSubscriber(modid="siliconephysics",value=Dist.CLIENT)
public final class CharacterSkinCache {
    public record Resolved(ResourceLocation texture,String model){}
    private static final Set<String> SLIM=Set.of("alex","efe","makena","noor");
    private static SkinProfile cached;
    private static Resolved resolved;
    private static ResourceLocation dynamic;
    private CharacterSkinCache(){}
    public static LocalSkinLibrary library()throws IOException{
        return new LocalSkinLibrary(FMLPaths.CONFIGDIR.get().resolve("siliconephysics").resolve("skins"));
    }
    public static boolean slim(SkinProfile profile){
        return profile.arms()==SkinProfile.ArmModel.SLIM||
            profile.arms()==SkinProfile.ArmModel.AUTO&&profile.source()==SkinProfile.Source.DEFAULT&&SLIM.contains(profile.key());
    }
    public static ResourceLocation defaultTexture(SkinProfile profile){
        if(profile.source()!=SkinProfile.Source.DEFAULT)throw new IllegalArgumentException("default skin required");
        return new ResourceLocation("minecraft","textures/entity/player/"+(slim(profile)?"slim":"wide")+"/"+profile.key()+".png");
    }
    public static Resolved resolve(SkinProfile profile){
        Minecraft mc=Minecraft.getInstance();
        if(!mc.isSameThread())return null;
        if(profile.equals(cached))return resolved;
        refresh();cached=profile;
        try{
            if(profile.source()==SkinProfile.Source.ACCOUNT)return null;
            boolean slim=slim(profile);
            if(profile.source()==SkinProfile.Source.DEFAULT){
                var id=defaultTexture(profile);
                if(mc.getResourceManager().getResource(id).isEmpty())throw new IOException("Missing vanilla skin "+id);
                resolved=new Resolved(id,slim?"slim":"default");
            }else{
                var skin=library().read(profile.key());if(skin.legacy())slim=false;
                NativeImage image=new NativeImage(64,64,false);
                DynamicTexture texture=null;
                try{
                    for(int y=0;y<64;y++)for(int x=0;x<64;x++){
                        int argb=skin.image().getRGB(x,y);
                        int abgr=(argb&0xff00ff00)|((argb&0xff)<<16)|((argb>>>16)&0xff);
                        image.setPixelRGBA(x,y,abgr);
                    }
                    texture=new DynamicTexture(image);
                    dynamic=mc.getTextureManager().register("siliconephysics_skin",texture);
                    resolved=new Resolved(dynamic,slim?"slim":"default");
                }catch(RuntimeException ex){
                    if(texture!=null)texture.close();else image.close();throw ex;
                }
            }
        }catch(IOException|RuntimeException ex){
            com.mojang.logging.LogUtils.getLogger().warn("Skin selection unavailable; using account skin",ex);
        }
        return resolved;
    }
    public static void refresh(){
        Minecraft mc=Minecraft.getInstance();
        if(!mc.isSameThread()){mc.execute(CharacterSkinCache::refresh);return;}
        if(dynamic!=null)mc.getTextureManager().release(dynamic);
        dynamic=null;cached=null;resolved=null;
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event){refresh();}
    @Mod.EventBusSubscriber(modid="siliconephysics",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Reload {
        @SubscribeEvent public static void register(RegisterClientReloadListenersEvent event){
            event.registerReloadListener((ResourceManagerReloadListener)manager->refresh());
        }
    }
}
