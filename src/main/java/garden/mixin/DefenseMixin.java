/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.ModifyReturnValue
 *  net.minecraft.entity.LivingEntity
 *  net.minecraft.entity.damage.DamageSource
 *  net.minecraft.registry.tag.DamageTypeTags
 *  net.minecraft.server.network.ServerPlayerEntity
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 */
package garden.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import garden.Garden;
import garden.Core;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={LivingEntity.class})
abstract class DefenseMixin {
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method="damage",at=@At("HEAD"),argsOnly=true)
    private float wardDamage(float raw,DamageSource source,float amount) {
        LivingEntity e=(LivingEntity)(Object)this;
        return e.getWorld().isClient?raw:raw*Core.multiplier(e,source);
    }
    @Inject(method="damage",at=@At("HEAD"),cancellable=true)
    private void prevent(DamageSource source,float amount,CallbackInfoReturnable<Boolean> ci){
        LivingEntity e=(LivingEntity)(Object)this;
        if(!e.getWorld().isClient&&Core.multiplier(e,source)==0)ci.setReturnValue(false);
    }
    DefenseMixin() {
    }

    @ModifyReturnValue(method={"modifyAppliedDamage"}, at={@At(value="RETURN")})
    private float vinesDefense(float result, DamageSource source, float raw) {
        if ((Object)this instanceof ServerPlayerEntity p && Garden.protectedByVines(p) && !source.isIn(DamageTypeTags.BYPASSES_RESISTANCE) && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return result * 0.98f;
        }
        return (Object)this instanceof ServerPlayerEntity player?garden.Feast.defend(player,result):result;
    }

    @ModifyReturnValue(method={"getArmor"}, at={@At(value="RETURN")})
    private int vinesArmor(int result) {
        return (Object)this instanceof ServerPlayerEntity p && Garden.bare(p) ? 0 : result;
    }

    @Redirect(method={"modifyAppliedDamage"}, at=@At(value="INVOKE", target="Lnet/minecraft/enchantment/EnchantmentHelper;getProtectionAmount(Ljava/lang/Iterable;Lnet/minecraft/entity/damage/DamageSource;)I"))
    private int vinesProtection(Iterable<ItemStack> armor, DamageSource source) {
        if ((Object)this instanceof ServerPlayerEntity p && Garden.bare(p)) {
            return 0;
        }
        return EnchantmentHelper.getProtectionAmount(armor, source);
    }

    @ModifyReturnValue(method={"isBlocking"}, at={@At(value="RETURN")})
    private boolean vinesShield(boolean result) {
        return (Object)this instanceof ServerPlayerEntity p && Garden.bare(p) ? false : result;
    }

    @Inject(method={"tryUseTotem"}, at={@At(value="HEAD")}, cancellable=true)
    private void vinesTotem(DamageSource source, CallbackInfoReturnable<Boolean> ci) {
        if ((Object)this instanceof ServerPlayerEntity p && Core.revive(p,source)) {ci.setReturnValue(true);return;}
        if ((Object)this instanceof ServerPlayerEntity p && Garden.bare(p)) {
            ci.setReturnValue(false);
        }
    }
}
