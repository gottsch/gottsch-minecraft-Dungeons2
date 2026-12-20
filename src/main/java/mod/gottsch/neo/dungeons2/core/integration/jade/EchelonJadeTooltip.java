/*
 * This file is part of  Dungeons2.
 * Copyright (c) 2026 Mark Gottschling (gottsch)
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
package mod.gottsch.neo.dungeons2.core.integration.jade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

import static mod.gottsch.neo.dungeons2.core.integration.jade.EchelonJadeProvider.DIFFICULTY;
import static mod.gottsch.neo.dungeons2.core.integration.jade.EchelonJadeProvider.NAME;

/**
 * The client half of the "Echelon: N" line in Jade's tooltip: draws what {@link EchelonJadeProvider}
 * sent, and nothing when it sent nothing.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public enum EchelonJadeTooltip implements IEntityComponentProvider {
    INSTANCE;

    @Override
    public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        if (!data.contains(DIFFICULTY)) {
            return;
        }
        int difficulty = data.getIntOr(DIFFICULTY, 0);
        if (data.contains(NAME)) {
            tooltip.add(Component.translatable("jade.dungeons2.echelon_named", difficulty, data.getStringOr(NAME, "")));
        } else {
            tooltip.add(Component.translatable("jade.dungeons2.echelon", difficulty));
        }
    }

    @Override
    public Identifier getUid() {
        return EchelonJadeProvider.UID;
    }
}
