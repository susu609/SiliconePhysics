package net.susu609.siliconephysics;

import net.susu609.siliconephysics.softbody.client.camera.ConfigOrbitCamera;

public final class ConfigOrbitCameraTest {
    public static void main(String[] args){run();System.out.println("Orbit camera tests passed");}
    public static void run(){
        var camera=new ConfigOrbitCamera(30);
        near(camera.target().yaw(),-150,1e-5,"front yaw");
        near(camera.target().distance(),3.4,1e-9,"default distance");
        camera.drag(40,10000);
        near(camera.target().yaw(),-128,1e-5,"horizontal drag");
        near(camera.target().pitch(),65,1e-5,"upper pitch");
        camera.drag(0,-10000);near(camera.target().pitch(),-65,1e-5,"lower pitch");
        camera.zoom(1000);near(camera.target().distance(),1.5,1e-9,"near zoom");
        camera.zoom(-1000);near(camera.target().distance(),8,1e-9,"far zoom");
        camera.drag(Double.NaN,0);camera.zoom(Double.NaN);
        check(Float.isFinite(camera.target().yaw()),"invalid input");
        camera.reset();
        near(camera.target().yaw(),-150,1e-5,"reset yaw");
        near(camera.target().pitch(),8,1e-5,"reset pitch");
        near(camera.target().distance(),3.4,1e-9,"reset distance");
        var a=new ConfigOrbitCamera(0);var b=new ConfigOrbitCamera(0);
        a.drag(80,30);b.drag(80,30);a.zoom(3);b.zoom(3);
        ConfigOrbitCamera.View av=null,bv=null;
        for(int i=0;i<30;i++)av=a.advance(1.0/30);
        for(int i=0;i<144;i++)bv=b.advance(1.0/144);
        near(av.yaw(),bv.yaw(),1e-4,"FPS independent yaw");
        near(av.pitch(),bv.pitch(),1e-4,"FPS independent pitch");
        near(av.distance(),bv.distance(),1e-8,"FPS independent distance");
        for(int i=0;i<1000;i++){
            camera.drag(150,1);var v=camera.advance(1.0/60);
            check(v.yaw()>=-180&&v.yaw()<=180&&v.pitch()>=-65&&v.pitch()<=65,"wrapped finite angles");
        }
        camera.reset();for(int i=0;i<60;i++)camera.advance(1.0/60);
        near(camera.advance(0).yaw(),-150,1e-3,"reset convergence");
        var fast=new ConfigOrbitCamera(180);
        fast.drag(400,0);
        check(fast.advance(.01).yaw()>0,"fast drag preserves direction");
    }
    private static void near(double a,double b,double eps,String message){check(Math.abs(a-b)<eps,message);}
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
