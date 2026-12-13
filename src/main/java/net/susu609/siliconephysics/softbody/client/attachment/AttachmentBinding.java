package net.susu609.siliconephysics.softbody.client.attachment;

import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.client.render.MeshBinding;
import net.susu609.siliconephysics.softbody.geometry.LatticeGenerator.Grid;
import net.susu609.siliconephysics.softbody.geometry.ModelGeometry;
import java.util.Optional;
import java.util.function.Function;

/** Same trilinear lattice and interpolation as the rendered arm mesh. */
public record AttachmentBinding(ModelGeometry.Cube cube,MeshBinding origin,MeshBinding left,
                                MeshBinding right,MeshBinding proximal) {
    public static AttachmentBinding hand(ModelGeometry.Cube cube,Grid grid){
        return new AttachmentBinding(cube,MeshBinding.at(grid,.5,1,.5),
            MeshBinding.at(grid,0,1,.5),MeshBinding.at(grid,1,1,.5),MeshBinding.at(grid,.5,.75,.5));
    }
    public Optional<AttachmentTransform> resolve(SoftBodyInstance body,double alpha,Function<Vec3,Vec3> animated){
        var from=AttachmentTransform.Frame.fromSamples(animated.apply(cube.point(.5,1,.5)),
            animated.apply(cube.point(0,1,.5)),animated.apply(cube.point(1,1,.5)),animated.apply(cube.point(.5,.75,.5)));
        var to=AttachmentTransform.Frame.fromSamples(origin.sample(body,alpha),left.sample(body,alpha),
            right.sample(body,alpha),proximal.sample(body,alpha));
        if(from.isEmpty()||to.isEmpty())return Optional.empty();
        return Optional.of(AttachmentTransform.between(from.get(),to.get()));
    }
}
