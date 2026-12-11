package com.jjk;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public final class JjkHud {
    private JjkHud() {}

    private static final int W = 156;
    private static final int ROW_H = 30;
    private static final int ICON = 24;

    private static int withAlpha(int argb, int alpha) {
        return (alpha << 24) | (argb & 0xFFFFFF);
    }

    private static int mul(int argb, float k) {
        int r = Math.min(255, (int) (((argb >> 16) & 0xFF) * k));
        int g = Math.min(255, (int) (((argb >> 8) & 0xFF) * k));
        int b = Math.min(255, (int) ((argb & 0xFF) * k));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** Рамка 1 px. */
    private static void frame(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
        ctx.fill(x1, y1, x2, y1 + 1, color);
        ctx.fill(x1, y2 - 1, x2, y2, color);
        ctx.fill(x1, y1, x1 + 1, y2, color);
        ctx.fill(x2 - 1, y1, x2, y2, color);
    }

    public static void render(DrawContext ctx, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        TextRenderer tr = mc.textRenderer;

        // Вспышка экрана
        if (ClientState.flashTicks > 0) {
            int baseA = (ClientState.flashColor >>> 24) & 0xFF;
            int a = (int) (baseA * (ClientState.flashTicks / (float) Math.max(1, ClientState.flashMax)));
            ctx.fill(0, 0, sw, sh, withAlpha(ClientState.flashColor, Math.max(0, Math.min(255, a))));
        }

        Technique t = ClientState.technique;
        if (t == null) return;
        int col = t.color;
        int rows = t.abilities.length;

        int x = sw - W - 8;
        int totalH = 34 + 16 + rows * ROW_H;
        int y = sh / 2 - totalH / 2;

        // ----- Заголовок -----
        ctx.fill(x, y, x + W, y + 32, 0xD0090B12);
        ctx.fillGradient(x, y, x + W, y + 32, withAlpha(col, 0x38), 0x00000000);
        ctx.fill(x, y, x + 3, y + 32, col);
        ctx.fill(x, y, x + W, y + 1, mul(col, 0.8f));
        String[] parts = t.title.split(" — ");
        ctx.drawTextWithShadow(tr, Text.literal(parts[0]).formatted(Formatting.BOLD), x + 8, y + 5, col);
        if (parts.length > 1) {
            ctx.drawTextWithShadow(tr, tr.trimToWidth(parts[1], W - 12), x + 8, y + 18, 0xFFA8ACBA);
        }
        if (ClientState.sixEyes) {
            String tag = "ШЕСТЬ ГЛАЗ";
            ctx.drawTextWithShadow(tr, tag, x + W - 4 - tr.getWidth(tag), y + 5, 0xFF7FE8FF);
        }

        // ----- Шкала проклятой энергии -----
        int by = y + 35;
        float frac = Math.max(0f, Math.min(1f, ClientState.energy / Jjk.MAX_ENERGY));
        ctx.fill(x, by, x + W, by + 13, 0xE0050609);
        frame(ctx, x, by, x + W, by + 13, mul(col, 0.55f));
        int fw = (int) ((W - 4) * frac);
        ctx.fillGradient(x + 2, by + 2, x + 2 + fw, by + 11, mul(col, 1.25f), mul(col, 0.55f));
        ctx.fill(x + 2, by + 2, x + 2 + fw, by + 3, 0x60FFFFFF);
        for (int s = 1; s < 10; s++) {
            ctx.fill(x + 2 + (W - 4) * s / 10, by + 2, x + 3 + (W - 4) * s / 10, by + 11, 0x50000000);
        }
        ctx.drawCenteredTextWithShadow(tr, (int) ClientState.energy + " / " + (int) Jjk.MAX_ENERGY + " ПЭ",
            x + W / 2, by + 3, 0xFFFFFFFF);

        // ----- Способности -----
        for (int i = 0; i < rows; i++) {
            Ability a = t.abilities[i];
            int ry = by + 17 + i * ROW_H;
            int cd = i < ClientState.cooldowns.length ? ClientState.cooldowns[i] : 0;
            float cost = a.cost * ClientState.costMult;
            boolean noEnergy = ClientState.energy < cost;
            boolean active = a == Ability.INFINITY && ClientState.infinity;

            ctx.fill(x, ry, x + W, ry + ROW_H - 3, 0xB00A0C14);
            ctx.fill(x, ry, x + 2, ry + ROW_H - 3, cd > 0 ? 0xFF555A66 : mul(col, 0.9f));
            if (active) {
                frame(ctx, x, ry, x + W, ry + ROW_H - 3, 0xFF7FE8FF);
                ctx.fill(x + 1, ry + 1, x + W - 1, ry + ROW_H - 4, 0x2840C8FF);
            }

            // Иконка
            int ix = x + 5, iy = ry + 1;
            RenderSystem.enableBlend();
            Identifier icon = new Identifier(Jjk.ID, "textures/gui/ability/" + a.iconName() + ".png");
            ctx.drawTexture(icon, ix, iy, 0, 0, ICON, ICON, ICON, ICON);
            frame(ctx, ix - 1, iy - 1, ix + ICON + 1, iy + ICON + 1, cd > 0 ? 0xFF3A3E48 : mul(col, 0.7f));
            if (cd > 0) {
                int ch = (int) (ICON * Math.min(1f, cd / (float) Math.max(1, a.cooldown)));
                ctx.fill(ix, iy, ix + ICON, iy + ch, 0xC0000000);
                String sec = String.valueOf((int) Math.ceil(cd / 20.0));
                ctx.drawCenteredTextWithShadow(tr, sec, ix + ICON / 2, iy + 8, 0xFFFFFFFF);
            } else if (noEnergy) {
                ctx.fill(ix, iy, ix + ICON, iy + ICON, 0x90300000);
            }

            // Название и подпись
            int nameColor = cd > 0 ? 0xFF8A8F9C : (noEnergy ? 0xFFFF8080 : 0xFFFFFFFF);
            ctx.drawTextWithShadow(tr, tr.trimToWidth(a.title, W - 40), x + 34, ry + 4, nameColor);

            String key = JjkClient.KEYS[i].getBoundKeyLocalizedText().getString();
            int kx = x + 34;
            ctx.fill(kx, ry + 15, kx + 12, ry + 25, 0xFF24262E);
            frame(ctx, kx, ry + 15, kx + 12, ry + 25, 0xFF4A4E5A);
            ctx.drawCenteredTextWithShadow(tr, key, kx + 6, ry + 16, 0xFFFFE066);
            String costText = (int) Math.ceil(cost) + " ПЭ";
            ctx.drawTextWithShadow(tr, costText, kx + 17, ry + 16, noEnergy ? 0xFFFF7070 : 0xFF6FC8FF);
            if (active) {
                String on = "ВКЛ";
                ctx.drawTextWithShadow(tr, on, x + W - 6 - tr.getWidth(on), ry + 16, 0xFF7FE8FF);
            }
        }
    }
}
