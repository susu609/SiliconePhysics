package net.susu609.siliconephysics;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.geometry.*;
import net.susu609.siliconephysics.softbody.geometry.ChestSegment.Role;
import net.susu609.siliconephysics.softbody.simulation.*;
import net.susu609.siliconephysics.softbody.client.render.*;
import net.susu609.siliconephysics.softbody.client.render.uv.*;
import net.susu609.siliconephysics.softbody.client.render.uv.SkinUVLayout.*;

public final class PixelChestV3Test {
    private static final ModelGeometry.Cube TORSO=new ModelGeometry.Cube("torso","body",new Vec3(-.25,0,-.125),new Vec3(.25,.75,.125));
    private static final SoftBodyMaterial BASE=SoftBodyMaterial.SILICONE;
    public static void main(String[] args){run();System.out.println("Pixel chest V3 tests passed");}
    private static AdaptiveChestProfile profile(double size,double aspect,double depth,double inner,double outer,double overlap){
        return AdaptiveChestProfile.pixels(size,8,inner,outer,overlap,.1,.25,aspect,depth,1);
    }
    public static void run(){
        int cases=0;
        for(boolean pos:new boolean[]{false,true})for(double size:new double[]{0,.25,1,4,8,8.5,12,14})
            for(double aspect:new double[]{.5,1,1.5})for(double depth:new double[]{.1,.8,1})
                for(double inner:new double[]{20,57.5,70})for(double outer:new double[]{0,20,45})
                    for(double overlap:new double[]{.1,.25,.7}){
                        var r=AdaptiveChestGeometry.fit(TORSO,pos,.4,.34,.55,.12,profile(size,aspect,depth,inner,outer,overlap));
                        check(r.segments().size()==(size==0?0:size<=8?2:r.extensionFallback()?2:4),"topology");
                        for(var s:r.segments()){
                            var c=s.cube();
                            if(s.role()==Role.OUTER){
                                near(c.size().x()*16,size,1e-9,"absolute width");
                                near(c.size().y()*16,size*aspect,1e-9,"absolute height");
                            }
                            var parent=s.parentId().equals(TORSO.id())?TORSO:r.segments().stream()
                                .filter(a->a.cube().id().equals(s.parentId())).findFirst().orElseThrow().cube();
                            check(ChestSeamResolver.intersectionVolume(c,parent)>0,"positive parent overlap");
                            for(var other:r.segments())if(s.side()!=other.side())
                                check(ChestSeamResolver.intersectionVolume(c,other.cube())<1e-12,"opposite sides");
                        }
                        cases++;
                    }
        for(boolean pos:new boolean[]{false,true})for(double size:new double[]{1,2,4,6,8,10,12,14}){
            var shape=AdaptiveChestGeometry.fit(TORSO,pos,.4,.34,.55,.12,profile(size,1,.8,57.5,20,.25).withAutoAspect(true));
            var d=ChestAspect.at(size);
            for(var s:shape.segments()){
                var c=s.cube();
                if(s.role()==Role.OUTER){
                    near(c.size().x()*16,d.width(),1e-9,"auto width");
                    near(c.size().y()*16,d.height(),1e-9,"auto height");
                }
                check(s.side()==ChestSegment.Side.LEFT?c.pivot().x()>0:c.pivot().x()<0,"independent side pivot");
                check(c.rotatePoint(c.pivot()).sub(c.pivot()).length()<1e-12,"fixed pivot");
            }
        }
        for(boolean pos:new boolean[]{false,true})for(double size:new double[]{4,8,8.5,12,14}){
            var p=profile(size,1,.8,57.5,20,.25);
            var r=AdaptiveChestPhysics.prepare(new ModelGeometry(List.of(TORSO)),TORSO,pos,.4,.34,.55,.12,p,
                BASE,HeavyChestMotion.material(BASE,size,.75,1.25),SoftBodySettings.DEFAULT,1e-8);
            check(r.fallback()==AdaptiveChestPhysics.Fallback.NONE,"reference geometry fallback");
            check(r.segments().size()==(size<=8?2:4),"reference topology");
            check(r.template().nodes().size()<=256,"node budget");
            var state=new SoftBodyInstance(r.template(),SoftBodyTemplate.Node::local);
            var forces=new ForceAccumulator(state.positions.length);var solver=new XPBDSolver();
            double maxSeam=0,maxPose=0;
            for(int step=0;step<180;step++){
                forces.clear();
                Vec3 inertia=new Vec3(0,step<90?4*Math.sin(step*.14):0,0);
                for(var n:r.response())RegionalForceDistributor.add(r.template(),forces,n.node(),
                    HeavyChestMotion.regional(inertia,inertia,Vec3.ZERO,n.gain(),1,.35));
                solver.step(state,forces,inertia,List.of());
                for(Vec3 v:state.positions)check(v.finite(),"finite simulation");
                for(var s:r.seams())maxSeam=Math.max(maxSeam,s.error(state));
                for(int i=0;i<state.positions.length;i++)maxPose=Math.max(maxPose,state.positions[i].sub(state.targets[i]).length());
            }
            check(maxSeam<.06&&maxPose<.25,"bounded loaded response");
            var layout=layout(Layer.BASE,20);var jacket=layout(Layer.JACKET,36);
            for(var mode:ChestUVMapper.Mode.values()){
                var mesh=AdaptiveChestMesh.build(TORSO,r.segments(),r.grids(),layout,jacket,pos,mode,.125);
                check(!mesh.base().isEmpty()&&!mesh.jacket().isEmpty(),"XL mesh");
                for(var patch:mesh.base())for(var v:new MeshDeformer().deform(patch.quad(),state,1))
                    check(v.position().finite()&&v.u()>=20/64.0-1e-9&&v.u()<=28/64.0+1e-9&&v.v()>=20/64.0-1e-9&&v.v()<=32/64.0+1e-9,"bounded base UV");
            }
            System.out.printf(Locale.ROOT,"V3 %.1f px %s nodes=%d seam=%.6f pose=%.6f%n",size,pos?"+Z":"-Z",state.positions.length,maxSeam,maxPose);
        }
        near(HeavyChestMotion.regional(new Vec3(2,0,0),Vec3.ZERO,Vec3.ZERO,0,1,.35).length(),0,1e-12,"rear response");
        check(HeavyChestMotion.regional(Vec3.ZERO,new Vec3(100,0,0),Vec3.ZERO,1,1,.35).length()<=20,"bounded acceleration");
        System.out.println("V3 geometry cases: "+cases);
    }
    private static SkinUVLayout layout(Layer layer,int y){
        List<List<MeshGenerator.Corner>> faces=new ArrayList<>();
        for(Face f:Face.values()){
            List<MeshGenerator.Corner> q=new ArrayList<>();
            for(int[] uv:new int[][]{{0,0},{1,0},{1,1},{0,1}}){
                double[] p=new double[3];p[f.axis]=f.side;p[f.uAxis]=uv[0];p[f.vAxis]=uv[1];
                q.add(new MeshGenerator.Corner(new Vec3(p[0],p[1],p[2]),(20+uv[0]*8)/64.0,(y+uv[1]*12)/64.0));
            }
            faces.add(q);
        }
        return SkinUVLayout.capture(layer,faces);
    }
    private static void near(double a,double b,double eps,String m){check(Math.abs(a-b)<eps,m);}
    private static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
}
