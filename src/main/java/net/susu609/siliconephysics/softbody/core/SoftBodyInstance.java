package net.susu609.siliconephysics.softbody.core;

import java.util.Arrays;
import java.util.function.Function;
public final class SoftBodyInstance {
    public final SoftBodyTemplate template;
    public final Vec3[] positions, previous, velocities, targets, poseOffsets;
    public final double[] inverseMass, lambdas, poseFollow;
    public SoftBodyInstance(SoftBodyTemplate template, Function<SoftBodyTemplate.Node,Vec3> pose) {
        this.template=template;
        int n=template.nodes().size();
        positions=new Vec3[n]; previous=new Vec3[n]; velocities=new Vec3[n]; targets=new Vec3[n]; poseOffsets=new Vec3[n]; poseFollow=new double[n];
        inverseMass=new double[n]; lambdas=new double[template.constraints().size()];
        for(int i=0;i<n;i++) inverseMass[i]=1/template.nodes().get(i).mass();
        updateTargets(pose); reset();
    }
    public void updateTargets(Function<SoftBodyTemplate.Node,Vec3> pose) {
        for(int i=0;i<targets.length;i++) {
            Vec3 target=pose.apply(template.nodes().get(i));
            if(target==null||!target.finite()) throw new IllegalArgumentException("invalid pose");
            targets[i]=target;
        }
    }
    public void reset() {
        System.arraycopy(targets,0,positions,0,targets.length);
        System.arraycopy(targets,0,previous,0,targets.length);
        Arrays.fill(velocities,Vec3.ZERO); Arrays.fill(poseOffsets,Vec3.ZERO); Arrays.fill(poseFollow,0); Arrays.fill(lambdas,0);
    }
    public Vec3 interpolated(int index,double alpha) {
        return previous[index].lerp(positions[index],Math.max(0,Math.min(1,alpha)));
    }
    public void rebase(Vec3 delta) {
        for(int i=0;i<positions.length;i++) {
            positions[i]=positions[i].sub(delta); previous[i]=previous[i].sub(delta); targets[i]=targets[i].sub(delta);
        }
    }
}
