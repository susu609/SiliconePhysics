package net.susu609.siliconephysics;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.geometry.*;
import net.susu609.siliconephysics.softbody.client.render.*;
import net.susu609.siliconephysics.softbody.client.render.MeshGenerator.Corner;
import net.susu609.siliconephysics.softbody.client.render.uv.*;
import net.susu609.siliconephysics.softbody.client.render.uv.SkinUVLayout.*;
import net.susu609.siliconephysics.softbody.simulation.*;

public final class WedgeIntegrationTest {
    public static void main(String[] args){run();}
    public static void run(){
        var torso=new ModelGeometry.Cube("torso","body",new Vec3(-.25,0,-.125),new Vec3(.25,.75,.125));
        var base=new ModelGeometry(List.of(torso));var material=SoftBodyMaterial.SILICONE;
        for(boolean positive:new boolean[]{false,true})for(double size:new double[]{1,4,8,14}){
            var p=AdaptiveChestProfile.pixels(size,8,57.5,20,.25,.1,.25,1,.8,1)
                .withAutoAspect(true).withWedge(AdaptiveChestProfile.WedgeOptions.DEFAULT);
            var r=AdaptiveChestPhysics.prepare(base,torso,positive,.4,.34,.55,.12,p,material,material,SoftBodySettings.DEFAULT,1e-8);
            check(r.fallback()==AdaptiveChestPhysics.Fallback.NONE&&r.segments().size()==2,"two wedges at every size");
            var state=new SoftBodyInstance(r.template(),SoftBodyTemplate.Node::local);
            double mass=r.template().nodes().stream().mapToDouble(SoftBodyTemplate.Node::mass).sum();
            near(mass,material.density()*r.assignedVolume().values().stream().mapToDouble(Double::doubleValue).sum(),1e-7,"actual tapered volume");
            int roots=0;
            for(var segment:r.segments()){
                var c=segment.cube();var grid=r.grids().get(c.id());roots+=grid.nx()*grid.ny();
                check(c.wedge()!=null&&segment.parentId().equals(torso.id()),"single root");
                check(segment.side()==ChestSegment.Side.LEFT?c.pivot().x()>0:c.pivot().x()<0,"independent pivot");
                check(torso.contains(c.pivot()),"pivot on torso");
                for(int i=grid.start();i<grid.start()+grid.nx()*grid.ny()*grid.nz();i++)check(c.contains(state.positions[i]),"lattice follows wedge");
            }
            check(r.seams().size()==roots,"every root node attached");
            for(var seam:r.seams())near(seam.error(state),0,1e-9,"root rest error");
            var mesh=AdaptiveChestMesh.build(torso,r.segments(),r.grids(),layout(Layer.BASE,20),layout(Layer.JACKET,36),positive,ChestUVMapper.Mode.SEGMENTED,.125);
            check(!mesh.base().isEmpty()&&!mesh.jacket().isEmpty(),"visible surfaces");
            var deformer=new MeshDeformer();
            for(var patch:mesh.base()){
                var v=deformer.deform(patch.quad(),state,1);
                for(var q:v)check(q.position().finite()&&q.normal().finite(),"finite mesh");
                if(!patch.ownerId().equals(torso.id())){
                    check(!(patch.face().axis==2&&patch.face().side==(positive?0:1)),"no hidden wedge root");
                    for(var q:v)check(q.v()>=(20+1.5)/64.0-1e-9&&q.v()<=(20+5.5)/64.0+1e-9,"bounded source");
                }
            }
            var solver=new XPBDSolver();var forces=new ForceAccumulator(state.positions.length);
            for(int i=0;i<120;i++)solver.step(state,forces,new Vec3(0,i<30?3:0,0),List.of());
            for(Vec3 v:state.positions)check(v.finite(),"finite loaded lattice");
        }
        System.out.println("Wedge lattice, root and UV integration: 8 cases passed");
    }
    private static SkinUVLayout layout(Layer layer,int y){
        List<List<Corner>> faces=new ArrayList<>();
        for(Face f:Face.values()){
            List<Corner> q=new ArrayList<>();
            for(int[] uv:new int[][]{{0,0},{1,0},{1,1},{0,1}}){
                double[] p=new double[3];p[f.axis]=f.side;p[f.uAxis]=uv[0];p[f.vAxis]=uv[1];
                q.add(new Corner(new Vec3(p[0],p[1],p[2]),(20+uv[0]*8)/64.0,(y+uv[1]*12)/64.0));
            }
            faces.add(q);
        }
        return SkinUVLayout.capture(layer,faces);
    }
    private static void near(double a,double b,double eps,String msg){check(Math.abs(a-b)<eps,msg+": "+a+" != "+b);}
    private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
}
