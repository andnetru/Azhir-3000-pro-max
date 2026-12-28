package garden.mixin;
import garden.Core;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import net.minecraft.util.math.BlockPos;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Explosion.class)
abstract class BlastMixin {
    @Shadow @Final private World world;
    @Shadow @Final private ObjectArrayList<BlockPos> affectedBlocks;
    @Inject(method="affectWorld",at=@At("HEAD"))
    private void preserve(boolean particles,CallbackInfo ci){
        affectedBlocks.removeIf((BlockPos pos)->Core.protectedAt(world,pos));
    }
}
