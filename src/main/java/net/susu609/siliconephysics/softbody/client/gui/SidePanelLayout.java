package net.susu609.siliconephysics.softbody.client.gui;

/** GUI-scaled layout with paginated navigation for short viewports. */
public record SidePanelLayout(int leftWidth,int rightWidth,int rightX,int panelHeight,int navRow,int navHeight,int navVisible,boolean navPager) {
    public static SidePanelLayout of(int width,int height){return of(width,height,8);}
    public static SidePanelLayout of(int width,int height,int tabs){
        if(tabs<1)throw new IllegalArgumentException("tabs");
        int available=Math.max(2,width-8);
        int left=Math.min(116,Math.max(1,(int)(available*.24)));
        int right=Math.min(246,Math.max(1,(int)(available*.36)));
        int h=Math.min(420,Math.max(1,height-8));
        boolean pager=h<105+tabs*18;
        int visible=pager?Math.max(1,Math.min(tabs,(h-123)/18)):tabs;
        int row=Math.max(4,Math.min(22,(h-105-(pager?18:0))/visible));
        return new SidePanelLayout(left,right,width-4-right,h,row,20+visible*row+(pager?18:0)+85,visible,pager);
    }
}
