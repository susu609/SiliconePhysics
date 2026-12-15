package net.susu609.siliconephysics.softbody.simulation;

import net.susu609.siliconephysics.softbody.core.Vec3;

/** Independent damped displacement driver. XPBD still resolves the actual surface. */
public final class ChestJiggle {
    public record Tuning(double amount,double frequency,double damping,double limitPixels,
                         double lateral,double vertical,double depth) {
        public Tuning {
            range(amount,0,2);range(frequency,1,6);range(damping,.1,.95);
            range(limitPixels,.25,5);range(lateral,0,2);range(vertical,0,2);range(depth,0,2);
        }
        private static void range(double n,double lo,double hi){
            if(!Double.isFinite(n)||n<lo||n>hi)throw new IllegalArgumentException("jiggle tuning");
        }
    }
    public static final Tuning DEFAULT=new Tuning(1,2.5,.4,2,.4,1,.7);
    private Vec3 displacement=Vec3.ZERO,velocity=Vec3.ZERO;
    public void reset(){displacement=velocity=Vec3.ZERO;}
    public Vec3 displacement(){return displacement;}
    private static double limit(Tuning t,double geometricLimit){return Math.max(0,Math.min(t.limitPixels()/16,geometricLimit));}
    public void kick(Tuning t,double geometricLimit){
        double l=limit(t,geometricLimit),omega=2*Math.PI*t.frequency();
        if(t.amount()==0||!Double.isFinite(l)||l<=0)return;
        velocity=clamp(velocity.add(new Vec3(0,l*omega*t.amount()*t.vertical(),0)),l*omega*2);
    }
    public Vec3 advance(double dt,Vec3 acceleration,Tuning t,double geometricLimit){
        double l=limit(t,geometricLimit);
        if(!Double.isFinite(dt)||dt<0||dt>.25||acceleration==null||!acceleration.finite()
            ||!Double.isFinite(l)||l<=0||t.amount()==0){reset();return displacement;}
        Vec3 target=JiggleResponse.target(new Vec3(acceleration.x()*t.lateral(),acceleration.y()*t.vertical(),
            acceleration.z()*t.depth()),l,t.amount());
        double omega=2*Math.PI*t.frequency(),decay=omega*t.damping(),wd=omega*Math.sqrt(1-t.damping()*t.damping());
        double e=Math.exp(-decay*dt),c=Math.cos(wd*dt),s=Math.sin(wd*dt);
        Vec3 x=displacement.sub(target),b=velocity.add(x.mul(decay)).mul(1/wd);
        Vec3 next=x.mul(c).add(b.mul(s));
        velocity=x.mul(-wd*s).add(b.mul(wd*c)).sub(next.mul(decay)).mul(e);
        displacement=target.add(next.mul(e));
        double length=displacement.length();
        if(length>l){
            Vec3 normal=displacement.mul(1/length);displacement=normal.mul(l);
            double outward=velocity.dot(normal);if(outward>0)velocity=velocity.sub(normal.mul(outward));
        }
        if(!displacement.finite()||!velocity.finite())reset();
        return displacement;
    }
    private static Vec3 clamp(Vec3 p,double cap){double n=p.length();return n>cap?p.mul(cap/n):p;}
}
