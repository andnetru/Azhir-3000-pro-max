package garden.mixin;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(ItemEntity.class)
abstract class RelicMixin{
    @Inject(method="damage",at=@At("RETURN"))
    private void garden$destroyed(DamageSource source,float amount,CallbackInfoReturnable<Boolean> ci){
        garden.Orchard.lost((ItemEntity)(Object)this);
    }
    @Inject(method="tick",at=@At("RETURN"))
    private void garden$expired(CallbackInfo ci){garden.Orchard.lost((ItemEntity)(Object)this);}
}