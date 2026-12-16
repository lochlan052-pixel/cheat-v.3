package com.example.coconut;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Features {
    public static final List<Feature> ALL = new ArrayList<>();
    private static final Map<String, Feature> MAP = new HashMap<>();

    private Features() {
    }

    private static void add(Feature f) {
        ALL.add(f);
        MAP.put(f.id, f);
    }

    public static Feature get(String id) {
        return MAP.get(id);
    }

    public static void init(ModConfig cfg) {
        // Combat
        add(new CombatFeatures.KillAura());
        add(new CombatFeatures.TriggerBot());
        add(new CombatFeatures.AimAssist());
        add(new CombatExtras.AutoClicker());
        add(new CombatExtras.Reach());
        add(new CombatExtras.Velocity());
        add(new CombatExtras.Criticals());
        add(new CombatExtras.HitBoxes());
        add(new CombatExtras.AutoWeapon());
        add(new CombatExtras.WTap());
        add(new CombatFeatures.AutoTotem());
        add(new CombatExtras.CrystalAura());
        // Movement
        add(new MovementFeatures.Sprint());
        add(new MovementFeatures.Speed());
        add(new MovementFeatures.Flight());
        add(new MovementFeatures.Step());
        add(new MovementExtras.NoSlow());
        add(new MovementExtras.HighJump());
        add(new MovementExtras.LongJump());
        add(new MovementExtras.SafeWalk());
        add(new MovementFeatures.Spider());
        add(new MovementExtras.Jesus());
        add(new MovementFeatures.DoubleJump());
        add(new MovementFeatures.AutoWalk());
        add(new MovementExtras.AutoTravel());
        // Player
        add(new PlayerExtras.AutoTool());
        add(new PlayerExtras.AutoArmor());
        add(new PlayerExtras.InventoryManager());
        add(new WorldFeatures.ChestStealer());
        add(new PlayerExtras.FastPlace());
        add(new PlayerExtras.FastUse());
        add(new MovementFeatures.NoFall());
        add(new PlayerExtras.AntiAFK());
        // Visual
        add(new RenderFeatures.PlayerESP());
        add(new RenderFeatures.MobESP());
        add(new VisualExtras.ItemESP());
        add(new RenderFeatures.StorageESP());
        add(new RenderFeatures.Tracers());
        add(new RenderFeatures.Nametags());
        add(new RenderFeatures.Fullbright());
        add(new RenderFeatures.XRay());
        add(new RenderFeatures.Chams());
        add(new RenderFeatures.Freecam());
        add(new WorldExtras.BlockOverlay());
        add(new VisualExtras.HudFeature());
        add(new VisualExtras.Keystrokes());
        add(new VisualExtras.Radar());
        // World
        add(new WorldExtras.Scaffold());
        add(new WorldExtras.FastBreak());
        add(new WorldFeatures.Nuker());
        add(new WorldExtras.AutoMine());
        add(new WorldExtras.AutoFarm());
        add(new WorldFeatures.StorageScan());
        add(new WorldExtras.StashFinder());
        add(new WorldExtras.ChunkScanner());
        add(new WorldFeatures.NewChunks());
        add(new WorldFeatures.PortalFinder());
        // Misc
        add(new MiscExtras.ClickGui());
        add(new MiscExtras.Macros());
        add(new Waypoints());
        add(new MiscFeatures.EntityRadar());
        add(new MiscFeatures.CoordLogger());
        add(new MiscFeatures.AutoRespawn());
        add(new MiscExtras.Performance());

        apply(cfg);
    }

    static void apply(ModConfig cfg) {
        for (Feature f : ALL) {
            f.setEnabled(cfg.modules.getOrDefault(f.id, f.defaultEnabled()));
            for (Feature.Setting s : f.settings) {
                Double v = cfg.settings.get(f.id + "." + s.name);
                if (v != null) s.value = v;
            }
        }
    }

    public static List<Feature> in(Feature.Category category) {
        List<Feature> out = new ArrayList<>();
        for (Feature f : ALL) {
            if (f.category == category) out.add(f);
        }
        return out;
    }

    public static void save() {
        ModConfig cfg = CoconutClient.CONFIG;
        for (Feature f : ALL) {
            cfg.modules.put(f.id, f.isEnabled());
            for (Feature.Setting s : f.settings) {
                cfg.settings.put(f.id + "." + s.name, s.value);
            }
        }
        cfg.save();
    }

    private static Path profilePath(int n) {
        return FabricLoader.getInstance().getConfigDir().resolve("coconut-profile-" + n + ".json");
    }

    public static boolean saveProfile(int n) {
        save();
        try {
            Files.copy(ModConfig.FILE, profilePath(n), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static boolean loadProfile(int n) {
        ModConfig p = ModConfig.read(profilePath(n));
        if (p == null) return false;
        ModConfig cur = CoconutClient.CONFIG;
        cur.modules = p.modules;
        cur.settings = p.settings;
        cur.friends = p.friends;
        cur.waypoints = p.waypoints;
        cur.macros = p.macros;
        apply(cur);
        save();
        return true;
    }
}
