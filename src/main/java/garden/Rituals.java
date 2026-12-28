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

public final class Rituals {
    static final int STAB_CD=600, HIDE_CD=700, RITUAL_CD=1000;
    static final Identifier SYNC=Garden.id("rites_v2");
    public static final Item DAGGER=Registry.register(Registries.ITEM,Garden.id("dagger"),new Item(new Item.Settings().maxCount(1).rarity(Rarity.RARE)));
    static final Item ESSENCE=Registry.register(Registries.ITEM,Garden.id("essence"),new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));
    public static final StatusEffect WARD=Registry.register(Registries.STATUS_EFFECT,Garden.id("ward"),new StatusEffect(StatusEffectCategory.BENEFICIAL,0x985ceb){});
    static final Map<UUID,State> all=new HashMap<>();
    static final Map<LivingEntity,Freeze> frozen=new HashMap<>();
    record Freeze(Vec3d at,World world,long end){}
    static final class State {
        int meter,stab,hide,flight,ritual,stealth,used,wind,grace,flash;
        boolean praying,dash,charm,visible;
        int prayerTicks,etch,slash;
        float heading;
        BlockPos site;
        Vec3d origin;
        void endEtch(){etch=0;site=null;origin=null;}
        BlockPos seal;
        String dim="";
        float health=-1;
        boolean empty(){return meter+stab+hide+flight+ritual+stealth+used+wind+grace==0 && seal==null;}
        boolean here(ServerPlayerEntity p){return seal!=null && dim.equals(p.getWorld().getRegistryKey().getValue().toString());}
        boolean near(ServerPlayerEntity p){return here(p)&&seal.isWithinDistance(p.getPos(),3.5);}
        void land(){
            flight=Balance.cooldown(used);used=0;charm=false;
        }
        void cancel(){ if(used>0)land(); praying=false;wind=stealth=slash=0;endEtch(); }
    }
    static State state(PlayerEntity p){return all.computeIfAbsent(p.getUuid(),u->new State());}
    public static void save(PlayerEntity p,NbtCompound root){
        State s=all.get(p.getUuid());if(s==null)return;
        NbtCompound n=new NbtCompound();
        n.putIntArray("timers",new int[]{s.meter,s.stab,s.hide,s.used>0?Balance.cooldown(s.used):s.flight,s.ritual});
        if(s.seal!=null){n.putLong("seal",s.seal.asLong());n.putString("world",s.dim);n.putFloat("heading",s.heading);}
        root.put("DuskRites",n);
    }
    public static void load(PlayerEntity p,NbtCompound root){
        if(!root.contains("DuskRites"))return;
        NbtCompound n=root.getCompound("DuskRites");int[] a=n.getIntArray("timers");
        if(a.length!=5)return;
        State s=new State();s.meter=a[0];s.stab=a[1];s.hide=a[2];s.flight=a[3];s.ritual=a[4];
        if(n.contains("seal")){s.seal=BlockPos.fromLong(n.getLong("seal"));s.dim=n.getString("world");s.heading=n.getFloat("heading");}
        all.put(p.getUuid(),s);
    }
    static Potion strong;
    static void init(){
        var first=Registry.register(Registries.POTION,Garden.id("ward"),new Potion(new StatusEffectInstance(WARD,3600)));
        var second=strong=Registry.register(Registries.POTION,Garden.id("strong_ward"),new Potion(new StatusEffectInstance(WARD,1800,1)));

            FabricBrewingRecipeRegistry.registerPotionRecipe(Potions.AWKWARD,Ingredient.ofItems(ESSENCE),first);
            FabricBrewingRecipeRegistry.registerPotionRecipe(first,Ingredient.ofItems(Items.GLOWSTONE_DUST),second);

        AttackEntityCallback.EVENT.register((p,w,h,e,hit)->blocked(p)||p.getMainHandStack().isOf(DAGGER)?ActionResult.FAIL:ActionResult.PASS);
        AttackBlockCallback.EVENT.register((p,w,h,pos,dir)->blocked(p)||Core.protectedAt(w,pos)?ActionResult.FAIL:ActionResult.PASS);
        UseBlockCallback.EVENT.register((p,w,h,hit)->blocked(p)?ActionResult.FAIL:ActionResult.PASS);
        UseEntityCallback.EVENT.register((p,w,h,e,hit)->blocked(p)?ActionResult.FAIL:ActionResult.PASS);

        PlayerBlockBreakEvents.BEFORE.register((w,p,pos,b,be)->!Core.protectedAt(w,pos)&&!blocked(p));
        ServerLifecycleEvents.SERVER_STOPPED.register(server->{all.clear();frozen.clear();});
        ServerPlayConnectionEvents.DISCONNECT.register((h,server)->{
            State s=all.get(h.player.getUuid());if(s!=null)s.cancel();
            frozen.remove(h.player);
        });
        ServerTickEvents.END_SERVER_TICK.register(server->{

            frozen.entrySet().removeIf(entry->{
                LivingEntity e=entry.getKey();Freeze f=entry.getValue();
                if(e.isRemoved()||!e.isAlive()||e.getWorld()!=f.world||f.world.getTime()>=f.end)return true;
                e.setVelocity(Vec3d.ZERO);e.fallDistance=0;
                if(e.squaredDistanceTo(f.at)>.0001)e.requestTeleport(f.at.x,f.at.y,f.at.z);
                return false;
            });
            for(ServerPlayerEntity p:server.getPlayerManager().getPlayerList()){
                if(!all.containsKey(p.getUuid())&&!p.getMainHandStack().isOf(DAGGER))continue;
                tick(p,state(p));
            }
        });
    }
    public static boolean locked(LivingEntity e){return frozen.containsKey(e);}
    public static boolean blocked(PlayerEntity p){
        if(p.getWorld().isClient)return false;
        State s=all.get(p.getUuid());
        return locked(p)||s!=null&&s.used>0;
    }
    public static boolean praying(PlayerEntity p){
        State s=all.get(p.getUuid());return s!=null&&s.praying;
    }
    static boolean magic(DamageSource d){
        return d.isOf(DamageTypes.MAGIC)||d.isOf(DamageTypes.INDIRECT_MAGIC)||d.isOf(DamageTypes.WITHER)
            ||d.isOf(DamageTypes.DRAGON_BREATH)||d.isOf(DamageTypes.SONIC_BOOM);
    }
    public static float multiplier(LivingEntity e,DamageSource d){
        if(d.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY))return 1;
        if(locked(e)||d.getAttacker() instanceof LivingEntity source&&locked(source)||d.getAttacker() instanceof PlayerEntity attacker&&blocked(attacker))return 0;
        State s=e instanceof PlayerEntity?all.get(e.getUuid()):null;
        if(s!=null&&(s.grace>0||s.praying&&(magic(d)||d.isOf(DamageTypes.STARVE))))return 0;
        StatusEffectInstance ward=e.getStatusEffect(WARD);
        return ward!=null&&magic(d)?Math.max(0,1-.1f*(ward.getAmplifier()+1)):1;
    }
    static void effect(LivingEntity e,StatusEffect t,int duration,int level){
        e.addStatusEffect(new StatusEffectInstance(t,duration,level-1,false,false,true));
    }
    public static boolean revive(ServerPlayerEntity p,DamageSource d){
        State s=all.get(p.getUuid());
        if(s==null||s.meter<20||!s.here(p)||d.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY))return false;
        ServerWorld w=p.getServerWorld();
        if(!w.getWorldBorder().contains(s.seal)||!w.getBlockState(s.seal).isAir()||
           !w.getBlockState(s.seal.down()).isSideSolidFullSquare(w,s.seal.down(),Direction.UP))return false;
        Vec3d at=Vec3d.ofBottomCenter(s.seal);
        if(!w.isSpaceEmpty(p,new Box(at.x-.3,at.y,at.z-.3,at.x+.3,at.y+1.8,at.z+.3)))return false;
        s.cancel();s.seal=null;s.meter=0;s.ritual=RITUAL_CD;s.grace=20;
        Power power=Garden.powers.get(p.getUuid());
        if(power!=null){power.giant=false;power.life=power.casting=power.lock=0;power.held=null;}
        p.stopRiding();p.setHealth(1);p.extinguish();p.fallDistance=0;
        p.setVelocity(Vec3d.ZERO);p.requestTeleport(at.x,at.y,at.z);
        for(var type:new ArrayList<>(p.getActiveStatusEffects().keySet()))
            if(type.getCategory()==StatusEffectCategory.HARMFUL)p.removeStatusEffect(type);
        effect(p,StatusEffects.REGENERATION,200,10);effect(p,StatusEffects.WEAKNESS,200,5);
        w.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING,at.x,at.y+1,at.z,42,.35,.55,.35,.2);
        Garden.msg(p,"Ритуал • вторая жизнь");
        return true;
    }
    static boolean key(ServerPlayerEntity p,int k,Power power){
        State s=all.get(p.getUuid());
        if(s!=null&&s.used>0){if(k==11&&!s.charm){s.land();effect(p,StatusEffects.SLOW_FALLING,40,1);}return true;}
        if(!p.getMainHandStack().isOf(DAGGER)||k>=5&&k!=11||power!=null&&(power.giant||power.casting>0||power.returning>0||power.held!=null||power.aim>0))return false;
        s=state(p);
        if(s.etch>0||s.slash>0||s.wind>0||p.hasVehicle()||p.isFallFlying())return true;
        switch(k){
            case 0 -> {
                if(s.stab>0)break;
                s.praying=false;s.dash=s.stealth>0;s.stealth=0;s.wind=4;s.stab=STAB_CD;
                s.slash=9;
                if(s.dash){p.setVelocity(Vec3d.fromPolar(0,p.getYaw()).multiply(.95).add(0,.14,0));p.velocityModified=true;}
            }
            case 1 -> {
                if(s.stealth>0){s.stealth=0;break;}
                if(s.hide==0){s.stealth=300;s.hide=HIDE_CD;s.praying=false;}
            }
            case 2 -> {
                if(s.seal!=null){Garden.msg(p,"Ритуал • "+s.seal.toShortString()+" • "+s.dim);break;}
                if(s.ritual>0)break;
                BlockPos pos=p.getBlockPos();ServerWorld w=p.getServerWorld();
                if(!p.isAlive()||p.isSpectator()||locked(p)||!p.isOnGround()||!w.getBlockState(pos).isAir()||!w.getBlockState(pos.down()).isSideSolidFullSquare(w,pos.down(),Direction.UP)){
                    Garden.msg(p,"Встань на ровный твёрдый блок");break;
                }
                s.seal=pos;s.site=pos;s.origin=p.getPos();s.heading=p.getYaw();s.etch=1;
                s.dim=w.getRegistryKey().getValue().toString();
                s.stealth=0;s.praying=false;
            }
            case 4 -> {
                if(!s.near(p)||s.meter==0){Garden.msg(p,"Нужен заряд и ритуал рядом");break;}
                s.praying=!s.praying;s.prayerTicks=0;s.stealth=0;
            }
            case 11 -> {if(s.flight==0){s.used=1;s.praying=false;s.stealth=0;p.stopUsingItem();}}
        }
        return true;
    }

    static void strike(ServerPlayerEntity p,State s){
        ServerWorld w=p.getServerWorld();
        Vec3d a=p.getEyePos(),end=p.raycast(3.2,1,false).getPos();
        LivingEntity best=null;double dist=100;
        for(LivingEntity e:w.getEntitiesByClass(LivingEntity.class,new Box(a,end).expand(.4),e->e!=p&&e.isAlive()&&!e.isSpectator()&&!p.isTeammate(e))){
            if(!(e instanceof net.minecraft.entity.mob.MobEntity||e instanceof PlayerEntity))continue;
            if(e instanceof net.minecraft.entity.passive.TameableEntity pet&&pet.isOwner(p))continue;
            if(e instanceof PlayerEntity q&&(q.isCreative()||!p.shouldDamagePlayer(q)||!p.getServer().isPvpEnabled()))continue;
            Box shape=e.getBoundingBox().expand(.16);
            Vec3d hit=shape.contains(a)?a:shape.raycast(a,end).orElse(null);
            if(hit==null||!p.canSee(e)||hit.squaredDistanceTo(a)>=dist)continue;
            best=e;dist=hit.squaredDistanceTo(a);
        }
        if(best==null)return;
        LivingEntity e=best;
        boolean back=p.getPos().subtract(e.getPos()).multiply(1,0,1).normalize().dotProduct(Vec3d.fromPolar(0,e.getYaw()))<-.55;
        if(!e.damage(p.getDamageSources().playerAttack(p),back?4:2))return;
        w.spawnParticles(ParticleTypes.CRIT,e.getX(),e.getBodyY(.58),e.getZ(),back?16:6,.22,.21,.22,.12);
        if(back)w.spawnParticles(ParticleTypes.END_ROD,e.getX(),e.getBodyY(.72),e.getZ(),7,.26,.23,.26,.031);
        s.meter=Math.min(20,s.meter+(back?10:5));
        Garden.msg(p,(back?"В спину":"Касание")+" • "+s.meter+"/20");
        if(!e.isAlive())return;
        if(back){
            int ticks=s.dash?80:60;
            e.stopRiding();e.stopUsingItem();e.setVelocity(Vec3d.ZERO);e.velocityModified=true;
            Core.guard(w,e.getPos(),ticks);
            frozen.put(e,new Freeze(e.getPos(),w,w.getTime()+ticks));
            effect(e,StatusEffects.WEAKNESS,ticks,25);effect(e,StatusEffects.NAUSEA,ticks,2);
            effect(e,StatusEffects.SLOWNESS,ticks,10);
        }else{effect(e,StatusEffects.WEAKNESS,40,30);effect(e,StatusEffects.SLOWNESS,60,1);}
    }
    static final int CENTER=12, LEFT=22, RIGHT=26, END=34;
    static final double OFFSET=.33;
    static void inscribe(ServerPlayerEntity p,State s,ServerWorld w){
        var power=Garden.powers.get(p.getUuid());
        if(!p.isOnGround()||p.squaredDistanceTo(s.origin)>.16||!s.site.equals(p.getBlockPos())
            ||!w.getRegistryKey().getValue().toString().equals(s.dim)
            ||!w.getBlockState(s.site).isAir()||!w.getBlockState(s.site.down()).isSideSolidFullSquare(w,s.site.down(),Direction.UP)
            ||power!=null&&(power.giant||power.casting>0||power.returning>0)){
            s.endEtch();return;
        }
        int tick=++s.etch;
        if(tick>=END){s.endEtch();return;}
        if(tick!=CENTER&&tick!=LEFT&&tick!=RIGHT)return;
        int side=tick==CENTER?0:tick==LEFT?1:-1;
        Vec3d at=Vec3d.ofBottomCenter(s.site).add(Vec3d.fromPolar(0,s.heading-90).multiply(side*OFFSET));
        w.playSound(null,at.x,at.y,at.z,net.minecraft.sound.SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
            net.minecraft.sound.SoundCategory.PLAYERS,.85f,tick==CENTER?.72f:tick==LEFT?.94f:1.28f);
        w.playSound(null,at.x,at.y,at.z,net.minecraft.sound.SoundEvents.BLOCK_STONE_HIT,
            net.minecraft.sound.SoundCategory.PLAYERS,.67f,1.42f);
        w.spawnParticles(ParticleTypes.FIREWORK,at.x,at.y+.04,at.z,tick==CENTER?7:4,.064,.012,.064,.054);
        s.flash=tick==CENTER?6:3;
    }

    static void tick(ServerPlayerEntity p,State s){
        ServerWorld w=p.getServerWorld();
        boolean held=p.getMainHandStack().isOf(DAGGER);
        if(s.stab>0)s.stab--;if(s.hide>0)s.hide--;if(s.flight>0)s.flight--;if(s.ritual>0)s.ritual--;
        if(s.grace>0)s.grace--;if(s.stealth>0)s.stealth--;if(s.flash>0)s.flash--;
        if(!held&&!s.charm||!p.isAlive()||p.isSpectator()||locked(p)||p.hasVehicle())s.cancel();
        if(s.stealth>0)p.setSprinting(false);
        if(s.etch>0)inscribe(p,s,w);
        if(s.slash>0)s.slash--;
        if(s.wind>0&&--s.wind==0)strike(p,s);
        if(s.here(p)&&w.isChunkLoaded(s.seal)){
            if(!w.getBlockState(s.seal).isAir()||!w.getBlockState(s.seal.down()).isSideSolidFullSquare(w,s.seal.down(),Direction.UP)){
                s.seal=null;Garden.msg(p,"Ритуал разрушен");
            }else if(p.getHealth()<s.health){
                s.flash=6;s.stealth=0;
                w.spawnParticles(ParticleTypes.WITCH,s.seal.getX()+.5,s.seal.getY()+.1,s.seal.getZ()+.5,Math.min(32,(int)Math.ceil((s.health-p.getHealth())*2)),.24,.08,.24,.02);
            }
        }
        if(p.getHealth()<s.health)s.stealth=0;
        s.health=p.getHealth();
        if(!s.near(p)||s.meter==0)s.praying=false;
        if(s.praying){
            effect(p,WARD,3,10);
            if(++s.prayerTicks>=20){
                s.prayerTicks=0;
                if(p.getHealth()<p.getMaxHealth())p.heal(1);
                if(--s.meter==0)s.praying=false;
            }
        }
        if(s.used>0){
            p.fallDistance=0;
            p.setSprinting(false);
            Vec3d v=p.getVelocity();double speed=Math.max(1,v.horizontalLength()/.25);
            double y=p.isSneaking()?-.15:MathHelper.clamp(p.getRotationVector().y*.19,-.15,.15);
            p.setVelocity(v.x/speed,y,v.z/speed);p.velocityModified=true;
            if(++s.used>(s.charm?400:1200)){int duration=s.charm?600:60;s.land();effect(p,StatusEffects.SLOW_FALLING,duration,1);}
        }
        ((FlightForm)p).garden$flight(s.used>0);
        boolean wings=s.ritual>0&&held&&s.used==0;
        boolean visible=s.etch>0||s.slash>0||s.stealth>0||s.used>0||wings||s.here(p);
        if(p.age%2==0||s.etch>0||s.slash>0||s.visible!=visible){
            for(ServerPlayerEntity q:w.getPlayers()){
                if(q!=p&&(q.squaredDistanceTo(p)>4096&&!s.near(q)||!visible&&!s.visible))continue;
                if(!ServerPlayNetworking.canSend(q,SYNC))continue;
                PacketByteBuf b=PacketByteBufs.create();
                b.writeInt(p.getId());b.writeInt(s.stealth);b.writeInt(s.used);b.writeBoolean(s.here(p));
                if(s.here(p)){b.writeBlockPos(s.seal);b.writeInt(s.flash);}
                b.writeByte(s.etch);
                if(s.etch>0)b.writeBlockPos(s.site);
                if(s.etch>0||s.here(p))b.writeFloat(s.heading);
                b.writeByte(s.slash);b.writeBoolean(s.dash);b.writeBoolean(s.praying);b.writeBoolean(wings);
                if(q==p){b.writeInt(s.meter);b.writeInt(s.stab);b.writeInt(s.hide);b.writeInt(s.ritual);b.writeInt(s.flight);}
                ServerPlayNetworking.send(q,SYNC,b);
            }
            s.visible=visible;
            if(!held&&s.empty())all.remove(p.getUuid());
        }
    }
}
