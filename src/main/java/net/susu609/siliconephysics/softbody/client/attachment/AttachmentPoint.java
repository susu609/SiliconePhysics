package net.susu609.siliconephysics.softbody.client.attachment;

/** Distal hand anchors in normalized model-box coordinates. */
public enum AttachmentPoint {
    LEFT_HAND("leftArm"), RIGHT_HAND("rightArm");
    public final String part;
    AttachmentPoint(String part){this.part=part;}
}
