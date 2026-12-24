package de.autotool;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.stream.Collectors;

public class ConfigScreen extends Screen {

    private static final String[] TITLES = {"On Break", "On Inventory Full", "On Repair"};
    private static final String[] TEXTS = {
            "Command, wenn ein Tool kurz vor dem Zerbrechen ist.",
            "Command, wenn das Inventar voll ist.",
            "Command, wenn ein Tool vollständig repariert wurde."
    };

    private EditBox onBreak, onFull, onRepair, percent, freeSlots;

    public ConfigScreen() {
        super(Component.literal("AutoTool - Auto Command"));
    }

    @Override
    protected void init() {
        AutoTool.Config c = AutoTool.config;
        int left = width / 2 - 155;

        onBreak = box(left, 32, 150, c.onBreak);
        onFull = box(left, 68, 150, c.onInventoryFull);
        onRepair = box(left, 104, 150, c.onRepair);
        percent = box(left + 70, 134, 35, String.valueOf(c.percent));
        freeSlots = box(left + 180, 134, 35, String.valueOf(c.freeSlots));

        addRenderableWidget(Button.builder(toggleText(), b -> {
            c.enabled = !c.enabled;
            b.setMessage(toggleText());
        }).bounds(left + 230, 134, 80, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Item in der Hand hinzufügen / entfernen"), b -> {
            if (minecraft.player == null) return;
            ItemStack stack = minecraft.player.getMainHandItem();
            if (stack.isEmpty() || !stack.isDamageableItem()) {
                b.setMessage(Component.literal("Halte ein Tool in der Haupthand!"));
                return;
            }
            AutoTool.Tool existing = AutoTool.find(stack);
            if (existing == null) c.tools.add(AutoTool.create(stack));
            else c.tools.remove(existing);
            b.setMessage(Component.literal(existing == null ? "Hinzugefügt" : "Entfernt"));
        }).bounds(left, 158, 310, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Speichern & Schließen"), b -> onClose())
                .bounds(left + 75, height - 24, 160, 20).build());
    }

    private EditBox box(int x, int y, int w, String value) {
        EditBox box = new EditBox(font, x, y, w, 18, Component.empty());
        box.setMaxLength(256);
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private Component toggleText() {
        return Component.literal(AutoTool.config.enabled ? "Mod: AN" : "Mod: AUS");
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int left = width / 2 - 155;
        g.drawCenteredString(font, title, width / 2, 8, 0xFFFFFFFF);

        for (int i = 0; i < 3; i++) {
            int y = 22 + i * 36;
            g.drawString(font, TITLES[i], left, y, 0xFFFFFFFF);
            int line = y + 4;
            for (var text : font.split(Component.literal(TEXTS[i]), 150)) {
                g.drawString(font, text, left + 160, line, 0xFFAAAAAA);
                line += 10;
            }
        }

        g.drawString(font, "Break bei %", left, 139, 0xFFFFFFFF);
        g.drawString(font, "Freie Slots", left + 115, 139, 0xFFFFFFFF);

        String items = AutoTool.config.tools.isEmpty() ? "noch keine"
                : AutoTool.config.tools.stream().map(t -> t.label).collect(Collectors.joining(", "));
        int line = 182;
        for (var text : font.split(Component.literal("Items: " + items), 310)) {
            if (line > height - 34) break;
            g.drawString(font, text, left, line, 0xFFAAAAAA);
            line += 10;
        }
    }

    /** Wird bei jedem Schliessen aufgerufen, auch mit ESC. */
    @Override
    public void removed() {
        AutoTool.Config c = AutoTool.config;
        c.onBreak = onBreak.getValue();
        c.onInventoryFull = onFull.getValue();
        c.onRepair = onRepair.getValue();
        c.percent = number(percent.getValue(), c.percent, 1, 99);
        c.freeSlots = number(freeSlots.getValue(), c.freeSlots, 0, 35);
        AutoTool.save();
        super.removed();
    }

    private static int number(String text, int fallback, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(text.trim())));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
