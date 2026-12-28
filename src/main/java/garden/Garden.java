/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.api.ModInitializer
 *  net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
 *  net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents
 *  net.fabricmc.fabric.api.loot.v2.LootTableEvents
 *  net.fabricmc.fabric.api.networking.v1.PacketByteBufs
 *  net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
 *  net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
 *  net.minecraft.entity.attribute.EntityAttributeInstance
 *  net.minecraft.entity.attribute.EntityAttributeModifier
 *  net.minecraft.entity.attribute.EntityAttributeModifier$Operation
 *  net.minecraft.entity.attribute.EntityAttributes
 *  net.minecraft.entity.effect.StatusEffectInstance
 *  net.minecraft.entity.effect.StatusEffects
 *  net.minecraft.entity.player.PlayerEntity
 *  net.minecraft.item.Item
 *  net.minecraft.item.Item$Settings
 *  net.minecraft.item.ItemConvertible
 *  net.minecraft.item.ItemGroups
 *  net.minecraft.item.ItemStack
 *  net.minecraft.item.Items
 *  net.minecraft.loot.LootPool
 *  net.minecraft.loot.LootTables
 *  net.minecraft.loot.condition.RandomChanceLootCondition
 *  net.minecraft.loot.entry.ItemEntry
 *  net.minecraft.loot.entry.LootPoolEntry$Builder
 *  net.minecraft.network.PacketByteBuf
 *  net.minecraft.registry.Registries
 *  net.minecraft.registry.Registry
 *  net.minecraft.registry.RegistryKey
 *  net.minecraft.server.network.ServerPlayerEntity
 *  net.minecraft.sound.SoundCategory
 *  net.minecraft.sound.SoundEvent
 *  net.minecraft.text.Text
 *  net.minecraft.util.Hand
 *  net.minecraft.util.Identifier
 *  net.minecraft.util.Rarity
 *  net.minecraft.util.TypedActionResult
 *  net.minecraft.world.World
 */
package garden;

