package garden.mixin;
import garden.Core;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.block.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(FallingBlock.class)
abstract class SandMixin {
    @Inject(method="scheduledTick",at=@At("HEAD"),cancellable=true)
    private void waitForUpdate(BlockState state,ServerWorld w,BlockPos pos,Random r,CallbackInfo ci){
        if(Core.protectedAt(w,pos))ci.cancel();
    }
}
