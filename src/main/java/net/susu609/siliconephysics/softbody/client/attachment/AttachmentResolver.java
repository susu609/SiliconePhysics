package net.susu609.siliconephysics.softbody.client.attachment;

import net.susu609.siliconephysics.softbody.core.*;
import java.util.*;
import java.util.function.Function;

public final class AttachmentResolver {
    private AttachmentResolver(){}
    public static Map<AttachmentPoint,AttachmentTransform> resolve(Map<AttachmentPoint,AttachmentBinding> bindings,
            SoftBodyInstance body,double alpha,Function<SoftBodyTemplate.Node,Vec3> pose){
        Map<AttachmentPoint,AttachmentTransform> result=new EnumMap<>(AttachmentPoint.class);
        bindings.forEach((point,binding)->binding.resolve(body,alpha,
            local->pose.apply(new SoftBodyTemplate.Node(binding.cube().part(),local,1)))
            .ifPresent(transform->result.put(point,transform)));
        return Map.copyOf(result);
    }
}
