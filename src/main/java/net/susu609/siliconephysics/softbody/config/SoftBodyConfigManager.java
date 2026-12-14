package net.susu609.siliconephysics.softbody.config;

import java.io.IOException;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraftforge.fml.loading.FMLPaths;
import net.susu609.siliconephysics.character.*;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Option;

/** Client-thread configuration store. The small TOML schema contains integer scalars only. */
public final class SoftBodyConfigManager {
    private static SoftBodyConfig active,preview;
    private static CharacterStore store;
    private static CharacterProfile selectedProfile,previewProfile;
    private static long templateRevision;
    private SoftBodyConfigManager(){}
    private static Path path(){return FMLPaths.CONFIGDIR.get().resolve("siliconephysics-client.toml");}
    /** Effective client configuration, including a temporary screen preview. */
    public static SoftBodyConfig current(){
        if(active==null)active=load();
        return new SoftBodyConfig(preview==null?active:preview);
    }
    public static SoftBodyConfig saved(){
        if(active==null)active=load();
        return new SoftBodyConfig(active);
    }
    public static CharacterProfile effectiveProfile(){current();return previewProfile==null?selectedProfile:previewProfile;}
    private static boolean sameVisual(CharacterProfile a,CharacterProfile b){
        return a==b||a!=null&&b!=null&&a.id().equals(b.id())&&a.body().equals(b.body())&&a.skin().equals(b.skin());
    }
    public static void preview(SoftBodyConfig draft){preview(selectedProfile(),draft);}
    public static void preview(CharacterProfile character,SoftBodyConfig draft){
        SoftBodyConfig next=new SoftBodyConfig(draft);validate(next);
        SoftBodyConfig previous=current();CharacterProfile before=effectiveProfile();
        preview=next;previewProfile=character;
        if(!next.sameTemplate(previous)||!sameVisual(before,effectiveProfile()))templateRevision++;
    }
    public static void clearPreview(){
        if(preview==null&&previewProfile==null)return;
        SoftBodyConfig previous=current();CharacterProfile before=effectiveProfile();
        preview=null;previewProfile=null;
        if(!saved().sameTemplate(previous)||!sameVisual(before,selectedProfile))templateRevision++;
    }
    private static void validate(SoftBodyConfig next){
        next.profile();next.adaptiveProfile();next.pixelProfile();next.textureMode();next.material();next.heavyChestMaterial();next.settings();next.jiggleTuning();
    }
    public static long templateRevision(){current();return templateRevision;}
    private static Map<String,Integer> scalars(SoftBodyConfig config){
        Map<String,Integer> out=new HashMap<>();
        for(var option:Option.values())out.put(option.key(),config.get(option));
        return out;
    }
    private static SoftBodyConfig load(){
        SoftBodyConfig legacy=loadLegacy();
        try{
            CharacterStore candidate=new CharacterStore(FMLPaths.CONFIGDIR.get().resolve("siliconephysics").resolve("characters"));
            CharacterProfile selected=candidate.initialize(scalars(legacy));
            SoftBodyConfig config=SoftBodyConfig.fromSavedValues(selected.physics());validate(config);
            store=candidate;selectedProfile=selected;return config;
        }catch(IOException|RuntimeException ex){
            com.mojang.logging.LogUtils.getLogger().error("Character profile unavailable; using legacy config without modifying profiles",ex);
            store=null;selectedProfile=null;return legacy;
        }
    }
    public static CharacterProfile selectedProfile(){current();return selectedProfile;}
    public static void setSkinProfile(SkinProfile skin)throws IOException{
        CharacterStore repo=requireStore();
        CharacterProfile next=selectedProfile.withSkin(skin);repo.save(next);
        if(!next.skin().equals(selectedProfile.skin()))templateRevision++;
        selectedProfile=next;
    }
    public static BodyMorph bodyMorph(){var p=effectiveProfile();return p==null?BodyMorph.DEFAULT:p.body();}
    public static void setBodyMorph(BodyMorph body)throws IOException{
        CharacterStore repo=requireStore();
        CharacterProfile next=selectedProfile.withBody(body);repo.save(next);
        if(!next.body().equals(selectedProfile.body()))templateRevision++;
        selectedProfile=next;
    }
    private static CharacterStore requireStore()throws IOException{
        current();if(store==null)throw new IOException("Character profile store unavailable");return store;
    }
    public static CharacterStore.Catalog profiles()throws IOException{return requireStore().catalog();}
    public static CharacterProfile createProfile(String name)throws IOException{return requireStore().create(name,scalars(new SoftBodyConfig()));}
    public static CharacterProfile duplicateProfile(String id,String name)throws IOException{return requireStore().duplicate(id,name);}
    public static CharacterProfile renameProfile(String id,String name)throws IOException{
        CharacterProfile renamed=requireStore().rename(id,name);
        if(selectedProfile.id().equals(id))selectedProfile=renamed;
        return renamed;
    }
    public static void deleteProfile(String id)throws IOException{requireStore().delete(id);}
    public static void selectProfile(String id)throws IOException{
        CharacterStore repo=requireStore();
        CharacterProfile candidate=repo.load(id);
        SoftBodyConfig next=SoftBodyConfig.fromSavedValues(candidate.physics());validate(next);
        selectedProfile=repo.select(id);active=next;preview=null;previewProfile=null;
        // Also invalidate on character identity changes, even if scalar values match.
        templateRevision++;
    }
    private static SoftBodyConfig loadLegacy(){
        SoftBodyConfig result=new SoftBodyConfig();
        if(!Files.isRegularFile(path())){
            result.set(Option.ENABLED,Boolean.getBoolean("siliconephysics.playerPreview")?1:0);
            result.set(Option.CHEST,Boolean.getBoolean("siliconephysics.chestPreview")?1:0);
            return result;
        }
        try{
            Map<String,Integer> parsed=new HashMap<>();
            for(String line:Files.readAllLines(path(),StandardCharsets.UTF_8)){
                String text=line.split("#",2)[0].trim();int split=text.indexOf('=');
                if(split<=0)continue;
                try{parsed.put(text.substring(0,split).trim(),Integer.parseInt(text.substring(split+1).trim()));}
                catch(NumberFormatException ignored){}
            }
            result=SoftBodyConfig.fromSavedValues(parsed);
        }catch(IOException e){com.mojang.logging.LogUtils.getLogger().warn("Could not read SiliconePhysics config",e);}
        return result;
    }
    public static void apply(SoftBodyConfig draft)throws IOException{apply(selectedProfile(),draft);}
    public static void apply(CharacterProfile character,SoftBodyConfig draft)throws IOException{
        SoftBodyConfig next=new SoftBodyConfig(draft),previous=current();validate(next);
        CharacterStore repo=requireStore();CharacterProfile before=effectiveProfile();
        if(character==null)throw new IOException("No character selected");
        CharacterProfile disk=repo.load(character.id());
        Map<String,Integer> values=new HashMap<>(disk.physics());values.remove("growth_curve");values.putAll(scalars(next));
        CharacterProfile updated=character.withPhysics(values);
        repo.save(updated);
        if(!selectedProfile.id().equals(updated.id()))repo.select(updated.id());
        selectedProfile=updated;active=next;preview=null;previewProfile=null;
        if(!next.sameTemplate(previous)||!sameVisual(before,updated))templateRevision++;
    }
}
