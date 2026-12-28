/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.networking.v1.PacketByteBufs
 *  net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
 *  net.minecraft.entity.Entity
 *  net.minecraft.entity.LivingEntity
 *  net.minecraft.entity.MovementType
 *  net.minecraft.entity.effect.StatusEffectInstance
 *  net.minecraft.entity.effect.StatusEffects
 *  net.minecraft.entity.mob.Angerable
 *  net.minecraft.entity.mob.MobEntity
 *  net.minecraft.entity.mob.Monster
 *  net.minecraft.entity.mob.SpiderEntity
 *  net.minecraft.entity.passive.PolarBearEntity
 *  net.minecraft.entity.passive.TameableEntity
 *  net.minecraft.entity.player.PlayerEntity
 *  net.minecraft.network.PacketByteBuf
 *  net.minecraft.particle.ParticleEffect
 *  net.minecraft.particle.ParticleTypes
 *  net.minecraft.server.network.ServerPlayerEntity
 *  net.minecraft.server.world.ServerWorld
 *  net.minecraft.sound.SoundCategory
 *  net.minecraft.util.Identifier
 *  net.minecraft.util.hit.BlockHitResult
 *  net.minecraft.util.hit.HitResult$Type
 *  net.minecraft.util.math.BlockPos
 *  net.minecraft.util.math.Box
 *  net.minecraft.util.math.Direction
 *  net.minecraft.util.math.Position
 *  net.minecraft.util.math.Vec3d
 *  net.minecraft.util.math.Vec3i
 *  net.minecraft.world.RaycastContext
 *  net.minecraft.world.RaycastContext$FluidHandling
 *  net.minecraft.world.RaycastContext$ShapeType
 */
package garden;

import garden.Garden;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.passive.PolarBearEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.RaycastContext;

