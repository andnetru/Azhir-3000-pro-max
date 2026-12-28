/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.ModifyExpressionValue
 *  com.llamalad7.mixinextras.injector.wrapoperation.Operation
 *  com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
 *  net.minecraft.client.MinecraftClient
 *  net.minecraft.client.gui.DrawContext
 *  net.minecraft.client.gui.hud.InGameHud
 *  net.minecraft.client.network.ClientPlayerEntity
 *  net.minecraft.util.Identifier
 *  net.minecraft.util.Util
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.Unique
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package garden.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import garden.GardenClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={InGameHud.class})
abstract class HealthMixin {
    @Unique
    private static final Identifier VINES_HEARTS = new Identifier("duskgarden", "textures/hearts.png");
    @Shadow
    private int renderHealthValue;
    @Shadow
    private int lastHealthValue;
    @Unique
    private long vines$lastFrame;

    HealthMixin() {
    }

    @WrapOperation(method={"drawHeart"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lnet/minecraft/util/Identifier;IIII)V")})
    private void vinesHeartsSprite(DrawContext g, Identifier id, int x, int y, int w, int h, Operation<Void> original) {
        String path = id.getPath();
        if (GardenClient.violetHearts() && (path.startsWith("hud/heart/full") || path.startsWith("hud/heart/half") || path.startsWith("hud/heart/hardcore_full") || path.startsWith("hud/heart/hardcore_half"))) {
            int u = path.contains("half") ? 9 : 0;
            int v = path.contains("blinking") ? 9 : 0;
            g.drawTexture(VINES_HEARTS, x, y, (float)u, (float)v, 9, 9, 18, 18);
        } else {
            original.call(new Object[]{g, id, x, y, w, h});
        }
    }

    @Inject(method={"renderStatusBars"}, at={@At(value="HEAD")})
    private void vinesResetHistory(CallbackInfo ci) {
        long now = Util.getMeasuringTimeMs();
        if (GardenClient.customHealth()) {
            this.vines$lastFrame = now;
            return;
        }
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player != null && this.vines$lastFrame != 0L && now - this.vines$lastFrame < 2000L && ((double)this.renderHealthValue > Math.ceil(player.getMaxHealth()) || (double)this.lastHealthValue > Math.ceil(player.getMaxHealth()))) {
            this.renderHealthValue = this.lastHealthValue = (int)Math.ceil(player.getHealth());
        }
    }

    @Inject(method={"renderHealthBar"}, at={@At(value="HEAD")}, cancellable=true)
    private void vinesHearts(CallbackInfo ci) {
        if (GardenClient.customHealth()) {
            ci.cancel();
        }
    }

    @ModifyExpressionValue(method={"renderStatusBars"}, at={@At(value="INVOKE", target="Ljava/lang/Math;max(FF)F")})
    private float vinesArmorPosition(float max) {
        return GardenClient.customHealth() ? 20.0f : max;
    }
}

