package net.susu609.siliconephysics.softbody.simulation;

import net.susu609.siliconephysics.softbody.core.*;
/** Translation-only origin; axes remain world-aligned. */
public final class SimulationSpace {
    private Vec3 origin;
    public SimulationSpace(Vec3 origin){this.origin=origin;}
    public Vec3 toLocal(Vec3 world){return world.sub(origin);}
    public Vec3 toWorld(Vec3 local){return local.add(origin);}
    public boolean moveOrigin(Vec3 next,SoftBodyInstance body){
        Vec3 delta=next.sub(origin);origin=next;body.rebase(delta);
        return delta.length()>body.template.settings().resetDistance();
    }
}
