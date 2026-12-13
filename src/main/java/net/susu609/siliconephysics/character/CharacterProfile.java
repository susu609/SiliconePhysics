package net.susu609.siliconephysics.character;

import java.util.*;

/** Immutable versioned profile. Physics values retain the existing scalar keys. */
public record CharacterProfile(String id,String name,SkinProfile skin,BodyMorph body,Map<String,Integer> physics) {
    public static final int VERSION=1;
    public static final String DEFAULT_ID="default";
    public CharacterProfile {
        if(!validId(id)||name==null||name.isBlank()||name.length()>80||name.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("invalid character identity");
        Objects.requireNonNull(skin);Objects.requireNonNull(body);
        physics=Map.copyOf(physics);
        if(physics.size()>512||physics.keySet().stream().anyMatch(k->!k.matches("[a-z][a-z0-9_]{0,63}")))
            throw new IllegalArgumentException("invalid physics keys");
    }
    public static boolean validId(String id){return id!=null&&(id.equals(DEFAULT_ID)||id.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"));}
    public static CharacterProfile defaults(Map<String,Integer> physics){return new CharacterProfile(DEFAULT_ID,"Default",SkinProfile.ACCOUNT,BodyMorph.DEFAULT,physics);}
    public CharacterProfile withPhysics(Map<String,Integer> values){return new CharacterProfile(id,name,skin,body,values);}
    public CharacterProfile withBody(BodyMorph value){return new CharacterProfile(id,name,skin,value,physics);}
    public CharacterProfile withSkin(SkinProfile value){return new CharacterProfile(id,name,value,body,physics);}
    public CharacterProfile named(String value){return new CharacterProfile(id,value,skin,body,physics);}
    public CharacterProfile copy(String value){return new CharacterProfile(UUID.randomUUID().toString(),value,skin,body,physics);}
}
