package net.susu609.siliconephysics.softbody.constraint;

import net.susu609.siliconephysics.softbody.core.*;
public record StretchConstraint(int a,int b,double restLength,double compliance) implements Constraint {
    public double solve(SoftBodyInstance s,double dt,double lambda) {
        Vec3 d=s.positions[a].sub(s.positions[b]); double length=d.length();
        if(length<1e-10) return lambda;
        Vec3 n=d.mul(1/length);
        return Constraint.project(s,dt,lambda,compliance,length-restLength,new int[]{a,b},new Vec3[]{n,n.mul(-1)},false);
    }
}
