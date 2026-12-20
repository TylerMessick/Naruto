package com.tylermessick.shinobipath.client.spell;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * The effect textures (tools/art/gen_fx_textures.py) and their render types. Atlas textures hold a 4x4 grid of
 * variants; {@link #cell} picks one. Every type is two-sided, writes no depth and is either additive (glow, fire,
 * lightning) or plain alpha blend (smoke, water bodies, shadows), so layers read from any angle.
 */
public enum FxTex {
    SOFT("soft", 1), SPARK("spark", 1), STREAK("streak", 1), FLOW("flow", 1), FLAME("flame", 4), SMOKE("smoke", 4),
    WATER("water", 4), FOAM("foam", 4), SCORCH("scorch", 1), CRACK("crack", 1);

    public final ResourceLocation loc;
    public final int grid;
    private RenderType add, blend;

    FxTex(String name, int grid) {
        this.loc = ShinobiPath.id("textures/fx/" + name + ".png");
        this.grid = grid;
    }

    /** UV rectangle (u0, v0, u1, v1) of atlas cell {@code i}. */
    public float[] cell(int i) {
        if (grid <= 1) return new float[]{0, 0, 1, 1};
        int n = Math.floorMod(i, grid * grid);
        float s = 1f / grid;
        float u = (n % grid) * s, v = (n / grid) * s;
        return new float[]{u, v, u + s, v + s};
    }

    public RenderType type(boolean additive) {
        if (additive) {
            if (add == null) add = Types.make("shinobipath_fx_add_" + name().toLowerCase(), loc, true);
            return add;
        }
        if (blend == null) blend = Types.make("shinobipath_fx_blend_" + name().toLowerCase(), loc, false);
        return blend;
    }

    private static final class Types extends RenderType {
        private Types(String n, VertexFormat f, VertexFormat.Mode m, int s, boolean a, boolean b, Runnable x, Runnable y) {
            super(n, f, m, s, a, b, x, y);
        }

        static RenderType make(String id, ResourceLocation tex, boolean add) {
            return create(id, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1 << 17, false, true,
                    CompositeState.builder()
                            .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionTexColorShader))
                            .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                            .setTransparencyState(add ? LIGHTNING_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false));
        }
    }
}
