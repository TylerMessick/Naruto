package com.tylermessick.shinobipath.squad;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Player squads: up to four shinobi who invite each other with /squad. Squadmates can't hurt each other, a shinobi
 * enemy killed by one counts toward every nearby squadmate's mission, mission pay grows a little with each squadmate
 * close by, mob-kill XP is shared, and each member sees the others' health on the HUD. Kept in the world save, so a
 * squad survives logging out.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Squads extends SavedData {
    public static final int MAX = 4;
    /** Squadmates within this range share mission kills; mission pay counts those within REWARD_RANGE. */
    public static final double SHARE_RANGE = 128, REWARD_RANGE = 64;
    /** Extra mission Ryo and XP per squadmate nearby when a mission is turned in. */
    public static final float BONUS_PER_MATE = 0.15f;

    /** Leader id -> members (leader first). */
    final Map<UUID, List<UUID>> squads = new LinkedHashMap<>();
    /** Invited player -> (inviting squad leader, expires at game time). */
    static final Map<UUID, long[]> INVITES = new HashMap<>();
    static final Map<UUID, UUID> INVITE_FROM = new HashMap<>();

    private static final Factory<Squads> FACTORY = new Factory<>(Squads::new, Squads::load, null);

    public static Squads get(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_squads"); }

    static Squads load(CompoundTag t, HolderLookup.Provider p) {
        Squads s = new Squads();
        for (String k : t.getAllKeys()) {
            List<UUID> m = new ArrayList<>();
            for (Tag e : t.getList(k, Tag.TAG_STRING)) m.add(UUID.fromString(e.getAsString()));
            if (!m.isEmpty()) s.squads.put(UUID.fromString(k), m);
        }
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        squads.forEach((k, v) -> {
            ListTag l = new ListTag();
            for (UUID u : v) l.add(StringTag.valueOf(u.toString()));
            t.put(k.toString(), l);
        });
        return t;
    }

    // ------------------------------------------------------------------ queries

    /** The leader id of {@code who}'s squad, or null. */
    UUID leaderOf(UUID who) {
        for (var e : squads.entrySet()) if (e.getValue().contains(who)) return e.getKey();
        return null;
    }

    /** Everyone in {@code who}'s squad including them, or just them when not in one. */
    public static List<UUID> members(MinecraftServer s, UUID who) {
        Squads q = get(s);
        UUID l = q.leaderOf(who);
        return l == null ? List.of(who) : List.copyOf(q.squads.get(l));
    }

    public static boolean together(MinecraftServer s, UUID a, UUID b) {
        if (a.equals(b)) return false;
        Squads q = get(s);
        UUID l = q.leaderOf(a);
        return l != null && q.squads.get(l).contains(b);
    }

    /** Online squadmates of {@code p} (not p) in the same dimension within {@code range} blocks. */
    public static List<ServerPlayer> matesNear(ServerPlayer p, double range) {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID u : members(p.server, p.getUUID())) {
            if (u.equals(p.getUUID())) continue;
            ServerPlayer o = p.server.getPlayerList().getPlayer(u);
            if (o != null && o.level() == p.level() && o.distanceTo(p) <= range && !o.isSpectator()) out.add(o);
        }
        return out;
    }

    /** Online squadmates of {@code p}, any dimension. */
    public static List<ServerPlayer> matesOnline(ServerPlayer p) {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID u : members(p.server, p.getUUID())) {
            if (u.equals(p.getUUID())) continue;
            ServerPlayer o = p.server.getPlayerList().getPlayer(u);
            if (o != null) out.add(o);
        }
        return out;
    }

    /** Mission pay multiplier for {@code p} right now: +15% per squadmate within 64 blocks. */
    public static float rewardMult(ServerPlayer p) {
        return 1f + BONUS_PER_MATE * matesNear(p, REWARD_RANGE).size();
    }

    // ------------------------------------------------------------------ changes

    static String invite(ServerPlayer from, ServerPlayer to) {
        if (from == to) return "self";
        Squads q = get(from.server);
        UUID l = q.leaderOf(from.getUUID());
        if (l != null && !l.equals(from.getUUID())) return "not_leader";
        if (q.leaderOf(to.getUUID()) != null) return "taken";
        if (l != null && q.squads.get(l).size() >= MAX) return "full";
        INVITE_FROM.put(to.getUUID(), from.getUUID());
        INVITES.put(to.getUUID(), new long[]{from.level().getGameTime() + 20 * 120});
        return null;
    }

    static String accept(ServerPlayer p) {
        UUID from = INVITE_FROM.get(p.getUUID());
        long[] until = INVITES.get(p.getUUID());
        if (from == null || until == null || p.level().getGameTime() > until[0]) return "no_invite";
        INVITE_FROM.remove(p.getUUID());
        INVITES.remove(p.getUUID());
        Squads q = get(p.server);
        if (q.leaderOf(p.getUUID()) != null) return "taken";
        UUID l = q.leaderOf(from);
        if (l == null) { q.squads.put(from, new ArrayList<>(List.of(from))); l = from; }
        if (!l.equals(from)) return "no_invite";
        List<UUID> m = q.squads.get(l);
        if (m.size() >= MAX) return "full";
        m.add(p.getUUID());
        q.setDirty();
        return null;
    }

    static void leave(MinecraftServer s, UUID who) {
        Squads q = get(s);
        UUID l = q.leaderOf(who);
        if (l == null) return;
        List<UUID> m = q.squads.remove(l);
        m.remove(who);
        if (m.size() >= 2) q.squads.put(m.get(0), m); // the next member leads
        q.setDirty();
    }

    /** GameTest hooks. */
    public static void testPut(MinecraftServer s, UUID... who) {
        Squads q = get(s);
        q.squads.put(who[0], new ArrayList<>(List.of(who)));
    }

    public static void testLeave(MinecraftServer s, UUID who) { leave(s, who); }

    static void tell(MinecraftServer s, List<UUID> who, Component msg) {
        for (UUID u : who) {
            ServerPlayer o = s.getPlayerList().getPlayer(u);
            if (o != null) o.displayClientMessage(msg, false);
        }
    }

    // ------------------------------------------------------------------ commands

    @SubscribeEvent
    static void onCommands(RegisterCommandsEvent e) { register(e.getDispatcher()); }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("squad")
                .executes(Squads::list)
                .then(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException(), to = EntityArgument.getPlayer(c, "player");
                    String why = invite(p, to);
                    if (why != null) { p.displayClientMessage(Component.translatable("squad.shinobipath.fail." + why, to.getDisplayName()).withStyle(ChatFormatting.GRAY), false); return 0; }
                    p.displayClientMessage(Component.translatable("squad.shinobipath.invited", to.getDisplayName()).withStyle(ChatFormatting.YELLOW), false);
                    Component yes = Component.translatable("squad.shinobipath.accept_button").withStyle(Style.EMPTY.withColor(ChatFormatting.GREEN).withBold(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/squad accept"))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("/squad accept"))));
                    Component no = Component.translatable("squad.shinobipath.decline_button").withStyle(Style.EMPTY.withColor(ChatFormatting.RED)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/squad decline")));
                    to.displayClientMessage(Component.translatable("squad.shinobipath.invite", p.getDisplayName()).withStyle(ChatFormatting.YELLOW)
                            .append(" ").append(yes).append(" ").append(no), false);
                    to.level().playSound(null, to.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.7f, 1.4f);
                    com.tylermessick.shinobipath.guide.Guide.hint(to, "squads");
                    return 1;
                })))
                .then(Commands.literal("accept").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    String why = accept(p);
                    if (why != null) { p.displayClientMessage(Component.translatable("squad.shinobipath.fail." + why, "").withStyle(ChatFormatting.GRAY), false); return 0; }
                    tell(p.server, members(p.server, p.getUUID()), Component.translatable("squad.shinobipath.joined", p.getDisplayName()).withStyle(ChatFormatting.GREEN));
                    SquadSync.push(p.server);
                    return 1;
                }))
                .then(Commands.literal("decline").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    UUID from = INVITE_FROM.remove(p.getUUID());
                    INVITES.remove(p.getUUID());
                    ServerPlayer f = from == null ? null : p.server.getPlayerList().getPlayer(from);
                    if (f != null) f.displayClientMessage(Component.translatable("squad.shinobipath.declined", p.getDisplayName()).withStyle(ChatFormatting.GRAY), false);
                    return 1;
                }))
                .then(Commands.literal("leave").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    List<UUID> was = members(p.server, p.getUUID());
                    if (was.size() < 2) { p.displayClientMessage(Component.translatable("squad.shinobipath.fail.none", "").withStyle(ChatFormatting.GRAY), false); return 0; }
                    leave(p.server, p.getUUID());
                    tell(p.server, was, Component.translatable("squad.shinobipath.left", p.getDisplayName()).withStyle(ChatFormatting.GRAY));
                    SquadSync.push(p.server);
                    return 1;
                }))
                .then(Commands.literal("kick").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException(), who = EntityArgument.getPlayer(c, "player");
                    Squads q = get(p.server);
                    UUID l = q.leaderOf(p.getUUID());
                    if (l == null || !l.equals(p.getUUID()) || !together(p.server, p.getUUID(), who.getUUID())) {
                        p.displayClientMessage(Component.translatable("squad.shinobipath.fail.not_leader", "").withStyle(ChatFormatting.GRAY), false);
                        return 0;
                    }
                    List<UUID> was = members(p.server, p.getUUID());
                    leave(p.server, who.getUUID());
                    tell(p.server, was, Component.translatable("squad.shinobipath.kicked", who.getDisplayName()).withStyle(ChatFormatting.GRAY));
                    SquadSync.push(p.server);
                    return 1;
                }))));
    }

    static int list(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        List<UUID> m = members(p.server, p.getUUID());
        if (m.size() < 2) { p.displayClientMessage(Component.translatable("squad.shinobipath.help"), false); return 1; }
        p.displayClientMessage(Component.translatable("squad.shinobipath.list_head", m.size(), MAX).withStyle(ChatFormatting.GOLD), false);
        for (int i = 0; i < m.size(); i++) {
            ServerPlayer o = p.server.getPlayerList().getPlayer(m.get(i));
            String name = o != null ? o.getGameProfile().getName() : p.server.getProfileCache() == null ? "?" :
                    p.server.getProfileCache().get(m.get(i)).map(com.mojang.authlib.GameProfile::getName).orElse("?");
            p.displayClientMessage(Component.literal((i == 0 ? " ★ " : " - ") + name + (o == null ? " (away)" : "")).withStyle(o == null ? ChatFormatting.GRAY : ChatFormatting.WHITE), false);
        }
        return 1;
    }

    // ------------------------------------------------------------------ events

    /** Squadmates can't hurt each other: blades, thrown tools, jutsu and summons alike. */
    @SubscribeEvent
    static void onHurt(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer victim)) return;
        Entity src = e.getSource().getEntity();
        if (src instanceof net.minecraft.world.entity.OwnableEntity own && own.getOwner() != null) src = own.getOwner();
        if (src instanceof com.tylermessick.shinobipath.invasion.Puppet pp && pp.playerPuppet && pp.owner() != null) src = pp.owner();
        if (src instanceof ServerPlayer attacker && together(victim.server, attacker.getUUID(), victim.getUUID())) e.setCanceled(true);
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        if (e.getServer().getTickCount() % 10 == 0) SquadSync.push(e.getServer());
        if (e.getServer().getTickCount() % 200 == 0) {
            long now = e.getServer().overworld().getGameTime();
            INVITES.entrySet().removeIf(x -> x.getValue()[0] < now);
            INVITE_FROM.keySet().retainAll(INVITES.keySet());
        }
    }
}
