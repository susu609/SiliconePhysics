package net.susu609.siliconephysics.softbody.client.render.uv;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.client.render.MeshGenerator.Corner;

/** UVs extracted from the actual torso faces; no hard-coded skin mirroring. */
public final class SkinUVLayout {
    public enum Face {
        WEST(0,0,2,1), EAST(0,1,2,1), TOP(1,0,0,2), BOTTOM(1,1,0,2),
        NORTH(2,0,0,1), SOUTH(2,1,0,1);
        public final int axis,side,uAxis,vAxis;
        Face(int axis,int side,int uAxis,int vAxis){this.axis=axis;this.side=side;this.uAxis=uAxis;this.vAxis=vAxis;}
        public static double axis(Vec3 p,int a){return a==0?p.x():a==1?p.y():p.z();}
    }
    public enum Layer { BASE, JACKET }
    public record UV(double u,double v){}
    public record Region(UV origin,UV uEnd,UV vEnd){
        public UV at(double u,double v){
            return new UV(origin.u()+(uEnd.u()-origin.u())*u+(vEnd.u()-origin.u())*v,
                origin.v()+(uEnd.v()-origin.v())*u+(vEnd.v()-origin.v())*v);
        }
        public double uTexels(){return Math.hypot(uEnd.u()-origin.u(),uEnd.v()-origin.v())*64;}
        public double vTexels(){return Math.hypot(vEnd.u()-origin.u(),vEnd.v()-origin.v())*64;}
    }
    private final Layer layer;
    private final Map<Face,Region> regions;
    private SkinUVLayout(Layer layer,Map<Face,Region> regions){this.layer=layer;this.regions=Map.copyOf(regions);}
    public Layer layer(){return layer;}
    public Region region(Face face){
        Region r=regions.get(face);if(r==null)throw new IllegalArgumentException("missing torso UV face "+face);return r;
    }
    public static SkinUVLayout capture(Layer layer,List<List<Corner>> faces){
        Map<Face,Region> out=new EnumMap<>(Face.class);
        for(Face f:Face.values()){
            for(var quad:faces){
                if(quad.size()!=4||!quad.stream().allMatch(c->Math.abs(Face.axis(c.coordinate(),f.axis)-f.side)<1e-6))continue;
                UV a=corner(quad,f,0,0),b=corner(quad,f,1,0),c=corner(quad,f,0,1),d=corner(quad,f,1,1);
                Region r=new Region(a,b,c);UV predicted=r.at(1,1);
                if(r.uTexels()<.99||r.vTexels()<.99||Math.abs(predicted.u()-d.u())+Math.abs(predicted.v()-d.v())>1e-6
                    ||Math.abs((b.u()-a.u())*(c.u()-a.u())+(b.v()-a.v())*(c.v()-a.v()))>1e-9)
                    throw new IllegalArgumentException("invalid rectangular torso UV");
                out.put(f,r);break;
            }
        }
        if(out.size()!=6)throw new IllegalArgumentException("six torso UV faces required");
        return new SkinUVLayout(Objects.requireNonNull(layer),out);
    }
    private static UV corner(List<Corner> q,Face f,int u,int v){
        Corner c=q.stream().filter(p->Math.abs(Face.axis(p.coordinate(),f.uAxis)-u)<1e-6
            &&Math.abs(Face.axis(p.coordinate(),f.vAxis)-v)<1e-6).findFirst().orElseThrow();
        if(!Double.isFinite(c.u())||!Double.isFinite(c.v())||c.u()<0||c.u()>1||c.v()<0||c.v()>1)
            throw new IllegalArgumentException("UV outside skin");
        return new UV(c.u(),c.v());
    }
}
