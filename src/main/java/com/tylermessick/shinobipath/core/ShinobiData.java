package com.tylermessick.shinobipath.core;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * All player state (GDD: Code architecture, ShinobiData attachment): chakra, stats, rank, XP, elements, rare ability,
 * mastery, loadouts. Saved with the player, copied on death, synced to the owner on change. Tick fields hold level game
 * time (long) so they survive restarts. Save data carries a schema version so older data migrates on load.
 */
public final class ShinobiData implements INBTSerializable<CompoundTag> {
    public static final int SCHEMA = 1;
    public static final int PRESETS = 5;
    public static final int MAX_SLOTS = 10;
    public static final int RARE_SLOTS = 3;

    public Rank rank = Rank.ACADEMY;
    public int level = 1;
    public long xp;
    public int statPoints;
    public final EnumMap<Stat, Integer> stats = new EnumMap<>(Stat.class);
    /** Respec (Memory Scroll) already used at this rank. */
    public boolean respecUsed;

    public float chakra = 100;
    /** Picked elements in order: primary (Genin), second (Chunin), third (Jonin), then extras up to all five by Kage. */
    public final List<Element> elements = new ArrayList<>();
    /** Element the Chakra Paper hinted at (first test), or NONE before the test. */
    public Element affinity = Element.NONE;

    @Nullable public ResourceLocation rare;
    public int rareStage;
    public boolean rareRolled;

    /** Learned jutsu ids (bare ids like "great_fireball"). */
    public final Set<String> learned = new LinkedHashSet<>();
    /** Mastery XP per jutsu id. */
    public final Map<String, Integer> mastery = new HashMap<>();
    /** Five loadout presets of up to ten jutsu ids ("" = empty slot). */
    public final String[][] presets = new String[PRESETS][MAX_SLOTS];
    public int preset;
    public long presetSwapReady;

    public final Map<String, Long> cooldowns = new HashMap<>();
    public long exhaustedUntil;
    public long lastCombatTick = Long.MIN_VALUE / 2;
    public long substitutionReady;
    public long dashReady;
    /** Taijutsu style id ("academy_basics", "strong_fist"). */
    public String style = "academy_basics";
    /** The jutsu a two-tomoe Sharingan last copied ("" for none). */
    public String copied = "";
    /** Summoning contract signed (toad, snake, ninken) or "". */
    public String contract = "";
    /** Faction: "" (village shinobi), "anbu" or "rogue". */
    public String faction = "";
    /** Bijuu sealed in this shinobi ("" for none) and the bond with it (0 sealed, 1 cloak, 2 full beast). */
    public String bijuu = "";
    public int bijuuBond;
    /** Curse Mark stage (0 none). */
    public int curseMark;
    /** Mangekyo powers awakened (comma list: amaterasu, tsukuyomi, susanoo, kagutsuchi), "" for none. */
    public String mangekyo = "";
    /** Transplanted dojutsu (rare ids, at most two): their jutsu are usable on top of your own rare, at a higher chakra cost. */
    public final List<String> implants = new ArrayList<>();
    /** Guide hints already shown (they unlock Handbook pages). */
    public final java.util.Set<String> hints = new java.util.LinkedHashSet<>();
    /** Skill-tree nodes picked (Perks). */
    public final java.util.Set<String> perks = new java.util.LinkedHashSet<>();
    /** Eyesight 0..100: Mangekyo use wears it down; low eyesight blurs the screen. */
    public float eyesight = 100;
    /** Sage Mode trained ("toad") and stored natural energy 0..100+ (past 100 you start turning to stone). */
    public String sage = "";
    public float nature;
    /** Akatsuki ring held ("" for none). */
    public String ring = "";
    /** Flying Thunder God marks (block positions, as longs). */
    public final java.util.List<Long> marks = new java.util.ArrayList<>();
    /** Chakra stored in the Strength of a Hundred Seal (0 to 100). */
    public float sealStore;
    /** Area the player stands in, set by the server each second ("rain" in the Rain Village); synced for weather. */
    public String zone = "";
    /** Kage title held ("" or a village id). */
    public String kage = "";
    /** 0.8: a member of the Allied Shinobi Forces (the war arc). */
    public boolean allied;
    /** 1.0: holds Six Paths Sage Mode (one per server). */
    public boolean sixPaths;
    /** 1.1: carries the Karma seal (taken from the Hollow Heir). */
    public boolean karma;
    /** Test mode (on in creative, or pinned with /shinobi test on): every jutsu usable, no chakra, cooldowns or unlocks. */
    public boolean testMode, testPinned;
    /** Elements, styles and loadouts from before test mode, put back when it ends (test mode is a sandbox). */
    @javax.annotation.Nullable public CompoundTag testBackup;
    /** Ranked arena rating and the season it belongs to. */
    public int arenaElo = 1000, arenaSeason, arenaWins;
    /** Bosses this player has beaten (role ids): echoes Impure World Reincarnation can raise. */
    public final Set<String> echoes = new LinkedHashSet<>();

