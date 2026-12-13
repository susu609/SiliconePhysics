package net.susu609.siliconephysics.character;

/** Shared bounds and immutable draft edits for the F8 morph controls. */
public enum BodyMorphField {
    HEIGHT("Body height",75,135,1), HEAD("Head scale",85,115,5), TORSO("Torso length",75,130,5),
    ARMS("Arm length",75,130,5), LEGS("Leg length",65,150,5), WIDTH("Body width",75,125,5);
    public final String label;
    public final int min,max,step;
    BodyMorphField(String label,int min,int max,int step){this.label=label;this.min=min;this.max=max;this.step=step;}
    public int get(BodyMorph b){return switch(this){case HEIGHT->b.height();case HEAD->b.head();case TORSO->b.torso();case ARMS->b.arms();case LEGS->b.legs();case WIDTH->b.width();};}
    public BodyMorph set(BodyMorph b,int value){
        int n=Math.max(min,Math.min(max,min+(int)Math.round((Math.max(min,Math.min(max,value))-min)/(double)step)*step));
        return new BodyMorph(b.mode(),this==HEIGHT?n:b.height(),this==HEAD?n:b.head(),this==TORSO?n:b.torso(),
            this==ARMS?n:b.arms(),this==LEGS?n:b.legs(),this==WIDTH?n:b.width());
    }
}
