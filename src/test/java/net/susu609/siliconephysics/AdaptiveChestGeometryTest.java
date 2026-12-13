package net.susu609.siliconephysics;

import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.geometry.*;
import net.susu609.siliconephysics.softbody.geometry.ChestSegment.Role;

public final class AdaptiveChestGeometryTest {
    private AdaptiveChestGeometryTest(){}
    public static void main(String[] args){run();System.out.println("Adaptive chest geometry tests passed");}
    public static void run(){
        var torso=new ModelGeometry.Cube("torso","body",new Vec3(-.25,0,-.125),new Vec3(.25,.75,.125));
        var unit=new ModelGeometry.Cube("a","body",Vec3.ZERO,new Vec3(1,1,1));
        var half=new ModelGeometry.Cube("b","body",new Vec3(.5,.5,.5),new Vec3(1.5,1.5,1.5));
        var touch=new ModelGeometry.Cube("c","body",new Vec3(1,0,0),new Vec3(2,1,1));
        var rotated=new ModelGeometry.Cube("d","body",Vec3.ZERO,new Vec3(1,1,1),new Vec3(.5,.5,.5),45);
        near(ChestSeamResolver.intersectionVolume(unit,half),.125,"axis aligned intersection");
        near(ChestSeamResolver.intersectionVolume(unit,touch),0,"touch has no volume");
        near(ChestSeamResolver.intersectionVolume(unit,rotated),2*Math.sqrt(2)-2,"rotated intersection");
        near(ChestSeamResolver.intersectionVolume(rotated,unit),2*Math.sqrt(2)-2,"symmetric intersection");
        int cases=0;
        for(boolean pos:new boolean[]{false,true})for(double s:new double[]{0,1,50,80,100,100.0001,101,180,250,300})
            for(double t:new double[]{80,100,200})for(double i:new double[]{20,57.5,70})for(double o:new double[]{0,20,45})
                for(double overlap:new double[]{.1,.25,.7}){
                    var r=AdaptiveChestGeometry.fit(torso,pos,.4,.34,.55,.12,new AdaptiveChestProfile(s,t,i,o,overlap,.1,.25));
                    check(!r.extensionFallback(),"unexpected fallback");
                    check(r.segments().size()==(s==0?0:s<=t?2:4),"segment count");
                    validate(torso,r);cases++;
                }
        for(boolean pos:new boolean[]{false,true})for(double s:new double[]{1,100,101,180,300})
            for(double w:new double[]{.1,.4,.47})for(double h:new double[]{.1,.34,.88})for(double d:new double[]{.05,.55,1})
                for(double top:new double[]{0,Math.min(.66,1-h)})for(double i:new double[]{20,70})for(double o:new double[]{0,45})
                    for(double g:new double[]{0,1}){
                        var r=AdaptiveChestGeometry.fit(torso,pos,w,h,d,top,new AdaptiveChestProfile(s,100,i,o,.25,.1,g));
                        validate(torso,r);cases++;
                    }
        for(boolean pos:new boolean[]{false,true}){
            var a=AdaptiveChestGeometry.fit(torso,pos,.4,.34,.55,.12,AdaptiveChestProfile.DEFAULT);
            var b=AdaptiveChestGeometry.fit(torso,pos,.4,.34,.55,.12,new AdaptiveChestProfile(100.0001,100,57.5,20,.25,.1,.25));
            for(var outer:a.segments()){
                var next=b.segments().stream().filter(x->x.cube().id().equals(outer.cube().id())).findFirst().orElseThrow();
                for(int k=0;k<8;k++)check(outer.cube().corners().get(k).sub(next.cube().corners().get(k)).length()<1e-5,"threshold continuity");
            }
        }
        System.out.println("Adaptive chest geometry: "+cases+" parameter cases");
    }
    private static void validate(ModelGeometry.Cube torso,AdaptiveChestGeometry.Result r){
        for(var a:r.segments()){
            var parent=a.parentId().equals(torso.id())?torso:r.segments().stream().filter(b->b.cube().id().equals(a.parentId())).findFirst().orElseThrow().cube();
            check(ChestSeamResolver.intersectionVolume(a.cube(),parent)>0,"parent overlap");
            for(var b:r.segments())if(a.side()!=b.side())check(ChestSeamResolver.intersectionVolume(a.cube(),b.cube())<1e-12,"opposite overlap");
            if(a.role()==Role.INNER){
                var b=r.segments().stream().filter(x->x.side()==a.side()&&x.role()==Role.OUTER).findFirst().orElseThrow();
                check(a.cube().volume()<b.cube().volume(),"inner smaller");
                double center=torso.point(.5,0,0).x();
                check(Math.abs(a.cube().point(.5,.5,.5).x()-center)<Math.abs(b.cube().point(.5,.5,.5).x()-center),"inner closer to center");
                double front=a.cube().rotationXDegrees()<0?1:0;
                Vec3 e=a.cube().point(.5,0,front);
                Vec3 q=b.cube().inversePoint(e);
                near(q.y(),0,"seam on Outer top edge plane");
                check(q.z()>=-1e-9&&q.z()<=1+1e-9,"seam along Outer depth");
            }
        }
    }
    private static void near(double a,double b,String m){check(Math.abs(a-b)<1e-9,m+": "+a+" != "+b);}
    private static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
}
