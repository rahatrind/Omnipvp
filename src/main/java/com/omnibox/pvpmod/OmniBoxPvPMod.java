package com.omnibox.pvpmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Locale;
import java.util.function.Consumer;

public class OmniBoxPvPMod implements ClientModInitializer {
    public static final String MOD_ID = "omnibox-pvp-mod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final class ModConfig {
        private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
        private static final int CURRENT_CONFIG_VERSION = 1;
        private static final Path FILE_PATH = FabricLoader.getInstance().getConfigDir()
                .resolve("omnibox-pvp-v2.json");
        private static ModConfig instance = new ModConfig();

        public int configVersion;
        public boolean masterEnabled = true;
        public boolean smartCloudSkyCull;
        public boolean particleEffectSaver;
        public boolean entityDetailSaver;
        public boolean lowFpsClutchMode;
        public int lowFpsThreshold = 45;
        public boolean hitSelectExtraPro;
        public boolean smartAimHelper;
        public boolean subtleSmallerLook;
        public float subtleLookScale = 0.90f;
        public boolean noSwitchCooldown = true;
        public boolean autoSprint;
        public boolean waterBucketHelper = true;
        public boolean gappleHelper = true;
        public boolean totemHelper = true;
        public boolean lowHealthAlert = true;
        public boolean pvpInfoHud;
        public boolean quickCombatStatus = true;

        public static ModConfig get() {
            return instance;
        }

        public static void load() {
            if (!Files.exists(FILE_PATH)) {
                instance.configVersion = CURRENT_CONFIG_VERSION;
                save();
                return;
            }
            try {
                ModConfig loaded = GSON.fromJson(Files.readString(FILE_PATH, StandardCharsets.UTF_8), ModConfig.class);
                if (loaded != null) {
                    boolean migrated = loaded.configVersion < CURRENT_CONFIG_VERSION;
                    if (migrated) {
                        loaded.smartCloudSkyCull = false;
                        loaded.particleEffectSaver = false;
                        loaded.entityDetailSaver = false;
                        loaded.lowFpsClutchMode = false;
                        loaded.subtleSmallerLook = false;
                        loaded.configVersion = CURRENT_CONFIG_VERSION;
                    }
                    loaded.clamp();
                    instance = loaded;
                    if (migrated) save();
                }
            } catch (IOException | RuntimeException exception) {
                LOGGER.error("Could not read OmniBox config at {}", FILE_PATH, exception);
                instance = new ModConfig();
                save();
            }
        }

        public static void save() {
            instance.clamp();
            try {
                Files.createDirectories(FILE_PATH.getParent());
                Files.writeString(FILE_PATH, GSON.toJson(instance), StandardCharsets.UTF_8);
            } catch (IOException exception) {
                LOGGER.error("Could not save OmniBox config at {}", FILE_PATH, exception);
            }
        }

