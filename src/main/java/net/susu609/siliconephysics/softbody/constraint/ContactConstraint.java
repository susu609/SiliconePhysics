package net.susu609.siliconephysics.softbody.constraint;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.*;

/** Hard unilateral contact between two weighted surface points. Normal points toward A's exterior. */
public final class ContactConstraint implements Constraint {
    private final int[] ids;
    private final double[] weights;
    private final Vec3[] gradients;
    private final Vec3 normal;
    private final double margin,friction;
    public ContactConstraint(int[] a,double[] wa,int[] b,double[] wb,Vec3 normal,double margin){
        this(a,wa,b,wb,normal,margin,0,false);
    }
    private ContactConstraint(int[] a,double[] wa,int[] b,double[] wb,Vec3 normal,double offset,double friction,boolean fixed){
        if(normal==null||!normal.finite()||Math.abs(normal.length()-1)>1e-6||!Double.isFinite(offset)||!fixed&&offset<0||!Double.isFinite(friction)||friction<0||friction>1)
            throw new IllegalArgumentException("invalid contact");
        validate(a,wa);if(!fixed)validate(b,wb);
        ids=new int[a.length+b.length];weights=new double[ids.length];gradients=new Vec3[ids.length];
        Set<Integer> used=new HashSet<>();this.normal=normal;this.margin=offset;this.friction=friction;
        for(int i=0;i<ids.length;i++){
            ids[i]=i<a.length?a[i]:b[i-a.length];weights[i]=i<a.length?wa[i]:-wb[i-a.length];
            if(!used.add(ids[i]))throw new IllegalArgumentException("overlapping contact indices");
            gradients[i]=normal.mul(weights[i]);
        }
    }
    public static ContactConstraint plane(int[] ids,double[] weights,Vec3 normal,double offset,double friction){
        return new ContactConstraint(ids,weights,new int[0],new double[0],normal,offset,friction,true);
    }
    public ContactConstraint withFriction(double value){
        // Preserve signed coefficients, including zero-weight entries, without reconstructing bindings.
        return new ContactConstraint(this,value);
    }
    private ContactConstraint(ContactConstraint source,double friction){
        if(!Double.isFinite(friction)||friction<0||friction>1)throw new IllegalArgumentException("friction");
        ids=source.ids;weights=source.weights;gradients=source.gradients;normal=source.normal;margin=source.margin;this.friction=friction;
    }
    private static void validate(int[] ids,double[] w){
        if(ids.length==0||ids.length!=w.length)throw new IllegalArgumentException("invalid contact binding");
        double sum=0;for(int i=0;i<w.length;i++){
            if(ids[i]<0||!Double.isFinite(w[i])||w[i]<0)throw new IllegalArgumentException("invalid contact weight");sum+=w[i];
        }
        if(Math.abs(sum-1)>1e-6)throw new IllegalArgumentException("contact weights must sum to one");
    }
    public double separation(Vec3[] positions){return relative(positions)-margin;}
    private double relative(Vec3[] values){
        double v=0;for(int i=0;i<ids.length;i++)v+=values[ids[i]].dot(normal)*weights[i];return v;
    }
    @Override public double solve(SoftBodyInstance s,double dt,double lambda){
        return Constraint.project(s,dt,lambda,0,separation(s.positions),ids,gradients,true);
    }
    /** Remove artificial normal bounce from positional correction; retain pre-contact separating speed. */
    public void dampVelocity(SoftBodyInstance s,Vec3[] predicted){
        double target=Math.max(0,relative(predicted)),now=relative(s.velocities),denom=0;
        for(int i=0;i<ids.length;i++)denom+=s.inverseMass[ids[i]]*weights[i]*weights[i];
        if(denom<=1e-15)return;
        double impulse=(target-now)/denom;
        for(int i=0;i<ids.length;i++)s.velocities[ids[i]]=s.velocities[ids[i]].add(gradients[i].mul(s.inverseMass[ids[i]]*impulse));
        if(friction>0){
            Vec3 relative=Vec3.ZERO;
            for(int i=0;i<ids.length;i++)relative=relative.add(s.velocities[ids[i]].mul(weights[i]));
            Vec3 tangent=relative.sub(normal.mul(relative.dot(normal)));double speed=tangent.length();
            double reduction=Math.min(speed,friction*(Math.abs(impulse)*denom+Math.max(0,-relative(predicted))));
            if(speed>1e-10&&reduction>0){
                Vec3 correction=tangent.mul(-reduction/(speed*denom));
                for(int i=0;i<ids.length;i++)s.velocities[ids[i]]=s.velocities[ids[i]].add(correction.mul(weights[i]*s.inverseMass[ids[i]]));
            }
        }
    }
}
