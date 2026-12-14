package net.susu609.siliconephysics;

import net.susu609.siliconephysics.softbody.collision.*;
import net.susu609.siliconephysics.softbody.core.Vec3;
import static net.susu609.siliconephysics.softbody.collision.SurfaceRegion.Group.*;

public final class CollisionBoundsTest {
    public static void main(String[] args){run();}
    public static void run(){
        var box=new BlockSweep.Box(Vec3.ZERO,new Vec3(1,.5,1));
        int cases=0;
        for(int axis=0;axis<3;axis++)for(int sign:new int[]{-1,1})for(double margin:new double[]{0,.003125,.05}){
            Vec3 mid=new Vec3(.5,.25,.5),dir=new Vec3(axis==0?sign:0,axis==1?sign:0,axis==2?sign:0);
            var hit=BlockSweep.hit(mid.add(dir.mul(2)),mid.sub(dir.mul(2)),box,margin);
            check(hit!=null&&hit.normal().equals(dir)&&hit.depth()>0,"through-box sweep");cases++;
        }
        check(BlockSweep.hit(new Vec3(-2,.75,.5),new Vec3(2,.75,.5),box,0)==null,"empty space over slab");
        check(BlockSweep.hit(new Vec3(.5,.25,.5),new Vec3(2,.25,.5),box,0)==null,"allow escape");
        var embedded=BlockSweep.hit(new Vec3(.5,.25,.5),new Vec3(.5,.45,.5),box,0);
        check(embedded!=null&&embedded.normal().equals(new Vec3(0,1,0)),"nearest exit");
        var frame=new CollisionFrame(new Vec3(100,20,30),new Vec3(0,0,.9),new Vec3(0,-.9,0),new Vec3(-.9,0,0));
        Vec3 p=new Vec3(.1,.2,.3),n=new Vec3(1,0,0);var plane=frame.plane(n,frame.world(p));
        near(p.dot(plane.normal()),plane.offset());
        near(frame.interpolate(new CollisionFrame(frame.origin().add(new Vec3(1,0,0)),frame.x(),frame.y(),frame.z()),.5).origin().x(),100.5);
        var arm=SurfaceRegion.grid("arm",LEFT_ARM,0,2,3,2);var torso=SurfaceRegion.grid("torso",TORSO,12,2,2,2);
        var inner=SurfaceRegion.grid("inner",LEFT_INNER,20,2,2,2);var outer=SurfaceRegion.grid("outer",LEFT_OUTER,28,2,2,2);
        check(arm.collides(torso)&&arm.collides(inner),"limb contacts");
        check(!inner.collides(outer)&&!torso.collides(inner),"attachment exclusion");
        check(!arm.sampleAgainst(torso,new int[]{0},new double[]{1}),"joint node excluded");
        check(arm.sampleAgainst(torso,new int[]{4},new double[]{1}),"distal node included");
        check(!torso.sampleAgainst(arm,new int[]{12},new double[]{1}),"one-way torso sampling");
        System.out.println("Collision bounds tests passed: "+cases+" directional sweeps plus slab, frame and joint checks");
    }
    private static void near(double a,double b){check(Math.abs(a-b)<1e-8,"plane transform");}
    private static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
}
