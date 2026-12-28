package garden;

import java.util.*;
import net.fabricmc.api.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.particle.ParticleTypes;

@Environment(EnvType.CLIENT)
public final class ContentClient {
    static void init(){
        Feast.canSnackClient=p->wide(p)&&!GardenClient.giant(p.getId())&&!GardenClient.casting();
        if(Garden.EXTRA)ExtraScene.init();
        ClientTickEvents.END_CLIENT_TICK.register(c->{
            if(c.world==null)return;
            for(var p:c.world.getPlayers()){
                GardenClient.View v=GardenClient.views.get(p.getId());
                ((FlightForm)p).garden$width(v!=null&&v.wide?(v.giant?4.6f:2.45f):1);
            }
        });
    }
    public static boolean wide(PlayerEntity p){
        var v=GardenClient.views.get(p.getId());return v!=null&&v.wide;
    }
    public static void obstruction(DrawContext g){
        var c=MinecraftClient.getInstance();
        if(c.player==null||c.getCameraEntity()!=c.player||!c.gameRenderer.getCamera().isThirdPerson()&&c.player.isSpectator()||!c.options.getPerspective().isFirstPerson())return;
        if(!Feast.head(c.player,Feast.ROD)||GardenClient.giant(c.player.getId())||GardenClient.casting())return;
        int x=g.getScaledWindowWidth()/2,y=g.getScaledWindowHeight()/2;
        int size=Math.min(82,Math.max(46,g.getScaledWindowHeight()/5));
        g.fill(x-1,0,x+1,y,0xff29201b);
        GearMesh.obstruction(g,x,y,size);
    }
}
