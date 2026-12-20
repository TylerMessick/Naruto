package com.tylermessick.shinobipath.village;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /shinobi village|waves|foe|missions (operators) and /duel (everyone). */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class VillageCommand {
    private VillageCommand() {}

    @SubscribeEvent
    static void onRegister(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        d.register(Commands.literal("shinobi").requires(s -> s.hasPermission(2))
                .then(Commands.literal("village")
                        .then(Commands.literal("place").executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            LeafSite.get(p.server).place(p.serverLevel(), p.blockPosition(), false);
                            c.getSource().sendSuccess(() -> Component.literal("Hidden Leaf placed at " + p.blockPosition().toShortString()), true);
                            return 1;
                        }))
                        .then(Commands.literal("tp").then(Commands.argument("marker", StringArgumentType.word()).executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            BlockPos m = LeafSite.get(p.server).marker(StringArgumentType.getString(c, "marker"));
                            p.teleportTo(m.getX() + 0.5, m.getY(), m.getZ() + 0.5);
                            return 1;
                        })))
                        .then(Commands.literal("restock").executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            int n = LeafSite.get(p.server).restock(p.serverLevel());
                            c.getSource().sendSuccess(() -> Component.literal("restocked " + n), false);
                            return n;
                        })))
                .then(Commands.literal("waves").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    BlockPos b = WavesSite.ensure(p.serverLevel(), p.blockPosition());
                    c.getSource().sendSuccess(() -> Component.literal("bridge deck at " + b.toShortString()), true);
                    return 1;
                }))
                .then(Commands.literal("foe").then(Commands.argument("role", StringArgumentType.word())
                        .then(Commands.argument("skin", IntegerArgumentType.integer(0)).executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            NinjaFoe f = VillageReg.SHINOBI.get().create(p.serverLevel());
                            if (f == null) return 0;
                            f.setup(Role.byId(StringArgumentType.getString(c, "role")), IntegerArgumentType.getInteger(c, "skin"), 2);
                            var at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(5));
                            f.moveTo(at.x, p.getY(), at.z, p.getYRot() + 180, 0);
                            f.setYHeadRot(p.getYRot() + 180);
                            f.setYBodyRot(p.getYRot() + 180);
                            f.setNoAi(Boolean.getBoolean("shinobipath.smoke"));
                            p.serverLevel().addFreshEntity(f);
                            return 1;
                        }))))
                .then(Commands.literal("npc").then(Commands.argument("role", StringArgumentType.word())
                        .then(Commands.argument("skin", IntegerArgumentType.integer(0)).executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            TownNpc t = VillageReg.TOWN_NPC.get().create(p.serverLevel());
                            if (t == null) return 0;
                            var at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
                            t.setup(Role.byId(StringArgumentType.getString(c, "role")), IntegerArgumentType.getInteger(c, "skin"), BlockPos.containing(at), p.getYRot() + 180);
                            t.moveTo(at.x, p.getY(), at.z, p.getYRot() + 180, 0);
                            t.setYHeadRot(p.getYRot() + 180);
                            t.setYBodyRot(p.getYRot() + 180);
                            p.serverLevel().addFreshEntity(t);
                            return 1;
                        }))))
                .then(Commands.literal("missions").then(Commands.argument("n", IntegerArgumentType.integer(0)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    p.getData(com.tylermessick.shinobipath.core.ModAttachments.SHINOBI).missionsDone = IntegerArgumentType.getInteger(c, "n");
                    return 1;
                }))));
        d.register(Commands.literal("hawk")
                .then(Commands.argument("player", com.mojang.brigadier.arguments.StringArgumentType.word())
                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(c.getSource().getOnlinePlayerNames(), b))
                        .then(Commands.argument("message", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(c ->
                                Hawks.send(c.getSource().getPlayerOrException(), com.mojang.brigadier.arguments.StringArgumentType.getString(c, "player"),
                                        com.mojang.brigadier.arguments.StringArgumentType.getString(c, "message"))))));
        d.register(Commands.literal("duel")
                .then(Commands.literal("accept").executes(c -> Duels.accept(c.getSource().getPlayerOrException())))
                .then(Commands.argument("player", EntityArgument.player()).executes(c ->
                        Duels.challenge(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player")))
                        .then(Commands.argument("wager", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 1_000_000)).executes(c ->
                                Duels.challenge(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player"),
                                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "wager"))))));
    }
}
