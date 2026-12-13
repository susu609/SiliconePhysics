package net.susu609.siliconephysics.softbody.client.adapter;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.geometry.ModelGeometry;
import net.susu609.siliconephysics.softbody.client.render.MeshGenerator.Corner;
import java.util.*;

/** Captures actual cube bounds and UVs through the public vanilla rendering API. */
public final class VanillaModelAdapter implements ModelAdapter<ModelPart> {
    public record Capture(ModelGeometry geometry,Map<String,List<List<Corner>>> faces,Map<String,Matrix4f> transforms){}
    @Override public ModelGeometry extract(ModelPart model){return capture(Map.of("root",model)).geometry();}
    @Override public Vec3 target(ModelPart model,SoftBodyTemplate.Node node){
        return transform(transforms(Map.of("root",model)).get(node.part()),node.local());
    }
    public Map<String,Matrix4f> transforms(Map<String,ModelPart> parts){
        Map<String,Matrix4f> result=new HashMap<>();
        parts.forEach((name,part)->part.visit(new PoseStack(),(pose,path,index,cube)->result.put(name+path,new Matrix4f(pose.pose()))));
        return result;
    }
    public Capture capture(Map<String,ModelPart> parts){
        List<ModelGeometry.Cube> cubes=new ArrayList<>();
        Map<String,List<List<Corner>>> faces=new LinkedHashMap<>();
        Map<String,Matrix4f> transforms=new HashMap<>();
        parts.forEach((name,part)->part.visit(new PoseStack(),(pose,path,index,cube)->{
            String key=name+path,id=key+":"+index;
            transforms.put(key,new Matrix4f(pose.pose()));
            Collector collector=new Collector();
            cube.compile(new PoseStack().last(),collector,0,0,1,1,1,1);
            if(collector.vertices.isEmpty()||collector.vertices.size()%4!=0)return;
            Vec3 min=new Vec3(Double.POSITIVE_INFINITY,Double.POSITIVE_INFINITY,Double.POSITIVE_INFINITY);
            Vec3 max=new Vec3(Double.NEGATIVE_INFINITY,Double.NEGATIVE_INFINITY,Double.NEGATIVE_INFINITY);
            for(Corner v:collector.vertices){
                Vec3 q=v.coordinate();
                min=new Vec3(Math.min(min.x(),q.x()),Math.min(min.y(),q.y()),Math.min(min.z(),q.z()));
                max=new Vec3(Math.max(max.x(),q.x()),Math.max(max.y(),q.y()),Math.max(max.z(),q.z()));
            }
            var box=new ModelGeometry.Cube(id,key,min,max); cubes.add(box);
            List<List<Corner>> list=new ArrayList<>();Vec3 size=box.size();
            for(int i=0;i<collector.vertices.size();i+=4){
                List<Corner> corners=new ArrayList<>();
                for(int j=0;j<4;j++){
                    Corner c=collector.vertices.get(i+j);Vec3 d=c.coordinate().sub(min);
                    corners.add(new Corner(new Vec3(ratio(d.x(),size.x()),ratio(d.y(),size.y()),ratio(d.z(),size.z())),c.u(),c.v()));
                }
                list.add(List.copyOf(corners));
            }
            faces.put(id,List.copyOf(list));
        }));
        return new Capture(new ModelGeometry(cubes),Map.copyOf(faces),Map.copyOf(transforms));
    }
    private static double ratio(double n,double d){return d>1e-10?n/d:0;}
    public static Vec3 transform(Matrix4f matrix,Vec3 point){
        if(matrix==null)throw new IllegalArgumentException("missing part transform");
        Vector3f v=matrix.transformPosition(new Vector3f((float)point.x(),(float)point.y(),(float)point.z()));
        return new Vec3(v.x,v.y,v.z);
    }
    private static final class Collector implements VertexConsumer {
        final List<Corner> vertices=new ArrayList<>();
        Vec3 point=Vec3.ZERO; float u,v;
        public VertexConsumer vertex(double x,double y,double z){point=new Vec3(x,y,z);return this;}
        public VertexConsumer color(int r,int g,int b,int a){return this;}
        public VertexConsumer uv(float u,float v){this.u=u;this.v=v;return this;}
        public VertexConsumer overlayCoords(int u,int v){return this;}
        public VertexConsumer uv2(int u,int v){return this;}
        public VertexConsumer normal(float x,float y,float z){return this;}
        public void endVertex(){vertices.add(new Corner(point,u,v));}
        public void defaultColor(int r,int g,int b,int a){}
        public void unsetDefaultColor(){}
    }
}
