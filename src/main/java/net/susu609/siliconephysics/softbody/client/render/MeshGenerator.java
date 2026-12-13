package net.susu609.siliconephysics.softbody.client.render;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.geometry.LatticeGenerator.Grid;
/** Subdivides a face supplied by an adapter in normalized cube coordinates, preserving corner UVs. */
public final class MeshGenerator {
    public record Corner(Vec3 coordinate,double u,double v){}
    public record Vertex(MeshBinding binding,double u,double v){}
    public record Quad(Vertex a,Vertex b,Vertex c,Vertex d){}
    private Vertex vertex(Grid grid,Corner a,Corner b,Corner c,Corner d,double u,double v){
        Vec3 p=a.coordinate().lerp(b.coordinate(),u).lerp(d.coordinate().lerp(c.coordinate(),u),v);
        double tu=(a.u()*(1-u)+b.u()*u)*(1-v)+(d.u()*(1-u)+c.u()*u)*v;
        double tv=(a.v()*(1-u)+b.v()*u)*(1-v)+(d.v()*(1-u)+c.v()*u)*v;
        return new Vertex(MeshBinding.at(grid,p.x(),p.y(),p.z()),tu,tv);
    }
    public List<Quad> subdivide(Grid grid,Corner a,Corner b,Corner c,Corner d,int nx,int ny){
        if(nx<1||ny<1||nx>128||ny>128)throw new IllegalArgumentException("subdivision");
        List<Quad> out=new ArrayList<>();
        for(int j=0;j<ny;j++)for(int i=0;i<nx;i++){
            double u=(double)i/nx,v=(double)j/ny,U=(double)(i+1)/nx,V=(double)(j+1)/ny;
            out.add(new Quad(vertex(grid,a,b,c,d,u,v),vertex(grid,a,b,c,d,U,v),
                vertex(grid,a,b,c,d,U,V),vertex(grid,a,b,c,d,u,V)));
        }
        return List.copyOf(out);
    }
}
