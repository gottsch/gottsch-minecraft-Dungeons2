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
package mod.gottsch.neo.dungeons2.core.item;

import mod.gottsch.neo.dungeons2.Dungeons;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import java.util.Map;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;

/**
 * This mod's armour materials. There is exactly one, and it dresses exactly one slot.
 *
 * <p>A counter-item is not a set. The Boots of Shock Absorption answer <strong>one attack</strong>
 * &mdash; the Stone Colossus's ground slam &mdash; and the value of that answer is in the
 * {@code LivingIncomingDamageEvent} hook, not in the armour points. So the numbers here are deliberately
 * unremarkable: a little under diamond boots, with the toughness and knockback resistance that a
 * slab of shock-absorbing stone on each foot should plausibly carry, and nothing for the three
 * slots that will never be filled.</p>
 *
 * <p>On 1.21 an armour material is a registered {@link ArmorMaterial} record, not an enum the item
 * holds, and its durability lives on the item ({@link #BOOTS_DURABILITY}).</p>
 *
 * @author Mark Gottschling on Sep 14, 2026
 */
public final class DungeonsArmorMaterials {

    /** Durability unit: boots get 13 times this (338), a little under diamond's 429. */
    public static final int DURABILITY = 26;

    /** Vanilla's boots multiplier (13) times {@link #DURABILITY}. */
    public static final int BOOTS_DURABILITY = ArmorType.BOOTS.getDurability(DURABILITY);

    /** Repaired with stone, as in 1.21.1. 26.1 takes repair items from a tag. */
    public static final TagKey<Item> REPAIRS_SHOCK_ABSORPTION = TagKey.create(net.minecraft.core.registries.Registries.ITEM,
            Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "repairs_shock_absorption"));

    /** The worn look: {@code assets/dungeons2/equipment/shock_absorption.json}. */
    public static final ResourceKey<EquipmentAsset> SHOCK_ABSORPTION_ASSET = ResourceKey.create(
            EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "shock_absorption"));

    /**
     * Boots only. 26.1 armour materials are plain records, no longer registered; the other slots
     * are written as zero as before.
     */
    public static final ArmorMaterial SHOCK_ABSORPTION = new ArmorMaterial(DURABILITY,
            Map.of(ArmorType.BOOTS, 3, ArmorType.LEGGINGS, 0, ArmorType.CHESTPLATE, 0,
                    ArmorType.HELMET, 0, ArmorType.BODY, 0),
            12, SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 0.1F, REPAIRS_SHOCK_ABSORPTION, SHOCK_ABSORPTION_ASSET);

    /** Kept for {@code Registration}; there is nothing to register in 26.1. */
    public static void register(IEventBus eventBus) {
    }

    private DungeonsArmorMaterials() {}
}
