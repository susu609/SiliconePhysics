package net.susu609.siliconephysics.softbody.client.render;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.geometry.ModelGeometry;
import net.susu609.siliconephysics.softbody.geometry.AdaptiveChestGeometry;
import net.susu609.siliconephysics.softbody.geometry.AdaptiveChestProfile;
import net.susu609.siliconephysics.softbody.geometry.LatticeGenerator.Grid;
import net.susu609.siliconephysics.softbody.constraint.*;
import net.susu609.siliconephysics.softbody.client.render.MeshGenerator.Corner;

/** Original, proportional chest geometry. All dimensions use torso-local block units. */
public final class BreastModelBox {
    public enum Front { NEGATIVE_Z, POSITIVE_Z }
    public record Profile(double width, double height, double depth, double top, double gap) {
        public static final Profile DEFAULT=new Profile(.40,.34,.55,.12,.06);
        public Profile {
            if(!Double.isFinite(width+height+depth+top+gap)||width<=0||height<=0||depth<=0
                ||top<0||gap<0||2*width+gap>1||top+height>1||depth>1)
                throw new IllegalArgumentException("invalid chest proportions");
        }
    }
    private static final Vec3[] AXES={new Vec3(1,0,0),new Vec3(0,1,0),new Vec3(0,0,1)};
    private final ModelGeometry.Cube torso, cube;
    private final Front front;
    private BreastModelBox(ModelGeometry.Cube torso,ModelGeometry.Cube cube,Front front){
        this.torso=torso;this.cube=cube;this.front=front;
    }
    public ModelGeometry.Cube cube(){return cube;}

    public static List<BreastModelBox> fit(ModelGeometry.Cube torso, Front front, Profile profile){
        Objects.requireNonNull(front);Objects.requireNonNull(profile);
        if(torso.volume()<=1e-12)throw new IllegalArgumentException("solid torso required");
        List<BreastModelBox> result=new ArrayList<>(2);
        double y0=torso.min().y()+torso.size().y()*profile.top();
        double y1=y0+torso.size().y()*profile.height();
        double plane=front==Front.NEGATIVE_Z?torso.min().z():torso.max().z();
        double tip=plane+(front==Front.NEGATIVE_Z?-1:1)*torso.size().z()*profile.depth();
        for(int side=0;side<2;side++){
            double start=.5+(side==0?-profile.gap()/2-profile.width():profile.gap()/2);
            double x0=torso.min().x()+torso.size().x()*start,x1=x0+torso.size().x()*profile.width();
            // The new solid inherits the original torso transform; no extra hard pivot.
            var cube=new ModelGeometry.Cube(torso.id()+":chest:"+side,torso.part(),
                new Vec3(x0,y0,Math.min(plane,tip)),new Vec3(x1,y1,Math.max(plane,tip)));
            result.add(new BreastModelBox(torso,cube,front));
        }
        return List.copyOf(result);
    }

    /** Preview-only adaptive rest geometry. The new profile supplies both gaps.
     * Do not feed its segments into the legacy rear-face attachment/render path.
     */
    public static AdaptiveChestGeometry.Result fitAdaptive(ModelGeometry.Cube torso,Front front,
            Profile base,AdaptiveChestProfile adaptive){
        Objects.requireNonNull(front);Objects.requireNonNull(base);Objects.requireNonNull(adaptive);
        return AdaptiveChestGeometry.fit(torso,front==Front.POSITIVE_Z,
            base.width(),base.height(),base.depth(),base.top(),adaptive);
    }

    /** Attach the entire rear lattice face to the matching torso surface, not to one pivot. */
    public List<Constraint> attachments(Grid own,Grid parent,double compliance){
        List<Constraint> result=new ArrayList<>();
        int rear=front==Front.NEGATIVE_Z?own.nz()-1:0;
        double z=front==Front.NEGATIVE_Z?0:1;
        for(int y=0;y<own.ny();y++)for(int x=0;x<own.nx();x++){
            Vec3 p=cube.point((double)x/(own.nx()-1),(double)y/(own.ny()-1),(double)rear/(own.nz()-1));
            double u=(p.x()-torso.min().x())/torso.size().x();
            double v=(p.y()-torso.min().y())/torso.size().y();
            MeshBinding binding=MeshBinding.at(parent,u,v,z);
            for(Vec3 axis:AXES)result.add(new SurfaceAttachmentConstraint(own.index(x,y,rear),
                binding.indices(),binding.weights(),axis,compliance));
        }
        return List.copyOf(result);
    }

    /** Project the original torso front UV onto the added exterior; omit the hidden rear face. */
    public List<List<Corner>> faces(List<List<Corner>> torsoFaces){
        double frontZ=front==Front.NEGATIVE_Z?0:1;
        List<Corner> source=torsoFaces.stream().filter(face->face.size()==4&&face.stream()
            .allMatch(c->Math.abs(c.coordinate().z()-frontZ)<1e-6)).findFirst()
            .orElseThrow(()->new IllegalArgumentException("torso front UV unavailable"));
        int[][][] sides={
            {{0,0,0},{0,1,0},{1,1,0},{1,0,0}}, // -Z
            {{0,0,1},{1,0,1},{1,1,1},{0,1,1}}, // +Z
            {{0,0,0},{0,0,1},{0,1,1},{0,1,0}}, // -X
            {{1,0,0},{1,1,0},{1,1,1},{1,0,1}}, // +X
            {{0,0,0},{1,0,0},{1,0,1},{0,0,1}}, // -Y
            {{0,1,0},{0,1,1},{1,1,1},{1,1,0}}  // +Y
        };
        List<List<Corner>> result=new ArrayList<>();
        for(int face=0;face<sides.length;face++){
            if(face==(front==Front.NEGATIVE_Z?1:0))continue;
            List<Corner> corners=new ArrayList<>();
            for(int[] xyz:sides[face]){
                Vec3 point=cube.point(xyz[0],xyz[1],xyz[2]);
                double x=(point.x()-torso.min().x())/torso.size().x();
                double y=(point.y()-torso.min().y())/torso.size().y();
                double u=0,v=0;
                for(Corner c:source){
                    double weight=(c.coordinate().x()<.5?1-x:x)*(c.coordinate().y()<.5?1-y:y);
                    u+=weight*c.u();v+=weight*c.v();
                }
                corners.add(new Corner(new Vec3(xyz[0],xyz[1],xyz[2]),u,v));
            }
            result.add(List.copyOf(corners));
        }
        return List.copyOf(result);
    }
}