        public void clamp() {
            subtleLookScale = Mth.clamp(subtleLookScale, 0.80f, 1.00f);
            lowFpsThreshold = Mth.clamp(lowFpsThreshold, 15, 120);
        }
    }

    public static final class OmniBoxFeatureScreen extends Screen {
        private final Screen parent;

        public OmniBoxFeatureScreen(Screen parent) {
            super(Component.literal("OmniBox PvP & Optimizer"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            ModConfig cfg = ModConfig.get();
            int gap = 8;
            int columnWidth = Math.min(210, (this.width - 30 - gap) / 2);
            int startX = (this.width - columnWidth * 2 - gap) / 2;
            int y = 38;
            int row = 0;

            addToggle(startX, y, columnWidth, "Master System", cfg.masterEnabled, value -> cfg.masterEnabled = value);
            addToggle(startX + columnWidth + gap, y, columnWidth, "Smart Cloud & Sky Cull",
                    cfg.smartCloudSkyCull, value -> cfg.smartCloudSkyCull = value);
            row++;
            addToggle(startX, y + row * 23, columnWidth, "Particle & Effect Saver",
                    cfg.particleEffectSaver, value -> cfg.particleEffectSaver = value);
            addToggle(startX + columnWidth + gap, y + row * 23, columnWidth, "Entity Detail Saver",
                    cfg.entityDetailSaver, value -> cfg.entityDetailSaver = value);
            row++;
            addToggle(startX, y + row * 23, columnWidth, "Low-FPS Clutch Mode",
                    cfg.lowFpsClutchMode, value -> cfg.lowFpsClutchMode = value);
            addToggle(startX + columnWidth + gap, y + row * 23, columnWidth, "HitSelect Extra Pro",
                    cfg.hitSelectExtraPro, value -> cfg.hitSelectExtraPro = value);
            row++;
            addToggle(startX, y + row * 23, columnWidth, "Smart Aim Helper",
                    cfg.smartAimHelper, value -> cfg.smartAimHelper = value);
            addToggle(startX + columnWidth + gap, y + row * 23, columnWidth, "Subtle Smaller Look",
                    cfg.subtleSmallerLook, value -> cfg.subtleSmallerLook = value);
            row++;
            addToggle(startX, y + row * 23, columnWidth, "No Switch Cooldown",
                    cfg.noSwitchCooldown, value -> cfg.noSwitchCooldown = value);
            addToggle(startX + columnWidth + gap, y + row * 23, columnWidth, "Auto-Sprint",
                    cfg.autoSprint, value -> cfg.autoSprint = value);
            row++;
            addToggle(startX, y + row * 23, columnWidth, "Water Bucket Helper",
                    cfg.waterBucketHelper, value -> cfg.waterBucketHelper = value);
            addToggle(startX + columnWidth + gap, y + row * 23, columnWidth, "Gapple Helper",
                    cfg.gappleHelper, value -> cfg.gappleHelper = value);
            row++;
            addToggle(startX, y + row * 23, columnWidth, "Totem Helper",
                    cfg.totemHelper, value -> cfg.totemHelper = value);
            addToggle(startX + columnWidth + gap, y + row * 23, columnWidth, "Low-Health Alert",
                    cfg.lowHealthAlert, value -> cfg.lowHealthAlert = value);
            row++;
            addToggle(startX, y + row * 23, columnWidth, "PvP Info HUD",
                    cfg.pvpInfoHud, value -> cfg.pvpInfoHud = value);
            addToggle(startX + columnWidth + gap, y + row * 23, columnWidth, "Quick Combat Status",
                    cfg.quickCombatStatus, value -> cfg.quickCombatStatus = value);
            row++;

            int scaleY = y + row * 23;
            this.addRenderableWidget(Button.builder(scaleMessage(cfg.subtleLookScale), button -> {
                cfg.subtleLookScale = cfg.subtleLookScale >= 1.0f ? 0.80f : Math.min(1.0f, cfg.subtleLookScale + 0.05f);
                cfg.clamp();
                button.setMessage(scaleMessage(cfg.subtleLookScale));
                ModConfig.save();
            }).bounds(startX, scaleY, columnWidth, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal("Low-FPS threshold: " + cfg.lowFpsThreshold),
                    button -> {
                        cfg.lowFpsThreshold = cfg.lowFpsThreshold >= 120 ? 15 : cfg.lowFpsThreshold + 15;
                        button.setMessage(Component.literal("Low-FPS threshold: " + cfg.lowFpsThreshold));
                        ModConfig.save();
                    }).bounds(startX + columnWidth + gap, scaleY, columnWidth, 20).build());

            int doneY = Math.min(scaleY + 25, this.height - 28);
            this.addRenderableWidget(Button.builder(Component.literal("Done"), button -> close())
                    .bounds((this.width - 120) / 2, doneY, 120, 20).build());
        }

        private void addToggle(int x, int y, int width, String label, boolean value, Consumer<Boolean> setter) {
            boolean[] state = {value};
            this.addRenderableWidget(Button.builder(toggleMessage(label, state[0]), button -> {
                state[0] = !state[0];
                setter.accept(state[0]);
                button.setMessage(toggleMessage(label, state[0]));
                ModConfig.save();
            }).bounds(x, y, width, 20).build());
        }

        private static Component toggleMessage(String label, boolean enabled) {
            return Component.literal(label + ": " + (enabled ? "ON" : "OFF"));
        }

        private static Component scaleMessage(float scale) {
            return Component.literal(String.format(Locale.ROOT, "Look scale: %.2f", scale));
        }

        private void close() {
            ModConfig.save();
            this.minecraft.setScreen(parent);
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            this.renderBackground(graphics, mouseX, mouseY, partialTick);
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);
        }

        @Override
        public void onClose() {
            close();
        }
    }

    private static long lastAttackMs;
    private static int tickCounter;
    private static boolean previousAttackDown;
    private static int estimatedCps;
    private static int cpsWindowClicks;
    private static int comboCount;
    private static int lastTargetId = -1;
    private static int lastComboTick;
    private static boolean wasTargetHurt;
    private static boolean cloudOverride;
    private static boolean particleOverride;
    private static boolean entityOverride;
    private static CloudStatus savedCloudStatus;
    private static ParticleStatus savedParticleStatus;
    private static double savedEntityDistance;

    @Override
    public void onInitializeClient() {
        ModConfig.load();
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));

        KeyMapping openFeatureMenu = register("key.omnibox-pvp-mod.open_feature_menu",
                GLFW.GLFW_KEY_GRAVE_ACCENT, category);
        KeyMapping selectWaterBucket = register("key.omnibox-pvp-mod.select_water_bucket", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping toggleAutoSprint = register("key.omnibox-pvp-mod.toggle_auto_sprint", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping selectGapple = register("key.omnibox-pvp-mod.select_gapple", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping selectTotem = register("key.omnibox-pvp-mod.select_totem", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping toggleLowHealth = register("key.omnibox-pvp-mod.toggle_low_health", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping togglePvpHud = register("key.omnibox-pvp-mod.toggle_pvp_hud", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping quickStatus = register("key.omnibox-pvp-mod.quick_status", InputConstants.UNKNOWN.getValue(), category);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ModConfig cfg = ModConfig.get();
            while (openFeatureMenu.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new OmniBoxFeatureScreen(null));
                }
            }
            while (toggleAutoSprint.consumeClick()) {
                cfg.autoSprint = !cfg.autoSprint;
                ModConfig.save();
                sendActionBar(client, "Auto-Sprint: " + onOff(cfg.autoSprint));
            }
            while (toggleLowHealth.consumeClick()) {
                cfg.lowHealthAlert = !cfg.lowHealthAlert;
                ModConfig.save();
                sendActionBar(client, "Low-Health Alert: " + onOff(cfg.lowHealthAlert));
            }
            while (togglePvpHud.consumeClick()) {
                cfg.pvpInfoHud = !cfg.pvpInfoHud;
                ModConfig.save();
                sendActionBar(client, "PvP Info HUD: " + onOff(cfg.pvpInfoHud));
            }
            while (quickStatus.consumeClick()) {
                sendCombatStatus(client);
            }

            if (client.player == null || client.level == null) {
                restoreOptimizations(client, false, false, false);
                previousAttackDown = false;
                return;
            }
            tickCounter++;
            boolean attackDown = client.options.keyAttack.isDown();
            if (attackDown && !previousAttackDown) {
                cpsWindowClicks++;
            }
            previousAttackDown = attackDown;
            if (tickCounter % 20 == 0) {
                estimatedCps = Math.min(cpsWindowClicks, 20);
                cpsWindowClicks = 0;
            }

            if (cfg.masterEnabled) {
                while (selectWaterBucket.consumeClick()) {
                    if (cfg.waterBucketHelper) selectHotbarItem(client, Items.WATER_BUCKET, "Water bucket");
                }
                while (selectGapple.consumeClick()) {
                    if (cfg.gappleHelper
                            && !selectHotbarItem(client, Items.ENCHANTED_GOLDEN_APPLE, "Enchanted Golden Apple")) {
                        selectHotbarItem(client, Items.GOLDEN_APPLE, "Golden Apple");
                    }
                }
                while (selectTotem.consumeClick()) {
                    if (cfg.totemHelper) selectHotbarItem(client, Items.TOTEM_OF_UNDYING, "Totem of Undying");
                }
            } else {
                while (selectWaterBucket.consumeClick()) { /* discard disabled feature input */ }
                while (selectGapple.consumeClick()) { /* discard disabled feature input */ }
                while (selectTotem.consumeClick()) { /* discard disabled feature input */ }
            }

            boolean clutch = cfg.masterEnabled && cfg.lowFpsClutchMode
                    && client.getFps() < cfg.lowFpsThreshold;
            restoreOptimizations(client,
                    cfg.masterEnabled && (cfg.smartCloudSkyCull && client.getFps() < 60 || clutch),
                    cfg.masterEnabled && (cfg.particleEffectSaver && client.getFps() < 50 || clutch),
                    cfg.masterEnabled && (cfg.entityDetailSaver && client.getFps() < 50 || clutch));

            if (!cfg.masterEnabled) return;
            if (cfg.autoSprint && client.options.keyUp.isDown() && !client.player.isShiftKeyDown()
                    && !client.player.isSprinting()) {
                client.player.setSprinting(true);
            }
            if (cfg.smartAimHelper && client.screen == null && holdingWeapon(client)) applySmartAim(client);
            if (cfg.hitSelectExtraPro && client.screen == null && holdingWeapon(client)) runHitSelect(client);

            updateCombo(client);
            if (cfg.lowHealthAlert && tickCounter % 20 == 0 && client.player.getHealth() <= 8.0f) {
                sendActionBar(client, String.format(Locale.ROOT, "LOW HEALTH: %.1f HP", client.player.getHealth()));
            } else if (cfg.pvpInfoHud && tickCounter % 10 == 0) {
                sendPvpInfo(client);
            } else if (cfg.quickCombatStatus && tickCounter % 40 == 0) {
                sendCombatStatus(client);
            }
        });

        LOGGER.info("OmniBox PvP & Optimizer v0.4.0 initialized for Minecraft 1.21.11.");
    }

    private static KeyMapping register(String translationKey, int defaultKey, KeyMapping.Category category) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                translationKey, InputConstants.Type.KEYSYM, defaultKey, category));
    }

    private static void restoreOptimizations(Minecraft client, boolean clouds, boolean particles, boolean entities) {
        if (client.options == null) return;
        if (clouds && !cloudOverride) savedCloudStatus = client.options.cloudStatus().get();
        if (clouds) {
            client.options.cloudStatus().set(CloudStatus.OFF);
            cloudOverride = true;
        } else if (cloudOverride) {
            client.options.cloudStatus().set(savedCloudStatus);
            cloudOverride = false;
        }

        if (particles && !particleOverride) savedParticleStatus = client.options.particles().get();
        if (particles) {
            client.options.particles().set(ParticleStatus.MINIMAL);
            particleOverride = true;
        } else if (particleOverride) {
            client.options.particles().set(savedParticleStatus);
            particleOverride = false;
        }

        if (entities && !entityOverride) savedEntityDistance = client.options.entityDistanceScaling().get();
        if (entities) {
            client.options.entityDistanceScaling().set(Math.min(savedEntityDistance, 0.5));
            entityOverride = true;
        } else if (entityOverride) {
            client.options.entityDistanceScaling().set(savedEntityDistance);
            entityOverride = false;
        }
    }

    private static boolean holdingWeapon(Minecraft client) {
        if (client.player == null) return false;
        ItemStack stack = client.player.getMainHandItem();
        return !stack.isEmpty() && (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES));
    }

    private static void applySmartAim(Minecraft client) {
        if (client.player == null || client.level == null) return;
        Vec3 eye = client.player.getEyePosition(1.0f);
        Vec3 look = client.player.getViewVector(1.0f).normalize();
        LivingEntity target = client.level.getEntities(client.player, client.player.getBoundingBox().inflate(4.5),
                        entity -> entity instanceof LivingEntity living && living.isAlive()
                                && !living.isSpectator() && client.player.hasLineOfSight(living))
                .stream()
                .map(entity -> (LivingEntity) entity)
                .filter(living -> {
                    Vec3 offset = living.getBoundingBox().getCenter().subtract(eye);
                    double distance = offset.length();
                    if (distance < 0.1 || distance > 4.5) return false;
                    double angle = Math.toDegrees(Math.acos(Mth.clamp(look.dot(offset.scale(1.0 / distance)), -1.0, 1.0)));
                    return angle <= 6.5;
                })
                .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(client.player)))
                .orElse(null);
        if (target == null) return;

        Vec3 diff = target.getBoundingBox().getCenter().subtract(eye);
        double horizontal = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
        if (horizontal < 1.0e-4) return;
        float targetYaw = (float) (Mth.atan2(diff.z, diff.x) * (180.0 / Math.PI)) - 90.0f;
        float targetPitch = (float) -(Mth.atan2(diff.y, horizontal) * (180.0 / Math.PI));
        client.player.setYRot(client.player.getYRot() + Mth.wrapDegrees(targetYaw - client.player.getYRot()) * 0.18f);
        client.player.setXRot(Mth.clamp(client.player.getXRot()
                + Mth.wrapDegrees(targetPitch - client.player.getXRot()) * 0.18f, -90.0f, 90.0f));
    }

    private static void runHitSelect(Minecraft client) {
        if (client.player == null || client.gameMode == null || !client.options.keyAttack.isDown()
                || client.player.getAttackStrengthScale(0.5f) < 0.96f
                || !(client.hitResult instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target)
                || !target.isAlive()) return;

        boolean critWindow = !client.player.onGround() && client.player.fallDistance > 0.0f
                && !client.player.isInWater() && !client.player.onClimbable();
        if (!critWindow && !client.player.onGround()) return;
        long now = System.currentTimeMillis();
        if (now - lastAttackMs < (critWindow ? 35L : 65L)) return;
        lastAttackMs = now;
        if (client.player.isSprinting()) client.player.setSprinting(false);
        client.gameMode.attack(client.player, target);
        client.player.swing(client.player.getUsedItemHand());
    }

    private static boolean selectHotbarItem(Minecraft client, Item item, String label) {
        if (client.player == null) return false;
        for (int slot = 0; slot < 9; slot++) {
            if (client.player.getInventory().getItem(slot).is(item)) {
                client.player.getInventory().setSelectedSlot(slot);
                sendActionBar(client, label + " selected.");
                return true;
            }
        }
        sendActionBar(client, "No " + label.toLowerCase(Locale.ROOT) + " in hotbar.");
        return false;
    }

    private static void updateCombo(Minecraft client) {
        if (!(client.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)) {
            wasTargetHurt = false;
            return;
        }
        boolean hurt = target.hurtTime > 0;
        if (hurt && !wasTargetHurt) {
            boolean continuingCombo = tickCounter - lastComboTick <= 40 && lastTargetId == target.getId();
            comboCount = continuingCombo ? comboCount + 1 : 1;
            lastTargetId = target.getId();
            lastComboTick = tickCounter;
        }
        wasTargetHurt = hurt;
    }

    private static void sendPvpInfo(Minecraft client) {
        if (client.player == null) return;
        sendActionBar(client, String.format(Locale.ROOT, "FPS %d | Ping %dms | XYZ %d %d %d",
                client.getFps(), getPingMs(client), client.player.getBlockX(),
                client.player.getBlockY(), client.player.getBlockZ()));
    }

    private static void sendCombatStatus(Minecraft client) {
        if (client.player == null) return;
        sendActionBar(client, String.format(Locale.ROOT, "Ping %dms | CPS %d | Combo %d",
                getPingMs(client), estimatedCps, comboCount));
    }

    private static int getPingMs(Minecraft client) {
        if (client.player == null || client.getConnection() == null) return 0;
        PlayerInfo info = client.getConnection().getPlayerInfo(client.player.getUUID());
        return info == null ? 0 : Math.max(0, info.getLatency());
    }

    private static String onOff(boolean enabled) {
        return enabled ? "ON" : "OFF";
    }

    private static void sendActionBar(Minecraft client, String message) {
        if (client.player != null) client.player.displayClientMessage(Component.literal(message), true);
    }
}
