package garden.mixin;

import garden.GardenClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
abstract class SummonFov {
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method="getFovMultiplier",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/network/AbstractClientPlayerEntity;getAttributeValue(Lnet/minecraft/entity/attribute/EntityAttribute;)D"))
    private double garden$viewSpeed(double speed){
        return GardenClient.viewSpeed(this,speed);
    }

    // The ritual's movement penalty should not zoom in on the tendril tips.
    @Inject(method="getFovMultiplier",at=@At("HEAD"),cancellable=true)
    private void garden$keepFov(CallbackInfoReturnable<Float> ci){
        if(GardenClient.casting())ci.setReturnValue(1f);
    }
}
