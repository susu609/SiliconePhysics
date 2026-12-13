package net.susu609.siliconephysics.softbody.constraint;

import net.susu609.siliconephysics.softbody.core.*;

/** Couples a node to a weighted patch of another lattice, preserving animated rest offset. */
public final class SurfaceAttachmentConstraint implements Constraint {
    private final int[] ids;
    private final double[] coefficients;
    private final Vec3 axis;
    private final double compliance;

    public SurfaceAttachmentConstraint(int node, int[] parents, double[] weights, Vec3 axis, double compliance) {
        this(new int[]{node},new double[]{1},parents,weights,axis,compliance);
    }

    /** Couples two interpolated points, including seams with no coincident lattice nodes. */
    public SurfaceAttachmentConstraint(int[] children,double[] childWeights,int[] parents,double[] weights,
                                       Vec3 axis,double compliance) {
        validateBinding(children,childWeights);validateBinding(parents,weights);
        ids=new int[children.length+parents.length];
        coefficients=new double[ids.length];
        for(int i=0;i<children.length;i++){
            ids[i]=children[i];coefficients[i]=childWeights[i];
        }
        for(int i=0;i<parents.length;i++){
            for(int child:children)if(parents[i]==child)throw new IllegalArgumentException("attachment cannot bind to itself");
            ids[children.length+i]=parents[i];coefficients[children.length+i]=-weights[i];
        }
        if(Math.abs(axis.length()-1)>1e-6||!Double.isFinite(compliance)||compliance<0)
            throw new IllegalArgumentException("invalid attachment");
        this.axis=axis;this.compliance=compliance;
    }

    private static void validateBinding(int[] ids,double[] weights){
        if(ids.length==0||ids.length!=weights.length)throw new IllegalArgumentException("invalid binding");
        double sum=0;java.util.Set<Integer> seen=new java.util.HashSet<>();
        for(int i=0;i<ids.length;i++){
            if(ids[i]<0||!seen.add(ids[i])||!Double.isFinite(weights[i])||weights[i]<0)
                throw new IllegalArgumentException("invalid binding");
            sum+=weights[i];
        }
        if(Math.abs(sum-1)>1e-6)throw new IllegalArgumentException("binding weights must sum to one");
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
