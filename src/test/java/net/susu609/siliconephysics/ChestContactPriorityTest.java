package net.susu609.siliconephysics;

import java.util.List;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.constraint.*;

public final class ChestContactPriorityTest {
    public static void main(String[] args){run();}
    public static void run(){
        for(double mass:new double[]{.1,1,10,100})for(boolean reverse:new boolean[]{false,true}){
            var state=state(mass);
            int a=reverse?1:0,b=reverse?0:1;
            var contact=new ContactConstraint(new int[]{a},new double[]{1},new int[]{b},new double[]{1},new Vec3(reverse?1:-1,0,0),.01)
                .withMobility(reverse?1:0,reverse?0:1).withFriction(.3);
            check(contact.separation(state.positions)<0,"overlap");
            Vec3 arm=state.positions[0];
            contact.solve(state,1.0/120,0);
            near(state.positions[0].sub(arm).length(),0);
            near(state.positions[1].x(),.01);
            near(state.inverseMass[1],1/mass);
            state.velocities[0]=new Vec3(1,2,0);state.velocities[1]=new Vec3(-1,0,0);
            Vec3 velocity=state.velocities[0];contact.dampVelocity(state,state.velocities.clone());
            near(state.velocities[0].sub(velocity).length(),0);
            check(state.velocities[1].finite(),"finite response");
        }
        var normal=state(10);var follow=state(10);
        normal.poseOffsets[1]=follow.poseOffsets[1]=new Vec3(0,.125,0);
        follow.poseFollow[1]=.8;
        var pose=new PoseConstraint(1,.0002);
        pose.solve(normal,1.0/120,0);pose.solve(follow,1.0/120,0);
        check(follow.positions[1].y()>normal.positions[1].y()*5,"stronger target follow");
        check(follow.targets[1].y()==0&&follow.positions[0].equals(Vec3.ZERO),"original anchor unchanged");
        System.out.printf(java.util.Locale.ROOT,"Eight arm priority cases passed; one-node pose displacement %.4f -> %.4f px%n",normal.positions[1].y()*16,follow.positions[1].y()*16);
    }
    private static SoftBodyInstance state(double mass){
        var nodes=List.of(new SoftBodyTemplate.Node("arm",Vec3.ZERO,1),new SoftBodyTemplate.Node("body",new Vec3(-.1,0,0),mass));
        return new SoftBodyInstance(new SoftBodyTemplate(nodes,List.of(),SoftBodyMaterial.SILICONE,SoftBodySettings.DEFAULT),SoftBodyTemplate.Node::local);
    }
    private static void near(double a,double b){check(Math.abs(a-b)<1e-9,a+" != "+b);}
    private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
}
