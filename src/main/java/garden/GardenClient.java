/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.authlib.GameProfile
 *  net.fabricmc.api.ClientModInitializer
 *  net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
 *  net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper
 *  net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
 *  net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
 *  net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback
 *  net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents
 *  net.fabricmc.fabric.api.networking.v1.PacketByteBufs
 *  net.minecraft.client.MinecraftClient
 *  net.minecraft.client.font.TextRenderer
 *  net.minecraft.client.gui.DrawContext
 *  net.minecraft.client.gui.Element
 *  net.minecraft.client.gui.screen.Screen
 *  net.minecraft.client.gui.widget.ButtonWidget
 *  net.minecraft.client.network.ClientPlayerEntity
 *  net.minecraft.client.network.PlayerListEntry
 *  net.minecraft.client.option.KeyBinding
 *  net.minecraft.client.util.InputUtil$Key
 *  net.minecraft.client.util.InputUtil$Type
 *  net.minecraft.network.PacketByteBuf
 *  net.minecraft.text.Text
 *  net.minecraft.util.Identifier
 *  net.minecraft.util.math.Vec3d
 */
package garden;

import com.mojang.authlib.GameProfile;
import garden.Garden;
import garden.Mesh;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public class GardenClient
implements ClientModInitializer {
    static final Map<Integer, View> views = new HashMap<Integer, View>();
    static final KeyBinding[] keys = new KeyBinding[7];
    static boolean mode;
    static int clock;

    static MinecraftClient mc() {
        return MinecraftClient.getInstance();
    }

    static View mine() {
        return GardenClient.mc().player == null ? null : views.get(GardenClient.mc().player.getId());
    }

    public static boolean customHealth() {
        return GardenClient.mine() != null && !GardenClient.mine().fair && GardenClient.mc().getCameraEntity() == GardenClient.mc().player;
    }

    public static boolean violetHearts() {
        return GardenClient.mine() != null && GardenClient.mine().fair && GardenClient.mc().getCameraEntity() == GardenClient.mc().player;
    }

    public static boolean replaceBody(int id){
        View v=views.get(id);
        return Garden.EXTRA&&RiteClient.hidden(id)||v!=null&&(v.giant||v.cast>0||v.returning>0);
    }
    public static double thirdPersonDistance(double vanilla){
        View v=mine();
        if(v==null||mc().getCameraEntity()!=mc().player)return vanilla;
        if(v.giant)return Math.max(vanilla,v.wide?8.5:7.0);
        return v.wide?Math.max(vanilla,6.0):vanilla;
    }

    public static double viewSpeed(Object player,double speed){
        if(player!=mc().player||player!=mc().getCameraEntity())return speed;
        View v=mine();
        if(v==null||(!v.giant&&!v.wide))return speed;
        var attribute=mc().player.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        var mass=attribute==null?null:attribute.getModifier(Feast.MASS);
        if(mass==null)return speed;
        // Only undo the server's movement penalty for the camera, never for physics.
        return v.wide?mc().player.getAbilities().getWalkSpeed():speed/Math.max(.001,1+mass.getValue());
    }

    public static boolean casting(){
        View v=mine();
        return v!=null&&v.cast>0&&mc().getCameraEntity()==mc().player;
    }
    public static float[] summonCamera(float dt){
        View v=mine();
        if(v==null||v.cast<=0||v.life>0||mc().getCameraEntity()!=mc().player)return null;
        float turn=(float)Balance.ease(v.rise(dt));
        return new float[]{v.homeYaw, v.emerge*(.18f+.22f*turn), 19+24*turn, 19-7*turn};
    }
    public static boolean hideHand(){
        var p=mc().player;
        return p!=null&&(giant(p.getId())||mine()!=null&&mine().cast>0||Garden.EXTRA&&RiteClient.views.get(p.getId())!=null&&RiteClient.views.get(p.getId()).used>0);
    }

    public static boolean giant(int id) {
        View v = views.get(id);
        return v != null && v.giant;
    }

    public static boolean lit(int id) {
        View v = GardenClient.mine();
        return v != null && (v.reveal.contains(id) || v.marks.containsKey(id));
    }

    public static boolean fighting() {
        View v = GardenClient.mine();
        if(Garden.EXTRA&&mc().player!=null&&mc().player.getMainHandStack().isOf(Orchard.SWORD)&&(v==null||!v.giant))return false;
        return Garden.EXTRA&&RiteClient.dagger() || v != null && (mode || v.aim > 0 || v.held >= 0 || v.giant);
    }

    public static void send(int k, UUID u) {
        if (!ClientPlayNetworking.canSend((Identifier)Garden.KEY)) {
            return;
        }
        PacketByteBuf b = PacketByteBufs.create();
        b.writeByte(k);
        if (u != null) {
            b.writeUuid(u);
        }
        ClientPlayNetworking.send(Garden.KEY,b);
    }

    static Vec3d vec(PacketByteBuf b) {
        return new Vec3d(b.readDouble(), b.readDouble(), b.readDouble());
    }

    public void onInitializeClient() {
        Config.load();
        if(Garden.EXTRA)ItemIcons.init();
        ContentClient.init();
        if(Garden.EXTRA)RiteClient.init();
        int[] codes = new int[]{66, 90, 82, 71, 86, 78, 72};
        for (int i = 0; i < 7; ++i) {
            String name = i == 0 ? "mode" : (i == 4 ? "summon" : (i == 6 ? "hitboxes" : String.valueOf(i)));
            GardenClient.keys[i] = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.garden." + name, codes[i], "key.categories.garden"));
        }
        ClientPlayNetworking.registerGlobalReceiver(Garden.SYNC,(client,h,b,sender)->{
            View v = b.readBoolean() ? new View(b) : null;
            client.execute(() -> {
                if (v == null) {
                    views.values().removeIf(x -> x.own);
                    mode = false;
                } else {
                    v.last = clock;
                    View old=views.get(v.id);
                    if(old!=null&&v.giant&&old.giant)v.gait=old.gait;
                    if(old!=null&&!v.giant&&v.held<0&&v.aim==0&&v.castPoint==null&&client.world!=null){
                        if(old.held>=0||old.aim>0){
                            var target=client.world.getEntityById(old.held>=0?old.held:v.id);
                            if(target!=null)v.releasePoint=old.held>=0?target.getBoundingBox().getCenter():
                                target.getEyePos().add(target.getRotationVector().multiply(1.65))
                                    .add(net.minecraft.util.math.Vec3d.fromPolar(0,target.getYaw()).crossProduct(Guardian.UP).multiply(.61));
                        }else if(old.releasePoint!=null){
                            v.releaseAge=old.releaseAge+Math.max(0,clock-old.last);
                            if(v.releaseAge<6)v.releasePoint=old.releasePoint;
                        }
                    }
                    views.put(v.id, v);
                    if(v.own)mode=v.combat;
                }
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> {
            views.clear();
            mode = false;
        });
        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            ++clock;
            if(mc().world!=null)for(View view:views.values())if(view.giant){
                var actor=mc().world.getEntityById(view.id);
                if(actor!=null)view.gait.tick(actor);
            }
            views.values().removeIf(s -> clock - s.last > 12);
            for (int i = 0; i < 7; ++i) {
                while (keys[i].wasPressed()) {
                    if (c.player==null || c.currentScreen != null) continue;
                    if(Garden.EXTRA&&!giant(c.player.getId())&&c.player.getMainHandStack().isOf(Orchard.SWORD)&&(i==1||i==2)){send(i+13,null);continue;}
                    if(Garden.EXTRA&&RiteClient.dagger() && (i==0||i==1||i==2||i==4)){
                        send(i==0?11:i,null);continue;
                    }
                    if (GardenClient.mine() == null) continue;
                    if (i == 0) {
                        mode = !mode;
                        send(mode?12:13,null);
                        c.player.sendMessage((Text)Text.literal((String)(mode ? "\u041b\u043e\u0437\u044b \u2022 \u0411\u043e\u0435\u0432\u043e\u0439 \u0440\u0435\u0436\u0438\u043c" : "\u041b\u043e\u0437\u044b \u2022 \u041e\u0431\u044b\u0447\u043d\u044b\u0439 \u0440\u0435\u0436\u0438\u043c")), true);
                        continue;
                    }
                    if (i == 5) {
                        c.setScreen((Screen)new Targets());
                        continue;
                    }
                    if (i == 6) {
                        Config.hitboxes = !Config.hitboxes;
                        Config.save();
                        c.player.sendMessage((Text)Text.literal(Config.hitboxes ? "\u041b\u043e\u0437\u044b \u2022 \u0425\u0438\u0442\u0431\u043e\u043a\u0441\u044b \u0432\u043a\u043b" : "\u041b\u043e\u0437\u044b \u2022 \u0425\u0438\u0442\u0431\u043e\u043a\u0441\u044b \u0432\u044b\u043a\u043b"), true);
                        continue;
                    }
                    GardenClient.send(i, null);
                }
            }
        });
        HudRenderCallback.EVENT.register((g, t) -> GardenClient.hud(g));
        WorldRenderEvents.AFTER_ENTITIES.register(Mesh::render);
    }

    static String key(int i) {
        InputUtil.Key k = KeyBindingHelper.getBoundKeyOf((KeyBinding)keys[i]);
        int code = k.getCode();
        if (k.getCategory() == InputUtil.Type.KEYSYM && code >= 65 && code <= 90) {
            return Character.toString((char)code);
        }
        return keys[i].getBoundKeyLocalizedText().getString();
    }

    static void icon(DrawContext g, int i, int x, int y) {
        g.drawTexture(Garden.id("textures/glyphs.png"), x, y, (float)(i * 16), 0.0f, 16, 16, 160, 16);
    }

    static void panel(DrawContext g, int x, int y, int w, int h, int edge, int bg) {
        g.fill(x + 1, y, x + w - 1, y + h, -16119789);
        g.fill(x, y + 1, x + w, y + h - 1, -16119789);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, edge);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, bg);
        g.fill(x + 2, y + h - 3, x + w - 2, y + h - 2, 1678049293);
    }

    static void hud(DrawContext g) {
        ContentClient.obstruction(g);
        var client=mc();
        boolean sword=Garden.EXTRA&&client.player!=null&&!giant(client.player.getId())&&client.player.getMainHandStack().isOf(Orchard.SWORD);
        if(sword&&!client.options.hudHidden){
            int x=g.getScaledWindowWidth()-135,y=g.getScaledWindowHeight()-63;
            panel(g,x,y,130,32,0xff69c784,0xe0122420);
            g.drawTextWithShadow(client.textRenderer,key(1)+"  Черепной залп",x+7,y+6,0xffd0ffa2);
            g.drawTextWithShadow(client.textRenderer,key(2)+"  Смертный взрыв",x+7,y+18,0xffc4ffe7);
        }
        boolean daggerPanel=Garden.EXTRA&&RiteClient.hud(g)||sword;
        int[] nArray;
        View v = GardenClient.mine();
        if (v == null || GardenClient.mc().options.hudHidden || GardenClient.mc().getCameraEntity() != GardenClient.mc().player || GardenClient.mc().currentScreen instanceof Targets) {
            return;
        }
        TextRenderer f = GardenClient.mc().textRenderer;
        int cx = g.getScaledWindowWidth() / 2;
        int x = cx - 60;
        int y = 5;
        boolean expanded = !daggerPanel && (GardenClient.fighting() || v.cast > 0);
        ClientPlayerEntity player = GardenClient.mc().player;
        if (!v.fair) {
            int barY = expanded ? y + 36 : y;
            float health = player.getHealth();
            float maximum = player.getMaxHealth();
            int fill = Math.min(114, Math.max(0, (int)Math.ceil(114.0f * health / maximum)));
            GardenClient.panel(g, 6, barY, 118, 15, -8894617, -13297879);
            int main = health <= maximum * 0.2f ? -4315602 : -5363627;
            g.fill(8, barY + 2, 8 + fill, barY + 13, main);
            g.fill(8, barY + 2, 8 + fill, barY + 4, -692857);
            g.fill(8, barY + 11, 8 + fill, barY + 13, -8380864);
            String hp = (int)Math.ceil(health) + " / " + (int)Math.ceil(maximum) + " HP";
            if (player.getAbsorptionAmount() > 0.0f) {
                hp = hp + "  \u00a76+" + (int)Math.ceil(player.getAbsorptionAmount());
            }
            g.drawCenteredTextWithShadow(f, hp, 65, barY + 4, -1);
        }
        if (!expanded || GardenClient.mc().currentScreen != null) {
            return;
        }
        if (v.giant) {
            int[] nArray2 = new int[4];
            nArray2[0] = 5;
            nArray2[1] = 6;
            nArray2[2] = 7;
            nArray = nArray2;
            nArray2[3] = 8;
        } else {
            int[] nArray3 = new int[5];
            nArray3[0] = 0;
            nArray3[1] = 1;
            nArray3[2] = 2;
            nArray3[3] = 3;
            nArray = nArray3;
            nArray3[4] = 4;
        }
        int[] glyphs = nArray;
        x = 6;
        cx = x + glyphs.length * 12;
        for (int j = 0; j < glyphs.length; ++j) {
            int i = v.giant && j == 3 ? 4 : j;
            int bx = x + 24 * j;
            boolean ready = v.cd[i] <= 0 && (i != 4 || v.life > 0 || v.charge == 15);
            GardenClient.panel(g, bx, y, 23, 23, ready ? -7314761 : -12042152, -14608080);
            GardenClient.icon(g, glyphs[j], bx + 3, y + 3);
            if (!ready) {
                g.fill(bx + 2, y + 2, bx + 21, y + 21, -1408563173);
            }
            if (v.cd[i] > 0) {
                g.drawCenteredTextWithShadow(f, "" + (v.cd[i] + 19) / 20, bx + 11, y + 8, -4149);
            } else if (i == 4 && v.life == 0 && v.cast == 0) {
                g.drawCenteredTextWithShadow(f, "" + v.charge, bx + 11, y + 8, -5970);
            }
            String label = i == 0 ? "\u041b\u041a\u041c" : GardenClient.key(i);
            g.drawCenteredTextWithShadow(f, label, bx + 11, y + 25, -1);
        }
        int below = y + (v.fair ? 37 : 54);
        if(v.wide||v.blossom>0){
            String buff=(v.wide?"Ажир  ":"")+(v.blossom>0?"✿ "+((v.blossom+19)/20)+"с":"");
            g.drawTextWithShadow(f,buff,7,below,0xffe6afff);below+=11;
        }
        if (v.life > 0 || v.cast > 0) {
            g.drawCenteredTextWithShadow(f, (String)(v.cast > 0 ? "\u041f\u0440\u0438\u0437\u044b\u0432\u2026" : "Голем  " + (v.life + 19) / 20 + " \u0441"), 65, below, -4415);
        }
        String tip = v.held >= 0 ? "\u041b\u041a\u041c \u2022 \u0411\u0440\u043e\u0441\u0438\u0442\u044c" : (v.aim > 20 ? "\u041b\u041a\u041c \u2022 \u0421\u0445\u0432\u0430\u0442\u0438\u0442\u044c   " + GardenClient.key(3) + " \u2022 \u041e\u0442\u043c\u0435\u043d\u0430" : (v.aim > 0 ? "\u041f\u0440\u0438\u0446\u0435\u043b\u0438\u0432\u0430\u043d\u0438\u0435\u2026" : ""));
        if (!tip.isEmpty()) {
            g.drawTextWithShadow(f, tip, x + 1, below + (v.life > 0 ? 12 : 0), -12801);
        }
    }

    // Carried over between network snapshots. Travel, not the idle clock, drives the feet.
    static final class Gait {
        Vec3d last,heading=Vec3d.ZERO,oldHeading=Vec3d.ZERO;
        double previous,travel,oldWeight,weight;
        float oldYaw,yaw;
        void tick(net.minecraft.entity.Entity e){
            Vec3d now=e.getPos();
            oldHeading=heading;
            if(last==null||last.squaredDistanceTo(now)>4){
                last=now; oldYaw=yaw=e.getYaw(); oldWeight=weight=0; previous=travel;
                return;
            }
            Vec3d delta=now.subtract(last).multiply(1,0,1);
            last=now;
            double distance=delta.length();
            oldYaw=yaw;
            yaw+=net.minecraft.util.math.MathHelper.clamp(net.minecraft.util.math.MathHelper.wrapDegrees(e.getYaw()-yaw),-8f,8f);
            previous=travel;oldWeight=weight;
            if(distance>.001&&e.isOnGround()){
                heading=heading.lerp(delta.normalize(),weight<.2?1:.46);
                travel+=Math.min(.22,distance);
                weight=Math.min(1,weight+.29);
            }else weight=Math.max(0,weight-.21);
        }
    }

    static class View {
        Gait gait=new Gait();
        final Set<Integer> reveal = new HashSet<Integer>();
        int id;
        int life;
        int action;
        int flash;
        int aim;
        int castTicks;
        Vec3d castPoint,releasePoint;
        int releaseAge;
        int cast;
        int returning;
        float homeYaw,parkedYaw,emerge;
        double bend(float dt) {
            if(returning>0)return Balance.ease((returning-elapsed(dt))/Balance.BEND);
            return cast>0?Balance.bend(cast-elapsed(dt),life>0):0;
        }
        double rise(float dt){
            return cast>0&&life==0?Balance.rise(cast-elapsed(dt)):0;
        }
        int held;
        int rift;
        int length;
        int charge;
        int last;
        boolean giant,wide,lure,combat;
        int blossom;
        boolean own;
        Vec3d alt;
        Vec3d start;
        Vec3d line;
        int[] cd = new int[5];
        boolean[] groups = new boolean[3];
        boolean fair;
        List<Flower> flowers = new ArrayList<Flower>();
        List<Orb> shots = new ArrayList<>();
        List<Vec3d> trail = new ArrayList<>();
        record Orb(Vec3d pos, Vec3d speed, int age){}
        double elapsed(float dt){return Math.min(2,Math.max(0,clock-last+dt));}
        Set<String> selected = new HashSet<String>();
        Map<Integer, Integer> marks = new HashMap<Integer, Integer>();

        View(PacketByteBuf b) {
            int i;
            this.id = b.readInt();
            this.giant = b.readBoolean();
            wide=b.readBoolean();lure=b.readBoolean();combat=b.readBoolean();
            this.life = b.readInt();
            if (this.life > 0) {
                this.alt = GardenClient.vec(b);
            }
            this.action = b.readInt();
            this.flash = b.readInt();
            this.aim = b.readInt();
            castTicks=b.readUnsignedByte();
            if(castTicks>0)castPoint=vec(b);
            this.cast = b.readInt();
            returning=b.readUnsignedByte();
            homeYaw=b.readFloat();
            parkedYaw=b.readFloat();
            if(cast>0&&life==0)emerge=b.readFloat();
            this.held = b.readInt();
            this.rift = b.readInt();
            if (this.rift > 0) {
                this.start = GardenClient.vec(b);
                this.line = GardenClient.vec(b);
                this.length = b.readInt();
                for(int n=0;n<length;n++) trail.add(vec(b));
            }
            for (i = b.readInt(); i > 0; --i) {
                this.flowers.add(new Flower(GardenClient.vec(b), b.readBoolean(), b.readInt(), b.readInt(), b.readUnsignedByte(), b.readUnsignedByte(), b.readBoolean()));
            }
            for (i = b.readInt(); i > 0; --i) {
                this.shots.add(new Orb(vec(b),vec(b),b.readUnsignedByte()));
            }
            this.own = b.readBoolean();
            if (this.own) {
                for (i = 0; i < 5; ++i) {
                    this.cd[i] = b.readInt();
                }
                this.charge = b.readInt();
                blossom=b.readInt();
                this.fair = b.readBoolean();
                for (i = 0; i < 3; ++i) {
                    this.groups[i] = b.readBoolean();
                }
                for (i = b.readInt(); i > 0; --i) {
                    this.selected.add(b.readString());
                }
                for (i = b.readInt(); i > 0; --i) {
                    this.marks.put(b.readInt(), b.readInt());
                }
                for (i = b.readInt(); i > 0; --i) {
                    this.reveal.add(b.readInt());
                }
            }
        }
    }

    static class Targets
    extends Screen {
        int page;
        List<PlayerListEntry> all = List.of();

        Targets() {
            super((Text)Text.literal((String)"\u0426\u0435\u043b\u0438"));
        }

        List<PlayerListEntry> list() {
            return GardenClient.mc().getNetworkHandler().getPlayerList().stream().filter(q -> !q.getProfile().getId().equals(GardenClient.mc().player.getUuid())).sorted(Comparator.comparing(q -> q.getProfile().getName())).toList();
        }

        public void tick() {
            if (GardenClient.mine() == null) {
                this.close();
            } else if (!this.all.equals(this.list())) {
                this.clearAndInit();
            }
        }

        protected void init() {
            int i;
            int x = this.width / 2 - 148;
            int y = this.height / 2 - 103;
            for (i = 0; i < 3; ++i) {
                int j = i;
                this.addDrawableChild(new Row(x + 13, y + 56 + i * 24, 126, (new String[]{"\u0412\u0440\u0430\u0436\u0434\u0435\u0431\u043d\u044b\u0435", "\u041c\u0438\u0440\u043d\u044b\u0435", "\u041d\u0435\u0439\u0442\u0440\u0430\u043b\u044c\u043d\u044b\u0435"})[i], () -> GardenClient.send(6 + j, null), () -> GardenClient.mine() != null && GardenClient.mine().groups[j]));
            }
            this.all = this.list();

            if (this.page * 5 >= this.all.size()) {
                this.page = 0;
            }
            for (i = 0; i < 5 && this.page * 5 + i < this.all.size(); ++i) {
                GameProfile pr = this.all.get(this.page * 5 + i).getProfile();
                this.addDrawableChild(new Row(x + 155, y + 56 + i * 22, 128, pr.getName(), () -> GardenClient.send(9, pr.getId()), () -> GardenClient.mine() != null && GardenClient.mine().selected.contains(pr.getId().toString())));
            }
            if (this.all.size() > 5) {
                this.addDrawableChild(new Row(x + 155, y + 173, 27, "\u2039", () -> {
                    if (this.page > 0) {
                        --this.page;
                        this.clearAndInit();
                    }
                }, null));
                this.addDrawableChild(new Row(x + 256, y + 173, 27, "\u203a", () -> {
                    if ((this.page + 1) * 5 < this.all.size()) {
                        ++this.page;
                        this.clearAndInit();
                    }
                }, null));
            }
            this.addDrawableChild(new Row(x + 13, y + 130, 126, "\u0427\u0435\u0441\u0442\u043d\u044b\u0439 \u0440\u0435\u0436\u0438\u043c", () -> GardenClient.send(10, null), () -> GardenClient.mine() != null && GardenClient.mine().fair));
            this.addDrawableChild(new Row(x + 13, y + 173, 126, "\u0413\u043e\u0442\u043e\u0432\u043e", () -> ((Targets)this).close(), null));
        }

        public boolean shouldPause() {
            return false;
        }

        public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        }

        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            View v = GardenClient.mine();
            if (v == null) {
                return;
            }
            int x = this.width / 2 - 148;
            int y = this.height / 2 - 103;
            context.fill(0, 0, this.width, this.height, -1811479791);
            GardenClient.panel(context, x, y, 296, 206, -6723660, -15264988);
            GardenClient.icon(context, 9, x + 11, y + 10);
            context.drawTextWithShadow(this.textRenderer, "\u0426\u0435\u043b\u0438", x + 33, y + 10, -6220);
            context.drawTextWithShadow(this.textRenderer, "\u041d\u0430\u0441\u0442\u0440\u043e\u0439\u043a\u0438 \u0434\u043b\u044f \u0440\u0430\u0441\u0442\u0435\u043d\u0438\u0439 \u0438 \u0430\u0442\u0430\u043a", x + 33, y + 22, -4281137);
            context.fill(x + 12, y + 36, x + 283, y + 37, -12175785);
            context.fill(x + 147, y + 45, x + 148, y + 192, -12175785);
            context.drawTextWithShadow(this.textRenderer, "\u041c\u041e\u0411\u042b", x + 14, y + 44, -1920001);
            context.drawTextWithShadow(this.textRenderer, "\u0418\u0413\u0420\u041e\u041a\u0418", x + 156, y + 44, -1920001);
            if (this.all.isEmpty()) {
                GardenClient.icon(context, 1, x + 211, y + 85);
                context.drawCenteredTextWithShadow(this.textRenderer, "\u041d\u0435\u0442 \u0434\u0440\u0443\u0433\u0438\u0445 \u0438\u0433\u0440\u043e\u043a\u043e\u0432", x + 219, y + 108, -4412214);
            }
            if (this.all.size() > 5) {
                context.drawCenteredTextWithShadow(this.textRenderer, this.page + 1 + " / " + (this.all.size() + 4) / 5, x + 219, y + 179, -1057537);
            }
            context.drawTextWithShadow(this.textRenderer, v.fair ? "20 HP  \u2022  \u0437\u0430\u0449\u0438\u0442\u0430 2%" : "300 HP  \u2022  \u0448\u043a\u0430\u043b\u0430", x + 16, y + 155, -4348193);
            super.render(context, mouseX, mouseY, delta);
        }
    }

    static class Row
    extends ButtonWidget {
        final BooleanSupplier enabled;

        Row(int x, int y, int w, String label, Runnable task, BooleanSupplier enabled) {
            super(x, y, w, 20, (Text)Text.literal((String)label), b -> task.run(), DEFAULT_NARRATION_SUPPLIER);
            this.enabled = enabled;
        }

        public void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            boolean yes;
            int x = this.getX();
            int y = this.getY();
            int w = this.getWidth();
            boolean hot = this.isSelected();
            boolean bl = yes = this.enabled != null && this.enabled.getAsBoolean();
            GardenClient.panel(context, x, y, w, 20, hot ? -1591809 : (yes ? -12410990 : -11912351), hot ? -12176035 : (yes ? -15255491 : -14344650));
            TextRenderer f = GardenClient.mc().textRenderer;
            if (this.enabled == null) {
                context.drawCenteredTextWithShadow(f, this.getMessage(), x + w / 2, y + 6, -398593);
            } else {
                context.drawTextWithShadow(f, this.getMessage(), x + 6, y + 6, yes ? -5963798 : -1646608);
                context.fill(x + w - 24, y + 6, x + w - 6, y + 14, -15528159);
                int t = x + w - (yes ? 14 : 23);
                context.fill(t, y + 7, t + 7, y + 13, yes ? -11473985 : -8360302);
            }
        }
    }

    record Flower(Vec3d pos, boolean vine, int bloom, int target, int face, int reach, boolean bound) {
    }
}


