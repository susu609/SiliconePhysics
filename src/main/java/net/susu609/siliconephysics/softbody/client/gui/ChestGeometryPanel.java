package net.susu609.siliconephysics.softbody.client.gui;

import java.util.*;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Option;
import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.geometry.*;
import net.susu609.siliconephysics.softbody.geometry.ModelGeometry.Cube;

/** Draft-only reference preview. Uses production geometry, not the runtime lattice. */
public final class ChestGeometryPanel {
    private static final Cube TORSO=new Cube("torso","body",new Vec3(-.25,0,-.125),new Vec3(.25,.75,.125));
    public record Point(double x,double y){}
    public record Shape(List<Point> points,int color){public Shape{points=List.copyOf(points);}}
    public record Preview(List<Shape> front,List<Shape> side,String status){
        public Preview{front=List.copyOf(front);side=List.copyOf(side);}
    }
    private ChestGeometryPanel(){}
    public static Preview create(SoftBodyConfig config){
        var p=config.profile();
        var result=config.on(Option.CHEST)?AdaptiveChestGeometry.fit(TORSO,config.on(Option.FRONT),
            p.width(),p.height(),p.depth(),p.top(),config.adaptiveProfile()):new AdaptiveChestGeometry.Result(List.of(),false);
        List<Shape> front=new ArrayList<>(),side=new ArrayList<>();
        front.add(front(TORSO,0xFF647C90));side.add(side(TORSO,config.on(Option.FRONT),0xFF647C90));
        // Paint Inner before Outer. The side view shows one symmetric chain.
        for(var role:ChestSegment.Role.values())for(var s:result.segments())if(s.role()==role){
            int color=role==ChestSegment.Role.INNER?0xFF78CCE8:0xFF57B77E;
            front.add(front(s.cube(),color));
            if(s.side()==ChestSegment.Side.RIGHT)side.add(side(s.cube(),config.on(Option.FRONT),color));
        }
        return new Preview(front,side,result.extensionFallback()?"Geometry fallback":result.segments().size()+" segments");
    }
    private static Shape front(Cube c,int color){
        var points=c.corners();
        double y0=points.stream().mapToDouble(Vec3::y).min().orElseThrow(),y1=points.stream().mapToDouble(Vec3::y).max().orElseThrow();
        return new Shape(List.of(new Point(c.min().x(),y0),new Point(c.max().x(),y0),
            new Point(c.max().x(),y1),new Point(c.min().x(),y1)),color);
    }
    private static Shape side(Cube c,boolean pos,int color){
        List<Vec3> corners=c.corners();List<Point> p=new ArrayList<>();
        for(int i:new int[]{0,2,6,4}){Vec3 v=corners.get(i);p.add(new Point(pos?v.z():-v.z(),v.y()));}
        return new Shape(p,color);
    }
}
