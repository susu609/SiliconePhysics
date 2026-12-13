package net.susu609.siliconephysics.softbody.core;

public record SoftBodySettings(double nodeSpacing, double meshSpacing, int maxNodes,
        double stepSeconds, int iterations, int maxSubsteps, double resetDistance) {
    public static final SoftBodySettings DEFAULT = new SoftBodySettings(.25,.125,256,1.0/120,4,8,3);
    public SoftBodySettings {
        if (!(nodeSpacing>0&&meshSpacing>0&&maxNodes>=8&&stepSeconds>0&&iterations>0&&maxSubsteps>0&&resetDistance>0)
            || !Double.isFinite(nodeSpacing+meshSpacing+stepSeconds+resetDistance))
            throw new IllegalArgumentException("invalid settings");
    }
}
