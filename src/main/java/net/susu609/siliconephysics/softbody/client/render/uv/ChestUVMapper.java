package net.susu609.siliconephysics.softbody.client.render.uv;

import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.geometry.ModelGeometry.Cube;
import net.susu609.siliconephysics.softbody.geometry.ChestSegment;
import net.susu609.siliconephysics.softbody.client.render.uv.SkinUVLayout.*;

/** Piecewise affine UV mapping in rest space. Expansion repeats boundary texels. */
public final class ChestUVMapper {
    public enum Mode { FIXED, ADAPTIVE, EXPANSION, ANCHORED }
    public record Coordinate(double u,double v){}
    public record Mapping(Cube torso,Cube owner,Face face,ChestSegment.Side side,boolean positiveZ,
                          Mode mode,Region region,double uMin,double uMax,double vMin,double vMax,boolean shared,AnchoredSkinProjection.Domain domain){
        public Coordinate raw(Vec3 p){
            if(!shared){
                Vec3 q=owner.inversePoint(p);
                double u=Face.axis(q,face.uAxis),v=Face.axis(q,face.vAxis);
                if(side!=null&&face.uAxis==0)u=(side==ChestSegment.Side.LEFT?.5:0)+u*.5;
                return new Coordinate(u,v);
            }
            Vec3 q=torso.inversePoint(p);
            double depth=(positiveZ?p.z()-torso.max().z():torso.min().z()-p.z());
            if(mode==Mode.ANCHORED&&domain!=null)
                return new Coordinate(domain.u(p.x(),uMin,uMax),domain.v(p.y()+depth*.35,vMin,vMax));
            if(mode==Mode.EXPANSION)
                return new Coordinate(.5+(p.x()-torso.point(.5,0,0).x())*16/region.uTexels(),
                    (p.y()-torso.min().y()+depth)*16/region.vTexels());
            return new Coordinate(q.x(),q.y()+depth*.5/torso.size().y());
        }
        public UV sample(Vec3 p){
            Coordinate c=raw(p);
            return region.at(clamp(c.u(),uMin,uMax),clamp(c.v(),vMin,vMax));
        }
    }
    private ChestUVMapper(){}
    public static Mapping mapping(Cube torso,Cube owner,Face face,ChestSegment.Side side,
                                  boolean positiveZ,SkinUVLayout layout,Mode mode){
        return mapping(torso,owner,face,side,positiveZ,layout,mode,null);
    }
    public static Mapping mapping(Cube torso,Cube owner,Face face,ChestSegment.Side side,
                                  boolean positiveZ,SkinUVLayout layout,Mode mode,AnchoredSkinProjection.Domain domain){
        boolean shared=side!=null&&mode!=Mode.FIXED;
        Face source=shared?(positiveZ?Face.SOUTH:Face.NORTH):face;
        Region r=layout.region(source);
        if(side==null)return new Mapping(torso,owner,face,null,positiveZ,mode,r,0,1,0,1,false,null);
        double lo=0,hi=1;
        if(shared||face.uAxis==0){lo=side==ChestSegment.Side.LEFT?.5:0;hi=lo+.5;}
        double du=Math.min((hi-lo)*.5,.5/r.uTexels()),dv=Math.min(.5,.5/r.vTexels());
        if(mode==Mode.ANCHORED){
            if(domain==null)domain=new AnchoredSkinProjection.Domain(torso.min().x()+lo*torso.size().x(),
                torso.min().x()+hi*torso.size().x(),torso.min().y(),torso.max().y(),.12);
            var band=AnchoredSkinProjection.band(domain.top(),Math.max(1,r.vTexels()));
            return new Mapping(torso,owner,face,side,positiveZ,mode,r,lo+du,hi-du,band.min(),band.max(),true,domain);
        }
        return new Mapping(torso,owner,face,side,positiveZ,mode,r,lo+du,hi-du,dv,1-dv,shared,null);
    }
    private static double clamp(double v,double lo,double hi){return Math.max(lo,Math.min(hi,v));}
}
