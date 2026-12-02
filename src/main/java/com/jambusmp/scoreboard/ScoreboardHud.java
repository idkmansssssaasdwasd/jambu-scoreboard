package com.jambusmp.scoreboard;

import com.jambusmp.scoreboard.mixin.ClientAdvancementManagerAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.stat.StatHandler;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;

public class ScoreboardHud {
    // ---- Tweak these ----
    private static final float SCALE = 0.8f;          // compact but readable (1080p). Use 1.0f for bigger.
    private static final int DRAGON_FRUIT = 0xFFE91E8C; // hot magenta-pink like dragon fruit skin
    private static final int BG = 0x99000000;
    private static final int ROW_H = 18;
    private static final int PAD = 6;

    public static void render(DrawContext ctx, RenderTickCounter counter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!JambuScoreboardClient.enabled || mc.player == null
                || mc.options.hudHidden) return;

        TextRenderer tr = mc.textRenderer;
        StatHandler stats = mc.player.getStatHandler();

        int kills = stats.getStat(Stats.CUSTOM, Stats.PLAYER_KILLS);
        int deaths = stats.getStat(Stats.CUSTOM, Stats.DEATHS);
        int playTicks = stats.getStat(Stats.CUSTOM, Stats.PLAY_TIME);

        // Achievements = completed advancements that have a display and aren't tab roots (recipes excluded)
        int goals = 0;
        var progresses = ((ClientAdvancementManagerAccessor) mc.player.networkHandler.getAdvancementHandler())
                .jambu$getProgresses();
        for (var e : progresses.entrySet()) {
            var adv = e.getKey().value();
            if (e.getValue().isDone() && adv.display().isPresent() && adv.parent().isPresent()) goals++;
        }

        int ping = 0;
        PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        if (entry != null) ping = entry.getLatency();

        Object[][] rows = {
            { new ItemStack(Items.NETHER_STAR),     "Goals",  String.valueOf(goals),  0xFFAA55FF },
            { new ItemStack(Items.IRON_SWORD),      "Kills",  String.valueOf(kills),  0xFFFF5555 },
            { new ItemStack(Items.SKELETON_SKULL),  "Deaths", String.valueOf(deaths), 0xFFFFAA00 },
            { new ItemStack(Items.CLOCK),           "Time",   formatTime(playTicks),  0xFFFFFF55 },
        };

        Text title = Text.literal("Jambu SMP").styled(s -> s.withBold(true).withColor(DRAGON_FRUIT & 0xFFFFFF));
        String pingValue = ping + "ms";

        int w = tr.getWidth(title);
        for (Object[] r : rows) w = Math.max(w, 22 + tr.getWidth(r[1] + ": " + r[2]));
        w = Math.max(w, tr.getWidth("Ping: " + pingValue));
        w += PAD * 2;
        int h = PAD + 11 + 5 + rows.length * ROW_H + 4 + 10 + PAD;

        int screenW = ctx.getScaledWindowWidth();
        int screenH = ctx.getScaledWindowHeight();
        int x = (int) (screenW / SCALE) - w - (int) (6 / SCALE);
        int y = (int) (screenH / SCALE / 2f) - h / 2;

        var m = ctx.getMatrices();
        m.pushMatrix();
        m.scale(SCALE, SCALE);

        ctx.fill(x, y, x + w, y + h, BG);
        ctx.fill(x, y, x + w, y + 1, DRAGON_FRUIT);            // top accent
        ctx.fill(x, y + h - 1, x + w, y + h, DRAGON_FRUIT);    // bottom accent

        ctx.drawCenteredTextWithShadow(tr, title, x + w / 2, y + PAD, 0xFFFFFFFF);

        int ry = y + PAD + 11 + 5;
        for (Object[] r : rows) {
            ctx.drawItem((ItemStack) r[0], x + PAD, ry);
            int ty = ry + 5;
            String label = r[1] + ": ";
            ctx.drawTextWithShadow(tr, label, x + PAD + 20, ty, 0xFFFFFFFF);
            ctx.drawTextWithShadow(tr, (String) r[2], x + PAD + 20 + tr.getWidth(label), ty, (int) r[3]);
            ry += ROW_H;
        }

        ry += 4;
        ctx.drawTextWithShadow(tr, "Ping: ", x + PAD, ry, 0xFFAAAAAA);
        ctx.drawTextWithShadow(tr, pingValue, x + PAD + tr.getWidth("Ping: "), ry, 0xFF55AAFF);

        m.popMatrix();
    }

    private static String formatTime(int ticks) {
        long sec = ticks / 20L;
        long d = sec / 86400, hr = (sec % 86400) / 3600, min = (sec % 3600) / 60;
        return d > 0 ? d + "d " + hr + "h" : hr + "h " + min + "m";
    }
}
