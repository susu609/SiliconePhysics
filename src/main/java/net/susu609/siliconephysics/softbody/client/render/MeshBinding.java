package net.susu609.siliconephysics.softbody.client.render;

import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.geometry.LatticeGenerator.Grid;
public record MeshBinding(int[] indices,double[] weights) {
    public MeshBinding {indices=indices.clone();weights=weights.clone();if(indices.length!=8||weights.length!=8)throw new IllegalArgumentException();}
    @Override public int[] indices(){return indices.clone();}
    @Override public double[] weights(){return weights.clone();}
    public static MeshBinding at(Grid g,double u,double v,double w){
        double x=Math.max(0,Math.min(1,u))*(g.nx()-1),y=Math.max(0,Math.min(1,v))*(g.ny()-1),z=Math.max(0,Math.min(1,w))*(g.nz()-1);
        int ix=Math.min((int)x,g.nx()-2),iy=Math.min((int)y,g.ny()-2),iz=Math.min((int)z,g.nz()-2);
        int[] ids=new int[8];double[] weights=new double[8];int i=0;
        for(int dz=0;dz<2;dz++)for(int dy=0;dy<2;dy++)for(int dx=0;dx<2;dx++){
            ids[i]=g.index(ix+dx,iy+dy,iz+dz);
            weights[i++]=(dx==0?1-(x-ix):x-ix)*(dy==0?1-(y-iy):y-iy)*(dz==0?1-(z-iz):z-iz);
        }
        return new MeshBinding(ids,weights);
    }
    public Vec3 sample(SoftBodyInstance b,double alpha){
        Vec3 p=Vec3.ZERO;
        for(int i=0;i<8;i++) p=p.add(b.interpolated(indices[i],alpha).mul(weights[i]));
        return p;
    }
}
