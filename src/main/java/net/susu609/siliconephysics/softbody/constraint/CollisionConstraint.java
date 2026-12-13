package net.susu609.siliconephysics.softbody.constraint;

import net.susu609.siliconephysics.softbody.core.*;
/** Unilateral plane constraint; the caller supplies a normalized plane in simulation space. */
public record CollisionConstraint(int node,Vec3 normal,double offset,double compliance) implements Constraint {
    public CollisionConstraint {
        if(Math.abs(normal.length()-1)>1e-6) throw new IllegalArgumentException("unit normal required");
    }
    public double solve(SoftBodyInstance s,double dt,double lambda) {
        return Constraint.project(s,dt,lambda,compliance,s.positions[node].dot(normal)-offset,new int[]{node},new Vec3[]{normal},true);
    }
}
