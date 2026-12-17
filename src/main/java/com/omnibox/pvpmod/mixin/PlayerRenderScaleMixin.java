package com.omnibox.pvpmod.mixin;

import com.omnibox.pvpmod.OmniBoxPvPMod;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class PlayerRenderScaleMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void omnibox$scaleOtherPlayers(LivingEntity entity, float entityYaw, float partialTick,
                                           PoseStack poseStack, MultiBufferSource buffer,
                                           int packedLight, CallbackInfo callback) {
        if (shouldScale(entity)) {
            float scale = OmniBoxPvPMod.ModConfig.get().subtleLookScale;
            poseStack.pushPose();
            poseStack.scale(scale, scale, scale);
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void omnibox$restorePlayerScale(LivingEntity entity, float entityYaw, float partialTick,
                                            PoseStack poseStack, MultiBufferSource buffer,
                                            int packedLight, CallbackInfo callback) {
        if (shouldScale(entity)) poseStack.popPose();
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
