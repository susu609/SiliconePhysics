package net.susu609.siliconephysics.softbody.collision;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.constraint.ContactConstraint;
import net.susu609.siliconephysics.softbody.constraint.ContactMobility;

/** Experimental discrete node/face-centroid vs deformed triangle contacts. */
public final class SurfaceContactGenerator {
    private static final double EPS=1e-9;
    private static final double[] CENTROID={1.0/3,1.0/3,1.0/3};
    private record Bounds(Vec3 min,Vec3 max){
        boolean contains(Vec3 p,double m){return p.x()>=min.x()-m&&p.x()<=max.x()+m&&p.y()>=min.y()-m&&p.y()<=max.y()+m&&p.z()>=min.z()-m&&p.z()<=max.z()+m;}
        boolean overlaps(Bounds b,double m){return min.x()<=b.max.x()+m&&max.x()+m>=b.min.x()&&min.y()<=b.max.y()+m&&max.y()+m>=b.min.y()&&min.z()<=b.max.z()+m&&max.z()+m>=b.min.z();}
    }
    private record Nearest(SurfaceRegion.Triangle triangle,Vec3 point,Vec3 normal,double[] weights,double distance2){}
    private record Hit(ContactConstraint constraint,double depth){}
    private SurfaceContactGenerator(){}
    public static List<ContactConstraint> detect(Vec3[] p,List<SurfaceRegion> regions,double margin,int maxPerPair){
        return detect(p,regions,margin,maxPerPair,CollisionBudget.FULL);
    }
    public static List<ContactConstraint> detect(Vec3[] p,List<SurfaceRegion> regions,double margin,int maxPerPair,CollisionBudget budget){
        if(!Double.isFinite(margin)||margin<0||maxPerPair<1||maxPerPair>64)throw new IllegalArgumentException("invalid contact limits");
        List<ContactConstraint> out=new ArrayList<>();List<Bounds> bounds=new ArrayList<>();
        for(var r:regions)bounds.add(bounds(p,r));
        for(int i=0;i<regions.size();i++)for(int j=i+1;j<regions.size();j++){
            var a=regions.get(i);var b=regions.get(j);
            if(!a.collides(b)||!bounds.get(i).overlaps(bounds.get(j),margin))continue;
            List<Hit> hits=new ArrayList<>();samples(p,a,b,bounds.get(j),margin,hits,budget);samples(p,b,a,bounds.get(i),margin,hits,budget);
            hits.sort(Comparator.comparingDouble(Hit::depth).reversed());
            hits.stream().limit(maxPerPair).forEach(h->out.add(h.constraint));
        }
        return out;
    }
    /** Bounded temporal sampling, not exact moving-triangle CCD. */
    public static List<ContactConstraint> interpolated(Vec3[] previous,Vec3[] current,List<SurfaceRegion> regions,double margin,int limit,boolean swept){
        return interpolated(previous,current,regions,margin,limit,swept,CollisionBudget.FULL);
    }
    public static List<ContactConstraint> interpolated(Vec3[] previous,Vec3[] current,List<SurfaceRegion> regions,double margin,int limit,boolean swept,CollisionBudget budget){
        List<ContactConstraint> out=new ArrayList<>(detect(current,regions,margin,limit,budget));
        if(swept){
            double travel=0;for(int i=0;i<current.length;i++)travel=Math.max(travel,current[i].sub(previous[i]).length());
            if(travel>Math.max(.015,margin*2)){
                Vec3[] sample=new Vec3[current.length];
                for(int sampleIndex=1;sampleIndex<=budget.temporalSamples();sampleIndex++){
                    double t=sampleIndex/(double)(budget.temporalSamples()+1);
                    for(int i=0;i<sample.length;i++)sample[i]=previous[i].lerp(current[i],t);
                    for(var hit:detect(sample,regions,margin,limit,budget))if(hit.separation(current)<-EPS)out.add(hit);
                }
            }
        }
        out.sort(Comparator.comparingDouble(c->c.separation(current)));
        return out.stream().limit(128).toList();
    }
    private static Bounds bounds(Vec3[] p,SurfaceRegion r){
        double x0=Double.POSITIVE_INFINITY,y0=x0,z0=x0,x1=-x0,y1=x1,z1=x1;
        for(int i:r.nodes()){Vec3 q=p[i];x0=Math.min(x0,q.x());y0=Math.min(y0,q.y());z0=Math.min(z0,q.z());x1=Math.max(x1,q.x());y1=Math.max(y1,q.y());z1=Math.max(z1,q.z());}
        return new Bounds(new Vec3(x0,y0,z0),new Vec3(x1,y1,z1));
    }
    private static boolean arm(SurfaceRegion.Group g){return g==SurfaceRegion.Group.LEFT_ARM||g==SurfaceRegion.Group.RIGHT_ARM;}
    private static void samples(Vec3[] p,SurfaceRegion a,SurfaceRegion b,Bounds bounds,double m,List<Hit> hits,CollisionBudget budget){
        double first=ContactMobility.side(arm(a.group()),SurfaceRegion.chest(b.group()));
        double second=ContactMobility.side(arm(b.group()),SurfaceRegion.chest(a.group()));
        int nodeStride=CollisionBudget.stride(a.nodes().size(),budget.nodes());
        int faceStride=CollisionBudget.stride(a.triangles().size(),budget.faces());
        for(int n=0;n<a.nodes().size();n+=nodeStride){
            int i=a.nodes().get(n);int[] ids={i};double[] w={1};
            if(a.sampleAgainst(b,ids,w))sample(p,ids,w,p[i],b,bounds,m,hits,first,second);
        }
        for(int n=0;n<a.triangles().size();n+=faceStride){
            var t=a.triangles().get(n);
            if(a.sampleAgainst(b,t.ids(),CENTROID))sample(p,t.ids(),CENTROID,p[t.a()].add(p[t.b()]).add(p[t.c()]).mul(1.0/3),b,bounds,m,hits,first,second);
        }
    }
    private static void sample(Vec3[] p,int[] ids,double[] w,Vec3 q,SurfaceRegion b,Bounds bounds,double m,List<Hit> hits,double first,double second){
        if(!q.finite()||!bounds.contains(q,m))return;
        Nearest best=null;double winding=0;
        for(var t:b.triangles()){
            Vec3 a=p[t.a()],v=p[t.b()],c=p[t.c()];
            var n=nearest(q,t,a,v,c);if(n!=null&&(best==null||n.distance2<best.distance2))best=n;
            winding+=solidAngle(a.sub(q),v.sub(q),c.sub(q));
        }
        if(best==null)return;
        double d=Math.sqrt(best.distance2);boolean inside=Math.abs(winding)>2*Math.PI&&d>EPS;
        double depth=inside?m+d:m-d;if(depth<=EPS)return;
        Vec3 normal=d<=EPS?best.normal:(inside?best.point.sub(q):q.sub(best.point)).mul(1/d);
        hits.add(new Hit(new ContactConstraint(ids,w,best.triangle.ids(),best.weights,normal,m).withMobility(first,second),depth));
    }
    private static double solidAngle(Vec3 a,Vec3 b,Vec3 c){
        double x=a.length(),y=b.length(),z=c.length();if(Math.min(x,Math.min(y,z))<EPS)return 0;
        return 2*Math.atan2(a.dot(b.cross(c)),x*y*z+a.dot(b)*z+b.dot(c)*x+c.dot(a)*y);
    }
    private static Nearest nearest(Vec3 p,SurfaceRegion.Triangle t,Vec3 a,Vec3 b,Vec3 c){
        Vec3 ab=b.sub(a),ac=c.sub(a),cross=ab.cross(ac);double len=cross.length();if(len<EPS*EPS)return null;
        Vec3 n=cross.mul(1/len),v=p.sub(a);double aa=ab.dot(ab),bb=ab.dot(ac),cc=ac.dot(ac),det=aa*cc-bb*bb;
        if(det<=1e-24)return null;
        double u=(cc*v.dot(ab)-bb*v.dot(ac))/det,w=(aa*v.dot(ac)-bb*v.dot(ab))/det;
        if(u>=0&&w>=0&&u+w<=1)return result(p,t,n,a.add(ab.mul(u)).add(ac.mul(w)),new double[]{1-u-w,u,w});
        Nearest best=null;Vec3[] vertices={a,b,c};
        for(int i=0;i<3;i++){
            int j=(i+1)%3;Vec3 start=vertices[i],edge=vertices[j].sub(start);double len2=edge.dot(edge);
            double f=len2<1e-24?0:Math.max(0,Math.min(1,p.sub(start).dot(edge)/len2));
            double[] weights=new double[3];weights[i]=1-f;weights[j]=f;
            var q=result(p,t,n,start.add(edge.mul(f)),weights);if(best==null||q.distance2<best.distance2)best=q;
        }
        return best;
    }
    private static Nearest result(Vec3 p,SurfaceRegion.Triangle t,Vec3 n,Vec3 q,double[] w){Vec3 d=p.sub(q);return new Nearest(t,q,n,w,d.dot(d));}
}
