package net.susu609.siliconephysics;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.geometry.*;
import net.susu609.siliconephysics.softbody.constraint.VolumeConstraint;
import net.susu609.siliconephysics.softbody.simulation.*;

public final class WedgeLatticeTest {
    public static void main(String[] args){run();}
    public static void run(){
        var material=SoftBodyMaterial.SILICONE;int cases=0;
        for(double size:new double[]{1,4,8,14})for(boolean left:new boolean[]{false,true})for(boolean positive:new boolean[]{false,true}){
            var d=WedgeDimensions.fit(.25,.6,.25/16,size/16,size/16,size*.8/16,.22,.25,20);
            var shape=new WedgeShape(d.rootWidth()/d.width(),d.rootHeight()/d.height(),d.drop(),left,positive);
            var min=new Vec3(left?d.medial():-d.medial()-d.width(),.05,positive?0:-d.depth());
            var pivot=new Vec3((left?1:-1)*(d.medial()+d.rootWidth()/2),.05,0);
            var cube=new ModelGeometry.Cube("wedge","body",min,min.add(new Vec3(d.width(),d.height(),d.depth())),pivot,0,shape);
            var r=new LatticeGenerator().generate(new ModelGeometry(List.of(cube)),material,SoftBodySettings.DEFAULT,Map.of(cube.id(),new LatticeGenerator.Region(material,3)));
            var state=new SoftBodyInstance(r.template(),SoftBodyTemplate.Node::local);
            check(cube.pivot().equals(pivot),"preserved pivot");
            check(state.positions.length<=256,"node budget");
            double mass=r.template().nodes().stream().mapToDouble(SoftBodyTemplate.Node::mass).sum();
            check(Math.abs(mass-cube.volume()*material.density())<1e-8,"physical volume and mass");
            for(Vec3 v:state.positions)check(cube.contains(v),"node inside wedge");
            for(var c:r.template().constraints())if(c instanceof VolumeConstraint v)check(v.restVolume()>0,"positive rest volume");
            var solver=new XPBDSolver();var forces=new ForceAccumulator(state.positions.length);
            for(int step=0;step<120;step++)solver.step(state,forces,new Vec3(0,step<30?3:0,0),List.of());
            for(Vec3 v:state.positions)check(v.finite(),"finite under load");
            cases++;
        }
        System.out.println("Production wedge lattice: "+cases+" cases, "+cases*120+" solver steps passed");
    }
    private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
}
