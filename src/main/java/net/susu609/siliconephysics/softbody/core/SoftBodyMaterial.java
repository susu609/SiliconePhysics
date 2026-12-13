package net.susu609.siliconephysics.softbody.core;

public record SoftBodyMaterial(double density, double stretchCompliance,
        double volumeCompliance, double poseCompliance, double jointCompliance, double damping) {
    public static final SoftBodyMaterial SILICONE = new SoftBodyMaterial(1100, 1e-5, 1e-8, 2e-4, 1e-5, 7);
    public SoftBodyMaterial {
        if (!Double.isFinite(density)||density<=0) throw new IllegalArgumentException("density");
        for(double v:new double[]{stretchCompliance,volumeCompliance,poseCompliance,jointCompliance,damping})
            if(!Double.isFinite(v)||v<0) throw new IllegalArgumentException("material coefficient");
    }
}
