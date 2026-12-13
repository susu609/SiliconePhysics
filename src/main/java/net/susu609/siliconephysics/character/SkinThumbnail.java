package net.susu609.siliconephysics.character;

import java.awt.image.BufferedImage;

/** CPU thumbnail of actual skin artwork, including the transparent hat overlay. */
public final class SkinThumbnail {
    private SkinThumbnail(){}
    public static int[] head(BufferedImage image){
        if(image.getWidth()!=64||(image.getHeight()!=32&&image.getHeight()!=64))throw new IllegalArgumentException("skin dimensions");
        int[] pixels=new int[64];
        for(int y=0;y<8;y++)for(int x=0;x<8;x++){
            int base=image.getRGB(8+x,8+y),hat=image.getRGB(40+x,8+y),a=hat>>>24;
            int r=blend(base>>>16&255,hat>>>16&255,a),g=blend(base>>>8&255,hat>>>8&255,a),b=blend(base&255,hat&255,a);
            pixels[y*8+x]=0xff000000|r<<16|g<<8|b;
        }
        return pixels;
    }
    private static int blend(int a,int b,int alpha){return (a*(255-alpha)+b*alpha+127)/255;}
}
