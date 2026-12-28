package garden.mixin;

import garden.GardenClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class SummonCamera {
    @Shadow private boolean thirdPerson;
    @Shadow private double clipToSpace(double distance){throw new AssertionError();}
    @Shadow protected abstract void setRotation(float yaw,float pitch);
    @Shadow protected abstract void moveBy(double forward,double up,double side);
    @Shadow protected abstract void setPos(Vec3d pos);
    @Shadow public abstract Vec3d getPos();
    @Shadow public abstract float getYaw();
    @Shadow public abstract float getPitch();
    @Shadow public abstract float getLastTickDelta();

    // Change the requested boom length before vanilla checks the wall distance.
    @ModifyArg(method="update",at=@At(value="INVOKE",target="Lnet/minecraft/client/render/Camera;clipToSpace(D)D"),index=0)
    private double garden$distance(double vanilla){
        return GardenClient.thirdPersonDistance(vanilla);
    }

    // Vanilla rebuilds the camera every frame. F5 and the saved perspective are untouched.
    @Inject(method="update",at=@At("TAIL"))
    private void garden$summon(CallbackInfo ci){
        if(thirdPerson)return;
        float[] pose=GardenClient.summonCamera(getLastTickDelta());
        if(pose==null)return;
        Vec3d eye=getPos();
        float yaw=getYaw(),pitch=getPitch();
        setRotation(pose[0]+180,0);
        moveBy(-clipToSpace(pose[1]),-.73,0);
        setRotation(pose[0]+pose[2],pose[3]);
        double distance=clipToSpace(6.25);
        if(distance<.85){
            setPos(eye);
            setRotation(yaw,pitch);
            return;
        }
        moveBy(-distance,0,0);
        thirdPerson=true;
    }
}
