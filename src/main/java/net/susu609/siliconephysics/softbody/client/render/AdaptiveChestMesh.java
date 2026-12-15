package net.susu609.siliconephysics.softbody.client.render;

import java.util.*;
import java.util.function.ToDoubleFunction;
import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.geometry.*;
import net.susu609.siliconephysics.softbody.geometry.ModelGeometry.Cube;
import net.susu609.siliconephysics.softbody.geometry.LatticeGenerator.Grid;
import net.susu609.siliconephysics.softbody.client.render.MeshGenerator.*;
import net.susu609.siliconephysics.softbody.client.render.uv.*;
import net.susu609.siliconephysics.softbody.client.render.uv.SkinUVLayout.Face;

/** Builds a clipped rest-space union surface and binds it to the prepared lattice.
 * Independent lattices are not a welded manifold after deformation.
 */
public final class AdaptiveChestMesh {
    private static final double EPS=1e-9,AREA_EPS=1e-12;
    private static final int MAX_QUADS=32768;
    private record Solid(Cube cube,ChestSegment.Side side,ChestSegment.Role role,String parentId){}
    public record Patch(String ownerId,Face face,Quad quad){}
    public record Result(List<Patch> base,List<Patch> jacket){
        public Result {base=List.copyOf(base);jacket=List.copyOf(jacket);}
    }
    private AdaptiveChestMesh(){}
    public static Result build(Cube torso,List<ChestSegment> segments,Map<String,Grid> grids,
                               SkinUVLayout base,SkinUVLayout jacket,boolean positiveZ,
                               ChestUVMapper.Mode mode,double spacing){
        return build(torso,segments,grids,base,jacket,positiveZ,mode,spacing,.12);
    }
    public static Result build(Cube torso,List<ChestSegment> segments,Map<String,Grid> grids,
                               SkinUVLayout base,SkinUVLayout jacket,boolean positiveZ,
                               ChestUVMapper.Mode mode,double spacing,double top){
        return build(torso,segments,grids,base,jacket,positiveZ,mode,spacing,top,SegmentedUV.DEFAULT_Y,SegmentedUV.DEFAULT_HEIGHT);
    }
    public static Result build(Cube torso,List<ChestSegment> segments,Map<String,Grid> grids,
                               SkinUVLayout base,SkinUVLayout jacket,boolean positiveZ,
                               ChestUVMapper.Mode mode,double spacing,double top,int sourceY,int sourceHeight){
        return build(torso,segments,grids,base,jacket,positiveZ,mode,spacing,top,sourceY,sourceHeight,false);
    }
    public static Result build(Cube torso,List<ChestSegment> segments,Map<String,Grid> grids,
                               SkinUVLayout base,SkinUVLayout jacket,boolean positiveZ,
                               ChestUVMapper.Mode mode,double spacing,double top,int sourceY,int sourceHeight,boolean optimizeXL){
        if(!Double.isFinite(top)||top<0||top>1)throw new IllegalArgumentException("invalid UV anchor");
        if(!Double.isFinite(spacing)||spacing<=0||base.layer()!=SkinUVLayout.Layer.BASE
            ||(jacket!=null&&jacket.layer()!=SkinUVLayout.Layer.JACKET))
            throw new IllegalArgumentException("invalid mesh options");
        List<Solid> solids=new ArrayList<>();solids.add(new Solid(torso,null,null,null));
        for(var seg:segments)solids.add(new Solid(seg.cube(),seg.side(),seg.role(),seg.parentId()));
        Set<String> ids=new HashSet<>();
        for(Solid s:solids)if(!ids.add(s.cube.id())||!grids.containsKey(s.cube.id()))
            throw new IllegalArgumentException("missing or duplicate lattice");
        Map<ChestSegment.Side,AnchoredSkinProjection.Domain> domains=new EnumMap<>(ChestSegment.Side.class);
        if(mode==ChestUVMapper.Mode.ANCHORED)for(var side:ChestSegment.Side.values()){
            var points=segments.stream().filter(s->s.side()==side).flatMap(s->s.cube().corners().stream()).toList();
            if(points.isEmpty())continue;
            ToDoubleFunction<Vec3> y=p->p.y()+(positiveZ?p.z()-torso.max().z():torso.min().z()-p.z())*.35;
            domains.put(side,new AnchoredSkinProjection.Domain(
                points.stream().mapToDouble(Vec3::x).min().orElseThrow(),points.stream().mapToDouble(Vec3::x).max().orElseThrow(),
                points.stream().mapToDouble(y).min().orElseThrow(),points.stream().mapToDouble(y).max().orElseThrow(),top));
        }
        Map<String,Cube> byId=new HashMap<>();
        for(Solid s:solids)byId.put(s.cube.id(),s.cube);
        List<Patch> skin=new ArrayList<>(),wear=new ArrayList<>();
        for(int i=0;i<solids.size();i++){
            Solid s=solids.get(i);
            ChestUVMapper.Segment segment=s.role==null?null:new ChestUVMapper.Segment(s.role,byId.getOrDefault(s.parentId,torso),sourceY,sourceHeight);
            for(Face face:Face.values()){
                // The root is an internal interface, not a separate rendered face.
                if(s.cube.wedge()!=null&&face.axis==2&&face.side==s.cube.wedge().rear())continue;
                Vec3 a=facePoint(s.cube,face,0,0),b=facePoint(s.cube,face,1,0),d=facePoint(s.cube,face,0,1);
                Vec3 normal=b.sub(a).cross(d.sub(a));
                boolean flip=normal.dot(a.sub(s.cube.point(.5,.5,.5)))<0;
                Vec3 outward=normal.mul(flip?-1:1);
                boolean largeOuter=optimizeXL&&s.role==ChestSegment.Role.OUTER&&Math.max(s.cube.size().x(),s.cube.size().y())>8.0/16;
                double patchSpacing=mode==ChestUVMapper.Mode.SEGMENTED&&s.role!=null&&!largeOuter?Math.min(spacing,1.0/16):spacing;
                int nu=count(b.sub(a).length(),patchSpacing),nv=count(d.sub(a).length(),patchSpacing);
                // Subdivide at the owner's lattice planes too, so each patch samples local interpolation.
                Grid g=grids.get(s.cube.id());
                double[] us=cuts(nu,axisCount(g,face.uAxis)-1),vs=cuts(nv,axisCount(g,face.vAxis)-1);
                if(s.cube.wedge()!=null){
                    Grid parent=grids.get(torso.id());
                    us=rootCuts(us,s.cube,torso,parent,face.uAxis);
                    vs=rootCuts(vs,s.cube,torso,parent,face.vAxis);
                }
                for(int u=0;u<us.length-1;u++)for(int v=0;v<vs.length-1;v++){
                    Vec3 p=facePoint(s.cube,face,us[u],vs[v]),q=facePoint(s.cube,face,us[u+1],vs[v]);
                    Vec3 r=facePoint(s.cube,face,us[u+1],vs[v+1]),t=facePoint(s.cube,face,us[u],vs[v+1]);
                    List<List<Vec3>> visible=List.of(flip?List.of(p,t,r,q):List.of(p,q,r,t));
                    for(int j=0;j<solids.size()&&!visible.isEmpty();j++){
                        if(i==j)continue;
                        Cube blocker=solids.get(j).cube;
                        List<List<Vec3>> next=new ArrayList<>();
                        for(var poly:visible)next.addAll(subtract(poly,blocker,outward,i<j));
                        visible=next;
                    }
                    for(var poly:visible){
                        emit(skin,poly,s,face,solids,grids,ChestUVMapper.mapping(torso,s.cube,face,s.side,positiveZ,base,mode,s.side==null?null:domains.get(s.side),segment));
                        if(jacket!=null)emit(wear,poly,s,face,solids,grids,ChestUVMapper.mapping(torso,s.cube,face,s.side,positiveZ,jacket,mode,s.side==null?null:domains.get(s.side),segment));
                    }
                }
            }
        }
        return new Result(skin,wear);
    }
    private static int count(double length,double spacing){
        double n=Math.ceil(length/spacing);if(n>128)throw new IllegalArgumentException("mesh subdivision budget");return Math.max(1,(int)n);
    }
    private static int axisCount(Grid g,int a){return a==0?g.nx():a==1?g.ny():g.nz();}
    private static double[] cuts(int n,int lattice){
        TreeSet<Double> s=new TreeSet<>();for(int i=0;i<=n;i++)s.add(i/(double)n);
        for(int i=0;i<=lattice;i++)s.add(i/(double)lattice);return s.stream().mapToDouble(Double::doubleValue).toArray();
    }
    // Split the root edges at parent lattice planes too. Both sides then use
    // the same piecewise-linear torso edge even when tessellation differs.
    private static double[] rootCuts(double[] cuts,Cube child,Cube parent,Grid grid,int axis){
        if(axis==2)return cuts;
        double rear=child.wedge().rear();
        double lo=Face.axis(child.point(0,0,rear),axis),hi=Face.axis(child.point(1,1,rear),axis);
        if(hi-lo<EPS)return cuts;
        TreeSet<Double> values=new TreeSet<>();for(double t:cuts)values.add(t);
        int n=axisCount(grid,axis)-1;
        double p0=Face.axis(parent.min(),axis),length=Face.axis(parent.size(),axis);
        for(int i=1;i<n;i++){
            double t=(p0+length*i/n-lo)/(hi-lo);if(t>EPS&&t<1-EPS)values.add(t);
        }
        return values.stream().mapToDouble(Double::doubleValue).toArray();
    }
    private static Vec3 facePoint(Cube c,Face f,double u,double v){
        double[] a=new double[3];a[f.axis]=f.side;a[f.uAxis]=u;a[f.vAxis]=v;return c.point(a[0],a[1],a[2]);
    }
    /** Convex polygon minus a convex box. Keep disjoint exterior fragments at each plane. */
    private static List<List<Vec3>> subtract(List<Vec3> polygon,Cube blocker,Vec3 outward,boolean preferOwner){
        List<Vec3> remaining=polygon;
        List<List<Vec3>> out=new ArrayList<>();
        for(Face plane:Face.values()){
            // Wedge inverse coordinates are not affine across depth. Clip
            // against the actual planar face instead of interpolating them.
            Vec3 origin=facePoint(blocker,plane,0,0);
            Vec3 n=facePoint(blocker,plane,1,0).sub(origin).cross(facePoint(blocker,plane,0,1).sub(origin));
            double length=n.length();if(length<AREA_EPS)return List.of(polygon);
            Vec3 inward=n.mul((n.dot(blocker.point(.5,.5,.5).sub(origin))>0?1:-1)/length);
            ToDoubleFunction<Vec3> distance=p->p.sub(origin).dot(inward);
            if(remaining.stream().allMatch(p->Math.abs(distance.applyAsDouble(p))<=EPS)){
                // Coplanar exterior faces: keep one owner. Opposing normals represent an internal interface.
                if(inward.dot(outward)<0&&preferOwner){out.add(remaining);return out;}
                continue;
            }
            List<Vec3> outside=clip(remaining,p->-distance.applyAsDouble(p));
            if(area(outside)>AREA_EPS)out.add(outside);
            remaining=clip(remaining,distance);
            if(area(remaining)<=AREA_EPS)break;
        }
        return out;
    }
    private static List<Vec3> clip(List<Vec3> poly,ToDoubleFunction<Vec3> distance){
        if(poly.isEmpty())return poly;
        List<Vec3> out=new ArrayList<>();Vec3 a=poly.get(poly.size()-1);double da=snap(distance.applyAsDouble(a));
        for(Vec3 b:poly){
            double db=snap(distance.applyAsDouble(b));
            if((da>=0)!=(db>=0))append(out,a.lerp(b,da/(da-db)));
            if(db>=0)append(out,b);
            a=b;da=db;
        }
        if(out.size()>1&&out.get(0).sub(out.get(out.size()-1)).length()<EPS)out.remove(out.size()-1);
        return out;
    }
    private static double snap(double d){return Math.abs(d)<EPS?0:d;}
    private static void append(List<Vec3> out,Vec3 p){if(out.isEmpty()||out.get(out.size()-1).sub(p).length()>EPS)out.add(p);}
    private static double area(List<Vec3> p){
        if(p.size()<3)return 0;Vec3 n=Vec3.ZERO;
        for(int i=1;i<p.size()-1;i++)n=n.add(p.get(i).sub(p.get(0)).cross(p.get(i+1).sub(p.get(0))));
        return n.length()*.5;
    }
    /** Split wherever the affine UV map starts clamping; no interpolation across clamp discontinuities in slope. */
    private static void emit(List<Patch> out,List<Vec3> poly,Solid owner,Face face,List<Solid> solids,
                             Map<String,Grid> grids,ChestUVMapper.Mapping map){
        List<List<Vec3>> pieces=List.of(poly);
        if(owner.side!=null&&owner.cube.wedge()==null&&map.mode()!=ChestUVMapper.Mode.SEGMENTED){
            for(double bound:new double[]{map.uMin(),map.uMax()})pieces=split(pieces,p->map.raw(p).u()-bound);
            for(double bound:new double[]{map.vMin(),map.vMax()})pieces=split(pieces,p->map.raw(p).v()-bound);
        }
        for(var piece:pieces){
            // Minecraft consumes quads; triangles are represented by a repeated last vertex.
            if(piece.size()==4){
                add(out,owner,face,new Quad(vertex(piece.get(0),owner,solids,grids,map),vertex(piece.get(1),owner,solids,grids,map),
                    vertex(piece.get(2),owner,solids,grids,map),vertex(piece.get(3),owner,solids,grids,map)));
            }else for(int i=1;i<piece.size()-1;i++){
                List<Vec3> tri=List.of(piece.get(0),piece.get(i),piece.get(i+1));
                if(area(tri)<=AREA_EPS)continue;
                Vertex a=vertex(tri.get(0),owner,solids,grids,map),b=vertex(tri.get(1),owner,solids,grids,map),c=vertex(tri.get(2),owner,solids,grids,map);
                add(out,owner,face,new Quad(a,b,c,c));
            }
        }
    }
    private static List<List<Vec3>> split(List<List<Vec3>> polygons,ToDoubleFunction<Vec3> d){
        List<List<Vec3>> out=new ArrayList<>();
        for(var p:polygons){
            boolean pos=p.stream().anyMatch(q->d.applyAsDouble(q)>EPS),neg=p.stream().anyMatch(q->d.applyAsDouble(q)<-EPS);
            if(!pos||!neg){out.add(p);continue;}
            List<Vec3> a=clip(p,d),b=clip(p,q->-d.applyAsDouble(q));
            if(area(a)>AREA_EPS)out.add(a);if(area(b)>AREA_EPS)out.add(b);
        }
        return out;
    }
    private static void add(List<Patch> out,Solid owner,Face face,Quad quad){
        if(out.size()>=MAX_QUADS)throw new IllegalArgumentException("adaptive mesh quad budget");
        out.add(new Patch(owner.cube.id(),face,quad));
    }
    private static Vertex vertex(Vec3 p,Solid owner,List<Solid> solids,Map<String,Grid> grids,ChestUVMapper.Mapping map){
        // Identical rest-space seam vertices select the same lattice deterministically.
        Cube c=owner.cube;
        for(Solid s:solids)if(s.cube.contains(p)&&onBoundary(s.cube,p)){c=s.cube;break;}
        Vec3 q=c.inversePoint(p);var uv=map.sample(p);
        return new Vertex(MeshBinding.at(grids.get(c.id()),q.x(),q.y(),q.z()),uv.u(),uv.v());
    }
    private static boolean onBoundary(Cube c,Vec3 p){
        Vec3 q=c.inversePoint(p);
        for(int a=0;a<3;a++){double v=Face.axis(q,a);if(Math.abs(v)<EPS||Math.abs(v-1)<EPS)return true;}
        return false;
    }
}
