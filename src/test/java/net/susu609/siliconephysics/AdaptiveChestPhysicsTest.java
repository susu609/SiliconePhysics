package net.susu609.siliconephysics;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.geometry.*;
import net.susu609.siliconephysics.softbody.constraint.*;
import net.susu609.siliconephysics.softbody.simulation.*;

public final class AdaptiveChestPhysicsTest {
    private static final ModelGeometry.Cube TORSO=new ModelGeometry.Cube("torso","body",new Vec3(-.25,0,-.125),new Vec3(.25,.75,.125));
    private static final SoftBodyMaterial BASE=SoftBodyMaterial.SILICONE;
    private static final SoftBodyMaterial CHEST=new SoftBodyMaterial(BASE.density(),BASE.stretchCompliance()*25,BASE.volumeCompliance(),BASE.poseCompliance()*50,BASE.jointCompliance(),BASE.damping()*.5);
    public static void main(String[] args){run();System.out.println("Adaptive chest physics tests passed");}
    public static void run(){
        var unit=new ModelGeometry.Cube("a","body",Vec3.ZERO,new Vec3(1,1,1));
        var half=new ModelGeometry.Cube("b","body",new Vec3(.5,0,0),new Vec3(1.5,1,1));
        var third=new ModelGeometry.Cube("c","body",new Vec3(.75,0,0),new Vec3(1.75,1,1));
        near(ChestSeamResolver.intersectionVolume(unit,half,third),.25,1e-9,"triple intersection");
        var base=new ModelGeometry(List.of(TORSO));
        for(boolean pos:new boolean[]{false,true})for(double size:new double[]{0,1,50,100,101,180,300}){
            var r=prepare(base,pos,size,128);
            check(r.template().nodes().size()<=128,"budget");
            check(r.segments().size()==(size==0?0:size<=100?2:4),"segment count");
            List<ModelGeometry.Cube> cubes=new ArrayList<>();cubes.add(TORSO);
            r.segments().forEach(s->cubes.add(s.cube()));
            double union=cubes.stream().mapToDouble(ModelGeometry.Cube::volume).sum();
            for(int i=0;i<cubes.size();i++)for(int j=i+1;j<cubes.size();j++){
                union-=ChestSeamResolver.intersectionVolume(cubes.get(i),cubes.get(j));
                for(int k=j+1;k<cubes.size();k++)union+=ChestSeamResolver.intersectionVolume(cubes.get(i),cubes.get(j),cubes.get(k));
            }
            near(r.template().nodes().stream().mapToDouble(SoftBodyTemplate.Node::mass).sum(),union*BASE.density(),1e-8,"union mass");
            check(r.template().nodes().stream().allMatch(n->n.mass()>0&&Double.isFinite(1/n.mass())),"valid node masses");
            check(r.template().constraints().stream().filter(c->c instanceof VolumeConstraint).map(c->(VolumeConstraint)c).allMatch(c->Math.abs(c.restVolume())>0),"nondegenerate tetrahedra");
            var state=new SoftBodyInstance(r.template(),SoftBodyTemplate.Node::local);
            for(var s:r.seams()){
                near(s.child().sample(state,1).sub(s.restPoint()).length(),0,1e-9,"child rest sample");
                near(s.parent().sample(state,1).sub(s.restPoint()).length(),0,1e-9,"parent rest sample");
            }
            for(var s:r.segments())check(r.seams().stream().filter(q->q.childId().equals(s.cube().id())).count()>=5,"finite seam patch");
            check(r.response().stream().allMatch(n->n.gain()>=0&&n.gain()<=1),"response bounds");
            var solver=new XPBDSolver();var forces=new ForceAccumulator(state.positions.length);
            for(int step=0;step<12;step++)solver.step(state,forces,Vec3.ZERO,List.of());
            for(int i=0;i<state.positions.length;i++)near(state.positions[i].sub(state.targets[i]).length(),0,1e-8,"rest stability");
            if(size==180||size==300){
                for(int step=0;step<120;step++){
                    forces.clear();
                    for(var n:r.response())RegionalForceDistributor.add(r.template(),forces,n.node(),new Vec3(0,3*Math.sin(step*.1)*n.gain(),0));
                    solver.step(state,forces,Vec3.ZERO,List.of());
                    for(Vec3 p:state.positions)check(p.finite(),"finite motion");
                    for(var seam:r.seams())check(seam.error(state)<.03,"bounded seam error");
                }
                forces.clear();for(int step=0;step<240;step++)solver.step(state,forces,Vec3.ZERO,List.of());
                for(int i=0;i<state.positions.length;i++)check(state.positions[i].sub(state.targets[i]).length()<.03,"pose recovery");
            }
        }
        List<ModelGeometry.Cube> full=new ArrayList<>();full.add(TORSO);
        for(int i=0;i<5;i++)full.add(new ModelGeometry.Cube("part"+i,"part"+i,Vec3.ZERO,new Vec3(.2,.3,.2)));
        var player=new ModelGeometry(full);
        check(prepare(player,false,300,128).segments().size()==4,"full body 128 budget");
        check(prepare(player,false,300,110).fallback()==AdaptiveChestPhysics.Fallback.OUTER_ONLY,"outer-only budget fallback");
        check(prepare(player,false,300,64).fallback()==AdaptiveChestPhysics.Fallback.BASE_ONLY,"base-only budget fallback");
    }
    private static AdaptiveChestPhysics.Result prepare(ModelGeometry base,boolean pos,double size,int budget){
        var p=new AdaptiveChestProfile(size,100,57.5,20,.25,.1,.25);
        return AdaptiveChestPhysics.prepare(base,TORSO,pos,.4,.34,.55,.12,p,BASE,CHEST,new SoftBodySettings(.25,.125,budget,1.0/120,4,8,3),1e-8);
    }
    private static void near(double a,double b,double eps,String m){check(Math.abs(a-b)<eps,m+": "+a+" != "+b);}
    private static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
}