final class Power {
    final ServerPlayerEntity p;
    final ServerWorld level;
    final int[] cd = new int[5];
    int time;
    int charge;
    boolean combat,hadLure;
    int meals,runTicks,bloomTicks;
    Vec3d previous;
    int life;
    int casting;
    int returning;
    float homeYaw,parkedYaw,emerge;
    // Keep the new body in front only across a clear, level, supported stretch.
    // Recheck on transfer in case the terrain or the player moved during the rise.
    boolean clearPath(float length) {
        if(!p.isOnGround()||p.hasVehicle()||Math.abs(p.getY()-Math.rint(p.getY()))>.001)return false;
        Vec3d step=Vec3d.fromPolar(0,homeYaw).multiply(length);
        Box swept=p.getBoundingBox().stretch(step).contract(.001);
        for(BlockPos b:BlockPos.iterate(BlockPos.ofFloored(swept.minX,swept.minY,swept.minZ),
                                        BlockPos.ofFloored(swept.maxX,swept.maxY,swept.maxZ))){
            if(!level.isChunkLoaded(b)||!level.getWorldBorder().contains(b)||!level.getBlockState(b).isAir())return false;
            if(b.getY()==p.getBlockY()){
                var ground=level.getBlockState(b.down());
                if(!ground.isFullCube(level,b.down())||!ground.getFluidState().isEmpty()
                    ||ground.isOf(net.minecraft.block.Blocks.MAGMA_BLOCK))return false;
            }
        }
        return level.isSpaceEmpty(p,swept)&&level.getOtherEntities(p,swept,e->e instanceof LivingEntity).isEmpty();
    }
    int action;
    int lock;
    int aim;
    int castTicks;
    Vec3d castPoint;
    int hold;
    int flight;
    int flash;
    boolean giant;
    Vec3d parked;
    Vec3d home;
    Vec3d dir;
    Vec3d origin;
    Vec3d throwMotion;
    LivingEntity held;
    LivingEntity thrown;
    int pulling;
    boolean earlyThrow;
    final Map<LivingEntity, Integer> reveal = new HashMap<LivingEntity, Integer>();
    final List<Plant> plants = new ArrayList<Plant>();
    final List<Shot> shots = new ArrayList<Shot>();
    final Map<LivingEntity, Mark> marks = new HashMap<LivingEntity, Mark>();
    final List<Vec3d> trail = new ArrayList<>();
    boolean bonus;
    double hitScale=1;
    int speedTicks;
    Vec3d surface(Vec3d v, double y) {
        BlockPos at=BlockPos.ofFloored(v.x,y,v.z);
        if (!level.isChunkLoaded(at) || !level.getWorldBorder().contains(at)) return null;
        // Start at the last contact, so a low ceiling cannot become the next floor.
        Vec3d bottom=new Vec3d(v.x,y-Balance.WAVE_STEP-.01,v.z);
        BlockHitResult hit=clip(new Vec3d(v.x,y+.01,v.z),bottom);
        for(int i=1;i<=Balance.WAVE_STEP && hit.isInsideBlock();i++)
            hit=clip(new Vec3d(v.x,y+i+.01,v.z),bottom);
        if(hit.getType()==HitResult.Type.MISS || hit.getSide()!=Direction.UP ||
           !Balance.step(y,hit.getPos().y) || hit.isInsideBlock()) return null;
        Vec3d h=hit.getPos();
        return level.isSpaceEmpty(new Box(h.x-.04,h.y+.01,h.z-.04,h.x+.04,h.y+.35,h.z+.04)) ? h : null;
    }
    void advance() {
        Vec3d prev=trail.isEmpty()?start:trail.get(trail.size()-1);
        Vec3d next=surface(start.add(line.multiply(17-wave)),prev.y);
        if(next==null){
            speedTicks=Balance.speed(wave);
            p.heal(Balance.heal(wave));
            bonus |= Balance.bonus(wave);
            wave=0;
            if(trail.isEmpty()) rift=0;
            return;
        }
        trail.add(next);
        wave--;
        for(LivingEntity e:near(next.add(0,.35,0),.78*hitScale)){
            if(!clear(next.add(0,.32,0),mid(e))) continue;
            var type=level.getRegistryManager().get(net.minecraft.registry.RegistryKeys.DAMAGE_TYPE)
                .entryOf(net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.DAMAGE_TYPE,Garden.id("earthwave")));
            if(e.damage(new net.minecraft.entity.damage.DamageSource(type,p),Feast.attack(this,1f))) reveal.put(e,time+60);
            push(e,line.multiply(.64).add(0,.24,0));
            slow(e,16,0);
        }
    }
    void groundWave() {
        if(wave>0 && rift%2==0) advance();
        if(--rift<=0){rift=0;trail.clear();return;}
        if(time%5==0 && !trail.isEmpty()){
            Box area=new Box(start,trail.get(trail.size()-1));
            for(Vec3d v:trail)area=area.union(new Box(v,v));
            area=area.expand(1,1,1);
            for(LivingEntity e:level.getEntitiesByClass(LivingEntity.class,area,this::valid))
                for(Vec3d v:trail)
                    if(e.getBoundingBox().intersects(new Box(v,v.add(0,.24,0)).expand(.6,.05,.6))){
                        slow(e,12,0); break;
                    }
        }
    }
    int wave;
    int rift;
    Vec3d start;
    Vec3d line;
    static final String[] flags = new String[]{"dg.safe", "dg.calm", "dg.neutral"};

    Power(ServerPlayerEntity p) {
        this.p = p;
        this.level = p.getServerWorld();
    }

    boolean enabled(int i) {
        return this.p.getCommandTags().contains(flags[i]) != (i == 0);
    }

    boolean valid(LivingEntity e) {
        TameableEntity a;
        if (e == null || e == this.p || !e.isAlive() || e.isRemoved() || e.getWorld() != this.level || e.isSpectator() || this.p.isTeammate((Entity)e)) {
            return false;
        }
        if (e instanceof PlayerEntity) {
            PlayerEntity q = (PlayerEntity)e;
            return !q.isCreative() && this.p.shouldDamagePlayer(q) && this.p.getServer().isPvpEnabled() && this.p.getCommandTags().contains("dg." + String.valueOf(q.getUuid()));
        }
        if (!(e instanceof MobEntity) || e instanceof TameableEntity && (a = (TameableEntity)e).isTamed()) {
            return false;
        }
        return this.enabled(e instanceof Angerable || e instanceof PolarBearEntity ? 2 : (e instanceof Monster ? 0 : 1));
    }

    List<LivingEntity> near(Vec3d v, double r) {
        return this.level.getEntitiesByClass(LivingEntity.class, new Box(v, v).expand(r), e -> this.valid((LivingEntity)e) && e.getBoundingBox().squaredMagnitude(v) <= r * r);
    }

    Vec3d mid(LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    BlockHitResult clip(Vec3d a, Vec3d b) {
        return this.level.raycast(new RaycastContext(a, b, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)this.p));
    }

    boolean clear(Vec3d a, Vec3d b) {
        return this.clip(a, b).getType() == HitResult.Type.MISS;
    }

    LivingEntity ray(Vec3d a, Vec3d b, double radius) {
        Vec3d end = this.clip(a, b).getPos();
        LivingEntity best = null;
        double dist = Double.MAX_VALUE;
        for (LivingEntity e : this.level.getEntitiesByClass(LivingEntity.class, new Box(a, end).expand(radius), this::valid)) {
            Box box = e.getBoundingBox().expand(radius);
            Vec3d hit = box.contains(a) ? a : (Vec3d)box.raycast(a, end).orElse(null);
            if (hit == null || !(a.squaredDistanceTo(hit) < dist) || !this.clear(a, this.mid(e))) continue;
            dist = a.squaredDistanceTo(hit);
            best = e;
        }
        return best;
    }

    void dust(Vec3d v, int n) {
        this.level.spawnParticles((ParticleEffect)ParticleTypes.WITCH, v.x, v.y, v.z, n, 0.15, 0.15, 0.15, 0.02);
    }

    void push(LivingEntity e, Vec3d v) {
        e.setVelocity(v);
        e.velocityModified = true;
    }

    void slow(LivingEntity e, int ticks, int strength) {
        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, ticks, strength, false, false, true));
    }

    void gain(int n) {
        if (this.life == 0 && this.casting == 0) {
            this.charge = Math.min(15, this.charge + n);
        }
    }

    void mark(LivingEntity e, int n) {
        Mark m = this.marks.computeIfAbsent(e, k -> {
            Mark x = new Mark();
            x.expires = this.time + 600;
            return x;
        });
        m.stacks = Math.min(6, m.stacks + n);
        this.dust(this.mid(e), 4);
    }

    boolean dmg(LivingEntity e, float amount) {
        if (!this.valid(e) || !e.damage(this.p.getDamageSources().playerAttack((PlayerEntity)this.p), Feast.attack(this,amount / 5.0f))) {
            return false;
        }
        this.reveal.put(e, this.time + 60);
        this.gain(1);
        return true;
    }

    void trigger(LivingEntity e) {
        for (Plant f : this.plants) {
            if (!(f.at.distanceTo(this.mid(e)) < f.range()) || f.sleep != 0) continue;
            f.focus = e;
            f.noise = 30;
        }
    }

    void reset() {
        if (this.giant && this.p.isAlive() && this.p.getWorld() == this.level) {
            if(this.move(this.home)) Core.returned(p,home);
        }
        this.held = null;
    }

    boolean move(Vec3d dest) {
        if (dest == null || !this.level.isChunkLoaded(BlockPos.ofFloored((Position)dest)) || !this.level.getWorldBorder().contains(BlockPos.ofFloored((Position)dest))) {
            return false;
        }
        if (!this.level.isSpaceEmpty((Entity)this.p, this.p.getBoundingBox().offset(dest.subtract(this.p.getPos())))) {
            return false;
        }
        this.p.stopRiding();
        this.p.requestTeleport(dest.x, dest.y, dest.z);
        this.p.fallDistance = 0.0f;
        return true;
    }

    void swap() {
        if (this.giant) {
            parkedYaw=p.getYaw();
            this.parked = this.p.getPos();
            if (!this.move(this.home)) {
                Garden.msg(this.p, "\u041c\u0435\u0441\u0442\u043e \u0432\u043e\u0437\u0432\u0440\u0430\u0442\u0430 \u0437\u0430\u043d\u044f\u0442\u043e");
                return;
            }
        } else {
            homeYaw=p.getYaw();
            this.home = this.p.getPos();
            if (!this.move(this.parked)) {
                Garden.msg(this.p, "\u041f\u0443\u0442\u044c \u043a голему \u0437\u0430\u043a\u0440\u044b\u0442");
                return;
            }
        }
        if(giant) {
            Core.returned(p,home);
            returning=Balance.BEND;
        }
        this.giant = !this.giant;
        this.cd[4] = Feast.cooldown(this,50);
        this.dust(this.mid((LivingEntity)this.p), 35);
        Garden.sound(this.p, "wake");
    }

    void key(int k, UUID who) {
        if(k==12||k==13){combat=k==12;if(!combat)meals=0;return;}
        if (k == 10) {
            if(Feast.full(p)){Garden.msg(p,"Сначала сними форму деактиватором");return;}
            if (!this.p.removeCommandTag("dg.fair")) {
                this.p.addCommandTag("dg.fair");
            }
            Garden.vitality(this.p, true);
            return;
        }
        if (k >= 6 && k <= 9) {
            String tag;
            if (k == 9 && (who == null || who.equals(this.p.getUuid()) || this.p.getServer().getPlayerManager().getPlayer(who) == null)) {
                return;
            }
            String string = tag = k == 9 ? "dg." + String.valueOf(who) : flags[k - 6];
            if (!this.p.removeCommandTag(tag)) {
                this.p.addCommandTag(tag);
            }
            return;
        }
        if (k > 4 || this.lock > 0 || this.casting > 0 || returning>0) {
            return;
        }
        if (this.held != null) {
            if (k == 0) {
                if (this.pulling > 0) {
                    this.earlyThrow = true;
                } else {
                    this.toss();
                }
            }
            return;
        }
        if (this.aim > 0) {
            if (k == 3) {
                this.aim = 0;
                this.cd[3] = Feast.cooldown(this,100);
                return;
            }
            if (k != 0 || this.aim <= 20) {
                return;
            }
            this.aim = 0;
            this.cd[3] = Feast.cooldown(this,500);
            this.dir = this.p.getRotationVector();
            this.flash = 8;
            this.action = 3;
            Vec3d eye=p.getEyePos();
            Vec3d end=eye.add(dir.multiply(Balance.CAST_REACH));
            this.held=ray(eye,end,.45);
            castPoint=held==null?clip(eye,end).getPos():mid(held);
            castTicks=Balance.CAST_TICKS;

            Garden.sound(this.p, "grab");
            if (this.held != null) {
                if (!this.dmg(this.held, 10.0f) || !this.held.isAlive() || held.getWidth()>1.35 || held.getHeight()>2.65 || held.getMaxHealth()>=80 && !(held instanceof PlayerEntity)) {
                    this.held = null;
                    sync();
                    return;
                }
                this.pulling = 12;
                this.hold = 50;
                this.earlyThrow = false;
                this.held.stopRiding();
                for (Plant plant : this.plants) {
                    if (plant.bound != this.held) continue;
                    plant.free();
                }
            }
            sync();
            return;
        }
        if (this.cd[k] > 0) {
            return;
        }
        if (k == 4) {
            if (this.life > 0) {
                if(giant) swap();
                else {
                    p.stopUsingItem();
                    homeYaw=p.getYaw();
                    casting=Balance.BEND;
                }
            } else if (this.charge >= 15) {
                this.p.stopUsingItem();
                this.charge = 0;
                homeYaw=p.getYaw();
                emerge=clearPath(3.25f)?3.25f:0;
                this.casting = Balance.SUMMON;
                Garden.sound(this.p, "summon");
            } else {
                Garden.msg(this.p, "\u0426\u0432\u0435\u0442\u0435\u043d\u0438\u0435  " + this.charge + " / 15");
            }
            return;
        }
        this.dir = this.p.getRotationVector();
        this.origin = this.p.getPos();
        this.action = k;
        if(k<=2 && (giant||k==0)){hitScale=bonus?1.01:1;bonus=false;}
        if (k == 0) {
            this.cd[0] = Feast.cooldown(this,this.giant ? 48 : 36);
            this.lock = this.giant ? 7 : 4;
            this.flash = this.lock + 6;
            Garden.sound(this.p, this.giant ? "claw" : "spike");
        } else if (this.giant) {
            if (k == 3) {
                return;
            }
            this.lock = k == 1 ? 14 : 16;
            this.flash = this.lock + 6;
            this.cd[k] = Feast.cooldown(this,k == 1 ? 140 : 320);
            Garden.sound(this.p, k == 1 ? "slam" : "rift");
        } else if (k == 3) {
            this.aim = 1;
            Garden.sound(this.p, "bind");
        } else {
            this.lock = k == 1 ? 17 : 16;
            this.flash = this.lock + 4;
            this.slow((LivingEntity)this.p, this.lock, k == 1 ? 1 : 4);
        }
    }

    void resolve() {
        Vec3d a = this.p.getEyePos();
        if (this.action == 0) {
            Mark m;
            int n;
            LivingEntity e = this.ray(a, a.add(this.dir.multiply(this.giant ? 4.6 : 3.9)), (this.giant ? 0.85 : 0.46)*hitScale);
            if (e != null && this.dmg(e, (this.giant ? 26 : 22) + (n = (m = this.marks.get(e)) == null ? 0 : m.stacks))) {
                this.marks.remove(e);
                this.gain(n);
                this.trigger(e);
                this.dust(this.mid(e), 14);
            }
        } else if (this.giant) {
            if (this.action == 1) {
                Feast.crush(this);
                for (int i = 0; i < 60; ++i) {
                    this.dust(this.p.getPos().add(4.0 * Math.cos((double)i * 0.105), 0.18, 4.0 * Math.sin((double)i * 0.105)), 1);
                }
                for (LivingEntity e : this.near(this.p.getPos(), 4.8*hitScale)) {
                    if (!this.clear(a, this.mid(e))) continue;
                    this.dmg(e, 15.0f);
                    this.push(e, e.getPos().subtract(this.p.getPos()).normalize().multiply(0.6).add(0.0, 0.52, 0.0));
                    this.slow(e, 60, 0);
                }
            } else {
                this.start = this.p.getPos();
                this.line = new Vec3d(this.dir.x, 0.0, this.dir.z).normalize();
                if(this.line.lengthSquared()<.1) this.line=Vec3d.fromPolar(0,p.getYaw());
                // Start the debris at the stomping foot, aligned to the same axis as the model.
                Vec3d side=this.line.crossProduct(new Vec3d(0,1,0));
                Vec3d print=surface(this.start.add(side.multiply(Feast.wide(this.p)?1.062:.518)).add(this.line.multiply(.16)),this.start.y);
                this.wave = 16;
                this.rift = 192;
                this.trail.clear();
                if(print!=null)this.trail.add(print);
            }
        } else {
            BlockHitResult hit = this.clip(a, a.add(this.dir.multiply(8.0)));
            if (hit.getType() == HitResult.Type.MISS || this.action == 2 && hit.getSide() != Direction.UP) {
                Garden.msg(this.p, "\u0423\u043a\u0430\u0436\u0438 \u043d\u0430 " + (this.action == 1 ? "\u043f\u043e\u0432\u0435\u0440\u0445\u043d\u043e\u0441\u0442\u044c" : "\u0437\u0435\u043c\u043b\u044e"));
                return;
            }
            Vec3d v = hit.getPos().add(Vec3d.of((Vec3i)hit.getSide().getVector()).multiply(0.12));
            if (this.plants.stream().anyMatch(f -> f.at.distanceTo(v) < 0.75)) {
                Garden.msg(this.p, "\u0421\u043b\u0438\u0448\u043a\u043e\u043c \u0431\u043b\u0438\u0437\u043a\u043e \u043a \u0434\u0440\u0443\u0433\u043e\u043c\u0443 \u0440\u0430\u0441\u0442\u0435\u043d\u0438\u044e");
                return;
            }
            List<Plant> same = this.plants.stream().filter(f -> f.vine == (this.action == 2)).toList();
            if (same.size() >= 3) {
                this.plants.remove(same.get(0));
            }
            this.plants.add(new Plant(v, this.action == 2, hit.getBlockPos(), hit.getSide()));
            this.cd[this.action] = Feast.cooldown(this,this.action == 1 ? 240 : 300);
            this.dust(v, 20);
            Garden.sound(this.p, "seed");
        }
    }

    void carry() {
        if (!this.valid(this.held) || this.held.distanceTo((Entity)this.p) > 16.0f || this.held.hasVehicle()) {
            this.held = null;
            return;
        }
        Vec3d dst = this.p.getPos().add(0.0, (double)this.p.getHeight() + 0.48, 0.0);
        Vec3d delta = dst.subtract(this.held.getPos());
        if (this.pulling > 0) {
            double t = 1.0 / (double)this.pulling;
            delta = delta.multiply(t).add(0.0, this.pulling == 1 ? 0.0 : 0.13 * ((double)this.pulling - 6.5) / 6.0, 0.0);
            --this.pulling;
        }
        if (delta.length() > 2.3 || !this.level.isSpaceEmpty((Entity)this.held, this.held.getBoundingBox().offset(delta)) || !this.clear(this.mid(this.held), this.mid(this.held).add(delta))) {
            this.held.fallDistance = 0.0f;
            this.held = null;
            Garden.msg(this.p, "\u0417\u0430\u0445\u0432\u0430\u0442 \u0441\u043e\u0440\u0432\u0430\u043d \u2022 \u043f\u0440\u0435\u043f\u044f\u0442\u0441\u0442\u0432\u0438\u0435");
            return;
        }
        Vec3d v = this.held.getPos().add(delta);
        this.held.requestTeleport(v.x, v.y, v.z);
        this.push(this.held, Vec3d.ZERO);
        this.held.fallDistance = 0.0f;
        this.slow(this.held, 3, 6);
        if (this.pulling == 0 && (this.earlyThrow || --this.hold <= 0)) {
            this.toss();
        }
    }

    void toss() {
        if (!this.valid(this.held)) {
            this.held = null;
            return;
        }
        this.thrown = this.held;
        this.held = null;
        this.flight = 55;
        this.thrown.setOnGround(false);
        this.throwMotion = this.p.getRotationVector().multiply(1.74).add(0.0, 0.36, 0.0);
        this.push(this.thrown, this.throwMotion);
        // Removed weird toss sound per TZ
        this.lock = 40;
        this.action = -1;
    }

    void tick() {

        int i;
        ++this.time;
        if(castTicks>0)--castTicks;
        Feast.tick(this);
        if(returning>0) --returning;
        for (i = 0; i < 5; ++i) {
            if (this.cd[i] <= 0) continue;
            int n = i;
            this.cd[n] = this.cd[n] - 1;
        }
        if (this.flash > 0) {
            --this.flash;
        }
        if (this.lock > 0 && --this.lock == 0 && this.action >= 0) {
            this.resolve();
        }
        if (this.aim > 0) {
            this.p.setSprinting(false);
            if (++this.aim > 160) {
                this.aim = 0;
                this.cd[3] = Feast.cooldown(this,100);
            }
        }
        if (this.casting > 0) {
            this.slow((LivingEntity)this.p, Math.min(3,casting), 4);
            this.dust(this.p.getPos().add(Math.sin((double)this.time * 0.4), 0.16, Math.cos((double)this.time * 0.4)), 1);
            if(life==0&&casting<=Balance.RISE&&casting>9&&casting%2==0){
                Vec3d center=p.getPos().add(Vec3d.fromPolar(0,homeYaw).multiply(emerge));
                double angle=casting*2.35;
                var soil=level.getBlockState(BlockPos.ofFloored(center.add(0,-.05,0)));
                if(!soil.isAir())level.spawnParticles(new net.minecraft.particle.BlockStateParticleEffect(ParticleTypes.BLOCK,soil),
                    center.x+Math.sin(angle),center.y+.09,center.z+Math.cos(angle),6,.22,.11,.22,.056);
            }
            if (--this.casting == 0) {
                if(life>0){
                    swap();
                    if(!giant) returning=Balance.BEND;
                }else{
                    this.life = 900;
                    parkedYaw=p.getYaw();
                    home=p.getPos();
                    if(emerge>0&&clearPath(emerge))move(home.add(Vec3d.fromPolar(0,homeYaw).multiply(emerge)));
                    parked=p.getPos();
                    emerge=0;
                    this.giant = true;
                    this.cd[4] = Feast.cooldown(this,50);
                    Garden.sound(this.p, "wake");
                }
            }
        } else if (this.giant) {
            if (speedTicks>0&&!Feast.wide(p)) {
                this.p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, speedTicks, 0, false, false));

            }
            if (--this.life == 0) {
                Core.returned(p,home);
                returning=Balance.BEND;
                this.giant = false;
                if (!this.move(this.home)) {
                    Garden.msg(this.p, "\u041c\u0435\u0441\u0442\u043e \u0432\u043e\u0437\u0432\u0440\u0430\u0442\u0430 \u0437\u0430\u043d\u044f\u0442\u043e");
                }
                this.flash = 0;
                this.lock = 0;
            }
        }
        if(giant) Core.guard(level,home,2);
        if (this.held != null) {
            this.carry();
        }
        if (this.thrown != null) {
            MobEntity mob;
            LivingEntity livingEntity;
            if (this.valid(this.thrown) && (livingEntity = this.thrown) instanceof MobEntity && (mob = (MobEntity)livingEntity).isAiDisabled()) {
                mob.move(MovementType.SELF, this.throwMotion);
                this.throwMotion = this.throwMotion.multiply(0.91, 0.98, 0.91).add(0.0, -0.08, 0.0);
                mob.setVelocity(Vec3d.ZERO);
            }
            if (!this.valid(this.thrown)) {
                this.thrown = null;
            } else if (--this.flight <= 0 || this.flight < 53 && (this.thrown.isOnGround() || this.thrown.horizontalCollision || this.thrown.isTouchingWater())) {
                this.dmg(this.thrown, 5.0f);
                this.trigger(this.thrown);
                this.dust(this.mid(this.thrown), 20);
                for (LivingEntity e : this.near(this.thrown.getPos(), 6.0)) {
                    this.slow(e, 19, 4);
                    this.push(e, new Vec3d(0.0, 0.27, 0.0));
                }
                if (this.p.distanceTo((Entity)this.thrown) < 3.0f) {
                    this.slow((LivingEntity)this.p, 40, 1);
                    this.lock += 16;
                }
                this.thrown = null;
            }
        }
        if(rift>0) groundWave();
        if(speedTicks>0) speedTicks--;
        this.plants.removeIf(f -> this.level.isChunkLoaded(f.base) && this.level.getBlockState(f.base).isAir());
        for (Plant f2 : this.plants) {
            if(level.isChunkLoaded(f2.base)) f2.tick();
        }
        for (int i2 = this.shots.size() - 1; i2 >= 0; --i2) {
            LivingEntity e;
            Shot s = this.shots.get(i2);
            Vec3d end = s.pos.add(s.speed);
            e = this.ray(s.pos, end, 0.17);
            if (e != null) {
                if (this.dmg(e, 4.0f)) {
                    this.mark(e, 1);
                }
                this.shots.remove(i2);
                continue;
            }
            if (s.age >= 14 || !this.clear(s.pos, end)) {
                this.shots.remove(i2);
                continue;
            }
            this.shots.set(i2, new Shot(end, s.speed, s.age + 1));
            
        }
        this.marks.entrySet().removeIf(x -> {
            if (!this.valid((LivingEntity)x.getKey())) {
                return true;
            }
            Mark m = (Mark)x.getValue();
            if (m.expires > this.time) {
                return false;
            }
            this.gain(Math.max(1, m.stacks / 2));
            return true;
        });
        this.reveal.entrySet().removeIf(x -> !this.valid((LivingEntity)x.getKey()) || (Integer)x.getValue() <= this.time);
        if (this.time % 2 == 0) {
            this.sync();
        }
    }

    static void vec(PacketByteBuf b, Vec3d v) {
        b.writeDouble(v.x);
        b.writeDouble(v.y);
        b.writeDouble(v.z);
    }

    void sync() {
        for (ServerPlayerEntity q : this.level.getPlayers()) {
            if (!ServerPlayNetworking.canSend((ServerPlayerEntity)q, (Identifier)Garden.SYNC) || q.squaredDistanceTo((Entity)this.p) > 16384.0 && this.plants.stream().noneMatch(f -> f.at.squaredDistanceTo(q.getPos()) < 4096.0)) continue;
            PacketByteBuf b = PacketByteBufs.create();
            b.writeBoolean(true);
            b.writeInt(this.p.getId());
            b.writeBoolean(this.giant);
            b.writeBoolean(Feast.wide(p));
            b.writeBoolean(Feast.boosted(this));
            b.writeBoolean(combat);
            b.writeInt(this.life);
            if (this.life > 0) {
                Power.vec(b, this.giant ? this.home : this.parked);
            }
            b.writeInt(this.action);
            b.writeInt(this.flash);
            b.writeInt(this.aim);
            b.writeByte(castTicks);
            if(castTicks>0)vec(b,castPoint);
            b.writeInt(this.casting);
            b.writeByte(returning);
            b.writeFloat(homeYaw);
            b.writeFloat(parkedYaw);
            if(casting>0&&life==0)b.writeFloat(emerge);
            b.writeInt(this.held == null ? -1 : this.held.getId());
            b.writeInt(this.rift);
            if (this.rift > 0) {
                Power.vec(b, this.start);
                Power.vec(b, this.line);
                b.writeInt(trail.size());
                for(Vec3d point:trail) vec(b,point);
            }
            b.writeInt(this.plants.size());
            for (Plant f2 : this.plants) {
                Power.vec(b, f2.at);
                b.writeBoolean(f2.vine);
                b.writeInt(f2.sleep > 0 ? -f2.sleep : f2.bloom);
                b.writeInt(f2.bound != null ? f2.bound.getId() : (f2.focus != null ? f2.focus.getId() : -1));
                b.writeByte(f2.face.ordinal());
                b.writeByte(f2.reach);
                b.writeBoolean(f2.bound != null);
            }
            b.writeInt(this.shots.size());
            for (Shot s : this.shots) {
                Power.vec(b, s.pos);
                vec(b,s.speed);
                b.writeByte(s.age);
            }
            b.writeBoolean(q == this.p);
            if (q == this.p) {
                for (int i : this.cd) {
                    b.writeInt((int)i);
                }
                b.writeInt(this.charge);
                b.writeInt(Feast.flower(this)?600-bloomTicks:0);
                b.writeBoolean(Garden.fair((PlayerEntity)this.p));
                for (int i = 0; i < 3; ++i) {
                    b.writeBoolean(this.enabled(i));
                }
                List<String> names = this.p.getCommandTags().stream().filter(t -> t.startsWith("dg.") && t.length() == 39).toList();
                b.writeInt(names.size());
                for (String s : names) {
                    b.writeString(s.substring(3));
                }
                b.writeInt(this.marks.size());
                this.marks.forEach((e, m) -> {
                    b.writeInt(e.getId());
                    b.writeInt(m.stacks);
                });
                b.writeInt(this.reveal.size());
                for (LivingEntity e2 : this.reveal.keySet()) {
                    b.writeInt(e2.getId());
                }
            }
            ServerPlayNetworking.send(q,Garden.SYNC,b);
        }
    }

    static class Mark {
        int stacks;
        int expires;

        Mark() {
        }
    }

    class Plant {
        final Vec3d at;
        final boolean vine;
        final BlockPos base;
        final Direction face;
        Vec3d grip;
        int reach;
        int bloom = 800;
        int sleep;
        int wait;
        int noise;
        int wind;
        int snare;
        int disarm;
        LivingEntity focus;
        LivingEntity bound;
        LivingEntity worker;
        float health;
        float damage;

        void free() {
            if (Power.this.valid(this.bound)) {
                this.bound.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20, 1));
            }
            this.bound = null;
            this.focus = null;
            this.grip = null;
            this.reach = 0;
            this.noise = 0;
            this.wind = 0;
            this.snare = 0;
            this.wait = this.bloom > 0 ? 80 : 130;
        }

        Plant(Vec3d pos, boolean v, BlockPos block) {
            this(pos, v, block, Direction.UP);
        }

        Plant(Vec3d pos, boolean v, BlockPos block, Direction normal) {
            this.at = pos;
            this.vine = v;
            this.base = block;
            this.face = normal;
            this.wait = v ? 24 : 8;
        }

        double range() {
            return this.vine ? 5.0 : 10.0;
        }

        Vec3d tip() {
            return this.at.add(Vec3d.of((Vec3i)this.face.getVector()).multiply(this.vine ? 2.45 : 0.55));
        }

        void closeFlower() {
            this.bound = this.focus;
            this.health = this.bound.getHealth() + this.bound.getAbsorptionAmount();
            this.damage = 0.0f;
            this.snare = 100;
            Vec3d toward = this.bound.getPos().subtract(this.at).multiply(1.0, 0.0, 1.0).normalize();
            Vec3d resting = this.at.add(toward.multiply(1.34)).add(0.0, 0.15, 0.0);
            this.grip = this.bound.getPos();
            if (Power.this.level.isSpaceEmpty((Entity)this.bound, this.bound.getBoundingBox().offset(resting.subtract(this.grip))) && Power.this.clear(Power.this.mid(this.bound), resting.add(0.0, (double)this.bound.getHeight() * 0.5, 0.0))) {
                this.grip = resting;
            }
            Power.this.mark(this.bound, 3);
            this.reach = 100;
            Garden.sound(Power.this.p, "grab");
        }

        void tick() {
            LivingEntity target;
            if (this.sleep > 0) {
                if (--this.sleep == 0) {
                    this.bloom = 800;
                }
                return;
            }
            if (this.bloom > 0) {
                --this.bloom;
            }
            if (this.wait > 0) {
                --this.wait;
            }
            if (this.bound != null) {
                float now = this.bound.getHealth() + this.bound.getAbsorptionAmount();
                this.damage += Math.max(0.0f, this.health - now);
                this.health = now;
                if (!Power.this.valid(this.bound) || --this.snare <= 0 || this.damage >= 2.0f || Power.this.mid(this.bound).distanceTo(this.at) > 10.0) {
                    this.free();
                } else if (this.grip != null) {
                    Vec3d delta = this.grip.subtract(this.bound.getPos());
                    if (!Power.this.clear(Power.this.mid(this.bound), this.tip())) {
                        this.free();
                        return;
                    }
                    double leash = 2.2;
                    if (delta.lengthSquared() > leash * leash) {
                        double over = delta.length() - leash;
                        Vec3d step = delta.normalize().multiply(Math.min(over, 0.25));
                        if (Power.this.level.isSpaceEmpty((Entity)this.bound, this.bound.getBoundingBox().offset(step))) {
                            this.bound.requestTeleport(this.bound.getX() + step.x, this.bound.getY(), this.bound.getZ() + step.z);
                            this.bound.fallDistance = 0.0f;
                            Power.this.push(this.bound, Vec3d.ZERO);
                        } else {
                            this.grip = this.bound.getPos();
                        }
                    }
                }
                return;
            }
            if (!Power.this.level.isChunkLoaded(this.base)) {
                return;
            }
            if (this.bloom == 0 && Power.this.time % 4 == 0) {
                LivingEntity w = Power.this.near(this.at, 1.9).stream().filter(e -> e instanceof PlayerEntity && e.isSneaking() && e.getMainHandStack().isEmpty()).findFirst().orElse(null);
                if (w != this.worker) {
                    this.worker = w;
                    this.disarm = 0;
                }
                if (w instanceof ServerPlayerEntity) {
                    ServerPlayerEntity q = (ServerPlayerEntity)w;
                    Garden.msg(q, "\u041e\u0431\u0435\u0437\u0432\u0440\u0435\u0436\u0438\u0432\u0430\u043d\u0438\u0435  " + ++this.disarm * 10 + "%");
                    if (this.disarm >= 10) {
                        this.sleep = 600;
                        Power.this.mark((LivingEntity)q, 2);
                        this.focus = null;
                        this.worker = null;
                        this.wind = 0;
                        return;
                    }
                }
            }
            if (Power.this.time % 4 == 0 && (target = (LivingEntity)Power.this.near(this.at, this.range()).stream().filter(e -> !(e instanceof PlayerEntity) || !((PlayerEntity)e).isSneaking()).filter(e -> (e.isSprinting() || e.isUsingItem() || e.handSwinging || e instanceof MobEntity && e.getVelocity().horizontalLengthSquared() > 0.001) && Power.this.clear(this.tip(), Power.this.mid((LivingEntity)e))).min(Comparator.comparingDouble(e -> this.at.distanceTo(Power.this.mid((LivingEntity)e)))).orElse(null)) != null && this.wind == 0) {
                this.focus = target;
                this.noise = 30;
                Power.this.reveal.put(target, Power.this.time + 60);
            }
            if (this.noise > 0) {
                --this.noise;
            }
            if (!Power.this.valid(this.focus) || this.focus instanceof PlayerEntity && ((PlayerEntity)this.focus).isSneaking() || this.noise == 0 || this.at.distanceTo(Power.this.mid(this.focus)) > this.range() + 1.0 || !Power.this.clear(this.tip(), Power.this.mid(this.focus))) {
                if (this.wind > 0) {
                    this.wait = this.bloom > 0 ? 80 : 130;
                }
                this.reach = 0;
                this.wind = 0;
                this.focus = null;
                return;
            }
            if (this.wait > 0) {
                return;
            }
            if (this.vine) {
                if (this.wind == 0) {
                    this.wind = this.bloom > 0 ? 8 : 12;
                    Power.this.dust(this.tip(), 8);
                } else if (--this.wind == 0) {
                    this.closeFlower();
                } else {
                    this.reach = Math.max(0, 100 - 100 * this.wind / (this.bloom > 0 ? 8 : 12));
                }
            } else {
                Vec3d d = Power.this.mid(this.focus).subtract(this.tip());
                Vec3d velocity = focus.getPos().subtract(focus.prevX,focus.prevY,focus.prevZ);
                if(velocity.lengthSquared()<.00001) velocity=focus.getVelocity();
                Vec3d lead=velocity.multiply(1, .35, 1).multiply(Balance.lead(d.length()));
                if(lead.length()>1.45) lead=lead.normalize().multiply(1.45);
                if(!clear(tip(),mid(focus).add(lead))) lead=Vec3d.ZERO;
                shots.add(new Shot(tip(), d.add(lead).normalize().multiply(Balance.SPEED), 0));
                this.wait = this.bloom > 0 ? 10 : 16;
                Power.this.level.playSound(null, BlockPos.ofFloored((Position)this.at), Garden.sounds.get("shot"), SoundCategory.PLAYERS, 0.17f, 1.0f);
            }
        }
    }

    record Shot(Vec3d pos, Vec3d speed, int age) {
    }
}