    /** The Eternal Mangekyo: no eyesight cost. */
    public boolean eternal() { return hasMangekyo("eternal"); }
    public final Set<String> styles = new LinkedHashSet<>(List.of("academy_basics"));

    public long ryo = 100;
    /** Training flags: tree climbing (Genin) and water walking (Chunin) are learned by training. */
    public boolean treeWalk, waterWalk;
    /** Village id ("hidden_leaf"), or empty when not registered. */
    public String village = "";
    public int duelElo = 1000;
    public int missionsDone;
    /** Exam progress flags for the current rank's exam (bit set, meaning per exam). */
    public int examFlags;

    // transient: client and server state that is never saved
    public transient boolean ninjaMode;
    public transient boolean charging;
    public transient float sentChakra = Float.NaN;
    public transient int sentHash;

    public ShinobiData() {
        for (Stat s : Stat.values()) stats.put(s, 0);
        for (String[] p : presets) java.util.Arrays.fill(p, "");
    }

    public int stat(Stat s) {
        return stats.getOrDefault(s, 0);
    }

    public float eff(Stat s) {
        return Stat.effective(stat(s));
    }

    public boolean exhausted(long now) {
        return !testMode && exhaustedUntil > now;
    }

    public boolean inCombat(long now) {
        return now - lastCombatTick < 100;
    }

    public Element primary() {
        return elements.isEmpty() ? Element.NONE : elements.get(0);
    }

    public boolean hasElement(Element e) {
        return e == Element.NONE || elements.contains(e);
    }

    /** How many elements this rank allows (Genin 1, Chunin 2, Jonin/ANBU 3, Sannin 4, Kage 5). */
    public int elementSlots() {
        if (testMode) return 5;
        return switch (rank) {
            case ACADEMY -> 0;
            case GENIN -> 1;
            case CHUNIN -> 2;
            case JONIN, ANBU -> 3;
            case SANNIN -> 4;
            case KAGE -> 5;
        };
    }

    public String[] loadout() {
        return presets[Math.floorMod(preset, PRESETS)];
    }

    public int slots() {
        return testMode ? MAX_SLOTS : rank.slots;
    }

    public int masteryXp(String id) {
        return mastery.getOrDefault(id, 0);
    }

