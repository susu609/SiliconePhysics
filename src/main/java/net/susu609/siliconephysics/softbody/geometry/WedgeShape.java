package net.susu609.siliconephysics.softbody.geometry;

import net.susu609.siliconephysics.softbody.core.Vec3;

/** A truncated right-triangle footprint with a finite root and planar faces. */
public record WedgeShape(double rootWidth,double rootHeight,double drop,boolean left,boolean positiveZ) {
    public WedgeShape {
        if(!Double.isFinite(rootWidth+rootHeight+drop)||rootWidth<=0||rootWidth>1||rootHeight<=0||rootHeight>1||drop<0)
            throw new IllegalArgumentException("invalid wedge");
    }
    private double t(double w){return positiveZ?w:1-w;}
    private double width(double t){return rootWidth+(1-rootWidth)*t;}
    private double height(double t){return rootHeight+(1-rootHeight)*t;}
    public Vec3 point(Vec3 min,Vec3 size,double u,double v,double w){
        double t=t(w),f=width(t),g=height(t);
        return min.add(new Vec3(size.x()*(left?u*f:1-(1-u)*f),drop*t+size.y()*v*g,size.z()*w));
    }
    public Vec3 inverse(Vec3 min,Vec3 size,Vec3 p){
        Vec3 q=p.sub(min);double w=q.z()/size.z(),t=Math.max(0,Math.min(1,t(w)));
        double x=q.x()/size.x(),f=width(t);
        return new Vec3(left?x/f:1-(1-x)/f,(q.y()-drop*t)/size.y()/height(t),w);
    }
    /** Integral of the linearly varying width times height. */
    public double volumeFactor(){
        double a=1-rootWidth,b=1-rootHeight;
        return rootWidth*rootHeight+(rootWidth*b+rootHeight*a)/2+a*b/3;
    }
    public double rear(){return positiveZ?0:1;}
}
