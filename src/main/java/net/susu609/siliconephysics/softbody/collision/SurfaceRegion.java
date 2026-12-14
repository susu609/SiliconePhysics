package net.susu609.siliconephysics.softbody.collision;

import java.util.*;

/** Cached lattice boundary topology; no duplicate overlay colliders. */
public record SurfaceRegion(String id,Group group,List<Integer> nodes,List<Triangle> triangles,Set<Integer> jointNodes) {
    public enum Group { LEFT_ARM, RIGHT_ARM, LEFT_OUTER, RIGHT_OUTER, HEAD, TORSO, LEFT_LEG, RIGHT_LEG, LEFT_INNER, RIGHT_INNER, OTHER }
    public record Triangle(int a,int b,int c){public int[] ids(){return new int[]{a,b,c};}}
    public SurfaceRegion(String id,Group group,List<Integer> nodes,List<Triangle> triangles){this(id,group,nodes,triangles,Set.of());}
    public SurfaceRegion {Objects.requireNonNull(id);Objects.requireNonNull(group);nodes=List.copyOf(nodes);triangles=List.copyOf(triangles);jointNodes=Set.copyOf(jointNodes);}
    public static SurfaceRegion grid(String id,Group group,int start,int nx,int ny,int nz){
        if(start<0||nx<2||ny<2||nz<2)throw new IllegalArgumentException("invalid surface grid");
        int[] n={nx,ny,nz};List<Integer> nodes=new ArrayList<>();List<Triangle> faces=new ArrayList<>();Set<Integer> joint=new HashSet<>();
        for(int z=0;z<nz;z++)for(int y=0;y<ny;y++)for(int x=0;x<nx;x++){
            int index=start+(z*ny+y)*nx+x;
            if(x==0||x==nx-1||y==0||y==ny-1||z==0||z==nz-1)nodes.add(index);
            if(limb(group)&&y==(group==Group.HEAD?ny-1:0))joint.add(index);
        }
        for(int axis=0;axis<3;axis++)for(int side=0;side<2;side++){
            int u=(axis+1)%3,v=(axis+2)%3;
            for(int i=0;i<n[u]-1;i++)for(int j=0;j<n[v]-1;j++){
                int[] q=new int[3];q[axis]=side*(n[axis]-1);q[u]=i;q[v]=j;int a=index(q,start,nx,ny);
                q[u]++;int b=index(q,start,nx,ny);q[v]++;int c=index(q,start,nx,ny);q[u]--;int d=index(q,start,nx,ny);
                if(side==1){faces.add(new Triangle(a,b,c));faces.add(new Triangle(a,c,d));}
                else{faces.add(new Triangle(a,c,b));faces.add(new Triangle(a,d,c));}
            }
        }
        return new SurfaceRegion(id,group,nodes,faces,joint);
    }
    private static int index(int[] q,int start,int nx,int ny){return start+(q[2]*ny+q[1])*nx+q[0];}
    public static boolean limb(Group g){return g==Group.HEAD||g==Group.LEFT_ARM||g==Group.RIGHT_ARM||g==Group.LEFT_LEG||g==Group.RIGHT_LEG;}
    public static boolean chest(Group g){return g==Group.LEFT_OUTER||g==Group.RIGHT_OUTER||g==Group.LEFT_INNER||g==Group.RIGHT_INNER;}
    private static boolean left(Group g){return g==Group.LEFT_OUTER||g==Group.LEFT_INNER;}
    public boolean collides(SurfaceRegion other){
        Group b=other.group;
        if(id.equals(other.id)||group==b||group==Group.OTHER||b==Group.OTHER)return false;
        if(chest(group)&&chest(b))return left(group)!=left(b);
        if(group==Group.TORSO&&chest(b)||b==Group.TORSO&&chest(group))return false;
        return true;
    }
    /** Only sample the distal limb toward torso, never the attached joint patch in reverse. */
    public boolean sampleAgainst(SurfaceRegion other,int[] ids,double[] weights){
        if(group==Group.TORSO&&limb(other.group))return false;
        if(other.group!=Group.TORSO||!limb(group))return true;
        double joint=0;for(int i=0;i<ids.length;i++)if(jointNodes.contains(ids[i]))joint+=weights[i];
        return joint<.5;
    }
}
