package net.susu609.siliconephysics;

import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.geometry.*;
import net.susu609.siliconephysics.softbody.simulation.*;
import net.susu609.siliconephysics.softbody.constraint.*;
import net.susu609.siliconephysics.softbody.client.render.*;
import net.susu609.siliconephysics.softbody.client.debug.SoftBodyDebugRenderer;
import java.util.*;

public final class SoftBodySmokeTest {
    public static void main(String[] args){
        var cube=new ModelGeometry.Cube("cube","root",Vec3.ZERO,new Vec3(.5,.5,.5));
        var result=new LatticeGenerator().generate(new ModelGeometry(List.of(cube)),SoftBodyMaterial.SILICONE,SoftBodySettings.DEFAULT);
        var template=result.template();
        check(template.nodes().size()==27,"node count");
        double mass=template.nodes().stream().mapToDouble(SoftBodyTemplate.Node::mass).sum();
        check(Math.abs(mass-137.5)<1e-8,"mass conservation");
        var body=new SoftBodyInstance(template,SoftBodyTemplate.Node::local);
        var solver=new XPBDSolver();var forces=new ForceAccumulator(body.positions.length);
        body.velocities[13]=new Vec3(0,3,0);
        for(int i=0;i<600;i++)solver.step(body,forces,Vec3.ZERO,List.of());
        var metrics=new SoftBodyDebugRenderer().metrics(body);
        check(metrics.maxPoseError()<.02,"pose recovery "+metrics);
        check(Math.abs(metrics.volumeRatio()-1)<.05,"volume recovery "+metrics);
        var binding=MeshBinding.at(result.grids().get("cube"),.3,.6,.2);
        check(binding.sample(body,1).sub(new Vec3(.15,.3,.1)).length()<.02,"mesh binding");
        var plane=new CollisionConstraint(0,new Vec3(0,1,0),.1,0);
        solver.step(body,forces,Vec3.ZERO,List.of(plane));
        check(body.positions[0].y()>=.1-1e-9,"plane collision");
        var clock=new SimulationClock(SoftBodySettings.DEFAULT);
        check(clock.advance(1.0,()->{})==8,"substep cap");
        System.out.println("SoftBody smoke test passed: "+metrics);
    }
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
}
