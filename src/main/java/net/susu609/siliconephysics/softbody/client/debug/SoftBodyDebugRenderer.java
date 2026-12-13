package net.susu609.siliconephysics.softbody.client.debug;

import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.constraint.*;
public final class SoftBodyDebugRenderer {
    public record Metrics(int nodes,int constraints,double maxPoseError,double maxStrain,double volumeRatio){}
    public Metrics metrics(SoftBodyInstance body){
        double error=0,strain=0,actual=0,rest=0;
        for(int i=0;i<body.positions.length;i++)error=Math.max(error,body.positions[i].sub(body.targets[i]).length());
        for(var c:body.template.constraints()){
            if(c instanceof StretchConstraint s&&s.restLength()>0)
                strain=Math.max(strain,Math.abs(body.positions[s.a()].sub(body.positions[s.b()]).length()/s.restLength()-1));
            if(c instanceof VolumeConstraint v){
                actual+=Math.copySign(1,v.restVolume())*VolumeConstraint.signedVolume(body.positions[v.a()],body.positions[v.b()],body.positions[v.c()],body.positions[v.d()]);
                rest+=Math.abs(v.restVolume());
            }
        }
        return new Metrics(body.positions.length,body.template.constraints().size(),error,strain,rest>0?actual/rest:1);
    }
}
