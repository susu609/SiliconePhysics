package net.susu609.siliconephysics.softbody.geometry;

import java.util.*;
import java.util.function.Function;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.constraint.*;
import net.susu609.siliconephysics.softbody.client.render.MeshBinding;

/** Builds a finite attachment patch near the child pivot in its bind pose.
 * Only physical displacement is coupled; vanilla joint rotations remain authoritative.
 */
public final class JointSurfaceBuilder {
    private static final Vec3[] AXES={new Vec3(1,0,0),new Vec3(0,1,0),new Vec3(0,0,1)};
    private JointSurfaceBuilder(){}
    private static double axis(Vec3 p,int a){return a==0?p.x():a==1?p.y():p.z();}
    public static List<Constraint> connect(ModelGeometry.Cube child,LatticeGenerator.Grid cg,
            ModelGeometry.Cube parent,LatticeGenerator.Grid pg,Vec3 pivot,
            Function<Vec3,Vec3> childToParent,double compliance){
        Vec3 size=child.size(),center=child.min().add(size.mul(.5));
        Vec3 localPivot=child.unrotatePoint(pivot);
        int normal=0;
        double best=-1;
        for(int a=0;a<3;a++){
            double score=Math.abs(axis(center.sub(localPivot),a))/axis(size,a);
            if(score>best){best=score;normal=a;}
        }
        int[] counts={cg.nx(),cg.ny(),cg.nz()};
        int face=axis(localPivot,normal)<=axis(center,normal)?0:counts[normal]-1;
        List<Constraint> result=new ArrayList<>();
        for(int z=0;z<cg.nz();z++)for(int y=0;y<cg.ny();y++)for(int x=0;x<cg.nx();x++){
            int[] coord={x,y,z};
            if(coord[normal]!=face)continue;
            Vec3 local=child.point((double)x/(cg.nx()-1),(double)y/(cg.ny()-1),(double)z/(cg.nz()-1));
            Vec3 q=parent.inversePoint(childToParent.apply(local));
            // MeshBinding clamps to the nearest point on the parent cuboid.
            MeshBinding binding=MeshBinding.at(pg,q.x(),q.y(),q.z());
            for(Vec3 ax:AXES)result.add(new SurfaceAttachmentConstraint(cg.index(x,y,z),
                binding.indices(),binding.weights(),ax,compliance));
        }
        return List.copyOf(result);
    }
}
