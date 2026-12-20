package com.tylermessick.shinobipath.client.spell;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Element;
import com.tylermessick.shinobipath.data.SpRegistries;
import com.tylermessick.shinobipath.data.Palette;
import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/**
 * A technique palette {dark, mid, light, accent} as RGB ints, from the technique JSON (Build spec section 8:
 * Pal.of(technique)). Unknown techniques get the base cursed-energy palette. Colour helpers return 0xRRGGBB.
 */
public record Pal(int dark, int mid, int light, int accent) {
    /** Base chakra blue. */
    public static final Pal BASE = new Pal(0x0E2A5A, 0x3A8CFF, 0xA8D8FF, 0xEAF6FF);

    private static final Map<String, Pal> CACHE = new HashMap<>();

    /** The palette of a technique id ("limitless" or "shinobipath:limitless") from the client's synced registry. */
    public static Pal of(String technique) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? BASE : of(mc.level.registryAccess(), technique);
    }

    public static Pal of(RegistryAccess access, String technique) {
        if (technique == null || technique.isEmpty()) return BASE;
        return CACHE.computeIfAbsent(technique, t -> {
            String path = t.contains(":") ? t.substring(t.indexOf(':') + 1) : t;
            Element e = Element.byName(path);
            if (e != Element.NONE || "none".equals(path)) return element(e);
            return SpRegistries.rare(access, ShinobiPath.id(path)).map(x -> from(x.palette())).orElse(BASE);
        });
    }

    /** Element palettes: fire orange-gold, wind pale mint, lightning electric blue-white, water deep blue, earth ochre. */
    public static Pal element(Element e) {
        return switch (e) {
            case FIRE -> new Pal(0x7A1A05, 0xFF5A14, 0xFFC04A, 0xFFF2C0);
            case WIND -> new Pal(0x2E6B5E, 0x7FE3C2, 0xD6FFF0, 0xFFFFFF);
            case LIGHTNING -> new Pal(0x1A2C7A, 0x4F8DFF, 0xCFE3FF, 0xFFFFFF);
            case WATER -> new Pal(0x072A5C, 0x1F6FD6, 0x8FD0FF, 0xE6F6FF);
            case EARTH -> new Pal(0x3A2412, 0x8A5C34, 0xC9A06A, 0xEED9B0);
            case NONE -> new Pal(0x0E2A5A, 0x3A8CFF, 0xA8D8FF, 0xEAF6FF);
        };
    }

    public static Pal from(Palette p) {
        return new Pal(p.darkRgb(), p.midRgb(), p.lightRgb(), p.accentRgb());
    }

    /** Forget cached palettes (on logout / datapack reload). */
    public static void clearCache() {
        CACHE.clear();
    }

    public static float r(int rgb) { return ((rgb >> 16) & 255) / 255f; }
    public static float g(int rgb) { return ((rgb >> 8) & 255) / 255f; }
    public static float b(int rgb) { return (rgb & 255) / 255f; }

    /** Linear blend of two colours. */
    public static int lerp(int a, int b, float t) {
        t = Mth.clamp(t, 0f, 1f);
        int r = (int) Mth.lerp(t, (a >> 16) & 255, (b >> 16) & 255);
        int g = (int) Mth.lerp(t, (a >> 8) & 255, (b >> 8) & 255);
        int bl = (int) Mth.lerp(t, a & 255, b & 255);
        return (r << 16) | (g << 8) | bl;
    }

    /** Scales a colour's brightness (0..1 darkens, >1 brightens, clamped). */
    public static int shade(int c, float k) {
        int r = Mth.clamp((int) (((c >> 16) & 255) * k), 0, 255);
        int g = Mth.clamp((int) (((c >> 8) & 255) * k), 0, 255);
        int b = Mth.clamp((int) ((c & 255) * k), 0, 255);
        return (r << 16) | (g << 8) | b;
    }
}
