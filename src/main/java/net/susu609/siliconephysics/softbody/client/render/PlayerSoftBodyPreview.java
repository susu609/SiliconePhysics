package net.susu609.siliconephysics.softbody.client.render;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.susu609.siliconephysics.softbody.config.*;
import net.susu609.siliconephysics.character.BodyMorphLayout;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Option;
import net.susu609.siliconephysics.softbody.client.debug.SoftBodyDebugRenderer;
import net.susu609.siliconephysics.softbody.client.debug.SoftBodyDebugLines;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.susu609.siliconephysics.softbody.client.adapter.VanillaModelAdapter;
import net.susu609.siliconephysics.softbody.client.attachment.*;
import net.susu609.siliconephysics.softbody.client.SoftBodyManager;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.constraint.Constraint;
import net.susu609.siliconephysics.softbody.collision.*;
import net.susu609.siliconephysics.softbody.constraint.ContactConstraint;
import net.susu609.siliconephysics.softbody.client.collision.BlockCollisionAdapter;
import net.susu609.siliconephysics.softbody.simulation.MotionSampler;
import net.susu609.siliconephysics.softbody.simulation.HeavyChestMotion;
import net.susu609.siliconephysics.softbody.simulation.ChestJiggle;
import net.susu609.siliconephysics.softbody.simulation.JiggleResponse;
import net.susu609.siliconephysics.softbody.simulation.AnimationMotionSampler;
import net.susu609.siliconephysics.softbody.simulation.AnimationMotionState;
import net.susu609.siliconephysics.softbody.simulation.RegionalForceDistributor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.util.Mth;
import net.susu609.siliconephysics.softbody.geometry.*;
import net.susu609.siliconephysics.softbody.client.render.MeshGenerator.*;
import net.susu609.siliconephysics.softbody.client.render.uv.SkinUVLayout;
import java.util.*;
import java.util.function.Function;

