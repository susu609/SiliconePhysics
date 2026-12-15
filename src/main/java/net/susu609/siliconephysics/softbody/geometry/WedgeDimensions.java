package net.susu609.siliconephysics.softbody.geometry;

/** Root fits within its own torso half and reserves an arm-side strip. Units are blocks. */
public record WedgeDimensions(double medial,double rootWidth,double rootHeight,double width,double height,double depth,double drop) {
    public static WedgeDimensions fit(double halfTorso,double availableHeight,double gap,double width,double height,double depth,
                                      double rootRatio,double clearance,double tilt){
        if(!Double.isFinite(halfTorso+availableHeight+gap+width+height+depth+rootRatio+clearance+tilt)
            ||halfTorso<=0||availableHeight<=0||gap<0||width<=0||height<=0||depth<=0
            ||rootRatio<=0||rootRatio>1||clearance<0||clearance>=1||tilt<0||tilt>45)
            throw new IllegalArgumentException("invalid wedge dimensions");
        double edge=halfTorso*(1-clearance),minimumGap=Math.min(edge*.25,Math.max(gap/2,.03125/16));
        double medial=Math.max(minimumGap,(edge-width)/2);
        double root=Math.min(width*rootRatio,edge-medial);
        double rearHeight=Math.min(height,availableHeight);
        return new WedgeDimensions(medial,root,rearHeight,width,height,depth,depth*Math.tan(Math.toRadians(tilt)));
    }
}
