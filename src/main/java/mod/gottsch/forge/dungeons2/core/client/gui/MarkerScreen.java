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

import mod.gottsch.forge.dungeons2.Dungeons;
import mod.gottsch.forge.dungeons2.core.marker.MarkerChoices;
import mod.gottsch.forge.dungeons2.core.marker.MarkerOption;
import mod.gottsch.forge.dungeons2.core.marker.MarkerType;
import mod.gottsch.forge.dungeons2.core.marker.SpawnerPool;
import mod.gottsch.forge.dungeons2.core.marker.WeightedId;
import mod.gottsch.forge.dungeons2.core.network.DungeonsNetwork;
import mod.gottsch.forge.dungeons2.core.network.OpenMarkerMessage;
import mod.gottsch.forge.dungeons2.core.network.SaveMarkerMessage;
import mod.gottsch.forge.gottschcore.client.gui.CardList;
import mod.gottsch.forge.gottschcore.client.gui.Choice;
import mod.gottsch.forge.gottschcore.client.gui.FlatButton;
import mod.gottsch.forge.gottschcore.client.gui.Look;
import mod.gottsch.forge.gottschcore.client.gui.PanelPlace;
import mod.gottsch.forge.gottschcore.client.gui.PanelScreen;
import mod.gottsch.forge.gottschcore.client.gui.PickListScreen;
import mod.gottsch.forge.gottschcore.client.gui.TextBox;
import mod.gottsch.forge.gottschcore.client.gui.Theme;
import mod.gottsch.forge.gottschcore.client.gui.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Sets up an authoring marker: a card per option, blank where the marker leaves it to the processor
 * list. Used for every marker that has options; {@link MarkerType} says which it has and how they are
 * divided into pages.
 *
 * <p>The values are held as text in {@link #values} rather than in the widgets, because the widgets
 * are rebuilt on a resize, on a change of page and on the way back from the pick list.</p>
 *
 * @author Mark Gottschling on 01/02/2027
 */
public final class MarkerScreen extends PanelScreen {

    private static final Theme THEME = DungeonsTheme.OBSIDIAN;
    /** Shared by all markers, until the game is closed. */
    private static final PanelPlace PLACE = PanelPlace.untilClosed();
    private static final int WIDTH = 290;
    /** From one card to the next. */
    private static final int ROW = 20;
    private static final int CARD = ROW - 2;
    private static final int TAB = 15;
    private static final int PREVIEW = 25;
    private static final int FIELD = 150;
    private static final int NUMBER = 50;
    private static final int STEP = 13;
    private static final int TOOLTIP = 200;

    /** The processor list the preview answers for, kept between the markers of one room. */
    private static String previewList = "dungeons2:classic_weathering";

    private final BlockPos pos;
    private final MarkerType type;
    private final MarkerChoices choices;
    private final Map<String, String> values = new LinkedHashMap<>();
    private int page;
    private CardList<Row> list;
    private FlatButton save;
    private int previewTop;
    /** A row was removed, which cannot be shown while the list is still handling the click. */
    private boolean isStale;
    private boolean showsEnd;
    /** Where the mouse was when the screen opened, until it moves. */
    private int restX = -1;
    private int restY = -1;
    private boolean hasMouseMoved;

    public MarkerScreen(BlockPos pos, MarkerType type, CompoundTag options, MarkerChoices choices) {
        super(Component.translatable("block.dungeons2." + type.id() + "_marker"), THEME, PLACE);
        this.pos = pos;
        this.type = type;
        this.choices = choices;
        type.options().forEach(option -> values.put(option.key(), option.format(options)));
    }

    public static void open(OpenMarkerMessage message) {
        Minecraft.getInstance().setScreen(new MarkerScreen(message.pos(), message.type(), message.options(),
                message.choices()));
    }

    @Override
    protected Component subtitle() {
        long set = values.values().stream().filter(value -> !value.isBlank()).count();
        return Component.translatable("gui.dungeons2.marker.subtitle", pos.toShortString(), set);
    }

    private boolean hasPreview() {
        return type == MarkerType.SPAWNER && !choices.spawnerPools().isEmpty();
    }

    // ------------------------------------------------------------------ building it

    @Override
    protected void init() {
        double scroll = list == null ? 0 : list.getScrollAmount();
        boolean hasTabs = type.pages().size() > 1;
        int above = headingHeight() + 3 + (hasTabs ? TAB + 1 : 0);
        int below = (hasPreview() ? PREVIEW + 3 : 0) + 5 + Look.CONTROL + Look.MARGIN;
        // as high as the longest page needs, so that it does not jump from one page to the next
        int longest = type.pages().stream().mapToInt(MarkerScreen::roomFor).max().orElse(0);
        fit(WIDTH, above + CardList.heightFor(longest, ROW) + below);

        int x = left + Look.MARGIN;
        int inner = panelWidth - 2 * Look.MARGIN;
        if (hasTabs) {
            int tabWidth = inner / type.pages().size();
            for (int i = 0; i < type.pages().size(); i++) {
                int number = i;
                FlatButton tab = addRenderableWidget(new FlatButton(THEME, x + i * tabWidth, top + headingHeight() + 2,
                        i == type.pages().size() - 1 ? inner - i * tabWidth : tabWidth, TAB, FlatButton.Kind.TAB,
                        Component.translatable("gui.dungeons2.marker.page." + type.pages().get(i).id()), button -> {
                            page = number;
                            list = null;
                            rebuildWidgets();
                        }));
                tab.active = i != page;
            }
        }
        int listTop = top + above;
        list = addRenderableWidget(new CardList<>(minecraft, x, listTop, inner, panelHeight - above - below, ROW,
                rows(type.pages().get(page))));
        list.setScrollAmount(showsEnd ? Integer.MAX_VALUE : scroll);
        showsEnd = false;

        int footer = top + panelHeight - Look.MARGIN - Look.CONTROL;
        if (hasPreview()) {
            previewTop = footer - 5 - PREVIEW;
            addRenderableWidget(new FlatButton(THEME, x + inner - 50, previewTop + 5, 45, Look.CONTROL + 1,
                    FlatButton.Kind.PLAIN, Component.translatable("gui.dungeons2.marker.change"),
                    button -> minecraft.setScreen(new PickListScreen(this,
                            Component.translatable("gui.dungeons2.marker.preview_list"), THEME, PLACE,
                            choices.spawnerPools().stream().map(SpawnerPool::list).toList(), pool().list(),
                            name -> previewList = name))));
        }
        int third = (inner - 2 * Look.GAP) / 3;
        addRenderableWidget(new FlatButton(THEME, x, footer, third, Look.CONTROL, FlatButton.Kind.PLAIN,
                Component.translatable("gui.dungeons2.marker.clear"), button -> {
                    values.replaceAll((key, value) -> "");
                    rebuildWidgets();
                }));
        addRenderableWidget(new FlatButton(THEME, x + third + Look.GAP, footer, third, Look.CONTROL, FlatButton.Kind.PLAIN,
                CommonComponents.GUI_CANCEL, button -> onClose()));
        save = addRenderableWidget(new FlatButton(THEME, x + 2 * (third + Look.GAP), footer, inner - 2 * (third + Look.GAP),
                Look.CONTROL, FlatButton.Kind.PRIMARY, Component.translatable("gui.dungeons2.marker.save"),
                button -> save()));
        refresh();
    }

    /** How many rows to leave room for. A weighted list grows, and scrolls when it outgrows this. */
    private static int roomFor(MarkerType.Page page) {
        return page.options().stream().mapToInt(option -> option.isWeighted() ? 5 : 1).sum();
    }

    /** A row for each option, except that a weighted list has one for everything on it. */
    private List<Row> rows(MarkerType.Page page) {
        List<Row> rows = new ArrayList<>();
        for (MarkerOption option : page.options()) {
            if (option.isWeighted()) {
                for (int i = 0; i < WeightedId.read(values.get(option.key())).size(); i++) {
                    rows.add(new WeightedRow(option, i));
                }
                rows.add(new AddRow(option));
            } else {
                rows.add(new OptionRow(option));
            }
        }
        return rows;
    }

    private void set(MarkerOption option, String value) {
        values.put(option.key(), value);
        refresh();
    }

    private void refresh() {
        if (save != null) {
            save.active = type.options().stream().allMatch(option -> option.isValid(values.get(option.key())));
        }
    }

    private CompoundTag stated() {
        CompoundTag tag = new CompoundTag();
        for (MarkerOption option : type.options()) {
            option.parse(values.get(option.key())).ifPresent(value -> tag.put(option.key(), value));
        }
        return tag;
    }

    private void save() {
        DungeonsNetwork.CHANNEL.sendToServer(new SaveMarkerMessage(pos, stated()));
        onClose();
    }

    @Override
    public void tick() {
        if (isStale) {
            isStale = false;
            rebuildWidgets();
        }
        super.tick();
    }

    // ------------------------------------------------------------------ drawing it

    @Override
    protected void drawContent(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (restX < 0) {
            restX = mouseX;
            restY = mouseY;
        }
        hasMouseMoved |= mouseX != restX || mouseY != restY;
        int x = left + Look.MARGIN;
        int inner = panelWidth - 2 * Look.MARGIN;
        if (hasPreview()) {
            renderPreview(graphics, x, inner);
        }
        int line = top + panelHeight - Look.MARGIN - Look.CONTROL - 3;
        graphics.fill(x, line, x + inner, line + 1, Look.FRAME);
    }

    private SpawnerPool pool() {
        return choices.spawnerPools().stream().filter(pool -> pool.list().equals(previewList)).findFirst()
                .orElse(choices.spawnerPools().get(0));
    }

    /** What the marker will release, which a forgotten role or a misspelled set would change unnoticed. */
    private void renderPreview(GuiGraphics graphics, int x, int inner) {
        SpawnerPool.Answer answer = pool().resolve(stated());
        boolean isFine = answer.unansweredRole() == null
                && choices.list(MarkerChoices.MOB_SETS).contains(answer.mobSet());
        Look.box(graphics, x, previewTop, inner, PREVIEW, Look.CARD);
        graphics.fill(x, previewTop + 2, x + 2, previewTop + PREVIEW - 2,
                isFine ? THEME.accent() : 0xFF000000 | Look.BAD);
        String list = brief(pool().list());
        int room = inner - 62;
        drawCut(graphics, Component.translatable("gui.dungeons2.marker.releases", brief(answer.mobSet())), x + 6,
                previewTop + 4, room, isFine ? Look.TEXT : Look.WARNING);
        drawCut(graphics, answer.unansweredRole() == null
                ? Component.translatable("gui.dungeons2.marker.releases_in", list)
                : Component.translatable("gui.dungeons2.marker.no_role", answer.unansweredRole(), list),
                x + 6, previewTop + 14, room, isFine ? Look.DIM : Look.WARNING);
    }

    /** An id of this mod without its namespace. */
    private static String brief(String id) {
        String own = Dungeons.MOD_ID + ":";
        return id.startsWith(own) ? id.substring(own.length()) : id;
    }

    private void drawCut(GuiGraphics graphics, Component text, int x, int y, int room, int rgb) {
        graphics.drawString(font, Look.fit(font, text, room), x, y, rgb, false);
    }

    /**
     * A card: what it is about on the left, and what sets it on the right.
     *
     * @author Mark Gottschling on 01/02/2027
     */
    private abstract class Row extends ContainerObjectSelectionList.Entry<Row> {

        protected final MarkerOption option;
        protected final List<AbstractWidget> widgets = new ArrayList<>();
        /** Between the widgets. */
        protected int gap = 1;

        private Row(MarkerOption option) {
            this.option = option;
        }

        protected abstract Component label();

        protected abstract int labelColor();

        protected abstract List<FormattedCharSequence> tooltip();

        protected final String value() {
            return values.get(option.key());
        }

        protected final String langKey() {
            return "gui.dungeons2.marker." + type.id() + "." + option.key();
        }

        @Override
        public void render(GuiGraphics graphics, int index, int rowTop, int rowLeft, int rowWidth, int rowHeight,
                           int mouseX, int mouseY, boolean hovered, float partialTick) {
            Look.box(graphics, rowLeft, rowTop, rowWidth, CARD, Look.CARD);
            if (!value().isBlank()) {
                graphics.fill(rowLeft, rowTop + 2, rowLeft + 2, rowTop + CARD - 2, THEME.accent());
            }
            int controls = widgets.stream().mapToInt(widget -> widget.getWidth() + gap).sum() - gap;
            int x = rowLeft + rowWidth - 4 - controls;
            int firstX = x;
            drawCut(graphics, label(), rowLeft + 6, rowTop + 5, firstX - rowLeft - 10, labelColor());
            for (AbstractWidget widget : widgets) {
                widget.setPosition(x, rowTop + (CARD - widget.getHeight()) / 2);
                widget.render(graphics, mouseX, mouseY, partialTick);
                x += widget.getWidth() + gap;
            }
            // The mouse starts in the middle, where a tooltip would cover the options unasked.
            if (hovered && hasMouseMoved && mouseX < firstX) {
                setTooltipForNextRenderPass(tooltip());
            }
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return widgets;
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return widgets;
        }
    }

    /**
     * One id of a weighted list, and how likely it is.
     *
     * @author Mark Gottschling on 01/02/2027
     */
    private final class WeightedRow extends Row {

        private final int index;
        private final FlatButton less;

        private WeightedRow(MarkerOption option, int index) {
            super(option);
            this.index = index;
            less = stepButton("-", -1);
            FlatButton remove = new FlatButton(THEME, STEP, FlatButton.Kind.PLAIN,
                    Component.literal("x"), button -> remove());
            remove.setTooltip(Tooltip.create(Component.translatable("gui.dungeons2.marker.remove")));
            widgets.add(new Readout(32, false, () -> entry().share(entries())));
            widgets.add(less);
            widgets.add(new Readout(30, true, () -> Integer.toString(entry().weight())));
            widgets.add(stepButton("+", 1));
            widgets.add(new Readout(3, false, () -> ""));
            widgets.add(remove);
        }

        private List<WeightedId> entries() {
            return WeightedId.read(value());
        }

        private boolean isGone() {
            return index >= entries().size();
        }

        private WeightedId entry() {
            return entries().get(index);
        }

        private FlatButton stepButton(String sign, int direction) {
            return new FlatButton(THEME, STEP, FlatButton.Kind.PLAIN, Component.literal(sign), button -> {
                if (!isGone()) {
                    List<WeightedId> changed = entries();
                    changed.set(index, entry().stepped(hasShiftDown() ? 10 * direction : direction));
                    set(option, WeightedId.write(changed));
                }
            });
        }

        private void remove() {
            if (!isStale && !isGone()) {
                List<WeightedId> changed = entries();
                changed.remove(index);
                set(option, WeightedId.write(changed));
                isStale = true;
            }
        }

        @Override
        protected Component label() {
            return Component.literal(entry().id());
        }

        @Override
        protected int labelColor() {
            return !option.isValid(entry().id()) ? Look.BAD : isUnknown() ? Look.WARNING : Look.TEXT;
        }

        private boolean isUnknown() {
            return !choices.list(option.choices()).contains(entry().id());
        }

        @Override
        protected List<FormattedCharSequence> tooltip() {
            List<FormattedCharSequence> lines = new ArrayList<>(font.split(label(), TOOLTIP));
            lines.addAll(font.split(Component.translatable(langKey() + ".weight")
                    .withStyle(ChatFormatting.GRAY), TOOLTIP));
            if (isUnknown()) {
                lines.addAll(font.split(Component.translatable("gui.dungeons2.marker.unknown")
                        .withStyle(ChatFormatting.GOLD), TOOLTIP));
            }
            return lines;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int rowTop, int rowLeft, int rowWidth, int rowHeight,
                           int mouseX, int mouseY, boolean hovered, float partialTick) {
            if (!isGone()) {
                less.active = entry().weight() > 1;
                super.render(graphics, index, rowTop, rowLeft, rowWidth, rowHeight, mouseX, mouseY, hovered,
                        partialTick);
            }
        }
    }

    /**
     * The end of a weighted list, where something is added to it.
     *
     * @author Mark Gottschling on 01/02/2027
     */
    private final class AddRow extends Row {

        private AddRow(MarkerOption option) {
            super(option);
            widgets.add(new FlatButton(THEME, 80, FlatButton.Kind.PLAIN,
                    Component.translatable(langKey() + ".add"), button -> add()));
        }

        /** Offers only what is not on the list yet. */
        private void add() {
            List<WeightedId> entries = WeightedId.read(value());
            List<String> taken = entries.stream().map(WeightedId::id).toList();
            minecraft.setScreen(new PickListScreen(MarkerScreen.this, Component.translatable(langKey() + ".add"), THEME, PLACE,
                    choices.list(option.choices()).stream().filter(id -> !taken.contains(id)).toList(), "", id -> {
                        entries.add(new WeightedId(id, 1));
                        values.put(option.key(), WeightedId.write(entries));
                        showsEnd = true;
                    }));
        }

        @Override
        protected Component label() {
            return value().isBlank() ? Component.translatable(langKey() + ".default") : Component.empty();
        }

        @Override
        protected int labelColor() {
            return Look.DIM;
        }

        @Override
        protected List<FormattedCharSequence> tooltip() {
            return font.split(Component.translatable(langKey() + ".tooltip"), TOOLTIP);
        }
    }

    /**
     * Text among the controls of a card, which only shows something.
     *
     * @author Mark Gottschling on 01/02/2027
     */
    private final class Readout extends AbstractWidget {

        private final boolean isBoxed;
        private final Supplier<String> text;

        private Readout(int width, boolean isBoxed, Supplier<String> text) {
            super(0, 0, width, Look.CONTROL, Component.empty());
            this.isBoxed = isBoxed;
            this.text = text;
            this.active = false;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            if (isBoxed) {
                Look.box(graphics, getX(), getY(), width, height, Look.BAR);
            }
            String shown = text.get();
            graphics.drawString(font, shown, getX() + (width - font.width(shown) + 1) / 2, getY() + 3,
                    isBoxed ? Look.TEXT : Look.DIM, false);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }
    }

    /**
     * An option with a single value.
     *
     * @author Mark Gottschling on 01/02/2027
     */
    private final class OptionRow extends Row {

        private final Component label;

        private OptionRow(MarkerOption option) {
            super(option);
            this.label = Component.translatable(langKey());
            switch (option.kind()) {
                case FLAG -> widgets.add(new Toggle(THEME, 0, 0, () -> !value().isEmpty(),
                        on -> set(option, on ? MarkerOption.ON : "")));
                case TRISTATE -> addChoices(List.of("", MarkerOption.ON, MarkerOption.OFF));
                case CYCLE -> {
                    List<String> offered = new ArrayList<>(List.of(""));
                    offered.addAll(choices.list(option.choices()));
                    addChoices(offered);
                }
                case WHOLE, DECIMAL -> {
                    TextBox box = box(NUMBER);
                    widgets.add(stepButton("-", box, -1));
                    widgets.add(box);
                    widgets.add(stepButton("+", box, 1));
                }
                default -> {
                    gap = Look.GAP;
                    widgets.add(box(FIELD));
                    widgets.add(new FlatButton(THEME, 16, FlatButton.Kind.PLAIN,
                            Component.literal("..."), button -> pick()));
                }
            }
        }

        @Override
        protected Component label() {
            return label;
        }

        @Override
        protected int labelColor() {
            return value().isBlank() ? Look.DIM : Look.TEXT;
        }

        private void addChoices(List<String> offered) {
            gap = 0;
            widgets.addAll(Choice.row(font, offered.stream().map(this::choice).toList()));
        }

        /** Blank is no setting, so choosing it is shown quietly. */
        private Choice.Option choice(String offered) {
            BooleanSupplier isChosen = () -> value().equals(offered);
            Runnable choose = () -> set(option, offered);
            return switch (offered) {
                case "" -> Choice.Option.quiet(Component.translatable("gui.dungeons2.marker.default"), null,
                        isChosen, choose);
                case MarkerOption.ON -> Choice.Option.of(THEME, CommonComponents.GUI_YES, null, isChosen, choose);
                case MarkerOption.OFF -> Choice.Option.of(THEME, CommonComponents.GUI_NO, null, isChosen, choose);
                default -> Choice.Option.of(THEME, Component.translatableWithFallback(
                        "gui.dungeons2.marker.value." + offered, offered), null, isChosen, choose);
            };
        }

        private TextBox box(int boxWidth) {
            TextBox box = new TextBox(THEME, font, boxWidth, Look.CONTROL, label);
            box.setMaxLength(2048);
            box.setHint(Component.translatable("gui.dungeons2.marker.unset")
                    .withStyle(style -> style.withColor(Look.FAINT)));
            box.setValue(value());
            box.moveCursorToStart();
            box.setTextColor(color(value()));
            box.setResponder(typed -> {
                box.setTextColor(color(typed));
                set(option, typed);
            });
            return box;
        }

        private FlatButton stepButton(String sign, TextBox box, int direction) {
            return new FlatButton(THEME, STEP, FlatButton.Kind.PLAIN, Component.literal(sign),
                    button -> box.setValue(option.stepped(box.getValue(), hasShiftDown() ? 10 * direction : direction)));
        }

        private void pick() {
            String value = value();
            minecraft.setScreen(new PickListScreen(MarkerScreen.this, label, THEME, PLACE, choices.list(option.choices()),
                    option.isList() ? "" : value, id -> values.put(option.key(),
                            option.isList() && !value.isBlank() ? value.trim() + ", " + id : id)));
        }

        private int color(String value) {
            return !option.isValid(value) ? Look.BAD : isUnknown(value) ? Look.WARNING : Look.TEXT;
        }

        /** An id the server does not have. Allowed, since it may belong to a pack not loaded here. */
        private boolean isUnknown(String value) {
            return option.choices() != null && !choices.list(option.choices()).containsAll(option.ids(value));
        }

        @Override
        protected List<FormattedCharSequence> tooltip() {
            List<FormattedCharSequence> lines =
                    new ArrayList<>(font.split(Component.translatable(langKey() + ".tooltip"), TOOLTIP));
            if (!option.isValid(value())) {
                lines.addAll(font.split(Component.translatable("gui.dungeons2.marker.invalid")
                        .withStyle(ChatFormatting.RED), TOOLTIP));
            } else if (isUnknown(value())) {
                lines.addAll(font.split(Component.translatable("gui.dungeons2.marker.unknown")
                        .withStyle(ChatFormatting.GOLD), TOOLTIP));
            }
            return lines;
        }
    }
}
