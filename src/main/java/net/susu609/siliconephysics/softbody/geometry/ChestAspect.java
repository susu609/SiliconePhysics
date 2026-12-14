package net.susu609.siliconephysics.softbody.geometry;

/** Piecewise-linear dimensions in model pixels. Size remains the depth reference. */
public final class ChestAspect {
    public record Dimensions(double width,double height){}
    private static final double[][] KEYS={{0,0,0},{1,1,.5},{2,2,1.5},{4,4,4},{6,5.5,6},{8,7,8},{10,8,10},{12,9,12},{14,10,14}};
    private ChestAspect(){}
    public static Dimensions at(double size){
        if(!Double.isFinite(size)||size<0||size>14)throw new IllegalArgumentException("invalid size");
        for(int i=1;i<KEYS.length;i++)if(size<=KEYS[i][0]){
            double[] a=KEYS[i-1],b=KEYS[i];double t=(size-a[0])/(b[0]-a[0]);
            return new Dimensions(a[1]+(b[1]-a[1])*t,a[2]+(b[2]-a[2])*t);
        }
        throw new AssertionError();
    }
}
