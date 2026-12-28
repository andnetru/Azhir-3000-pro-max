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

public final class Orchard extends PersistentState {
    static final Item APPLE=Registry.register(Registries.ITEM,Garden.id("death_apple"),new Item(new Item.Settings().maxCount(1).rarity(Rarity.EPIC)));
    static final Item SWORD=Registry.register(Registries.ITEM,Garden.id("death_sword"),new SwordItem(ToolMaterials.NETHERITE,6,-2.3f,new Item.Settings().rarity(Rarity.EPIC).maxCount(1)));
    static final Type<Orchard> TYPE=new Type<>(Orchard::new,Orchard::new,null);
    final Set<Long> barns=new HashSet<>(),visited=new HashSet<>();
    final ArrayDeque<BlockPos> checks=new ArrayDeque<>();
    final ArrayDeque<ChunkPos> sites=new ArrayDeque<>();
    final Set<BlockPos> loaded=new HashSet<>();
    final Map<UUID,Object> screens=new HashMap<>();
    boolean paper;
    int count,taken,pending;
    static final int ALL=31;
    boolean started;
    int[] generations=new int[5];
    Orchard(){}
    Orchard(NbtCompound n){
        started=n.getBoolean("started");paper=n.getBoolean("note");count=n.getInt("count");taken=n.getInt("taken");pending=n.getInt("lost");
        if(n.getIntArray("serials").length==5)generations=n.getIntArray("serials");
        for(long b:n.getLongArray("barns"))barns.add(b);
        for(long b:n.getLongArray("visited"))visited.add(b);
    }
    public NbtCompound writeNbt(NbtCompound n){
        n.putBoolean("started",started);n.putBoolean("note",paper);n.putInt("count",count);n.putInt("taken",taken);n.putInt("lost",pending);
        n.putIntArray("serials",generations);n.putLongArray("barns",new ArrayList<>(barns));n.putLongArray("visited",new ArrayList<>(visited));return n;
    }
    static Orchard of(ServerWorld w){return w.getServer().getOverworld().getPersistentStateManager().getOrCreate(TYPE,"garden_relics");}
    ItemStack relic(int id,boolean sword){
        ItemStack stack=new ItemStack(sword?SWORD:APPLE);
        NbtCompound data=new NbtCompound();data.putInt("apple",id);data.putInt("serial",generations[id]);
        stack.setNbt(data);return stack;
    }
    int id(ItemStack stack){
        if(!stack.isOf(APPLE)&&!stack.isOf(SWORD))return -1;
        var tag=stack.getNbt();
        if(tag==null)return -1;
        NbtCompound data=tag;int id=data.getInt("apple");
        return id>=0&&id<count&&data.contains("apple")&&generations[id]==data.getInt("serial")?id:-1;
    }
    public static void lost(ItemEntity e){
        if(!(e.getWorld() instanceof ServerWorld w)||e.getStack().isEmpty()||!e.isRemoved()||
            !(e.getStack().isOf(APPLE)||e.getStack().isOf(SWORD)))return;
        if(!e.getRemovalReason().shouldDestroy())return;
        var state=of(w);int id=state.id(e.getStack());if(id<0)return;
        state.generations[id]++;state.pending|=1<<id;state.taken&=~(1<<id);state.markDirty();
    }
    static void init(){
        ServerChunkEvents.CHUNK_LOAD.register((w,c)->{
            if(w.getRegistryKey()!=World.OVERWORLD)return;
            var state=of(w);
            for(var pos:c.getBlockEntityPositions())if(c.getBlockState(pos).getBlock() instanceof ChestBlock){
                state.loaded.add(pos);state.checks.add(pos);
            }
            ChunkPos cp=c.getPos();
            if(state.started&&Math.floorMod(new java.util.Random(cp.toLong()^w.getSeed()).nextInt(),128)==0&&!state.visited.contains(cp.toLong()))state.sites.add(cp);
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((w,c)->{
            if(w.getRegistryKey()==World.OVERWORLD)of(w).loaded.removeAll(c.getBlockEntityPositions());
        });
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((h,server)->of(server.getOverworld()).screens.remove(h.player.getUuid()));
        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((user,w,h)->{
            var held=user.getStackInHand(h);
            if(!held.isOf(APPLE)||w.getRegistryKey()!=World.OVERWORLD)return TypedActionResult.pass(held);
            if(user instanceof ServerPlayerEntity p){
                var state=of(p.getServerWorld());
                var nearest=state.barns.stream().map(BlockPos::fromLong).min(Comparator.comparingDouble(q->q.getSquaredDistance(p.getBlockPos())));
                Garden.msg(p,nearest.map(q->"Амбар  •  X "+q.getX()+"  Z "+q.getZ()).orElse("Ищи свободные равнины дальше от дома"));
            }
            return TypedActionResult.success(held);
        });
        ServerTickEvents.END_SERVER_TICK.register(server->{
            ServerWorld w=server.getOverworld();var state=of(w);
            for(int i=0;i<32&&!state.checks.isEmpty();i++)state.inspect(w,state.checks.poll());
            if(state.pending!=0&&w.getTime()%20==0)state.restore(w);
            if(!state.sites.isEmpty()&&w.getTime()%4==0)state.buildBarn(w,state.sites.poll());
            for(var p:server.getPlayerManager().getPlayerList())state.track(p);
        });
        UseEntityCallback.EVENT.register((user,w,h,e,hit)->{
            if(!(e instanceof ItemFrameEntity f)||!f.getCommandTags().contains("dg.barn"))return ActionResult.PASS;
            if(user instanceof ServerPlayerEntity p&&!p.isSpectator()){
                var state=of(p.getServerWorld());var held=p.getStackInHand(h);int id=state.id(held);
                if(id<0||!held.isOf(APPLE)||!state.barns.contains(f.getBlockPos().asLong())){
                    Garden.msg(p,"Положи яблоко смерти в рамку");return ActionResult.FAIL;
                }
                f.setHeldItemStack(new ItemStack(Items.SKELETON_SKULL));
                state.generations[id]++;state.markDirty();
                p.setStackInHand(h,state.relic(id,true));Garden.sound(p,"wake");
                p.getServerWorld().spawnParticles(ParticleTypes.TOTEM_OF_UNDYING,f.getX(),f.getY(),f.getZ(),44,.4,.5,.4,.12);
            }
            return ActionResult.SUCCESS;
        });
    }
    static int free(ChestBlockEntity c,ServerWorld w){
        int start=w.random.nextInt(c.size());
        for(int i=0;i<c.size();i++){int idx=(i+start)%c.size();if(c.getStack(idx).isEmpty())return idx;}
        return -1;
    }
    void inspect(ServerWorld w,BlockPos b){
        if((paper&&count>=5)||!w.isChunkLoaded(b)||!(w.getBlockEntity(b) instanceof ChestBlockEntity c))return;
        var table=c.getLootTableId();if(table==null||!table.getPath().startsWith("chests/village/"))return;
        boolean note=!paper&&b.isWithinDistance(w.getSpawnPos(),20000);
        boolean fruit=count<5&&w.random.nextInt(3)==0;
        if(!note&&!fruit)return;
        int slot=free(c,w);
        if(note&&slot>=0){
            ItemStack sheet=new ItemStack(Items.PAPER);sheet.setCustomName(Text.literal("Эта записка добавляет мод на Ажира."));
            c.setStack(slot,sheet);paper=true;slot=free(c,w);
        }
        if(fruit&&slot>=0)c.setStack(slot,relic(count++,false));
        c.markDirty();markDirty();
    }
    void restore(ServerWorld w){
        if(loaded.isEmpty())return;
        List<BlockPos> candidates=new ArrayList<>(loaded);Collections.shuffle(candidates,new java.util.Random(w.random.nextLong()));
        for(BlockPos b:candidates){
            if(!w.isChunkLoaded(b)||!(w.getBlockEntity(b) instanceof ChestBlockEntity chest)){loaded.remove(b);continue;}
            int slot=free(chest,w);if(slot<0)continue;
            int id=Integer.numberOfTrailingZeros(pending);
            chest.setStack(slot,relic(id,false));chest.markDirty();pending&=~(1<<id);markDirty();return;
        }
    }
    void voice(ServerPlayerEntity p,String sound,String line){
        p.playSound(Garden.sounds.get(sound),net.minecraft.sound.SoundCategory.VOICE,1,1);
        p.sendMessage(Text.literal("§a"+line),false);
    }
    void track(ServerPlayerEntity p){
        if(p.currentScreenHandler instanceof GenericContainerScreenHandler menu){
            if(screens.put(p.getUuid(),menu)!=menu){
                var inv=menu.getInventory();
                for(int i=0;i<inv.size();i++){
                    var stack=inv.getStack(i);int id=id(stack);
                    if(stack.isOf(APPLE)&&id>=0&&(taken&(1<<id))==0){voice(p,"help","ПОМОГИТЕ, ОНИ КУПИЛИ ЯБЛОКО СМЕРТИ!!!");break;}
                }
            }
        }else screens.remove(p.getUuid());
        if(count==0||taken==ALL)return;
        for(int i=-1;i<p.getInventory().size();i++){
            var stack=i<0?p.currentScreenHandler.getCursorStack():p.getInventory().getStack(i);
            if(!stack.isOf(APPLE)&&!stack.isOf(SWORD))continue;
            int id=id(stack);
            if(id<0){if(!p.isCreative())stack.setCount(0);continue;}
            if((taken&(1<<id))==0){
                started=true;taken|=1<<id;markDirty();voice(p,"barn","ОТНЕСИТЕ ЯБЛОКО СМЕРТИ В АМБАР!!!");
            }
        }
    }
    void buildBarn(ServerWorld w,ChunkPos cp){
        BlockPos at=cp.getBlockPos(1,0,1);
        if(!w.isChunkLoaded(at)||barns.stream().anyMatch(v->BlockPos.fromLong(v).isWithinDistance(cp.getBlockPos(7,80,7),320))||!visited.add(cp.toLong()))return;
        markDirty();
        int high=-100,low=400;
        for(int x=0;x<13;x++)for(int z=0;z<15;z++){
            int y=w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,at.getX()+x,at.getZ()+z);
            var ground=w.getBlockState(at.add(x,y-1,z));
            if(!ground.isOf(Blocks.GRASS_BLOCK)&&!ground.isOf(Blocks.DIRT)&&!ground.isOf(Blocks.PODZOL)&&!ground.isOf(Blocks.SNOW_BLOCK))return;
            high=Math.max(y,high);low=Math.min(y,low);
        }
        if(high-low>3||high+12>=w.getTopY())return;
        // Keep the doorway accessible even when the terrain rises at the chunk edge.
        // The entire landing lies inside this chunk. Skip unsuitable sites without carving.
        for(int x=5;x<=7;x++){
            int y=w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,at.getX()+x,at.getZ()-1);
            if(y<high||y>high+1)return;
            BlockPos foot=at.add(x,y-1,-1);
            if(!w.getBlockState(foot).isSideSolidFullSquare(w,foot,Direction.UP)||!w.getFluidState(foot).isEmpty())return;
            for(int j=1;j<=3;j++)if(!w.getBlockState(foot.up(j)).isReplaceable()||!w.getFluidState(foot.up(j)).isEmpty())return;
        }
        at=at.withY(high);
        for(BlockPos b:BlockPos.iterate(at,at.add(12,11,14)))if(!w.getBlockState(b).isReplaceable()||!w.getFluidState(b).isEmpty())return;
        var template=w.getStructureTemplateManager().getTemplate(Garden.id("barn"));
        if(template.isEmpty()||!template.get().place(w,at,at,new StructurePlacementData(),w.random,2))return;
        for(int x=0;x<13;x++)for(int z=0;z<15;z++)for(int i=1;i<=3;i++){
            BlockPos foot=at.add(x,-i,z);if(!w.getBlockState(foot).isReplaceable())break;
            w.setBlockState(foot,Blocks.COBBLESTONE.getDefaultState());
        }
        var frame=new ItemFrameEntity(w,at.add(6,3,13),Direction.NORTH);
        frame.addCommandTag("dg.barn");frame.setInvulnerable(true);frame.setSilent(true);
        w.spawnEntity(frame);barns.add(frame.getBlockPos().asLong());
        int riders=w.random.nextBetween(5,10);
        for(int i=0;i<riders;i++){
            var pillager=EntityType.PILLAGER.create(w);if(pillager==null)continue;
            pillager.setPosition(Vec3d.ofBottomCenter(at.add(2+2*(i%5),1,5+4*(i/5))));
            pillager.equipStack(EquipmentSlot.MAINHAND,new ItemStack(Items.CROSSBOW));pillager.setPersistent();
            w.spawnEntity(pillager);
        }
    }
    static boolean cast(ServerPlayerEntity p,int k){
        if(k!=14&&k!=15)return false;
        if(!p.getMainHandStack().isOf(SWORD)||p.getItemCooldownManager().isCoolingDown(SWORD)||Rituals.blocked(p)||Garden.cannotEat(p))return true;
        var w=p.getServerWorld();
        boolean blast=k==15;
        for(int i=blast?0:-1;i<=(blast?0:1);i++){
            var ball=new SnowballEntity(w,p){
                @Override protected void onCollision(HitResult hit){
                    Vec3d b=hit.getPos();
                    if(blast)w.createExplosion(p,b.x,b.y,b.z,3.8f,World.ExplosionSourceType.NONE);
                    else if(hit instanceof EntityHitResult target)target.getEntity().damage(w.getDamageSources().thrown(this,p),11);
                    w.spawnParticles(ParticleTypes.HAPPY_VILLAGER,b.x,b.y,b.z,21,.36,.33,.36,.02);
                    discard();
                }
            };
            ball.setItem(new ItemStack(APPLE));ball.setVelocity(p.getRotationVec(1).rotateY(.18f*i).multiply(blast?1.18:1.75));
            w.spawnEntity(ball);
        }
        p.getItemCooldownManager().set(SWORD,blast?180:60);Garden.sound(p,"shot");return true;
    }
}
