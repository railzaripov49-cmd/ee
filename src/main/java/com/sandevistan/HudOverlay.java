package com.sandevistan;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.Locale;

public final class HudOverlay {
    private HudOverlay() {}

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;

        ClientState.Local l = ClientState.LOCAL;
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        float pulse = 0.5f + 0.5f * MathHelper.sin(mc.player.age * 0.35f);
        float ov = l.overlay;

        // голубая дымка и виньетка по краям
        if (ov > 0.02f) {
            int a = (int) ((18 + 16 * pulse) * ov);
            ctx.fill(0, 0, w, h, (a << 24) | 0x0090FF);
            int step = Math.max(2, w / 90);
            for (int i = 0; i < 10; i++) {
                int inset = i * step;
                int al = (int) ((10 - i) * (5 + 5 * pulse) * ov);
                int col = (al << 24) | 0x00B8FF;
                ctx.fill(inset, inset, w - inset, inset + step, col);
                ctx.fill(inset, h - inset - step, w - inset, h - inset, col);
                ctx.fill(inset, inset + step, inset + step, h - inset - step, col);
                ctx.fill(w - inset - step, inset + step, w - inset, h - inset - step, col);
            }
        }

        // вспышка при включении (белая) и выключении (синяя)
        if (l.flash > 0) {
            float k = l.flash / (float) l.flashMax;
            int a = (int) (170 * k * k);
            ctx.fill(0, 0, w, h, (a << 24) | l.flashRgb);
        }

        drawPanel(ctx, mc, l, h, pulse);
    }

    private static void drawPanel(DrawContext ctx, MinecraftClient mc, ClientState.Local l, int h, float pulse) {
        TextRenderer tr = mc.textRenderer;
        boolean active = l.active;
        boolean ready = l.energy >= SandevistanMod.MAX_ENERGY - 0.1f;

        int main;
        Text status;
        if (active) {
            boolean low = l.energy < 20f;
            main = (low && (mc.player.age / 3) % 2 == 0) ? 0xFFFF2D55 : 0xFF00E5FF;
            float sec = l.energy / SandevistanMod.MAX_ENERGY * (SandevistanMod.DURATION_TICKS / 20f);
            status = Text.translatable("hud.sandevistan.active", String.format(Locale.ROOT, "%.1f", sec));
        } else if (!ready) {
            main = 0xFFFCEE0A;
            status = Text.translatable("hud.sandevistan.recharge", Math.round(l.energy));
        } else {
            main = 0xFF2BB5C9;
            status = Text.translatable("hud.sandevistan.ready");
        }

        int gx = (active && mc.player.age % 29 < 2) ? 2 : 0; // лёгкий глитч
        int pw = 112;
        int ph = 24;
        int px = 8 + gx;
        int py = h - ph - 10;

        ctx.fill(px, py, px + pw, py + ph, 0xA0000A14);
        // угловые скобки
        ctx.fill(px, py, px + 10, py + 1, main);
        ctx.fill(px, py, px + 1, py + 10, main);
        ctx.fill(px + pw - 10, py + ph - 1, px + pw, py + ph, main);
        ctx.fill(px + pw - 1, py + ph - 10, px + pw, py + ph, main);

        ctx.drawText(tr, Text.translatable("hud.sandevistan.title"), px + 4, py + 3, main, false);
        ctx.drawText(tr, status, px + pw - 4 - tr.getWidth(status), py + 3, main, false);

        int filled = (int) Math.ceil(l.energy / 5f);
        for (int i = 0; i < 20; i++) {
            int bx = px + 6 + i * 5;
            int col = i < filled ? main : 0x55203040;
            ctx.fill(bx, py + 14, bx + 4, py + 19, col);
        }
    }
}
