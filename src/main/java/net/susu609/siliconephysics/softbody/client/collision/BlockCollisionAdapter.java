package net.susu609.siliconephysics.softbody.client.collision;

import java.util.*;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.AABB;
import net.susu609.siliconephysics.softbody.core.Vec3;
import net.susu609.siliconephysics.softbody.collision.*;
import net.susu609.siliconephysics.softbody.client.adapter.VanillaModelAdapter;

/** Minecraft bridge: remove camera/dispatcher transforms, then use actual voxel collision boxes. */
public final class BlockCollisionAdapter {
    private BlockCollisionAdapter(){}
    public static CollisionFrame frame(AbstractClientPlayer player,float partial,PoseStack stack,Matrix4f entry){
        var pos=player.getPosition(partial);
        var renderer=Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        var offset=renderer.getRenderOffset(player,partial);
        Vec3 world=new Vec3(pos.x+offset.x,pos.y+offset.y,pos.z+offset.z);
        Matrix4f local=new Matrix4f(entry).invert().mul(stack.last().pose());
        Vec3 p=VanillaModelAdapter.transform(local,Vec3.ZERO);
        return new CollisionFrame(world.add(p),
            VanillaModelAdapter.transform(local,new Vec3(1,0,0)).sub(p),
            VanillaModelAdapter.transform(local,new Vec3(0,1,0)).sub(p),
            VanillaModelAdapter.transform(local,new Vec3(0,0,1)).sub(p));
    }
    public static List<BlockSweep.Box> boxes(AbstractClientPlayer player,Vec3[] nodes,Vec3[] targets,
                                              CollisionFrame old,CollisionFrame now){
        double x0=Double.POSITIVE_INFINITY,y0=x0,z0=x0,x1=-x0,y1=x1,z1=x1;
        for(int i=0;i<nodes.length;i++)for(Vec3 p:new Vec3[]{old.world(nodes[i]),now.world(nodes[i]),now.world(targets[i])}){
            x0=Math.min(x0,p.x());y0=Math.min(y0,p.y());z0=Math.min(z0,p.z());
            x1=Math.max(x1,p.x());y1=Math.max(y1,p.y());z1=Math.max(z1,p.z());
        }
        if(!Double.isFinite(x0+y0+z0+x1+y1+z1)||x1-x0>8||y1-y0>8||z1-z0>8)return List.of();
        var query=new AABB(x0,y0,z0,x1,y1,z1).inflate(.35);
        List<BlockSweep.Box> out=new ArrayList<>();
        for(var shape:player.level().getBlockCollisions(player,query)){
            for(AABB b:shape.toAabbs()){
                if(b.getXsize()>0&&b.getYsize()>0&&b.getZsize()>0)
                    out.add(new BlockSweep.Box(new Vec3(b.minX,b.minY,b.minZ),new Vec3(b.maxX,b.maxY,b.maxZ)));
                if(out.size()>=128)return List.copyOf(out);
            }
        }
        return List.copyOf(out);
    }
}
