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
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Picks one id from a long list, narrowed by typing part of it. One click picks and returns to the
 * screen it came from.
 *
 * @author Mark Gottschling on 01/02/2027
 */
final class PickListScreen extends PanelScreen {

    private static final int WIDTH = 270;
    private static final int HEIGHT = 260;
    private static final int ROW = 15;

    private final Screen parent;
    private final List<String> ids;
    private final String current;
    private final Consumer<String> onPick;
    private TextBox search;
    private CardList<Row> list;

    PickListScreen(Screen parent, Component title, Collection<String> ids, String current, Consumer<String> onPick) {
        super(title);
        this.parent = parent;
        this.ids = List.copyOf(ids);
        this.current = current;
        this.onPick = onPick;
    }

    @Override
    protected Component subtitle() {
        return Component.translatable("gui.dungeons2.marker.found", list == null ? 0 : list.children().size());
    }

    @Override
    protected void init() {
        String typed = search == null ? "" : search.getValue();
        double scroll = list == null ? -1 : list.getScrollAmount();
        place(WIDTH, HEIGHT);
        int x = left + Look.MARGIN;
        int inner = panelWidth - 2 * Look.MARGIN;
        int y = top + headingHeight() + 4;

        search = new TextBox(font, inner, 16, Component.translatable("gui.dungeons2.marker.search"));
        search.setPosition(x, y);
        search.setHint(Component.translatable("gui.dungeons2.marker.search").withStyle(style -> style.withColor(Look.FAINT)));
        search.setValue(typed);
        search.setResponder(text -> list.show(rows(text)));
        addRenderableWidget(search);

        int footer = top + panelHeight - Look.MARGIN - Look.CONTROL;
        y += 18;
        list = addWidget(new CardList<>(minecraft, x, y, inner, footer - 4 - y, ROW, rows(typed)));
        if (scroll >= 0) {
            list.setScrollAmount(scroll);
        } else {
            list.children().stream().filter(row -> row.id.equals(current)).findFirst().ifPresent(list::showRow);
        }
        addRenderableWidget(new FlatButton(x + inner - 60, footer, 60, Look.CONTROL, FlatButton.Kind.PLAIN,
                CommonComponents.GUI_BACK, button -> onClose()));
        setInitialFocus(search);
    }

    private List<Row> rows(String typed) {
        String wanted = typed.trim().toLowerCase(Locale.ROOT);
        return ids.stream().filter(id -> id.contains(wanted)).map(Row::new).toList();
    }

    @Override
    public void tick() {
        search.tick();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderPanel(graphics, mouseX, mouseY);
        list.render(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    private final class Row extends ContainerObjectSelectionList.Entry<Row> {

        private final String id;
        private final IdButton button;

        private Row(String id) {
            this.id = id;
            this.button = new IdButton(id);
        }

        @Override
        public void render(GuiGraphics graphics, int index, int rowTop, int rowLeft, int rowWidth, int rowHeight,
                           int mouseX, int mouseY, boolean hovered, float partialTick) {
            button.setPosition(rowLeft, rowTop);
            button.setWidth(rowWidth);
            boolean isOver = list.isMouseOver(mouseX, mouseY);
            button.render(graphics, isOver ? mouseX : -1, isOver ? mouseY : -1, partialTick);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(button);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(button);
        }
    }

    private final class IdButton extends Button {

        private IdButton(String id) {
            super(0, 0, 0, ROW - 1, Component.literal(id), button -> {
                onPick.accept(id);
                onClose();
            }, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            String id = getMessage().getString();
            boolean isCurrent = id.equals(current);
            Look.box(graphics, getX(), getY(), width, height, isCurrent ? Look.CARD_CHOSEN
                    : isHoveredOrFocused() ? Look.CARD_HOVER : Look.CARD);
            if (isCurrent) {
                graphics.fill(getX(), getY() + 2, getX() + 2, getY() + height - 2, Look.ACCENT);
            }
            graphics.drawString(font, font.plainSubstrByWidth(id, width - 12), getX() + 6, getY() + 3, Look.TEXT, false);
        }
    }
}
