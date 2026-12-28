package garden;

import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.block.Blocks;
import net.minecraft.entity.*;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.damage.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.potion.*;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.*;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import net.minecraft.util.hit.*;

public final class Core {
    static final Map<ServerWorld,Map<BlockPos,Long>> shields=new HashMap<>();
    static final Map<ServerPlayerEntity,Long> grace=new WeakHashMap<>();
    static void init(){
        FabricBrewingRecipeRegistry.registerPotionRecipe(Potions.AWKWARD,Ingredient.ofItems(Items.AMETHYST_SHARD),Garden.AZURA_HASTE_POTION);
        UseItemCallback.EVENT.register(Feast::useFood);
        PlayerBlockBreakEvents.BEFORE.register((w,p,pos,b,be)->!protectedAt(w,pos));
        AttackBlockCallback.EVENT.register((p,w,h,pos,dir)->protectedAt(w,pos)?ActionResult.FAIL:ActionResult.PASS);
        ServerLifecycleEvents.SERVER_STOPPED.register(server->{shields.clear();grace.clear();});
        ServerTickEvents.END_SERVER_TICK.register(server->shields.forEach((w,map)->map.values().removeIf(t->t<=w.getTime())));
    }
    public static boolean blocked(PlayerEntity p){return Garden.EXTRA&&Rituals.blocked(p);}
    public static float multiplier(LivingEntity e,DamageSource d){
        if(!d.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)&&grace.getOrDefault(e,0L)>e.getWorld().getTime())return 0;
        return Garden.EXTRA?Rituals.multiplier(e,d):1;
    }
    public static boolean revive(ServerPlayerEntity p,DamageSource d){return Garden.EXTRA&&Rituals.revive(p,d);}
    public static boolean protectedAt(World w,BlockPos pos){
        return w instanceof ServerWorld sw && shields.containsKey(sw) && shields.get(sw).containsKey(pos);
    }
    static void guard(ServerWorld w,Vec3d at,int ticks){
        BlockPos center=BlockPos.ofFloored(at.add(0,-.05,0));
        Map<BlockPos,Long> map=shields.computeIfAbsent(w,k->new HashMap<>());
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)
            map.merge(center.add(x,0,z),w.getTime()+ticks,Math::max);
    }
    static void returned(ServerPlayerEntity p,Vec3d home){
        guard(p.getServerWorld(),home,40);grace.put(p,p.getWorld().getTime()+20);
    }
    public static void onMeal(ServerPlayerEntity p,ItemStack stack){
        var power=Garden.powers.get(p.getUuid());
        if(power!=null&&!stack.isOf(Feast.BIG))power.meals=0;
        Feast.freshMeal(p,stack);
    }
    static void effect(LivingEntity e,StatusEffect t,int duration,int level){
        e.addStatusEffect(new StatusEffectInstance(t,duration,level-1,false,false,true));
    }

    public static void save(PlayerEntity p,NbtCompound n){if(Garden.EXTRA)Rituals.save(p,n);}
    public static void load(PlayerEntity p,NbtCompound n){if(Garden.EXTRA)Rituals.load(p,n);}
    public static boolean praying(PlayerEntity p){return Garden.EXTRA&&Rituals.praying(p);}
}
