package net.susu609.siliconephysics;

import net.susu609.siliconephysics.softbody.geometry.ChestAspect;

public final class ChestAspectTest {
    public static void main(String[] args){run();}
    public static void run(){
        double w=0,h=0;
        for(int i=0;i<=56;i++){
            var d=ChestAspect.at(i*.25);
            check(d.width()>=w&&d.height()>=h,"monotonic dimensions");w=d.width();h=d.height();
        }
        check(ChestAspect.at(1).equals(new ChestAspect.Dimensions(1,.5)),"small horizontal");
        check(ChestAspect.at(4).equals(new ChestAspect.Dimensions(4,4)),"square");
        check(ChestAspect.at(8).equals(new ChestAspect.Dimensions(7,8)),"large vertical");
        check(ChestAspect.at(14).equals(new ChestAspect.Dimensions(10,14)),"XL vertical");
        check(ChestAspect.at(7).equals(new ChestAspect.Dimensions(6.25,7)),"interpolated");
        System.out.println("Chest aspect tests passed: 57 quarter-pixel sizes");
    }
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
}
