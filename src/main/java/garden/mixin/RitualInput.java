package garden.mixin;
import garden.GardenClient;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(KeyboardInput.class)
abstract class RitualInput{
    @Inject(method="tick",at=@At("TAIL"))
    private void garden$seat(boolean slow,float factor,CallbackInfo ci){
        if(!GardenClient.casting())return;
        var input=(KeyboardInput)(Object)this;
        input.movementForward=input.movementSideways=0;input.jumping=false;
    }
}