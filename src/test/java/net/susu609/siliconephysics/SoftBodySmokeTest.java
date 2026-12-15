package net.susu609.siliconephysics;

import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.geometry.*;
import net.susu609.siliconephysics.softbody.simulation.*;
import net.susu609.siliconephysics.softbody.constraint.*;
import net.susu609.siliconephysics.softbody.client.render.*;
import net.susu609.siliconephysics.softbody.client.attachment.*;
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
        RotatedCuboidTest.run();
        AdaptiveChestGeometryTest.run();
        AdaptiveChestPhysicsTest.run();
        AdaptiveChestMeshTest.run();
        AdaptiveChestConfigTest.run();
        PixelChestV3Test.run();
        SidePanelLayoutTest.run();
        ConfigOrbitCameraTest.run();
        BodyMorphLayoutTest.run();
        SegmentedUVTest.run();
        ChestJiggleTest.run();
        ChestAspectTest.run();
        WedgeShapeTest.run();
        WedgeVolumeTest.run();
        WedgeLatticeTest.run();
        WedgeIntegrationTest.run();
        CollisionBoundsTest.run();
        WorldContactTest.run();
        OptimizationPolicyTest.run();
        ChestContactPriorityTest.run();
        SelfCollisionTest.run();
        CharacterUiTest.run();
        try{LocalSkinLibraryTest.run();}catch(java.io.IOException ex){throw new AssertionError("local skin regression",ex);}
        try{CharacterStoreTest.run();}catch(java.io.IOException ex){throw new AssertionError("character store regression",ex);}
        adaptiveChest();
        configuration();
        jointAndRegionalMotion();
        heldItemAttachment();
        animationMotion();
        System.out.println("SoftBody smoke test passed: "+metrics);
    }
    static void animationMotion(){
        var neutral=new AnimationMotionSampler.Pose(new Vec3(0,.6,0),new Vec3(0,.6,0),
            new Vec3(.12,.2,-.125),new Vec3(-.12,.2,-.125),0);
        var sampler=new AnimationMotionSampler();
        var none=AnimationMotionSampler.Use.NONE;
        check(sampler.sample(0,neutral,none,.05).equals(AnimationMotionState.ZERO),"first animation sample");
        for(int i=1;i<=6;i++)sampler.sample(i/60.0,neutral,none,.05);
        var swing=new AnimationMotionSampler.Pose(neutral.leftArm(),new Vec3(0,.2,-.55),
            neutral.leftTorso(),neutral.rightTorso(),0);
        var state=sampler.sample(7/60.0,swing,none,.05);
        check(state.rightArm().length()>0,"swing produces acceleration at rest");
        check(state.forSide(false,.35,1,0).length()>state.forSide(true,.35,1,0).length(),"same-side transfer");
        check(state.equals(sampler.sample(7/60.0,swing,none,.05)),"duplicate render sample");
        var bow=new AnimationMotionSampler.Use("BOW",false,20);
        for(int i=8;i<=120;i++)state=sampler.sample(i/60.0,swing,bow,.05);
        check(state.rightArm().length()<.001,"held pose settles");
        state=sampler.sample(121/60.0,swing,none,.05);
        check(state.release().length()>1,"charged-use end response");
        double release=state.release().length();
        state=sampler.sample(122/60.0,swing,none,.05);
        check(state.release().length()<release,"release is not retriggered");
        for(int i=123;i<=240;i++)state=sampler.sample(i/60.0,swing,none,.05);
        check(state.release().length()<.001,"release decays");
        sampler.reset();
        sampler.sample(0,neutral,none,.05);
        sampler.sample(1/60.0,neutral,none,.05);
        var turn=new AnimationMotionSampler.Pose(neutral.leftArm(),neutral.rightArm(),
            neutral.leftTorso(),neutral.rightTorso(),20);
        state=sampler.sample(2/60.0,turn,none,.05);
        check(state.leftTorso().length()>0&&state.rightTorso().length()>0,"rotation response");
        check(state.rightArm().length()<1e-9,"rotation is not duplicated as arm motion");
        check(sampler.sample(2,turn,none,.05).equals(AnimationMotionState.ZERO),"long render gap resets history");
        // A continuously sampled animation must remain bounded at different frame rates.
        for(int fps:List.of(30,60,144)){
            sampler.reset();
            double peak=0;
            for(int i=0;i<=fps;i++){
                double t=i/(double)fps,a=Math.sin(t*2*Math.PI);
                var moving=new AnimationMotionSampler.Pose(neutral.leftArm(),new Vec3(0,.6*Math.cos(a),.6*Math.sin(a)),
                    neutral.leftTorso(),neutral.rightTorso(),0);
                peak=Math.max(peak,sampler.sample(t,moving,none,.05).rightArm().length());
            }
            check(peak>1&&peak<=160.000001,"bounded response at "+fps+" FPS");
        }
        var cube=new ModelGeometry.Cube("regional","body",Vec3.ZERO,new Vec3(.2,.2,.2));
        var template=new LatticeGenerator().generate(new ModelGeometry(List.of(cube)),SoftBodyMaterial.SILICONE,SoftBodySettings.DEFAULT).template();
        var forces=new ForceAccumulator(template.nodes().size());
        Vec3 acceleration=new Vec3(1,2,3);
        RegionalForceDistributor.add(template,forces,0,acceleration);
        check(forces.get(0).mul(1/template.nodes().get(0).mass()).sub(acceleration).length()<1e-9,"regional force mass scaling");
    }
    static void heldItemAttachment(){
        // Both standard and slim arm sizes must give identity at rest.
        for(double width:List.of(.25,.1875)){
            var cube=new ModelGeometry.Cube("arm","rightArm",new Vec3(-width/2,-.125,-.125),new Vec3(width/2,.625,.125));
            var result=new LatticeGenerator().generate(new ModelGeometry(List.of(cube)),SoftBodyMaterial.SILICONE,SoftBodySettings.DEFAULT);
            var binding=AttachmentBinding.hand(cube,result.grids().get(cube.id()));
            var body=new SoftBodyInstance(result.template(),SoftBodyTemplate.Node::local);
            Vec3 grip=cube.point(.5,1,.5),probe=new Vec3(.12,.31,-.24);
            var identity=binding.resolve(body,1,p->p).orElseThrow();
            check(identity.transform(probe).sub(probe).length()<1e-9,"attachment rest identity");
            Vec3 translation=new Vec3(.2,-.1,.04);
            java.util.function.Function<Vec3,Vec3> rigid=p->new Vec3(-p.y(),p.x(),p.z()).add(translation);
            for(int i=0;i<body.positions.length;i++)body.positions[i]=rigid.apply(body.positions[i]);
            var correction=binding.resolve(body,1,p->p).orElseThrow();
            check(correction.transform(grip).sub(rigid.apply(grip)).length()<1e-9,"grip position");
            check(correction.transform(probe).sub(rigid.apply(probe)).length()<1e-9,"grip rotation and offset");
            check(Math.abs(correction.transform(probe).sub(correction.transform(grip)).length()-probe.sub(grip).length())<1e-9,"rigid item length");
            var half=binding.resolve(body,.5,p->p).orElseThrow();
            check(half.transform(grip).sub(grip.lerp(rigid.apply(grip),.5)).length()<1e-9,"shared interpolation");
            // An animated arm without soft-body offset must not be corrected twice.
            var matching=binding.resolve(body,1,rigid).orElseThrow();
            check(matching.transform(probe).sub(probe).length()<1e-9,"no double animation");
            Arrays.fill(body.positions,Vec3.ZERO);
            check(binding.resolve(body,1,p->p).isEmpty(),"collapsed frame falls back to vanilla");
        }
    }
    static void jointAndRegionalMotion(){
        var config=new net.susu609.siliconephysics.softbody.config.SoftBodyConfig();
        var material=config.material();
        var torso=new ModelGeometry.Cube("torso","body",new Vec3(-.25,0,-.125),new Vec3(.25,.75,.125));
        var head=new ModelGeometry.Cube("head","head",new Vec3(-.25,-.5,-.25),new Vec3(.25,0,.25));
        var chest=BreastModelBox.fit(torso,config.front(),config.profile()).get(0);
        var region=new LatticeGenerator.Region(config.chestMaterial(),3);
        var lattice=new LatticeGenerator().generate(new ModelGeometry(List.of(torso,head,chest.cube())),
            material,config.settings(),Map.of(chest.cube().id(),region));
        var parent=lattice.grids().get(torso.id());
        var neck=lattice.grids().get(head.id());
        var cg=lattice.grids().get(chest.cube().id());
        check(cg.nx()>=3&&cg.ny()>=3&&cg.nz()>=3,"regional resolution");
        var original=lattice.template();
        var constraints=new ArrayList<Constraint>(original.constraints());
        var joints=JointSurfaceBuilder.connect(head,neck,torso,parent,Vec3.ZERO,p->p,0);
        check(joints.size()==3*neck.nx()*neck.nz(),"neck patch covers bottom face");
        constraints.addAll(joints);
        constraints.addAll(chest.attachments(cg,parent,1e-8));
        var body=new SoftBodyInstance(new SoftBodyTemplate(original.nodes(),constraints,material,config.settings()),SoftBodyTemplate.Node::local);
        check(body.template.nodes().get(cg.start()).damping()<material.damping(),"regional damping");
        check(config.chestMaterial().stretchCompliance()>material.stretchCompliance(),"regional stretch softness");
        check(config.chestMaterial().poseCompliance()>material.poseCompliance(),"regional pose softness");
        int center=neck.index(neck.nx()/2,neck.ny()-1,neck.nz()/2);
        Vec3 centerLocal=body.targets[center];
        var binding=MeshBinding.at(parent,(centerLocal.x()-torso.min().x())/torso.size().x(),0,
            (centerLocal.z()-torso.min().z())/torso.size().z());
        for(int i=0;i<neck.nx()*neck.ny()*neck.nz();i++)body.velocities[neck.start()+i]=new Vec3(0,-2,0);
        var solver=new XPBDSolver();var forces=new ForceAccumulator(body.positions.length);
        solver.step(body,forces,Vec3.ZERO,List.of());
        Vec3 expected=body.targets[center].sub(new Vec3(centerLocal.x(),0,Math.max(-.125,Math.min(.125,centerLocal.z()))));
        double seam=body.positions[center].sub(binding.sample(body,1)).sub(expected).length();
        check(seam<.025,"neck seam under impulse: "+seam);
        var sampler=new MotionSampler();
        check(sampler.inertia(10,Vec3.ZERO,0).equals(Vec3.ZERO),"first motion sample");
        Vec3 a=sampler.inertia(11,new Vec3(1,0,0),0);
        Vec3 sameTick=sampler.inertia(11,new Vec3(1,0,0),0);
        check(a.equals(sameTick)&&a.x()<0,"tick-stable opposing inertia");
        check(MotionSampler.gait(0,1,true).y()>0&&MotionSampler.gait(2.36,1,true).y()<0,"alternating gait");
        check(MotionSampler.gait(0,1,false).equals(Vec3.ZERO),"no airborne gait");
        System.out.println("Regional motion test: neck seam="+seam+", chest nodes="+cg.nx()*cg.ny()*cg.nz());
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
