package net.susu609.siliconephysics.softbody.client.attachment;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import java.util.Map;

/** Per-render scope; nested renders and exceptions cannot leak a previous player's attachment. */
public final class AttachmentRenderContext implements AutoCloseable {
    private static final ThreadLocal<AttachmentRenderContext> CURRENT=new ThreadLocal<>();
    private final AttachmentRenderContext parent;
    private final LivingEntity entity;
    private PlayerModel<?> model;
    private Matrix4f entryPose;
    private Map<AttachmentPoint,AttachmentTransform> transforms=Map.of();
    private AttachmentRenderContext(LivingEntity entity){
        this.entity=entity;parent=CURRENT.get();CURRENT.set(this);
    }
    public static AttachmentRenderContext open(LivingEntity entity){return new AttachmentRenderContext(entity);}
    public static AttachmentRenderContext open(LivingEntity entity,PoseStack pose){
        var scope=open(entity);scope.entryPose=new Matrix4f(pose.last().pose());return scope;
    }
    public static Matrix4f entryPose(LivingEntity entity){
        var scope=CURRENT.get();
        return scope==null||scope.entity!=entity||scope.entryPose==null?null:new Matrix4f(scope.entryPose);
    }
    public static void publish(LivingEntity entity,PlayerModel<?> model,Map<AttachmentPoint,AttachmentTransform> transforms){
        var context=CURRENT.get();
        if(context!=null&&context.entity==entity){context.model=model;context.transforms=Map.copyOf(transforms);}
    }
    public static void applyHand(PlayerModel<?> model,HumanoidArm arm,PoseStack pose){
        var context=CURRENT.get();
        if(context==null||context.model!=model)return;
        var point=arm==HumanoidArm.LEFT?AttachmentPoint.LEFT_HAND:AttachmentPoint.RIGHT_HAND;
        var t=context.transforms.get(point);
        if(t==null)return;
        var x=t.x();var y=t.y();var z=t.z();
        Matrix3f rotation=new Matrix3f((float)x.x(),(float)x.y(),(float)x.z(),
            (float)y.x(),(float)y.y(),(float)y.z(),(float)z.x(),(float)z.y(),(float)z.z());
        Quaternionf q=new Quaternionf().setFromNormalized(rotation).normalize();
        var offset=t.translation();
        pose.translate(offset.x(),offset.y(),offset.z());
        pose.mulPose(q);
    }
    @Override public void close(){
        if(parent==null)CURRENT.remove();else CURRENT.set(parent);
    }
}
