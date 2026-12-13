package net.susu609.siliconephysics.softbody.constraint;

import net.susu609.siliconephysics.softbody.core.*;
public record VolumeConstraint(int a,int b,int c,int d,double restVolume,double compliance) implements Constraint {
    public static double signedVolume(Vec3 a,Vec3 b,Vec3 c,Vec3 d) {
        return b.sub(a).dot(c.sub(a).cross(d.sub(a)))/6;
    }
    public double solve(SoftBodyInstance s,double dt,double lambda) {
        Vec3 ab=s.positions[b].sub(s.positions[a]), ac=s.positions[c].sub(s.positions[a]), ad=s.positions[d].sub(s.positions[a]);
        Vec3 gb=ac.cross(ad).mul(1.0/6), gc=ad.cross(ab).mul(1.0/6), gd=ab.cross(ac).mul(1.0/6);
        Vec3 ga=gb.add(gc).add(gd).mul(-1);
        double v=ab.dot(ac.cross(ad))/6;
        return Constraint.project(s,dt,lambda,compliance,v-restVolume,new int[]{a,b,c,d},new Vec3[]{ga,gb,gc,gd},false);
    }
}
