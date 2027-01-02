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

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * One line of a weighted list, such as a pot marker's pots. The list itself is the text that
 * {@link MarkerOption.Kind#VARIANTS} reads and writes: {@code id x3, id}.
 *
 * @param id     what may be chosen. Not checked here, so that a wrong one can be shown and removed
 * @param weight how likely it is beside the others
 *
 * @author Mark Gottschling on 01/02/2027
 */
public record WeightedId(String id, int weight) {

    private static final int MOST = 1000;

    public static List<WeightedId> read(String text) {
        List<WeightedId> out = new ArrayList<>();
        for (String part : text.split(",")) {
            if (!part.isBlank()) {
                String[] words = part.trim().split("\\s+");
                out.add(new WeightedId(words[0], words.length > 1 ? weight(words[1]) : 1));
            }
        }
        return out;
    }

    private static int weight(String word) {
        try {
            return Math.max(1, Integer.parseInt(word.substring(1)));
        } catch (NumberFormatException notAWeight) {
            return 1;
        }
    }

    public static String write(List<WeightedId> list) {
        return list.stream().map(entry -> entry.weight == 1 ? entry.id : entry.id + " x" + entry.weight)
                .collect(Collectors.joining(", "));
    }

    public WeightedId stepped(int steps) {
        return new WeightedId(id, Math.max(1, Math.min(MOST, weight + steps)));
    }

    /** How often this one is chosen from {@code list}, such as {@code 75%}. */
    public String share(List<WeightedId> list) {
        long total = list.stream().mapToLong(WeightedId::weight).sum();
        long percent = Math.round(100.0 * weight / total);
        return percent == 0 ? "<1%" : percent + "%";
    }
}
