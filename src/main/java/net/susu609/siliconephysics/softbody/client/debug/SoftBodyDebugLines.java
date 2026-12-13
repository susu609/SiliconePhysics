package net.susu609.siliconephysics.softbody.client.debug;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Option;
import net.susu609.siliconephysics.softbody.constraint.StretchConstraint;
import net.susu609.siliconephysics.softbody.client.render.MeshDeformer.SurfaceVertex;
import java.util.List;

/** Model-space debug geometry submitted only after the textured mesh is complete. */
public final class SoftBodyDebugLines {
    private SoftBodyDebugLines(){}
    public static void render(SoftBodyConfig config,SoftBodyInstance body,double alpha,PoseStack pose,
                              MultiBufferSource buffers,List<SurfaceVertex[]> quads){
        VertexConsumer out=buffers.getBuffer(RenderType.lines());var matrix=pose.last();
        if(config.on(Option.WIREFRAME))for(var quad:quads)for(int i=0;i<4;i++)
            line(out,matrix,quad[i].position(),quad[(i+1)%4].position(),0xB5DAFF);
        if(config.on(Option.CONSTRAINTS))for(var constraint:body.template.constraints())
            if(constraint instanceof StretchConstraint s)
                line(out,matrix,body.interpolated(s.a(),alpha),body.interpolated(s.b(),alpha),0xE7B65E);
        for(int i=0;i<body.positions.length;i++){
            if(config.on(Option.NODES))cross(out,matrix,body.interpolated(i,alpha),0x62D5FF);
            if(config.on(Option.TARGETS)){
                cross(out,matrix,body.targets[i],0x80E49F);
                line(out,matrix,body.interpolated(i,alpha),body.targets[i],0x80E49F);
            }
        }
    }
    private static void cross(VertexConsumer out,PoseStack.Pose pose,Vec3 p,int color){
        double r=.012;
        for(Vec3 d:List.of(new Vec3(r,0,0),new Vec3(0,r,0),new Vec3(0,0,r)))
            line(out,pose,p.sub(d),p.add(d),color);
    }
    private static void line(VertexConsumer out,PoseStack.Pose pose,Vec3 a,Vec3 b,int color){
        Vec3 dir=b.sub(a);double length=dir.length();if(length<1e-9)return;
        dir=dir.mul(1/length);
        for(Vec3 v:List.of(a,b))
            out.vertex(pose.pose(),(float)v.x(),(float)v.y(),(float)v.z())
                .color((color>>16)&255,(color>>8)&255,color&255,220)
                .normal(pose.normal(),(float)dir.x(),(float)dir.y(),(float)dir.z()).endVertex();
    }
}
