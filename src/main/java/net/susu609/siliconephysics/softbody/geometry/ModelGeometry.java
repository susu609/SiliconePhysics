package net.susu609.siliconephysics.softbody.geometry;

import java.util.List;
import net.susu609.siliconephysics.softbody.core.Vec3;
/** Cuboids in part-local block units; a stable ID identifies each cube. */
public record ModelGeometry(List<Cube> cubes) {
    public ModelGeometry { cubes=List.copyOf(cubes); }
    public record Cube(String id,String part,Vec3 min,Vec3 max) {
        public Cube {
            if(id==null||part==null||!min.finite()||!max.finite()||max.x()<min.x()||max.y()<min.y()||max.z()<min.z())
                throw new IllegalArgumentException("invalid cube");
        }
        public Vec3 size(){return max.sub(min);}
        public double volume(){Vec3 s=size();return s.x()*s.y()*s.z();}
        public Vec3 point(double u,double v,double w) {
            Vec3 s=size();return min.add(new Vec3(s.x()*u,s.y()*v,s.z()*w));
        }
    }
}
