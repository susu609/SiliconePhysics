package net.susu609.siliconephysics.softbody.simulation;

import net.susu609.siliconephysics.softbody.core.Vec3;

/** Samples velocity on game ticks rather than dividing tick changes by render-frame time. */
public final class MotionSampler {
    private int tick=Integer.MIN_VALUE;
    private Vec3 velocity=Vec3.ZERO, acceleration=Vec3.ZERO;
    public void reset(){tick=Integer.MIN_VALUE;velocity=Vec3.ZERO;acceleration=Vec3.ZERO;}
    public Vec3 inertia(int nextTick,Vec3 nextVelocity,double yawDegrees){
        if(nextTick!=tick){
            int elapsed=nextTick-tick;
            acceleration=tick==Integer.MIN_VALUE||elapsed<=0||elapsed>4?Vec3.ZERO:
                nextVelocity.sub(velocity).mul(20.0/elapsed);
            velocity=nextVelocity;tick=nextTick;
        }
        double yaw=Math.toRadians(yawDegrees),c=Math.cos(yaw),s=Math.sin(yaw);
        // Inverse model-to-world rotation/axis flip, then negate world acceleration.
        Vec3 result=new Vec3(-acceleration.x()*c-acceleration.z()*s,acceleration.y(),
            -acceleration.x()*s+acceleration.z()*c);
        return clamp(result,40);
    }
    public static Vec3 gait(double phase,double speed,boolean onGround){
        if(!onGround)return Vec3.ZERO;
        double amplitude=Math.max(0,Math.min(1,speed)),p=phase*.6662;
        return new Vec3(3*Math.sin(p),18*Math.cos(2*p),3*Math.sin(2*p)).mul(amplitude);
    }
    public static Vec3 clamp(Vec3 v,double maximum){
        double length=v.length();
        return length>maximum?v.mul(maximum/length):v;
    }
}
