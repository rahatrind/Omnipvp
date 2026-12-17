package com.omnibox.pvpmod.mixin;

import com.omnibox.pvpmod.OmniBoxPvPMod;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class PlayerRenderScaleMixin {
    @Inject(method = "scale", at = @At("TAIL"))
    private void omnibox$scaleOtherPlayers(LivingEntity entity, PoseStack poseStack,
                                           float partialTick, CallbackInfo callback) {
        if (shouldScale(entity)) poseStack.scale(
                OmniBoxPvPMod.ModConfig.get().subtleLookScale,
                OmniBoxPvPMod.ModConfig.get().subtleLookScale,
                OmniBoxPvPMod.ModConfig.get().subtleLookScale);
    }

    private static boolean shouldScale(LivingEntity entity) {
        Minecraft client = Minecraft.getInstance();
        return entity instanceof Player
                && client.player != null
                && entity != client.player
                && OmniBoxPvPMod.ModConfig.get().masterEnabled
                && OmniBoxPvPMod.ModConfig.get().subtleSmallerLook
                && OmniBoxPvPMod.ModConfig.get().subtleLookScale < 1.0f;
    }
}
