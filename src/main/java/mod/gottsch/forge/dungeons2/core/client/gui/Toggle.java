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

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.CommonComponents;

import java.util.function.Consumer;

/**
 * A switch that is either on or off.
 *
 * @author Mark Gottschling on 01/02/2027
 */
final class Toggle extends Button {

    static final int WIDTH = 24;
    static final int HEIGHT = 12;

    private boolean isOn;

    Toggle(boolean isOn, Consumer<Boolean> change) {
        super(0, 0, WIDTH, HEIGHT, CommonComponents.optionStatus(isOn), button -> {
            Toggle toggle = (Toggle) button;
            toggle.isOn = !toggle.isOn;
            toggle.setMessage(CommonComponents.optionStatus(toggle.isOn));
            change.accept(toggle.isOn);
        }, DEFAULT_NARRATION);
        this.isOn = isOn;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean isLit = isHoveredOrFocused();
        int track = isOn ? isLit ? Look.ACCENT_LIT : Look.ACCENT : isLit ? 0xFF5B6675 : Look.IDLE;
        Look.pill(graphics, getX(), getY(), WIDTH, HEIGHT, track);
        Look.box(graphics, getX() + (isOn ? WIDTH - HEIGHT + 2 : 2), getY() + 2, HEIGHT - 4, HEIGHT - 4,
                isOn ? Look.ON_ACCENT : 0xFF000000 | Look.TEXT);
    }
}
