package garden;

import net.minecraft.entity.*;
import net.minecraft.entity.attribute.*;
import net.minecraft.entity.boss.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

public final class Swarm extends HostileEntity {
    static EntityType<Swarm> register(String id,float size){
        return Registry.register(Registries.ENTITY_TYPE,Garden.id(id),net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder.<Swarm>create(SpawnGroup.MONSTER,Swarm::new)
          .dimensions(EntityDimensions.changing(size,size)).trackedUpdateRate(1).trackRangeChunks(10).build());
    }
    static final EntityType<Swarm> KING=register("swarm_king",2.4f),DRONE=register("stinger",.62f);
    final ServerBossBar bar=new ServerBossBar(Text.literal("Король комаров"),BossBar.Color.PURPLE,BossBar.Style.NOTCHED_10);
    Vec3d mark;
    static void init(){
        for(var type:java.util.List.of(KING,DRONE))
            FabricDefaultAttributeRegistry.register(type,HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH,type==KING?360:12)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE,48)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE,type==KING?.82:.05));
    }
    Swarm(EntityType<? extends HostileEntity> type,World world){super(type,world);setNoGravity(true);}
    boolean king(){return getType()==KING;}
    static void spawn(ServerWorld w,Vec3d pos,boolean royal){
        var s=new Swarm(royal?KING:DRONE,w);
        s.refreshPositionAndAngles(pos.x,pos.y,pos.z,0,0);
        if(royal)s.setPersistent();
        w.spawnEntity(s);
    }
    @Override public void onStartedTrackingBy(ServerPlayerEntity p){super.onStartedTrackingBy(p);if(king())bar.addPlayer(p);}
    @Override public void onStoppedTrackingBy(ServerPlayerEntity p){super.onStoppedTrackingBy(p);bar.removePlayer(p);}
    @Override public boolean handleFallDamage(float d,float m,DamageSource source){return false;}
    @Override public void onDeath(DamageSource source){
        if(king()&&!getWorld().isClient){
            dropItem(ExtraItems.CROWN,2);dropItem(ExtraItems.CHARM);bar.clearPlayers();
        }
        super.onDeath(source);
    }
    @Override public void tick(){
        super.tick();
        if(!(getWorld() instanceof ServerWorld w)||!isAlive())return;
        if(king())bar.setPercent(getHealth()/getMaxHealth());
        if(!king()&&age>1200){discard();return;}
        var p=w.getPlayers().stream().filter(q->q.isAlive()&&!q.isCreative()&&!q.isSpectator()&&squaredDistanceTo(q)<44*44).min(java.util.Comparator.comparingDouble(q->squaredDistanceTo(q))).orElse(null);
        if(p==null||p.isCreative()||p.isSpectator()){setVelocity(Vec3d.ZERO);return;}
        Vec3d dir=p.getEyePos().subtract(getBoundingBox().getCenter());
        setYaw((float)Math.toDegrees(Math.atan2(-dir.x,dir.z)));
        setBodyYaw(getYaw());
        if(!king()){
            setVelocity(dir.normalize().multiply(.27));
            if(age%29==0&&dir.length()<1.6&&canSee(p)){
                p.damage(getDamageSources().mobAttack(this),4);
                setVelocity(dir.normalize().multiply(-.8));
            }
            return;
        }
        boolean rage=getHealth()<180;
        int phase=age%(rage?140:180);
        if(age%(rage?80:120)==1&&w.getEntitiesByClass(Swarm.class,getBoundingBox().expand(40),s->!s.king()).size()<7)
            for(int i:new int[]{-1,1})spawn(w,getPos().add(1.7*i,.4,0),false);
        double a=age*.047;
        Vec3d orbit=p.getPos().add(5*Math.cos(a),2.6+Math.sin(a),5*Math.sin(a));
        Vec3d speed=orbit.subtract(getPos()).normalize().multiply(.245);
        if(phase==30||phase==85)mark=p.getPos();
        if(mark!=null&&phase>=30&&phase<=54){
            speed=Vec3d.ZERO;
            for(int i=0;i<16;i++){
                double angle=i*Math.PI/8;
                w.spawnParticles(ParticleTypes.WITCH,mark.x+3*Math.sin(angle),mark.y+.12,mark.z+3*Math.cos(angle),1,0,0,0,0);
            }
            if(phase==54)for(var target:w.getPlayers())if(target.squaredDistanceTo(mark)<10&&canSee(target)){
                target.damage(getDamageSources().mobAttack(this),15);Rituals.effect(target,StatusEffects.POISON,80,2);
            }
        }
        if(mark!=null&&phase>=85&&phase<110){
            if(phase<96){speed=Vec3d.ZERO;w.spawnParticles(ParticleTypes.FLAME,getX(),getY()+1,getZ(),8,.6,.35,.6,.01);}
            else{
                speed=mark.subtract(getPos()).normalize().multiply(.92);
                if(dir.length()<2.7&&canSee(p)&&p.damage(getDamageSources().mobAttack(this),19))p.addVelocity(speed.x,.6,speed.z);
            }
        }
        if(phase==125&&canSee(p))for(int i=-2;i<=2;i++){
            var arrow=new ArrowEntity(w,this,new ItemStack(Items.ARROW));
            Vec3d aim=dir.rotateY(.16f*i);arrow.setVelocity(aim.x,aim.y+.13,aim.z,1.4f,1);
            arrow.setDamage(5);w.spawnEntity(arrow);
        }
        setVelocity(speed);
    }
}
