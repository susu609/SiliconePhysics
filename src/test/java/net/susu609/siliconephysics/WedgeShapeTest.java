package net.susu609.siliconephysics;

import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.geometry.*;

public final class WedgeShapeTest {
    public static void main(String[] args){run();}
    public static void run(){
        int cases=0,points=0;
        for(double half:new double[]{.15,.25,.4})for(double size:new double[]{.25,1,2,4,8,12,14})
            for(double root:new double[]{.1,.22,.5})for(double clearance:new double[]{0,.25,.6})
            for(boolean left:new boolean[]{false,true})for(boolean positive:new boolean[]{false,true}){
                var d=WedgeDimensions.fit(half,.4,.25/16,size/16,size/16,size/20,root,clearance,20);
                check(d.medial()>0&&d.medial()+d.rootWidth()<=half*(1-clearance)+1e-12,"root clearance");
                var s=new WedgeShape(d.rootWidth()/d.width(),d.rootHeight()/d.height(),d.drop(),left,positive);
                var min=new Vec3(left?d.medial():-d.medial()-d.width(),.05,positive?0:-d.depth());
                var dims=new Vec3(d.width(),d.height(),d.depth());
                for(double u:new double[]{0,.25,.5,.75,1})for(double v:new double[]{0,.5,1})for(double w:new double[]{0,.25,.5,.75,1}){
                    Vec3 q=new Vec3(u,v,w),p=s.point(min,dims,u,v,w);
                    check(s.inverse(min,dims,p).sub(q).length()<1e-9,"inverse");
                    check(left?p.x()>0:p.x()<0,"separate sides");points++;
                }
                Vec3 a=s.point(min,dims,0,0,s.rear()),b=s.point(min,dims,1,0,s.rear());
                near(Math.abs(b.x()-a.x()),d.rootWidth());near(a.z(),0);near(b.z(),0);
                near(a.y(),.05);check(s.volumeFactor()>0&&s.volumeFactor()<=1,"positive volume");
                // Verify the six faces are planar, including tapered side faces.
                for(int axis=0;axis<3;axis++)for(double side:new double[]{0,1}){
                    Vec3 p0=face(s,min,dims,axis,side,0,0),p1=face(s,min,dims,axis,side,1,0),p2=face(s,min,dims,axis,side,0,1);
                    Vec3 n=p1.sub(p0).cross(p2.sub(p0));
                    check(n.length()>0,"nondegenerate face");
                    near(face(s,min,dims,axis,side,1,1).sub(p0).dot(n)/n.length(),0);
                }
                cases++;
            }
        System.out.println("Wedge geometry: "+cases+" shapes, "+points+" inverse samples passed");
    }
    private static Vec3 face(WedgeShape s,Vec3 min,Vec3 size,int axis,double side,double u,double v){
        double[] p=new double[3];p[axis]=side;p[(axis+1)%3]=u;p[(axis+2)%3]=v;return s.point(min,size,p[0],p[1],p[2]);
    }
    private static void near(double a,double b){check(Math.abs(a-b)<1e-9,a+" != "+b);}
    private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
}
