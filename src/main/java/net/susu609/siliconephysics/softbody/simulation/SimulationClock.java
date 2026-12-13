package net.susu609.siliconephysics.softbody.simulation;

import net.susu609.siliconephysics.softbody.core.SoftBodySettings;
public final class SimulationClock {
    private final SoftBodySettings settings;
    private double accumulator;
    public SimulationClock(SoftBodySettings settings){this.settings=settings;}
    public int advance(double elapsed,Runnable step) {
        if(!Double.isFinite(elapsed)||elapsed<0) throw new IllegalArgumentException("elapsed");
        double dt=settings.stepSeconds();
        accumulator=Math.min(accumulator+elapsed,dt*settings.maxSubsteps());
        int steps=0;
        while(accumulator+1e-12>=dt&&steps<settings.maxSubsteps()){
            step.run();accumulator=Math.max(0,accumulator-dt);steps++;
        }
        return steps;
    }
    public double alpha(){return accumulator/settings.stepSeconds();}
    public void reset(){accumulator=0;}
}
