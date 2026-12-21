package com.tylermessick.shinobipath.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Actions;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.Element;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Progression;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.core.Stat;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import com.tylermessick.shinobipath.move.CastPipeline;
import com.tylermessick.shinobipath.move.Mastery;
import com.tylermessick.shinobipath.rare.RareRolls;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Arrays;

/**
 * Admin and testing commands (op level 2): /shinobi rank|xp|stat|element|learn|mastery|rare|chakra|cast|reset|info.
 * Normal play never needs them; the CI smoke scene uses them to stage each jutsu.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class ShinobiCommand {
    private ShinobiCommand() {}

    @SubscribeEvent
    static void onRegister(RegisterCommandsEvent e) {
        register(e.getDispatcher());
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("shinobi").requires(s -> s.hasPermission(2))
                .then(Commands.literal("rank").then(Commands.argument("rank", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Rank.values()).map(Rank::key), b))
                        .executes(c -> rank(c, 1))
                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 10)).executes(c -> rank(c, IntegerArgumentType.getInteger(c, "level"))))))
                .then(Commands.literal("xp").then(Commands.argument("n", IntegerArgumentType.integer(1)).executes(c -> {
                    Progression.addXp(self(c), IntegerArgumentType.getInteger(c, "n"));
                    return 1;
                })))
                .then(Commands.literal("stat").then(Commands.argument("stat", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Stat.values()).map(Stat::key), b))
                        .then(Commands.argument("n", IntegerArgumentType.integer(0, 300)).executes(ShinobiCommand::stat))))
                .then(Commands.literal("element").then(Commands.argument("element", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Element.BASE).map(Element::key), b))
                        .executes(ShinobiCommand::element)))
                .then(Commands.literal("learn").then(Commands.argument("jutsu", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(SpRegistries.jutsu(c.getSource().registryAccess()).stream().map(JutsuDef::id), b))
                        .executes(ShinobiCommand::learn)))
                .then(Commands.literal("mastery").then(Commands.argument("jutsu", StringArgumentType.word())
                        .then(Commands.argument("tier", IntegerArgumentType.integer(0, 4)).executes(ShinobiCommand::mastery))))
                .then(Commands.literal("rare").then(Commands.argument("id", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(SpRegistries.rares(c.getSource().registryAccess()).stream().map(r -> r.id()), b))
                        .executes(ShinobiCommand::rare)))
                .then(Commands.literal("contract").then(Commands.argument("animal", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.List.of("toad", "snake", "slug", "ninken", "monkey", "salamander", "clam", "hawk"), b))
                        .executes(c -> {
                    self(c).getData(ModAttachments.SHINOBI).contract = StringArgumentType.getString(c, "animal");
                    com.tylermessick.shinobipath.core.Chakra.sync(self(c), true);
                    return 1;
                })))
                .then(Commands.literal("eyes")
                        .then(Commands.literal("clear").executes(c -> {
                            var ed = self(c).getData(ModAttachments.SHINOBI);
                            for (String id : ed.implants) if (!id.equals("mangekyo")) com.tylermessick.shinobipath.rare.Unique.release(self(c).server, id, self(c).getUUID());
                            if (ed.implants.remove("mangekyo")) ed.mangekyo = "";
                            ed.implants.clear();
                            com.tylermessick.shinobipath.core.Chakra.sync(self(c), true);
                            c.getSource().sendSuccess(() -> Component.translatable("eye.shinobipath.cleared"), false);
                            return 1;
                        })))
                .then(Commands.literal("test")
                        .then(Commands.literal("on").executes(c -> test(c, true)))
                        .then(Commands.literal("off").executes(c -> test(c, false))))
                .then(Commands.literal("bijuu").then(Commands.argument("id", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(com.tylermessick.shinobipath.invasion.BeastKind.values()).map(k -> k.id), b))
                        .executes(c -> {
                            var bd = self(c).getData(ModAttachments.SHINOBI);
                            bd.bijuu = StringArgumentType.getString(c, "id");
                            bd.bijuuBond = 3;
                            com.tylermessick.shinobipath.core.Chakra.sync(self(c), true);
                            return 1;
                        })
                        .then(Commands.argument("bond", IntegerArgumentType.integer(0, 3)).executes(c -> {
                            var bd = self(c).getData(ModAttachments.SHINOBI);
                            bd.bijuu = StringArgumentType.getString(c, "id");
                            bd.bijuuBond = IntegerArgumentType.getInteger(c, "bond");
                            return 1;
                        }))))
                .then(Commands.literal("mangekyo").then(Commands.argument("powers", StringArgumentType.word()).executes(c -> {
                    ShinobiData md = self(c).getData(ModAttachments.SHINOBI);
                    md.mangekyo = StringArgumentType.getString(c, "powers").equals("none") ? "" : StringArgumentType.getString(c, "powers").replace('+', ',');
                    md.eyesight = 100;
                    return 1;
                })))
                .then(Commands.literal("sage").then(Commands.argument("kind", StringArgumentType.word()).then(Commands.argument("nature", IntegerArgumentType.integer(0, 110)).executes(c -> {
                    ShinobiData sd = self(c).getData(ModAttachments.SHINOBI);
                    sd.sage = StringArgumentType.getString(c, "kind").equals("none") ? "" : StringArgumentType.getString(c, "kind");
                    sd.nature = IntegerArgumentType.getInteger(c, "nature");
                    return 1;
                }))))
                .then(Commands.literal("echo").then(Commands.argument("role", StringArgumentType.word()).executes(c -> {
                    self(c).getData(ModAttachments.SHINOBI).echoes.add(StringArgumentType.getString(c, "role"));
                    return 1;
                })))
                .then(Commands.literal("karma").executes(c -> {
                    ServerPlayer sp = self(c);
                    sp.getData(ModAttachments.SHINOBI).karma = true;
                    Chakra.sync(sp, true);
                    return 1;
                }))
                .then(Commands.literal("sixpaths").executes(c -> {
                    ServerPlayer sp = self(c);
                    sp.getData(ModAttachments.SHINOBI).sixPaths = true;
                    Chakra.sync(sp, true);
                    return 1;
                }))
                .then(Commands.literal("warclear").executes(c -> {
                    ServerPlayer sp = self(c);
                    com.tylermessick.shinobipath.move.war.WarExecs08.clear(sp);
                    sp.getData(ModAttachments.SHINOBI).cooldowns.clear();
                    sp.setHealth(sp.getMaxHealth());
                    sp.removeAllEffects();
                    Chakra.sync(sp, true);
                    return 1;
                }))
                .then(Commands.literal("ftgmark").executes(c -> {
                    ServerPlayer sp = self(c);
                    com.tylermessick.shinobipath.move.kage.KageExecs.Ftg.mark(sp, sp.blockPosition().relative(sp.getDirection(), 6));
                    return 1;
                }))
                .then(Commands.literal("cursemark").then(Commands.argument("stage", IntegerArgumentType.integer(0, 2)).executes(c -> {
                    self(c).getData(ModAttachments.SHINOBI).curseMark = IntegerArgumentType.getInteger(c, "stage");
                    return 1;
                })))
                .then(Commands.literal("copy").then(Commands.argument("jutsu", StringArgumentType.word()).executes(c -> {
                    self(c).getData(ModAttachments.SHINOBI).copied = StringArgumentType.getString(c, "jutsu");
                    return 1;
                })))
                .then(Commands.literal("style").then(Commands.argument("style", StringArgumentType.word()).executes(c -> {
                    ServerPlayer p = self(c);
                    ShinobiData sd = p.getData(ModAttachments.SHINOBI);
                    String st = StringArgumentType.getString(c, "style");
                    sd.styles.add(st);
                    sd.style = st;
                    Chakra.sync(p, true);
                    return 1;
                })))
                .then(Commands.literal("chakra").executes(c -> {
                    ServerPlayer p = self(c);
                    ShinobiData sd = p.getData(ModAttachments.SHINOBI);
                    sd.chakra = Chakra.max(sd);
                    sd.exhaustedUntil = 0;
                    sd.cooldowns.clear();
                    Chakra.sync(p, true);
                    return 1;
                }))
                // test aid: mark a guide flag (e.g. path:puppet) as if earned
                .then(Commands.literal("mark").then(Commands.argument("flag", StringArgumentType.greedyString()).executes(c -> {
                    ServerPlayer p = self(c);
                    p.getData(ModAttachments.SHINOBI).hints.add(StringArgumentType.getString(c, "flag"));
                    return 1;
                })))
                // test aid: a still effect at x y z facing yaw, for lookbook shots
                .then(Commands.literal("fx").then(Commands.argument("kind", StringArgumentType.word()).then(Commands.argument("life", IntegerArgumentType.integer(1, 2400))
                        .then(Commands.argument("pos", net.minecraft.commands.arguments.coordinates.Vec3Argument.vec3()).then(Commands.argument("yaw", com.mojang.brigadier.arguments.FloatArgumentType.floatArg())
                        .executes(c -> {
                            var sl = c.getSource().getLevel();
                            var pos = net.minecraft.commands.arguments.coordinates.Vec3Argument.getVec3(c, "pos");
                            float yaw = com.mojang.brigadier.arguments.FloatArgumentType.getFloat(c, "yaw");
                            var f = com.tylermessick.shinobipath.entity.SpellFx.create(sl, StringArgumentType.getString(c, "kind"), "lookbook", pos);
                            f.setDir(com.tylermessick.shinobipath.move.Fx.dir(yaw, 0)).setSize(1f).setLife(IntegerArgumentType.getInteger(c, "life"));
                            sl.addFreshEntity(f);
                            return 1;
                        }))))))
                .then(Commands.literal("cast").then(Commands.argument("jutsu", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(SpRegistries.jutsu(c.getSource().registryAccess()).stream().map(JutsuDef::id), b))
                        .executes(ShinobiCommand::cast)))
                .then(Commands.literal("release").executes(c -> {
                    ServerPlayer p = self(c);
                    CastPipeline.release(p, "cmd");
                    return 1;
                }))
                .then(Commands.literal("reset").executes(c -> {
                    ServerPlayer p = self(c);
                    CastPipeline.reset(p);
                    p.getData(ModAttachments.SHINOBI).reset();
                    Chakra.sync(p, true);
                    return 1;
                }))
                .then(Commands.literal("info").executes(ShinobiCommand::info)));
    }

    static ServerPlayer self(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return c.getSource().getPlayerOrException();
    }

    static int rank(CommandContext<CommandSourceStack> c, int level) throws CommandSyntaxException {
        ServerPlayer p = self(c);
        Rank r = Rank.byName(StringArgumentType.getString(c, "rank"));
        Progression.promote(p, r);
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        d.level = Math.max(d.level, level <= 10 ? r.unlockLevel() + level - (r == Rank.ACADEMY ? 0 : 1) : level);
        Chakra.sync(p, true);
        return 1;
    }

    static int stat(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = self(c);
        Stat s = Stat.byName(StringArgumentType.getString(c, "stat"));
        if (s == null) return 0;
        p.getData(ModAttachments.SHINOBI).stats.put(s, IntegerArgumentType.getInteger(c, "n"));
        Chakra.sync(p, true);
        return 1;
    }

    static int element(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = self(c);
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        Element e = Element.byName(StringArgumentType.getString(c, "element"));
        if (!e.isBase()) return 0;
        if (!d.elements.contains(e)) d.elements.add(e);
        Chakra.sync(p, true);
        return 1;
    }

    static int learn(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = self(c);
        String id = StringArgumentType.getString(c, "jutsu");
        if ("all".equals(id)) {
            for (JutsuDef j : SpRegistries.jutsu(p.registryAccess())) if (!j.isRare()) Actions.learn(p, j.id(), true);
            return 1;
        }
        String r = Actions.learn(p, id, true);
        if (r != null) c.getSource().sendFailure(Component.literal("cannot learn: " + r));
        return r == null ? 1 : 0;
    }

    static int mastery(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = self(c);
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        String id = StringArgumentType.getString(c, "jutsu");
        int xp = Mastery.XP[IntegerArgumentType.getInteger(c, "tier")];
        if ("all".equals(id)) {
            for (JutsuDef j : SpRegistries.jutsu(p.registryAccess())) d.mastery.put(j.id(), xp);
        } else {
            d.mastery.put(id, xp);
        }
        Chakra.sync(p, true);
        return 1;
    }

    static int rare(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = self(c);
        String id = StringArgumentType.getString(c, "id");
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if ("roll".equals(id)) RareRolls.roll(p, d, p.getRandom());
        else RareRolls.set(p, d, ShinobiPath.id(id));
        return 1;
    }

    static int cast(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = self(c);
        String id = StringArgumentType.getString(c, "jutsu");
        var j = SpRegistries.jutsu(p.registryAccess(), id);
        if (j.isEmpty()) {
            c.getSource().sendFailure(Component.literal("no jutsu " + id));
            return 0;
        }
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (!j.get().isRare()) d.learned.add(id);
        var r = CastPipeline.cast(p, "cmd", j.get(), p.getLookAngle(), -1);
        if (r != CastPipeline.Reject.NONE) c.getSource().sendFailure(Component.literal("cast refused: " + r));
        ShinobiPath.LOG.info("SMOKE-CAST {} -> {}", id, r);
        return r == CastPipeline.Reject.NONE ? 1 : 0;
    }

    /** Test mode pinned on or off: on keeps it in survival too; off leaves it to creative. */
    static int test(com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> c, boolean on) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ShinobiData d = self(c).getData(ModAttachments.SHINOBI);
        d.testPinned = on;
        c.getSource().sendSuccess(() -> Component.translatable(on ? "shinobipath.test.pinned" : "shinobipath.test.unpinned"), false);
        return 1;
    }

    static int info(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = self(c);
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        c.getSource().sendSuccess(() -> Component.literal(d.rank.key() + " lv" + d.level + " xp" + d.xp + " chakra " + Math.round(d.chakra)
                + "/" + Math.round(Chakra.max(d)) + " elements " + d.elements + " rare " + d.rare + " learned " + d.learned.size()), false);
        return 1;
    }
}
