package net.susu609.siliconephysics.softbody.constraint;

import net.susu609.siliconephysics.softbody.core.*;

/** Couples a node to a weighted patch of another lattice, preserving animated rest offset. */
public final class SurfaceAttachmentConstraint implements Constraint {
    private final int[] ids;
    private final double[] coefficients;
    private final Vec3 axis;
    private final double compliance;

    public SurfaceAttachmentConstraint(int node, int[] parents, double[] weights, Vec3 axis, double compliance) {
        if(parents.length==0||parents.length!=weights.length)throw new IllegalArgumentException("invalid binding");
        ids=new int[parents.length+1];
        coefficients=new double[ids.length];
        ids[0]=node; coefficients[0]=1;
        for(int i=0;i<parents.length;i++){
            if(parents[i]==node)throw new IllegalArgumentException("attachment cannot bind to itself");
            ids[i+1]=parents[i];coefficients[i+1]=-weights[i];
        }
        if(Math.abs(axis.length()-1)>1e-6||!Double.isFinite(compliance)||compliance<0)
            throw new IllegalArgumentException("invalid attachment");
        this.axis=axis;this.compliance=compliance;
    }

    @Override public double solve(SoftBodyInstance body,double dt,double lambda){
        double value=0;
        Vec3[] gradients=new Vec3[ids.length];
        for(int i=0;i<ids.length;i++){
            int id=ids[i];
            value+=coefficients[i]*body.positions[id].sub(body.targets[id]).dot(axis);
            gradients[i]=axis.mul(coefficients[i]);
        }
        return Constraint.project(body,dt,lambda,compliance,value,ids,gradients,false);
    }
}
