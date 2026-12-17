package vibe;

import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.util.*;

public class Config {
    public static class Preset {
        public String name;
        public boolean onlyChosen, inventory = true, hotbar, armor, offhand;
        public List<String> items = new ArrayList<>();
        Preset() {}
        Preset(String name, String... ids) {
            this.name = name;
            onlyChosen = ids.length > 0;
            for (String id : ids) items.add("minecraft:" + id);
        }
        Preset copy() {
            Preset p = new Preset();
            p.name = name + " copy"; p.onlyChosen = onlyChosen; p.inventory = inventory;
            p.hotbar = hotbar; p.armor = armor; p.offhand = offhand; p.items.addAll(items);
            return p;
        }
    }

    public boolean hold = true, sound = true, animation = true;
    public int holdTicks = 20, speed = 2, volume = 60, accent = 0, selected = 0;
    public List<Preset> presets = new ArrayList<>();
    public static final int[] COLORS = {0xFFB49CFF, 0xFF6FE3D2, 0xFFFF9EC4, 0xFFFFC978};

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("vibedrop.json"); }
    public Preset preset() { return presets.get(Math.floorMod(selected, presets.size())); }
    public int color() { return COLORS[Math.floorMod(accent, COLORS.length)]; }

    public static Config load() {
        Config c = null;
        try { c = new GsonBuilder().create().fromJson(Files.readString(file()), Config.class); }
        catch (Exception ignored) {}
        if (c == null) c = new Config();
        if (c.presets.isEmpty()) {
            c.presets.add(new Preset("Drop All"));
            c.presets.add(new Preset("Farm Dump", "bamboo", "sugar_cane", "cactus", "melon_slice", "pumpkin", "kelp"));
            c.presets.add(new Preset("Mining Junk", "cobblestone", "cobbled_deepslate", "dirt", "gravel", "andesite", "diorite", "granite", "tuff"));
            c.presets.add(new Preset("Mob Loot", "rotten_flesh", "bone", "string", "spider_eye", "arrow"));
        }
        return c;
    }

    public void save() {
        try { Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(this)); }
        catch (Exception e) { e.printStackTrace(); }
    }
}
