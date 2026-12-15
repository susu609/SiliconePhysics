package net.susu609.siliconephysics.softbody.simulation;

import net.susu609.siliconephysics.softbody.core.Vec3;

/** Size-independent coupling to the XPBD pose target, with fixed rear anchors. */
public final class JiggleResponse {
    private JiggleResponse(){}
    public static double weight(double response){return Math.sqrt(Math.max(0,Math.min(1,response)));}
    public static double compliance(double base,double follow){return base/(1+24*Math.max(0,Math.min(1,follow)));}
    public static Vec3 target(Vec3 acceleration,double limit,double amount){
        double n=acceleration.length();if(n<1e-12||limit<=0||amount<=0)return Vec3.ZERO;
        // Reserve headroom for intensity instead of clipping the driving signal early.
        double amplitude=limit*Math.min(1,amount/2)*(-Math.expm1(-n/3));
        return acceleration.mul(amplitude/n);
    }
}