    public void reset() {
        deserializeNBT(null, new CompoundTag());
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag t = new CompoundTag();
        t.putInt("schema", SCHEMA);
        t.putString("rank", rank.key());
        t.putInt("level", level);
        t.putBoolean("levelTrack", true);
        t.putLong("xp", xp);
        t.putInt("statPoints", statPoints);
        CompoundTag st = new CompoundTag();
        stats.forEach((k, v) -> st.putInt(k.key(), v));
        t.put("stats", st);
        t.putBoolean("respecUsed", respecUsed);
        t.putFloat("chakra", chakra);
        ListTag el = new ListTag();
        for (Element e : elements) el.add(StringTag.valueOf(e.key()));
        t.put("elements", el);
        t.putString("affinity", affinity.key());
        if (rare != null) t.putString("rare", rare.toString());
        t.putInt("rareStage", rareStage);
        t.putBoolean("rareRolled", rareRolled);
        ListTag ln = new ListTag();
        for (String s : learned) ln.add(StringTag.valueOf(s));
        t.put("learned", ln);
        CompoundTag ms = new CompoundTag();
        mastery.forEach(ms::putInt);
        t.put("mastery", ms);
        ListTag ps = new ListTag();
        for (String[] p : presets) {
            ListTag l = new ListTag();
            for (String s : p) l.add(StringTag.valueOf(s == null ? "" : s));
            ps.add(l);
        }
        t.put("presets", ps);
        t.putInt("preset", preset);
        CompoundTag cd = new CompoundTag();
        cooldowns.forEach(cd::putLong);
        t.put("cooldowns", cd);
        t.putLong("exhaustedUntil", exhaustedUntil);
        t.putLong("lastCombatTick", lastCombatTick);
        t.putLong("substitutionReady", substitutionReady);
        t.putLong("dashReady", dashReady);
        t.putString("style", style);
        t.putString("copied", copied);
        t.putString("contract", contract);
        t.putString("faction", faction);
        t.putString("bijuu", bijuu);
        t.putInt("bijuuBond", bijuuBond);
        t.putInt("curseMark", curseMark);
        t.putString("mangekyo", mangekyo);
        t.putFloat("eyesight", eyesight);
        ListTag imp = new ListTag();
        for (String s : implants) imp.add(StringTag.valueOf(s));
        t.put("implants", imp);
        ListTag hl = new ListTag();
        for (String s : hints) hl.add(StringTag.valueOf(s));
        t.put("hints", hl);
        ListTag pk = new ListTag();
        for (String s : perks) pk.add(StringTag.valueOf(s));
        t.put("perks", pk);
        t.putString("sage", sage);
        t.putFloat("nature", nature);
        t.putString("ring", ring);
        t.putLongArray("marks", marks.stream().mapToLong(Long::longValue).toArray());
        t.putFloat("sealStore", sealStore);
        t.putString("zone", zone);
        t.putString("kage", kage);
        t.putBoolean("allied", allied);
        t.putBoolean("sixPaths", sixPaths);
        t.putBoolean("karma", karma);
        t.putBoolean("testMode", testMode);
        if (testBackup != null) t.put("testBackup", testBackup.copy());
        t.putBoolean("testPinned", testPinned);
        t.putInt("arenaElo", arenaElo);
        t.putInt("arenaSeason", arenaSeason);
        t.putInt("arenaWins", arenaWins);
        ListTag ec = new ListTag();
        for (String s2 : echoes) ec.add(StringTag.valueOf(s2));
        t.put("echoes", ec);
        ListTag sl = new ListTag();
        for (String s : styles) sl.add(StringTag.valueOf(s));
        t.put("styles", sl);
        t.putLong("ryo", ryo);
        t.putBoolean("treeWalk", treeWalk);
        t.putBoolean("waterWalk", waterWalk);
        t.putString("village", village);
        t.putInt("duelElo", duelElo);
        t.putInt("missionsDone", missionsDone);
        t.putInt("examFlags", examFlags);
        t.putBoolean("ninjaMode", ninjaMode);
        t.putBoolean("charging", charging);
        return t;
    }

