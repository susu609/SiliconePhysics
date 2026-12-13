package net.susu609.siliconephysics.softbody.constraint;

import net.susu609.siliconephysics.softbody.core.*;
/** Preserves relative animated displacement, not a rigid bind-pose distance. */
public record JointConstraint(int a,int b,double compliance) implements Constraint {
    public double solve(SoftBodyInstance s,double dt,double lambda) {
        Vec3 delta=s.positions[a].sub(s.positions[b]).sub(s.targets[a].sub(s.targets[b]));
        double l=delta.length(); if(l<1e-10) return 0;
        Vec3 n=delta.mul(1/l);
        return Constraint.project(s,dt,lambda,compliance,l,new int[]{a,b},new Vec3[]{n,n.mul(-1)},false);
    }
}
