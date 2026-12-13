package net.susu609.siliconephysics.softbody.client.render;

import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.client.render.MeshGenerator.*;
public final class MeshDeformer {
    public record SurfaceVertex(Vec3 position,double u,double v,Vec3 normal){}
    public SurfaceVertex[] deform(Quad quad,SoftBodyInstance instance,double alpha){
        Vertex[] v={quad.a(),quad.b(),quad.c(),quad.d()};Vec3[] p=new Vec3[4];
        for(int i=0;i<4;i++)p[i]=v[i].binding().sample(instance,alpha);
        Vec3 n=p[1].sub(p[0]).cross(p[2].sub(p[0])).add(p[2].sub(p[0]).cross(p[3].sub(p[0])));
        double l=n.length();n=l>1e-10?n.mul(1/l):Vec3.ZERO;
        SurfaceVertex[] out=new SurfaceVertex[4];
        for(int i=0;i<4;i++)out[i]=new SurfaceVertex(p[i],v[i].u(),v[i].v(),n);
        return out;
    }
}