    @Override
    public void deserializeNBT(@Nullable HolderLookup.Provider provider, CompoundTag t) {
        boolean fresh = !t.contains("schema");
        rank = t.contains("rank") ? Rank.byName(t.getString("rank")) : Rank.ACADEMY;
        level = Math.max(1, t.contains("level") ? t.getInt("level") : 1);
        // 1.3: levels became one 1-60 track; a save from before holds the level inside the rank
        if (t.contains("level") && !t.getBoolean("levelTrack")) level = Math.min(Rank.LEVEL_CAP, rank.tier() * 10 + level);
        level = Math.min(Rank.LEVEL_CAP, level);
        xp = t.getLong("xp");
        statPoints = t.getInt("statPoints");
        CompoundTag st = t.getCompound("stats");
        for (Stat s : Stat.values()) stats.put(s, Math.max(0, st.getInt(s.key())));
        respecUsed = t.getBoolean("respecUsed");
        chakra = fresh ? 100 : t.getFloat("chakra");
        elements.clear();
        for (Tag e : t.getList("elements", Tag.TAG_STRING)) {
            Element el = Element.byName(e.getAsString());
            if (el.isBase() && !elements.contains(el)) elements.add(el);
        }
        affinity = Element.byName(t.getString("affinity"));
        rare = t.contains("rare") ? ResourceLocation.tryParse(t.getString("rare")) : null;
        rareStage = t.getInt("rareStage");
        rareRolled = t.getBoolean("rareRolled");
        learned.clear();
        for (Tag s : t.getList("learned", Tag.TAG_STRING)) learned.add(s.getAsString());
        mastery.clear();
        CompoundTag ms = t.getCompound("mastery");
        for (String k : ms.getAllKeys()) mastery.put(k, ms.getInt(k));
        ListTag ps = t.getList("presets", Tag.TAG_LIST);
        for (int i = 0; i < PRESETS; i++) {
            java.util.Arrays.fill(presets[i], "");
            if (i < ps.size()) {
                ListTag l = (ListTag) ps.get(i);
                for (int j = 0; j < MAX_SLOTS && j < l.size(); j++) presets[i][j] = l.getString(j);
            }
        }
        preset = Math.floorMod(t.getInt("preset"), PRESETS);
        cooldowns.clear();
        CompoundTag cd = t.getCompound("cooldowns");
        for (String k : cd.getAllKeys()) cooldowns.put(k, cd.getLong(k));
        exhaustedUntil = t.getLong("exhaustedUntil");
        lastCombatTick = t.contains("lastCombatTick") ? t.getLong("lastCombatTick") : Long.MIN_VALUE / 2;
        substitutionReady = t.getLong("substitutionReady");
        dashReady = t.getLong("dashReady");
        style = t.contains("style") ? t.getString("style") : "academy_basics";
        copied = t.getString("copied");
        contract = t.getString("contract");
        faction = t.getString("faction");
        bijuu = t.getString("bijuu");
        bijuuBond = t.getInt("bijuuBond");
        curseMark = t.getInt("curseMark");
        mangekyo = t.getString("mangekyo");
        eyesight = t.contains("eyesight") ? t.getFloat("eyesight") : 100;
        implants.clear();
        for (Tag s : t.getList("implants", Tag.TAG_STRING)) implants.add(s.getAsString());
        hints.clear();
        for (Tag s : t.getList("hints", Tag.TAG_STRING)) hints.add(s.getAsString());
        perks.clear();
        for (Tag s : t.getList("perks", Tag.TAG_STRING)) perks.add(s.getAsString());
        sage = t.getString("sage");
        nature = t.getFloat("nature");
        ring = t.getString("ring");
        marks.clear();
        for (long m : t.getLongArray("marks")) marks.add(m);
        sealStore = t.getFloat("sealStore");
        zone = t.getString("zone");
        kage = t.getString("kage");
        allied = t.getBoolean("allied");
        sixPaths = t.getBoolean("sixPaths");
        karma = t.getBoolean("karma");
        testMode = t.getBoolean("testMode");
        testBackup = t.contains("testBackup") ? t.getCompound("testBackup").copy() : null;
        testPinned = t.getBoolean("testPinned");
        arenaElo = t.contains("arenaElo") ? t.getInt("arenaElo") : 1000;
        arenaSeason = t.getInt("arenaSeason");
        arenaWins = t.getInt("arenaWins");
        echoes.clear();
        for (Tag s2 : t.getList("echoes", Tag.TAG_STRING)) echoes.add(s2.getAsString());
        styles.clear();
        for (Tag s : t.getList("styles", Tag.TAG_STRING)) styles.add(s.getAsString());
        if (styles.isEmpty()) styles.add("academy_basics");
        ryo = fresh ? 100 : t.getLong("ryo");
        treeWalk = t.getBoolean("treeWalk");
        waterWalk = t.getBoolean("waterWalk");
        village = t.getString("village");
        duelElo = t.contains("duelElo") ? t.getInt("duelElo") : 1000;
        missionsDone = t.getInt("missionsDone");
        examFlags = t.getInt("examFlags");
        ninjaMode = t.getBoolean("ninjaMode");
        charging = t.getBoolean("charging");
        if (fresh) {
            // every new ninja starts knowing the three Academy jutsu, slotted in the first preset
            learned.add("clone_jutsu");
            learned.add("transformation");
            presets[0][0] = "clone_jutsu";
            presets[0][1] = "transformation";
        }
    }

