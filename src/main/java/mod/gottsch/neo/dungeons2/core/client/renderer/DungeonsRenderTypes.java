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
package mod.gottsch.neo.dungeons2.core.client.renderer;

import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.RenderPipelines;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import mod.gottsch.neo.dungeons2.Dungeons;

/**
 * This mod's own render types. A subclass only to reach {@code RenderStateShard}'s protected
 * shards; it is never instantiated.
 *
 * @author Mark Gottschling on Sep 10, 2026
 */
@EventBusSubscriber(modid = Dungeons.MOD_ID, value = Dist.CLIENT)
public final class DungeonsRenderTypes {

    /**
     * Additive, unlit, untextured quads: a beam of light.
     *
     * <ul>
     *   <li><strong>Lightning's shader and blend</strong> &mdash; position + colour only, no
     *       lightmap, so it is full-bright in a dark dungeon; {@code SRC_ALPHA, ONE}, so overlapping
     *       layers add up to a hot core, and alpha fades a layer out rather than darkening it.</li>
     *   <li><strong>Colour writes only, no depth.</strong> Vanilla's {@code lightning()} writes
     *       depth, and for crossed quads that means whichever plane is drawn first hides the other
     *       where it passes behind. Additive blending does not care about order, so there is nothing
     *       for the depth buffer to decide.</li>
     *   <li><strong>No culling</strong>, so one quad serves both faces.</li>
     * </ul>
     */
    private static final RenderPipeline BEAM_PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "pipeline/beam"))
            .withVertexShader("core/rendertype_lightning")
            .withFragmentShader("core/rendertype_lightning")
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .withCull(false)
            .build();

    /** {@link #BEAM_PIPELINE}, as something a renderer can submit to. */
    public static final RenderType BEAM = RenderType.create(Dungeons.MOD_ID + ":beam",
            RenderSetup.builder(BEAM_PIPELINE).createRenderSetup());

    private DungeonsRenderTypes() {}

    @SubscribeEvent
    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(BEAM_PIPELINE);
    }
}
