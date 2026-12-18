# OmniBox PvP & Optimizer

Client-side Fabric mod for Minecraft 1.21.11. The Grave (`) key opens the feature menu; individual utility keybinds start unbound and can be changed under **Options → Controls → Key Binds → OmniBox PvP**. Mod Menu is optional and opens the same settings screen from the Mods list.

## Install

Install Fabric Loader and Fabric API for Minecraft 1.21.11, then put the built mod JAR in the Minecraft `mods` folder. Java 21 or newer is required. Mod Menu is optional.

## Features

Toggle states are saved in `config/omnibox-pvp-v2.json`. Graphics-changing optimizations are off by default; enable them from the Performance tab when wanted. On upgrade, the config is migrated once to disable these optimizations, avoiding surprise changes to existing video settings. When enabled, cloud, particle, and entity-distance optimizations temporarily lower the matching video options under load and restore the previous settings afterward. They use FPS hysteresis to avoid rapid toggling near their thresholds, and respect manual option changes made while an optimization is active. Low-FPS Clutch Mode applies all three optimizations using its adjustable threshold.

The Performance tab includes an optional Max FPS preset that enables the existing reversible optimizations and sets the clutch threshold to 60 FPS.

Low-health alerts are sent once when health falls below the threshold and re-arm after recovery. A separate keybind shows FPS, ping, and health only when requested. The water-bucket, golden-apple, totem, end-crystal, and crossbow helpers only select matching hotbar items; they do not use items, place crystals, or automate combat. Their keybinds start unbound. Manual Gear Check reports main-hand durability and whether a held crossbow is loaded; it does not reload, switch items, aim, or attack.

Manual Aim Feedback reports crosshair alignment and distance for the entity already under the crosshair. Attack Readiness reports the vanilla attack cooldown, and Manual Hit Timing Coach combines that cooldown with the target's hurt recovery state. Combined Manual Combat Coach reports alignment, distance, cooldown, and target recovery together; when holding a spear it also reminds you that Jab/Charge spacing differs and Lunge spends hunger and durability. These tools run only when their unbound keybinds are pressed; they do not scan for targets, rotate the view, click, swap equipment, or attack. All utility keys can be rebound in Controls; only the feature menu is bound by default. Golden Apple selection prefers enchanted golden apples and falls back to regular golden apples.

The PvP tab lets you enable or disable each manual feedback tool independently. Aim Optimizer is a manual attack-readiness readout; Hit-Select Coach reports attack cooldown and target recovery without performing the hit. The Alerts tab also offers a Knockback Hazard Alert that warns after damage when lava or cobwebs are close; it never changes movement inputs.

## Build

Requires Java 21. Use the included Gradle wrapper:

```sh
./gradlew build
```

GitHub Actions builds the project with Gradle caching enabled and uploads the JARs as the `omnibox-pvp-mod-jar` artifact. The artifact includes `SHA256SUMS.txt` so downloaded JARs can be verified with `sha256sum -c SHA256SUMS.txt`.

The client does not change server rules, bypass server-side restrictions, alter entity hitboxes, automate attack timing, or modify network packets.
