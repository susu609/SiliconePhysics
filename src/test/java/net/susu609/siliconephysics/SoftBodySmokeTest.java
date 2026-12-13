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
        adaptiveChest();
        configuration();
        System.out.println("SoftBody smoke test passed: "+metrics);
    }
    static void configuration(){
        var config=new net.susu609.siliconephysics.softbody.config.SoftBodyConfig();
        var defaults=new net.susu609.siliconephysics.softbody.config.SoftBodyConfig(config);
        check(config.settings().equals(SoftBodySettings.DEFAULT),"config settings defaults");
        check(Math.abs(config.material().density()-SoftBodyMaterial.SILICONE.density())<1e-9,"density default");
        check(Math.abs(config.material().poseCompliance()-SoftBodyMaterial.SILICONE.poseCompliance())<1e-12,"pose compliance default");
        check(config.profile().equals(BreastModelBox.Profile.DEFAULT),"chest profile defaults");
        var gap=net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Option.GAP;
        var width=net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Option.WIDTH;
        var top=net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Option.TOP;
        var height=net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Option.HEIGHT;
        var metrics=net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Option.METRICS;
        config.set(metrics,0);
        check(config.sameTemplate(defaults),"debug changes preserve template");
        config.set(gap,20);config.set(width,47);
        check(config.get(width)==40,"width bound");
        config.set(top,66);config.set(height,88);
        check(config.get(height)==34,"height bound");
        config.profile();
        check(!config.sameTemplate(defaults),"geometry changes invalidate template");
        config.reset(net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Tab.BODY);
        check(config.profile().equals(defaults.profile()),"profile reset");
        check(defaults.on(metrics),"snapshot independent");
    }
    static void adaptiveChest(){
        var profile=BreastModelBox.Profile.DEFAULT;
        for(var size:List.of(new Vec3(.5,.75,.25),new Vec3(.75,1,.375))){
            var torso=new ModelGeometry.Cube("torso","body",new Vec3(-.25,0,-.125),new Vec3(-.25,0,-.125).add(size));
            for(var front:BreastModelBox.Front.values()){
                var boxes=BreastModelBox.fit(torso,front,profile);
                check(boxes.size()==2,"paired boxes");
                var a=boxes.get(0).cube();var b=boxes.get(1).cube();
                check(Math.abs(a.size().x()-size.x()*profile.width())<1e-9,"adaptive width");
                check(Math.abs(a.size().y()-size.y()*profile.height())<1e-9,"adaptive height");
                check(Math.abs(a.size().z()-size.z()*profile.depth())<1e-9,"adaptive depth");
                check(Math.abs(b.min().x()-a.max().x()-size.x()*profile.gap())<1e-9,"center gap");
                check(Math.abs(front==BreastModelBox.Front.NEGATIVE_Z?a.max().z()-torso.min().z():a.min().z()-torso.max().z())<1e-9,"rear contact");
                var generated=new LatticeGenerator().generate(new ModelGeometry(List.of(torso,a,b)),SoftBodyMaterial.SILICONE,SoftBodySettings.DEFAULT);
                var original=generated.template();
                var constraints=new ArrayList<Constraint>(original.constraints());
                for(var box:boxes){
                    var own=generated.grids().get(box.cube().id());
                    var attach=box.attachments(own,generated.grids().get(torso.id()),1e-8);
                    check(attach.size()==own.nx()*own.ny()*3,"rear attachment count");
                    constraints.addAll(attach);
                    double z=front==BreastModelBox.Front.NEGATIVE_Z?0:1;
                    var face=List.of(new MeshGenerator.Corner(new Vec3(0,0,z),.2,.3),new MeshGenerator.Corner(new Vec3(0,1,z),.2,.7),
                        new MeshGenerator.Corner(new Vec3(1,1,z),.6,.7),new MeshGenerator.Corner(new Vec3(1,0,z),.6,.3));
                    var faces=box.faces(List.of(face));
                    check(faces.size()==5,"no hidden rear surface");
                    for(var quad:faces)for(var corner:quad)
                        check(corner.u()>=.2-1e-9&&corner.u()<=.6+1e-9&&corner.v()>=.3-1e-9&&corner.v()<=.7+1e-9,"projected UV");
                }
                var t=new SoftBodyTemplate(original.nodes(),constraints,original.material(),original.settings());
                var state=new SoftBodyInstance(t,SoftBodyTemplate.Node::local);
                var solver=new XPBDSolver();var forces=new ForceAccumulator(state.positions.length);
                var grid=generated.grids().get(a.id());
                int rear=front==BreastModelBox.Front.NEGATIVE_Z?grid.nz()-1:0;
                state.positions[grid.index(0,0,rear)]=state.positions[grid.index(0,0,rear)].add(new Vec3(0,.05,0));
                for(int step=0;step<120;step++)solver.step(state,forces,Vec3.ZERO,List.of());
                check(new SoftBodyDebugRenderer().metrics(state).maxPoseError()<.02,"attached shape recovery");
            }
        }
    }
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
}
