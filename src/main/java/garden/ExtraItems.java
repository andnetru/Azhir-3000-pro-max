package garden;

import java.util.*;
import net.minecraft.block.*;

import net.minecraft.entity.*;
import net.minecraft.entity.attribute.*;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

import static garden.Feast.*;
final class ExtraItems {
    static void init(){}
    static final Item CHARM=add("swarm_charm",new Charm());
    static final Item CROWN=simple("royal_sting",16);
    static final NightBloom FLOWER_BLOCK=NightBloom.create("nightbloom",false),CARPET=NightBloom.create("petals",true);
    static final Item FLOWER=add("nightbloom",new BlockItem(FLOWER_BLOCK,new Item.Settings().maxCount(16)));
    static final Item PETALS=add("petals",new BlockItem(CARPET,new Item.Settings()));
    static final Block ALTAR=Registry.register(Registries.BLOCK,Garden.id("swarm_altar"),new Block(AbstractBlock.Settings.copy(Blocks.REINFORCED_DEEPSLATE).strength(-1,3600000).luminance(s->12)));
    static final Item ALTAR_ITEM=add("swarm_altar",new BlockItem(ALTAR,new Item.Settings()));
    static class Charm extends Item {
        Charm(){super(new Settings().maxCount(1).rarity(Rarity.RARE));}
        @Override public TypedActionResult<ItemStack> use(World w,PlayerEntity player,Hand h){
            ItemStack held=player.getStackInHand(h);
            if(player instanceof ServerPlayerEntity p){
                if(p.isSneaking()){Sanctuary.guide(p);return TypedActionResult.success(held);}
                var s=Rituals.state(p);
                if(p.hasVehicle()||p.isFallFlying()||s.used!=0||s.flight!=0||Garden.cannotEat(p))return TypedActionResult.fail(held);
                s.charm=true;s.used=1;s.stealth=0;s.praying=false;
                Rituals.effect(p,StatusEffects.WEAKNESS,400,5);
                p.getItemCooldownManager().set(this,1200);
            }
            return TypedActionResult.success(held,w.isClient);
        }
    }
}
