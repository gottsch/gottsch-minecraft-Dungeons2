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

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A panel over the world, with a coloured title bar. The world stays as bright as it is, so the room
 * being built can be seen beside it, and the panel can be dragged out of the way by its title bar. A
 * double click puts it back.
 *
 * @author Mark Gottschling on 01/02/2027
 */
abstract class PanelScreen extends Screen {

    /** Left free between the panel and the edge of the window. */
    private static final int EDGE = 4;
    /** In a lower window than this the title is small, to leave room for the rest. */
    private static final int ROOMY = 270;
    private static final int GRIP_COLUMNS = 4;
    private static final int GRIP_STEP = 3;
    private static final int DOUBLE_CLICK = 300;

    /** How far from the middle the player has put the panel, until the game is closed. */
    private static int movedX;
    private static int movedY;

    protected int left;
    protected int top;
    protected int panelWidth;
    protected int panelHeight;
    private boolean isHeld;
    private double heldX;
    private double heldY;
    private long lastClick;

    protected PanelScreen(Component title) {
        super(title);
    }

    /** The smaller text in the title bar. */
    protected abstract Component subtitle();

    private boolean isRoomy() {
        return height >= ROOMY;
    }

    protected final int headingHeight() {
        return isRoomy() ? 34 : 25;
    }

    protected final int availableHeight() {
        return height - 2 * EDGE;
    }

    /** Where the panel goes. To be called before anything is placed on it. */
    protected final void place(int wantedWidth, int wantedHeight) {
        panelWidth = Math.min(wantedWidth, width - 2 * EDGE);
        panelHeight = Math.min(wantedHeight, availableHeight());
        left = inside((width - panelWidth) / 2 + movedX, width - panelWidth);
        top = inside((height - panelHeight) / 2 + movedY, height - panelHeight);
    }

    private static int inside(int at, int free) {
        return Math.max(EDGE, Math.min(at, free - EDGE));
    }

    private boolean isOnHeading(double mouseX, double mouseY) {
        return mouseX >= left && mouseX < left + panelWidth && mouseY >= top && mouseY < top + headingHeight();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || !isOnHeading(mouseX, mouseY)) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        long now = Util.getMillis();
        if (now - lastClick < DOUBLE_CLICK) {
            movedX = 0;
            movedY = 0;
            rebuildWidgets();
        }
        lastClick = now;
        isHeld = true;
        heldX = mouseX - left;
        heldY = mouseY - top;
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!isHeld) {
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }
        movedX = inside((int) Math.round(mouseX - heldX), width - panelWidth) - (width - panelWidth) / 2;
        movedY = inside((int) Math.round(mouseY - heldY), height - panelHeight) - (height - panelHeight) / 2;
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (isHeld && button == 0) {
            isHeld = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    protected final void renderPanel(GuiGraphics graphics, int mouseX, int mouseY) {
        int heading = headingHeight();
        Look.panel(graphics, left, top, panelWidth, panelHeight);
        Look.heading(graphics, left + 1, top + 1, panelWidth - 2, heading - 1);

        int scale = isRoomy() ? 2 : 1;
        graphics.pose().pushPose();
        graphics.pose().translate(left + Look.MARGIN, top + 5, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, title, 0, 0, Look.WHITE, false);
        graphics.pose().popPose();
        graphics.drawString(font, subtitle(), left + Look.MARGIN, top + heading - 10, Look.SUBTITLE, false);

        // some dots, as on the handle of a drawer
        int x = left + panelWidth - Look.MARGIN - GRIP_COLUMNS * GRIP_STEP;
        int argb = isHeld || isOnHeading(mouseX, mouseY) ? 0xFFFFFFFF : 0x80FFFFFF;
        for (int i = 0; i < GRIP_COLUMNS * 2; i++) {
            int dotX = x + i % GRIP_COLUMNS * GRIP_STEP;
            int dotY = top + 7 + i / GRIP_COLUMNS * GRIP_STEP;
            graphics.fill(dotX, dotY, dotX + 1, dotY + 1, argb);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
