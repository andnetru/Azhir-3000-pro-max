package garden;

import java.util.*;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.*;
import net.minecraft.block.entity.ChestBlockEntity;

import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import static net.minecraft.server.command.CommandManager.*;

public final class Sanctuary {
    static final Block SEALED=Registry.register(Registries.BLOCK,Garden.id("sealed"),new Block(AbstractBlock.Settings.copy(Blocks.OBSIDIAN).strength(-1,3600000).luminance(s->5)));
    static final Item KEY=Feast.simple("gold_key",16);
    record Puzzle(ServerWorld world,BlockPos pos,int answer,long expires){}
    static final Map<UUID,Puzzle> puzzles=new HashMap<>();
    static void init(){
        Grove.init();Swarm.init();Orchard.init();
        ServerLifecycleEvents.SERVER_STOPPED.register(s->puzzles.clear());
        UseBlockCallback.EVENT.register((user,world,hand,hit)->{
            BlockPos pos=hit.getBlockPos();
            var state=world.getBlockState(pos);
            if(state.isOf(ExtraItems.ALTAR)){
                if(user instanceof ServerPlayerEntity p) p.sendMessage(Text.literal("§dАлтарь роя §7• §fВстань в малый круг в форме Азура и выпей зелье магической защиты II.\n§7Неловкое зелье → сгусток магии → светокаменная пыль."),false);
                return ActionResult.SUCCESS;
            }
            if(!state.isOf(SEALED))return ActionResult.PASS;
            if(user instanceof ServerPlayerEntity p&&!p.isSpectator()){
                ItemStack key=p.getStackInHand(hand);
                if(key.isOf(KEY)){
                    if(open(p,pos)&&!p.isCreative())key.decrement(1);
                }else{
                    var random=p.getRandom();
                    int a=random.nextBetween(17,63), b=random.nextBetween(12,48), c=random.nextBetween(9,24), d=random.nextBetween(2,8);
                    int kind=random.nextInt(3);
                    int answer=switch(kind){case 0->(a+b)*c-d*d;case 1->a*b-c*d;default->(a+d)*(c-d)+b;};
                    String clue=switch(kind){
                        case 0->"("+a+" + "+b+") × "+c+" − "+d+"²";
                        case 1->a+" × "+b+" − "+c+" × "+d;
                        default->"("+a+" + "+d+") × ("+c+" − "+d+") + "+b;
                    };
                    puzzles.put(p.getUuid(),new Puzzle(p.getServerWorld(),pos,answer,world.getTime()+2400));
                    p.sendMessage(Text.literal("§6Печать на цепях §f"+clue+" = ?\n§7/answer число  •  2 минуты  •  или золотой ключ"),false);
                }
            }
            return ActionResult.SUCCESS;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,environment)->dispatcher.register(literal("answer")
            .then(argument("number",IntegerArgumentType.integer()).executes(ctx->answer(ctx.getSource().getPlayerOrThrow(),IntegerArgumentType.getInteger(ctx,"number"))))));
    }
    static int answer(ServerPlayerEntity p,int n){
        var q=puzzles.remove(p.getUuid());
        if(q==null||q.world!=p.getWorld()||q.expires<p.getWorld().getTime()||p.squaredDistanceTo(q.pos.toCenterPos())>36||p.isSpectator()||!p.isAlive()){
            Garden.msg(p,"Подойди к сундуку и коснись печати.");return 0;
        }
        if(q.answer!=n){Garden.msg(p,"Печать изменилась. Попробуй снова.");return 0;}
        return open(p,q.pos)?1:0;
    }
    static boolean open(ServerPlayerEntity p,BlockPos pos){
        var w=p.getServerWorld();
        if(!w.getBlockState(pos).isOf(SEALED)||!p.canModifyAt(w,pos))return false;
        if(!w.setBlockState(pos,Blocks.CHEST.getDefaultState().with(ChestBlock.FACING,p.getHorizontalFacing().getOpposite())))return false;
        if(!(w.getBlockEntity(pos) instanceof ChestBlockEntity chest))return false;
        var rng=w.getRandom();
        ArrayList<Integer> slots=new ArrayList<>();for(int i=0;i<27;i++)slots.add(i);
        java.util.Collections.shuffle(slots,new java.util.Random(rng.nextLong()));
        Item[] loot={Items.GOLD_INGOT,Items.EMERALD,Items.AMETHYST_SHARD,Items.GLOWSTONE_DUST,Items.GOLDEN_CARROT,ExtraItems.FLOWER,Grove.SAPLING.asItem(),Grove.MOSS.asItem(),Rituals.ESSENCE};
        for(int i=0;i<4;i++)chest.setStack(slots.get(i),new ItemStack(loot[rng.nextInt(loot.length)],rng.nextBetween(1,3)));
        if(rng.nextInt(100)<4)chest.setStack(slots.get(4),new ItemStack(Rituals.DAGGER));
        chest.markDirty();puzzles.remove(p.getUuid());Garden.sound(p,"release");
        w.spawnParticles(net.minecraft.particle.ParticleTypes.END_ROD,pos.getX()+.5,pos.getY()+.8,pos.getZ()+.5,16,.25,.28,.25,.035);
        p.openHandledScreen(chest);return true;
    }
    static void guide(ServerPlayerEntity p){
        var w=p.getServerWorld();
        if(w.getRegistryKey()!=World.OVERWORLD)return;
        var pos=w.locateStructure(TagKey.of(RegistryKeys.STRUCTURE,Garden.id("temples")),p.getBlockPos(),48,false);
        Garden.msg(p,pos==null?"Рой молчит":"Храм роя  •  X "+pos.getX()+"  Z "+pos.getZ());
    }
    public static void drink(ServerPlayerEntity p,ItemStack stack){
        var potion=net.minecraft.potion.PotionUtil.getPotion(stack);
        if(!Garden.active(p)||potion==null||potion!=Rituals.strong)return;
        var w=p.getServerWorld();
        for(BlockPos b:BlockPos.iterate(p.getBlockPos().add(-4,-2,-4),p.getBlockPos().add(4,0,4))){
            if(!w.getBlockState(b).isOf(ExtraItems.ALTAR)||p.squaredDistanceTo(Vec3d.ofBottomCenter(b.up()))>16)continue;
            if(w.getDifficulty()==Difficulty.PEACEFUL||!w.getEntitiesByClass(Swarm.class,new Box(b).expand(64),e->e.king()).isEmpty()){
                Garden.msg(p,"Призыв недоступен");return;
            }
            Swarm.spawn(w,Vec3d.ofBottomCenter(b.up(4)),true);Garden.sound(p,"summon");return;
        }
    }
}
