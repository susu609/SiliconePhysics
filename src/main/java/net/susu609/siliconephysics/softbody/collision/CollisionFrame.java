package net.susu609.siliconephysics.softbody.collision;

import net.susu609.siliconephysics.softbody.core.Vec3;

/** Affine simulation-to-world frame, independent of camera and Minecraft. */
public record CollisionFrame(Vec3 origin,Vec3 x,Vec3 y,Vec3 z) {
    public record Plane(Vec3 normal,double offset){}
    public CollisionFrame {
        if(!origin.finite()||!x.finite()||!y.finite()||!z.finite())throw new IllegalArgumentException("nonfinite frame");
    }
    public Vec3 world(Vec3 p){return origin.add(x.mul(p.x())).add(y.mul(p.y())).add(z.mul(p.z()));}
    public CollisionFrame interpolate(CollisionFrame b,double t){
        return new CollisionFrame(origin.lerp(b.origin,t),x.lerp(b.x,t),y.lerp(b.y,t),z.lerp(b.z,t));
    }
    /** Pull back a world-space plane into simulation coordinates. */
    public Plane plane(Vec3 normal,Vec3 point){
        Vec3 n=new Vec3(x.dot(normal),y.dot(normal),z.dot(normal));double len=n.length();
        if(len<1e-8)return null;
        return new Plane(n.mul(1/len),point.sub(origin).dot(normal)/len);
    }
}
