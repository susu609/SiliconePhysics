package net.susu609.siliconephysics;

import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.simulation.ChestJiggle;

public final class ChestJiggleTest {
    public static void main(String[] args){run();}
    public static void run(){
        var t=ChestJiggle.DEFAULT;
        var a=new ChestJiggle();var b=new ChestJiggle();
        Vec3 drive=new Vec3(0,4,0);
        for(int i=0;i<30;i++)a.advance(1.0/30,drive,t,1);
        for(int i=0;i<144;i++)b.advance(1.0/144,drive,t,1);
        check(a.displacement().sub(b.displacement()).length()<1e-10,"frame rate independence");
        a.reset();a.kick(t,1);double peak=0;boolean reverse=false;
        for(int i=0;i<240;i++){
            var p=a.advance(1.0/120,Vec3.ZERO,t,1);
            peak=Math.max(peak,p.y());reverse|=p.y()<-.001;
        }
        check(peak*16>.5&&reverse,"visible target impulse and rebound");
        check(a.displacement().length()<1e-5,"settles at rest");
        System.out.printf(java.util.Locale.ROOT,"Default target peak: %.3f px%n",peak*16);
        int cases=0;
        for(double hz:new double[]{1,2.5,6})for(double damping:new double[]{.1,.4,.95})
            for(double amount:new double[]{0,1,2})for(double limit:new double[]{.01,.08,1}){
                var tuning=new ChestJiggle.Tuning(amount,hz,damping,3,2,2,2);
                a.reset();a.kick(tuning,limit);
                for(int i=0;i<240;i++){
                    var p=a.advance(1.0/30,new Vec3(40*Math.sin(i),18*Math.cos(i),30),tuning,limit);
                    check(p.finite()&&p.length()<=Math.min(limit,3.0/16)+1e-10,"bounded extreme response");
                    if(amount==0)check(p.equals(Vec3.ZERO),"zero amount");
                }
                cases++;
            }
        a.advance(1,drive,t,1);check(a.displacement().equals(Vec3.ZERO),"long gap reset");
        a.advance(.01,new Vec3(Double.NaN,0,0),t,1);check(a.displacement().equals(Vec3.ZERO),"invalid input reset");
        System.out.println("Chest jiggle cases: "+cases);
    }
    private static void check(boolean c,String message){if(!c)throw new AssertionError(message);}
}
