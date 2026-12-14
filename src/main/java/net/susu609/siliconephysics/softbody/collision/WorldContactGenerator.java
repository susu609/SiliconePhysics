package net.susu609.siliconephysics.softbody.collision;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.constraint.ContactConstraint;

/** Weighted lattice samples versus static block collision boxes in world space. */
public final class WorldContactGenerator {
    private static final double[] CENTER={1.0/3,1.0/3,1.0/3};
    private record Candidate(ContactConstraint contact,double depth){}
    private WorldContactGenerator(){}
    public static List<ContactConstraint> detect(Vec3[] previous,Vec3[] current,List<SurfaceRegion> regions,
            List<BlockSweep.Box> boxes,CollisionFrame from,CollisionFrame to,double margin,boolean swept,double friction,int limit){
        if(boxes.isEmpty())return List.of();
        List<Candidate> hits=new ArrayList<>();
        for(var region:regions){
            for(int id:region.nodes())sample(new int[]{id},new double[]{1},previous,current,boxes,from,to,margin,swept,friction,hits);
            for(var triangle:region.triangles())sample(triangle.ids(),CENTER,previous,current,boxes,from,to,margin,swept,friction,hits);
        }
        hits.sort(Comparator.comparingDouble(Candidate::depth).reversed());
        return hits.stream().limit(limit).map(Candidate::contact).toList();
    }
    private static void sample(int[] ids,double[] weights,Vec3[] previous,Vec3[] current,List<BlockSweep.Box> boxes,
            CollisionFrame from,CollisionFrame to,double margin,boolean swept,double friction,List<Candidate> hits){
        Vec3 p=to.world(point(ids,weights,current));
        Vec3 old=swept?from.world(point(ids,weights,previous)):p;
        BlockSweep.Hit best=null;
        for(var box:boxes){
            var hit=BlockSweep.hit(old,p,box,margin);
            if(hit!=null&&(best==null||hit.time()<best.time()||hit.time()==best.time()&&hit.depth()>best.depth()))best=hit;
        }
        if(best==null)return;
        var plane=to.plane(best.normal(),best.point());
        if(plane!=null)hits.add(new Candidate(ContactConstraint.plane(ids,weights,plane.normal(),plane.offset(),friction),best.depth()));
    }
    private static Vec3 point(int[] ids,double[] weights,Vec3[] values){
        Vec3 p=Vec3.ZERO;for(int i=0;i<ids.length;i++)p=p.add(values[ids[i]].mul(weights[i]));return p;
    }
}
