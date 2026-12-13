package net.susu609.siliconephysics;

import net.susu609.siliconephysics.softbody.client.render.uv.SegmentedUV;

public final class SegmentedUVTest {
    public static void main(String[] args){run();}
    public static void run(){
        var def=SegmentedUV.band(1,5,12);
        near(def.min(),1.5/12);near(def.max(),5.5/12);
        int cases=0;
        for(int y=0;y<9;y++)for(int h=1;h<=9-y;h++)for(int side=0;side<2;side++){
            var band=SegmentedUV.band(y,h,12);double lo=side*.5+.0625,hi=(side+1)*.5-.0625;
            for(double u:new double[]{-2,.2,.7,2})for(double v:new double[]{-2,.15,.5,2})
                for(double x:new double[]{0,.5,1})for(double z:new double[]{0,.5,1}){
                    var inner=SegmentedUV.project(true,u,v,x,z,0,lo,hi,band);
                    var seam=SegmentedUV.project(false,u,v,x,z,0,lo,hi,band);
                    near(inner.u(),seam.u());near(inner.v(),seam.v());
                    var front=SegmentedUV.project(false,u,v,x,z,2,lo,hi,band);
                    near(front.u(),lo+(hi-lo)*x);near(front.v(),band.min()+(band.max()-band.min())*z);
                    var mid=SegmentedUV.project(false,u,v,x,z,.5,lo,hi,band);
                    near(mid.u(),(inner.u()+front.u())*.5);near(mid.v(),(inner.v()+front.v())*.5);
                    check(mid.u()>=lo-1e-12&&mid.u()<=hi+1e-12&&mid.v()>=band.min()-1e-12&&mid.v()<=band.max()+1e-12,"source bounds");
                    cases++;
                }
        }
        System.out.println("Segmented UV cases: "+cases);
    }
    private static void near(double a,double b){check(Math.abs(a-b)<1e-10,a+" != "+b);}
    private static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
}
