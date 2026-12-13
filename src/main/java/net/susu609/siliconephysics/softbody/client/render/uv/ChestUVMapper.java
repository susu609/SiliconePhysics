package net.susu609.siliconephysics.softbody.client.render.uv;

import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.geometry.ModelGeometry.Cube;
import net.susu609.siliconephysics.softbody.geometry.ChestSegment;
import net.susu609.siliconephysics.softbody.client.render.uv.SkinUVLayout.*;

/** Piecewise affine UV mapping in rest space. Expansion repeats boundary texels. */
public final class ChestUVMapper {
    public enum Mode { FIXED, ADAPTIVE, EXPANSION, ANCHORED, SEGMENTED }
    public record Coordinate(double u,double v){}
    public record Segment(ChestSegment.Role role,Cube parent,int sourceY,int sourceHeight){}
    public record Mapping(Cube torso,Cube owner,Face face,ChestSegment.Side side,boolean positiveZ,
                          Mode mode,Region region,double uMin,double uMax,double vMin,double vMax,boolean shared,AnchoredSkinProjection.Domain domain,Segment segment){
        public Coordinate raw(Vec3 p){
            if(!shared){
                Vec3 q=owner.inversePoint(p);
                double u=Face.axis(q,face.uAxis),v=Face.axis(q,face.vAxis);
                if(side!=null&&face.uAxis==0)u=(side==ChestSegment.Side.LEFT?.5:0)+u*.5;
                return new Coordinate(u,v);
            }
            Vec3 q=torso.inversePoint(p);
            double depth=(positiveZ?p.z()-torso.max().z():torso.min().z()-p.z());
            if(mode==Mode.SEGMENTED&&segment!=null){
                Vec3 local=owner.inversePoint(p);
                var result=SegmentedUV.project(segment.role()==ChestSegment.Role.INNER,q.x(),q.y(),local.x(),local.y(),
                    separationPixels(segment.parent(),p),uMin,uMax,new SegmentedUV.Band(vMin,vMax));
                return new Coordinate(result.u(),result.v());
            }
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
    private static double separationPixels(Cube parent,Vec3 point){
        Vec3 q=parent.inversePoint(point),s=parent.size();
        double x=outside(q.x())*s.x(),y=outside(q.y())*s.y(),z=outside(q.z())*s.z();
        return 16*Math.sqrt(x*x+y*y+z*z);
    }
    private static double outside(double n){return Math.max(0,Math.max(-n,n-1));}
    public static Mapping mapping(Cube torso,Cube owner,Face face,ChestSegment.Side side,
                                  boolean positiveZ,SkinUVLayout layout,Mode mode){
        return mapping(torso,owner,face,side,positiveZ,layout,mode,null);
    }
    public static Mapping mapping(Cube torso,Cube owner,Face face,ChestSegment.Side side,
                                  boolean positiveZ,SkinUVLayout layout,Mode mode,AnchoredSkinProjection.Domain domain){
        return mapping(torso,owner,face,side,positiveZ,layout,mode,domain,
            side==null?null:new Segment(ChestSegment.Role.OUTER,torso,SegmentedUV.DEFAULT_Y,SegmentedUV.DEFAULT_HEIGHT));
    }
    public static Mapping mapping(Cube torso,Cube owner,Face face,ChestSegment.Side side,
                                  boolean positiveZ,SkinUVLayout layout,Mode mode,AnchoredSkinProjection.Domain domain,Segment segment){
        boolean shared=side!=null&&mode!=Mode.FIXED;
        Face source=shared?(positiveZ?Face.SOUTH:Face.NORTH):face;
        Region r=layout.region(source);
        if(side==null)return new Mapping(torso,owner,face,null,positiveZ,mode,r,0,1,0,1,false,null,null);
        double lo=0,hi=1;
        if(shared||face.uAxis==0){lo=side==ChestSegment.Side.LEFT?.5:0;hi=lo+.5;}
        double du=Math.min((hi-lo)*.5,.5/r.uTexels()),dv=Math.min(.5,.5/r.vTexels());
        if(mode==Mode.SEGMENTED){
            if(segment==null)throw new IllegalArgumentException("missing segment");
            var band=SegmentedUV.band(segment.sourceY(),segment.sourceHeight(),r.vTexels());
            return new Mapping(torso,owner,face,side,positiveZ,mode,r,lo+du,hi-du,band.min(),band.max(),true,null,segment);
        }
        if(mode==Mode.ANCHORED){
            if(domain==null)domain=new AnchoredSkinProjection.Domain(torso.min().x()+lo*torso.size().x(),
                torso.min().x()+hi*torso.size().x(),torso.min().y(),torso.max().y(),.12);
            var band=AnchoredSkinProjection.band(domain.top(),Math.max(1,r.vTexels()));
            return new Mapping(torso,owner,face,side,positiveZ,mode,r,lo+du,hi-du,band.min(),band.max(),true,domain,null);
        }
        return new Mapping(torso,owner,face,side,positiveZ,mode,r,lo+du,hi-du,dv,1-dv,shared,null,null);
    }
    private static double clamp(double v,double lo,double hi){return Math.max(lo,Math.min(hi,v));}
}
