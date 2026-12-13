package net.susu609.siliconephysics.softbody.constraint;

import net.susu609.siliconephysics.softbody.core.*;
public interface Constraint {
    double solve(SoftBodyInstance b,double dt,double lambda);
    static double project(SoftBodyInstance b,double dt,double lambda,double compliance,
                          double value,int[] ids,Vec3[] gradients,boolean unilateral) {
        double alpha=compliance/(dt*dt), denom=alpha;
        for(int i=0;i<ids.length;i++) denom+=b.inverseMass[ids[i]]*gradients[i].dot(gradients[i]);
        if(denom<1e-15||!Double.isFinite(denom)) return lambda;
        double dl=(-value-alpha*lambda)/denom;
        if(unilateral) dl=Math.max(-lambda,dl);
        for(int i=0;i<ids.length;i++) {
            int id=ids[i];
            b.positions[id]=b.positions[id].add(gradients[i].mul(b.inverseMass[id]*dl));
        }
        return lambda+dl;
    }
}
