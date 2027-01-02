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

import mod.gottsch.forge.dungeons2.core.block.entity.SpawnerMarkerBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * What one processor list answers a spawner marker with, so the setup screen can say what a marker
 * will release before a dungeon is generated.
 *
 * <p>Held as a tag because it only exists to be sent to the client: {@code list}, {@code mobSet},
 * the optional {@code boss}, {@code escort} and {@code ranged}, and a {@code roles} compound.</p>
 *
 * @author Mark Gottschling on 01/02/2027
 */
public record SpawnerPool(CompoundTag tag) {

    public static final String LIST = "list";
    public static final String MOB_SET = "mobSet";
    public static final String BOSS = "boss";
    public static final String ESCORT = "escort";
    public static final String RANGED = "ranged";
    public static final String ROLES = "roles";

    /** @param unansweredRole the marker's role when this list has no set for it, else null */
    public record Answer(String mobSet, String unansweredRole) {
    }

    public String list() {
        return tag.getString(LIST);
    }

    /**
     * The set a marker saying {@code marker} releases here. The order is
     * {@code SpawnerMarkerProcessor}'s: boss, ranged escort, escort, role, the marker's own set, the
     * list's. {@code MarkerProcessorPreviewTest} holds the two together.
     */
    public Answer resolve(CompoundTag marker) {
        if (marker.getBoolean(SpawnerMarkerBlockEntity.BOSS) && tag.contains(BOSS)) {
            return new Answer(tag.getString(BOSS), null);
        }
        if (marker.getBoolean(SpawnerMarkerBlockEntity.RANGED_ESCORT) && tag.contains(RANGED)) {
            return new Answer(tag.getString(RANGED), null);
        }
        if (marker.getBoolean(SpawnerMarkerBlockEntity.ESCORT) && tag.contains(ESCORT)) {
            return new Answer(tag.getString(ESCORT), null);
        }
        String unanswered = null;
        if (marker.contains(SpawnerMarkerBlockEntity.ROLE, Tag.TAG_STRING)) {
            String role = marker.getString(SpawnerMarkerBlockEntity.ROLE);
            CompoundTag roles = tag.getCompound(ROLES);
            if (roles.contains(role)) {
                return new Answer(roles.getString(role), null);
            }
            unanswered = role;
        }
        String own = marker.getString(SpawnerMarkerBlockEntity.MOB_SET_NAME);
        return new Answer(own.isEmpty() ? tag.getString(MOB_SET) : own, unanswered);
    }
}
