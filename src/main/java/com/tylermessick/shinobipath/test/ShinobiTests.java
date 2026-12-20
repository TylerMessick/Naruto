package com.tylermessick.shinobipath.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import com.tylermessick.shinobipath.invasion.Bijuu;
import com.tylermessick.shinobipath.invasion.Summon;
import com.tylermessick.shinobipath.village.NinjaFoe;
import com.tylermessick.shinobipath.village.Role;
import com.tylermessick.shinobipath.village.VillageReg;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import com.tylermessick.shinobipath.move.Executors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** CI checks: every jutsu is wired end to end, and every summon can be put in a world and tick. */
@GameTestHolder(ShinobiPath.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShinobiTests {
    private ShinobiTests() {}

    private static JsonObject lang() {
        try (InputStream in = ShinobiTests.class.getResourceAsStream("/assets/shinobipath/lang/en_us.json")) {
            if (in == null) return new JsonObject();
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            return new JsonObject();
        }
    }

    private static boolean resource(String path) {
        try (InputStream in = ShinobiTests.class.getResourceAsStream(path)) {
            return in != null;
        } catch (Exception e) {
            return false;
        }
    }

    private static void report(GameTestHelper h, String what, List<String> bad) {
        if (bad.isEmpty()) {
            h.succeed();
            return;
        }
        String head = String.join(", ", bad.subList(0, Math.min(12, bad.size())));
        h.fail(what + " (" + bad.size() + "): " + head);
    }

    @GameTest(template = "empty")
    public static void jutsuWired(GameTestHelper h) {
        Registry<JutsuDef> reg = h.getLevel().registryAccess().registryOrThrow(SpRegistries.JUTSU);
        JsonObject lang = lang();
        List<String> bad = new ArrayList<>();
        if (reg.size() < 100) bad.add("only " + reg.size() + " jutsu loaded");
        for (JutsuDef j : reg) {
            String id = j.id();
            if (!Executors.exists(j.executor())) bad.add(id + ": no executor " + j.executor());
            else if (Executors.isPlaceholder(j.executor())) bad.add(id + ": placeholder executor");
            if (!lang.has("jutsu.shinobipath." + id)) bad.add(id + ": no name");
            if (!lang.has("jutsu.shinobipath." + id + ".desc")) bad.add(id + ": no description");
            if (!resource("/assets/shinobipath/textures/gui/jutsu/" + id + ".png")) bad.add(id + ": no icon");
        }
        report(h, "jutsu not wired", bad);
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void summonsTick(GameTestHelper h) {
        List<Entity> spawned = new ArrayList<>();
        List<String> bad = new ArrayList<>();
        BlockPos at = new BlockPos(1, 2, 1);
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (!ShinobiPath.MOD_ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace())) continue;
            Entity e = type.create(h.getLevel());
            if (!(e instanceof Summon)) {
                if (e != null) e.discard();
                continue;
            }
            BlockPos abs = h.absolutePos(at);
            e.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
            if (!h.getLevel().addFreshEntity(e)) bad.add(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath() + ": refused");
            else spawned.add(e);
        }
        if (spawned.isEmpty()) bad.add("no summon types found");
        h.runAfterDelay(60, () -> {
            for (Entity e : spawned) e.discard();
            report(h, "summons failed", bad);
        });
    }

    /** A target that can take every hit: bosses run their whole kit on it without killing it.
     *  A mob, not a mock player: Epic Fight refuses to sync to the mock player's fake connection. */
    private static Mob target(GameTestHelper h) {
        Mob p = EntityType.IRON_GOLEM.create(h.getLevel());
        BlockPos abs = h.absolutePos(new BlockPos(1, 2, 1));
        p.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
        p.setNoAi(true);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 60, 10, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 60, 10, false, false));
        h.getLevel().addFreshEntity(p);
        return p;
    }

    private static void fight(GameTestHelper h, List<Mob> foes, Mob p, int ticks, String what) {
        List<String> bad = new ArrayList<>();
        if (foes.isEmpty()) bad.add("nothing spawned");
        h.runAfterDelay(ticks, () -> {
            for (Mob m : foes) m.discard();
            p.discard();
            report(h, what, bad);
        });
    }

    /** Every foe role, bosses included, fights for ten seconds. A crash anywhere in their kits fails CI. */
    @GameTest(template = "empty", timeoutTicks = 400, batch = "foes")
    public static void foesFight(GameTestHelper h) {
        Mob p = target(h);
        List<Mob> foes = new ArrayList<>();
        int k = 0;
        for (Role r : Role.values()) {
            if (!r.foe) continue;
            NinjaFoe f = (r == Role.SOUND || r == Role.PUPPETEER || r == Role.SAND_SHINOBI ? VillageReg.ROGUE_NINJA : VillageReg.SHINOBI).get().create(h.getLevel());
            if (f == null) continue;
            f.setup(r, 0, 5);
            BlockPos abs = h.absolutePos(new BlockPos(k % 3, 2, (k / 3) % 3));
            f.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
            f.setTarget(p);
            h.getLevel().addFreshEntity(f);
            foes.add(f);
            k++;
        }
        fight(h, foes, p, 200, "foes failed");
    }

    /** Every boss role starts at low health, so its late phases (sheds, summons, stage changes) all fire at once. */
    @GameTest(template = "empty", timeoutTicks = 400, batch = "late_phases")
    public static void bossLatePhases(GameTestHelper h) {
        Mob p = target(h);
        List<Mob> foes = new ArrayList<>();
        int k = 0;
        for (Role r : Role.values()) {
            if (!r.foe || !r.boss()) continue;
            NinjaFoe f = (r == Role.SOUND || r == Role.PUPPETEER || r == Role.SAND_SHINOBI ? VillageReg.ROGUE_NINJA : VillageReg.SHINOBI).get().create(h.getLevel());
            if (f == null) continue;
            f.setup(r, 0, 5);
            BlockPos abs = h.absolutePos(new BlockPos(k % 3, 2, (k / 3) % 3));
            f.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
            f.setTarget(p);
            h.getLevel().addFreshEntity(f);
            f.setHealth(f.getMaxHealth() * 0.15f);
            foes.add(f);
            k++;
        }
        h.runAfterDelay(200, () -> {
            for (Entity e : h.getLevel().getEntitiesOfClass(Entity.class, p.getBoundingBox().inflate(48), e -> e instanceof Mob && e != p)) e.discard();
            for (Mob m : foes) m.discard();
            p.discard();
            report(h, "late phases failed", foes.isEmpty() ? List.of("no bosses") : List.of());
        });
    }

    /** Every tailed beast and the Ten-Tails fight for ten seconds. */
    @GameTest(template = "empty", timeoutTicks = 400, batch = "beasts")
    public static void beastsFight(GameTestHelper h) {
        Mob p = target(h);
        List<Mob> foes = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (!ShinobiPath.MOD_ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace())) continue;
            Entity e = type.create(h.getLevel());
            if (!(e instanceof Bijuu b)) {
                if (e != null) e.discard();
                continue;
            }
            BlockPos abs = h.absolutePos(new BlockPos(1, 2, 1));
            b.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
            b.setTarget(p);
            h.getLevel().addFreshEntity(b);
            foes.add(b);
        }
        fight(h, foes, p, 200, "beasts failed");
    }
    /** Every boss in Hard Mode: the extra jutsu each named rogue gets in Hard Mode cast without errors. */
    @GameTest(template = "empty", timeoutTicks = 400, batch = "hard")
    public static void hardBossesFight(GameTestHelper h) {
        Mob p = target(h);
        List<Mob> foes = new ArrayList<>();
        int k = 0;
        for (Role r : Role.values()) {
            if (!r.foe || !r.boss() || r == Role.EMPRESS) continue;
            NinjaFoe f = VillageReg.SHINOBI.get().create(h.getLevel());
            if (f == null) continue;
            f.setup(r, 0, 5);
            BlockPos abs = h.absolutePos(new BlockPos(k % 3, 2, (k / 3) % 3));
            f.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
            f.setTarget(p);
            h.getLevel().addFreshEntity(f);
            f.makeHard();
            foes.add(f);
            k++;
        }
        fight(h, foes, p, 200, "hard bosses failed");
    }

    /** The Crow's Totsuka Blade thrusts and seals without errors, and elemental natures read right. */
    @GameTest(template = "empty", timeoutTicks = 120, batch = "hard")
    public static void totsukaAndNature(GameTestHelper h) {
        Mob p = target(h);
        NinjaFoe crow = VillageReg.SHINOBI.get().create(h.getLevel());
        NinjaFoe sword = VillageReg.SHINOBI.get().create(h.getLevel());
        List<String> bad = new ArrayList<>();
        if (crow == null || sword == null) { h.fail("no foe"); return; }
        crow.setup(Role.CROW, 0, 5);
        sword.setup(Role.SWORDSMAN, 0, 5);
        BlockPos abs = h.absolutePos(new BlockPos(1, 2, 2));
        crow.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 3.5, 180, 0);
        sword.moveTo(abs.getX() + 2.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
        crow.setNoAi(true);
        sword.setNoAi(true);
        h.getLevel().addFreshEntity(crow);
        h.getLevel().addFreshEntity(sword);
        if (com.tylermessick.shinobipath.move.Hit.nature(sword) != com.tylermessick.shinobipath.core.Element.WATER) bad.add("swordsman nature " + com.tylermessick.shinobipath.move.Hit.nature(sword));
        if (com.tylermessick.shinobipath.move.Hit.nature(p) != com.tylermessick.shinobipath.core.Element.NONE) bad.add("golem has a nature");
        com.tylermessick.shinobipath.invasion.AkatsukiFoes.totsuka(h.getLevel(), crow, p);
        h.runAfterDelay(60, () -> {
            crow.discard();
            sword.discard();
            p.discard();
            report(h, "totsuka or nature failed", bad);
        });
    }

    /** Squads: membership, leadership hand-off, the HUD packet round trip and the reward multiplier. */
    @GameTest(template = "empty", timeoutTicks = 100, batch = "screens")
    public static void squadsWork(GameTestHelper h) {
        var server = h.getLevel().getServer();
        java.util.UUID a = java.util.UUID.randomUUID(), b = java.util.UUID.randomUUID(), c = java.util.UUID.randomUUID();
        com.tylermessick.shinobipath.squad.Squads.testPut(server, a, b, c);
        if (!com.tylermessick.shinobipath.squad.Squads.together(server, a, c)) throw new net.minecraft.gametest.framework.GameTestAssertException("squadmates not together");
        if (com.tylermessick.shinobipath.squad.Squads.together(server, a, a)) throw new net.minecraft.gametest.framework.GameTestAssertException("together with self");
        if (com.tylermessick.shinobipath.squad.Squads.members(server, b).size() != 3) throw new net.minecraft.gametest.framework.GameTestAssertException("members");
        com.tylermessick.shinobipath.squad.Squads.testLeave(server, a);
        var left = com.tylermessick.shinobipath.squad.Squads.members(server, b);
        if (left.size() != 2 || !left.get(0).equals(b)) throw new net.minecraft.gametest.framework.GameTestAssertException("leader hand-off " + left);
        com.tylermessick.shinobipath.squad.Squads.testLeave(server, b);
        if (com.tylermessick.shinobipath.squad.Squads.members(server, c).size() != 1) throw new net.minecraft.gametest.framework.GameTestAssertException("squad of one kept");
        var mates = new java.util.ArrayList<com.tylermessick.shinobipath.squad.SquadSync.Mate>();
        for (int i = 0; i < com.tylermessick.shinobipath.squad.Squads.MAX; i++) mates.add(new com.tylermessick.shinobipath.squad.SquadSync.Mate("Shinobi" + i, 15f, 20f, 0.5f, i - 2));
        var buf = io.netty.buffer.Unpooled.buffer();
        com.tylermessick.shinobipath.squad.SquadSync.STREAM_CODEC.encode(buf, new com.tylermessick.shinobipath.squad.SquadSync(mates));
        var back = com.tylermessick.shinobipath.squad.SquadSync.STREAM_CODEC.decode(buf);
        if (!back.mates().equals(mates)) throw new net.minecraft.gametest.framework.GameTestAssertException("squad packet round trip " + back.mates());
        buf.release();
        h.succeed();
    }

    /** An NPC screen listing every jutsu in the game (more than the sensei ever shows) encodes and decodes: a screen too big
     *  for its packet kicks the player who opens it. Real screens for a real player are checked in the client smoke. */
    @GameTest(template = "empty", timeoutTicks = 100, batch = "screens")
    public static void npcScreensFit(GameTestHelper h) {
        List<String> bad = new ArrayList<>();
        try {
            var reg = h.getLevel().registryAccess();
            List<com.tylermessick.shinobipath.net.S2CNpcScreen.Row> rows = new ArrayList<>();
            for (JutsuDef j : reg.registryOrThrow(SpRegistries.JUTSU))
                rows.add(new com.tylermessick.shinobipath.net.S2CNpcScreen.Row(com.tylermessick.shinobipath.gear.JutsuScrollItem.of(j.id()),
                        net.minecraft.network.chat.Component.translatable(j.langKey()), net.minecraft.network.chat.Component.translatable("npc.shinobipath.jutsu_desc", "a", "b"),
                        100, net.minecraft.network.chat.Component.translatable("npc.shinobipath.learn"), true));
            var pkt = new com.tylermessick.shinobipath.net.S2CNpcScreen(1, "sensei", net.minecraft.network.chat.Component.literal("Sensei"), net.minecraft.network.chat.Component.empty(), rows);
            var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), reg);
            com.tylermessick.shinobipath.net.S2CNpcScreen.STREAM_CODEC.encode(buf, pkt);
            int size = buf.writerIndex();
            if (com.tylermessick.shinobipath.net.S2CNpcScreen.STREAM_CODEC.decode(buf).rows().size() != rows.size()) bad.add("rows lost");
            if (size > 1_000_000) bad.add("packet " + size + " bytes");
            buf.release();
        } catch (Throwable t) {
            bad.add(t.toString());
        }
        report(h, "NPC screen packet failed", bad);
    }
}
