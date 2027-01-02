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

import mod.gottsch.forge.gottschcore.client.gui.Theme;
import net.minecraft.resources.ResourceLocation;

/**
 * The colours of this mod's screens: obsidian, lit from behind in purple.
 *
 * @author Mark Gottschling on 01/02/2027
 */
final class DungeonsTheme {

    static final Theme OBSIDIAN = new Theme(0xFF6B3FB0, 0xFFA678F0, 0xFFC9A9FF, 0xFF5D4784, 0xFF1B0F30, 0xFFD5C3F2)
            .withTexture(new ResourceLocation("textures/block/obsidian.png"), 0.55F);

    private DungeonsTheme() {
    }
}
