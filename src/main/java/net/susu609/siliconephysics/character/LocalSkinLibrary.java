package net.susu609.siliconephysics.character;

import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.*;
import javax.imageio.stream.MemoryCacheImageInputStream;

/** Bounded PNG reader; no Minecraft or GPU dependencies. */
public final class LocalSkinLibrary {
    private static final long MAX_BYTES=1_048_576;
    private final Path root;
    public record Loaded(BufferedImage image,boolean legacy){}
    public LocalSkinLibrary(Path root)throws IOException{
        this.root=root.toAbsolutePath().normalize();Files.createDirectories(this.root);
        if(Files.isSymbolicLink(this.root))throw new IOException("skin directory is a symlink");
    }
    public Path directory(){return root;}
    public List<String> names()throws IOException{
        try(var files=Files.list(root)){
            return files.filter(p->Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))
                .map(p->p.getFileName().toString()).filter(LocalSkinLibrary::validName)
                .sorted(String.CASE_INSENSITIVE_ORDER.thenComparing(Comparator.naturalOrder())).toList();
        }
    }
    private static boolean validName(String name){
        try{new SkinProfile(SkinProfile.Source.LOCAL,name,SkinProfile.ArmModel.AUTO);return true;}
        catch(IllegalArgumentException ex){return false;}
    }
    public Loaded read(String name)throws IOException{
        if(!validName(name))throw new IOException("invalid skin name");
        Path file=root.resolve(name);
        if(!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)||Files.size(file)>MAX_BYTES)throw new IOException("invalid skin file");
        byte[] bytes;
        try(InputStream in=Files.newInputStream(file)){bytes=in.readNBytes((int)MAX_BYTES+1);}
        if(bytes.length>MAX_BYTES)throw new IOException("skin too large");
        try(var in=new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))){
            Iterator<ImageReader> readers=ImageIO.getImageReaders(in);
            if(!readers.hasNext())throw new IOException("invalid PNG");
            ImageReader reader=readers.next();
            try{
                if(!reader.getFormatName().equalsIgnoreCase("png"))throw new IOException("PNG required");
                reader.setInput(in,true,true);
                int w=reader.getWidth(0),h=reader.getHeight(0);
                if(w!=64||(h!=32&&h!=64))throw new IOException("skin must be 64x32 or 64x64");
                return new Loaded(normalize(reader.read(0)),h==32);
            }finally{reader.dispose();}
        }
    }
    static BufferedImage normalize(BufferedImage src){
        BufferedImage out=new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<src.getHeight();y++)for(int x=0;x<64;x++)out.setRGB(x,y,src.getRGB(x,y));
        if(src.getHeight()==32){mirrorLimb(src,out,0,16,16,48);mirrorLimb(src,out,40,16,32,48);}
        // Match vanilla opacity policy for base layers; retain modern overlay alpha.
        opaque(out,0,0,32,16);opaque(out,0,16,64,32);opaque(out,16,48,48,64);
        return out;
    }
    private static void mirrorLimb(BufferedImage src,BufferedImage out,int sx,int sy,int dx,int dy){
        flip(src,out,sx+4,sy,dx+4,dy,4,4);flip(src,out,sx+8,sy,dx+8,dy,4,4);
        int[] swapped={2,1,0,3};
        for(int face=0;face<4;face++)flip(src,out,sx+swapped[face]*4,sy+4,dx+face*4,dy+4,4,12);
    }
    private static void flip(BufferedImage src,BufferedImage out,int sx,int sy,int dx,int dy,int w,int h){
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)out.setRGB(dx+x,dy+y,src.getRGB(sx+w-1-x,sy+y));
    }
    private static void opaque(BufferedImage image,int x0,int y0,int x1,int y1){
        for(int y=y0;y<y1;y++)for(int x=x0;x<x1;x++)image.setRGB(x,y,image.getRGB(x,y)|0xff000000);
    }
}
