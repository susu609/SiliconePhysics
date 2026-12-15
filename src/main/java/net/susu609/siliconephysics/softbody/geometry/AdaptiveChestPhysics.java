package net.susu609.siliconephysics.softbody.geometry;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.constraint.*;
import net.susu609.siliconephysics.softbody.client.render.MeshBinding;
import net.susu609.siliconephysics.softbody.geometry.ModelGeometry.Cube;
import net.susu609.siliconephysics.softbody.geometry.ChestSegment.Role;

/** Offline-ready adaptive lattice. Does not activate the player renderer. */
public final class AdaptiveChestPhysics {
    private static final Vec3[] AXES={new Vec3(1,0,0),new Vec3(0,1,0),new Vec3(0,0,1)};
    private AdaptiveChestPhysics(){}
    public enum Fallback { NONE, GEOMETRY, OUTER_ONLY, BASE_ONLY }
    public record Seam(String childId,String parentId,Vec3 restPoint,MeshBinding child,MeshBinding parent){
        public double error(SoftBodyInstance state){
            return child.sample(state,1).sub(parent.sample(state,1)).sub(target(child,state).sub(target(parent,state))).length();
        }
        private static Vec3 target(MeshBinding b,SoftBodyInstance s){
            int[] ids=b.indices();double[] w=b.weights();Vec3 p=Vec3.ZERO;
            for(int i=0;i<ids.length;i++)p=p.add(s.targets[ids[i]].mul(w[i]));
            return p;
        }
    }
    public record Response(int node,ChestSegment.Side side,double gain){}
    public record Result(SoftBodyTemplate template,Map<String,LatticeGenerator.Grid> grids,
                         List<ChestSegment> segments,List<Seam> seams,List<Response> response,
                         Map<String,Double> assignedVolume,Fallback fallback){
        public Result {
            grids=Map.copyOf(grids);segments=List.copyOf(segments);seams=List.copyOf(seams);
            response=List.copyOf(response);assignedVolume=Map.copyOf(assignedVolume);
        }
    }
    public static Result prepare(ModelGeometry base,Cube torso,boolean positiveZ,
            double width,double height,double depth,double top,AdaptiveChestProfile profile,
            SoftBodyMaterial material,SoftBodyMaterial chest,SoftBodySettings settings,double compliance){
        if(!base.cubes().contains(torso)||!Double.isFinite(compliance)||compliance<0)
            throw new IllegalArgumentException("invalid torso or attachment compliance");
        var kinds=new GeometryClassifier().classify(base);
        if(kinds.get(torso.id())!=GeometryClassifier.Kind.SOLID)throw new IllegalArgumentException("torso must be solid");
        long baseMinimum=kinds.values().stream().filter(k->k==GeometryClassifier.Kind.SOLID).count()*8L;
        if(baseMinimum>settings.maxNodes())throw new IllegalArgumentException("base exceeds node budget");
        var shape=AdaptiveChestGeometry.fit(torso,positiveZ,width,height,depth,top,profile);
        Fallback fallback=shape.extensionFallback()?Fallback.GEOMETRY:Fallback.NONE;
        if(minimum(baseMinimum,shape.segments())>settings.maxNodes()
            ||shape.segments().stream().anyMatch(s->s.role()==Role.INNER&&!viable(s.cube()))){
            shape=AdaptiveChestGeometry.fit(torso,positiveZ,width,height,depth,top,profile,false);
            fallback=Fallback.OUTER_ONLY;
        }
        List<ChestSegment> segments=shape.segments();
        if(minimum(baseMinimum,segments)>settings.maxNodes()||segments.stream().anyMatch(s->!viable(s.cube()))){
            segments=List.of();fallback=Fallback.BASE_ONLY;
        }
        List<Cube> cubes=new ArrayList<>(base.cubes());Map<String,LatticeGenerator.Region> regions=new HashMap<>();
        SoftBodyMaterial inner=new SoftBodyMaterial(chest.density(),chest.stretchCompliance()*.25,
            chest.volumeCompliance(),chest.poseCompliance()*.25,chest.jointCompliance(),Math.max(chest.damping(),material.damping()));
        for(var s:segments){
            cubes.add(s.cube());regions.put(s.cube().id(),new LatticeGenerator.Region(s.role()==Role.INNER?inner:chest,s.role()==Role.INNER?2:3));
        }
        var generated=new LatticeGenerator().generate(new ModelGeometry(cubes),material,settings,regions);
        var template=generated.template();var grids=generated.grids();
        List<Constraint> constraints=new ArrayList<>(template.constraints());
        List<Seam> seams=new ArrayList<>();List<Response> response=new ArrayList<>();
        Map<String,Cube> byId=new HashMap<>();byId.put(torso.id(),torso);
        List<Cube> union=new ArrayList<>();union.add(torso);
        for(var s:segments){byId.put(s.cube().id(),s.cube());union.add(s.cube());}
        // Wedge roots touch the torso surface without positive volume overlap;
        // the two mirrored wedges occupy disjoint half-spaces.
        boolean wedge=segments.stream().anyMatch(s->s.cube().wedge()!=null);
        Map<String,Double> volume=new LinkedHashMap<>();
        if(wedge)for(Cube c:union)volume.put(c.id(),c.volume());
        else volume.putAll(sharedVolumes(union));
        List<SoftBodyTemplate.Node> nodes=new ArrayList<>(template.nodes());
        for(Cube c:union){
            var g=grids.get(c.id());double factor=volume.get(c.id())/c.volume();
            for(int i=g.start();i<g.start()+g.nx()*g.ny()*g.nz();i++){
                var n=nodes.get(i);nodes.set(i,new SoftBodyTemplate.Node(n.part(),n.local(),n.mass()*factor,n.damping()));
            }
        }
        for(var s:segments){
            Cube child=s.cube(),parent=Objects.requireNonNull(byId.get(s.parentId()));
            var cg=grids.get(child.id());var pg=grids.get(parent.id());
            if(child.wedge()!=null){
                int rear=positiveZ?0:cg.nz()-1;
                for(int y=0;y<cg.ny();y++)for(int x=0;x<cg.nx();x++){
                    double u=x/(double)(cg.nx()-1),v=y/(double)(cg.ny()-1),w=child.wedge().rear();
                    Vec3 q=child.point(u,v,w);
                    if(!parent.contains(q))throw new IllegalArgumentException("wedge root outside torso");
                    MeshBinding cb=MeshBinding.at(cg,u,v,w),pb=bind(parent,pg,q);
                    seams.add(new Seam(child.id(),parent.id(),q,cb,pb));
                    for(Vec3 axis:AXES)constraints.add(new SurfaceAttachmentConstraint(cg.index(x,y,rear),pb.indices(),pb.weights(),axis,0));
                }
            }else{
            var vertices=ChestSeamResolver.intersectionVertices(child,parent);
            if(vertices.isEmpty())throw new IllegalArgumentException("missing seam overlap");
            Vec3 center=Vec3.ZERO;for(Vec3 p:vertices)center=center.add(p);center=center.mul(1.0/vertices.size());
            List<Vec3> samples=new ArrayList<>();samples.add(center);
            for(Vec3 p:vertices){
                Vec3 q=center.lerp(p,.75);
                if(samples.stream().noneMatch(v->v.sub(q).length()<1e-9))samples.add(q);
            }
            for(Vec3 q:samples){
                MeshBinding cb=bind(child,cg,q),pb=bind(parent,pg,q);
                seams.add(new Seam(child.id(),parent.id(),q,cb,pb));
                for(Vec3 axis:AXES)constraints.add(new SurfaceAttachmentConstraint(cb.indices(),cb.weights(),pb.indices(),pb.weights(),axis,compliance));
            }
            }
            for(int z=0;z<cg.nz();z++)for(int y=0;y<cg.ny();y++)for(int x=0;x<cg.nx();x++){
                double t=z/(double)(cg.nz()-1);if(!positiveZ)t=1-t;
                response.add(new Response(cg.index(x,y,z),s.side(),t*(s.role()==Role.INNER?.35:1)));
            }
        }
        return new Result(new SoftBodyTemplate(nodes,constraints,material,settings),grids,segments,seams,response,volume,fallback);
    }
    private static boolean viable(Cube c){
        Vec3 s=c.size();return Math.min(s.x(),Math.min(s.y(),s.z()))>=1e-4&&c.volume()>=1e-9;
    }
    private static long minimum(long base,List<ChestSegment> segments){
        return base+segments.stream().mapToLong(s->s.role()==Role.INNER?8:27).sum();
    }
    private static MeshBinding bind(Cube c,LatticeGenerator.Grid g,Vec3 p){
        Vec3 q=c.inversePoint(p);return MeshBinding.at(g,q.x(),q.y(),q.z());
    }
    /** Equal ownership of shared volume: V - half pair intersections + one third triple intersections.
     * Valid for torso plus two disjoint sides (at most three overlapping solids).
     * Other vanilla part intersections are intentionally unchanged.
     */
    private static Map<String,Double> sharedVolumes(List<Cube> cubes){
        double[] owned=cubes.stream().mapToDouble(Cube::volume).toArray();
        for(int i=0;i<cubes.size();i++)for(int j=i+1;j<cubes.size();j++){
            double pair=ChestSeamResolver.intersectionVolume(cubes.get(i),cubes.get(j));
            owned[i]-=pair*.5;owned[j]-=pair*.5;
            for(int k=j+1;k<cubes.size();k++){
                double triple=ChestSeamResolver.intersectionVolume(cubes.get(i),cubes.get(j),cubes.get(k))/3;
                owned[i]+=triple;owned[j]+=triple;owned[k]+=triple;
            }
        }
        Map<String,Double> result=new LinkedHashMap<>();
        for(int i=0;i<cubes.size();i++){
            if(!Double.isFinite(owned[i])||owned[i]<=0)throw new IllegalArgumentException("invalid shared volume");
            result.put(cubes.get(i).id(),owned[i]);
        }
        return result;
    }
}
