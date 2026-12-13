package net.susu609.siliconephysics;

import java.nio.file.*;
import java.util.*;
import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.geometry.*;
import net.susu609.siliconephysics.softbody.geometry.ModelGeometry.Cube;
import net.susu609.siliconephysics.softbody.geometry.ChestSegment.Role;

/** Offline, dependency-free rest geometry SVG preview. Not a simulated mesh. */
public final class ChestGeometryPreview {
    private static final int[][] FACES={{0,2,3,1},{4,5,7,6},{0,4,6,2},{1,3,7,5},{0,1,5,4},{2,6,7,3}};
    private static final int W=248,H=208;
    private record View(String name,Vec3 horizontal,Vec3 vertical,Vec3 camera){}
    private record Face(List<Vec3> points,double depth,String color){}
    private record Solid(Cube cube,String color,boolean inner){}
    private record Options(Path output,double[] sizes,double threshold,double innerTilt,double outerTilt,
            double overlap,double innerGap,double outerGap,double width,double height,double depth,double top,
            boolean positiveZ,Set<String> flags,double aspect,double innerGrowth){}
    public static void main(String[] args)throws Exception {
        Options o=parse(args);
        String svg=render(o);
        Path path=o.output().toAbsolutePath();Files.createDirectories(path.getParent());Files.writeString(path,svg);
        System.out.println("Wrote "+path);
    }
    private static Options parse(String[] args){
        Map<String,String> values=new HashMap<>();Set<String> flags=new HashSet<>();
        Set<String> allowed=Set.of("output","size","threshold","inner-tilt","outer-tilt","overlap","inner-gap","outer-gap","width","height","depth","top","aspect","inner-growth");
        for(int i=0;i<args.length;i++){
            String key=args[i];if(!key.startsWith("--"))throw new IllegalArgumentException(key);
            key=key.substring(2);
            if(Set.of("debug","pivot","seam","overlap-region","nodes","positive-z","wireframe","pixels").contains(key))flags.add(key);
            else if(allowed.contains(key)&&i+1<args.length)values.put(key,args[++i]);
            else throw new IllegalArgumentException("Unknown or missing option: "+key);
        }
        if(flags.contains("debug"))flags.addAll(Set.of("pivot","seam","overlap-region","nodes","wireframe"));
        double[] sizes=Arrays.stream(values.getOrDefault("size",flags.contains("pixels")?"0,4,8,8.5,12":"50,100,180,250,300").split(",")).mapToDouble(Double::parseDouble).toArray();
        if(sizes.length==0||sizes.length>16)throw new IllegalArgumentException("Choose 1–16 sizes");
        return new Options(Path.of(values.getOrDefault("output","build/reports/chest-preview.svg")),sizes,
            num(values,"threshold",flags.contains("pixels")?8:100),num(values,"inner-tilt",57.5),num(values,"outer-tilt",20),num(values,"overlap",.25),
            num(values,"inner-gap",.1),num(values,"outer-gap",.25),num(values,"width",.4),num(values,"height",.34),
            num(values,"depth",flags.contains("pixels")?.8:.55),num(values,"top",.12),flags.contains("positive-z"),Set.copyOf(flags),num(values,"aspect",1),num(values,"inner-growth",1));
    }
    private static double num(Map<String,String> m,String k,double d){return Double.parseDouble(m.getOrDefault(k,Double.toString(d)));}
    private static String f(double n){return String.format(Locale.ROOT,"%.3f",n);}
    private static String render(Options o){
        int width=W*3+32,height=100+H*o.sizes().length+36;
        StringBuilder s=new StringBuilder();
        s.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"").append(width).append("\" height=\"").append(height).append("\" viewBox=\"0 0 ").append(width).append(' ').append(height).append("\">");
        s.append("<rect width=\"100%\" height=\"100%\" fill=\"#101820\"/>");
        label(s,16,26,"Adaptive Chest / Java rest geometry",20,"#edf4fa");
        label(s,16,47,"Torso 8 x 12 x 4 model px | Inner "+f(o.innerTilt())+" deg | Outer "+f(o.outerTilt())+" deg | threshold "+f(o.threshold())+(o.flags().contains("pixels")?" px":"%"),12,"#b7c9d7");
        label(s,16,66,"Gray: torso   Blue: inner   Green: outer   Gold: seam / overlap   White: lattice samples",11,"#b7c9d7");
        double sign=o.positiveZ()?1:-1;
        View[] views={new View("FRONT",new Vec3(1,0,0),new Vec3(0,1,0),new Vec3(0,0,sign)),
            new View("SIDE",new Vec3(0,0,sign),new Vec3(0,1,0),new Vec3(1,0,0)),
            new View("PERSPECTIVE (orthographic)",new Vec3(.866,0,-sign*.5),new Vec3(.12,.96,sign*.208),new Vec3(.48,-.28,sign*.831))};
        Cube torso=new Cube("torso","body",new Vec3(-.25,0,-.125),new Vec3(.25,.75,.125));
        for(int row=0;row<o.sizes().length;row++){
            double size=o.sizes()[row];
            var profile=o.flags().contains("pixels")?AdaptiveChestProfile.pixels(size,o.threshold(),o.innerTilt(),o.outerTilt(),o.overlap(),o.innerGap(),o.outerGap(),o.aspect(),o.depth(),o.innerGrowth()):new AdaptiveChestProfile(size,o.threshold(),o.innerTilt(),o.outerTilt(),o.overlap(),o.innerGap(),o.outerGap());
            var result=AdaptiveChestGeometry.fit(torso,o.positiveZ(),o.width(),o.height(),o.depth(),o.top(),profile);
            List<Solid> solids=new ArrayList<>();solids.add(new Solid(torso,"#526675",false));
            for(var seg:result.segments())solids.add(new Solid(seg.cube(),seg.role()==Role.INNER?"#78cce8":"#57b77e",seg.role()==Role.INNER));
            double extent=0;
            for(Solid solid:solids)for(Vec3 p:solid.cube().corners())extent=Math.max(extent,Math.abs(p.y()-.375));
            double wide=0;
            for(Solid solid:solids)for(Vec3 p:solid.cube().corners())wide=Math.max(wide,Math.max(Math.abs(p.x()),Math.abs(p.z())));
            double scale=Math.min(Math.min(184,75/Math.max(.375,extent)),100/Math.max(.5,wide*1.4));
            int y=82+row*H;
            label(s,16,y+13,f(size)+(o.flags().contains("pixels")?" px":"%")+"  /  "+result.segments().size()+" segments"+(result.extensionFallback()?"  /  FALLBACK":""),13,"#edf4fa");
            for(int col=0;col<views.length;col++)draw(s,16+col*W,y+22,views[col],scale,solids,result.segments(),o.flags(),o.positiveZ());
        }
        label(s,16,height-12,"Rest geometry only. Face depth sorting is approximate at intersections; no skin, clipping or physics.",11,"#a8bac9");
        return s.append("</svg>\n").toString();
    }
    private static void draw(StringBuilder s,int x,int y,View v,double scale,List<Solid> solids,List<ChestSegment> segments,Set<String> flags,boolean positiveZ){
        s.append("<g transform=\"translate(").append(x).append(' ').append(y).append(")\">");
        s.append("<rect width=\"238\" height=\"174\" rx=\"6\" fill=\"#18242d\" stroke=\"#2d414e\"/>");
        List<Face> faces=new ArrayList<>();
        for(Solid solid:solids){
            List<Vec3> c=solid.cube().corners();
            for(int k=0;k<FACES.length;k++){
                List<Vec3> p=Arrays.stream(FACES[k]).mapToObj(c::get).toList();
                Vec3 n=p.get(1).sub(p.get(0)).cross(p.get(2).sub(p.get(0)));
                if(n.dot(v.camera())<=1e-12)continue;
                double d=p.stream().mapToDouble(q->q.dot(v.camera())).average().orElseThrow();
                faces.add(new Face(p,d,shade(solid.color(),k==4?1.16:k==2||k==3?.82:1)));
            }
        }
        faces.sort(Comparator.comparingDouble(Face::depth));
        for(Face face:faces)polygon(s,face.points(),v,scale,face.color(),"#b0c6d2",.75,1);
        for(Solid solid:solids){
            Cube c=solid.cube();
            if(flags.contains("wireframe"))for(int[] face:FACES)polygon(s,Arrays.stream(face).mapToObj(c.corners()::get).toList(),v,scale,"none","#b8cbd6",.65,.55);
            if(c.id().equals("torso"))continue;
            if(flags.contains("pivot"))dot(s,c.point(.5,0,positiveZ?0:1),v,scale,2.8,"#ffb75e");
            if(flags.contains("nodes")){
                int n=solid.inner()?2:3;
                for(int iz=0;iz<n;iz++)for(int iy=0;iy<n;iy++)for(int ix=0;ix<n;ix++)dot(s,c.point(ix/(double)(n-1),iy/(double)(n-1),iz/(double)(n-1)),v,scale,1.5,"#edf4fa");
            }
        }
        for(var inner:segments)if(inner.role()==Role.INNER){
            var outer=segments.stream().filter(a->a.role()==Role.OUTER&&a.side()==inner.side()).findFirst().orElseThrow();
            Cube a=inner.cube(),b=outer.cube();
            if(flags.contains("overlap-region")){
                List<Vec3> overlap=ChestSeamResolver.intersectionVertices(a,b);
                if(!overlap.isEmpty()){
                    List<Vec3> hull=hull(overlap,v);polygon(s,hull,v,scale,"#efb45c","#ffdca0",1,.62);
                }
            }
            if(flags.contains("seam"))line(s,a.point(0,0,positiveZ?1:0),a.point(1,0,positiveZ?1:0),v,scale,"#ffd16f",2.4);
        }
        label(s,8,169,v.name(),10,"#b7c9d7");s.append("</g>");
    }
    private static String shade(String color,double factor){int n=Integer.parseInt(color.substring(1),16);return String.format(Locale.ROOT,"#%02x%02x%02x",Math.min(255,(int)((n>>16)*factor)),Math.min(255,(int)(((n>>8)&255)*factor)),Math.min(255,(int)((n&255)*factor)));}
    private static double px(Vec3 p,View v,double scale){return 119+p.dot(v.horizontal())*scale;}
    private static double py(Vec3 p,View v,double scale){return 82+p.sub(new Vec3(0,.375,0)).dot(v.vertical())*scale;}
    private static void polygon(StringBuilder s,List<Vec3> p,View v,double scale,String fill,String stroke,double sw,double opacity){
        s.append("<polygon points=\"");for(Vec3 q:p)s.append(f(px(q,v,scale))).append(',').append(f(py(q,v,scale))).append(' ');
        s.append("\" fill=\"").append(fill).append("\" stroke=\"").append(stroke).append("\" stroke-width=\"").append(sw).append("\" opacity=\"").append(opacity).append("\"/>");
    }
    private static void dot(StringBuilder s,Vec3 p,View v,double scale,double radius,String color){s.append("<circle cx=\"").append(f(px(p,v,scale))).append("\" cy=\"").append(f(py(p,v,scale))).append("\" r=\"").append(radius).append("\" fill=\"").append(color).append("\"/>");}
    private static void line(StringBuilder s,Vec3 a,Vec3 b,View v,double scale,String color,double width){s.append("<line x1=\"").append(f(px(a,v,scale))).append("\" y1=\"").append(f(py(a,v,scale))).append("\" x2=\"").append(f(px(b,v,scale))).append("\" y2=\"").append(f(py(b,v,scale))).append("\" stroke=\"").append(color).append("\" stroke-width=\"").append(width).append("\"/>");}
    private static void label(StringBuilder s,int x,int y,String text,int size,String color){s.append("<text x=\"").append(x).append("\" y=\"").append(y).append("\" fill=\"").append(color).append("\" font-family=\"sans-serif\" font-size=\"").append(size).append("\">").append(text).append("</text>");}
    private static double cross(Vec3 a,Vec3 b,Vec3 c,View v){Vec3 ab=b.sub(a),ac=c.sub(a);return ab.dot(v.horizontal())*ac.dot(v.vertical())-ab.dot(v.vertical())*ac.dot(v.horizontal());}
    private static List<Vec3> hull(List<Vec3> points,View v){
        List<Vec3> p=new ArrayList<>(points);p.sort(Comparator.comparingDouble((Vec3 q)->q.dot(v.horizontal())).thenComparingDouble(q->q.dot(v.vertical())));
        List<Vec3> h=new ArrayList<>();for(Vec3 q:p){while(h.size()>=2&&cross(h.get(h.size()-2),h.get(h.size()-1),q,v)<=1e-12)h.remove(h.size()-1);h.add(q);}
        int lower=h.size();for(int i=p.size()-2;i>=0;i--){Vec3 q=p.get(i);while(h.size()>lower&&cross(h.get(h.size()-2),h.get(h.size()-1),q,v)<=1e-12)h.remove(h.size()-1);h.add(q);}
        if(h.size()>1)h.remove(h.size()-1);return h;
    }
}
