package net.susu609.siliconephysics.softbody.geometry;

import java.util.*;
import java.util.function.Function;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.constraint.*;
/** Only connects explicitly approved part pairs. Geometry alone cannot identify anatomical joints. */
public final class ConnectionDetector {
    public record PartPair(String a,String b){}
    public List<JointConstraint> connect(List<SoftBodyTemplate.Node> nodes,
            Function<SoftBodyTemplate.Node,Vec3> restPose,Set<PartPair> allowed,double distance,double compliance) {
        List<JointConstraint> out=new ArrayList<>();
        for(int i=0;i<nodes.size();i++) for(int j=i+1;j<nodes.size();j++) {
            var a=nodes.get(i);var b=nodes.get(j);
            if(a.part().equals(b.part())) continue;
            if(!allowed.contains(new PartPair(a.part(),b.part()))&&!allowed.contains(new PartPair(b.part(),a.part()))) continue;
            if(restPose.apply(a).sub(restPose.apply(b)).length()<=distance) out.add(new JointConstraint(i,j,compliance));
        }
        return List.copyOf(out);
    }
}
