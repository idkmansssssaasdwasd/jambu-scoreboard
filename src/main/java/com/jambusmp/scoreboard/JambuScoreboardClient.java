package com.jambusmp.scoreboard;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.packet.c2s.play.ClientStatusC2SPacket;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class JambuScoreboardClient implements ClientModInitializer {
    public static boolean enabled = true;
    private static final Path CFG = FabricLoader.getInstance().getConfigDir().resolve("jambu_scoreboard.txt");
    private int tick = 0;

    @Override
    public void onInitializeClient() {
        try { if (Files.exists(CFG)) enabled = Boolean.parseBoolean(Files.readString(CFG).trim()); } catch (Exception ignored) {}

        // /jambuboard  -> toggle | /jambuboard on | /jambuboard off
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) ->
            dispatcher.register(literal("jambuboard")
                .executes(c -> set(c.getSource(), !enabled))
                .then(literal("on").executes(c -> set(c.getSource(), true)))
                .then(literal("off").executes(c -> set(c.getSource(), false)))));

        // Ask the server for fresh stats every 10 seconds (kills, deaths, playtime)
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || mc.getNetworkHandler() == null) { tick = 0; return; }
            if (tick++ % 200 == 0)
                mc.getNetworkHandler().sendPacket(new ClientStatusC2SPacket(ClientStatusC2SPacket.Mode.REQUEST_STATS));
        });

        HudElementRegistry.addLast(Identifier.of("jambu_scoreboard", "hud"), ScoreboardHud::render);
    }

    private static int set(FabricClientCommandSource src, boolean on) {
        enabled = on;
        try { Files.writeString(CFG, Boolean.toString(on)); } catch (Exception ignored) {}
        src.sendFeedback(Text.literal("Jambu scoreboard: " + (on ? "ON" : "OFF")));
        return 1;
    }
}
