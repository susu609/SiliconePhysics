package net.susu609.siliconephysics;

import net.susu609.siliconephysics.character.*;

public final class BodyMorphLayoutTest {
    public static void main(String[] args){run();System.out.println("Body morph layout tests passed");}
    public static void run(){
        var identity=new BodyMorphLayout(BodyMorph.DEFAULT);
        for(String part:new String[]{"head","body","leftArm","rightArm","leftLeg","rightLeg"}){
            check(identity.scale(part).equals(new BodyMorphLayout.Scale(1,1,1)),"identity scale");
            var o=identity.offset(part,5,2,0);near(o.x(),0);near(o.y(),0);near(o.z(),0);
        }
        int cases=0;
        for(var mode:BodyMorph.Mode.values())for(int height:new int[]{75,80,90,100,110,120,130,135})
            for(int head:new int[]{85,100,115})for(int torso:new int[]{75,100,130})for(int legs:new int[]{65,100,150})for(int width:new int[]{75,100,125}){
                var layout=new BodyMorphLayout(new BodyMorph(mode,height,head,torso,100,legs,width));
                near(layout.heightPixels(),32*height/100.0);
                near(12+layout.pelvisOffset()+12*layout.scale("leftLeg").y(),24);
                near(layout.shoulderOffset()+12*layout.scale("body").y(),12+layout.pelvisOffset());
                near(layout.shoulderOffset()-8*layout.scale("head").y(),24-layout.heightPixels());
                near(layout.offset("leftArm",5,2,0).x()+layout.offset("rightArm",-5,2,0).x(),0);
                check(layout.scale("leftArm").equals(layout.scale("leftSleeve")),"overlay scale");
                cases++;
            }
        System.out.println("Body morph cases: "+cases);
    }
    private static void near(double a,double b){check(Math.abs(a-b)<1e-9,a+" != "+b);}
    private static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
}
