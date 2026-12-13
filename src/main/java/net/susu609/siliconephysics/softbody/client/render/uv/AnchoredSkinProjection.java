package net.susu609.siliconephysics.softbody.client.render.uv;

/** Shared affine domain for all faces of one side. Inputs are rest-space coordinates. */
public final class AnchoredSkinProjection {
    public record Domain(double minX,double maxX,double minY,double maxY,double top){
        public Domain {
            if(!Double.isFinite(minX+maxX+minY+maxY+top)||maxX<minX||maxY<minY||top<0||top>1)
                throw new IllegalArgumentException("invalid UV domain");
        }
        public double u(double x,double lo,double hi){return lo+(hi-lo)*fraction(x,minX,maxX);}
        public double v(double y,double lo,double hi){return lo+(hi-lo)*fraction(y,minY,maxY);}
    }
    public record Band(double min,double max){}
    private AnchoredSkinProjection(){}
    /** Four texel rows near the attachment, with half-texel safety margins. */
    public static Band band(double top,double texels){
        if(!Double.isFinite(top+texels)||top<0||top>1||texels<1)throw new IllegalArgumentException("invalid skin band");
        double span=Math.min(1,4/texels),start=Math.min(top,1-span),inset=.5/texels;
        return new Band(start+inset,start+span-inset);
    }
    private static double fraction(double p,double lo,double hi){return hi-lo<1e-10?.5:(p-lo)/(hi-lo);}
}
