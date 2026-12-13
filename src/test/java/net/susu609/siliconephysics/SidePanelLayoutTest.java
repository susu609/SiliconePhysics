package net.susu609.siliconephysics;

import net.susu609.siliconephysics.softbody.client.gui.SidePanelLayout;

public final class SidePanelLayoutTest {
    public static void run(){
        for(int w:new int[]{320,480,640,854,1280,1920})for(int h:new int[]{180,240,360,480,1080}){
            var p=SidePanelLayout.of(w,h);
            check(p.rightX()-4-p.leftWidth()>w*.35,"unobstructed center");
            check(p.rightX()+p.rightWidth()==w-4,"right anchor");
            check(p.navHeight()<=h-8,"navigation fits");
            check(p.panelHeight()<=h-8,"settings fit");
        }
    }
    public static void main(String[] args){run();System.out.println("Side panel layout tests passed");}
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
