package net.susu609.siliconephysics;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.io.IOException;
import java.util.*;
import javax.imageio.ImageIO;
import net.susu609.siliconephysics.character.LocalSkinLibrary;

public final class LocalSkinLibraryTest {
    public static void main(String[] args)throws Exception{run();System.out.println("Local skin library tests passed");}
    public static void run()throws IOException{
        Path root=Files.createTempDirectory("silicone-skin-test");
        try{
            var lib=new LocalSkinLibrary(root);
            var modern=new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB);
            modern.setRGB(20,20,0x11223344);modern.setRGB(20,40,0x55667788);
            ImageIO.write(modern,"png",root.resolve("modern.png").toFile());
            var loaded=lib.read("modern.png");
            check(!loaded.legacy()&&loaded.image().getRGB(20,20)==0xff223344,"base opacity");
            check(loaded.image().getRGB(20,40)==0x55667788,"overlay alpha");
            var old=new BufferedImage(64,32,BufferedImage.TYPE_INT_ARGB);
            for(int y=0;y<32;y++)for(int x=0;x<64;x++)old.setRGB(x,y,0xff000000|x<<8|y);
            ImageIO.write(old,"png",root.resolve("legacy.png").toFile());
            var converted=lib.read("legacy.png");check(converted.legacy()&&converted.image().getHeight()==64,"legacy expansion");
            check(converted.image().getRGB(16,52)==old.getRGB(11,20),"left leg side flip");
            check(converted.image().getRGB(36,52)==old.getRGB(47,20),"left arm front flip");
            check(converted.image().getRGB(0,40)==0,"unused overlay remains transparent");
            ImageIO.write(new BufferedImage(128,128,BufferedImage.TYPE_INT_ARGB),"png",root.resolve("bad.png").toFile());
            Files.writeString(root.resolve("broken.png"),"not a png");
            fails(()->lib.read("bad.png"));fails(()->lib.read("broken.png"));fails(()->lib.read("../escape.png"));
            check(lib.names().equals(List.of("bad.png","broken.png","legacy.png","modern.png")),"catalog ordering");
        }finally{try(var paths=Files.walk(root)){for(Path p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
    }
    private interface IO{void run()throws IOException;}
    private static void fails(IO action)throws IOException{try{action.run();}catch(IOException expected){return;}throw new AssertionError("expected failure");}
    private static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
}
