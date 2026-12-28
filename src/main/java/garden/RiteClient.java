package garden;

import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.network.PacketByteBuf;

public final class RiteClient {
    static final Map<Integer,RiteClient> views=new HashMap<>();
    final int id,stealth,used;
    int flightMax,flash,meter,stab,hide,ritual,flight,last;
    BlockPos seal;
    boolean praying,dash,wings;
    int etch,slash;
    float heading;
    BlockPos site;
    float elapsed(float dt){return Math.min(2,Math.max(0,GardenClient.clock-last+dt));}
    boolean posed(){return stealth>0||etch>0||slash>0||praying;}
    RiteClient(PacketByteBuf b){
        id=b.readInt();stealth=b.readInt();used=b.readInt();
        if(b.readBoolean()){seal=b.readBlockPos();flash=b.readInt();}
        etch=b.readByte();
        if(etch>0)site=b.readBlockPos();
        if(etch>0||seal!=null)heading=b.readFloat();
        slash=b.readByte();dash=b.readBoolean();praying=b.readBoolean();wings=b.readBoolean();
        if(b.isReadable()){meter=b.readInt();stab=b.readInt();hide=b.readInt();ritual=b.readInt();flight=b.readInt();}
    }
    static void init(){
        ClientPlayNetworking.registerGlobalReceiver(Rituals.SYNC,(client,h,b,sender)->{
            RiteClient view=new RiteClient(b);
            client.execute(()->{
                view.last=GardenClient.clock;
                var prev=views.put(view.id,view);
                view.flightMax=prev!=null&&view.flight>0?Math.max(prev.flightMax,view.flight):view.flight;
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->views.clear());
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(c->{
            views.values().removeIf(v->GardenClient.clock-v.last>8);
            if(c.world!=null)for(var player:c.world.getPlayers()){
                RiteClient v=views.get(player.getId());
                ((FlightForm)player).garden$flight(v!=null&&v.used>0);
            }
        });
    }
    static boolean hasWings(int id){
        var v=views.get(id);
        return v!=null&&v.wings;
    }
    public static boolean hidden(int id){
        RiteClient v=views.get(id);
        return v!=null&&(v.used>0||v.posed());
    }
    static boolean dagger(){
        var p=GardenClient.mc().player;
        var v=GardenClient.mine();
        return p!=null&&!p.isSpectator()&&p.getMainHandStack().isOf(Rituals.DAGGER)&&(v==null||!v.giant&&v.cast==0&&v.returning==0&&v.aim==0&&v.held<0);
    }
    // Each row is a 16-bit pixel mask. Use the same grayscale palette as the keycaps.
    private static final int[][] ICONS={
        {0x0000,0x0006,0x001e,0x003e,0x007c,0x00f8,0x01f0,0x43e0,0x67c0,0x3b80,0x1f00,0x1e00,0x3b00,0x6180,0x4000,0},
        {0,0x0180,0x03c0,0x07e0,0x0ff0,0x1c38,0x381c,0x300c,0x366c,0x324c,0x1808,0x1c38,0x0ff0,0x2664,0x4002,0},
        {0x0180,0x0180,0x0db0,0x1998,0x300c,0x23c4,0x0660,0xfdbf,0xfdbf,0x0660,0x23c4,0x300c,0x1998,0x0db0,0x0180,0x0180},
        {0x0180,0x2184,0x1008,0x03c0,0x0240,0x0660,0x2664,0x0e70,0x1e78,0x366c,0x324c,0x324c,0x3e7c,0x1c38,0x381c,0},
        {0,0x1008,0x0990,0x03c0,0x6186,0xf3cf,0x9ff9,0x8db1,0x766e,0x0ff0,0x1998,0x23c4,0x2424,0x0810,0x1008,0}
    };
    static void icon(DrawContext g,int index,int x,int y,int color){
        for(int row=0;row<16;row++){
            int mask=ICONS[index][row];
            while(mask!=0){
                int first=Integer.numberOfTrailingZeros(mask);
                int run=Integer.numberOfTrailingZeros(~(mask>>>first));
                g.fill(x+16-first-run,y+row,x+16-first,y+row+1,color);
                mask&=~(((1<<run)-1)<<first);
            }
        }
    }
    static boolean hud(DrawContext g){
        var c=GardenClient.mc();
        if(!dagger()||c.options.hudHidden||c.currentScreen!=null||c.getCameraEntity()!=c.player)return false;
        RiteClient v=views.get(c.player.getId());
        if(v==null)return true;
        var font=c.textRenderer;
        int x=6,y=GardenClient.customHealth()?24:6;
        boolean nearby=v.seal!=null&&v.seal.isWithinDistance(c.player.getPos(),3.5);
        var attack=c.options.attackKey;
        String primary=attack.isDefault()?"ЛКМ":attack.getBoundKeyLocalizedText().getString();
        String[] keys={primary,GardenClient.key(1),GardenClient.key(2),GardenClient.key(4),GardenClient.key(0)};
        int[] left={v.stab,v.hide,v.ritual,0,v.flight};
        int[] total={Rituals.STAB_CD,Rituals.HIDE_CD,Rituals.RITUAL_CD,1,Math.max(1,v.flightMax)};
        boolean[] on={false,v.stealth>0,v.seal!=null||v.etch>0,v.praying,v.used>0};
        for(int i=0;i<5;i++){
            int l=x+24*i,mid=l+11;
            boolean disabled=v.used>0&&i!=4||i==3&&(!nearby||v.meter==0)||v.etch>0&&i!=2;
            boolean waiting=left[i]>0&&!on[i];
            int fg=disabled?0xff777777:0xffeeeeee;
            GardenClient.panel(g,l,y,22,22,on[i]?0xffffffff:disabled?0xff505050:0xff969696,on[i]?0xff686868:0xe8262626);
            icon(g,i,mid-8,y+3,waiting?0xff555555:fg);
            if(waiting){
                int h=Math.min(20,(int)Math.ceil(20d*left[i]/total[i]));
                g.fill(l+1,y+21-h,l+21,y+21,0x99000000);
                g.drawCenteredTextWithShadow(font,""+((left[i]+19)/20),mid,y+7,0xffffffff);
            }
            if(on[i]&&(i==1||i==4||i==2&&v.etch>0)){
                int w=i==1?v.stealth*20/300:i==4?(1200-v.used)*20/1200:Math.min(20,v.etch*20/Rituals.RIGHT);
                g.fill(l+1,y+19,l+1+w,y+21,0xffffffff);
            }
            g.drawCenteredTextWithShadow(font,font.trimToWidth(keys[i],22),mid,y+24,fg);
        }
        g.fill(x,y+34,x+118,y+38,0xc9161616);
        for(int i=0;i<20;i++)g.fill(x+1+i*116/20,y+35,x+(i+1)*116/20,y+37,i<v.meter?0xffffffff:0xff565656);
        return true;
    }
}
