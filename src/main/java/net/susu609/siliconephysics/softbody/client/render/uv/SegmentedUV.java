package net.susu609.siliconephysics.softbody.client.render.uv;

/** Bounded torso source and role-aware projection, in normalized front-face UVs. */
public final class SegmentedUV {
    public static final int DEFAULT_Y=1,DEFAULT_HEIGHT=5,MAX_END=9;
    public record Band(double min,double max){}
    public record Point(double u,double v){}
    private SegmentedUV(){}
    public static Band band(int y,int height,double texels){
        if(y<0||y>=MAX_END||height<1||y+height>MAX_END||!Double.isFinite(texels)||texels<1)
            throw new IllegalArgumentException("invalid chest source band");
        double end=Math.min(texels,MAX_END),start=Math.min(y,Math.max(0,end-1));
        double stop=Math.min(end,start+height);
        return new Band((start+.5)/texels,(stop-.5)/texels);
    }
    public static Point project(boolean inner,double torsoU,double torsoV,double localU,double localV,
                                double separationPixels,double uMin,double uMax,Band band){
        double u=clamp(torsoU,uMin,uMax),v=clamp(torsoV,band.min(),band.max());
        if(inner)return new Point(u,v);
        double t=clamp(separationPixels,0,1);t=t*t*(3-2*t);
        double a=uMin+(uMax-uMin)*clamp(localU,0,1);
        double b=band.min()+(band.max()-band.min())*clamp(localV,0,1);
        return new Point(u+(a-u)*t,v+(b-v)*t);
    }
    private static double clamp(double n,double lo,double hi){return Math.max(lo,Math.min(hi,n));}
}
