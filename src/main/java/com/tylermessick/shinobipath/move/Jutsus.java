package com.tylermessick.shinobipath.move;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.anim.JjkAnimations;
import com.tylermessick.shinobipath.core.Element;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.core.Stat;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.data.RareDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Lookups shared by the server pipeline and the client HUD: slots, learn gates, costs, sign times, clips and sounds. */
public final class Jutsus {
    private Jutsus() {}

    /** Jutsu bar slot keys in HUD order (keys 1 to 0 in Ninja Mode), then the three Rare bar keys. */
    public static final List<String> SLOTS = List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "0");
    public static final List<String> RARE_SLOTS = List.of("z", "x", "c");

    public static Optional<JutsuDef> get(RegistryAccess access, String id) {
        return SpRegistries.jutsu(access, id);
    }

    public static ResourceLocation key(JutsuDef j) {
        return ShinobiPath.id(j.id());
    }

    public static boolean isSlot(String slot) {
        return SLOTS.contains(slot) || RARE_SLOTS.contains(slot);
    }

    /** The jutsu in a slot: from the active loadout preset, or the rare ability's stage list for z/x/c. */
    public static Optional<JutsuDef> inSlot(RegistryAccess access, ShinobiData d, String slot) {
        int i = SLOTS.indexOf(slot);
        if (i >= 0) {
            if (i >= d.slots()) return Optional.empty();
            return get(access, d.loadout()[i]);
        }
        int r = RARE_SLOTS.indexOf(slot);
        if (r < 0) return Optional.empty();
        List<String> rare = rareJutsu(access, d);
        return r < rare.size() ? get(access, rare.get(r)) : Optional.empty();
    }

    /** Every jutsu of the rare ability unlocked so far, all stages (the Rare bar shows three; the rest can go in loadout slots). */
    public static List<String> rareUnlocked(RegistryAccess access, ShinobiData d) {
        List<String> out = new ArrayList<>();
        Optional<RareDef> rd = SpRegistries.rare(access, d.rare);
        List<RareDef.Stage> st = rd.isPresent() ? rd.get().stages() : List.of();
        for (int i = 0; i < st.size() && i <= d.rareStage; i++) out.addAll(st.get(i).jutsu());
        for (String j : com.tylermessick.shinobipath.rare.EyeTransplant.jutsu(access, d)) if (!out.contains(j)) out.add(j);
        return out;
    }

    /** The rare ability's jutsu unlocked so far (stage by stage), in Rare bar order. */
    public static List<String> rareJutsu(RegistryAccess access, ShinobiData d) {
        List<String> nat = naturalRareJutsu(access, d);
        List<String> eyes = com.tylermessick.shinobipath.rare.EyeTransplant.jutsu(access, d);
        if (eyes.isEmpty()) return nat;
        // transplanted eyes share the bar: your own eye first, then each transplant's opening jutsu, then the rest
        List<String> keep = new ArrayList<>();
        if (!nat.isEmpty()) keep.add(nat.get(0));
        for (String id : d.implants) {
            Optional<RareDef> r = SpRegistries.rare(access, com.tylermessick.shinobipath.ShinobiPath.id(id));
            if (r.isPresent() && !r.get().stages().isEmpty() && !r.get().stages().get(0).jutsu().isEmpty()) {
                String first = r.get().stages().get(0).jutsu().get(0);
                if (!keep.contains(first) && keep.size() < 3) keep.add(first);
            }
        }
        for (String j : nat) if (keep.size() < 3 && !keep.contains(j)) keep.add(j);
        for (int i = eyes.size() - 1; i >= 0 && keep.size() < 3; i--) if (!keep.contains(eyes.get(i))) keep.add(eyes.get(i));
        return keep;
    }

    static List<String> naturalRareJutsu(RegistryAccess access, ShinobiData d) {
        List<String> out = new ArrayList<>();
        Optional<RareDef> rd = SpRegistries.rare(access, d.rare);
        if (rd.isEmpty()) return out;
        List<RareDef.Stage> st = rd.get().stages();
        for (int i = 0; i < st.size() && i <= d.rareStage; i++) out.addAll(st.get(i).jutsu());
        if (out.size() <= 3) return out;
        // more than three: keep the first stage's jutsu (the eyes stay on the bar), then the newest
        List<String> keep = new ArrayList<>(st.get(0).jutsu());
        for (int i = out.size() - 1; i >= 0 && keep.size() < 3; i--) if (!keep.contains(out.get(i))) keep.add(keep.size() > 0 ? 1 : 0, out.get(i));
        return keep.subList(0, Math.min(3, keep.size()));
    }

    /** Why a jutsu cannot be learned yet, or null when it can. Lang keys: shinobipath.learn.&lt;reason&gt;. */
    @Nullable
    public static String learnBlock(RegistryAccess access, ShinobiData d, JutsuDef j) {
        if (d.testMode) return null;
        if (d.level < j.rankReq().unlockLevel()) return "level";
        if (j.elemental() && !d.hasElement(j.element())) return "element";
        if (d.eff(Stat.CONTROL) < j.requires().control()) return "control";
        if (d.eff(Stat.NINJUTSU) < j.requires().ninjutsu()) return "ninjutsu";
        for (var e : j.requires().masteryTier().entrySet()) {
            if (Mastery.tier(d, e.getKey()) < e.getValue()) return "mastery";
        }
        if (j.isRare() && com.tylermessick.shinobipath.rare.EyeTransplant.grants(access, d, j)) {
            // a transplanted eye: its stage follows your rank
        } else if (j.isRare()) {
            if (j.requires().rare().isEmpty() || d.rare == null || !d.rare.getPath().equals(j.requires().rare().get())) return "rare";
            // rare_stage in data counts stages from 1; rareStage is the 0-based index of the highest unlocked stage
            if (d.rareStage + 1 < j.requires().rareStage()) return "stage";
        }
        if (j.tags().contains("strong_fist") && !d.styles.contains("strong_fist")) return "style";
        if (j.tags().contains("puppet") && !d.hints.contains("path:puppet")) return "puppet";
        if (j.tags().stream().anyMatch(t -> t.startsWith("bijuu_")) && !j.tags().contains("bijuu_" + d.bijuu)) return "bijuu";
        for (String t : j.tags()) {
            if (t.startsWith("bond_") && d.bijuuBond < Integer.parseInt(t.substring(5))) return "bond";
            if (t.equals("summoning") && d.contract.isEmpty()) return "contract";
            if (t.equals("curse_mark") && d.curseMark < 1) return "curse_mark";
            if (t.equals("curse_2") && d.curseMark < 2) return "curse_mark_2";
            if (t.startsWith("mangekyo_") && !d.hasMangekyo(t.substring(9))) return "mangekyo";
            if (t.equals("sage_any") ? d.sage.isEmpty() : t.startsWith("sage_") && !t.substring(5).equals(d.sage)) return "sage";
            if (t.equals("six_paths") && !d.sixPaths) return "six_paths";
            if (t.equals("karma") && !d.karma) return "karma";
        }
        if (!com.tylermessick.shinobipath.core.Versions.live(j.version())) return "version";
        return null;
    }

    /** True when the player knows the jutsu (rare jutsu are known through the ability's stages). */
    public static boolean knows(RegistryAccess access, ShinobiData d, JutsuDef j) {
        if (d.testMode) return true;
        if (j.isRare()) return rareUnlocked(access, d).contains(j.id());
        for (String t : j.tags()) if (t.startsWith("bijuu_") || t.equals("curse_mark") || t.startsWith("mangekyo_") || t.startsWith("sage_") || t.equals("six_paths") || t.equals("karma")) return learnBlock(access, d, j) == null;
        return d.learned.contains(j.id());
    }

    public static int tier(ShinobiData d, JutsuDef j) {
        return Mastery.tier(d, j.id());
    }

    /**
     * Chakra cost: base x (1 - 0.5% per Chakra Control point) x mastery cost cut, x1.3 for an element past your third.
     */
    public static float cost(ShinobiData d, JutsuDef j) {
        float c = j.cost().chakra() * (1f - 0.005f * Math.min(100f, d.eff(Stat.CONTROL))) * Mastery.costMult(tier(d, j));
        if (j.elemental()) {
            int idx = d.elements.indexOf(j.element());
            if (idx >= 3) c *= 1.3f;
        }
        c *= com.tylermessick.shinobipath.rare.EyeTransplant.costMult(d, j, false);
        c *= com.tylermessick.shinobipath.core.Perks.cut(com.tylermessick.shinobipath.core.Perks.scoped(d, "cost", j));
        return Math.max(0f, c);
    }

    /** Chakra drained per tick by a channel or toggle jutsu. */
    public static float drainPerTick(ShinobiData d, JutsuDef j) {
        return j.cost().chakraPerS() * Mastery.costMult(tier(d, j)) / 20f * com.tylermessick.shinobipath.rare.EyeTransplant.costMult(d, j, true)
                * com.tylermessick.shinobipath.core.Perks.cut(com.tylermessick.shinobipath.core.Perks.scoped(d, "cost", j));
    }

    public static int cooldown(ShinobiData d, JutsuDef j) {
        // Fuinjutsu: -0.2% cooldown per point (up to 20%); tree cooldown nodes
        float fuin = 1f - 0.002f * Math.min(100f, d.eff(Stat.FUINJUTSU));
        return Math.round(j.cooldownT() * Mastery.cooldownMult(tier(d, j)) * fuin
                * com.tylermessick.shinobipath.core.Perks.cut(com.tylermessick.shinobipath.core.Perks.scoped(d, "cd", j)));
    }

    /**
     * Hand-sign time in ticks: novice time at tier 0 down to master time at tier 4, minus up to 30% from Chakra Control.
     * Zero once the jutsu is signless at this tier.
     */
    public static int signTicks(ShinobiData d, JutsuDef j) {
        int t = tier(d, j);
        if (j.signs().isEmpty() || t >= j.signlessTier()) return 0;
        float f = t / (float) Mastery.MASTER;
        float ticks = j.signNovice() + (j.signMaster() - j.signNovice()) * f;
        ticks *= 1f - 0.3f * Math.min(100f, d.eff(Stat.CONTROL)) / 100f;
        ticks *= com.tylermessick.shinobipath.core.Perks.cut(com.tylermessick.shinobipath.core.Perks.scoped(d, "signs", j));
        return Math.max(2, Math.round(ticks));
    }

    /** Damage multiplier from mastery and Ninjutsu (+1.5% per point) and the Hidden Leaf fire bonus. */
    public static float powerMult(ShinobiData d, JutsuDef j) {
        float m = Mastery.power(tier(d, j));
        if ("taijutsu".equals(j.category())) m *= 1f + 0.015f * d.eff(Stat.TAIJUTSU);
        else if ("genjutsu".equals(j.category())) m *= 1f + 0.015f * d.eff(Stat.GENJUTSU);
        else m *= 1f + 0.015f * d.eff(Stat.NINJUTSU);
        m *= com.tylermessick.shinobipath.core.Perks.power(d, j);
        if (j.elemental() && j.element() == homeElement(d.village)) m *= 1.10f;
        if ("taijutsu".equals(j.category()) && "cloud".equals(d.village)) m *= 1.10f;
        return m;
    }

    /** Each great village's home nature (+10% to jutsu of it for its registered shinobi). */
    public static Element homeElement(String village) {
        return switch (village) {
            case "leaf" -> Element.FIRE;
            case "sand" -> Element.WIND;
            case "mist" -> Element.WATER;
            case "cloud" -> Element.LIGHTNING;
            case "stone" -> Element.EARTH;
            default -> Element.NONE;
        };
    }

    /** Range multiplier from Ninjutsu (+1.5% per point, capped at +60%). */
    public static float rangeMult(ShinobiData d) {
        return 1f + Math.min(0.6f, 0.015f * d.eff(Stat.NINJUTSU));
    }

    /** Clip name from an anim id: "shinobipath:fire_ball" -> "fire_ball". */
    public static String clipName(String animId) {
        String p = animId.contains(":") ? animId.substring(animId.indexOf(':') + 1) : animId;
        return p.startsWith("biped/") ? p.substring(6) : p;
    }

    @Nullable
    public static JjkAnimations.Clip clip(JutsuDef j, boolean hold) {
        String id = hold && j.anim().hold().isPresent() ? j.anim().hold().get() : j.anim().cast();
        return JjkAnimations.clip(clipName(id));
    }

    // ---------------------------------------------------------------- sounds

    @Nullable
    public static Holder<SoundEvent> sound(String id) {
        if (id == null || id.isEmpty()) return null;
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return null;
        Optional<Holder.Reference<SoundEvent>> reg = BuiltInRegistries.SOUND_EVENT.getHolder(rl);
        if (reg.isPresent()) return reg.get();
        return Holder.direct(SoundEvent.createVariableRangeEvent(rl));
    }

    public static void play(Level level, Vec3 pos, String id, float volume, float pitch) {
        Holder<SoundEvent> s = sound(id);
        if (s == null || level.isClientSide) return;
        level.playSeededSound(null, pos.x, pos.y, pos.z, s, SoundSource.PLAYERS, volume, pitch, level.random.nextLong());
    }

    public static void play(Entity at, String id, float volume, float pitch) {
        play(at.level(), at.position().add(0, at.getBbHeight() * 0.6, 0), id, volume, pitch);
    }
}
