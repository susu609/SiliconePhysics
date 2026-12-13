package net.susu609.siliconephysics.softbody.simulation;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.constraint.*;
public final class XPBDSolver {
    public void step(SoftBodyInstance b,ForceAccumulator forces,Vec3 acceleration,List<CollisionConstraint> collisions) {
        double dt=b.template.settings().stepSeconds();
        Arrays.fill(b.lambdas,0);
        double[] collisionLambdas=new double[collisions.size()];
        for(int i=0;i<b.positions.length;i++){
            double coefficient=b.template.nodes().get(i).damping();
            double damping=Math.exp(-(coefficient<0?b.template.material().damping():coefficient)*dt);
            b.previous[i]=b.positions[i];
            b.velocities[i]=b.velocities[i].mul(damping).add(acceleration.add(forces.get(i).mul(b.inverseMass[i])).mul(dt));
            b.positions[i]=b.positions[i].add(b.velocities[i].mul(dt));
        }
        var constraints=b.template.constraints();
        for(int iteration=0;iteration<b.template.settings().iterations();iteration++){
            for(int i=0;i<constraints.size();i++) b.lambdas[i]=constraints.get(i).solve(b,dt,b.lambdas[i]);
            for(int i=0;i<collisions.size();i++) collisionLambdas[i]=collisions.get(i).solve(b,dt,collisionLambdas[i]);
        }
        for(int i=0;i<b.positions.length;i++){
            if(!b.positions[i].finite()||b.positions[i].sub(b.targets[i]).length()>b.template.settings().resetDistance()){
                b.reset();return;
            }
            b.velocities[i]=b.positions[i].sub(b.previous[i]).mul(1/dt);
        }
    }
}
