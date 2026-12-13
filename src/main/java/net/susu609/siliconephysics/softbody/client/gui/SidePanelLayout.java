package net.susu609.siliconephysics.softbody.client.gui;

/** GUI-scaled screen dimensions; keep the center free of both panels. */
public record SidePanelLayout(int leftWidth,int rightWidth,int rightX,int panelHeight,int navRow,int navHeight) {
    public static SidePanelLayout of(int width,int height){
        int available=Math.max(2,width-8);
        int left=Math.min(116,Math.max(1,(int)(available*.24)));
        int right=Math.min(246,Math.max(1,(int)(available*.36)));
        int h=Math.min(420,Math.max(1,height-8));
        int row=Math.max(4,Math.min(22,(h-105)/8));
        return new SidePanelLayout(left,right,width-4-right,h,row,20+8*row+85);
    }
}
