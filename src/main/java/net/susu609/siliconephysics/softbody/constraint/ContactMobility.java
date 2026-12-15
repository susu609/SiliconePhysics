package net.susu609.siliconephysics.softbody.constraint;

/** Contact-local mobility only; original node masses and other constraints are unchanged. */
public final class ContactMobility {
    private ContactMobility(){}
    public static double inverse(double massInverse,double mobility){return massInverse*mobility;}
    public static double side(boolean arm,boolean oppositeChest){return arm&&oppositeChest?0:1;}
}
