package net.susu609.siliconephysics.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.susu609.siliconephysics.softbody.client.attachment.AttachmentRenderContext;

@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
    // Prepend the correction so vanilla's arm pivot, rotation and slim-hand offset are preserved.
    @Inject(method="translateToHand",at=@At("HEAD"))
    private void siliconephysics$followDeformedHand(HumanoidArm arm,PoseStack pose,CallbackInfo ci){
        AttachmentRenderContext.applyHand((PlayerModel<?>)(Object)this,arm,pose);
    }
}
