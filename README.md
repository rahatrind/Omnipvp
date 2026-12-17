# OmniBox PvP & Optimizer

Client-side Fabric mod for Minecraft 1.21.11. The Grave (`) key opens the feature menu; individual utility keybinds start unbound and can be changed under **Options → Controls → Key Binds → OmniBox PvP**. Mod Menu is optional and opens the same settings screen from the Mods list.

Toggle states are saved immediately in `config/omnibox-pvp-v2.json`. Graphics-changing features (the FPS optimizers and Subtle Smaller Look) are off by default; enable them individually in the feature menu so you can test their effects safely. The FPS optimizers temporarily reduce clouds, particles, and entity render distance when their thresholds are reached, then restore the options that were active beforehand. The Subtle Smaller Look option scales other player models client-side only; it does not change hitboxes or server behavior. Existing config files are migrated to these safe defaults once.

Smart Aim Helper and HitSelect Extra Pro are off by default. These features modify local view rotation or attack timing; use them only where permitted by the server.

## Build

Requires Java 21 and Gradle 9.9.4 (required by Fabric Loom 1.17.12):

```sh
gradle build
```

GitHub Actions also builds the project and uploads `build/libs/*.jar` as the `omnibox-pvp-mod-jar` artifact.

Vanilla Minecraft has no client-side hotbar switch cooldown to disable. The No Switch Cooldown option is retained in the config/menu for compatibility with supported client-side switching behavior; it cannot bypass server-enforced restrictions.
