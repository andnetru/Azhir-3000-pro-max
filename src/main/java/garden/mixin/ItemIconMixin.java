package garden.mixin;

import garden.ItemIcons;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
abstract class ItemIconMixin {
    @Inject(method="renderItem(Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IILnet/minecraft/client/render/model/BakedModel;)V",at=@At("HEAD"),cancellable=true)
    private void garden$icon(ItemStack stack,ModelTransformationMode mode,boolean left,MatrixStack matrices,
                             VertexConsumerProvider buffers,int light,int overlay,BakedModel model,CallbackInfo ci){
        if(mode==ModelTransformationMode.GUI?ItemIcons.draw(stack,matrices,buffers):
            garden.GearMesh.draw(stack,mode,left,matrices,buffers,light,overlay))ci.cancel();
    }
}