    public boolean hasMangekyo(String power) { return !mangekyo.isEmpty() && java.util.Arrays.asList(mangekyo.split(",")).contains(power); }

    /** Hash of everything the HUD shows except chakra, so the server resyncs when any of it changes. */
    public int visibleHash(long now) {
        int h = rank.ordinal();
        h = h * 31 + Math.round(eyesight) + Math.round(nature) * 1000 + mangekyo.hashCode() + implants.hashCode() * 17 + hints.size() * 7919 + perks.hashCode() * 13 + sage.hashCode() + ring.hashCode();
        h = h * 31 + marks.hashCode() + Math.round(sealStore) + zone.hashCode() + kage.hashCode() + (allied ? 13 : 0) + (sixPaths ? 17 : 0) + (karma ? 19 : 0) + arenaElo + arenaWins * 7 + echoes.hashCode();
        h = h * 31 + level;
        h = h * 31 + Long.hashCode(xp);
        h = h * 31 + statPoints + stats.hashCode();
        h = h * 31 + elements.hashCode() + affinity.ordinal();
        h = h * 31 + (rare == null ? 0 : rare.hashCode()) + rareStage * 7 + (rareRolled ? 1 : 0);
        h = h * 31 + learned.hashCode() + mastery.hashCode();
        h = h * 31 + java.util.Arrays.deepHashCode(presets) + preset;
        h = h * 31 + cooldowns.hashCode();
        h = h * 31 + (exhausted(now) ? 1 : 0) + (inCombat(now) ? 2 : 0) + (charging ? 4 : 0) + (ninjaMode ? 8 : 0);
        h = h * 31 + style.hashCode() + styles.hashCode();
        h = h * 31 + Long.hashCode(ryo) + (treeWalk ? 1 : 0) + (waterWalk ? 2 : 0) + village.hashCode();
        h = h * 31 + missionsDone * 3 + examFlags + duelElo;
        return h;
    }

    private static final String[] SANDBOX = {"elements", "styles", "presets", "preset"};

    /** Entering test mode: remembers what test mode may change. */
    public void beginTest() {
        CompoundTag all = serializeNBT(null), b = new CompoundTag();
        for (String k : SANDBOX) if (all.contains(k)) b.put(k, all.get(k).copy());
        testBackup = b;
    }

    /** Leaving test mode: puts elements, styles and loadouts back as they were before it. */
    public void endTest() {
        if (testBackup == null) return;
        CompoundTag all = serializeNBT(null);
        for (String k : SANDBOX) if (testBackup.contains(k)) all.put(k, testBackup.get(k).copy());
        all.remove("testBackup");
        all.putBoolean("testMode", false);
        deserializeNBT(null, all);
        testBackup = null;
    }
}
