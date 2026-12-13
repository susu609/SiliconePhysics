package net.susu609.siliconephysics.softbody.config;

import java.io.IOException;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraftforge.fml.loading.FMLPaths;
import net.susu609.siliconephysics.softbody.config.SoftBodyConfig.Option;

/** Client-thread configuration store. The small TOML schema contains integer scalars only. */
public final class SoftBodyConfigManager {
    private static SoftBodyConfig active;
    private static long templateRevision;
    private SoftBodyConfigManager(){}
    private static Path path(){return FMLPaths.CONFIGDIR.get().resolve("siliconephysics-client.toml");}
    public static SoftBodyConfig current(){
        if(active==null)active=load();
        return new SoftBodyConfig(active);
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
            // Read coupled fields against their minimums first, so valid saved values round-trip.
            result.set(Option.WIDTH,Option.WIDTH.min);result.set(Option.HEIGHT,Option.HEIGHT.min);
            for(var option:Option.values())if(option!=Option.WIDTH&&option!=Option.HEIGHT)
                result.set(option,parsed.getOrDefault(option.key(),option.initial));
            for(var option:List.of(Option.WIDTH,Option.HEIGHT))
                result.set(option,parsed.getOrDefault(option.key(),option.initial));
        }catch(IOException e){com.mojang.logging.LogUtils.getLogger().warn("Could not read SiliconePhysics config",e);}
        return result;
    }
    public static void apply(SoftBodyConfig draft)throws IOException{
        SoftBodyConfig next=new SoftBodyConfig(draft),previous=current();
        next.profile();next.material();next.settings();
        Path file=path();Files.createDirectories(file.getParent());
        StringBuilder data=new StringBuilder("# SiliconePhysics client configuration\n# Toggles: 0 = off, 1 = on\n");
        for(var option:Option.values())data.append(option.key()).append(" = ").append(next.get(option)).append('\n');
        Path tmp=Files.createTempFile(file.getParent(),"siliconephysics-", ".tmp");
        try{
            Files.writeString(tmp,data,StandardCharsets.UTF_8);
            try{Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(tmp);}
        active=next;
        if(!next.sameTemplate(previous))templateRevision++;
    }
}
