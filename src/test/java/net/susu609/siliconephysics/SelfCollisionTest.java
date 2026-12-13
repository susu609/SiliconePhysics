package net.susu609.siliconephysics;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.collision.*;
import net.susu609.siliconephysics.softbody.constraint.ContactConstraint;
import net.susu609.siliconephysics.softbody.simulation.*;

public final class SelfCollisionTest {
    public static void main(String[] args){run();System.out.println("Self-collision tests passed");}
    public static void run(){
        List<SoftBodyTemplate.Node> nodes=new ArrayList<>();
        add(nodes,Vec3.ZERO,1);add(nodes,new Vec3(.75,.15,.1),3);
        var template=new SoftBodyTemplate(nodes,List.of(),SoftBodyMaterial.SILICONE,SoftBodySettings.DEFAULT);
        var state=new SoftBodyInstance(template,SoftBodyTemplate.Node::local);
        var a=SurfaceRegion.grid("arm",SurfaceRegion.Group.LEFT_ARM,0,2,2,2);
        var b=SurfaceRegion.grid("outer",SurfaceRegion.Group.LEFT_OUTER,8,2,2,2);
        var ignored=SurfaceRegion.grid("inner",SurfaceRegion.Group.OTHER,8,2,2,2);
        check(a.triangles().size()==12&&a.nodes().size()==8,"boundary topology");
        check(SurfaceContactGenerator.detect(state.positions,List.of(a,ignored),.01,16).isEmpty(),"intentional overlap filter");
        var hits=SurfaceContactGenerator.detect(state.positions,List.of(a,b),.01,16);
        check(!hits.isEmpty()&&hits.size()<=16,"bounded overlapping contacts");
        Vec3 center=massCenter(state);var c=hits.get(0);double before=c.separation(state.positions);check(before<0,"penetrating contact");
        c.solve(state,1.0/120,0);check(c.separation(state.positions)>-1e-8,"hard unilateral separation");
        near(massCenter(state).sub(center).length(),0,"mass-weighted correction");
        var velocities=state.velocities.clone();state.velocities[0]=new Vec3(1,2,3);c.dampVelocity(state,velocities);
        for(Vec3 v:state.velocities)check(v.finite(),"finite velocity correction");
        state.reset();
        var solver=new XPBDSolver();var forces=new ForceAccumulator(state.positions.length);
        int[] calls={0};
        solver.step(state,forces,Vec3.ZERO,List.of(),s->{calls[0]++;return SurfaceContactGenerator.detect(s.positions,List.of(a,b),.01,16);});
        check(calls[0]==template.settings().iterations(),"refresh contacts per iteration");
        for(Vec3 v:state.positions)check(v.finite(),"finite solver step");
        for(Vec3 v:state.velocities)check(v.finite(),"finite solver velocity");
        for(int i=8;i<16;i++)state.positions[i]=state.positions[i].add(new Vec3(5,0,0));
        check(SurfaceContactGenerator.detect(state.positions,List.of(a,b),.01,16).isEmpty(),"broad phase separation");
    }
    private static void add(List<SoftBodyTemplate.Node> n,Vec3 origin,double mass){for(int z=0;z<2;z++)for(int y=0;y<2;y++)for(int x=0;x<2;x++)n.add(new SoftBodyTemplate.Node("body",origin.add(new Vec3(x,y,z)),mass));}
    private static Vec3 massCenter(SoftBodyInstance b){Vec3 p=Vec3.ZERO;double mass=0;for(int i=0;i<b.positions.length;i++){double m=1/b.inverseMass[i];p=p.add(b.positions[i].mul(m));mass+=m;}return p.mul(1/mass);}
    private static void near(double a,double b,String m){check(Math.abs(a-b)<1e-8,m);}
    private static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
}