/** Experimental local-player, third-person rendering only. */
@Mod.EventBusSubscriber(modid="siliconephysics",value=Dist.CLIENT)
public final class PlayerSoftBodyPreview {
    private static final VanillaModelAdapter ADAPTER=new VanillaModelAdapter();
    private static final SoftBodyManager MANAGER=new SoftBodyManager();
    private static final MeshGenerator GENERATOR=new MeshGenerator();
    private static final MeshDeformer DEFORMER=new MeshDeformer();
    private static final Map<PlayerModel<?>,Prepared> CACHE=new WeakHashMap<>();
    private static final Map<String,String> OVERLAYS=Map.of("hat","head","jacket","body","leftSleeve","leftArm","rightSleeve","rightArm","leftPants","leftLeg","rightPants","rightLeg");
    private record Surface(String part,Quad quad,double offset,boolean chest,boolean coveredOnly){
        Surface(String part,Quad quad,double offset,boolean chest){this(part,quad,offset,chest,false);}
    }
    private record ChestNode(int id,boolean left,double response,double regionalGain){
        ChestNode(int id,boolean left,double response){this(id,left,response,1);}
    }
    private record Prepared(SoftBodyTemplate template,List<Surface> surfaces,List<ChestNode> chestNodes,Map<AttachmentPoint,AttachmentBinding> attachments,Map<String,ModelGeometry.Cube> boxes,boolean heavyChest,BodyMorphLayout morph,List<SurfaceRegion> collisionRegions,double jiggleLimit){}
    private static UUID current;
    private static Object level;
    private static Prepared active;
    private static long frame,lastFrame=-1,lastTime;
    private static Vec3 lastWorld;
    private static CollisionFrame lastCollisionFrame;
    private static final MotionSampler MOTION=new MotionSampler();
    private static final AnimationMotionSampler ANIMATION=new AnimationMotionSampler();
    private static final ChestJiggle LEFT_JIGGLE=new ChestJiggle(),RIGHT_JIGGLE=new ChestJiggle();
    private static long testJiggleAt;
    public static void requestJiggleTest(){testJiggleAt=System.nanoTime();}
    public static void cancelJiggleTest(){testJiggleAt=0;}
    private static void resetJiggle(){LEFT_JIGGLE.reset();RIGHT_JIGGLE.reset();}
    private static boolean failed;
    private static long revision=-1;
    private static double solverMillis;
    private static SoftBodyDebugRenderer.Metrics metrics;
    private static final SoftBodyDebugRenderer DEBUG=new SoftBodyDebugRenderer();
    public record DebugSnapshot(SoftBodyDebugRenderer.Metrics metrics,double solverMillis){}
    public static Optional<DebugSnapshot> debugSnapshot(){return metrics==null?Optional.empty():Optional.of(new DebugSnapshot(metrics,solverMillis));}
    @SubscribeEvent public static void renderTick(TickEvent.RenderTickEvent event){
        if(event.phase==TickEvent.Phase.START){
            frame++;
            if(level!=Minecraft.getInstance().level){
                MANAGER.clear();CACHE.clear();level=Minecraft.getInstance().level;current=null;active=null;lastWorld=null;lastFrame=-1;failed=false;metrics=null;resetJiggle();cancelJiggleTest();
            }
        }
    }
    private static Map<String,ModelPart> body(PlayerModel<?> m){
        Map<String,ModelPart> parts=new LinkedHashMap<>();
        parts.put("head",m.head);parts.put("body",m.body);parts.put("leftArm",m.leftArm);parts.put("rightArm",m.rightArm);
        parts.put("leftLeg",m.leftLeg);parts.put("rightLeg",m.rightLeg);return parts;
    }
    private static Map<String,ModelPart> outer(PlayerModel<?> m){
        return Map.of("hat",m.hat,"jacket",m.jacket,"leftSleeve",m.leftSleeve,"rightSleeve",m.rightSleeve,"leftPants",m.leftPants,"rightPants",m.rightPants);
    }
    private static Matrix4f bindTransform(ModelPart part){
        var pose=part.getInitialPose();
        return new Matrix4f().translation(pose.x/16f,pose.y/16f,pose.z/16f)
            .rotateZYX(pose.zRot,pose.yRot,pose.xRot);
    }
    private static Vec3 scaled(Vec3 p,BodyMorphLayout.Scale scale){
        return new Vec3(p.x()*scale.x(),p.y()*scale.y(),p.z()*scale.z());
    }
    private static VanillaModelAdapter.Capture morphGeometry(VanillaModelAdapter.Capture captured,BodyMorphLayout layout){
        List<ModelGeometry.Cube> cubes=new ArrayList<>();
        for(var c:captured.geometry().cubes()){
            if(c.rotationXDegrees()!=0)throw new IllegalArgumentException("morph requires unrotated source geometry");
            var scale=layout.scale(c.part());
            cubes.add(new ModelGeometry.Cube(c.id(),c.part(),scaled(c.min(),scale),scaled(c.max(),scale)));
        }
        return new VanillaModelAdapter.Capture(new ModelGeometry(cubes),captured.faces(),captured.transforms());
    }
    private static Matrix4f morphTransform(String name,ModelPart part,Matrix4f source,BodyMorphLayout layout){
        var bind=part.getInitialPose();
        var offset=layout.offset(name,bind.x,bind.y,bind.z);
        return new Matrix4f(source).m30(source.m30()+(float)(offset.x()/16))
            .m31(source.m31()+(float)(offset.y()/16)).m32(source.m32()+(float)(offset.z()/16));
    }
    private static Prepared prepare(PlayerModel<?> model,SoftBodyConfig config){
        if(config.on(Option.CHEST)&&config.on(Option.ADAPTIVE_CHEST)){
            try{return prepare(model,config,true);}
            catch(RuntimeException ex){
                com.mojang.logging.LogUtils.getLogger().warn("Adaptive chest preparation failed; using legacy chest",ex);
            }
        }
        return prepare(model,config,false);
    }
    private static Prepared prepare(PlayerModel<?> model,SoftBodyConfig config,boolean adaptive){
        var morph=new BodyMorphLayout(SoftBodyConfigManager.bodyMorph());
        var raw=ADAPTER.capture(body(model));
        var base=morphGeometry(raw,morph);
        var overlay=morphGeometry(ADAPTER.capture(outer(model)),morph);
        List<ModelGeometry.Cube> solids=new ArrayList<>(base.geometry().cubes());
        var torso=solids.stream().filter(c->c.part().equals("body")).findFirst().orElse(null);
        List<BreastModelBox> chest=!adaptive&&config.on(Option.CHEST)&&torso!=null
            &&(!config.on(Option.ADAPTIVE_CHEST)||config.get(Option.SIZE_PX)>0)
            ?BreastModelBox.fit(torso,config.front(),config.profile()):List.of();
        Map<String,LatticeGenerator.Region> regions=new HashMap<>();
        for(var box:chest){
            solids.add(box.cube());
            regions.put(box.cube().id(),new LatticeGenerator.Region(config.chestMaterial(),3));
        }
        AdaptiveChestPhysics.Result adaptivePhysics=null;
        LatticeGenerator.Result generated;
        if(adaptive&&torso!=null){
            var p=config.profile();
            adaptivePhysics=AdaptiveChestPhysics.prepare(base.geometry(),torso,config.on(Option.FRONT),
                p.width(),p.height(),p.depth(),p.top(),config.pixelProfile(),
                config.material(),config.heavyChestMaterial(),config.settings(),config.get(Option.ATTACHMENT)*1e-9);
            generated=new LatticeGenerator.Result(adaptivePhysics.template(),adaptivePhysics.grids());
            if(adaptivePhysics.fallback()!=AdaptiveChestPhysics.Fallback.NONE)
                com.mojang.logging.LogUtils.getLogger().warn("Adaptive chest geometry fallback: {}",adaptivePhysics.fallback());
        }else generated=new LatticeGenerator().generate(new ModelGeometry(solids),config.material(),config.settings(),regions);
        List<ChestNode> chestNodes=new ArrayList<>();
        List<Constraint> constraints=new ArrayList<>(generated.template().constraints());
        Map<String,ModelGeometry.Cube> boxes=new HashMap<>();
        List<Surface> surfaces=new ArrayList<>();
        for(var c:base.geometry().cubes()){
            if(!generated.grids().containsKey(c.id()))continue;
            if(boxes.put(c.part(),c)!=null)throw new IllegalArgumentException("preview supports one cube per part");
            addFaces(config,surfaces,c.part(),c,base.faces().get(c.id()),generated.grids().get(c.id()),0);
        }
        // Explicit humanoid topology, geometric attachment patches derived from the baked bind pose.
        if(torso!=null){
            var parentGrid=generated.grids().get(torso.id());
            Matrix4f inverseBody=morphTransform("body",model.body,bindTransform(model.body),morph).invert();
            for(var entry:body(model).entrySet()){
                if(entry.getKey().equals("body"))continue;
                var child=boxes.get(entry.getKey());
                if(child==null)continue;
                Matrix4f childToBody=new Matrix4f(inverseBody).mul(morphTransform(entry.getKey(),entry.getValue(),bindTransform(entry.getValue()),morph));
                constraints.addAll(JointSurfaceBuilder.connect(child,generated.grids().get(child.id()),
                    torso,parentGrid,Vec3.ZERO,point->VanillaModelAdapter.transform(childToBody,point),
                    config.get(Option.JOINT)*1e-9));
            }
        }
        for(var c:overlay.geometry().cubes()){
            var b=boxes.get(OVERLAYS.get(c.part()));if(b==null)continue;
            double offset=Math.max(0,(c.size().x()-b.size().x())/2);
            addFaces(config,surfaces,c.part(),c,overlay.faces().get(c.id()),generated.grids().get(b.id()),offset);
        }
        for(var box:chest){
            var own=generated.grids().get(box.cube().id());
            var parent=generated.grids().get(torso.id());
            boolean left=box.cube().point(.5,.5,.5).x()>torso.point(.5,.5,.5).x();
            for(int z=0;z<own.nz();z++)for(int y=0;y<own.ny();y++)for(int x=0;x<own.nx();x++){
                double depth=(double)z/(own.nz()-1);
                if(config.front()==BreastModelBox.Front.NEGATIVE_Z)depth=1-depth;
                chestNodes.add(new ChestNode(own.index(x,y,z),left,depth));
            }
            constraints.addAll(box.attachments(own,parent,config.get(Option.ATTACHMENT)*1e-9));
            addFaces(config,surfaces,torso.part(),box.cube(),box.faces(base.faces().get(torso.id())),own,0,true);
            // The garment reuses the same physics lattice; it never adds duplicate mass.
            for(var garment:overlay.geometry().cubes()){
                if(!garment.part().equals("jacket"))continue;
                double offset=Math.max(0,(garment.size().x()-torso.size().x())/2);
                addFaces(config,surfaces,garment.part(),box.cube(),box.faces(overlay.faces().get(garment.id())),own,offset,true);
            }
        }
        if(adaptivePhysics!=null&&!adaptivePhysics.segments().isEmpty()){
            var skin=SkinUVLayout.capture(SkinUVLayout.Layer.BASE,base.faces().get(torso.id()));
            var garment=overlay.geometry().cubes().stream().filter(c->c.part().equals("jacket")).findFirst().orElse(null);
            var jacket=garment==null?null:SkinUVLayout.capture(SkinUVLayout.Layer.JACKET,overlay.faces().get(garment.id()));
            var mesh=AdaptiveChestMesh.build(torso,adaptivePhysics.segments(),generated.grids(),skin,jacket,
                config.on(Option.FRONT),config.textureMode(),config.settings().meshSpacing(),config.profile().top(),config.get(Option.UV_SOURCE_Y),config.get(Option.UV_SOURCE_HEIGHT),config.on(Option.AUTO_OPTIMIZE));
            // Retain an uncut torso and jacket for armor hiding. Both paths share the same lattice.
            for(int i=0;i<surfaces.size();i++){
                Surface s=surfaces.get(i);
                if(s.part().equals("body")||s.part().equals("jacket"))
                    surfaces.set(i,new Surface(s.part(),s.quad(),s.offset(),false,true));
            }
            for(var patch:mesh.base())surfaces.add(new Surface("body",patch.quad(),0,true));
            if(garment!=null){
                double offset=Math.max(0,(garment.size().x()-torso.size().x())/2);
                for(var patch:mesh.jacket())surfaces.add(new Surface("jacket",patch.quad(),offset,true));
            }
            for(var response:adaptivePhysics.response())
                chestNodes.add(new ChestNode(response.node(),response.side()==ChestSegment.Side.LEFT,response.gain(),response.gain()));
        }
        Map<AttachmentPoint,AttachmentBinding> attachments=new EnumMap<>(AttachmentPoint.class);
        for(var point:AttachmentPoint.values()){
            var cube=boxes.get(point.part);
            if(cube!=null){
                // Compare the deformed/morphed hand with the original vanilla item pose.
                var vanilla=raw.geometry().cubes().stream().filter(c->c.id().equals(cube.id())).findFirst().orElseThrow();
                attachments.put(point,AttachmentBinding.hand(vanilla,generated.grids().get(cube.id())));
            }
        }
        List<SurfaceRegion> collisionRegions=new ArrayList<>();
        for(var entry:boxes.entrySet()){
            var group=switch(entry.getKey()){
                case "head" -> SurfaceRegion.Group.HEAD;
                case "body" -> SurfaceRegion.Group.TORSO;
                case "leftArm" -> SurfaceRegion.Group.LEFT_ARM;
                case "rightArm" -> SurfaceRegion.Group.RIGHT_ARM;
                case "leftLeg" -> SurfaceRegion.Group.LEFT_LEG;
                case "rightLeg" -> SurfaceRegion.Group.RIGHT_LEG;
                default -> SurfaceRegion.Group.OTHER;
            };
            addCollisionRegion(collisionRegions,generated.grids().get(entry.getValue().id()),group);
        }
        for(var box:chest){
            boolean left=box.cube().point(.5,.5,.5).x()>torso.point(.5,.5,.5).x();
            addCollisionRegion(collisionRegions,generated.grids().get(box.cube().id()),left?SurfaceRegion.Group.LEFT_OUTER:SurfaceRegion.Group.RIGHT_OUTER);
        }
        if(adaptivePhysics!=null)for(var segment:adaptivePhysics.segments()){
            boolean left=segment.side()==ChestSegment.Side.LEFT,inner=segment.role()==ChestSegment.Role.INNER;
            addCollisionRegion(collisionRegions,generated.grids().get(segment.cube().id()),
                left?(inner?SurfaceRegion.Group.LEFT_INNER:SurfaceRegion.Group.LEFT_OUTER):
                    (inner?SurfaceRegion.Group.RIGHT_INNER:SurfaceRegion.Group.RIGHT_OUTER));
        }
        double jiggleLimit=Double.POSITIVE_INFINITY;
        for(var box:chest)jiggleLimit=Math.min(jiggleLimit,box.cube().size().z()*.5);
        if(adaptivePhysics!=null)for(var segment:adaptivePhysics.segments())
            if(segment.role()==ChestSegment.Role.OUTER)jiggleLimit=Math.min(jiggleLimit,segment.cube().size().z()*.5);
        if(!Double.isFinite(jiggleLimit))jiggleLimit=0;
        var original=generated.template();
        var template=new SoftBodyTemplate(original.nodes(),constraints,original.material(),original.settings());
        return new Prepared(template,List.copyOf(surfaces),List.copyOf(chestNodes),Map.copyOf(attachments),Map.copyOf(boxes),adaptivePhysics!=null&&!adaptivePhysics.segments().isEmpty(),morph,List.copyOf(collisionRegions),jiggleLimit);
    }
    private static void addCollisionRegion(List<SurfaceRegion> out,LatticeGenerator.Grid grid,SurfaceRegion.Group group){
        if(grid!=null)out.add(SurfaceRegion.grid(grid.cubeId(),group,grid.start(),grid.nx(),grid.ny(),grid.nz()));
    }
    private static void addFaces(SoftBodyConfig config,List<Surface> out,String part,ModelGeometry.Cube c,List<List<Corner>> faces,LatticeGenerator.Grid grid,double offset){
        addFaces(config,out,part,c,faces,grid,offset,false);
    }
    private static void addFaces(SoftBodyConfig config,List<Surface> out,String part,ModelGeometry.Cube c,List<List<Corner>> faces,LatticeGenerator.Grid grid,double offset,boolean chest){
        for(var q:faces){
            Vec3 size=c.size(),a=q.get(0).coordinate(),b=q.get(1).coordinate(),d=q.get(3).coordinate();
            int nx=Math.max(1,(int)Math.ceil(scaledLength(b.sub(a),size)/config.settings().meshSpacing()));
            int ny=Math.max(1,(int)Math.ceil(scaledLength(d.sub(a),size)/config.settings().meshSpacing()));
            for(Quad quad:GENERATOR.subdivide(grid,q.get(0),q.get(1),q.get(2),q.get(3),nx,ny))out.add(new Surface(part,quad,offset,chest));
        }
    }
    private static double scaledLength(Vec3 v,Vec3 size){return new Vec3(v.x()*size.x(),v.y()*size.y(),v.z()*size.z()).length();}
    private static AnimationMotionSampler.Pose animationPose(Prepared prepared,Map<String,Matrix4f> transforms,
                                                               SoftBodyConfig config,double yaw){
        var left=prepared.boxes().get("leftArm");var right=prepared.boxes().get("rightArm");var torso=prepared.boxes().get("body");
        Matrix4f lm=transforms.get("leftArm"),rm=transforms.get("rightArm"),tm=transforms.get("body");
        // The distal point relative to the shoulder captures limb motion without entity translation.
        Vec3 l=VanillaModelAdapter.transform(lm,left.point(.5,1,.5)).sub(VanillaModelAdapter.transform(lm,Vec3.ZERO));
        Vec3 r=VanillaModelAdapter.transform(rm,right.point(.5,1,.5)).sub(VanillaModelAdapter.transform(rm,Vec3.ZERO));
        double front=config.front()==BreastModelBox.Front.NEGATIVE_Z?0:1;
        return new AnimationMotionSampler.Pose(l,r,VanillaModelAdapter.transform(tm,torso.point(.75,.3,front)),
            VanillaModelAdapter.transform(tm,torso.point(.25,.3,front)),yaw);
    }
    private static AnimationMotionSampler.Use useState(AbstractClientPlayer player){
        if(!player.isUsingItem())return AnimationMotionSampler.Use.NONE;
        HumanoidArm arm=player.getMainArm();
        if(player.getUsedItemHand()==InteractionHand.OFF_HAND)arm=arm.getOpposite();
        return new AnimationMotionSampler.Use(player.getUseItem().getUseAnimation().name(),
            arm==HumanoidArm.LEFT,player.getTicksUsingItem());
    }
    private static Vec3 jiggleDrive(Vec3 inertia,Vec3 gait,AnimationMotionState animation,boolean left,
                                    boolean heavy,SoftBodyConfig config,double master){
        Vec3 action=animation.forSide(left,config.get(Option.ARM_TRANSFER)/100.0,
            config.get(Option.TORSO_TRANSFER)/100.0,config.get(Option.USE_RELEASE)/100.0)
            .mul(master*(heavy?.5:config.get(Option.ANIMATION)/100.0));
        double weight=heavy?.5*config.get(Option.WEIGHT_RESPONSE)/100.0:config.get(Option.CHEST_MOTION)/100.0;
        double bounce=heavy?config.get(Option.BOUNCE_INTENSITY)/100.0:1;
        return MotionSampler.clamp(inertia.mul(weight).add(gait.mul(bounce)).add(action),40);
    }
    public static boolean render(AbstractClientPlayer player,PlayerModel<?> model,float partialTick,PoseStack stack,
                                 VertexConsumer consumer,MultiBufferSource buffers,int light,int overlay,float r,float g,float b,float a){
        Minecraft mc=Minecraft.getInstance();
        if(player!=mc.player)return false;
        SoftBodyConfig config=SoftBodyConfigManager.current();
        long nextRevision=SoftBodyConfigManager.templateRevision();
        if(revision!=nextRevision){
            revision=nextRevision;CACHE.clear();MANAGER.clear();active=null;current=null;lastWorld=null;
            failed=false;metrics=null;lastFrame=-1;
        }
        if(failed||!config.on(Option.ENABLED)||!config.on(Option.PLAYER)||player.isSpectator()||model.young){metrics=null;return false;}
        List<MeshDeformer.SurfaceVertex[]> output=new ArrayList<>();
        Map<AttachmentPoint,AttachmentTransform> attachments=Map.of();
        try {
            Prepared prepared=CACHE.computeIfAbsent(model,m->prepare(m,config));
            Map<String,ModelPart> parts=body(model);parts.putAll(outer(model));
            Map<String,Matrix4f> rawTransforms=ADAPTER.transforms(body(model));
            Map<String,Matrix4f> transforms=new HashMap<>();
            body(model).forEach((name,part)->{
                Matrix4f source=rawTransforms.get(name);
                if(source!=null)transforms.put(name,morphTransform(name,part,source,prepared.morph()));
            });
            Function<SoftBodyTemplate.Node,Vec3> pose=n->VanillaModelAdapter.transform(transforms.get(n.part()),n.local());
            var pos=player.getPosition(partialTick);Vec3 world=new Vec3(pos.x,pos.y,pos.z);
            long now=System.nanoTime();
            if(!player.getUUID().equals(current)||active!=prepared||lastWorld==null||world.sub(lastWorld).length()>config.settings().resetDistance()){
                MANAGER.clear();current=player.getUUID();active=prepared;lastCollisionFrame=null;
                MANAGER.enable(current,prepared.template(),pose);lastWorld=world;MOTION.reset();ANIMATION.reset();resetJiggle();lastTime=now;lastFrame=-1;
            }
            if(frame!=lastFrame){
                double elapsed=Math.max(0,(now-lastTime)*1e-9);
                double dt=Math.min(.1,elapsed);
                var motion=player.getDeltaMovement();
                Vec3 velocity=new Vec3(motion.x*20,motion.y*20,motion.z*20);
                double master=config.get(Option.MOTION)/100.0;
                Vec3 inertia=MOTION.inertia(player.tickCount,velocity,player.yBodyRot).mul(master);
                Vec3 gait=MotionSampler.gait(player.walkAnimation.position(partialTick),
                    player.walkAnimation.speed(partialTick),player.onGround()).mul(master);
                if(!prepared.heavyChest())gait=gait.mul(config.get(Option.WALK)/100.0);
                Vec3 extra=inertia.mul(config.get(Option.CHEST_MOTION)/100.0-1).add(gait);
                Vec3 chestAcceleration=MotionSampler.clamp(inertia.add(extra),60).sub(inertia);
                Vec3 force=inertia.add(new Vec3(0,9.81*config.get(Option.GRAVITY)/100.0,0));
                var simulation=MANAGER.state(current).orElseThrow();
                simulation.forces().clear();
                AnimationMotionState animation=AnimationMotionState.ZERO;
                if(mc.isPaused())ANIMATION.reset();
                else if(!prepared.chestNodes().isEmpty()){
                    double yaw=Mth.rotLerp(partialTick,player.yBodyRotO,player.yBodyRot);
                    animation=ANIMATION.sample((player.tickCount+(double)partialTick)/20.0,
                        animationPose(prepared,transforms,config,yaw),useState(player),config.get(Option.ANIM_SMOOTHING)/1000.0);
                }
                double animationGain=master*config.get(Option.ANIMATION)/100.0;
                var tuning=config.jiggleTuning();
                boolean jiggle=config.on(Option.JIGGLE_ENABLED)&&!prepared.chestNodes().isEmpty()&&!mc.isPaused();
                Vec3 leftOffset=Vec3.ZERO,rightOffset=Vec3.ZERO;
                if(jiggle){
                    if(elapsed>.25)resetJiggle();
                    if(testJiggleAt!=0&&now-testJiggleAt>=0&&now-testJiggleAt<1_000_000_000L){
                        LEFT_JIGGLE.kick(tuning,prepared.jiggleLimit());
                        RIGHT_JIGGLE.kick(tuning,prepared.jiggleLimit());
                    }
                    leftOffset=LEFT_JIGGLE.advance(dt,jiggleDrive(inertia,gait,animation,true,prepared.heavyChest(),config,master),tuning,prepared.jiggleLimit());
                    rightOffset=RIGHT_JIGGLE.advance(dt,jiggleDrive(inertia,gait,animation,false,prepared.heavyChest(),config,master),tuning,prepared.jiggleLimit());
                }else resetJiggle();
                cancelJiggleTest();
                // Keep attachment rest targets unchanged. Only the compliant pose constraints see this offset.
                Arrays.fill(simulation.body().poseOffsets,Vec3.ZERO);
                Arrays.fill(simulation.body().poseFollow,0);
                for(ChestNode node:prepared.chestNodes()){
                    double weight=JiggleResponse.weight(node.response());
                    Vec3 offset=(node.left()?leftOffset:rightOffset).mul(weight);
                    simulation.body().poseOffsets[node.id()]=offset;
                    simulation.body().poseFollow[node.id()]=config.get(Option.JIGGLE_FOLLOW)/100.0*weight*Math.min(1,offset.length()/.005);
                    Vec3 action=animation.forSide(node.left(),config.get(Option.ARM_TRANSFER)/100.0,
                        config.get(Option.TORSO_TRANSFER)/100.0,config.get(Option.USE_RELEASE)/100.0)
                        .mul(prepared.heavyChest()?master:animationGain*node.response());
                    Vec3 regional;
                    if(prepared.heavyChest())regional=HeavyChestMotion.regional(inertia,gait,action,node.response(),
                        config.get(Option.WEIGHT_RESPONSE)/100.0,config.get(Option.BOUNCE_INTENSITY)/100.0);
                    else{
                        action=MotionSampler.clamp(action,config.get(Option.ANIM_MAX));
                        regional=MotionSampler.clamp(inertia.add(chestAcceleration.mul(node.regionalGain())).add(action),100).sub(inertia);
                    }
                    RegionalForceDistributor.add(prepared.template(),simulation.forces(),node.id(),regional);
                }
                long start=System.nanoTime();
                boolean covered=config.on(Option.HIDE_ARMOR)&&player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() instanceof net.minecraft.world.item.ArmorItem;
                if(!mc.isPaused()){
                    boolean self=config.on(Option.SELF_COLLISION),block=config.on(Option.WORLD_COLLISION);
                    boolean swept=config.on(Option.SWEPT_COLLISION);
                    double margin=config.get(Option.CONTACT_MARGIN)/1600.0,friction=config.get(Option.CONTACT_FRICTION)/100.0;
                    var visibleRegions=prepared.collisionRegions().stream()
                        .filter(region->!covered||!SurfaceRegion.chest(region.group())).toList();
                    Matrix4f entry=block?AttachmentRenderContext.entryPose(player):null;
                    CollisionFrame nowFrame=entry==null?null:BlockCollisionAdapter.frame(player,partialTick,stack,entry);
                    CollisionFrame oldFrame=nowFrame==null?null:lastCollisionFrame==null?nowFrame:lastCollisionFrame;
                    simulation.body().updateTargets(pose);
                    var blockBoxes=nowFrame==null?List.<BlockSweep.Box>of():BlockCollisionAdapter.boxes(player,simulation.body().positions,simulation.body().targets,oldFrame,nowFrame);
                    if(self||!blockBoxes.isEmpty()){
                        // Use the previous render frame only during the first substep; later ones share the current frame.
                        Vec3[] firstPrevious=simulation.body().positions.clone();
                        int[] calls={0};
                        int iterations=config.settings().iterations();
                        CollisionBudget budget=config.on(Option.AUTO_OPTIMIZE)
                            ?CollisionBudget.adaptive(prepared.heavyChest()?config.get(Option.SIZE_PX)/100.0:0,prepared.template().nodes().size())
                            :CollisionBudget.FULL;
                        List<ContactConstraint> cachedContacts=new ArrayList<>();
                        MANAGER.advance(current,dt,pose,force,List.of(),state->{
                            int call=calls[0]++;
                            if(!budget.refresh(call%iterations,iterations))return cachedContacts;
                            List<ContactConstraint> contacts=new ArrayList<>();
                            if(self)for(var c:SurfaceContactGenerator.interpolated(state.previous,state.positions,visibleRegions,margin,
                                    config.get(Option.CONTACT_LIMIT),swept&&call%iterations==0,budget))contacts.add(c.withFriction(friction));
                            if(!blockBoxes.isEmpty())contacts.addAll(WorldContactGenerator.detect(
                                call<iterations?firstPrevious:state.previous,state.positions,visibleRegions,blockBoxes,
                                call<iterations?oldFrame:nowFrame,nowFrame,margin,swept,friction,budget.worldContacts(),budget));
                            cachedContacts.clear();cachedContacts.addAll(contacts);return cachedContacts;
                        });
                        // Keep the older frame if the fixed-step clock did not advance yet.
                        if(calls[0]>0)lastCollisionFrame=nowFrame;
                    }else{
                        MANAGER.advance(current,dt,pose,force,List.of());
                        lastCollisionFrame=nowFrame;
                    }
                }
                solverMillis=(System.nanoTime()-start)*1e-6;
                if(config.on(Option.METRICS))metrics=DEBUG.metrics(MANAGER.state(current).orElseThrow().body());else metrics=null;
                lastWorld=world;lastTime=now;lastFrame=frame;
            }
            var state=MANAGER.state(current).orElseThrow();
            if(config.on(Option.HELD_ITEMS))attachments=AttachmentResolver.resolve(prepared.attachments(),state.body(),state.clock().alpha(),n->VanillaModelAdapter.transform(rawTransforms.get(n.part()),n.local()));
            boolean chestCovered=player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() instanceof net.minecraft.world.item.ArmorItem;
            boolean hideChest=chestCovered&&config.on(Option.HIDE_ARMOR);
            for(Surface surface:prepared.surfaces()){
                if(surface.chest()&&hideChest||surface.coveredOnly()&&!hideChest)continue;
                if(OVERLAYS.containsKey(surface.part())&&!config.on(Option.SKIN))continue;
                ModelPart part=parts.get(surface.part());if(part==null||!part.visible||part.skipDraw)continue;
                var vertices=DEFORMER.deform(surface.quad(),state.body(),state.clock().alpha());
                for(int i=0;i<vertices.length;i++){
                    var v=vertices[i];vertices[i]=new MeshDeformer.SurfaceVertex(v.position().add(v.normal().mul(surface.offset())),v.u(),v.v(),v.normal());
                }
                output.add(vertices);
            }
        } catch(RuntimeException ex){
            failed=true;metrics=null;com.mojang.logging.LogUtils.getLogger().error("SiliconePhysics preview disabled; falling back to vanilla",ex);return false;
        }
        PoseStack.Pose matrix=stack.last();
        for(var quad:output)for(var v:quad){
            Vec3 point=v.position(),n=v.normal();
            Vector3f normal=matrix.normal().transform(new Vector3f((float)n.x(),(float)n.y(),(float)n.z()));
            if(normal.lengthSquared()>1e-12f)normal.normalize();
            consumer.vertex(matrix.pose(),(float)point.x(),(float)point.y(),(float)point.z()).color(r,g,b,a)
                .uv((float)v.u(),(float)v.v()).overlayCoords(overlay).uv2(light).normal(normal.x,normal.y,normal.z).endVertex();
        }
        if(config.on(Option.WIREFRAME)||config.on(Option.NODES)||config.on(Option.CONSTRAINTS)||config.on(Option.TARGETS)){
            var state=MANAGER.state(current).orElseThrow();
            SoftBodyDebugLines.render(config,state.body(),state.clock().alpha(),stack,buffers,output);
        }
        AttachmentRenderContext.publish(player,model,attachments);
        return true;
    }
}
