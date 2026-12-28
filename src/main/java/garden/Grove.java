package garden;

import java.util.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.*;

final class Grove extends Block {
    static Block add(String name,Block b){
        Registry.register(Registries.BLOCK,Garden.id(name),b);
        Feast.add(name,new BlockItem(b,new Item.Settings()));return b;
    }
    static final Block MOSS=add("dusk_moss",new Grove(false)),SAPLING=add("dusk_sapling",new Grove(true)),
        LOG=add("dusk_log",new PillarBlock(Settings.copy(Blocks.OAK_LOG))),
        LEAVES=add("dusk_leaves",new Block(Settings.create().strength(.2f).sounds(net.minecraft.sound.BlockSoundGroup.AZALEA_LEAVES).nonOpaque()));
    static final Item CAN=Feast.add("water_can",new Item(new Item.Settings().maxDamage(64))),
        PRUNER=Feast.add("pruner",new Item(new Item.Settings().maxDamage(128)));
    final boolean tree;
    Grove(boolean tree){
        super((tree?Settings.copy(Blocks.OAK_SAPLING).noCollision():Settings.copy(Blocks.MOSS_BLOCK)).ticksRandomly());
        this.tree=tree;
    }
    @Override public boolean canPlaceAt(BlockState s,WorldView w,BlockPos b){return !tree||w.getBlockState(b.down()).isOf(MOSS);}
    @Override public BlockState getStateForNeighborUpdate(BlockState s,Direction face,BlockState n,WorldAccess w,BlockPos pos,BlockPos neighbor){
        return tree&&face==Direction.DOWN&&!canPlaceAt(s,w,pos)?Blocks.AIR.getDefaultState():s;
    }
    @Override public void randomTick(BlockState s,ServerWorld w,BlockPos b,Random r){
        if(w.getLightLevel(b.up())<8)return;
        if(tree){if(r.nextInt(6)==0)grow(w,b);return;}
        spread(w,b,3);
    }
    static boolean spread(ServerWorld w,BlockPos b,int tries){
        var r=w.getRandom();boolean changed=false;
        for(int i=0;i<tries;i++){
            var q=b.add(r.nextBetween(-2,2),r.nextBetween(-1,1),r.nextBetween(-2,2));
            if(!w.isChunkLoaded(q)||!w.isAir(q.up()))continue;
            BlockState ground=w.getBlockState(q);
            if(ground.isOf(Blocks.DIRT)||ground.isOf(Blocks.GRASS_BLOCK)||ground.isOf(Blocks.MOSS_BLOCK)){
                w.setBlockState(q,MOSS.getDefaultState());changed=true;
            }else if(ground.isOf(MOSS)&&r.nextInt(9)==0){
                w.setBlockState(q.up(),(r.nextInt(10)==0?SAPLING:ExtraItems.FLOWER_BLOCK).getDefaultState());changed=true;
            }
        }
        return changed;
    }
    static boolean grow(ServerWorld w,BlockPos b){
        if(!w.getBlockState(b.down()).isOf(MOSS))return false;
        int h=w.getRandom().nextBetween(12,17);
        Map<BlockPos,Block> plan=new LinkedHashMap<>();
        for(int i=0;i<=h;i++){
            plan.put(b.up(i),LOG);
            if(i<h*.57)for(var d:Direction.Type.HORIZONTAL)plan.put(b.up(i).offset(d),LOG);
        }
        for(int j=0;j<=7;j++){
            double a=2.4*j;
            int len=j==7?0:4;
            BlockPos center=b.up(h);
            for(int i=0;i<=len;i++){
                center=b.add((int)Math.round(i*Math.cos(a)),j==7?h:h-8+j%4+i,(int)Math.round(i*Math.sin(a)));
                plan.put(center,LOG);plan.put(center.down(),LOG);
            }
            for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)for(int y=-2;y<=2;y++){
                if(x*x+z*z+2*y*y>10+w.getRandom().nextInt(4))continue;
                plan.putIfAbsent(center.add(x,y,z),LEAVES);
            }
        }
        for(var q:plan.keySet()){
            if(!w.isChunkLoaded(q)||!w.isInBuildLimit(q))return false;
            BlockState old=w.getBlockState(q);
            if(!old.isAir()&&!old.isOf(SAPLING)&&!old.isOf(LEAVES)&&!old.isOf(ExtraItems.FLOWER_BLOCK)&&!old.isOf(Blocks.SHORT_GRASS))return false;
        }
        plan.forEach((q,block)->w.setBlockState(q,block.getDefaultState(),Block.NOTIFY_LISTENERS));return true;
    }
    static void init(){
        UseBlockCallback.EVENT.register((p,world,hand,hit)->{
            BlockPos b=hit.getBlockPos();var s=world.getBlockState(b);var stack=p.getStackInHand(hand);
            boolean clip=stack.isOf(PRUNER)&&(s.isOf(LEAVES)||s.isOf(ExtraItems.FLOWER_BLOCK));
            boolean water=stack.isOf(CAN);
            if(!clip&&(!(water||stack.isOf(Items.BONE_MEAL))||!(s.isOf(MOSS)||s.isOf(SAPLING)||s.isOf(ExtraItems.FLOWER_BLOCK))))return ActionResult.PASS;
            if(p.isSpectator()||!p.canModifyAt(world,b)||!p.canModifyBlocks())return ActionResult.FAIL;
            if(world instanceof ServerWorld w){
                if(clip){
                    if(!net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(w,p,b,s,null))return ActionResult.FAIL;
                    w.breakBlock(b,false,p);
                    Block.dropStack(w,b,s.isOf(LEAVES)?new ItemStack(SAPLING):new ItemStack(ExtraItems.PETALS,4));
                }else if(s.isOf(SAPLING)){
                    if(!grow(w,b)){p.sendMessage(net.minecraft.text.Text.literal("Для кроны нужно больше свободного места"),true);return ActionResult.FAIL;}
                }else if(s.isOf(MOSS)){
                    if(!spread(w,b,48))return ActionResult.FAIL;
                }else Block.dropStack(w,b,new ItemStack(ExtraItems.FLOWER));
                w.syncWorldEvent(1505,b,0);
                if(!p.isCreative()){
                    if(clip||water)stack.damage(1,p,user->user.sendToolBreakStatus(hand));
                    else stack.decrement(1);
                }
            }
            return ActionResult.SUCCESS;
        });
    }
}
