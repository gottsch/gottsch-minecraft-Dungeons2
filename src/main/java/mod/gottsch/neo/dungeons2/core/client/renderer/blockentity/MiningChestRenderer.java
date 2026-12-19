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
package mod.gottsch.neo.dungeons2.core.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mod.gottsch.neo.dungeons2.Dungeons;
import mod.gottsch.neo.dungeons2.core.block.entity.MiningChestBlockEntity;
import mod.gottsch.neo.dungeons2.core.client.model.MiningChestModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the Mining Chest with its lid animated, following Treasure2's
 * {@code AbstractChestBlockEntityRenderer} transform for the same model.
 *
 * <p>The texture sits under {@code textures/block/}, so the item model reads the same file. The
 * block's own model ({@code mining_chest_world}) is only a particle texture: 26.1 draws a block's
 * model as well as its renderer, and the full model would show a closed lid over an open chest.</p>
 *
 * @author Mark Gottschling on Oct 4, 2026
 */
public class MiningChestRenderer implements BlockEntityRenderer<MiningChestBlockEntity, MiningChestModel.State> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "textures/block/mining_chest.png");

    private final MiningChestModel model;

    public MiningChestRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new MiningChestModel(context.bakeLayer(MiningChestModel.LAYER_LOCATION));
    }

    @Override
    public MiningChestModel.State createRenderState() {
        return new MiningChestModel.State();
    }

    @Override
    public void extractRenderState(MiningChestBlockEntity blockEntity, MiningChestModel.State state, float partialTicks,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        BlockState blockState = blockEntity.getBlockState();
        state.facing = blockState.hasProperty(ChestBlock.FACING)
                ? blockState.getValue(ChestBlock.FACING) : Direction.NORTH;
        state.openness = blockEntity.getOpenNess(partialTicks);
    }

    @Override
    public void submit(MiningChestModel.State state, PoseStack poseStack, SubmitNodeCollector collector,
                       CameraRenderState camera) {
        poseStack.pushPose();
        // The model is centred on the origin and upside down, as entity models are.
        poseStack.translate(0.5, 1.5, 0.5);
        poseStack.scale(-1, -1, 1);
        poseStack.mulPose(Axis.YP.rotationDegrees(-horizontalAngle(state.facing)));
        collector.submitModel(model, state, poseStack, model.renderType(TEXTURE), state.lightCoords,
                OverlayTexture.NO_OVERLAY, 0, state.breakProgress);
        poseStack.popPose();
    }

    /** The model's front is at -Z after the flip above, so north is the unrotated case. */
    private static float horizontalAngle(Direction facing) {
        return switch (facing) {
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            case EAST -> -90.0F;
            default -> 0.0F;
        };
    }
}
