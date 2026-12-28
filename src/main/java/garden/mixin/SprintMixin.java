package garden.mixin;

import garden.Feast;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ServerPlayerEntity.class)
abstract class SprintMixin {
    // Vanilla charges 0.1 exhaustion per metre in the SPRINT_ONE_CM branch.
    @ModifyConstant(method="increaseTravelMotionStats",constant=@Constant(floatValue=.1f),require=1,allow=1)
    private float garden$sprintCost(float cost) {
        return Feast.runningGolem((ServerPlayerEntity)(Object)this) ? cost*2 : cost;
    }
}
