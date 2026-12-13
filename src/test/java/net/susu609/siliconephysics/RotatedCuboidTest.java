package net.susu609.siliconephysics;

import java.util.List;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.geometry.*;
import net.susu609.siliconephysics.softbody.client.render.MeshBinding;

/** Pure Java regression checks for the rotated rest-geometry foundation. */
public final class RotatedCuboidTest {
    private RotatedCuboidTest(){}
    public static void main(String[] args){
        run();
        System.out.println("Rotated cuboid tests passed");
    }
    public static void run(){
        Vec3 min=new Vec3(-.2,.1,-.3),max=new Vec3(.2,.6,.1),pivot=new Vec3(0,.15,.05);
        var plain=new ModelGeometry.Cube("plain","body",min,max);
        var identity=new ModelGeometry.Cube("plain","body",min,max,pivot,360);
        check(plain.equals(identity),"legacy constructor and full turn");
        near(plain.point(.25,.5,.75),new Vec3(-.1,.35,0),"legacy sampling");
        var quarter=new ModelGeometry.Cube("quarter","body",Vec3.ZERO,new Vec3(1,1,1),Vec3.ZERO,90);
        near(quarter.point(0,1,0),new Vec3(0,0,1),"positive X rotation");
        for(double angle:new double[]{-70,-57.5,-20,0,20,57.5,70,180}){
            var cube=new ModelGeometry.Cube("rot","body",min,max,pivot,angle);
            near(cube.rotatePoint(pivot),pivot,"fixed pivot");
            check(cube.size().equals(plain.size()),"local dimensions");
            check(cube.volume()==plain.volume(),"invariant volume");
            check(cube.corners().size()==8,"eight corners");
            for(Vec3 p:cube.corners())check(cube.contains(p),"corner containment");
            for(double u:new double[]{0,.2,1})for(double v:new double[]{0,.4,1})for(double w:new double[]{0,.7,1}){
                Vec3 q=new Vec3(u,v,w);
                near(cube.inversePoint(cube.point(u,v,w)),q,"normalized round trip");
            }
            check(!cube.contains(cube.point(.5,1.1,.5)),"outside Y");
            check(!cube.contains(cube.point(.5,.5,-.1)),"outside Z");
            var generated=new LatticeGenerator().generate(new ModelGeometry(List.of(cube)),SoftBodyMaterial.SILICONE,SoftBodySettings.DEFAULT);
            var grid=generated.grids().get(cube.id());
            var template=generated.template();
            double mass=template.nodes().stream().mapToDouble(SoftBodyTemplate.Node::mass).sum();
            check(Math.abs(mass-cube.volume()*SoftBodyMaterial.SILICONE.density())<1e-8,"rotated lattice mass");
            near(template.nodes().get(grid.index(0,0,0)).local(),cube.point(0,0,0),"rotated lattice origin");
            near(template.nodes().get(grid.index(grid.nx()-1,grid.ny()-1,grid.nz()-1)).local(),cube.point(1,1,1),"rotated lattice endpoint");
            var body=new SoftBodyInstance(template,SoftBodyTemplate.Node::local);
            near(MeshBinding.at(grid,.2,.4,.7).sample(body,1),cube.point(.2,.4,.7),"rotated trilinear binding");
        }
        var negative=new ModelGeometry.Cube("negative","body",Vec3.ZERO,new Vec3(1,1,1),Vec3.ZERO,30);
        var positive=new ModelGeometry.Cube("positive","body",Vec3.ZERO,new Vec3(1,1,1),Vec3.ZERO,-30);
        near(negative.rotatePoint(new Vec3(0,0,-1)),new Vec3(0,.5,-Math.sqrt(.75)),"negative-Z front down");
        near(positive.rotatePoint(new Vec3(0,0,1)),new Vec3(0,.5,Math.sqrt(.75)),"positive-Z front down");
        var duplicate=new ModelGeometry.Cube("copy","body",Vec3.ZERO,new Vec3(1,1,1),Vec3.ZERO,390);
        var kinds=new GeometryClassifier().classify(new ModelGeometry(List.of(negative,positive,duplicate)));
        check(kinds.get("negative")==GeometryClassifier.Kind.SOLID,"first solid");
        check(kinds.get("positive")==GeometryClassifier.Kind.SOLID,"distinct rotation");
        check(kinds.get("copy")==GeometryClassifier.Kind.DUPLICATE,"duplicate rotation");
        var flat=new ModelGeometry.Cube("flat","body",Vec3.ZERO,new Vec3(0,1,1),pivot,45);
        check(flat.contains(flat.point(0,.5,.5)),"flat containment");
        check(!flat.contains(flat.point(0,.5,.5).add(new Vec3(.1,0,0))),"flat outside");
        check(new GeometryClassifier().classify(new ModelGeometry(List.of(flat))).get("flat")==GeometryClassifier.Kind.FLAT,"flat classification");
        try{
            new ModelGeometry.Cube("bad","body",min,max,pivot,Double.NaN);
            throw new AssertionError("nonfinite rotation accepted");
        }catch(IllegalArgumentException expected){}
    }
    private static void near(Vec3 actual,Vec3 expected,String message){
        check(actual.sub(expected).length()<1e-9,message+": "+actual+" != "+expected);
    }
    private static void check(boolean condition,String message){
        if(!condition)throw new AssertionError(message);
    }
}
