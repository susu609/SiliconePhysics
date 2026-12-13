package net.susu609.siliconephysics.softbody.client.camera;

/** Screen-owned orbit state; never writes entity rotations or gameplay input. */
public final class ConfigOrbitCamera {
    public static final double MIN_DISTANCE=1.5,MAX_DISTANCE=8.0,DEFAULT_DISTANCE=3.4;
    public static final double MIN_PITCH=-65,MAX_PITCH=65;
    public record View(float yaw,float pitch,double distance){}
    private final double frontYaw;
    private double yaw,pitch,distance,targetYaw,targetPitch,targetDistance;
    public ConfigOrbitCamera(float playerYaw){
        if(!Float.isFinite(playerYaw))throw new IllegalArgumentException("invalid yaw");
        frontYaw=wrap(playerYaw+180.0);
        reset();
        yaw=targetYaw;pitch=targetPitch;distance=targetDistance;
    }
    public void reset(){
        targetYaw=yaw+wrap(frontYaw-yaw);
        targetPitch=8;targetDistance=DEFAULT_DISTANCE;
    }
    public void drag(double dx,double dy){
        if(!Double.isFinite(dx)||!Double.isFinite(dy))return;
        targetYaw+=dx*.55;
        targetPitch=clamp(targetPitch+dy*.45,MIN_PITCH,MAX_PITCH);
    }
    public void zoom(double wheel){
        if(!Double.isFinite(wheel))return;
        targetDistance=clamp(targetDistance*Math.exp(-wheel*.13),MIN_DISTANCE,MAX_DISTANCE);
    }
    public View target(){return new View((float)wrap(targetYaw),(float)targetPitch,targetDistance);}
    public View advance(double seconds){
        double dt=Double.isFinite(seconds)?clamp(seconds,0,.1):0;
        double blend=-Math.expm1(-18*dt);
        yaw+=(targetYaw-yaw)*blend;
        pitch+=(targetPitch-pitch)*blend;
        distance+=(targetDistance-distance)*blend;
        // Normalize together, preserving the direction even for fast full turns.
        double turns=yaw-wrap(yaw);
        yaw-=turns;targetYaw-=turns;
        return new View((float)yaw,(float)pitch,distance);
    }
    private static double wrap(double a){
        double v=a%360;
        return v>=180?v-360:v< -180?v+360:v;
    }
    private static double clamp(double v,double min,double max){return Math.max(min,Math.min(max,v));}
}
