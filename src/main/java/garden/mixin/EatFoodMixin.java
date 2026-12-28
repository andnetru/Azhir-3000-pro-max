package garden.mixin;

import garden.Garden;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public class EatFoodMixin {
    @Inject(method = "eatFood", at = @At("HEAD"), cancellable = true)
    private void azura$blockEatingInForm(World world, ItemStack stack, CallbackInfoReturnable<ItemStack> cir) {
        if(Garden.cannotEat((PlayerEntity)(Object)this)){cir.setReturnValue(stack);return;}
        if((Object)this instanceof net.minecraft.server.network.ServerPlayerEntity p)garden.Core.onMeal(p,stack);
    }
}
