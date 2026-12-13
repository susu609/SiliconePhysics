package net.susu609.siliconephysics.softbody.config;

import java.io.IOException;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraftforge.fml.loading.FMLPaths;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Option;

/** Client-thread configuration store. The small TOML schema contains integer scalars only. */
public final class SoftBodyConfigManager {
    private static SoftBodyConfig active,preview;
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
    public static void preview(SoftBodyConfig draft){
        SoftBodyConfig next=new SoftBodyConfig(draft);
        validate(next);
        SoftBodyConfig previous=current();
        preview=next;
        if(!next.sameTemplate(previous))templateRevision++;
    }
    public static void clearPreview(){
        if(preview==null)return;
        SoftBodyConfig previous=current();
        preview=null;
        if(!saved().sameTemplate(previous))templateRevision++;
    }
    private static void validate(SoftBodyConfig next){
        next.profile();next.adaptiveProfile();next.pixelProfile();next.textureMode();next.material();next.heavyChestMaterial();next.settings();
    }
    public static long templateRevision(){current();return templateRevision;}
    private static SoftBodyConfig load(){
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
    public static void apply(SoftBodyConfig draft)throws IOException{
        SoftBodyConfig next=new SoftBodyConfig(draft),previous=current();
        validate(next);
        Path file=path();Files.createDirectories(file.getParent());
        StringBuilder data=new StringBuilder("# SiliconePhysics client configuration\n# Toggles: 0 = off, 1 = on\n");
        for(var option:Option.values())data.append(option.key()).append(" = ").append(next.get(option)).append('\n');
        Path tmp=Files.createTempFile(file.getParent(),"siliconephysics-", ".tmp");
        try{
            Files.writeString(tmp,data,StandardCharsets.UTF_8);
            try{Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(tmp);}
        active=next;preview=null;
        if(!next.sameTemplate(previous))templateRevision++;
    }
}
