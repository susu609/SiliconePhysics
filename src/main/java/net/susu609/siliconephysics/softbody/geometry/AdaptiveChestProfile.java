package net.susu609.siliconephysics.softbody.geometry;

/** Size in percent, angles in degrees, gaps in model pixels. */
public record AdaptiveChestProfile(double size,double threshold,double innerTilt,double outerTilt,
                                   double overlap,double innerGap,double outerGap) {
    public static final AdaptiveChestProfile DEFAULT=new AdaptiveChestProfile(100,100,57.5,20,.25,.1,.25);
    public AdaptiveChestProfile {
        range(size,0,300);range(threshold,80,200);range(innerTilt,20,70);range(outerTilt,0,45);
        range(overlap,.10,.70);range(innerGap,0,.5);range(outerGap,0,1);
    }
    private static void range(double v,double min,double max){
        if(!Double.isFinite(v)||v<min||v>max)throw new IllegalArgumentException("invalid adaptive profile");
    }
}
