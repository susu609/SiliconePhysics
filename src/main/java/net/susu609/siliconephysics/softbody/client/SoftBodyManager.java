package net.susu609.siliconephysics.softbody.client;

import java.util.*;
import java.util.function.Function;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.simulation.*;
import net.susu609.siliconephysics.softbody.constraint.CollisionConstraint;
import net.susu609.siliconephysics.softbody.constraint.ContactConstraint;
/** Explicit lifecycle; call once per entity per frame, never from every render pass. */
public final class SoftBodyManager {
    public record State(SoftBodyInstance body,SimulationClock clock,ForceAccumulator forces){}
    private final Map<UUID,State> states=new HashMap<>();
    private final XPBDSolver solver=new XPBDSolver();
    public State enable(UUID id,SoftBodyTemplate template,Function<SoftBodyTemplate.Node,Vec3> pose){
        State state=new State(new SoftBodyInstance(template,pose),new SimulationClock(template.settings()),new ForceAccumulator(template.nodes().size()));
        states.put(id,state);return state;
    }
    public Optional<State> state(UUID id){return Optional.ofNullable(states.get(id));}
    public void advance(UUID id,double elapsed,Function<SoftBodyTemplate.Node,Vec3> pose,Vec3 acceleration,List<CollisionConstraint> collisions){
        advance(id,elapsed,pose,acceleration,collisions,null);
    }
    public void advance(UUID id,double elapsed,Function<SoftBodyTemplate.Node,Vec3> pose,Vec3 acceleration,List<CollisionConstraint> collisions,
                        Function<SoftBodyInstance,List<ContactConstraint>> provider){
        State s=states.get(id);if(s==null)return;
        s.body().updateTargets(pose);
        int steps=s.clock().advance(elapsed,()->solver.step(s.body(),s.forces(),acceleration,collisions,provider));
        if(steps>0)s.forces().clear();
    }
    public void disable(UUID id){states.remove(id);}
    public void clear(){states.clear();}
}
