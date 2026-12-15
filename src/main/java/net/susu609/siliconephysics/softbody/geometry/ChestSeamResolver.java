package net.susu609.siliconephysics.softbody.geometry;

import java.util.ArrayList;
import java.util.List;
import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.geometry.ModelGeometry.Cube;

/** Rest-space seam placement and exact intersection for X-rotated cuboids. */
public final class ChestSeamResolver {
    private ChestSeamResolver(){}
    public static Vec3 direction(double degrees,boolean positiveZ){
        double a=Math.toRadians(degrees);
        return new Vec3(0,Math.sin(a),(positiveZ?1:-1)*Math.cos(a));
    }
    public static double penetration(double length,double depth,double ratio){return Math.min(length*ratio,depth*.35);}
    public static Vec3 outerOrigin(Vec3 anchor,double length,double innerTilt,double outerTilt,
                                   double depth,double ratio,boolean positiveZ){
        return anchor.add(direction(innerTilt,positiveZ).mul(length))
            .sub(direction(outerTilt,positiveZ).mul(penetration(length,depth,ratio)));
    }
    /** Clip B's YZ cross-section in A's normalized local frame; X is unchanged by either rotation. */
    public static double intersectionVolume(Cube a,Cube b){
        requireRect(a,b);
        if(a.volume()<=0||b.volume()<=0)return 0;
        double width=Math.min(a.max().x(),b.max().x())-Math.max(a.min().x(),b.min().x());
        if(width<=0)return 0;
        List<Vec3> p=intersectionSection(a,b);
        double area=0;
        for(int i=0;i<p.size();i++){
            Vec3 u=p.get(i),v=p.get((i+1)%p.size());area+=u.y()*v.z()-u.z()*v.y();
        }
        return Math.min(Math.min(a.volume(),b.volume()),Math.abs(area)*.5*width*a.size().y()*a.size().z());
    }
    /** Vertices of the actual intersection prism in part-local coordinates. */
    public static List<Vec3> intersectionVertices(Cube a,Cube b){
        if(intersectionVolume(a,b)<=0)return List.of();
        double x0=(Math.max(a.min().x(),b.min().x())-a.min().x())/a.size().x();
        double x1=(Math.min(a.max().x(),b.max().x())-a.min().x())/a.size().x();
        List<Vec3> result=new ArrayList<>();
        for(Vec3 p:intersectionSection(a,b)){
            result.add(a.point(x0,p.y(),p.z()));result.add(a.point(x1,p.y(),p.z()));
        }
        return List.copyOf(result);
    }
    private static List<Vec3> intersectionSection(Cube a,Cube b){
        List<Vec3> p=List.of(a.inversePoint(b.point(0,0,0)),a.inversePoint(b.point(0,1,0)),
            a.inversePoint(b.point(0,1,1)),a.inversePoint(b.point(0,0,1)));
        for(int axis=1;axis<=2;axis++){
            p=clip(p,axis,0,true);p=clip(p,axis,1,false);
        }
        return p;
    }
    /** Triple intersection; all rotations are about X. Used for shared mass accounting. */
    public static double intersectionVolume(Cube a,Cube b,Cube c){
        requireRect(a,b,c);
        if(a.volume()<=0||b.volume()<=0||c.volume()<=0)return 0;
        double width=Math.min(a.max().x(),Math.min(b.max().x(),c.max().x()))
            -Math.max(a.min().x(),Math.max(b.min().x(),c.min().x()));
        if(width<=0)return 0;
        List<Vec3> p=intersectionSection(a,b);
        for(int axis=1;axis<=2;axis++){
            final int k=axis;
            p=clipDistance(p,q->coordinate(c.inversePoint(a.point(0,q.y(),q.z())),k));
            p=clipDistance(p,q->1-coordinate(c.inversePoint(a.point(0,q.y(),q.z())),k));
        }
        double area=0;
        for(int i=0;i<p.size();i++){
            Vec3 u=p.get(i),v=p.get((i+1)%p.size());area+=u.y()*v.z()-u.z()*v.y();
        }
        return Math.min(Math.min(a.volume(),Math.min(b.volume(),c.volume())),
            Math.abs(area)*.5*width*a.size().y()*a.size().z());
    }
    private static void requireRect(Cube... cubes){
        for(Cube c:cubes)if(c.wedge()!=null)throw new IllegalArgumentException("wedge uses boundary attachment, not overlap seams");
    }
    private static List<Vec3> clipDistance(List<Vec3> p,java.util.function.ToDoubleFunction<Vec3> distance){
        if(p.isEmpty())return p;
        List<Vec3> out=new ArrayList<>();Vec3 prev=p.get(p.size()-1);double d0=distance.applyAsDouble(prev);
        for(Vec3 next:p){
            double d1=distance.applyAsDouble(next);
            if((d0>=0)!=(d1>=0))out.add(prev.lerp(next,d0/(d0-d1)));
            if(d1>=0)out.add(next);
            prev=next;d0=d1;
        }
        return out;
    }
    private static double coordinate(Vec3 p,int axis){return axis==1?p.y():p.z();}
    private static List<Vec3> clip(List<Vec3> p,int axis,double bound,boolean lower){
        if(p.isEmpty())return p;
        List<Vec3> out=new ArrayList<>();Vec3 prev=p.get(p.size()-1);
        double d0=coordinate(prev,axis)-bound;
        for(Vec3 next:p){
            double d1=coordinate(next,axis)-bound;
            boolean in0=lower?d0>=0:d0<=0,in1=lower?d1>=0:d1<=0;
            if(in0!=in1)out.add(prev.lerp(next,d0/(d0-d1)));
            if(in1)out.add(next);
            prev=next;d0=d1;
        }
        return out;
    }
}
