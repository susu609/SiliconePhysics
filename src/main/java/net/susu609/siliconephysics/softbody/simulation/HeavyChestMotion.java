package net.susu609.siliconephysics.softbody.simulation;

import net.susu609.siliconephysics.softbody.core.*;

/** V3 tuning policy. The solver and the legacy material/force controls remain unchanged. */
public final class HeavyChestMotion {
    private HeavyChestMotion(){}
    public static SoftBodyMaterial material(SoftBodyMaterial base,double size,double firmness,double damping){
        double f=Math.max(0,Math.min(1,firmness));
        double scale=Math.max(1,Math.pow(size/4,2));
        double dampScale=1+.08*Math.max(0,size-8);
        return new SoftBodyMaterial(base.density(),base.stretchCompliance()*(1+16*(1-f))/scale,
            base.volumeCompliance(),base.poseCompliance()*(1+44*(1-f))/scale,
            base.jointCompliance(),base.damping()*damping*dampScale);
    }
    /** Additional acceleration relative to the existing whole-body inertia.
     * Rear nodes retain base inertia; exposed nodes smoothly approach a bounded response.
     */
    public static Vec3 regional(Vec3 inertia,Vec3 gait,Vec3 animation,double response,double weight,double bounce){
        double gain=Math.max(0,Math.min(1,response));
        Vec3 desired=inertia.mul(.5*weight).add(gait.mul(bounce)).add(animation.mul(.5));
        double length=desired.length();
        if(length>20)desired=desired.mul(20/length);
        return desired.sub(inertia).mul(gain);
    }
}
