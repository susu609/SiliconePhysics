package net.susu609.siliconephysics.softbody.collision;

/** Bounded source samples and contact refresh cadence. Target triangles remain complete. */
public record CollisionBudget(int nodes,int faces,int temporalSamples,int refreshes,int worldContacts) {
    public static final CollisionBudget FULL=new CollisionBudget(Integer.MAX_VALUE,Integer.MAX_VALUE,3,Integer.MAX_VALUE,128);
    public static CollisionBudget adaptive(double size,int nodeCount){
        return size>8||nodeCount>256?new CollisionBudget(32,24,1,1,64):new CollisionBudget(64,48,3,2,96);
    }
    public boolean refresh(int iteration,int iterations){
        return iteration==0||refreshes>1&&iteration%Math.max(1,(int)Math.ceil(iterations/(double)refreshes))==0;
    }
    public static int stride(int count,int limit){return Math.max(1,(int)Math.ceil(count/(double)limit));}
}
