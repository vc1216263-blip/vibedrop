package vibe;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.*;

public class SettingsScreen extends Screen {
    private final Screen parent;
    private final Config c = VibeDrop.config;
    private int left, top;

    SettingsScreen(Screen parent) { super(Component.literal("VibeDrop")); this.parent = parent; }

    private void button(String text, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> {
            action.run();
            VibeDrop.play(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), 1.8f);
            c.save();
            rebuildWidgets();
        }).bounds(left + x, top + y, w, 18).build());
    }

    private static String on(boolean b) { return b ? "ON" : "off"; }

    @Override
    protected void init() {
        left = width / 2 - 155;
        top = Math.max(2, height / 2 - 108);
        Config.Preset p = c.preset();
        int n = c.presets.size();
        button("<", 0, 14, 20, () -> c.selected = Math.floorMod(c.selected - 1, n));
        EditBox name = new EditBox(font, left + 22, top + 14, 110, 18, Component.literal("Preset name"));
        name.setValue(p.name);
        name.setResponder(v -> p.name = v);
        addRenderableWidget(name);
        button(">", 134, 14, 20, () -> c.selected = Math.floorMod(c.selected + 1, n));
        button("New", 160, 14, 36, () -> add(new Config.Preset("My preset")));
        button("Copy", 198, 14, 36, () -> add(p.copy()));
        button("Delete", 236, 14, 42, () -> { if (n > 1) { c.presets.remove(p); c.selected = 0; } });

        button("Mode: " + (c.hold ? "Hold" : "Click"), 0, 36, 100, () -> c.hold = !c.hold);
        button("Hold: " + c.holdTicks / 20f + "s", 0, 56, 100, () -> c.holdTicks = c.holdTicks >= 40 ? 10 : c.holdTicks + 10);
        button("Speed: " + c.speed + "/tick", 0, 76, 100, () -> c.speed = c.speed % 4 + 1);
        button("Sound: " + on(c.sound), 0, 96, 100, () -> c.sound = !c.sound);
        button("Volume: " + c.volume + "%", 0, 116, 100, () -> c.volume = c.volume % 100 + 20);
        button("Splash: " + on(c.animation), 0, 136, 100, () -> c.animation = !c.animation);
        button("Change color", 0, 156, 100, () -> c.accent = (c.accent + 1) % Config.COLORS.length);

        button("Inventory: " + on(p.inventory), 105, 36, 100, () -> p.inventory = !p.inventory);
        button("Hotbar: " + on(p.hotbar), 209, 36, 100, () -> p.hotbar = !p.hotbar);
        button("Armor: " + on(p.armor), 105, 56, 100, () -> p.armor = !p.armor);
        button("Offhand: " + on(p.offhand), 209, 56, 100, () -> p.offhand = !p.offhand);
        button(p.onlyChosen ? "Only chosen items" : "Everything", 105, 76, 100, () -> p.onlyChosen = !p.onlyChosen);
        button("Save inventory", 209, 76, 100, () -> {
            Config.Preset made = new Config.Preset("From inventory");
            made.onlyChosen = true;
            made.items.addAll(carried());
            add(made);
        });
        button("Clear chosen", 105, 176, 100, () -> p.items.clear());
        button("Done", 209, 176, 100, this::onClose);
    }

    private void add(Config.Preset p) { c.presets.add(p); c.selected = c.presets.size() - 1; }

    private List<String> carried() {
        Set<String> ids = new LinkedHashSet<>();
        if (minecraft.player != null)
            for (int i = 5; i <= 45; i++) {
                ItemStack s = minecraft.player.inventoryMenu.getSlot(i).getItem();
                if (!s.isEmpty()) ids.add(VibeDrop.id(s));
            }
        return new ArrayList<>(ids);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        List<String> ids = carried();
        for (int i = 0; i < ids.size(); i++) {
            int x = left + 107 + i % 11 * 18, y = top + 100 + i / 11 * 18;
            if (e.x() >= x && e.x() < x + 18 && e.y() >= y && e.y() < y + 18) {
                List<String> items = c.preset().items;
                if (!items.remove(ids.get(i))) items.add(ids.get(i));
                c.preset().onlyChosen = true;
                c.save();
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseClicked(e, twice);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        g.fillGradient(0, 0, width, height, 0xF0141422, 0xF01C2A35);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        g.drawString(font, "VibeDrop presets (" + c.preset().items.size() + " items chosen)", left, top + 2, c.color());
        List<String> ids = carried();
        for (int i = 0; i < ids.size(); i++) {
            int x = left + 107 + i % 11 * 18, y = top + 100 + i / 11 * 18;
            g.fill(x, y, x + 17, y + 17, c.preset().items.contains(ids.get(i)) ? c.color() : 0x40FFFFFF);
            for (int s = 5; s <= 45; s++) {
                ItemStack stack = minecraft.player.inventoryMenu.getSlot(s).getItem();
                if (!stack.isEmpty() && VibeDrop.id(stack).equals(ids.get(i))) { g.renderItem(stack, x, y); break; }
            }
        }
    }

    @Override
    public void onClose() { c.save(); minecraft.setScreen(parent); }
}
