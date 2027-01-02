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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * One of a few settings that lie side by side. The one that is chosen has a colour.
 *
 * @author Mark Gottschling on 01/02/2027
 */
final class Choice extends Button {

    private static final int PADDING = 5;

    private final String value;
    private final Supplier<String> chosen;
    /** The ones that are round. */
    private final int corners;

    private Choice(Font font, String value, Component name, Supplier<String> chosen, Consumer<String> onChoose,
                   int corners) {
        super(0, 0, font.width(name) + 2 * PADDING, Look.CONTROL, name, button -> onChoose.accept(value),
                DEFAULT_NARRATION);
        this.value = value;
        this.chosen = chosen;
        this.corners = corners;
    }

    /** A button for each of {@code values}, to be laid out with no room between them. */
    static List<Choice> row(Font font, List<String> values, Function<String, Component> name,
                            Supplier<String> chosen, Consumer<String> onChoose) {
        List<Choice> row = new ArrayList<>();
        for (int i = 0; i < values.size(); i++) {
            row.add(new Choice(font, values.get(i), name.apply(values.get(i)), chosen, onChoose,
                    (i == 0 ? Look.TOP_LEFT | Look.BOTTOM_LEFT : 0)
                            | (i == values.size() - 1 ? Look.TOP_RIGHT | Look.BOTTOM_RIGHT : 0)));
        }
        return row;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean isChosen = value.equals(chosen.get());
        boolean isLit = isHoveredOrFocused();
        // "Default" is no setting, so choosing it is shown quietly.
        int background = value.isEmpty() ? Look.IDLE : Look.ACCENT;
        int rgb = value.isEmpty() ? Look.TEXT : Look.ON_ACCENT;
        Look.box(graphics, getX(), getY(), width, height, Look.BAR, 2, corners);
        if (isChosen || isLit) {
            Look.box(graphics, getX() + 1, getY() + 1, width - 2, height - 2, isChosen ? background : Look.CARD_HOVER);
        }
        graphics.drawString(Minecraft.getInstance().font, getMessage(), getX() + PADDING, getY() + 3,
                isChosen ? rgb : isLit ? Look.TEXT : Look.DIM, false);
    }
}
