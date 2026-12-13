package net.susu609.siliconephysics.softbody.geometry;

import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.constraint.VolumeConstraint;
public final class MassDistributor {
    private MassDistributor(){}
    public static double[] distribute(Vec3[] points,int[][] tetrahedra,double density) {
        double[] mass=new double[points.length];
        for(int[] t:tetrahedra) {
            double m=Math.abs(VolumeConstraint.signedVolume(points[t[0]],points[t[1]],points[t[2]],points[t[3]]))*density/4;
            for(int id:t) mass[id]+=m;
        }
        return mass;
    }
}
