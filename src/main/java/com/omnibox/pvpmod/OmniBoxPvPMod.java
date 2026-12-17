package com.omnibox.pvpmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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

public class OmniBoxPvPMod implements ClientModInitializer {
    public static final String MOD_ID = "omnibox-pvp-mod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final class ModConfig {
        private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
        private static final Path FILE_PATH = FabricLoader.getInstance()
                .getConfigDir()
                .resolve("omnibox-pvp-v2.json");

        public boolean masterEnabled = true;
        public boolean waterBucketHelper = true;
        public boolean autoSprint = false;
        public boolean gappleHelper = true;
        public boolean totemHelper = true;
        public boolean lowHealthAlert = true;
        public boolean pvpInfoHud = false;

        public boolean hitSelectExtraPro = true;
        public boolean smartAimHelper = true;
        public boolean subtleOpponentScale = true;
        public float opponentVisualScale = 0.90f;
        public boolean pvpClutchOptimizer = true;
        public boolean instantInventorySwitch = true;

        private static ModConfig instance = new ModConfig();

        public static ModConfig get() {
            return instance;
        }

        public static void load() {
            if (!Files.exists(FILE_PATH)) {
                save();
                return;
            }
            try {
                String json = Files.readString(FILE_PATH, StandardCharsets.UTF_8);
                ModConfig loaded = GSON.fromJson(json, ModConfig.class);
                if (loaded != null) {
                    loaded.clamp();
                    instance = loaded;
                }
            } catch (Exception ignored) {
                instance = new ModConfig();
                save();
            }
        }

        public static void save() {
            instance.clamp();
            try {
                Files.createDirectories(FILE_PATH.getParent());
                Files.writeString(FILE_PATH, GSON.toJson(instance), StandardCharsets.UTF_8);
            } catch (IOException ignored) {
            }
        }

