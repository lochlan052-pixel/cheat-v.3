# Coconut Client (Fabric, Minecraft 1.21.11)

Client-side utility mod for private servers that allow cheats. 64 modules in six categories, all with settings.

## Build
Push this folder (including `.github`) to GitHub -> Actions -> **build** -> Run workflow -> download the `coconut-client` artifact.
Use the jar WITHOUT `-sources` in `.minecraft/mods` together with Fabric API.

## Use
- **Right Shift** opens the GUI. Left click a module = on/off. Right click = open its settings.
  Click or drag sliders, click ON/OFF switches, click mode options (right click = previous).
- Mouse wheel scrolls a panel. Search box top right. Bottom right: config profiles 1-5 (Save / Load).
- Every module has an unbound key: Options > Controls > Key Binds > "Coconut Client".
- `B` saves a waypoint, `J K L ;` run macros 1-4.
- Chat commands: `.help`, `.friend add|remove|list <name>`, `.wp add|remove|list`, `.macro <1-4> <text>`, `.toggle <module>`, `.profile save|load <n>`.
- Config is in `config/coconut.json`.
- HUD / Keystrokes / Radar position: use their X / Y sliders.

## Not included
Backtrack, anchor modules, Auction House Sniper, Auto Sell, and anything that hides the mod from anti-cheat.
