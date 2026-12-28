package garden.mixin;
import net.minecraft.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(PotionItem.class)
abstract class DrinkMixin{
    @Inject(method="finishUsing",at=@At("HEAD"))
    private void garden$drink(ItemStack stack,net.minecraft.world.World w,net.minecraft.entity.LivingEntity user,CallbackInfoReturnable<ItemStack> ci){
        if(user instanceof net.minecraft.server.network.ServerPlayerEntity p)garden.Sanctuary.drink(p,stack);
    }
}