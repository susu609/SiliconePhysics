package net.susu609.siliconephysics.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import net.susu609.siliconephysics.softbody.client.gui.SoftBodyConfigScreen;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfigManager;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Option;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reposition only the world camera during a local F8 orbit session. */
@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow protected abstract void setRotation(float yaw,float pitch);
    @Shadow protected abstract void setPosition(double x,double y,double z);
    @Shadow protected abstract void move(double forward,double up,double right);
    @Invoker("getMaxZoom") protected abstract double siliconephysics$maxZoom(double distance);

    @Inject(method="setup",at=@At("TAIL"))
    private void siliconephysics$orbit(BlockGetter level,Entity entity,boolean detached,
                                        boolean mirrored,float partialTick,CallbackInfo ci){
        Minecraft mc=Minecraft.getInstance();
        if(!detached||entity!=mc.player||level!=mc.level||
            !(mc.screen instanceof SoftBodyConfigScreen screen))return;
        var view=screen.orbitView(entity);
        if(view==null)return;
        Vec3 feet=entity.getPosition(partialTick);
        // Aim at the actual body center, independent of head rotation.
        var config=SoftBodyConfigManager.current();
        double scale=config.on(Option.ENABLED)&&config.on(Option.PLAYER)?SoftBodyConfigManager.bodyMorph().height()/100.0:1;
        double centerY=feet.y+entity.getBbHeight()*.56*scale;
        setPosition(feet.x,centerY,feet.z);
        setRotation(view.yaw(),view.pitch());
        move(-siliconephysics$maxZoom(view.distance()),0,0);
    }
}
