package net.susu609.siliconephysics;

import java.awt.image.BufferedImage;
import net.susu609.siliconephysics.character.*;
import net.susu609.siliconephysics.softbody.client.gui.SidePanelLayout;

public final class CharacterUiTest {
    public static void main(String[] args){run();System.out.println("Character UI foundation tests passed");}
    public static void run(){
        int cases=0;
        for(int w:new int[]{320,480,640,854,1280,1920})for(int h:new int[]{180,240,360,480,1080})for(int tabs:new int[]{8,11,14}){
            var p=SidePanelLayout.of(w,h,tabs);
            check(p.rightX()-4-p.leftWidth()>w*.35,"free center");check(p.navHeight()<=h-8,"nav fits");
            check(p.navVisible()>=1&&p.navVisible()<=tabs,"navigation page capacity");cases++;
        }
        var original=BodyMorph.DEFAULT;
        for(var field:BodyMorphField.values()){
            var small=field.set(original,-10000);var large=field.set(original,10000);
            check(field.get(small)==field.min&&field.get(large)==field.max,"bounded draft");
            for(var other:BodyMorphField.values())if(other!=field)check(other.get(small)==other.get(original),"independent draft fields");
        }
        check(original.equals(BodyMorph.DEFAULT),"immutable saved morph");
        var img=new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB);
        img.setRGB(8,8,0xff0000ff);img.setRGB(40,8,0x80ff0000);img.setRGB(9,8,0xff123456);
        var thumb=SkinThumbnail.head(img);check(thumb[0]==0xff80007f&&thumb[1]==0xff123456,"skin thumbnail alpha and orientation");
        System.out.println("UI layout cases: "+cases);
    }
    private static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
}
