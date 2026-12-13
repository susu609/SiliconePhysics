package net.susu609.siliconephysics.softbody.client.render;

import java.util.List;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.client.render.MeshGenerator.Quad;
import net.susu609.siliconephysics.softbody.client.render.MeshDeformer.SurfaceVertex;
/** Renderer-neutral output; Minecraft integration supplies a VertexConsumer-backed sink. */
public final class SoftBodyRenderer {
    @FunctionalInterface public interface QuadSink { void accept(SurfaceVertex[] quad); }
    private final MeshDeformer deformer=new MeshDeformer();
    public void render(List<Quad> mesh,SoftBodyInstance body,double alpha,QuadSink sink){
        for(Quad quad:mesh)sink.accept(deformer.deform(quad,body,alpha));
    }
}
