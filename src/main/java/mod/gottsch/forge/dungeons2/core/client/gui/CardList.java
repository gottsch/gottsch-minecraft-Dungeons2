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
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;

import java.util.List;

/**
 * Rows that can be scrolled, on a panel that is drawn already.
 *
 * @author Mark Gottschling on 01/02/2027
 */
final class CardList<E extends ContainerObjectSelectionList.Entry<E>> extends ContainerObjectSelectionList<E> {

    private static final int SCROLLBAR = 6;
    private static final int BAR_WIDTH = 4;
    /** The game leaves this much free above the first row. */
    private static final int ABOVE = 4;

    CardList(Minecraft minecraft, int x, int y, int width, int height, int rowHeight, List<E> rows) {
        super(minecraft, width, height, y, y + height, rowHeight);
        setLeftPos(x);
        setRenderBackground(false);
        setRenderTopAndBottom(false);
        replaceEntries(rows);
    }

    /** What a list needs to show {@code rows} rows without scrolling. */
    static int heightFor(int rows, int rowHeight) {
        return rows * rowHeight + ABOVE;
    }

    void show(List<E> rows) {
        replaceEntries(rows);
        setScrollAmount(0);
    }

    void showRow(E row) {
        centerScrollOn(row);
    }

    @Override
    public int getRowWidth() {
        return getMaxScroll() > 0 ? width - SCROLLBAR - 2 : width;
    }

    @Override
    public int getRowLeft() {
        return x0;
    }

    @Override
    protected int getScrollbarPosition() {
        return x1 - SCROLLBAR;
    }

    /** Draws its own bar over that of the game. */
    @Override
    protected void renderDecorations(GuiGraphics graphics, int mouseX, int mouseY) {
        if (getMaxScroll() > 0) {
            int x = getScrollbarPosition();
            int room = y1 - y0;
            graphics.fill(x, y0, x + SCROLLBAR, y1, Look.WINDOW);
            int length = Math.min(room, Math.max(24, room * room / getMaxPosition()));
            int y = y0 + (int) Math.round(getScrollAmount() * (room - length) / getMaxScroll());
            Look.box(graphics, x + SCROLLBAR - BAR_WIDTH, y, BAR_WIDTH, length, Look.IDLE);
        }
    }
}
