package net.susu609.siliconephysics;

import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.geometry.WedgeShape;

/** Verifies the production lattice's six-tetrahedron cell split on tapered geometry. */
public final class WedgeVolumeTest {
    public static void main(String[] args){run();}
    public static void run(){
        int cases=0,tets=0;
        int[][] split={{0,1,3,7},{0,3,2,7},{0,2,6,7},{0,6,4,7},{0,4,5,7},{0,5,1,7}};
        for(double width:new double[]{.1,.22,.5,1})for(double height:new double[]{.2,.5,1})
            for(boolean left:new boolean[]{false,true})for(boolean positive:new boolean[]{false,true})for(int n:new int[]{2,3,5}){
                var shape=new WedgeShape(width,height,.08,left,positive);
                var size=new Vec3(.6,.7,.8);double total=0;
                for(int z=0;z<n-1;z++)for(int y=0;y<n-1;y++)for(int x=0;x<n-1;x++){
                    Vec3[] p=new Vec3[8];int index=0;
                    for(int dz=0;dz<=1;dz++)for(int dy=0;dy<=1;dy++)for(int dx=0;dx<=1;dx++)
                        p[index++]=shape.point(Vec3.ZERO,size,(x+dx)/(double)(n-1),(y+dy)/(double)(n-1),(z+dz)/(double)(n-1));
                    for(int[] t:split){
                        double v=p[t[1]].sub(p[t[0]]).dot(p[t[2]].sub(p[t[0]]).cross(p[t[3]].sub(p[t[0]])))/6;
                        if(v<=0||!Double.isFinite(v))throw new AssertionError("inverted or collapsed tetrahedron");
                        total+=v;tets++;
                    }
                }
                double expected=size.x()*size.y()*size.z()*shape.volumeFactor();
                if(Math.abs(total-expected)>1e-10)throw new AssertionError("volume mismatch: "+total+" vs "+expected);
                cases++;
            }
        System.out.println("Wedge volume: "+cases+" grids, "+tets+" positive tetrahedra passed");
    }
}