        public void clamp() {
            opponentVisualScale = Mth.clamp(opponentVisualScale, 0.80f, 1.00f);
        }
    }

    public static final class OmniBoxFeatureScreen extends Screen {
        private final Screen parent;

        public OmniBoxFeatureScreen(Screen parent) {
            super(Component.literal("OmniBox PvP & Optimizer — Feature Toggles"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            ModConfig cfg = ModConfig.get();
            int colWidth = 175;
            int gapX = 10;
            int startX = (this.width - (colWidth * 2 + gapX)) / 2;
            int y = 36;
            int rowStep = 24;

            addToggle(startX, y, colWidth, "Master System", cfg.masterEnabled, v -> cfg.masterEnabled = v);
            addToggle(startX + colWidth + gapX, y, colWidth, "HitSelect Extra Pro", cfg.hitSelectExtraPro, v -> cfg.hitSelectExtraPro = v);
            y += rowStep;

            addToggle(startX, y, colWidth, "Smart Aim Helper", cfg.smartAimHelper, v -> cfg.smartAimHelper = v);
            addToggle(startX + colWidth + gapX, y, colWidth, "Subtle Smaller Look", cfg.subtleOpponentScale, v -> cfg.subtleOpponentScale = v);
            y += rowStep;

            addToggle(startX, y, colWidth, "PvP & Clutch Optimizer", cfg.pvpClutchOptimizer, v -> cfg.pvpClutchOptimizer = v);
            addToggle(startX + colWidth + gapX, y, colWidth, "No Switch Cooldown", cfg.instantInventorySwitch, v -> cfg.instantInventorySwitch = v);
            y += rowStep;

            addToggle(startX, y, colWidth, "Auto-Sprint", cfg.autoSprint, v -> cfg.autoSprint = v);
            addToggle(startX + colWidth + gapX, y, colWidth, "Low-Health Alert", cfg.lowHealthAlert, v -> cfg.lowHealthAlert = v);
            y += rowStep;

            addToggle(startX, y, colWidth, "PvP Info HUD", cfg.pvpInfoHud, v -> cfg.pvpInfoHud = v);
            addToggle(startX + colWidth + gapX, y, colWidth, "Water Bucket Helper", cfg.waterBucketHelper, v -> cfg.waterBucketHelper = v);
            y += rowStep;

            addToggle(startX, y, colWidth, "Gapple Helper", cfg.gappleHelper, v -> cfg.gappleHelper = v);
            addToggle(startX + colWidth + gapX, y, colWidth, "Totem Helper", cfg.totemHelper, v -> cfg.totemHelper = v);
            y += rowStep + 6;

            this.addRenderableWidget(Button.builder(Component.literal("Done"), btn -> {
                ModConfig.save();
                this.minecraft.setScreen(parent);
            }).bounds((this.width - 160) / 2, Math.min(y, this.height - 28), 160, 20).build());
        }

        private void addToggle(int x, int y, int width, String label, boolean initialValue, java.util.function.Consumer<Boolean> setter) {
            final boolean[] state = {initialValue};
            this.addRenderableWidget(Button.builder(formatLabel(label, state[0]), btn -> {
                state[0] = !state[0];
                setter.accept(state[0]);
                ModConfig.save();
                btn.setMessage(formatLabel(label, state[0]));
            }).bounds(x, y, width, 20).build());
        }

        private static Component formatLabel(String label, boolean enabled) {
            return Component.literal(label + ": " + (enabled ? "ON" : "OFF"));
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);
        }

        @Override
        public void onClose() {
            ModConfig.save();
            this.minecraft.setScreen(parent);
        }
    }

    private static long lastAttackMs = 0L;
    private static int tickCounter = 0;

    @Override
    public void onInitializeClient() {
        ModConfig.load();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main")
        );

        KeyMapping openFeatureMenu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.omnibox-pvp-mod.open_feature_menu",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_T,
                category
        ));

        KeyMapping selectWaterBucket = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.omnibox-pvp-mod.select_water_bucket",
                InputConstants.Type.KEYSYM,
                InputConstants.UNKNOWN.getValue(),
                category
        ));
        KeyMapping toggleAutoSprint = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.omnibox-pvp-mod.toggle_auto_sprint",
                InputConstants.Type.KEYSYM,
                InputConstants.UNKNOWN.getValue(),
                category
        ));
        KeyMapping selectGapple = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.omnibox-pvp-mod.select_gapple",
                InputConstants.Type.KEYSYM,
                InputConstants.UNKNOWN.getValue(),
                category
        ));
        KeyMapping selectTotem = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.omnibox-pvp-mod.select_totem",
                InputConstants.Type.KEYSYM,
                InputConstants.UNKNOWN.getValue(),
                category
        ));
        KeyMapping toggleLowHealth = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.omnibox-pvp-mod.toggle_low_health",
                InputConstants.Type.KEYSYM,
                InputConstants.UNKNOWN.getValue(),
                category
        ));
        KeyMapping togglePvpHud = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.omnibox-pvp-mod.toggle_pvp_hud",
                InputConstants.Type.KEYSYM,
                InputConstants.UNKNOWN.getValue(),
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ModConfig cfg = ModConfig.get();

            while (openFeatureMenu.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new OmniBoxFeatureScreen(null));
                }
            }

            if (client.player == null) {
                return;
            }
            tickCounter++;

            while (selectWaterBucket.consumeClick()) {
                if (cfg.masterEnabled && cfg.waterBucketHelper) {
                    selectHotbarItem(client, Items.WATER_BUCKET, "Water bucket");
                }
            }
            while (toggleAutoSprint.consumeClick()) {
                cfg.autoSprint = !cfg.autoSprint;
                ModConfig.save();
                sendActionBar(client, "Auto-Sprint: " + (cfg.autoSprint ? "ON" : "OFF"));
            }
            while (selectGapple.consumeClick()) {
                if (cfg.masterEnabled && cfg.gappleHelper) {
                    if (!selectHotbarItem(client, Items.ENCHANTED_GOLDEN_APPLE, "Enchanted Golden Apple")) {
                        selectHotbarItem(client, Items.GOLDEN_APPLE, "Golden Apple");
                    }
                }
            }
            while (selectTotem.consumeClick()) {
                if (cfg.masterEnabled && cfg.totemHelper) {
                    selectHotbarItem(client, Items.TOTEM_OF_UNDYING, "Totem of Undying");
                }
            }
            while (toggleLowHealth.consumeClick()) {
                cfg.lowHealthAlert = !cfg.lowHealthAlert;
                ModConfig.save();
                sendActionBar(client, "Low-Health Alert: " + (cfg.lowHealthAlert ? "ON" : "OFF"));
            }
            while (togglePvpHud.consumeClick()) {
                cfg.pvpInfoHud = !cfg.pvpInfoHud;
                ModConfig.save();
                sendActionBar(client, "PvP Info HUD: " + (cfg.pvpInfoHud ? "ON" : "OFF"));
            }

            if (!cfg.masterEnabled) {
                return;
            }

            if (cfg.autoSprint && client.options.keyUp.isDown() && !client.player.isShiftKeyDown()) {
                client.player.setSprinting(true);
            }

            if (cfg.smartAimHelper && client.screen == null && holdingWeapon(client)) {
                applySmartAim(client);
            }

            if (cfg.hitSelectExtraPro && client.screen == null && holdingWeapon(client)) {
                runHitSelectExtraPro(client);
            }

            if (cfg.pvpClutchOptimizer && tickCounter % 40 == 0 && client.getFps() < 50) {
                client.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
            }

            if (cfg.lowHealthAlert && tickCounter % 20 == 0 && client.player.getHealth() <= 8.0f) {
                sendActionBar(client, String.format(Locale.ROOT, "LOW HEALTH: %.1f HP", client.player.getHealth()));
                return;
            }

            if (cfg.pvpInfoHud && tickCounter % 10 == 0) {
                int fps = client.getFps();
                int ping = getPingMs(client);
                sendActionBar(client, String.format(Locale.ROOT, "FPS: %d | Ping: %dms | XYZ: %d %d %d",
                        fps, ping,
                        client.player.getBlockX(),
                        client.player.getBlockY(),
                        client.player.getBlockZ()));
            }
        });

        LOGGER.info("OmniBox PvP & Optimizer v0.3.0 initialized for Minecraft 1.21.11.");
    }

    private static boolean holdingWeapon(Minecraft client) {
        if (client.player == null) return false;
        ItemStack stack = client.player.getMainHandStack();
        if (stack == null || stack.isEmpty()) return false;
        return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES);
    }

    private static void applySmartAim(Minecraft client) {
        if (client.player == null || client.level == null) return;
        Vec3 eye = client.player.getEyePosition(1.0f);
        Vec3 look = client.player.getViewVector(1.0f).normalize();

        LivingEntity target = client.level.getEntities(client.player, client.player.getBoundingBox().inflate(4.5),
                        e -> e instanceof LivingEntity living && living.isAlive() && !living.isSpectator() && client.player.hasLineOfSight(living))
                .stream()
                .map(e -> (LivingEntity) e)
                .filter(living -> {
                    Vec3 toCenter = living.getBoundingBox().getCenter().subtract(eye);
                    double dist = toCenter.length();
                    if (dist < 0.1 || dist > 4.5) return false;
                    double cos = look.dot(toCenter.scale(1.0 / dist));
                    double deg = Math.toDegrees(Math.acos(Mth.clamp(cos, -1.0, 1.0)));
                    return deg <= 6.5;
                })
                .min(Comparator.comparingDouble((Entity e) -> e.distanceToSqr(client.player)))
                .orElse(null);

        if (target == null) return;

        Vec3 aimAt = target.getBoundingBox().getCenter();
        Vec3 diff = aimAt.subtract(eye);
        double horiz = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
        if (horiz < 1.0e-4) return;

        float targetYaw = (float) (Mth.atan2(diff.z, diff.x) * (180.0 / Math.PI)) - 90.0f;
        float targetPitch = (float) (-(Mth.atan2(diff.y, horiz) * (180.0 / Math.PI)));

        float yawDelta = Mth.wrapDegrees(targetYaw - client.player.getYRot());
        float pitchDelta = Mth.wrapDegrees(targetPitch - client.player.getXRot());

        client.player.setYRot(client.player.getYRot() + yawDelta * 0.22f);
        client.player.setXRot(Mth.clamp(client.player.getXRot() + pitchDelta * 0.22f, -90.0f, 90.0f));
    }

    private static void runHitSelectExtraPro(Minecraft client) {
        if (client.player == null || client.gameMode == null) return;
        if (!client.options.keyAttack.isDown()) return;
        if (client.player.getAttackStrengthScale(0.5f) < 0.96f) return;
        if (!(client.hitResult instanceof EntityHitResult hit)) return;
        if (!(hit.getEntity() instanceof LivingEntity target) || !target.isAlive()) return;

        boolean critReady = !client.player.onGround() && client.player.fallDistance > 0.0f;
        boolean tradingHit = client.player.hurtTime > 0 || target.hurtTime == 0;
        if (!critReady && !tradingHit) return;

        long now = System.currentTimeMillis();
        long minGap = critReady ? 35L : 65L;
        if (now - lastAttackMs < minGap) return;

        lastAttackMs = now;
        if (client.player.isSprinting()) {
            client.player.setSprinting(false);
        }
        client.gameMode.attack(client.player, target);
        client.player.swing(client.player.getUsedItemHand());
    }

    private static boolean selectHotbarItem(Minecraft client, Item targetItem, String label) {
        if (client.player == null) return false;
        for (int slot = 0; slot < 9; slot++) {
            if (client.player.getInventory().getItem(slot).is(targetItem)) {
                client.player.getInventory().setSelectedSlot(slot);
                sendActionBar(client, label + " selected.");
                return true;
            }
        }
        sendActionBar(client, "No " + label.toLowerCase(Locale.ROOT) + " in hotbar.");
        return false;
    }

    private static int getPingMs(Minecraft client) {
        if (client.player == null || client.getConnection() == null) return 0;
        PlayerInfo info = client.getConnection().getPlayerInfo(client.player.getUUID());
        return info != null ? Math.max(0, info.getLatency()) : 0;
    }

    private static void sendActionBar(Minecraft client, String text) {
        if (client.player != null) {
            client.player.displayClientMessage(Component.literal(text), true);
        }
    }
                                                                         }
