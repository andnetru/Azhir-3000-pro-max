package garden.mixin;
import garden.Core;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PlayerEntity.class)
abstract class RitePlayerMixin implements garden.FlightForm {
    @org.spongepowered.asm.mixin.Unique private boolean garden$flying;
    @org.spongepowered.asm.mixin.Unique private float garden$width=1;
    public void garden$width(float factor){
        if(factor==garden$width)return;
        garden$width=factor;
        ((PlayerEntity)(Object)this).calculateDimensions();
    }
    public void garden$flight(boolean flying){
        if(flying==garden$flying)return;
        garden$flying=flying;
        ((PlayerEntity)(Object)this).calculateDimensions();
    }
    @Inject(method="getDimensions",at=@At("RETURN"),cancellable=true)
    private void beeSize(net.minecraft.entity.EntityPose pose,org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.entity.EntityDimensions> ci){
        if(garden$flying)ci.setReturnValue(net.minecraft.entity.EntityDimensions.changing(.6f,.63f));
        else if(garden$width>1)ci.setReturnValue(ci.getReturnValue().scaled(garden$width,1));
    }
    @Inject(method="getActiveEyeHeight",at=@At("HEAD"),cancellable=true)
    private void beeEye(net.minecraft.entity.EntityPose pose,net.minecraft.entity.EntityDimensions dims,org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Float> ci){
        if(garden$flying)ci.setReturnValue(.47f);
    }
    @Inject(method="writeCustomDataToNbt",at=@At("TAIL"))
    private void saveRite(NbtCompound n,CallbackInfo ci){Core.save((PlayerEntity)(Object)this,n);}
    @Inject(method="readCustomDataFromNbt",at=@At("TAIL"))
    private void loadRite(NbtCompound n,CallbackInfo ci){Core.load((PlayerEntity)(Object)this,n);}
    @Inject(method="addExhaustion",at=@At("HEAD"),cancellable=true)
    private void conserve(float n,CallbackInfo ci){if(Core.praying((PlayerEntity)(Object)this))ci.cancel();}

    @Inject(method="jump",at=@At("TAIL"))
    private void garden$jump(CallbackInfo ci){
        PlayerEntity p=(PlayerEntity)(Object)this;
        if(p instanceof net.minecraft.server.network.ServerPlayerEntity server)garden.Feast.payJump(server);
        garden$limitAir(p);
    }
    @ModifyVariable(method="travel",at=@At("HEAD"),argsOnly=true)
    private net.minecraft.util.math.Vec3d garden$airInput(net.minecraft.util.math.Vec3d input){
        PlayerEntity p=(PlayerEntity)(Object)this;
        if(!p.isOnGround()&&garden$heavyAir(p)){
            double scale=garden$width>4?.03:.10;
            return input.multiply(scale,1,scale);
        }
        return input;
    }
    @Inject(method="travel",at=@At("HEAD"))
    private void garden$travel(net.minecraft.util.math.Vec3d input,CallbackInfo ci){
        PlayerEntity p=(PlayerEntity)(Object)this;
        if(!p.isOnGround())garden$limitAir(p);
    }
    @org.spongepowered.asm.mixin.Unique
    private boolean garden$heavyAir(PlayerEntity p){
        if(!p.getWorld().isClient||garden$width<=1||garden$flying||p.getAbilities().flying||p.isFallFlying()||p.hasVehicle()||p.isClimbing()||p.isTouchingWater())return false;
        return garden$width>=4||!p.getEquippedStack(net.minecraft.entity.EquipmentSlot.HEAD).isOf(garden.Feast.ROD);
    }
    @org.spongepowered.asm.mixin.Unique
    private void garden$limitAir(PlayerEntity p){
        if(!garden$heavyAir(p))return;
        p.setSprinting(false);
        var v=p.getVelocity();
        double max=(garden$width>4?.14:.5)/20;
        if(v.horizontalLength()>max)p.setVelocity(v.multiply(max/v.horizontalLength(),1,max/v.horizontalLength()));
    }
}
