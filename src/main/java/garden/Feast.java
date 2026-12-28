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

public final class Feast {
    static final String HEAVY="dg.azhir";
    static final List<Item> ITEMS=new ArrayList<>();
    static Item add(String name,Item item){
        ITEMS.add(item);
        return Registry.register(Registries.ITEM,Garden.id(name),item);
    }
    static Item simple(String name,int max){return add(name,new Item(new Item.Settings().maxCount(max)));}
    static final Item WING=add("wing",new Item(new Item.Settings().food(new FoodComponent.Builder().hunger(1).saturationModifier(.25f).snack().build())));
    static final Item PAPER=simple("carton",16),LARGE=simple("large_carton",16),HALF=simple("half_carton",1);
    static final Item BUCKET=add("wing_bucket",new Meal(1)), BOX=add("wing_carton",new Meal(2)), BIG=add("feast",new Meal(3));
    public static final Item BURGER=add("burger",new Headwear()), ROD=add("lure",new Headwear()), HAT=add("azhir_hat",new Headwear());
    public static final Item RITUAL_HAT=add("ritual_hat",new Headwear());
    public static boolean runningGolem(ServerPlayerEntity p){
        var power=Garden.powers.get(p.getUuid());
        return power!=null&&power.giant&&!wide(p)&&p.isSprinting();
    }
    static void init(){
        if(Garden.EXTRA)ExtraItems.init();
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries->ITEMS.forEach(entries::add));
    }
    static class Headwear extends Item implements Equipment{
        Headwear(){super(new Settings().maxCount(1));}
        public EquipmentSlot getSlotType(){return EquipmentSlot.HEAD;}
        @Override public TypedActionResult<ItemStack> use(World w,PlayerEntity p,Hand h){return equipAndSwap(this,w,p,h);}
    }
    static class Meal extends Item {
        final int tier;
        Meal(int tier){
            super(new Settings().maxCount(1).food(new FoodComponent.Builder().hunger(tier==3?20:16).saturationModifier(0).alwaysEdible().build()));
            this.tier=tier;
        }
        @Override public int getMaxUseTime(ItemStack stack){return 100*tier;}
        @Override public ItemStack finishUsing(ItemStack stack,World world,LivingEntity user){
            if(user instanceof PlayerEntity player&&Garden.cannotEat(player))return stack;
            ItemStack result=super.finishUsing(stack,world,user);
            if(user instanceof ServerPlayerEntity p){
                if(tier==2){
                    Core.effect(p,StatusEffects.REGENERATION,100,3);
                    Core.effect(p,StatusEffects.RESISTANCE,400,1);
                }else if(tier==3){
                    p.getHungerManager().setFoodLevel(20);
                    p.getHungerManager().add(20,1);
                    // Vanilla stores the weaker effect underneath the stronger one. Both count down.
                    Core.effect(p,StatusEffects.REGENERATION,120,5);
                    Core.effect(p,StatusEffects.REGENERATION,40,10);
                    Core.effect(p,StatusEffects.RESISTANCE,200,2);
                    Power power=Garden.powers.get(p.getUuid());
                    if(power!=null&&power.combat&&Garden.bare(p)&&!full(p)){
                        if(++power.meals>=3){
                            p.addCommandTag(HEAVY);power.meals=0;Garden.vitality(p,true);p.setHealth(p.getMaxHealth());
                            Garden.msg(p,"Ажир");
                            Garden.sound(p,"wake");
                        }else Garden.msg(p,"Большие ведёрки • "+power.meals+" / 3");
                    }
                }
            }
            if(tier==1&&result.isEmpty())return new ItemStack(Items.BUCKET);
            return result;
        }
    }
    // The client receives the form in GardenClient.View, not the server's command tags.
    static java.util.function.Predicate<PlayerEntity> canSnackClient=p->false;
    static final net.minecraft.registry.tag.TagKey<Item> FRESH=net.minecraft.registry.tag.TagKey.of(
        RegistryKeys.ITEM,Garden.id("fresh_food"));

    static TypedActionResult<ItemStack> useFood(PlayerEntity p,World w,Hand hand){
        ItemStack food=p.getStackInHand(hand);
        if(Core.blocked(p)||food.isFood()&&Garden.cannotEat(p))return TypedActionResult.fail(food);
        if(!p.isSpectator()&&food.isFood()&&food.isIn(FRESH)&&!p.canConsume(false)
                &&(w.isClient?canSnackClient.test(p):wide(p))){
            p.setCurrentHand(hand);
            // Fabric sends the item-use packet only on client SUCCESS.
            return TypedActionResult.success(food,w.isClient);
        }
        return TypedActionResult.pass(food);
    }
    static void freshMeal(ServerPlayerEntity p,ItemStack food){
        if(!wide(p)||!food.isFood()||!food.isIn(FRESH))return;
        p.removeCommandTag(HEAVY);
        if(head(p,HAT)){
            ItemStack hat=p.getEquippedStack(EquipmentSlot.HEAD);
            p.equipStack(EquipmentSlot.HEAD,ItemStack.EMPTY);
            p.getInventory().offerOrDrop(hat);
        }
        Power power=Garden.powers.get(p.getUuid());
        if(power!=null){
            power.meals=power.runTicks=0;
            if(power.hadLure){
                clearBoost(p);
                power.hadLure=false;
            }
        }
        stop(p);
        Garden.vitality(p,Garden.active(p));
        if(power!=null&&Garden.active(p))power.sync();
        Garden.msg(p,"Форма Ажира снята");
        Garden.sound(p,"release");
    }
    private static void clearBoost(ServerPlayerEntity p){
        var effect=p.getStatusEffect(StatusEffects.SPEED);
        if(effect!=null&&effect.getAmplifier()==9&&effect.getDuration()<=20)p.removeStatusEffect(StatusEffects.SPEED);
    }
    static boolean full(PlayerEntity p){return p.getCommandTags().contains(HEAVY);}
    static boolean head(PlayerEntity p,Item item){return p.getEquippedStack(EquipmentSlot.HEAD).isOf(item);}
    public static boolean wide(PlayerEntity p){return full(p)||head(p,HAT);}
    static boolean boosted(Power pow){return !pow.giant&&wide(pow.p)&&head(pow.p,ROD);}
    static boolean flower(Power pow){return Garden.EXTRA&&pow!=null&&pow.combat&&Garden.bare(pow.p)&&pow.p.getOffHandStack().isOf(ExtraItems.FLOWER);}
    public static float defend(PlayerEntity p,float amount){
        return flower(Garden.powers.get(p.getUuid()))?amount*.95f:amount;
    }
    static float attack(Power pow,float base){
        if(boosted(pow))return 1;
        return base*(flower(pow)?1.10f:1f);
    }
    static int cooldown(Power pow,int ticks){return wide(pow.p)?ticks*2:ticks;}
    static final UUID MASS=UUID.fromString("fe69bfc8-3214-467c-9aaa-330e87b254b9");
    static final Identifier WIDTH=Garden.id("width");
    static void stop(ServerPlayerEntity p){
        var speed=p.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if(speed!=null)speed.removeModifier(MASS);
        ((FlightForm)p).garden$width(1);
    }
    static void tick(Power power){
        var p=power.p;
        boolean wide=wide(p), fast=boosted(power);
        float width=wide?(power.giant?4.6f:2.45f):1;
        ((FlightForm)p).garden$width(width);
        var speed=p.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if(speed!=null){
            double factor=wide&&!fast?(power.giant?.14:.5)/4.317:
                power.giant?(p.isSprinting()?1.10:2.25/4.317):1;
            var old=speed.getModifier(MASS);
            if(old!=null&&(factor==1||(!wide&&Math.abs(old.getValue()+1-factor)>.00001))){
                speed.removeModifier(MASS);
                old=null;
            }
            if(factor!=1&&old==null)speed.addTemporaryModifier(new EntityAttributeModifier(MASS,"Guardian mass",factor-1,EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
            if(wide&&!fast){
                p.setSprinting(false);
                // Preserve potion durations and offset ordinary walking bonuses while burdened.
                double actual=wide?speed.getValue():0;
                double target=.1*factor;
                if(actual>0&&Math.abs(actual-target)>.00001){
                    double current=1+speed.getModifier(MASS).getValue();
                    speed.removeModifier(MASS);
                    speed.addTemporaryModifier(new EntityAttributeModifier(MASS,"Azhir mass",current*target/actual-1,EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
                }
            }
        }
        if(fast){
            Core.effect(p,StatusEffects.SPEED,20,10);
            if(power.previous!=null&&p.squaredDistanceTo(power.previous)>.00025&&!p.hasVehicle()&&!p.isCreative()&&++power.runTicks>=10){
                power.runTicks=0;
                if(p.getHealth()>5)p.setHealth(p.getHealth()-5);else p.damage(p.getDamageSources().generic(),Float.MAX_VALUE);
            }
        }else if(power.hadLure)clearBoost(p);
        power.previous=p.getPos();power.hadLure=fast;
        if(flower(power)&&++power.bloomTicks>=600){
            power.bloomTicks=0;
            if(!p.isCreative())p.getOffHandStack().decrement(1);
            Garden.sound(p,"seed");
        }
    }
    public static void payJump(ServerPlayerEntity p){
        if(!wide(p)||p.isCreative()||p.isSpectator()||p.hasVehicle()||p.isClimbing()||p.getAbilities().flying||p.isTouchingWater())return;
        var food=p.getHungerManager();
        float left=food.getSaturationLevel()-1;
        if(left<0&&food.getFoodLevel()>0){
            food.setFoodLevel(food.getFoodLevel()-1);
            left+=1;
        }
        food.setSaturationLevel(Math.max(0,Math.min(food.getFoodLevel(),left)));
    }
    static void crush(Power power){
        var p=power.p;var w=power.level;
        if(!wide(p)||!power.giant||!p.canModifyBlocks())return;
        BlockPos center=BlockPos.ofFloored(p.getPos().add(0,-.05,0));
        ItemStack tool=new ItemStack(Items.DIAMOND_PICKAXE);
        for(BlockPos b:BlockPos.iterate(center.add(-2,0,-2),center.add(2,0,2))){
            if(b.getSquaredDistance(center)>5||!p.canModifyAt(w,b)||!w.getWorldBorder().contains(b)||Core.protectedAt(w,b))continue;
            BlockState s=w.getBlockState(b);
            float strength=s.getHardness(w,b);
            if(s.isAir()||s.hasBlockEntity()||!s.getFluidState().isEmpty()||strength<0||strength>5||s.isOf(Blocks.REINFORCED_DEEPSLATE))continue;
            BlockPos pos=b.toImmutable();
            if(!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(w,p,pos,s,null))continue;
            if(w.breakBlock(pos,false,p)){
                Block.dropStacks(s,w,pos,null,p,tool);
                PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(w,p,pos,s,null);
            }
        }
    }
}
