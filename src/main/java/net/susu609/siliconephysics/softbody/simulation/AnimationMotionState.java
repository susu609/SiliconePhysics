package net.susu609.siliconephysics.softbody.simulation;

import net.susu609.siliconephysics.softbody.core.Vec3;

/** Filtered model-space accelerations, separate from entity translation. */
public record AnimationMotionState(Vec3 leftArm,Vec3 rightArm,Vec3 leftTorso,Vec3 rightTorso,Vec3 release) {
    public static final AnimationMotionState ZERO=new AnimationMotionState(Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,Vec3.ZERO);
    public Vec3 forSide(boolean left,double armTransfer,double torsoTransfer,double releaseStrength){
        Vec3 arm=left?leftArm:rightArm,other=left?rightArm:leftArm;
        return arm.mul(.8).add(other.mul(.2)).mul(-armTransfer)
            .add((left?leftTorso:rightTorso).mul(-torsoTransfer)).add(release.mul(releaseStrength));
    }
}
