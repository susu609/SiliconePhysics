package net.susu609.siliconephysics.softbody.constraint;

import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.simulation.JiggleResponse;
public record PoseConstraint(int node,double compliance) implements Constraint {
    public double solve(SoftBodyInstance b,double dt,double lambda) {
        Vec3 delta=b.positions[node].sub(b.targets[node].add(b.poseOffsets[node])); double l=delta.length();
        if(l<1e-10) return 0;
        return Constraint.project(b,dt,lambda,JiggleResponse.compliance(compliance,b.poseFollow[node]),l,new int[]{node},new Vec3[]{delta.mul(1/l)},false);
    }
}
