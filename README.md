# OmniBox PvP & Optimizer

Client-side Fabric mod for Minecraft 1.21.11. The Grave (`) key opens the feature menu; individual utility keybinds start unbound and can be changed under **Options → Controls → Key Binds → OmniBox PvP**. Mod Menu is optional and opens the same settings screen from the Mods list.

## Install

Install Fabric Loader and Fabric API for Minecraft 1.21.11, then put the built mod JAR in the Minecraft `mods` folder. Java 21 or newer is required. Mod Menu is optional.

## Features

Toggle states are saved in `config/omnibox-pvp-v2.json`. Cloud, particle, and entity-distance optimizations temporarily lower the matching video options under load and restore the previous settings afterward. They use FPS hysteresis to avoid rapid toggling near their thresholds, and respect manual option changes made while an optimization is active. Low-FPS Clutch Mode applies all three optimizations using its adjustable threshold.

The optional PvP Info HUD displays FPS, ping, health, and coordinates without replacing action-bar messages. Low-health alerts are sent once when health falls below the threshold and re-arm after recovery. Quick Combat Status is opt-in. The water-bucket, golden-apple, totem, and end-crystal helpers only select matching hotbar items; they do not use items, place crystals, or automate combat. Their keybinds start unbound. The HUD uses Fabric's supported rendering API; no mixins or renderer hooks are used.

All utility keys can be rebound in Controls; only the feature menu is bound by default. Golden Apple selection prefers enchanted golden apples and falls back to regular golden apples.

## Build

Requires Java 21. Use the included Gradle wrapper:

```sh
./gradlew build
```

GitHub Actions builds the project with Gradle caching enabled and uploads the JARs as the `omnibox-pvp-mod-jar` artifact. The artifact includes `SHA256SUMS.txt` so downloaded JARs can be verified with `sha256sum -c SHA256SUMS.txt`.

The client does not change server rules, bypass server-side restrictions, or alter entity hitboxes.
