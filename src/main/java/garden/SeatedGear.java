package garden;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.*;
import net.minecraft.client.render.entity.model.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.util.Identifier;

final class SeatedGear implements FeatureRendererContext<AbstractClientPlayerEntity,PlayerEntityModel<AbstractClientPlayerEntity>> {
    private final PlayerEntityModel<AbstractClientPlayerEntity> model;
    private final ArmorFeatureRenderer<AbstractClientPlayerEntity,PlayerEntityModel<AbstractClientPlayerEntity>,BipedEntityModel<AbstractClientPlayerEntity>> armor;
    private final HeadFeatureRenderer<AbstractClientPlayerEntity,PlayerEntityModel<AbstractClientPlayerEntity>> head;

    SeatedGear(PlayerEntityModel<AbstractClientPlayerEntity> model,boolean slim) {
        this.model=model;
        var mc=GardenClient.mc();
        var loader=mc.getEntityModelLoader();
        armor=new ArmorFeatureRenderer<>(this,
            new BipedEntityModel<>(loader.getModelPart(slim?EntityModelLayers.PLAYER_SLIM_INNER_ARMOR:EntityModelLayers.PLAYER_INNER_ARMOR)),
            new BipedEntityModel<>(loader.getModelPart(slim?EntityModelLayers.PLAYER_SLIM_OUTER_ARMOR:EntityModelLayers.PLAYER_OUTER_ARMOR)),
            mc.getBakedModelManager());
        head=new HeadFeatureRenderer<>(this,loader,mc.getEntityRenderDispatcher().getHeldItemRenderer());
    }
    public PlayerEntityModel<AbstractClientPlayerEntity> getModel(){return model;}
    public Identifier getTexture(AbstractClientPlayerEntity player){return player.getSkinTextures().texture();}
    static boolean hasHat(net.minecraft.entity.Entity e){
        return e instanceof AbstractClientPlayerEntity player && player.getEquippedStack(EquipmentSlot.HEAD).isOf(Feast.RITUAL_HAT);
    }
    void render(MatrixStack ms,VertexConsumerProvider buffers,int light,AbstractClientPlayerEntity player,float dt){
        armor.render(ms,buffers,light,player,0,0,dt,player.age+dt,0,0);
        if(!hasHat(player))head.render(ms,buffers,light,player,0,0,dt,player.age+dt,0,0);
    }
}
