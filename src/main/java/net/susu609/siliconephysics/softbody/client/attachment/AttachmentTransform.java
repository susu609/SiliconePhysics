package net.susu609.siliconephysics.softbody.client.attachment;

import net.susu609.siliconephysics.softbody.core.Vec3;
import java.util.Optional;

/** Rigid model-space correction: deformed frame * inverse(animated frame). No scale or shear. */
public record AttachmentTransform(Vec3 translation, Vec3 x, Vec3 y, Vec3 z) {
    public record Frame(Vec3 origin, Vec3 x, Vec3 y, Vec3 z) {
        public static Optional<Frame> fromSamples(Vec3 origin,Vec3 left,Vec3 right,Vec3 proximal){
            if(!origin.finite()||!left.finite()||!right.finite()||!proximal.finite())return Optional.empty();
            Vec3 ey=origin.sub(proximal),ex=right.sub(left);
            double ly=ey.length();
            if(ly<1e-6)return Optional.empty();
            ey=ey.mul(1/ly);
            ex=ex.sub(ey.mul(ex.dot(ey)));
            double lx=ex.length();
            if(lx<1e-6)return Optional.empty();
            ex=ex.mul(1/lx);
            Vec3 ez=ex.cross(ey);
            return Optional.of(new Frame(origin,ex,ey,ez));
        }
        public Vec3 rotateTo(Frame target,Vec3 value){
            return target.x.mul(value.dot(x)).add(target.y.mul(value.dot(y))).add(target.z.mul(value.dot(z)));
        }
    }
    public static AttachmentTransform between(Frame animated,Frame deformed){
        Vec3 x=animated.rotateTo(deformed,new Vec3(1,0,0));
        Vec3 y=animated.rotateTo(deformed,new Vec3(0,1,0));
        Vec3 z=animated.rotateTo(deformed,new Vec3(0,0,1));
        Vec3 offset=deformed.origin().sub(animated.rotateTo(deformed,animated.origin()));
        return new AttachmentTransform(offset,x,y,z);
    }
    public Vec3 transform(Vec3 p){return translation.add(x.mul(p.x())).add(y.mul(p.y())).add(z.mul(p.z()));}
}
