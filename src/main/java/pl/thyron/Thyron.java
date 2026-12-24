package pl.thyron;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.util.InputUtil;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Thyron implements ClientModInitializer {
    public static final Properties CFG = new Properties();
    public static int profile = 1;
    private boolean wasDown, openRequested;

    private static Path file() { return Path.of("config", "thyron-" + profile + ".properties"); }
    public static boolean on(String k) { return Boolean.parseBoolean(CFG.getProperty(k, "false")); }
    public static int num(String k, int def) {
        try { return Integer.parseInt(CFG.getProperty(k, "" + def)); } catch (NumberFormatException e) { return def; }
    }
    public static boolean save() {
        try (Writer w = Files.newBufferedWriter(file())) { CFG.store(w, "Thyron"); return true; }
        catch (IOException e) { return false; }
    }
    public static boolean load() {
        CFG.clear();
        try (Reader r = Files.newBufferedReader(file())) { CFG.load(r); return true; }
        catch (IOException e) { return false; }
    }

    @Override
    public void onInitializeClient() {
        load();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) ->
                dispatcher.register(ClientCommandManager.literal("thyron").executes(ctx -> {
                    openRequested = true; // otwieramy w nastepnym ticku, po zamknieciu czatu
                    return 1;
                })));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            long window = mc.getWindow().getHandle();
            // prawy Shift (344) dziala zawsze, plus klawisz ustawiony w Bind
            boolean down = InputUtil.isKeyPressed(window, 344) || InputUtil.isKeyPressed(window, num("bind", 344));
            if (mc.currentScreen == null && (openRequested || down && !wasDown)) {
                openRequested = false;
                mc.setScreen(new ClickGui());
            }
            wasDown = down;
        });
        HudRenderCallback.EVENT.register((ctx, tick) -> {
            var mc = net.minecraft.client.MinecraftClient.getInstance();
            ctx.drawTextWithShadow(mc.textRenderer, "Thyron Client", 4, 4, 0xFFB030FF);
            ctx.drawTextWithShadow(mc.textRenderer, "FPS: " + mc.getCurrentFps(), 4, 15, 0xFFFFFFFF);
            ctx.drawTextWithShadow(mc.textRenderer, "Menu: prawy Shift lub /thyron", 4, 26, 0xFFAAAAAA);
            int y = 4;
            for (String k : new TreeSet<>(CFG.stringPropertyNames())) {
                if (k.contains(".") || !on(k)) continue;
                String s = k + ": ON";
                ctx.drawTextWithShadow(mc.textRenderer, s, ctx.getScaledWindowWidth() - mc.textRenderer.getWidth(s) - 4, y, 0xFF55FF77);
                y += 11;
            }
        });
    }
}
