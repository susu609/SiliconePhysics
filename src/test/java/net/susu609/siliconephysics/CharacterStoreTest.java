package net.susu609.siliconephysics;

import java.nio.file.*;
import java.io.IOException;
import java.util.*;
import net.susu609.siliconephysics.character.*;

public final class CharacterStoreTest {
    public static void main(String[] args)throws Exception{run();System.out.println("Character store tests passed");}
    public static void run()throws IOException{
        Path root=Files.createTempDirectory("silicone-character-test");
        try{
            var store=new CharacterStore(root);
            var initial=store.initialize(Map.of("size_px",800,"firmness",75));
            check(initial.physics().get("size_px")==800,"migration");
            check(store.initialize(Map.of("size_px",100)).equals(initial),"one-time migration");
            var p=store.create("Nhân vật",Map.of("size_px",400));
            var edited=new CharacterProfile(p.id(),p.name(),new SkinProfile(SkinProfile.Source.LOCAL,"custom.png",SkinProfile.ArmModel.SLIM),BodyMorph.Preset.TALL.morph(),Map.of("size_px",850));
            store.save(edited);check(store.load(p.id()).equals(edited),"round trip");
            var copy=store.duplicate(p.id(),"Copy");check(!copy.id().equals(p.id())&&copy.physics().equals(edited.physics()),"duplicate");
            store.rename(copy.id(),"Renamed");check(store.load(copy.id()).name().equals("Renamed"),"rename");
            store.select(p.id());check(new CharacterStore(root).initialize(Map.of()).equals(edited),"persist selection");
            var draft=edited.withPhysics(Map.of("size_px",1400));check(store.load(p.id()).equals(edited)&&draft!=edited,"draft isolation");
            fails(()->store.delete(p.id()));fails(()->store.delete("default"));fails(()->store.load("../escape"));
            store.delete(copy.id());check(store.catalog().profiles().size()==2,"delete");
            Files.writeString(root.resolve(p.id()+".properties"),"version=999\n");
            check(store.catalog().rejected().size()==1,"malformed catalog");
            check(store.initialize(Map.of()).id().equals("default"),"recover active");
            check(Files.readString(root.resolve(p.id()+".properties")).equals("version=999\n"),"preserve corrupt file");
            fails(()->store.save(edited));
        }finally{try(var paths=Files.walk(root)){for(Path p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
    }
    private interface IO{void run()throws IOException;}
    private static void fails(IO action)throws IOException{try{action.run();}catch(IOException expected){return;}throw new AssertionError("expected failure");}
    private static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
}
