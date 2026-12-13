package net.susu609.siliconephysics.softbody.geometry;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.constraint.*;
public final class LatticeGenerator {
    public record Grid(String cubeId,int start,int nx,int ny,int nz) {
        public int index(int x,int y,int z){return start+(z*ny+y)*nx+x;}
    }
    public record Result(SoftBodyTemplate template,Map<String,Grid> grids) {}
    public record Region(SoftBodyMaterial material,int minimumAxisNodes){
        public Region { if(minimumAxisNodes<2||minimumAxisNodes>3)throw new IllegalArgumentException("minimum axis nodes"); }
    }
    private static int count(double length,double spacing,int min){return Math.max(min,(int)Math.ceil(length/spacing)+1);}
    public Result generate(ModelGeometry geometry,SoftBodyMaterial material,SoftBodySettings settings) {
        return generate(geometry,material,settings,Map.of());
    }
    public Result generate(ModelGeometry geometry,SoftBodyMaterial material,SoftBodySettings settings,Map<String,Region> regions) {
        var kinds=new GeometryClassifier().classify(geometry);
        var cubes=geometry.cubes().stream().filter(c->kinds.get(c.id())==GeometryClassifier.Kind.SOLID).toList();
        long minimum=0;
        for(var c:cubes){int n=regions.getOrDefault(c.id(),new Region(material,2)).minimumAxisNodes();minimum+=(long)n*n*n;}
        if(cubes.isEmpty()||minimum>settings.maxNodes()) throw new IllegalArgumentException("unsupported node budget");
        double spacing=settings.nodeSpacing();
        while(true) {
            double total=0;
            for(var c:cubes){Vec3 v=c.size();int min=regions.getOrDefault(c.id(),new Region(material,2)).minimumAxisNodes();total+=(double)count(v.x(),spacing,min)*count(v.y(),spacing,min)*count(v.z(),spacing,min);}
            if(total<=settings.maxNodes()) break;
            spacing*=1.25;
        }
        List<SoftBodyTemplate.Node> nodes=new ArrayList<>(); List<Constraint> constraints=new ArrayList<>();
        Map<String,Grid> grids=new LinkedHashMap<>();
        for(var cube:cubes) {
            Vec3 size=cube.size();
            Region region=regions.getOrDefault(cube.id(),new Region(material,2));
            SoftBodyMaterial local=region.material();int min=region.minimumAxisNodes();
            int nx=count(size.x(),spacing,min),ny=count(size.y(),spacing,min),nz=count(size.z(),spacing,min),start=nodes.size();
            Grid g=new Grid(cube.id(),start,nx,ny,nz); grids.put(cube.id(),g);
            Vec3[] points=new Vec3[nx*ny*nz];
            for(int z=0;z<nz;z++)for(int y=0;y<ny;y++)for(int x=0;x<nx;x++)
                points[g.index(x,y,z)-start]=cube.point((double)x/(nx-1),(double)y/(ny-1),(double)z/(nz-1));
            List<int[]> tets=new ArrayList<>();
            for(int z=0;z<nz-1;z++)for(int y=0;y<ny-1;y++)for(int x=0;x<nx-1;x++){
                int a=g.index(x,y,z)-start,b=g.index(x+1,y,z)-start,c=g.index(x,y+1,z)-start,
                    d=g.index(x+1,y+1,z)-start,e=g.index(x,y,z+1)-start,f=g.index(x+1,y,z+1)-start,
                    h=g.index(x,y+1,z+1)-start,i=g.index(x+1,y+1,z+1)-start;
                tets.addAll(List.of(new int[]{a,b,d,i},new int[]{a,d,c,i},new int[]{a,c,h,i},
                    new int[]{a,h,e,i},new int[]{a,e,f,i},new int[]{a,f,b,i}));
            }
            double[] masses=MassDistributor.distribute(points,tets.toArray(int[][]::new),local.density());
            for(int i=0;i<points.length;i++){
                nodes.add(new SoftBodyTemplate.Node(cube.part(),points[i],masses[i],local.damping()));
                constraints.add(new PoseConstraint(start+i,local.poseCompliance()));
            }
            Set<Long> edges=new HashSet<>();
            for(int[] t:tets){
                double volume=VolumeConstraint.signedVolume(points[t[0]],points[t[1]],points[t[2]],points[t[3]]);
                constraints.add(new VolumeConstraint(start+t[0],start+t[1],start+t[2],start+t[3],volume,local.volumeCompliance()));
                for(int u=0;u<4;u++)for(int v=u+1;v<4;v++){
                    int a=Math.min(t[u],t[v]),b=Math.max(t[u],t[v]);
                    if(edges.add(((long)a<<32)|b)) constraints.add(new StretchConstraint(start+a,start+b,points[a].sub(points[b]).length(),local.stretchCompliance()));
                }
            }
        }
        return new Result(new SoftBodyTemplate(nodes,constraints,material,settings),Map.copyOf(grids));
    }
}
