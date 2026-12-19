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
package mod.gottsch.neo.dungeons2.core.client.item;

import com.mojang.serialization.MapCodec;
import mod.gottsch.neo.dungeons2.core.item.DungeonCompassItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.NeedleDirectionHelper;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.core.GlobalPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * {@code dungeons2:dungeon_compass} in an {@code items/*.json} range: where the Dungeon Compass's
 * needle points, 0..1 of a turn.
 *
 * <p>Vanilla's {@code CompassAngleState}, pointed at {@link DungeonCompassItem#target}. It is a copy
 * because 26.1's version takes its target from a fixed list, where 1.21.1's took a function.</p>
 *
 * @author Mark Gottschling on 12/18/2026
 */
public class DungeonCompassAngle extends NeedleDirectionHelper implements RangeSelectItemModelProperty {

    public static final MapCodec<DungeonCompassAngle> MAP_CODEC = MapCodec.unit(DungeonCompassAngle::new);

    private final Wobbler wobbler = newWobbler(0.8F);
    private final Wobbler noTargetWobbler = newWobbler(0.8F);
    private final RandomSource random = RandomSource.create();

    public DungeonCompassAngle() {
        super(true);
    }

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        return super.get(stack, level, owner, seed);
    }

    @Override
    protected float calculate(ItemStack stack, ClientLevel level, int seed, ItemOwner owner) {
        GlobalPos target = DungeonCompassItem.target(stack);
        long gameTime = level.getGameTime();
        if (target == null || target.dimension() != owner.level().dimension()
                || target.pos().distToCenterSqr(owner.position()) < 1.0E-5F) {
            return spinning(seed, gameTime);
        }
        return towards(owner, gameTime, Vec3.atCenterOf(target.pos()));
    }

    private float spinning(int seed, long gameTime) {
        if (noTargetWobbler.shouldUpdate(gameTime)) {
            noTargetWobbler.update(gameTime, random.nextFloat());
        }
        return Mth.positiveModulo(noTargetWobbler.rotation() + seed * 1327217883 / 2.1474836E9F, 1.0F);
    }

    private float towards(ItemOwner owner, long gameTime, Vec3 target) {
        Vec3 from = owner.position();
        float angle = (float) (Math.atan2(target.z() - from.z(), target.x() - from.x()) / (Math.PI * 2));
        float facing = Mth.positiveModulo(owner.getVisualRotationYInDegrees() / 360.0F, 1.0F);
        float rotation;
        if (owner.asLivingEntity() instanceof Player player && player.isLocalPlayer()
                && player.level().tickRateManager().runsNormally()) {
            if (wobbler.shouldUpdate(gameTime)) {
                wobbler.update(gameTime, 0.5F - (facing - 0.25F));
            }
            rotation = angle + wobbler.rotation();
        } else {
            rotation = 0.5F - (facing - 0.25F - angle);
        }
        return Mth.positiveModulo(rotation, 1.0F);
    }

    @Override
    public MapCodec<DungeonCompassAngle> type() {
        return MAP_CODEC;
    }
}
