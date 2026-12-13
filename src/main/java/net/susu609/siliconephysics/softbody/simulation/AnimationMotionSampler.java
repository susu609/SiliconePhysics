package net.susu609.siliconephysics.softbody.simulation;

import net.susu609.siliconephysics.softbody.core.Vec3;

/** Samples actual animated geometry; no dependency on Minecraft or a specific item class. */
public final class AnimationMotionSampler {
    public record Pose(Vec3 leftArm,Vec3 rightArm,Vec3 leftTorso,Vec3 rightTorso,double yawDegrees){}
    /** A charged-use end is only a visual hint, not evidence of a projectile spawn. */
    public record Use(String animation,boolean left,int ticks){
        public static final Use NONE=new Use("NONE",false,0);
        boolean charged(){return animation.equals("BOW")||animation.equals("SPEAR")||animation.equals("CROSSBOW");}
    }
    private static final class Track {
        Vec3 position,velocity=Vec3.ZERO,acceleration=Vec3.ZERO;
        boolean hasVelocity;
        void reset(Vec3 point){position=point;velocity=Vec3.ZERO;acceleration=Vec3.ZERO;hasVelocity=false;}
        Vec3 update(Vec3 point,double dt,double smoothing){
            Vec3 raw=MotionSampler.clamp(point.sub(position).mul(1/dt),12);
            position=point;
            double blend=smoothing<=0?1:-Math.expm1(-dt/smoothing);
            Vec3 next=velocity.lerp(raw,blend);
            Vec3 a=MotionSampler.clamp(next.sub(velocity).mul(1/dt),160);
            acceleration=acceleration.lerp(hasVelocity?a:Vec3.ZERO,blend);
            velocity=next;hasVelocity=true;
            return acceleration;
        }
    }
    private final Track leftArm=new Track(),rightArm=new Track(),leftTorso=new Track(),rightTorso=new Track();
    private double last=Double.NaN;
    private Use previous=Use.NONE;
    private Vec3 release=Vec3.ZERO;
    private AnimationMotionState state=AnimationMotionState.ZERO;
    public void reset(){last=Double.NaN;previous=Use.NONE;release=Vec3.ZERO;state=AnimationMotionState.ZERO;}
    /** Rotate into an entity-yaw-independent frame, without introducing world translation. */
    static Vec3 rotate(Vec3 v,double degrees){
        double a=Math.toRadians(degrees),c=Math.cos(a),s=Math.sin(a);
        return new Vec3(c*v.x()+s*v.z(),v.y(),-s*v.x()+c*v.z());
    }
    public AnimationMotionState sample(double time,Pose pose,Use use,double smoothing){
        double dt=time-last;
        if(!Double.isFinite(dt)||dt<0||dt>.20){
            reset();last=time;previous=use;
            leftArm.reset(pose.leftArm());rightArm.reset(pose.rightArm());
            leftTorso.reset(rotate(pose.leftTorso(),pose.yawDegrees()));
            rightTorso.reset(rotate(pose.rightTorso(),pose.yawDegrees()));
            return state;
        }
        // Avoid differencing duplicate passes or nearly identical partial-tick samples.
        if(dt<1.0/240)return state;
        last=time;
        release=release.mul(Math.exp(-dt/.075));
        if(previous.charged()&&previous.ticks()>=5&&(!use.animation().equals(previous.animation())||use.left()!=previous.left())){
            Vec3 arm=previous.left()?leftArm.position:rightArm.position;
            double length=arm.length();
            if(length>1e-6)release=release.add(arm.mul(-24/length));
            release=MotionSampler.clamp(release,35);
        }
        previous=use;
        Vec3 l=leftArm.update(pose.leftArm(),dt,smoothing),r=rightArm.update(pose.rightArm(),dt,smoothing);
        Vec3 tl=rotate(leftTorso.update(rotate(pose.leftTorso(),pose.yawDegrees()),dt,smoothing),-pose.yawDegrees());
        Vec3 tr=rotate(rightTorso.update(rotate(pose.rightTorso(),pose.yawDegrees()),dt,smoothing),-pose.yawDegrees());
        state=new AnimationMotionState(l,r,tl,tr,release);
        return state;
    }
}
