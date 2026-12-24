package com.bettercontent.betterdeathsdoor.client;

import com.bettercontent.betterdeathsdoor.RevivalMod;
import com.bettercontent.betterdeathsdoor.mixin.DeathCauseAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** The native respawn replaces the local player. Retain the recap, not the old player or screen. */
@Mod.EventBusSubscriber(modid = RevivalMod.MOD_ID, value = Dist.CLIENT)
public final class DeathSpectatorHud {
    private static String cause, key;
    private static String notice = "";
    private static boolean relocate;
    private static Vec3 impulse = Vec3.ZERO;
    private static Screen records;
    private DeathSpectatorHud() {}

    public static void prepare(DeathScreen screen) {
        var text = ((DeathCauseAccessor) screen).betterDeathsDoor$causeOfDeath();
        cause = (text == null ? screen.getTitle() : text).getString();
    }
    static boolean retainingRecap() { return cause != null || key != null; }
    public static void start(String binding, Vec3 push) {
        key = binding;
        impulse = push;
    }
    public static void stop() {
        cause = key = null;
        notice = "";
        impulse = Vec3.ZERO;
        if (records != null && Minecraft.getInstance().screen == records) Minecraft.getInstance().setScreen(null);
        records = null;
    }
    public static void tick(boolean canRelocate, String message) {
        relocate = canRelocate;
        notice = message;
        var player = Minecraft.getInstance().player;
        if (player != null && player.isSpectator() && impulse != Vec3.ZERO) {
            // Vanilla spectator flight supplies drag. Never rotate or lock the camera.
            if (!InjuryClientConfig.REDUCED_MOTION.get()) player.setDeltaMovement(player.getDeltaMovement().add(impulse));
            impulse = Vec3.ZERO;
        }
    }
    @SubscribeEvent public static void key(InputEvent.Key event) {
        var mc = Minecraft.getInstance();
        if (key == null || mc.screen != null || mc.player == null || !mc.player.isSpectator()
                || event.getAction() != GLFW.GLFW_PRESS || ClientLifeRecords.latest() == null
                || !mc.options.keyInventory.matches(event.getKey(), event.getScanCode())) return;
        records = DeathRecapOverlay.spectatorRecords();
        mc.setScreen(records);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void reserveHud(RenderGuiOverlayEvent.Pre event) {
        if (key == null) return;
        var id = event.getOverlay().id();
        if (id.equals(VanillaGuiOverlay.HOTBAR.id()) || id.equals(VanillaGuiOverlay.ITEM_NAME.id())
                || id.equals(VanillaGuiOverlay.PLAYER_HEALTH.id()) || id.equals(VanillaGuiOverlay.ARMOR_LEVEL.id())
                || id.equals(VanillaGuiOverlay.FOOD_LEVEL.id()) || id.equals(VanillaGuiOverlay.EXPERIENCE_BAR.id())
                || id.equals(VanillaGuiOverlay.AIR_LEVEL.id())) event.setCanceled(true);
    }
    @SubscribeEvent public static void render(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (key == null || mc.player == null || !mc.player.isSpectator() || mc.options.hideGui || mc.screen != null) return;
        var g = event.getGuiGraphics();
        int mid = event.getWindow().getGuiScaledWidth() / 2, width = Math.min(360, mid * 2 - 24);
        String summary = DeathRecapOverlay.summary(ClientLifeRecords.latest());
        g.fill(mid - width / 2 - 4, 5, mid + width / 2 + 4, summary.isEmpty() ? 22 : 35, 0xB0101C18);
        g.drawCenteredString(mc.font, mc.font.plainSubstrByWidth(cause == null ? "Spectating" : cause, width), mid, 10, 0xFFF4E6C7);
        if (!summary.isEmpty()) g.drawCenteredString(mc.font, mc.font.plainSubstrByWidth(summary + "   ["
                + mc.options.keyInventory.getTranslatedKeyMessage().getString() + "] Details", width), mid, 22, 0xFFC4B99E);
        String normal = "[" + key + "] Respawn at your spawn with retained gear";
        String change = "[Shift + " + key + "] Scout from home (cannot cancel)\nYour gear goes straight into a public cache at home.";
        var main = mc.font.split(Component.literal(normal), width);
        var warning = mc.font.split(Component.literal(!notice.isEmpty() ? notice : relocate ? change : ""), width);
        int bottom = event.getWindow().getGuiScaledHeight() - 7;
        int y = bottom - 11 * (main.size() + warning.size()) - 6;
        g.fill(mid - width / 2 - 4, y - 5, mid + width / 2 + 4, bottom, 0xD0101C18);
        for (var line : main) { g.drawCenteredString(mc.font, line, mid, y, 0xFFA8CEB2); y += 11; }
        y += 3;
        for (var line : warning) { g.drawCenteredString(mc.font, line, mid, y, 0xFFFFCC81); y += 11; }
    }
}
