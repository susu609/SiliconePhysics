package net.susu609.siliconephysics;

import java.util.*;
import net.susu609.siliconephysics.softbody.collision.*;
import net.susu609.siliconephysics.softbody.constraint.ContactConstraint;
import net.susu609.siliconephysics.softbody.core.*;

public final class WorldContactTest {
    public static void main(String[] args){run();}
    public static void run(){
        var nodes=List.of(new SoftBodyTemplate.Node("part",new Vec3(-1,.25,.5),1));
        var state=new SoftBodyInstance(new SoftBodyTemplate(nodes,List.of(),SoftBodyMaterial.SILICONE,SoftBodySettings.DEFAULT),SoftBodyTemplate.Node::local);
        var region=new SurfaceRegion("part",SurfaceRegion.Group.HEAD,List.of(0),List.of());
        var box=new BlockSweep.Box(Vec3.ZERO,new Vec3(1,.5,1));
        var frame=new CollisionFrame(Vec3.ZERO,new Vec3(1,0,0),new Vec3(0,1,0),new Vec3(0,0,1));
        state.positions[0]=new Vec3(2,.25,.5);
        var hits=WorldContactGenerator.detect(state.previous,state.positions,List.of(region),List.of(box),frame,frame,.01,true,.3,128);
        check(hits.size()==1,"swept node contact");
        hits.get(0).solve(state,1.0/120,0);
        near(state.positions[0].x(),-.01);
        state.velocities[0]=new Vec3(3,2,0);
        hits.get(0).dampVelocity(state,state.velocities.clone());
        near(state.velocities[0].x(),0);
        check(state.velocities[0].y()>=0&&state.velocities[0].y()<2,"friction slows sliding");
        state.reset();
        var translated=new CollisionFrame(new Vec3(3,0,0),frame.x(),frame.y(),frame.z());
        var moving=WorldContactGenerator.detect(state.previous,state.positions,List.of(region),List.of(box),frame,translated,.01,true,0,128);
        check(moving.size()==1,"moving frame contact");moving.get(0).solve(state,1.0/120,0);
        near(translated.world(state.positions[0]).x(),-.01);
        state.reset();
        var plane=ContactConstraint.plane(new int[]{0},new double[]{1},new Vec3(1,0,0),-.5,0);
        plane.solve(state,1.0/120,0);near(state.positions[0].x(),-.5);
        System.out.println("World contact projection and friction tests passed");
    }
    private static void near(double a,double b){check(Math.abs(a-b)<1e-8,a+" != "+b);}
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
}