import garden.Power;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.entry.LootPoolEntry;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class Garden
implements ModInitializer {
    public static final boolean EXTRA=net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("dusk_relics");

    public static final net.minecraft.potion.Potion AZURA_HASTE_POTION = net.minecraft.registry.Registry.register(
        net.minecraft.registry.Registries.POTION,
        Garden.id("azura_haste"),
        new net.minecraft.potion.Potion("azura_haste", new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.HASTE, 3600, 0))
    );

    static final Identifier KEY = Garden.id("key");
    static final Identifier SYNC = Garden.id("sync_v22");
    static final String FAIR = "dg.fair";
    static final String ACTIVE = "dg.active";
    static final Map<UUID, Power> powers = new HashMap<UUID, Power>();
    static final Map<String, SoundEvent> sounds = new HashMap<String, SoundEvent>();
    static final Item ON = new Relic(true);
    static final Item OFF = new Relic(false);
    static final UUID VITALITY = UUID.fromString("0525211a-8547-4b6a-9c04-f52335c17bd4");

    static Identifier id(String key) {
        return new Identifier("duskgarden", key);
    }

    static boolean fair(PlayerEntity p) {
        return p.getCommandTags().contains(FAIR);
    }

    public static boolean protectedByVines(ServerPlayerEntity p) {
        return Garden.active((PlayerEntity)p) && Garden.fair((PlayerEntity)p);
    }

    /** True while the player is in combat form: armour, protection, shields and totems do not apply. */
    public static boolean bare(ServerPlayerEntity p) {
        return p.getCommandTags().contains(ACTIVE)&&!Garden.fair(p);
    }

    static void sound(ServerPlayerEntity p, String s) {
        p.getWorld().playSound(null, p.getBlockPos(), sounds.get(s), SoundCategory.PLAYERS, 0.33f, 0.96f + p.getRandom().nextFloat() * 0.08f);
    }

    static void msg(ServerPlayerEntity p, String s) {
        p.sendMessage((Text)Text.literal((String)s), true);
    }

    public static boolean cannotEat(PlayerEntity p) {
        if(!(p instanceof ServerPlayerEntity))return false;
        Power power=powers.get(p.getUuid());
        return Core.blocked(p)||power!=null&&(power.giant||power.casting>0);
    }

    public static boolean active(PlayerEntity p) {
        return p.getCommandTags().contains(ACTIVE)||Feast.head(p,Feast.HAT);
    }

    static void vitality(ServerPlayerEntity p, boolean on) {
        on=on&&bare(p);
        double extra=Feast.full(p)?780:280;
        EntityAttributeInstance hp = p.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (hp == null || (on ? hp.getModifier(VITALITY)!=null && hp.getModifier(VITALITY).getValue()==extra : hp.getModifier(VITALITY)==null)) {
            return;
        }
        float fraction = p.getHealth() / Math.max(1.0f, p.getMaxHealth());
        if (on) {
            if(hp.getModifier(VITALITY)!=null)hp.removeModifier(VITALITY);
            hp.addPersistentModifier(new EntityAttributeModifier(VITALITY,"Vines vitality",extra,EntityAttributeModifier.Operation.ADDITION));
        } else {
            hp.removeModifier(VITALITY);
        }
        if (p.isAlive()) {
            p.setHealth(Math.max(0.01f, fraction * p.getMaxHealth()));
        }
    }

    static void clear(ServerPlayerEntity p) {
        Power s = powers.remove(p.getUuid());
        if (s != null) {
            s.reset();Feast.stop(p);
        }
        if (ServerPlayNetworking.canSend((ServerPlayerEntity)p, (Identifier)SYNC)) {
            ServerPlayNetworking.send(p,SYNC,PacketByteBufs.create().writeBoolean(false));
        }
    }

    public void onInitialize() {
        
        Feast.init();
        Core.init();
        if(EXTRA){Rituals.init();Sanctuary.init();}else AzhirNote.init();
        Registry.register((Registry)Registries.ITEM, (Identifier)Garden.id("activator"), (Object)ON);
        Registry.register((Registry)Registries.ITEM, (Identifier)Garden.id("deactivator"), (Object)OFF);
        for (String s : "wake release spike seed bind grab toss summon claw slam rift shot".concat(EXTRA?" help barn":"").split(" ")) {
            sounds.put(s, (SoundEvent)Registry.register((Registry)Registries.SOUND_EVENT, (Identifier)Garden.id(s), (Object)SoundEvent.of((Identifier)Garden.id(s))));
        }
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> {
            e.add((ItemConvertible)ON);
            e.add((ItemConvertible)OFF);
            if(EXTRA)e.add(Rituals.DAGGER);
            if(EXTRA)e.add(Rituals.ESSENCE);
        });
        LootTableEvents.MODIFY.register((rm,lm,key,b,src) -> {
            if (key.equals((Object)LootTables.ANCIENT_CITY_CHEST)) {
                if(EXTRA)b.pool(LootPool.builder().conditionally(RandomChanceLootCondition.builder(.22f)).with(ItemEntry.builder(Rituals.ESSENCE)));
                b.pool(LootPool.builder().conditionally(RandomChanceLootCondition.builder((float)0.05f)).with((LootPoolEntry.Builder)ItemEntry.builder((ItemConvertible)ON)));
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(KEY,(server,p,h,buf,out)->{
            if(buf.readableBytes()<1)return;
            short k = buf.readUnsignedByte();
            if(buf.readableBytes()!=(k==9?16:0))return;
            UUID who = k == 9 ? buf.readUuid() : null;
            server.execute(() -> {
                if(!p.isAlive() || p.isSpectator() || EXTRA&&Rituals.locked(p)) return;
                Power s = powers.get(p.getUuid());
                if (EXTRA&&(Rituals.key(p,k,s)||Orchard.cast(p,k))) return;
                if (s != null && s.p == p && Garden.active((PlayerEntity)p) && p.isAlive() && !p.isSpectator() && s.level == p.getWorld()) {
                    s.key(k, who);
                }
            });
        });
        ServerPlayerEvents.COPY_FROM.register((a, b, alive) -> {
            for (String t : a.getCommandTags()) {
                if (!t.startsWith("dg.")) continue;
                b.addCommandTag(t);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> {
            Power s = powers.remove(h.player.getUuid());
            if (s != null) {
                s.reset();
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> powers.clear());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                Power s;
                if (p.isAlive()) {
                    Garden.vitality(p, Garden.active((PlayerEntity)p));
                }
                if (!((s = powers.get(p.getUuid())) == null || s.p == p && s.level == p.getWorld() && p.isAlive() && !p.isSpectator() && Garden.active((PlayerEntity)p))) {
                    Garden.clear(p);
                }
                if (!Garden.active((PlayerEntity)p) || !p.isAlive() || p.isSpectator()) continue;
                powers.computeIfAbsent(p.getUuid(), u -> new Power(p)).tick();
            }
        });
    }

    static class Relic
    extends Item {
        final boolean on;

        Relic(boolean on) {
            super(new Item.Settings().maxCount(1).rarity(Rarity.EPIC));
            this.on = on;
        }

        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (user instanceof ServerPlayerEntity) {
                ServerPlayerEntity p = (ServerPlayerEntity)user;
                if (p.getCommandTags().contains(ACTIVE) == this.on) {
                    Garden.msg(p, this.on ? "\u041b\u043e\u0437\u044b \u0443\u0436\u0435 \u0430\u043a\u0442\u0438\u0432\u043d\u044b" : "\u041b\u043e\u0437\u044b \u043d\u0435 \u0430\u043a\u0442\u0438\u0432\u043d\u044b");
                    return TypedActionResult.fail(stack);
                }
                if (this.on) {
                    if (p.experienceLevel < 10) {
                        Garden.msg(p, "\u041d\u0443\u0436\u043d\u043e 10 \u0443\u0440\u043e\u0432\u043d\u0435\u0439 \u043e\u043f\u044b\u0442\u0430");
                        return TypedActionResult.fail(stack);
                    }
                    if (!p.addCommandTag(Garden.ACTIVE)) {
                        return TypedActionResult.fail(stack);
                    }
                    Garden.vitality(p, true);
                    p.addExperienceLevels(-10);
                    stack = ItemStack.EMPTY;
                    Garden.msg(p, "Лозы активны • B — бой, N — цели");
                    Garden.sound(p, "wake");
                } else {
                    Garden.clear(p);
                    p.removeCommandTag(Garden.ACTIVE);
                    p.removeCommandTag(Feast.HEAVY);
                    Garden.vitality(p, false);
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 60, 4));
                    p.dropItem(new ItemStack((ItemConvertible)Items.GOLD_NUGGET, 9), false);
                    stack = new ItemStack((ItemConvertible)ON);
                    Garden.sound(p, "release");
                    Garden.msg(p, "\u041b\u043e\u0437\u044b \u0441\u043d\u044f\u0442\u044b");
                }
                p.setStackInHand(hand, stack);
            }
            return TypedActionResult.success(stack, (boolean)world.isClient);
        }
    }
}
