package net.susu609.siliconephysics.softbody.simulation;

import net.susu609.siliconephysics.softbody.core.*;

/** Convert bounded acceleration to force using each node's mass. */
public final class RegionalForceDistributor {
    private RegionalForceDistributor(){}
    public static void add(SoftBodyTemplate template,ForceAccumulator forces,int node,Vec3 acceleration){
        forces.add(node,acceleration.mul(template.nodes().get(node).mass()));
    }
}
