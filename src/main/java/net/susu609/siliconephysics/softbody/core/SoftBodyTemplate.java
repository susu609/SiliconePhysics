package net.susu609.siliconephysics.softbody.core;

import java.util.List;
import net.susu609.siliconephysics.softbody.constraint.Constraint;
public record SoftBodyTemplate(List<Node> nodes, List<Constraint> constraints,
        SoftBodyMaterial material, SoftBodySettings settings) {
    public record Node(String part, Vec3 local, double mass, double damping) {
        public Node(String part,Vec3 local,double mass){this(part,local,mass,-1);}
        public Node {
            if(part==null||local==null||!local.finite()||!Double.isFinite(mass)||mass<=0||!Double.isFinite(damping)||damping< -1)
                throw new IllegalArgumentException("invalid node");
        }
    }
    public SoftBodyTemplate {
        nodes=List.copyOf(nodes); constraints=List.copyOf(constraints);
        if(nodes.isEmpty()||nodes.size()>settings.maxNodes()) throw new IllegalArgumentException("node budget");
    }
}
