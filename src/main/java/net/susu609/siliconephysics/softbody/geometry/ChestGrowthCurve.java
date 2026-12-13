package net.susu609.siliconephysics.softbody.geometry;

/** V4 proposed shape policy, independent of Minecraft and the physics solver. */
public final class ChestGrowthCurve {
    public record Shape(double width,double height,double depth,double pitch,double extension){}
    private ChestGrowthCurve(){}
    public static Shape at(double size,double aspect,double ratio,double threshold,double growth,double pitch){
        if(!Double.isFinite(size+aspect+ratio+threshold+growth+pitch)||size<0||size>14||aspect<.5||aspect>1.5
            ||ratio<.1||ratio>1||threshold<4||threshold>12||growth<.5||growth>1.5||pitch<0||pitch>45)
            throw new IllegalArgumentException("invalid growth parameters");
        if(size==0)return new Shape(0,0,0,0,0);
        double width=size<=4?2.8+.3*size:Math.min(6,4+.4*(size-4));
        double height=(size<=4?2+.5*size:size)*aspect;
        double depth=(size<=4?.2*size*size:size<=8?.8*size:6.4+.34*(size-8))*ratio/.8;
        double tilt=pitch*(size<=4?size/4:1-.4*Math.max(0,size-8)/6);
        // Very shallow forms should stay close to the torso surface.
        tilt=Math.min(tilt,Math.toDegrees(Math.atan2(depth,height))*.8);
        double extension=Math.min(depth*.75,.65*Math.max(0,size-threshold)*growth);
        return new Shape(width,height,depth,tilt,extension);
    }
}
