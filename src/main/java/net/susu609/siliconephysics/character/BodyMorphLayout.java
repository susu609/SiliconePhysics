package net.susu609.siliconephysics.character;

/** Rest-pose humanoid proportions in model pixels. The foot plane stays at Y=24. */
public final class BodyMorphLayout {
    public record Scale(double x,double y,double z){}
    public record Offset(double x,double y,double z){}
    private final double head,torso,arm,leg,width;
    public BodyMorphLayout(BodyMorph morph){
        double h=morph.height()/100.0,w=morph.width()/100.0;
        if(morph.mode()==BodyMorph.Mode.UNIFORM){head=torso=arm=leg=h;width=h*w;}
        else{
            head=morph.head()/100.0;
            double t=morph.torso()/100.0,l=morph.legs()/100.0;
            double factor=(32*h-8*head)/(12*t+12*l);
            torso=t*factor;leg=l*factor;arm=morph.arms()/100.0*factor;width=w;
        }
    }
    public double heightPixels(){return 8*head+12*torso+12*leg;}
    public double pelvisOffset(){return 12*(1-leg);}
    public double shoulderOffset(){return pelvisOffset()+12*(1-torso);}
    public Scale scale(String part){
        return switch(part){
            case "head","hat" -> new Scale(head,head,head);
            case "body","jacket" -> new Scale(width,torso,width);
            case "leftArm","rightArm","leftSleeve","rightSleeve" -> new Scale(width,arm,width);
            case "leftLeg","rightLeg","leftPants","rightPants" -> new Scale(width,leg,width);
            default -> new Scale(1,1,1);
        };
    }
    /** Offset relative to vanilla's baked part pivot, in model pixels. */
    public Offset offset(String part,double pivotX,double pivotY,double pivotZ){
        return switch(part){
            case "head","hat" -> new Offset(0,shoulderOffset(),0);
            case "body","jacket" -> new Offset(pivotX*(width-1),shoulderOffset(),pivotZ*(width-1));
            case "leftArm","rightArm","leftSleeve","rightSleeve" -> new Offset(pivotX*(width-1),shoulderOffset()+pivotY*(torso-1),pivotZ*(width-1));
            case "leftLeg","rightLeg","leftPants","rightPants" -> new Offset(pivotX*(width-1),pelvisOffset(),pivotZ*(width-1));
            default -> new Offset(0,0,0);
        };
    }
}
