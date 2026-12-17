package vibe;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayDeque;

public class VibeDrop implements ClientModInitializer {
    static Config config;
    private final ArrayDeque<Integer> queue = new ArrayDeque<>();
    private boolean holding;
    private int held;
    private long splash;

    static void play(SoundEvent s, float pitch) {
        if (config.sound) Minecraft.getInstance().getSoundManager()
            .play(SimpleSoundInstance.forUI(s, pitch, config.volume / 100f));
    }

    static String id(ItemStack s) { return BuiltInRegistries.ITEM.getKey(s.getItem()).toString(); }

    @Override
    public void onInitializeClient() {
        config = Config.load();
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (!(screen instanceof InventoryScreen)) return;
            holding = false;
            int x = w / 2 - 55, y = Math.min(h - 22, h / 2 + 87);
            ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> {
                if (e.button() != 0 || e.y() < y || e.y() > y + 20 || e.x() < x || e.x() > x + 112) return true;
                if (e.x() > x + 92) mc.setScreen(new SettingsScreen(s));
                else if (config.hold) { holding = true; held = 0; }
                else drop(mc);
                return false;
            });
            ScreenMouseEvents.allowMouseRelease(screen).register((s, e) -> { holding = false; return true; });
            ScreenEvents.remove(screen).register(s -> holding = false);
            ScreenEvents.afterRender(screen).register((s, g, mx, my, d) -> draw(g, x, y));
        });
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void draw(GuiGraphics g, int x, int y) {
        int color = config.color();
        g.fill(x, y + 1, x + 90, y + 19, 0xE0181826);
        g.fill(x + 1, y, x + 89, y + 20, 0xE0181826);
        if (holding) g.fill(x + 2, y + 2, x + 2 + 86 * held / config.holdTicks, y + 18, color & 0x99FFFFFF);
        g.fill(x + 6, y + 18, x + 84, y + 19, color);
        var font = Minecraft.getInstance().font;
        g.drawCenteredString(font, holding ? "Dropping..." : config.hold ? "Hold to Drop" : "Drop", x + 45, y + 6, 0xFFFFFFFF);
        g.fill(x + 92, y, x + 112, y + 20, 0xE0181826);
        g.drawCenteredString(font, "\u2699", x + 102, y + 6, color);
        long age = System.currentTimeMillis() - splash;
        if (config.animation && age < 400) {
            int r = (int) (age / 12), a = (int) (255 * (400 - age) / 400);
            for (int i = 0; i < 12; i++) {
                double t = i * Math.PI / 6;
                int px = x + 45 + (int) (Math.cos(t) * (20 + r)), py = y + 10 + (int) (Math.sin(t) * (6 + r));
                g.fill(px, py, px + 2, py + 2, (color & 0xFFFFFF) | (a << 24));
            }
        }
    }

    private void drop(Minecraft mc) {
        if (mc.player == null || !queue.isEmpty()) return;
        Config.Preset p = config.preset();
        for (int i = 5; i <= 45; i++) {
            boolean area = i <= 8 ? p.armor : i <= 35 ? p.inventory : i <= 44 ? p.hotbar : p.offhand;
            ItemStack s = mc.player.inventoryMenu.getSlot(i).getItem();
            if (area && !s.isEmpty() && (!p.onlyChosen || p.items.contains(id(s)))) queue.add(i);
        }
        if (queue.isEmpty()) play(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7f);
        else { splash = System.currentTimeMillis(); play(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.4f); }
    }

    private void tick(Minecraft mc) {
        if (mc.player == null || mc.gameMode == null) { queue.clear(); return; }
        if (holding) {
            held++;
            if (held % 3 == 0) play(SoundEvents.NOTE_BLOCK_HARP.value(), 0.6f + 1.2f * held / config.holdTicks);
            if (held >= config.holdTicks) { holding = false; drop(mc); }
        }
        if (mc.player.containerMenu != mc.player.inventoryMenu) { queue.clear(); return; }
        for (int i = 0; i < config.speed && !queue.isEmpty(); i++) {
            mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, queue.poll(), 1, ClickType.THROW, mc.player);
            play(SoundEvents.ITEM_PICKUP, 1.6f);
        }
    }
}
