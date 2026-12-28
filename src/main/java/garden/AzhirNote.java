package garden;

import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.block.*;
import net.minecraft.block.entity.ChestBlockEntity;

import net.minecraft.entity.*;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.registry.*;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraft.particle.ParticleTypes;

final class AzhirNote extends PersistentState {
    static final Type<AzhirNote> TYPE=new Type<>(AzhirNote::new,AzhirNote::new,null);
    final NbtCompound saved;
    final ArrayDeque<BlockPos> checks=new ArrayDeque<>();
    AzhirNote(){this(new NbtCompound());}
    AzhirNote(NbtCompound n){saved=n;}
    public NbtCompound writeNbt(NbtCompound n){return n.copyFrom(saved);}
    static AzhirNote of(ServerWorld w){return w.getPersistentStateManager().getOrCreate(TYPE,"garden_relics");}
    static void init(){
        ServerChunkEvents.CHUNK_LOAD.register((w,c)->{
            if(w.getRegistryKey()==World.OVERWORLD&&!of(w).saved.getBoolean("note"))
                for(var pos:c.getBlockEntityPositions())if(c.getBlockState(pos).getBlock() instanceof ChestBlock)of(w).checks.add(pos);
        });
        ServerTickEvents.END_SERVER_TICK.register(server->{
            ServerWorld w=server.getOverworld();var state=of(w);
            for(int i=0;i<32&&!state.checks.isEmpty();i++)state.inspect(w,state.checks.poll());
        });
    }
    static int free(ChestBlockEntity c,ServerWorld w){
        int start=w.random.nextInt(c.size());
        for(int i=0;i<c.size();i++){int idx=(i+start)%c.size();if(c.getStack(idx).isEmpty())return idx;}
        return -1;
    }
    void inspect(ServerWorld w,BlockPos b){
        if(saved.getBoolean("note")||!w.isChunkLoaded(b)||!(w.getBlockEntity(b) instanceof ChestBlockEntity c))return;
        var table=c.getLootTableId();if(table==null||!table.getPath().startsWith("chests/village/"))return;
        if(!b.isWithinDistance(w.getSpawnPos(),20000))return;
        int slot=free(c,w);
        if(slot<0)return;
        ItemStack sheet=new ItemStack(Items.PAPER);
        sheet.setCustomName(Text.literal("Эта записка добавляет мод на Ажира."));
        c.setStack(slot,sheet);saved.putBoolean("note",true);checks.clear();markDirty();
    }
}
