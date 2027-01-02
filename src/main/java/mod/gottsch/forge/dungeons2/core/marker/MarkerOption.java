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
package mod.gottsch.forge.dungeons2.core.marker;

import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * One option of an authoring marker, as the setup screen edits it: a tag key and how its value is
 * written as text.
 *
 * <p>Empty text means "not stated" and always reads back as no tag at all. Markers save only what
 * was stated, because an unstated option follows the processor list and a stated one is fixed in the
 * template for good.</p>
 *
 * @param key     the tag key on the marker's block entity
 * @param kind    how the value is typed and stored
 * @param choices the name of the list offered for it in {@link MarkerChoices}, or null
 * @param min     the least a number may be
 * @param max     the most a number may be
 * @param start   what a number's buttons begin at when it is not stated
 *
 * @author Mark Gottschling on 01/02/2027
 */
public record MarkerOption(String key, Kind kind, String choices, double min, double max,
                           double start) {

    public static final String ON = "true";
    public static final String OFF = "false";

    public enum Kind {
        /** An id, or a plain word where the choices are words. */
        TEXT,
        WHOLE,
        DECIMAL,
        /** On or not stated. */
        FLAG,
        /** On, off or not stated, which are three different things. */
        TRISTATE,
        /** One of a short fixed list, or not stated. */
        CYCLE,
        /** {@code id x3, id}: weighted pot entities. */
        VARIANTS,
        /** {@code id x3, id}: weighted blocks. */
        BLOCKS,
        /** {@code id amplifier ticks, id}: potion effects. */
        EFFECTS
    }

    static MarkerOption text(String key, String choices) {
        return new MarkerOption(key, Kind.TEXT, choices, 0, 0, 0);
    }

    static MarkerOption whole(String key, int min, int max, int start) {
        return new MarkerOption(key, Kind.WHOLE, null, min, max, start);
    }

    static MarkerOption decimal(String key, double min, double max, double start) {
        return new MarkerOption(key, Kind.DECIMAL, null, min, max, start);
    }

    static MarkerOption of(String key, Kind kind, String choices) {
        return new MarkerOption(key, kind, choices, 0, 0, 0);
    }

    /** Whether picking from the list adds to the value rather than replacing it. */
    public boolean isList() {
        return isWeighted() || kind == Kind.EFFECTS;
    }

    /** Whether the value is a {@link WeightedId} list. */
    public boolean isWeighted() {
        return kind == Kind.VARIANTS || kind == Kind.BLOCKS;
    }

    /** What a weighted entry calls its id. */
    private String idKey() {
        return kind == Kind.BLOCKS ? "block" : "entity";
    }

    /** {@code text} moved by {@code steps}: of 1, or of 0.05 for a chance. */
    public String stepped(String text, int steps) {
        BigDecimal number;
        try {
            number = new BigDecimal(text.trim());
        } catch (NumberFormatException notStated) {
            return plain(BigDecimal.valueOf(start));
        }
        BigDecimal step = max <= 1 ? new BigDecimal("0.05") : BigDecimal.ONE;
        return plain(number.add(step.multiply(BigDecimal.valueOf(steps)))
                .max(BigDecimal.valueOf(min)).min(BigDecimal.valueOf(max)));
    }

    private static String plain(BigDecimal number) {
        return number.stripTrailingZeros().toPlainString();
    }

    /** The stored value as text, empty when the marker does not state it. */
    public String format(CompoundTag tag) {
        Tag value = tag.get(key);
        if (value == null) {
            return "";
        }
        return switch (kind) {
            case TEXT, CYCLE -> value.getAsString();
            case WHOLE -> value instanceof NumericTag number ? Integer.toString(number.getAsInt()) : "";
            case DECIMAL -> value instanceof NumericTag number ? decimalText(number) : "";
            case FLAG -> tag.getBoolean(key) ? ON : "";
            case TRISTATE -> tag.getBoolean(key) ? ON : OFF;
            case VARIANTS, BLOCKS -> joined(tag, entry -> {
                int weight = entry.contains("weight") ? entry.getInt("weight") : 1;
                return entry.getString(idKey()) + (weight == 1 ? "" : " x" + weight);
            });
            case EFFECTS -> joined(tag, entry -> entry.getString("effect")
                    + " " + entry.getInt("amplifier")
                    + (entry.contains("duration") ? " " + entry.getInt("duration") : ""));
        };
    }

    private String joined(CompoundTag tag, java.util.function.Function<CompoundTag, String> entryText) {
        ListTag list = tag.getList(key, Tag.TAG_COMPOUND);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            out.add(entryText.apply(list.getCompound(i)));
        }
        return String.join(", ", out);
    }

    /** A float is written as a float: 0.15F through a double would read 0.15000000596046448. */
    private static String decimalText(NumericTag number) {
        String text = number instanceof FloatTag ? Float.toString(number.getAsFloat())
                : Double.toString(number.getAsDouble());
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }

    /** Whether {@code text} can be saved. Empty always can. */
    public boolean isValid(String text) {
        return text.isBlank() || parse(text).isPresent();
    }

    /** The tag for {@code text}, or empty when it is blank or not a value this option can hold. */
    public Optional<Tag> parse(String text) {
        String value = text.trim();
        if (value.isEmpty()) {
            return Optional.empty();
        }
        try {
            return switch (kind) {
                case TEXT -> Optional.ofNullable(ResourceLocation.tryParse(value))
                        .map(id -> StringTag.valueOf(value));
                case CYCLE -> Optional.of(StringTag.valueOf(value));
                case WHOLE -> {
                    int number = Integer.parseInt(value);
                    yield inRange(number) ? Optional.of(IntTag.valueOf(number)) : Optional.empty();
                }
                case DECIMAL -> {
                    double number = Double.parseDouble(value);
                    yield inRange(number) ? Optional.of(DoubleTag.valueOf(number)) : Optional.empty();
                }
                case FLAG -> value.equals(ON) ? Optional.of(ByteTag.ONE) : Optional.empty();
                case TRISTATE -> Optional.of(ByteTag.valueOf(value.equals(ON)));
                case VARIANTS, BLOCKS, EFFECTS -> parseList(value);
            };
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
    }

    /** False for NaN, which {@code Double.parseDouble} accepts as text. */
    private boolean inRange(double number) {
        return number >= min && number <= max;
    }

    private Optional<Tag> parseList(String value) {
        ListTag list = new ListTag();
        for (String part : value.split(",")) {
            if (part.isBlank()) {
                continue;
            }
            String[] words = part.trim().split("\\s+");
            if (ResourceLocation.tryParse(words[0]) == null) {
                return Optional.empty();
            }
            CompoundTag entry = new CompoundTag();
            if (isWeighted()) {
                if (words.length > 2 || words.length == 2 && !words[1].startsWith("x")) {
                    return Optional.empty();
                }
                int weight = words.length == 2 ? Integer.parseInt(words[1].substring(1)) : 1;
                if (weight < 1) {
                    return Optional.empty();
                }
                entry.putString(idKey(), words[0]);
                entry.putInt("weight", weight);
            } else {
                int amplifier = words.length > 1 ? Integer.parseInt(words[1]) : 0;
                int duration = words.length > 2 ? Integer.parseInt(words[2]) : 200;
                if (words.length > 3 || amplifier < 0 || amplifier > 255 || duration < 1) {
                    return Optional.empty();
                }
                entry.putString("effect", words[0]);
                entry.putInt("amplifier", amplifier);
                entry.putInt("duration", duration);
            }
            list.add(entry);
        }
        return list.isEmpty() ? Optional.empty() : Optional.of(list);
    }

    /** The ids {@code text} names, for checking them against the offered list. */
    public List<String> ids(String text) {
        List<String> out = new ArrayList<>();
        for (String part : isList() ? text.split(",") : new String[] {text}) {
            if (!part.isBlank()) {
                out.add(part.trim().split("\\s+")[0]);
            }
        }
        return out;
    }
}
