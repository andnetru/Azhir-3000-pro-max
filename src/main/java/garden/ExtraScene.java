package garden;

import java.util.*;
import net.fabricmc.api.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.particle.ParticleTypes;

@Environment(EnvType.CLIENT)
final class ExtraScene {
    static final List<BlockPos> flowers=new ArrayList<>();
    static void init(){
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(),ExtraItems.FLOWER_BLOCK,ExtraItems.CARPET,Grove.SAPLING,Grove.LEAVES);
        for(var type:List.of(Swarm.KING,Swarm.DRONE))
            EntityRendererRegistry.register(type,context->new EntityRenderer<Swarm>(context){
                public Identifier getTexture(Swarm e){return Garden.id("textures/carapace.png");}
            });
        ClientTickEvents.END_CLIENT_TICK.register(c->{
            if(c.world==null||c.player==null){flowers.clear();return;}
            if(c.world.getTime()%10!=0)return;
            flowers.clear();
            BlockPos center=c.player.getBlockPos();
            for(BlockPos b:BlockPos.iterate(center.add(-12,-6,-12),center.add(12,6,12))){
                if(c.world.getBlockState(b).getBlock() instanceof NightBloom){
                    flowers.add(b.toImmutable());
                    if(flowers.size()>=256)break;
                }
            }
        });
    }
    static void scene(Guardian g){
        var w=g.context.world();
        for(Swarm insect:w.getEntitiesByClass(Swarm.class,new Box(g.cam,g.cam).expand(80),e->e.isAlive()&&!e.isInvisible()))g.insect(insect);
        for(BlockPos pos:flowers){
            if(pos.getSquaredDistance(g.cam)>196)continue;
            var state=w.getBlockState(pos);
            if(!(state.getBlock() instanceof NightBloom flower))continue;
            Vec3d core=Vec3d.ofBottomCenter(pos);
            if(!flower.layered)g.glow(core.add(0,.71,0),.74+.044*Math.sin(g.t*3),0xbb51ff,117);
            else for(int i=0;i<4;i++)if((state.get(NightBloom.MASK)&(1<<i))!=0)
                g.glow(core.add(i<2?.24:-.24,.106,i==1||i==2?.24:-.24),.32,0xc15aff,79);
        }
    }
}
