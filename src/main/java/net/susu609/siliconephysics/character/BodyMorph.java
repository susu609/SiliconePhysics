package net.susu609.siliconephysics.character;

/** Cosmetic proportions, in integer percentages. No gameplay dimensions. */
public record BodyMorph(Mode mode,int height,int head,int torso,int arms,int legs,int width) {
    public enum Mode { UNIFORM, PROPORTIONAL }
    public enum Preset {
        PETITE(80), SHORT(90), NORMAL(100), TALL(110), VERY_TALL(120), GIANT(130);
        public final int height;
        Preset(int height){this.height=height;}
        public BodyMorph morph(){return new BodyMorph(Mode.PROPORTIONAL,height,100,100,100,100,100);}
    }
    public static final BodyMorph DEFAULT=Preset.NORMAL.morph();
    public BodyMorph {
        java.util.Objects.requireNonNull(mode);
        range(height,75,135);range(head,85,115);range(torso,75,130);
        range(arms,75,130);range(legs,65,150);range(width,75,125);
    }
    private static void range(int n,int min,int max){if(n<min||n>max)throw new IllegalArgumentException("body morph range");}
}
