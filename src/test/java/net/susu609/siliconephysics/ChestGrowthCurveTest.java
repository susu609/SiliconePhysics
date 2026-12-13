package net.susu609.siliconephysics;

import net.susu609.siliconephysics.softbody.geometry.ChestGrowthCurve;
import net.susu609.siliconephysics.softbody.client.render.uv.AnchoredSkinProjection;

public final class ChestGrowthCurveTest {
    public static void main(String[] args){run();System.out.println("Chest growth and anchored UV tests passed");}
    public static void run(){
        int cases=0;
        for(double aspect:new double[]{.5,1,1.5})for(double ratio:new double[]{.1,.8,1})
            for(double threshold:new double[]{4,8,12})for(double growth:new double[]{.5,1,1.5})for(double pitch:new double[]{0,20,45}){
                double width=0,height=0,depth=0;
                for(int i=0;i<=56;i++){
                    double s=i*.25;var q=ChestGrowthCurve.at(s,aspect,ratio,threshold,growth,pitch);
                    check(q.width()>=width-1e-9&&q.height()>=height-1e-9&&q.depth()>=depth-1e-9,"monotonic growth");
                    check(q.width()<=6&&q.pitch()>=0&&q.pitch()<=pitch+1e-9,"shape limits");
                    check(s<=threshold?q.extension()==0:q.extension()>0,"extension threshold");
                    width=q.width();height=q.height();depth=q.depth();cases++;
                }
            }
        var baseline=ChestGrowthCurve.at(4,1,.8,8,1,20);near(baseline.width(),4);near(baseline.height(),4);near(baseline.depth(),3.2);
        var small=ChestGrowthCurve.at(.5,1,.8,8,1,20);near(small.depth(),.05);check(small.width()>2.8&&small.pitch()<2,"broad shallow patch");
        var xl=ChestGrowthCurve.at(12,1,.8,8,1,20);near(xl.width(),6);near(xl.depth(),7.76);check(xl.extension()>0,"XL inner");
        var band=AnchoredSkinProjection.band(.12,12);check(band.min()>.12&&band.max()<.5,"upper source band");
        var domain=new AnchoredSkinProjection.Domain(0,1,0,2,.12);
        near(domain.u(.5,.5,1),.75);near(domain.v(0,band.min(),band.max()),band.min());near(domain.v(2,band.min(),band.max()),band.max());
        near(domain.v(1,band.min(),band.max()),(band.min()+band.max())*.5);
        var end=AnchoredSkinProjection.band(.99,12);check(end.max()<1&&end.min()<end.max(),"band near bottom");
        System.out.println("Growth cases: "+cases);
    }
    private static void near(double a,double b){check(Math.abs(a-b)<1e-9,a+" != "+b);}
    private static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
}
