package net.susu609.siliconephysics.softbody.core;

public record Vec3(double x, double y, double z) {
    public static final Vec3 ZERO = new Vec3(0,0,0);
    public Vec3 add(Vec3 b) { return new Vec3(x+b.x,y+b.y,z+b.z); }
    public Vec3 sub(Vec3 b) { return new Vec3(x-b.x,y-b.y,z-b.z); }
    public Vec3 mul(double s) { return new Vec3(x*s,y*s,z*s); }
    public double dot(Vec3 b) { return x*b.x+y*b.y+z*b.z; }
    public Vec3 cross(Vec3 b) { return new Vec3(y*b.z-z*b.y,z*b.x-x*b.z,x*b.y-y*b.x); }
    public double length() { return Math.sqrt(dot(this)); }
    public Vec3 lerp(Vec3 b,double t) { return add(b.sub(this).mul(t)); }
    public boolean finite() { return Double.isFinite(x)&&Double.isFinite(y)&&Double.isFinite(z); }
}
