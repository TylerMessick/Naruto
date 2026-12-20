package com.tylermessick.shinobipath.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import com.tylermessick.shinobipath.invasion.Summon;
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
}
