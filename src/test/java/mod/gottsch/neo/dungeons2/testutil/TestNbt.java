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
package mod.gottsch.neo.dungeons2.testutil;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.function.Consumer;

/**
 * Small bridges the unit tests need since 26.1 saves through {@code ValueInput}/{@code ValueOutput}
 * and blocks need an id before they are built.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public final class TestNbt {

    /** The built-in registries, enough for anything a unit test saves. */
    public static HolderLookup.Provider registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    /** What {@code writer} saves, as a compound. */
    public static CompoundTag save(Consumer<ValueOutput> writer) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries());
        writer.accept(output);
        return output.buildResult();
    }

    /** {@code tag} as something a block entity or entity can load from. */
    public static ValueInput input(CompoundTag tag) {
        return TagValueInput.create(ProblemReporter.DISCARDING, registries(), tag);
    }

    /** Block properties with a test id, which 26.1 requires before a block is built. */
    public static BlockBehaviour.Properties withId(BlockBehaviour.Properties properties, String name) {
        return properties.setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("dungeons2", "test_" + name)));
    }

    /**
     * Gives every item the components all items share (stack size 64 and so on). 26.1 binds an
     * item's components when a data pack loads, so without this {@code new ItemStack(...)} throws
     * "Components not bound yet" in a unit test. The real per-item components need loaded tags,
     * which a unit test does not have.
     */
    public static void bindItemComponents() {
        BuiltInRegistries.ITEM.listElements()
                .filter(item -> !item.areComponentsBound())
                .forEach(item -> item.bindComponents(DataComponents.COMMON_ITEM_COMPONENTS));
    }

    private TestNbt() {
    }
}
