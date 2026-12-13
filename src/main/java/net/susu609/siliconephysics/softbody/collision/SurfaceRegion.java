package net.susu609.siliconephysics.softbody.collision;

import java.util.*;

/** Cached oriented lattice boundary topology. Overlay and Inner regions are excluded by policy. */
public record SurfaceRegion(String id,Group group,List<Integer> nodes,List<Triangle> triangles) {
    public enum Group { LEFT_ARM, RIGHT_ARM, LEFT_OUTER, RIGHT_OUTER, OTHER }
    public record Triangle(int a,int b,int c){public int[] ids(){return new int[]{a,b,c};}}
    public SurfaceRegion {Objects.requireNonNull(id);Objects.requireNonNull(group);nodes=List.copyOf(nodes);triangles=List.copyOf(triangles);}
    public static SurfaceRegion grid(String id,Group group,int start,int nx,int ny,int nz){
        if(start<0||nx<2||ny<2||nz<2)throw new IllegalArgumentException("invalid surface grid");
        int[] n={nx,ny,nz};List<Integer> nodes=new ArrayList<>();List<Triangle> faces=new ArrayList<>();
        for(int z=0;z<nz;z++)for(int y=0;y<ny;y++)for(int x=0;x<nx;x++)
            if(x==0||x==nx-1||y==0||y==ny-1||z==0||z==nz-1)nodes.add(start+(z*ny+y)*nx+x);
        for(int axis=0;axis<3;axis++)for(int side=0;side<2;side++){
            int u=(axis+1)%3,v=(axis+2)%3;
            for(int i=0;i<n[u]-1;i++)for(int j=0;j<n[v]-1;j++){
                int[] q=new int[3];q[axis]=side*(n[axis]-1);q[u]=i;q[v]=j;int a=index(q,start,nx,ny);
                q[u]++;int b=index(q,start,nx,ny);q[v]++;int c=index(q,start,nx,ny);q[u]--;int d=index(q,start,nx,ny);
                if(side==1){faces.add(new Triangle(a,b,c));faces.add(new Triangle(a,c,d));}
                else{faces.add(new Triangle(a,c,b));faces.add(new Triangle(a,d,c));}
            }
        }
        return new SurfaceRegion(id,group,nodes,faces);
    }
    private static int index(int[] q,int start,int nx,int ny){return start+(q[2]*ny+q[1])*nx+q[0];}
    private static boolean arm(Group g){return g==Group.LEFT_ARM||g==Group.RIGHT_ARM;}
    private static boolean outer(Group g){return g==Group.LEFT_OUTER||g==Group.RIGHT_OUTER;}
    public boolean collides(SurfaceRegion other){
        return !id.equals(other.id)&&(arm(group)&&outer(other.group)||outer(group)&&arm(other.group)||outer(group)&&outer(other.group)&&group!=other.group);
    }
}
