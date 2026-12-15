package net.susu609.siliconephysics;

import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.collision.CollisionBudget;
import net.susu609.siliconephysics.softbody.constraint.ContactMobility;
import net.susu609.siliconephysics.softbody.simulation.JiggleResponse;

public final class OptimizationPolicyTest {
    public static void main(String[] args){run();}
    public static void run(){
        int cases=0;
        for(int n=1;n<=1024;n++)for(int cap:new int[]{24,32,48,64}){
            int stride=CollisionBudget.stride(n,cap);
            check((n+stride-1)/stride<=cap,"sample cap");cases++;
        }
        for(int i=1;i<=16;i++)for(var b:new CollisionBudget[]{CollisionBudget.adaptive(4,256),CollisionBudget.adaptive(14,256)}){
            int calls=0;for(int j=0;j<i;j++)if(b.refresh(j,i))calls++;
            check(calls>=1&&calls<=b.refreshes(),"refresh cap");
        }
        check(ContactMobility.side(true,true)==0&&ContactMobility.side(false,true)==1,"arm priority");
        check(ContactMobility.inverse(100,0)==0&&ContactMobility.inverse(.001,1)==.001,"mass independence");
        check(JiggleResponse.weight(0)==0&&JiggleResponse.weight(1)==1,"anchor and tip");
        check(JiggleResponse.weight(.25)==.5,"middle response");
        check(JiggleResponse.compliance(1,0)==1&&JiggleResponse.compliance(1,1)==.04,"follow strength");
        for(double force:new double[]{.1,1,4,12,40,100}){
            Vec3 v=new Vec3(0,force,0);double low=JiggleResponse.target(v,.2,.5).length();
            double high=JiggleResponse.target(v,.2,2).length();
            check(Math.abs(high/low-4)<1e-9&&high<=.2,"intensity headroom");
        }
        System.out.println("Policy tests passed: "+cases+" sampling caps, refreshes, arm priority and jiggle intensity");
    }
    private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
}
