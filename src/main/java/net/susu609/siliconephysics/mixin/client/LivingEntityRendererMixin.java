package net.susu609.siliconephysics.mixin.client;

import com.mojang.blaze3d.vertex.*;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.susu609.siliconephysics.softbody.client.render.PlayerSoftBodyPreview;
import net.susu609.siliconephysics.softbody.client.attachment.AttachmentRenderContext;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @WrapMethod(method="render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V")
    private void siliconephysics$attachmentScope(LivingEntity entity,float yaw,float partialTick,
            PoseStack pose,MultiBufferSource buffers,int light,Operation<Void> original){
        try(var scope=AttachmentRenderContext.open(entity,pose)){
            original.call(entity,yaw,partialTick,pose,buffers,light);
        }
    }

    @WrapOperation(method="render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V"))
    private void siliconephysics$render(EntityModel<?> model,PoseStack pose,VertexConsumer vertices,int light,int overlay,
            float r,float g,float b,float a,Operation<Void> original,
            LivingEntity entity,float yaw,float partialTick,PoseStack originalPose,MultiBufferSource buffers,int packedLight){
        if(entity instanceof AbstractClientPlayer player&&model instanceof PlayerModel<?> pm
            &&PlayerSoftBodyPreview.render(player,pm,partialTick,pose,vertices,buffers,light,overlay,r,g,b,a))return;
        original.call(model,pose,vertices,light,overlay,r,g,b,a);
    }
}
