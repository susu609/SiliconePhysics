package net.susu609.siliconephysics.softbody.collision;

import net.susu609.siliconephysics.softbody.core.Vec3;

/** Swept point versus a static AABB, including initial penetration recovery. */
public final class BlockSweep {
    private static final double EPS=1e-9;
    public record Box(Vec3 min,Vec3 max){
        public Box {
            if(!min.finite()||!max.finite()||min.x()>=max.x()||min.y()>=max.y()||min.z()>=max.z())
                throw new IllegalArgumentException("invalid block box");
        }
    }
    public record Hit(Vec3 normal,Vec3 point,double time,double depth){}
    private BlockSweep(){}
    public static Hit hit(Vec3 from,Vec3 to,Box box,double margin){
        if(!from.finite()||!to.finite()||!Double.isFinite(margin)||margin<0)return null;
        Vec3 lo=box.min().sub(new Vec3(margin,margin,margin)),hi=box.max().add(new Vec3(margin,margin,margin));
        boolean initial=inside(from,lo,hi),end=inside(to,lo,hi);
        if(initial){
            if(!end)return null; // allow escape from an initially embedded position
            double best=Double.POSITIVE_INFINITY;Vec3 normal=Vec3.ZERO,point=to;
            for(int a=0;a<3;a++)for(int side=0;side<2;side++){
                double d=side==0?axis(to,a)-axis(lo,a):axis(hi,a)-axis(to,a);
                if(d<best){best=d;normal=unit(a,side==0?-1:1);point=to.add(normal.mul(d));}
            }
            return best>EPS?new Hit(normal,point,0,best):null;
        }
        Vec3 delta=to.sub(from);double enter=0,exit=1;Vec3 normal=null;
        for(int a=0;a<3;a++){
            double p=axis(from,a),d=axis(delta,a),mn=axis(lo,a),mx=axis(hi,a);
            if(Math.abs(d)<EPS){if(p<=mn+EPS||p>=mx-EPS)return null;continue;}
            double t0=(mn-p)/d,t1=(mx-p)/d;Vec3 n=unit(a,d>0?-1:1);
            if(t0>t1){double swap=t0;t0=t1;t1=swap;}
            if(t0>=enter){enter=t0;normal=n;}exit=Math.min(exit,t1);
            if(enter>=exit-EPS)return null;
        }
        if(normal==null||enter>1||exit<0)return null;
        Vec3 point=from.lerp(to,enter);double depth=point.sub(to).dot(normal);
        return depth>EPS?new Hit(normal,point,enter,depth):null;
    }
    private static boolean inside(Vec3 p,Vec3 lo,Vec3 hi){
        return p.x()>lo.x()+EPS&&p.x()<hi.x()-EPS&&p.y()>lo.y()+EPS&&p.y()<hi.y()-EPS&&p.z()>lo.z()+EPS&&p.z()<hi.z()-EPS;
    }
    private static double axis(Vec3 p,int a){return a==0?p.x():a==1?p.y():p.z();}
    private static Vec3 unit(int a,double s){return new Vec3(a==0?s:0,a==1?s:0,a==2?s:0);}
}
