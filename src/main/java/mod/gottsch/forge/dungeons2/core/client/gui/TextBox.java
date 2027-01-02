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

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * A box to write in that looks like the rest of the screen.
 *
 * @author Mark Gottschling on 01/02/2027
 */
final class TextBox extends EditBox {

    private static final int INDENT = 4;

    TextBox(Font font, int width, int height, Component name) {
        super(font, 0, 0, width, height, name);
        setBordered(false);
    }

    @Override
    public int getInnerWidth() {
        return width - 2 * INDENT;
    }

    /** Without the game's frame, its text starts at the very corner. */
    @Override
    public void onClick(double mouseX, double mouseY) {
        super.onClick(mouseX - INDENT, mouseY);
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        Look.box(graphics, x, y, width, height, isFocused() ? Look.ACCENT : isHovered() ? Look.IDLE : Look.FRAME);
        Look.box(graphics, x + 1, y + 1, width - 2, height - 2, Look.BAR, 1, Look.ALL_CORNERS);
        setPosition(x + INDENT, y + (height - 8) / 2);
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        setPosition(x, y);
    }
}
