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
package mod.gottsch.neo.dungeons2.core.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mod.gottsch.neo.dungeons2.Dungeons;
import mod.gottsch.neo.dungeons2.core.entity.projectile.SmashShard;
import mod.gottsch.neo.gmm.core.client.model.BoneShardModel;
import mod.gottsch.neo.gmm.core.client.renderer.state.TumblingRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Draws a {@link SmashShard} with gmm's bone-shard rig and this mod's stone texture.
 *
 * <p>A deliberate copy of {@code BoneShardRenderer}. The model is gmm's, and its layer definitions
 * are <em>already</em> registered by {@code ClientSetup} for the bone shard itself, so reusing them
 * costs nothing and guarantees the two read as the same kind of object. Only {@link #TEXTURE}
 * differs, which is the whole intent: a masonry chip should look like a bone shard cut from stone.</p>
 *
 * <p>{@code stone_shard.png} is a luminance remap of gmm's {@code bone_shard.png} onto a stone-brick
 * grey ramp, so it lands on exactly the UVs the rig was authored against. Re-derive it the same way
 * if the bone shard's own texture is ever re-cut.</p>
 *
 * @author Mark Gottschling on Sep 7, 2026
 */
public class SmashShardRenderer extends EntityRenderer<SmashShard, TumblingRenderState> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "textures/entity/stone_shard.png");

    private final BoneShardModel[] models;

    public SmashShardRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.models = new BoneShardModel[BoneShardModel.LAYERS.length];
        for (int i = 0; i < this.models.length; i++) {
            this.models[i] = new BoneShardModel(context.bakeLayer(BoneShardModel.LAYERS[i]));
        }
    }

    @Override
    public TumblingRenderState createRenderState() {
        return new TumblingRenderState();
    }

    @Override
    public void extractRenderState(SmashShard entity, TumblingRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.yRot = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        state.xRot = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        // tumble on the long axis -- frozen once the shard sticks/stops (spinTicks stops advancing)
        state.spin = (entity.getSpinTicks() + (entity.isStuck() ? 0.0F : partialTick)) * 40.0F;
        state.scale = entity.getScale();
        state.variant = entity.getVariant();
    }

    @Override
    public void submit(TumblingRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                       CameraRenderState camera) {
        poseStack.pushPose();
        // orient toward motion
        poseStack.mulPose(Axis.YP.rotationDegrees(state.yRot - 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(state.xRot));
        poseStack.mulPose(Axis.XP.rotationDegrees(state.spin));
        if (state.scale != 1.0F) {
            poseStack.scale(state.scale, state.scale, state.scale);
        }
        BoneShardModel model = this.models[Math.floorMod(state.variant, this.models.length)];
        collector.submitModel(model, state, poseStack, model.renderType(TEXTURE), state.lightCoords,
                OverlayTexture.NO_OVERLAY, state.outlineColor, null);
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
