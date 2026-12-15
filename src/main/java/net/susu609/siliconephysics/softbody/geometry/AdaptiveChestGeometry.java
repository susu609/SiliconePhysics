package net.susu609.siliconephysics.softbody.geometry;

import java.util.ArrayList;
import java.util.List;
import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.geometry.ModelGeometry.Cube;
import net.susu609.siliconephysics.softbody.geometry.ChestSegment.Side;
import net.susu609.siliconephysics.softbody.geometry.ChestSegment.Role;

/** Pure rest geometry; the legacy renderer remains active until seam physics/UV integration. */
public final class AdaptiveChestGeometry {
    private AdaptiveChestGeometry(){}
    public record Result(List<ChestSegment> segments,boolean extensionFallback){
        public Result { segments=List.copyOf(segments); }
    }
    public static Result fit(Cube torso,boolean positiveZ,double width,double height,double depth,double top,AdaptiveChestProfile p){
        return fit(torso,positiveZ,width,height,depth,top,p,true);
    }
    /** Disable extension for a bounded physics-budget fallback without changing Size. */
    public static Result fit(Cube torso,boolean positiveZ,double width,double height,double depth,double top,AdaptiveChestProfile p,boolean allowExtension){
        if(torso.rotationXDegrees()!=0||torso.volume()<=1e-12||!Double.isFinite(width+height+depth+top)
            ||width<=0||width>.5||height<=0||depth<=0||depth>1||top<0||top+height>1)
            throw new IllegalArgumentException("invalid torso or base proportions");
        if(p.size()==0)return new Result(List.of(),false);
        // A sub-pixel dimension below the stable lattice threshold is intentionally flat.
        if(p.pixelMode()&&p.size()<.25)return new Result(List.of(),false);
        Vec3 ts=torso.size();double scale=Math.sqrt(p.size()/100),mid=torso.point(.5,0,0).x();
        double og=Math.min(p.outerGap()/16,ts.x()*.25),ig=Math.min(p.innerGap()/16,og);
        // V3 size is the width of each Outer, not a percentage of the torso.
        double ow=p.pixelMode()?p.size()/16:Math.min(width*ts.x()*scale,(ts.x()-og)/2);
        double oh=p.pixelMode()?ow*p.aspect():height*ts.y()*scale;
        double od=p.pixelMode()?ow*p.depthRatio()*Math.min(1,p.size()/4):depth*ts.z()*scale;
        if(p.pixelMode()&&p.autoAspect()){
            var dimensions=ChestAspect.at(p.size());
            ow=dimensions.width()/16;oh=dimensions.height()/16;
            // Keep V3 depth driven by Size, independently of width and height.
        }
        if(p.wedge()!=null){
            double anchorY=torso.min().y()+top*ts.y(),plane=positiveZ?torso.max().z():torso.min().z();
            var d=WedgeDimensions.fit(ts.x()/2,torso.max().y()-anchorY,og,ow,oh,od,p.wedge().rootWidth(),p.wedge().armClearance(),p.outerTilt());
            List<ChestSegment> wedges=new ArrayList<>(2);
            for(Side side:Side.values()){
                boolean left=side==Side.LEFT;
                double x=left?mid+d.medial():mid-d.medial()-d.width();
                Vec3 min=new Vec3(x,anchorY,positiveZ?plane:plane-d.depth());
                Vec3 max=min.add(new Vec3(d.width(),d.height(),d.depth()));
                Vec3 pivot=new Vec3(mid+(left?1:-1)*(d.medial()+d.rootWidth()/2),anchorY,plane);
                var shape=new WedgeShape(d.rootWidth()/d.width(),d.rootHeight()/d.height(),d.drop(),left,positiveZ);
                String id=torso.id()+":chest:"+side.name().toLowerCase(java.util.Locale.ROOT)+":outer";
                wedges.add(new ChestSegment(side,Role.OUTER,new Cube(id,torso.part(),min,max,pivot,0,shape),torso.id()));
            }
            return new Result(wedges,false);
        }
        double inset=Math.min(ts.z()*.06,od*.12),sign=positiveZ?1:-1;
        double plane=positiveZ?torso.max().z():torso.min().z();
        double anchorY=torso.min().y()+top*ts.y(),anchorZ=plane-sign*inset;
        double seed=Math.min(od*.10,ts.z()*.05);
        double extension=p.pixelMode()?Math.min(od*.75,Math.max(0,p.size()-p.threshold())/16*p.innerGrowth())
            :Math.min(od*.75,Math.max(0,p.size()-p.threshold())/100*depth*ts.z());
        double length=seed+extension;
        double iw=Math.min(ow*.85,Math.max(ow*.6,(og-ig)/2+ow*.2));
        if(p.pixelMode())iw=Math.min(iw,(ts.x()-ig)/2);
        double ih=Math.min(oh*.55,length*.7);
        List<ChestSegment> result=new ArrayList<>(4);boolean fallback=extension>0&&!allowExtension;
        for(Side side:Side.values()){
            String id=torso.id()+":chest:"+side.name().toLowerCase(java.util.Locale.ROOT);
            double ox=center(mid,og,ow,side),ix=center(mid,ig,iw,side);
            // Independent side anchors; never use the center line as a shared pivot.
            Vec3 outerPivot=new Vec3(ox,anchorY,anchorZ),innerPivot=new Vec3(ix,anchorY,anchorZ);
            Cube outer=box(torso,id+":outer",outerPivot,ow,oh,od,p.outerTilt(),positiveZ);
            Cube inner=null;
            if(extension>0&&allowExtension){
                Vec3 ui=ChestSeamResolver.direction(p.innerTilt(),positiveZ),uo=ChestSeamResolver.direction(p.outerTilt(),positiveZ);
                // A small embedded seed makes the Outer origin continuous at the threshold.
                Vec3 anchor=innerPivot.sub(ui.mul(seed)).add(uo.mul(ChestSeamResolver.penetration(seed,od,p.overlap())));
                Cube candidate=box(torso,id+":inner",atX(anchor,ix),iw,ih,length,p.innerTilt(),positiveZ);
                Vec3 origin=ChestSeamResolver.outerOrigin(anchor,length,p.innerTilt(),p.outerTilt(),od,p.overlap(),positiveZ);
                Cube shifted=box(torso,id+":outer",atX(origin,ox),ow,oh,od,p.outerTilt(),positiveZ);
                if(connected(torso,candidate)&&connected(candidate,shifted)&&candidate.volume()<shifted.volume()){
                    inner=candidate;outer=shifted;
                }else fallback=true;
            }
            if(inner!=null)result.add(new ChestSegment(side,Role.INNER,inner,torso.id()));
            result.add(new ChestSegment(side,Role.OUTER,outer,inner==null?torso.id():inner.id()));
        }
        return new Result(result,fallback);
    }
    private static boolean connected(Cube a,Cube b){
        return ChestSeamResolver.intersectionVolume(a,b)>Math.min(a.volume(),b.volume())*1e-6;
    }
    private static double center(double mid,double gap,double width,Side side){return mid+(side==Side.LEFT?1:-1)*(gap+width)/2;}
    private static Vec3 atX(Vec3 p,double x){return new Vec3(x,p.y(),p.z());}
    private static Cube box(Cube torso,String id,Vec3 anchor,double w,double h,double d,double tilt,boolean positiveZ){
        Vec3 min=new Vec3(anchor.x()-w/2,anchor.y(),anchor.z()-(positiveZ?0:d));
        Vec3 max=new Vec3(anchor.x()+w/2,anchor.y()+h,anchor.z()+(positiveZ?d:0));
        return new Cube(id,torso.part(),min,max,anchor,positiveZ?-tilt:tilt);
    }
}
