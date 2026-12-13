package net.susu609.siliconephysics.softbody.client.adapter;

import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.geometry.ModelGeometry;
public interface ModelAdapter<M> {
    ModelGeometry extract(M model);
    Vec3 target(M model,SoftBodyTemplate.Node node);
}
