/*
 * This file is part of  Dungeons2.
 * Copyright (c) 2023 Mark Gottschling (gottsch)
 *
 * Dungeons2 is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Dungeons2 is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Dungeons2.  If not, see <http://www.gnu.org/licenses/lgpl>.
 */
package mod.gottsch.forge.dungeons2.core.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * What the mod's screens have in common: sizes, colours, and the shapes they are drawn from. The look
 * is Claim My Land's, in this mod's own colours.
 *
 * @author Mark Gottschling on 01/02/2027
 */
final class Look {

    static final int MARGIN = 6;
    static final int GAP = 2;
    /** The height of a button, and of a box to write in. */
    static final int CONTROL = 14;
    static final int LINE = 9;

    static final int WINDOW = 0xFF14171C;
    static final int BAR = 0xFF0E1014;
    static final int CARD = 0xFF1F242C;
    static final int CARD_HOVER = 0xFF29303A;
    static final int CARD_CHOSEN = 0xFF303845;
    static final int FRAME = 0xFF353D49;
    static final int IDLE = 0xFF48525F;

    /** The title bar, under the obsidian. Dark enough for white text. */
    static final int HEADING = 0xFF6B3FB0;
    /** How much of the obsidian shows on the title bar, from 0 to 1. */
    private static final float HEADING_TEXTURE = 0.55F;
    private static final ResourceLocation OBSIDIAN = new ResourceLocation("textures/block/obsidian.png");
    private static final int TEXTURE_SIZE = 16;
    static final int ACCENT = 0xFFA678F0;
    static final int ACCENT_LIT = 0xFFC9A9FF;
    /** On the accent colour. */
    static final int ON_ACCENT = 0xFF1B0F30;

    static final int WHITE = 0xFFFFFF;
    static final int SUBTITLE = 0xD5C3F2;
    static final int TEXT = 0xECEFF3;
    static final int DIM = 0x9AA4B1;
    static final int FAINT = 0x5F6875;
    static final int WARNING = 0xFAC775;
    static final int BAD = 0xFF8A76;

    /** The corners of a box, to be added up. */
    static final int TOP_LEFT = 1;
    static final int TOP_RIGHT = 2;
    static final int BOTTOM_LEFT = 4;
    static final int BOTTOM_RIGHT = 8;
    static final int ALL_CORNERS = TOP_LEFT | TOP_RIGHT | BOTTOM_LEFT | BOTTOM_RIGHT;

    /** For each radius, how much is missing from the rows at a corner, starting with the outermost. */
    private static final int[][] CUTS = {{}, {1}, {2, 1}, {3, 1, 1}, {4, 2, 1, 1}};
    private static final int PANEL_RADIUS = 4;
    /** Of what fills a panel up to its frame. */
    static final int INNER_RADIUS = PANEL_RADIUS - 1;

    private Look() {
    }

    /** A rectangle with round corners, which are smaller if it is small itself. */
    static void box(GuiGraphics graphics, int x, int y, int width, int height, int argb) {
        int size = Math.min(width, height);
        box(graphics, x, y, width, height, argb, size >= 8 ? 2 : size >= 4 ? 1 : 0, ALL_CORNERS);
    }

    /** @param corners which ones are round */
    static void box(GuiGraphics graphics, int x, int y, int width, int height, int argb, int radius, int corners) {
        int[] cuts = CUTS[radius];
        for (int i = 0; i < cuts.length; i++) {
            graphics.fill(x + cut(cuts[i], corners, TOP_LEFT), y + i,
                    x + width - cut(cuts[i], corners, TOP_RIGHT), y + i + 1, argb);
            graphics.fill(x + cut(cuts[i], corners, BOTTOM_LEFT), y + height - i - 1,
                    x + width - cut(cuts[i], corners, BOTTOM_RIGHT), y + height - i, argb);
        }
        graphics.fill(x, y + cuts.length, x + width, y + height - cuts.length, argb);
    }

    private static int cut(int cut, int corners, int corner) {
        return (corners & corner) != 0 ? cut : 0;
    }

    /** The background of a screen, with a frame around it. */
    static void panel(GuiGraphics graphics, int x, int y, int width, int height) {
        box(graphics, x, y, width, height, FRAME, PANEL_RADIUS, ALL_CORNERS);
        box(graphics, x + 1, y + 1, width - 2, height - 2, WINDOW, INNER_RADIUS, ALL_CORNERS);
    }

    /** The title bar of a panel: obsidian, lit from behind in purple. */
    static void heading(GuiGraphics graphics, int x, int y, int width, int height) {
        box(graphics, x, y, width, height, HEADING, INNER_RADIUS, TOP_LEFT | TOP_RIGHT);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, HEADING_TEXTURE);
        int[] cuts = CUTS[INNER_RADIUS];
        for (int i = 0; i < cuts.length; i++) {
            obsidian(graphics, x, y, cuts[i], i, width - 2 * cuts[i], 1);
        }
        obsidian(graphics, x, y, 0, cuts.length, width, height - cuts.length);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        graphics.fill(x, y + height - 1, x + width, y + height, ACCENT);
    }

    /** A part of the title bar at {@code x, y}. The texture repeats, and lines up from part to part. */
    private static void obsidian(GuiGraphics graphics, int x, int y, int u, int v, int width, int height) {
        graphics.blit(OBSIDIAN, x + u, y + v, u, v, width, height, TEXTURE_SIZE, TEXTURE_SIZE);
    }

    /** As round as a box can be. */
    static void pill(GuiGraphics graphics, int x, int y, int width, int height, int argb) {
        box(graphics, x, y, width, height, argb, PANEL_RADIUS, ALL_CORNERS);
    }
}
