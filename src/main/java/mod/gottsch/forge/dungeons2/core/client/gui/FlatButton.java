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

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * A button of one colour, which says how much it matters.
 *
 * @author Mark Gottschling on 01/02/2027
 */
final class FlatButton extends Button {

    /**
     * @author Mark Gottschling on 01/02/2027
     */
    enum Kind {
        PLAIN(Look.FRAME, Look.IDLE, Look.TEXT),
        /** What the screen was opened for. */
        PRIMARY(Look.ACCENT, Look.ACCENT_LIT, Look.ON_ACCENT),
        /** One of several pages. The one that is open cannot be pressed. */
        TAB(0, Look.CARD_HOVER, Look.DIM);

        private final int background;
        private final int hover;
        private final int rgb;

        Kind(int background, int hover, int rgb) {
            this.background = background;
            this.hover = hover;
            this.rgb = rgb;
        }
    }

    private static final int DISABLED = 0xFF22272F;
    private static final int DISABLED_TEXT = 0x6B7480;

    private final Kind kind;

    FlatButton(int x, int y, int width, int height, Kind kind, Component name, OnPress onPress) {
        super(x, y, width, height, name, onPress, DEFAULT_NARRATION);
        this.kind = kind;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean isLit = active && isHoveredOrFocused();
        int rgb = kind.rgb;
        if (kind == Kind.TAB) {
            if (isLit) {
                Look.box(graphics, getX(), getY(), width, height, kind.hover);
            }
            rgb = active && !isLit ? Look.DIM : Look.TEXT;
            graphics.fill(getX(), getY() + height - 1, getX() + width, getY() + height,
                    active ? Look.FRAME : Look.ACCENT);
        } else {
            Look.box(graphics, getX(), getY(), width, height,
                    !active ? DISABLED : isLit ? kind.hover : kind.background);
            rgb = active ? rgb : DISABLED_TEXT;
        }
        Font font = Minecraft.getInstance().font;
        int textWidth = font.width(getMessage());
        graphics.drawString(font, getMessage(), getX() + (width - textWidth + 1) / 2, getY() + (height - 7) / 2,
                rgb, false);
    }
}
