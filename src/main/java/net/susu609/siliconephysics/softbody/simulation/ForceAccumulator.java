package net.susu609.siliconephysics.softbody.simulation;

import java.util.Arrays;
import net.susu609.siliconephysics.softbody.core.*;
public final class ForceAccumulator {
    private final Vec3[] forces;
    public ForceAccumulator(int count){forces=new Vec3[count];clear();}
    public void add(int node,Vec3 force){forces[node]=forces[node].add(force);}
    public Vec3 get(int node){return forces[node];}
    public void clear(){Arrays.fill(forces,Vec3.ZERO);}
}
