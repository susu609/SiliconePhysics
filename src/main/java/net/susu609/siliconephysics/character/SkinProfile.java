package net.susu609.siliconephysics.character;

import java.util.*;

/** Stable skin selection, independent of any registered GPU texture. */
public record SkinProfile(Source source,String key,ArmModel arms) {
    public enum Source { ACCOUNT, DEFAULT, LOCAL }
    public enum ArmModel { AUTO, CLASSIC, SLIM }
    public static final Set<String> DEFAULTS=Set.of("steve","alex","noor","sunny","ari","zuri","makena","kai","efe");
    public static final SkinProfile ACCOUNT=new SkinProfile(Source.ACCOUNT,"",ArmModel.AUTO);
    public SkinProfile {
        Objects.requireNonNull(source);Objects.requireNonNull(key);Objects.requireNonNull(arms);
        if(source==Source.ACCOUNT&&!key.isEmpty()||source==Source.DEFAULT&&!DEFAULTS.contains(key)
            ||source==Source.LOCAL&&(key.length()>128||key.contains("/")||key.contains("\\")||key.contains(":")||key.startsWith(".")||key.chars().anyMatch(Character::isISOControl)||!key.toLowerCase(Locale.ROOT).endsWith(".png")))
            throw new IllegalArgumentException("invalid skin selection");
    }
}
