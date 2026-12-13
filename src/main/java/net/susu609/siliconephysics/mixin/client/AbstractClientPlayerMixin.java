package net.susu609.siliconephysics.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.susu609.siliconephysics.softbody.client.skin.CharacterSkinCache;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfigManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Local-only cosmetic selection. Never alters the GameProfile or remote skins. */
@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
    private CharacterSkinCache.Resolved siliconephysics$skin(){
        if((Object)this!=Minecraft.getInstance().player)return null;
        var profile=SoftBodyConfigManager.effectiveProfile();
        return profile==null?null:CharacterSkinCache.resolve(profile.skin());
    }
    @Inject(method="getSkinTextureLocation",at=@At("HEAD"),cancellable=true)
    private void siliconephysics$texture(CallbackInfoReturnable<ResourceLocation> cir){
        var skin=siliconephysics$skin();if(skin!=null)cir.setReturnValue(skin.texture());
    }
    @Inject(method="getModelName",at=@At("HEAD"),cancellable=true)
    private void siliconephysics$model(CallbackInfoReturnable<String> cir){
        var skin=siliconephysics$skin();if(skin!=null)cir.setReturnValue(skin.model());
    }
}
