package de.autotool;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class AutoTool implements ClientModInitializer {

    static class Tool {
        String item = "";
        String name = "";      // eigener Name, leer = ohne Namen
        String label = "";     // Anzeige im GUI
        transient boolean waitingForRepair;
    }

    static class Config {
        boolean enabled = true;
        String onBreak = "";
        String onInventoryFull = "";
        String onRepair = "";
        int percent = 10;      // On Break: Resthaltbarkeit in Prozent
        int freeSlots = 0;     // Inventar gilt als voll bei so vielen freien Slots
        List<Tool> tools = new ArrayList<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("autotool.json");
    static Config config = new Config();

    private final ArrayDeque<String> queue = new ArrayDeque<>();
    private int cooldown;
    private boolean inventoryWasFull;
    private boolean openRequested;

    @Override
    public void onInitializeClient() {
        load();
        KeyMapping openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.autotool.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, KeyMapping.Category.MISC));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(literal("autotool").executes(c -> {
                    openRequested = true;   // erst oeffnen, wenn der Chat zu ist
                    return 1;
                })));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.consumeClick()) openRequested = true;
            if (openRequested && client.player != null) {
                openRequested = false;
                client.setScreen(new ConfigScreen());
            }
            tick(client);
        });
    }

    private void tick(Minecraft client) {
        if (client.player == null || !config.enabled || client.screen instanceof ConfigScreen) {
            queue.clear();
            return;
        }

        for (InteractionHand hand : InteractionHand.values()) {
            checkTool(client.player.getItemInHand(hand));
        }
        checkInventory(client);

        if (cooldown > 0) {
            cooldown--;
        } else if (!queue.isEmpty()) {
            client.player.connection.sendCommand(queue.poll());
            cooldown = 20;   // 1 Sekunde Abstand
        }
    }

    private void checkTool(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageableItem()) return;
        Tool tool = find(stack);
        if (tool == null) return;

        int max = stack.getMaxDamage();
        double rest = (max - stack.getDamageValue()) * 100.0 / max;

        if (!tool.waitingForRepair && rest <= config.percent) {
            tool.waitingForRepair = true;
            enqueue(config.onBreak);
        } else if (tool.waitingForRepair && stack.getDamageValue() == 0) {
            tool.waitingForRepair = false;
            enqueue(config.onRepair);
        }
    }

    private void checkInventory(Minecraft client) {
        long empty = client.player.getInventory().getNonEquipmentItems().stream()
                .filter(ItemStack::isEmpty).count();
        boolean full = empty <= config.freeSlots;
        if (full && !inventoryWasFull) enqueue(config.onInventoryFull);
        inventoryWasFull = full;
    }

    /** Mehrere Commands mit ; trennen. */
    private void enqueue(String commands) {
        for (String part : commands.split(";")) {
            String command = part.trim();
            if (command.startsWith("/")) command = command.substring(1);
            if (!command.isEmpty()) queue.add(command);
        }
    }

    static Tool find(ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        for (Tool t : config.tools) {
            if (t.item.equals(id) && t.name.equals(customName(stack))) return t;
        }
        return null;
    }

    static Tool create(ItemStack stack) {
        Tool t = new Tool();
        t.item = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        t.name = customName(stack);
        t.label = stack.getHoverName().getString();
        return t;
    }

    private static String customName(ItemStack stack) {
        return stack.has(DataComponents.CUSTOM_NAME) ? stack.getHoverName().getString() : "";
    }

    private static void load() {
        try {
            if (Files.exists(FILE)) {
                Config loaded = GSON.fromJson(Files.readString(FILE), Config.class);
                if (loaded != null) config = loaded;
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[AutoTool] Config-Fehler: " + e);
        }
    }

    static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(config));
        } catch (IOException e) {
            System.err.println("[AutoTool] Speichern fehlgeschlagen: " + e);
        }
    }
}
