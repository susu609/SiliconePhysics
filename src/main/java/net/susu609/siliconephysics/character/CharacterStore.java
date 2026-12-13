package net.susu609.siliconephysics.character;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Client-thread disk repository. Malformed profiles are never silently overwritten. */
public final class CharacterStore {
    private final Path root,selected;
    public record Catalog(List<CharacterProfile> profiles,List<String> rejected){
        public Catalog {profiles=List.copyOf(profiles);rejected=List.copyOf(rejected);}
    }
    public CharacterStore(Path root)throws IOException{
        this.root=root.toAbsolutePath().normalize();Files.createDirectories(this.root);
        if(Files.isSymbolicLink(this.root))throw new IOException("profile directory is a symlink");
        selected=this.root.resolve("active.txt");
    }
    private Path file(String id)throws IOException{
        if(!CharacterProfile.validId(id))throw new IOException("invalid profile id");
        Path p=root.resolve(id+".properties");
        if(Files.isSymbolicLink(p))throw new IOException("profile is a symlink");
        return p;
    }
    public CharacterProfile initialize(Map<String,Integer> legacy)throws IOException{
        Path p=file(CharacterProfile.DEFAULT_ID);
        if(!Files.exists(p,LinkOption.NOFOLLOW_LINKS))write(CharacterProfile.defaults(legacy));
        CharacterProfile fallback=load(CharacterProfile.DEFAULT_ID);
        try{return load(activeId());}catch(IOException|RuntimeException ex){select(fallback.id());return fallback;}
    }
    public String activeId()throws IOException{
        if(Files.isSymbolicLink(selected))throw new IOException("active pointer is a symlink");
        if(!Files.exists(selected))return CharacterProfile.DEFAULT_ID;
        if(Files.size(selected)>128)throw new IOException("invalid active pointer");
        String id=Files.readString(selected).strip();if(!CharacterProfile.validId(id))throw new IOException("invalid active pointer");return id;
    }
    public CharacterProfile load(String id)throws IOException{
        Path p=file(id);if(Files.size(p)>65536)throw new IOException("oversized profile");
        Properties a=new Properties();
        try(Reader r=Files.newBufferedReader(p,StandardCharsets.UTF_8)){a.load(r);}
        try{
            if(integer(a,"version")!=CharacterProfile.VERSION||!id.equals(required(a,"id")))throw new IllegalArgumentException("profile version or id");
            var skin=new SkinProfile(SkinProfile.Source.valueOf(required(a,"skin.source")),required(a,"skin.key"),SkinProfile.ArmModel.valueOf(required(a,"skin.arms")));
            var body=new BodyMorph(BodyMorph.Mode.valueOf(required(a,"body.mode")),integer(a,"body.height"),integer(a,"body.head"),integer(a,"body.torso"),integer(a,"body.arms"),integer(a,"body.legs"),integer(a,"body.width"));
            Map<String,Integer> physics=new HashMap<>();
            for(String k:a.stringPropertyNames())if(k.startsWith("physics."))physics.put(k.substring(8),integer(a,k));
            return new CharacterProfile(id,required(a,"name"),skin,body,physics);
        }catch(RuntimeException ex){throw new IOException("invalid character profile "+id,ex);}
    }
    public Catalog catalog()throws IOException{
        List<CharacterProfile> profiles=new ArrayList<>();List<String> rejected=new ArrayList<>();
        try(var files=Files.list(root)){
            for(Path p:files.filter(f->f.getFileName().toString().endsWith(".properties")).sorted().toList()){
                String n=p.getFileName().toString();try{profiles.add(load(n.substring(0,n.length()-11)));}catch(IOException|RuntimeException ex){rejected.add(n);}
            }
        }
        profiles.sort(Comparator.comparing(CharacterProfile::name,String.CASE_INSENSITIVE_ORDER).thenComparing(CharacterProfile::id));
        return new Catalog(profiles,rejected);
    }
    public CharacterProfile create(String name,Map<String,Integer> defaults)throws IOException{
        var p=CharacterProfile.defaults(defaults).copy(name);write(p);return p;
    }
    public CharacterProfile duplicate(String id,String name)throws IOException{var p=load(id).copy(name);write(p);return p;}
    public CharacterProfile rename(String id,String name)throws IOException{var p=load(id).named(name);save(p);return p;}
    public CharacterProfile select(String id)throws IOException{
        var p=load(id);atomic(selected,id+"\n");return p;
    }
    public void delete(String id)throws IOException{
        if(CharacterProfile.DEFAULT_ID.equals(id)||activeId().equals(id))throw new IOException("cannot delete default or active profile");
        Files.delete(file(id));
    }
    public void save(CharacterProfile p)throws IOException{load(p.id());write(p);}
    private void write(CharacterProfile p)throws IOException{
        Properties a=new Properties();a.setProperty("version",Integer.toString(CharacterProfile.VERSION));a.setProperty("id",p.id());a.setProperty("name",p.name());
        a.setProperty("skin.source",p.skin().source().name());a.setProperty("skin.key",p.skin().key());a.setProperty("skin.arms",p.skin().arms().name());
        var b=p.body();a.setProperty("body.mode",b.mode().name());
        a.setProperty("body.height",""+b.height());a.setProperty("body.head",""+b.head());a.setProperty("body.torso",""+b.torso());a.setProperty("body.arms",""+b.arms());a.setProperty("body.legs",""+b.legs());a.setProperty("body.width",""+b.width());
        p.physics().forEach((k,v)->a.setProperty("physics."+k,v.toString()));
        StringWriter out=new StringWriter();a.store(out,"SiliconePhysics character profile");atomic(file(p.id()),out.toString());
    }
    private void atomic(Path p,String text)throws IOException{
        if(Files.isSymbolicLink(p))throw new IOException("refusing symlink");
        Path temp=Files.createTempFile(root,"profile-",".tmp");
        try{Files.writeString(temp,text,StandardCharsets.UTF_8);try{Files.move(temp,p,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException ex){Files.move(temp,p,StandardCopyOption.REPLACE_EXISTING);}}
        finally{Files.deleteIfExists(temp);}
    }
    private static String required(Properties p,String k){return Objects.requireNonNull(p.getProperty(k),k);}
    private static int integer(Properties p,String k){return Integer.parseInt(required(p,k));}
}
