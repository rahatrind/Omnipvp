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
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
        public boolean knockbackHazardAlert = true;
        public boolean autoSprint;
        public boolean waterBucketHelper = true;
        public boolean gappleHelper = true;
        public boolean totemHelper = true;
        public boolean crystalHelper = true;
        public boolean crossbowHelper = true;
        public boolean manualGearCheck = true;
        public boolean lowHealthAlert = true;
        public boolean manualAimFeedback = true;
        public boolean attackReadinessFeedback = true;
        public boolean manualHitTimingCoach = true;
        public boolean manualCombatCoach = true;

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
            instance.configVersion = CURRENT_CONFIG_VERSION;
            instance.clamp();
            try {
                Files.createDirectories(FILE_PATH.getParent());
                Files.writeString(FILE_PATH, GSON.toJson(instance), StandardCharsets.UTF_8);
            } catch (IOException exception) {
                LOGGER.error("Could not save OmniBox config at {}", FILE_PATH, exception);
            }
        }

        public void clamp() {
            lowFpsThreshold = Mth.clamp(lowFpsThreshold, 15, 120);
        }
    }

    public static final class OmniBoxFeatureScreen extends Screen {
        private final Screen parent;
        private String selectedCategory = "Performance";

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
            addCategoryTabs();
            int y = 66;
            int settingsY = y + 46;

            switch (selectedCategory) {
                case "Performance" -> {
                    addToggle(startX, y, columnWidth, "Clouds Saver",
                            cfg.smartCloudSkyCull, value -> cfg.smartCloudSkyCull = value);
                    addToggle(startX + columnWidth + gap, y, columnWidth, "Particle & Effect Saver",
                            cfg.particleEffectSaver, value -> cfg.particleEffectSaver = value);
                    addToggle(startX, y + 23, columnWidth, "Entity Detail Saver",
                            cfg.entityDetailSaver, value -> cfg.entityDetailSaver = value);
                    addToggle(startX + columnWidth + gap, y + 23, columnWidth, "Low-FPS Clutch Mode",
                            cfg.lowFpsClutchMode, value -> cfg.lowFpsClutchMode = value);
                    this.addRenderableWidget(Button.builder(
                            Component.literal("Low-FPS threshold: " + cfg.lowFpsThreshold), button -> {
                                cfg.lowFpsThreshold = cfg.lowFpsThreshold >= 120 ? 15 : cfg.lowFpsThreshold + 15;
                                button.setMessage(Component.literal("Low-FPS threshold: " + cfg.lowFpsThreshold));
                                ModConfig.save();
                            }).bounds(startX, settingsY, columnWidth, 20).build());
                    this.addRenderableWidget(Button.builder(Component.literal("Apply Max FPS preset"), button -> {
                        cfg.masterEnabled = true;
                        cfg.smartCloudSkyCull = true;
                        cfg.particleEffectSaver = true;
                        cfg.entityDetailSaver = true;
                        cfg.lowFpsClutchMode = true;
                        cfg.lowFpsThreshold = 60;
                        featureFailureReported = false;
                        ModConfig.save();
                        rebuildWidgets();
                    }).bounds(startX + columnWidth + gap, settingsY, columnWidth, 20).build());
                }
                case "Helpers" -> {
                    addToggle(startX, y, columnWidth, "Water Bucket Helper",
                            cfg.waterBucketHelper, value -> cfg.waterBucketHelper = value);
                    addToggle(startX + columnWidth + gap, y, columnWidth, "Gapple Helper",
                            cfg.gappleHelper, value -> cfg.gappleHelper = value);
                    addToggle(startX, y + 23, columnWidth, "Totem Helper",
                            cfg.totemHelper, value -> cfg.totemHelper = value);
                    addToggle(startX + columnWidth + gap, y + 23, columnWidth, "Crystal Helper",
                            cfg.crystalHelper, value -> cfg.crystalHelper = value);
                    addToggle(startX, y + 46, columnWidth, "Crossbow Helper",
                            cfg.crossbowHelper, value -> cfg.crossbowHelper = value);
                    addToggle(startX + columnWidth + gap, y + 46, columnWidth, "Manual Gear Check",
                            cfg.manualGearCheck, value -> cfg.manualGearCheck = value);
                }
                case "Alerts" -> {
                    addToggle(startX, y, columnWidth, "Low-Health Alert",
                            cfg.lowHealthAlert, value -> cfg.lowHealthAlert = value);
                    addToggle(startX, y + 23, columnWidth, "Knockback Hazard Alert",
                            cfg.knockbackHazardAlert, value -> cfg.knockbackHazardAlert = value);
                }
                case "PvP" -> {
                    addToggle(startX, y, columnWidth, "Manual Aim Feedback",
                            cfg.manualAimFeedback, value -> cfg.manualAimFeedback = value);
                    addToggle(startX + columnWidth + gap, y, columnWidth, "Aim Optimizer (manual)",
                            cfg.attackReadinessFeedback, value -> cfg.attackReadinessFeedback = value);
                    addToggle(startX, y + 23, columnWidth, "Hit-Select Coach (manual)",
                            cfg.manualHitTimingCoach, value -> cfg.manualHitTimingCoach = value);
                    addToggle(startX + columnWidth + gap, y + 23, columnWidth, "Combat Coach (manual)",
                            cfg.manualCombatCoach, value -> cfg.manualCombatCoach = value);
                }
                case "General" -> {
                    addToggle(startX, y, columnWidth, "Master System",
                            cfg.masterEnabled, value -> cfg.masterEnabled = value);
                    addToggle(startX + columnWidth + gap, y, columnWidth, "Auto-Sprint",
                            cfg.autoSprint, value -> cfg.autoSprint = value);
                }
                default -> throw new IllegalStateException("Unknown feature category: " + selectedCategory);
            }

            int doneY = Math.min(settingsY + 48, this.height - 24);
            this.addRenderableWidget(Button.builder(Component.literal("Done"), button -> close())
                    .bounds((this.width - 120) / 2, doneY, 120, 20).build());
        }

        private void addCategoryTabs() {
            String[] categories = {"Performance", "Helpers", "Alerts", "PvP", "General"};
            int gap = 4;
            int width = (this.width - 20 - gap * (categories.length - 1)) / categories.length;
            int x = 10;
            for (String category : categories) {
                String label = switch (category) {
                    case "Performance" -> "Perf";
                    case "Helpers" -> "Items";
                    case "Alerts" -> "Alert";
                    case "General" -> "Gen";
                    default -> category;
                };
                this.addRenderableWidget(Button.builder(
                        Component.literal((selectedCategory.equals(category) ? "* " : "") + label), button -> {
                            selectedCategory = category;
                            rebuildWidgets();
                        }).bounds(x, 38, width, 20).build());
                x += width + gap;
            }
        }

        private void addToggle(int x, int y, int width, String label, boolean value, Consumer<Boolean> setter) {
            boolean[] state = {value};
            this.addRenderableWidget(Button.builder(toggleMessage(label, state[0]), button -> {
                state[0] = !state[0];
                setter.accept(state[0]);
                if (label.equals("Master System") && state[0]) featureFailureReported = false;
                button.setMessage(toggleMessage(label, state[0]));
                ModConfig.save();
            }).bounds(x, y, width, 20).build());
        }

        private static Component toggleMessage(String label, boolean enabled) {
            return Component.literal(label + ": " + (enabled ? "ON" : "OFF"));
        }

        private void close() {
            ModConfig.save();
            this.minecraft.setScreen(parent);
        }

        @Override
        public void onClose() {
            close();
        }
    }

    private static boolean cloudOverride;
    private static boolean particleOverride;
    private static boolean entityOverride;
    private static boolean cloudOverrideSuppressed;
    private static boolean particleOverrideSuppressed;
    private static boolean entityOverrideSuppressed;
    private static boolean clutchActive;
    private static boolean lowHealthAlertSent;
    private static boolean featureFailureReported;
    private static long lastKnockbackHazardAlertTick = Long.MIN_VALUE;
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
        KeyMapping selectCrystal = register("key.omnibox-pvp-mod.select_crystal", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping selectCrossbow = register("key.omnibox-pvp-mod.select_crossbow", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping gearCheck = register("key.omnibox-pvp-mod.gear_check", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping toggleLowHealth = register("key.omnibox-pvp-mod.toggle_low_health", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping quickStatus = register("key.omnibox-pvp-mod.quick_status", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping aimHelper = register("key.omnibox-pvp-mod.aim_helper", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping aimOptimizer = register("key.omnibox-pvp-mod.aim_optimizer", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping hitTimingCoach = register("key.omnibox-pvp-mod.hit_timing_coach", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping combatCoach = register("key.omnibox-pvp-mod.combat_coach", InputConstants.UNKNOWN.getValue(), category);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            try {
                ModConfig cfg = ModConfig.get();
                while (openFeatureMenu.consumeClick()) {
                    if (client.screen == null) {
                        client.setScreen(new OmniBoxFeatureScreen(null));
                    }
                }

                if (client.player == null || client.level == null) {
                    restoreOptimizations(client, false, false, false);
                    clutchActive = false;
                    lowHealthAlertSent = false;
                    lastKnockbackHazardAlertTick = Long.MIN_VALUE;
                    return;
                }
                if (client.screen == null) {
                    while (toggleAutoSprint.consumeClick()) {
                        cfg.autoSprint = !cfg.autoSprint;
                        ModConfig.save();
                        sendActionBar(client, "Auto-Sprint: " + onOff(cfg.autoSprint));
                    }
                    while (toggleLowHealth.consumeClick()) {
                        cfg.lowHealthAlert = !cfg.lowHealthAlert;
                        lowHealthAlertSent = false;
                        ModConfig.save();
                        sendActionBar(client, "Low-Health Alert: " + onOff(cfg.lowHealthAlert));
                    }
                    while (quickStatus.consumeClick()) {
                        sendCombatStatus(client);
                    }
                    while (aimHelper.consumeClick()) {
                        if (cfg.manualAimFeedback) sendAimFeedback(client);
                    }
                    while (aimOptimizer.consumeClick()) {
                        if (cfg.attackReadinessFeedback) sendAttackReadiness(client);
                    }
                    while (hitTimingCoach.consumeClick()) {
                        if (cfg.manualHitTimingCoach) sendHitTimingFeedback(client);
                    }
                    while (combatCoach.consumeClick()) {
                        if (cfg.manualCombatCoach) sendCombatCoachFeedback(client);
                    }
                    while (gearCheck.consumeClick()) {
                        if (cfg.manualGearCheck) sendGearCheck(client);
                    }
                    if (cfg.masterEnabled) {
                        while (selectWaterBucket.consumeClick()) {
                            if (cfg.waterBucketHelper) {
                                selectHotbarItem(client, "Water bucket", Items.WATER_BUCKET);
                            }
                        }
                        while (selectGapple.consumeClick()) {
                            if (cfg.gappleHelper) {
                                selectHotbarItem(client, "Golden apple", Items.ENCHANTED_GOLDEN_APPLE, Items.GOLDEN_APPLE);
                            }
                        }
                        while (selectTotem.consumeClick()) {
                            if (cfg.totemHelper) {
                                selectHotbarItem(client, "Totem of Undying", Items.TOTEM_OF_UNDYING);
                            }
                        }
                        while (selectCrystal.consumeClick()) {
                            if (cfg.crystalHelper) {
                                selectHotbarItem(client, "End Crystal", Items.END_CRYSTAL);
                            }
                        }
                    }
                    while (selectCrossbow.consumeClick()) {
                        if (cfg.masterEnabled && cfg.crossbowHelper) {
                            selectHotbarItem(client, "Crossbow", Items.CROSSBOW);
                        }
                    }
                } else {
                    discardClicks(toggleAutoSprint, toggleLowHealth, quickStatus,
                            aimHelper, aimOptimizer, hitTimingCoach, combatCoach, selectWaterBucket,
                            selectGapple, selectTotem, selectCrystal, selectCrossbow, gearCheck);
                }

                int fps = client.getFps();
                boolean clutchRequested = cfg.masterEnabled && cfg.lowFpsClutchMode
                        && fps < cfg.lowFpsThreshold;
                if (clutchActive) {
                    clutchActive = cfg.masterEnabled && cfg.lowFpsClutchMode
                            && fps < cfg.lowFpsThreshold + 5;
                } else {
                    clutchActive = clutchRequested;
                }
                restoreOptimizations(client,
                        cfg.masterEnabled && (clutchActive || cfg.smartCloudSkyCull
                                && (cloudOverride ? fps < 65 : fps < 60)),
                        cfg.masterEnabled && (clutchActive || cfg.particleEffectSaver
                                && (particleOverride ? fps < 55 : fps < 50)),
                        cfg.masterEnabled && (clutchActive || cfg.entityDetailSaver
                                && (entityOverride ? fps < 55 : fps < 50)));

                if (!cfg.masterEnabled) {
                    lowHealthAlertSent = false;
                    return;
                }
                if (client.screen == null && cfg.autoSprint && client.options.keyUp.isDown()
                        && !client.player.isShiftKeyDown() && !client.player.isSprinting()) {
                    client.player.setSprinting(true);
                }

                if (!cfg.lowHealthAlert || client.player.getHealth() > 10.0f) lowHealthAlertSent = false;
                if (cfg.lowHealthAlert && client.player.isAlive() && client.player.getHealth() <= 8.0f
                        && !lowHealthAlertSent) {
                    sendActionBar(client, String.format(Locale.ROOT, "LOW HEALTH: %.1f HP", client.player.getHealth()));
                    lowHealthAlertSent = true;
                }
                if (client.screen == null && cfg.knockbackHazardAlert) {
                    maybeSendKnockbackHazardAlert(client);
                }
            } catch (RuntimeException exception) {
                if (!featureFailureReported) {
                    LOGGER.error("OmniBox tick feature encountered an error; disabling features for safety", exception);
                    featureFailureReported = true;
                    ModConfig cfg = ModConfig.get();
                    if (cfg.masterEnabled) {
                        cfg.masterEnabled = false;
                        ModConfig.save();
                        sendActionBar(client, "OmniBox paused after an error; check latest.log.");
                    }
                }
                restoreOptimizations(client, false, false, false);
                clutchActive = false;
            }
        });

        LOGGER.info("OmniBox PvP & Optimizer v0.10.0 initialized for Minecraft 1.21.11.");
    }

    private static void maybeSendKnockbackHazardAlert(Minecraft client) {
        if (client.player == null || client.level == null || client.player.hurtTime <= 0) return;

        long gameTime = client.level.getGameTime();
        if (lastKnockbackHazardAlertTick != Long.MIN_VALUE
                && gameTime - lastKnockbackHazardAlertTick < 20) return;

        BlockPos playerPos = client.player.blockPosition();
        boolean nearLava = false;
        boolean nearCobweb = false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos pos = playerPos.offset(dx, dy, dz);
                    var state = client.level.getBlockState(pos);
                    if (state.is(Blocks.LAVA)) nearLava = true;
                    if (state.is(Blocks.COBWEB)) nearCobweb = true;
                }
            }
        }

        if (nearLava || nearCobweb) {
            String hazard = nearLava && nearCobweb ? "lava and cobweb"
                    : nearLava ? "lava" : "cobweb";
            sendActionBar(client, "Hazard nearby after damage (" + hazard + "); adjust manually.");
            lastKnockbackHazardAlertTick = gameTime;
        }
    }

    private static KeyMapping register(String translationKey, int defaultKey, KeyMapping.Category category) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                translationKey, InputConstants.Type.KEYSYM, defaultKey, category));
    }

    private static void discardClicks(KeyMapping... mappings) {
        for (KeyMapping mapping : mappings) {
            while (mapping.consumeClick()) {
                // Ignore utility key presses while another screen is open.
            }
        }
    }

    private static void restoreOptimizations(Minecraft client, boolean clouds, boolean particles, boolean entities) {
        if (client.options == null) return;
        if (clouds) {
            if (cloudOverrideSuppressed) {
                // Preserve a manual option change until this optimization cycle ends.
            } else if (cloudOverride && client.options.cloudStatus().get() != CloudStatus.OFF) {
                cloudOverride = false;
                cloudOverrideSuppressed = true;
            } else {
                if (!cloudOverride) savedCloudStatus = client.options.cloudStatus().get();
                if (client.options.cloudStatus().get() != CloudStatus.OFF) {
                    client.options.cloudStatus().set(CloudStatus.OFF);
                }
                cloudOverride = true;
            }
        } else {
            cloudOverrideSuppressed = false;
            if (cloudOverride && client.options.cloudStatus().get() == CloudStatus.OFF
                    && savedCloudStatus != null && savedCloudStatus != CloudStatus.OFF) {
                client.options.cloudStatus().set(savedCloudStatus);
            }
            cloudOverride = false;
        }

        if (particles) {
            if (particleOverrideSuppressed) {
                // Preserve a manual option change until this optimization cycle ends.
            } else if (particleOverride && client.options.particles().get() != ParticleStatus.MINIMAL) {
                particleOverride = false;
                particleOverrideSuppressed = true;
            } else {
                if (!particleOverride) savedParticleStatus = client.options.particles().get();
                if (client.options.particles().get() != ParticleStatus.MINIMAL) {
                    client.options.particles().set(ParticleStatus.MINIMAL);
                }
                particleOverride = true;
            }
        } else {
            particleOverrideSuppressed = false;
            if (particleOverride && client.options.particles().get() == ParticleStatus.MINIMAL
                    && savedParticleStatus != null && savedParticleStatus != ParticleStatus.MINIMAL) {
                client.options.particles().set(savedParticleStatus);
            }
            particleOverride = false;
        }

        if (entities) {
            if (entityOverrideSuppressed) {
                // Preserve a manual option change until this optimization cycle ends.
            } else if (entityOverride && Double.compare(client.options.entityDistanceScaling().get(),
                    Math.min(savedEntityDistance, 0.5)) != 0) {
                entityOverride = false;
                entityOverrideSuppressed = true;
            } else {
                if (!entityOverride) savedEntityDistance = client.options.entityDistanceScaling().get();
                double reducedDistance = Math.min(savedEntityDistance, 0.5);
                if (Double.compare(client.options.entityDistanceScaling().get(), reducedDistance) != 0) {
                    client.options.entityDistanceScaling().set(reducedDistance);
                }
                entityOverride = true;
            }
        } else {
            entityOverrideSuppressed = false;
            if (entityOverride && Double.compare(client.options.entityDistanceScaling().get(),
                    Math.min(savedEntityDistance, 0.5)) == 0
                    && Double.compare(savedEntityDistance, Math.min(savedEntityDistance, 0.5)) != 0) {
                client.options.entityDistanceScaling().set(savedEntityDistance);
            }
            entityOverride = false;
        }
    }

    private static boolean selectHotbarItem(Minecraft client, String label, Item... candidates) {
        if (client.player == null) return false;
        for (Item candidate : candidates) {
            for (int slot = 0; slot < 9; slot++) {
                if (client.player.getInventory().getItem(slot).is(candidate)) {
                    client.player.getInventory().setSelectedSlot(slot);
                    sendActionBar(client, label + " selected.");
                    return true;
                }
            }
        }
        sendActionBar(client, "No " + label.toLowerCase(Locale.ROOT) + " in hotbar.");
        return false;
    }

    private static void sendCombatStatus(Minecraft client) {
        if (client.player == null) return;
        sendActionBar(client, String.format(Locale.ROOT, "FPS %d | Ping %dms | HP %.1f",
                client.getFps(), getPingMs(client), client.player.getHealth()));
    }

    private static void sendGearCheck(Minecraft client) {
        if (client.player == null) return;
        ItemStack stack = client.player.getMainHandItem();
        if (stack.isEmpty()) {
            sendActionBar(client, "Gear check: main hand is empty.");
            return;
        }

        String itemName = stack.getHoverName().getString();
        String durability = "";
        if (stack.isDamageableItem()) {
            int remaining = stack.getMaxDamage() - stack.getDamageValue();
            int percent = Math.round(remaining * 100.0f / stack.getMaxDamage());
            durability = String.format(Locale.ROOT, " | durability %d%%", percent);
        }

        String detail = "";
        if (stack.getItem() instanceof CrossbowItem) {
            detail = CrossbowItem.isCharged(stack) ? " | loaded" : " | not loaded; reload manually";
        } else if (stack.is(Items.END_CRYSTAL)) {
            detail = " | choose a valid placement manually";
        } else if (stack.is(Items.WATER_BUCKET)) {
            detail = " | check landing area before use";
        }
        sendActionBar(client, "Gear check: " + itemName + durability + detail);
    }

    private static void sendAimFeedback(Minecraft client) {
        if (client.player == null) return;
        if (!(client.hitResult instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target)
                || !target.isAlive()) {
            sendActionBar(client, "Aim helper: place your crosshair on a living target.");
            return;
        }

        Vec3 toTarget = target.getBoundingBox().getCenter().subtract(client.player.getEyePosition(1.0f));
        double distance = toTarget.length();
        if (distance < 1.0e-4) {
            sendActionBar(client, "Aim helper: target is too close to measure.");
            return;
        }
        double dot = Mth.clamp(client.player.getViewVector(1.0f).normalize()
                .dot(toTarget.scale(1.0 / distance)), -1.0, 1.0);
        double angle = Math.toDegrees(Math.acos(dot));
        sendActionBar(client, String.format(Locale.ROOT, "Manual aim check: %.1f deg | %.1f blocks",
                angle, distance));
    }

    private static void sendAttackReadiness(Minecraft client) {
        if (client.player == null) return;
        float charge = client.player.getAttackStrengthScale(0.5f);
        sendActionBar(client, String.format(Locale.ROOT, "Attack charge: %d%% | %s",
                Math.round(charge * 100.0f), charge >= 0.9f ? "ready" : "recharging"));
    }

    private static void sendHitTimingFeedback(Minecraft client) {
        if (client.player == null) return;
        if (!(client.hitResult instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target)
                || !target.isAlive()) {
            sendActionBar(client, "Hit timing coach: aim at a living target first.");
            return;
        }

        float charge = client.player.getAttackStrengthScale(0.5f);
        String recovery = target.hurtTime > 0 ? "target recovering" : "target ready";
        String attack = charge >= 0.9f ? "attack charged" : "wait for recharge";
        sendActionBar(client, "Manual timing: " + attack + " | " + recovery);
    }

    private static void sendCombatCoachFeedback(Minecraft client) {
        if (client.player == null) return;

        float charge = client.player.getAttackStrengthScale(0.5f);
        String attackStatus = charge >= 0.9f ? "charged" : "recharging";
        if (!(client.hitResult instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target)
                || !target.isAlive()) {
            sendActionBar(client, String.format(Locale.ROOT,
                    "Coach: no living target | charge %d%% (%s)",
                    Math.round(charge * 100.0f), attackStatus));
            return;
        }

        Vec3 toTarget = target.getBoundingBox().getCenter().subtract(client.player.getEyePosition(1.0f));
        double distance = toTarget.length();
        if (distance < 1.0e-4) {
            sendActionBar(client, String.format(Locale.ROOT,
                    "Coach: target too close | charge %d%% (%s)",
                    Math.round(charge * 100.0f), attackStatus));
            return;
        }

        double alignment = Math.toDegrees(Math.acos(Mth.clamp(
                client.player.getViewVector(1.0f).normalize().dot(toTarget.scale(1.0 / distance)),
                -1.0, 1.0)));
        String recoveryStatus = target.hurtTime > 0 ? "recovering" : "ready";
        String weaponNote = isSpear(client.player.getMainHandItem())
                ? " | Spear: mind Jab/Charge spacing; Lunge costs hunger/durability"
                : "";
        sendActionBar(client, String.format(Locale.ROOT,
                "Coach: %.1f deg | %.1f blocks | %d%% %s | target %s%s",
                alignment, distance, Math.round(charge * 100.0f), attackStatus, recoveryStatus, weaponNote));
    }

    private static boolean isSpear(ItemStack stack) {
        String itemPath = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return itemPath.equals("spear") || itemPath.endsWith("_spear");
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
