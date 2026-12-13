package net.susu609.siliconephysics.softbody.geometry;

import java.util.ArrayList;
import java.util.List;
import net.susu609.siliconephysics.softbody.core.Vec3;

/** Cuboids in part-local block units; a stable ID identifies each cube. */
public record ModelGeometry(List<Cube> cubes) {
    public ModelGeometry { cubes=List.copyOf(cubes); }

    /** min/max are unrotated bounds, not a world-aligned bounding box.
     * The pivot is in the same part-local frame. Positive X rotation follows
     * the right-hand rule: +Y rotates toward +Z. Dimensions stay unrotated.
     */
    public record Cube(String id,String part,Vec3 min,Vec3 max,Vec3 pivot,double rotationXDegrees) {
        public Cube(String id,String part,Vec3 min,Vec3 max){
            this(id,part,min,max,Vec3.ZERO,0);
        }
        public Cube {
            if(id==null||part==null||min==null||max==null||pivot==null
                ||!min.finite()||!max.finite()||!pivot.finite()||!Double.isFinite(rotationXDegrees)
                ||max.x()<min.x()||max.y()<min.y()||max.z()<min.z())
                throw new IllegalArgumentException("invalid cube");
            Vec3 size=max.sub(min);
            if(!size.finite()||!Double.isFinite(size.x()*size.y()*size.z()))
                throw new IllegalArgumentException("invalid cube dimensions");
            rotationXDegrees=Math.IEEEremainder(rotationXDegrees,360);
            if(rotationXDegrees==0){
                rotationXDegrees=0;
                pivot=Vec3.ZERO;
            }else if(rotationXDegrees==-180){
                rotationXDegrees=180;
            }
        }
        public Vec3 size(){return max.sub(min);}
        public double volume(){Vec3 s=size();return s.x()*s.y()*s.z();}

        /** Unrotated part-local point to rotated part-local point. */
        public Vec3 rotatePoint(Vec3 point){return rotate(point,rotationXDegrees);}
        /** Rotated part-local point to unrotated part-local point. */
        public Vec3 unrotatePoint(Vec3 point){return rotate(point,-rotationXDegrees);}
        private Vec3 rotate(Vec3 point,double degrees){
            if(degrees==0)return point;
            double angle=Math.toRadians(degrees),c=Math.cos(angle),s=Math.sin(angle);
            double y=point.y()-pivot.y(),z=point.z()-pivot.z();
            return new Vec3(point.x(),pivot.y()+y*c-z*s,pivot.z()+y*s+z*c);
        }
        public Vec3 point(double u,double v,double w) {
            Vec3 s=size();
            return rotatePoint(min.add(new Vec3(s.x()*u,s.y()*v,s.z()*w)));
        }
        /** Normalized coordinates, not clamped. A flat axis maps to zero. */
        public Vec3 inversePoint(Vec3 position){
            Vec3 q=unrotatePoint(position).sub(min),s=size();
            return new Vec3(ratio(q.x(),s.x()),ratio(q.y(),s.y()),ratio(q.z(),s.z()));
        }
        private static double ratio(double n,double d){return d==0?0:n/d;}

        /** Inclusive containment in unrotated bounds, with block-unit tolerance. */
        public boolean contains(Vec3 position){
            if(position==null||!position.finite())return false;
            Vec3 q=unrotatePoint(position);
            double e=1e-9;
            return q.x()>=min.x()-e&&q.x()<=max.x()+e
                &&q.y()>=min.y()-e&&q.y()<=max.y()+e
                &&q.z()>=min.z()-e&&q.z()<=max.z()+e;
        }
        /** Eight rotated corners, ordered by z, y, x (x varies fastest). */
        public List<Vec3> corners(){
            List<Vec3> result=new ArrayList<>(8);
            for(int z=0;z<2;z++)for(int y=0;y<2;y++)for(int x=0;x<2;x++)
                result.add(point(x,y,z));
            return List.copyOf(result);
        }
    }
}
