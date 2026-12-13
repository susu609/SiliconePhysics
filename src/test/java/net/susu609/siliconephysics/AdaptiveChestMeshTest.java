package net.susu609.siliconephysics;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.geometry.*;
import net.susu609.siliconephysics.softbody.client.render.*;
import net.susu609.siliconephysics.softbody.client.render.MeshGenerator.Corner;
import net.susu609.siliconephysics.softbody.client.render.uv.*;
import net.susu609.siliconephysics.softbody.client.render.uv.SkinUVLayout.*;

public final class AdaptiveChestMeshTest {
    public static void main(String[] args){run();System.out.println("Adaptive chest mesh tests passed");}
    public static void run(){
        var torso=new ModelGeometry.Cube("torso","body",new Vec3(-.25,0,-.125),new Vec3(.25,.75,.125));
        var base=layout(Layer.BASE,20,20);var jacket=layout(Layer.JACKET,20,36);
        for(boolean pos:new boolean[]{false,true})for(double size:new double[]{0,50,100,101,180,300}){
            var shape=AdaptiveChestGeometry.fit(torso,pos,.4,.34,.55,.12,new AdaptiveChestProfile(size,100,57.5,20,.25,.1,.25));
            var cubes=new ArrayList<ModelGeometry.Cube>();cubes.add(torso);shape.segments().forEach(s->cubes.add(s.cube()));
            var lattice=new LatticeGenerator().generate(new ModelGeometry(cubes),SoftBodyMaterial.SILICONE,SoftBodySettings.DEFAULT);
            var state=new SoftBodyInstance(lattice.template(),SoftBodyTemplate.Node::local);
            var deformer=new MeshDeformer();
            for(var mode:ChestUVMapper.Mode.values()){
                var mesh=AdaptiveChestMesh.build(torso,shape.segments(),lattice.grids(),base,jacket,pos,mode,.125);
                check(!mesh.base().isEmpty()&&!mesh.jacket().isEmpty(),"nonempty surface");
                double area=0;
                for(var patch:mesh.base()){
                    var v=deformer.deform(patch.quad(),state,1);
                    for(var p:v)check(p.position().finite()&&p.normal().finite()&&p.u()>=0&&p.u()<=1&&p.v()>=0&&p.v()<=1,"finite bounded UV");
                    area+=v[1].position().sub(v[0].position()).cross(v[2].position().sub(v[0].position())).length()*.5;
                    area+=v[2].position().sub(v[0].position()).cross(v[3].position().sub(v[0].position())).length()*.5;
                    if(mode==ChestUVMapper.Mode.SEGMENTED&&!patch.ownerId().equals(torso.id()))
                        for(var p:v)check(p.v()>=(20+1.5)/64.0-1e-9&&p.v()<=(20+5.5)/64.0+1e-9,"segmented base band");
                    var owner=cubes.stream().filter(c->c.id().equals(patch.ownerId())).findFirst().orElseThrow();
                    Vec3 center=Vec3.ZERO;for(var p:v)center=center.add(p.position());center=center.mul(.25);
                    Vec3 probe=center.add(v[0].normal().mul(1e-6));
                    for(var c:cubes)if(c!=owner)check(!c.contains(probe),"visible patch must face exterior");
                }
                if(size==0)near(area,2*(.5*.75+.5*.25+.75*.25),1e-8,"unclipped torso area");
                for(var p:mesh.jacket())for(var v:deformer.deform(p.quad(),state,1))check(v.v()>=36/64.0&&v.v()<=48/64.0,"separate jacket region");
                if(mode==ChestUVMapper.Mode.SEGMENTED)for(var patch:mesh.jacket())if(!patch.ownerId().equals(torso.id()))
                    for(var p:deformer.deform(patch.quad(),state,1))
                        check(p.v()>=(36+1.5)/64.0-1e-9&&p.v()<=(36+5.5)/64.0+1e-9,"segmented jacket band");
                for(var inner:shape.segments())if(inner.role()==ChestSegment.Role.INNER&&mode!=ChestUVMapper.Mode.FIXED&&mode!=ChestUVMapper.Mode.SEGMENTED){
                    var outer=shape.segments().stream().filter(s->s.side()==inner.side()&&s.role()==ChestSegment.Role.OUTER).findFirst().orElseThrow();
                    Vec3 p=inner.cube().point(.5,0,pos?1:0);
                    var a=ChestUVMapper.mapping(torso,inner.cube(),Face.TOP,inner.side(),pos,base,mode).sample(p);
                    var b=ChestUVMapper.mapping(torso,outer.cube(),Face.NORTH,outer.side(),pos,base,mode).sample(p);
                    near(a.u(),b.u(),1e-9,"shared seam U");near(a.v(),b.v(),1e-9,"shared seam V");
                }
            }
        }
    }
    private static SkinUVLayout layout(Layer layer,int x,int y){
        List<List<Corner>> faces=new ArrayList<>();
        for(Face f:Face.values()){
            List<Corner> q=new ArrayList<>();
            for(int[] uv:new int[][]{{0,0},{1,0},{1,1},{0,1}}){
                double[] p=new double[3];p[f.axis]=f.side;p[f.uAxis]=uv[0];p[f.vAxis]=uv[1];
                q.add(new Corner(new Vec3(p[0],p[1],p[2]),(x+uv[0]*8)/64.0,(y+uv[1]*12)/64.0));
            }
            faces.add(q);
        }
        return SkinUVLayout.capture(layer,faces);
    }
    private static void near(double a,double b,double e,String m){check(Math.abs(a-b)<e,m+": "+a+" != "+b);}
    private static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
}
