package net.susu609.siliconephysics.softbody.geometry;

/** V2 compatibility profile or V3 absolute model-pixel profile. */
public record AdaptiveChestProfile(double size,double threshold,double innerTilt,double outerTilt,
                                   double overlap,double innerGap,double outerGap,
                                   boolean pixelMode,double aspect,double depthRatio,double innerGrowth,boolean growthMode) {
    public static final AdaptiveChestProfile DEFAULT=new AdaptiveChestProfile(100,100,57.5,20,.25,.1,.25);
    public static final AdaptiveChestProfile PIXEL_DEFAULT=pixels(4,8,57.5,20,.25,.1,.25,1,.8,1);
    public AdaptiveChestProfile(double size,double threshold,double innerTilt,double outerTilt,
            double overlap,double innerGap,double outerGap,boolean pixelMode,double aspect,double depthRatio,double innerGrowth){
        this(size,threshold,innerTilt,outerTilt,overlap,innerGap,outerGap,pixelMode,aspect,depthRatio,innerGrowth,false);
    }
    public AdaptiveChestProfile withGrowth(boolean enabled){
        return new AdaptiveChestProfile(size,threshold,innerTilt,outerTilt,overlap,innerGap,outerGap,
            pixelMode,aspect,depthRatio,innerGrowth,enabled);
    }
    public AdaptiveChestProfile(double size,double threshold,double innerTilt,double outerTilt,
                                double overlap,double innerGap,double outerGap){
        this(size,threshold,innerTilt,outerTilt,overlap,innerGap,outerGap,false,1,.8,1);
    }
    public static AdaptiveChestProfile pixels(double size,double threshold,double innerTilt,double outerTilt,
            double overlap,double innerGap,double outerGap,double aspect,double depthRatio,double innerGrowth){
        return new AdaptiveChestProfile(size,threshold,innerTilt,outerTilt,overlap,innerGap,outerGap,
            true,aspect,depthRatio,innerGrowth);
    }
    public AdaptiveChestProfile {
        if(growthMode&&!pixelMode)throw new IllegalArgumentException("growth requires pixel mode");
        range(size,0,pixelMode?14:300);range(threshold,pixelMode?4:80,pixelMode?12:200);
        range(innerTilt,20,70);range(outerTilt,0,45);range(overlap,.10,.70);
        range(innerGap,0,.5);range(outerGap,0,1);range(aspect,.5,1.5);
        range(depthRatio,.1,1);range(innerGrowth,.5,1.5);
    }
    private static void range(double v,double min,double max){
        if(!Double.isFinite(v)||v<min||v>max)throw new IllegalArgumentException("invalid adaptive profile");
    }
}
