package com.tylermessick.shinobipath.core;

import com.tylermessick.shinobipath.data.JutsuDef;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Skill trees (Y). Twelve trees, each a hex graph around a centre hub. Three stat branches of four nodes run out to the
 * left (cost 1-4 node points, rings open at levels 1 / 5 / 15 / 30) and the tree's jutsu snake round the right side as
 * gold nodes that cost a jutsu point. You get a node point every level and a jutsu point every 5 levels.
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = com.tylermessick.shinobipath.ShinobiPath.MOD_ID)
public final class Perks {
    private Perks() {}

    public static final int JUTSU_EVERY = 5;
    public static final int[] RING_LEVEL = {1, 5, 15, 30};
    public static final int RESET_RYO = 500;
    public static final String JUTSU = "j:";

    public record Tree(String id, int color, String icon) {}

    /** A stat node at hex (q, r); parent null means it hangs off the hub. */
    public record Node(String id, String tree, int q, int r, String parent, String effect, float amount, int cost, int level) {}

    /** A jutsu node: a jutsu at hex (q, r) on the tree's gold chain. */
    public record JNode(String jutsu, String tree, int q, int r, String prev) {}

    public static final List<Tree> TREES = List.of(
            new Tree("fire", Element.FIRE.mid, "great_fireball"), new Tree("water", Element.WATER.mid, "water_dragon"),
            new Tree("wind", Element.WIND.mid, "great_breakthrough"), new Tree("earth", Element.EARTH.mid, "earth_wall"),
            new Tree("lightning", Element.LIGHTNING.mid, "chidori"), new Tree("taijutsu", 0xE0703A, "leaf_hurricane"),
            new Tree("genjutsu", 0xB05AE0, "tomoe_genjutsu"), new Tree("senjutsu", 0xE0A020, "sage_mode"),
            new Tree("medical", 0x3AD080, "mystical_palm"), new Tree("bloodline", 0xE03050, "sharingan"),
            new Tree("chakra", 0x3A9AF0, "gather_nature"), new Tree("shinobi", 0x8AA0B0, "shadow_clone"));

    public static final Map<String, Node> NODES = new LinkedHashMap<>();

    /** Axial hex directions: right, up-right, up-left, left, down-left, down-right. */
    static final int[][] DIR = {{1, 0}, {1, -1}, {0, -1}, {-1, 0}, {-1, 1}, {0, 1}};
    /** The gold jutsu chain, each cell next to the one before. */
    public static final int[][] CHAIN = {{1, -1}, {2, -2}, {3, -2}, {4, -2}, {4, -1}, {3, 0}, {2, 0}, {1, 1}, {1, 2}, {2, 1}, {3, 1}, {4, 0}, {5, -1}, {5, -2}};
    /** Stat branch cells: up then left, straight left, down then left (kept within two rows of the hub). */
    static final int[][][] BRANCH = {{{0, -1}, {0, -2}, {-1, -2}, {-2, -2}}, {{-1, 0}, {-2, 0}, {-3, 0}, {-4, 0}}, {{-1, 1}, {-2, 2}, {-3, 2}, {-4, 2}}};

    record S(String effect, float amount, int cost) {}

    private static void branch(String t, String name, int dir, S... steps) {
        String prev = null;
        for (int i = 0; i < steps.length; i++) {
            String id = t + "_" + name + (i + 1);
            int[] cell = BRANCH[dir - 2][i];
            add(new Node(id, t, cell[0], cell[1], prev, steps[i].effect(), steps[i].amount(), steps[i].cost(), RING_LEVEL[i]));
            prev = id;
        }
    }

    private static S s(String e, float a, int c) { return new S(e, a, c); }

    private static void add(Node n) { NODES.put(n.id(), n); }

    static {
        for (String t : List.of("fire", "water", "wind", "earth", "lightning", "genjutsu", "senjutsu", "medical", "bloodline")) {
            branch(t, "power", 2, s("dmg", 0.04f, 1), s("dmg", 0.06f, 1), s("dmg", 0.08f, 2), s("cap", 0.12f, 4));
            branch(t, "flow", 3, s("cost", 0.05f, 1), s("cost", 0.07f, 1), s("signs", 0.15f, 2), s("cost", 0.10f, 3));
            branch(t, "focus", 4, s("cd", 0.05f, 1), s("cd", 0.07f, 1), s("signs", 0.15f, 2), s("cd", 0.12f, 3));
        }
        branch("taijutsu", "power", 2, s("dmg", 0.04f, 1), s("dmg", 0.06f, 1), s("dmg", 0.08f, 2), s("cap", 0.12f, 4));
        branch("taijutsu", "step", 3, s("dash", 0.15f, 1), s("dash", 0.20f, 1), s("cd", 0.10f, 2), s("dash", 0.25f, 3));
        branch("taijutsu", "body", 4, s("hp", 2f, 1), s("hp", 2f, 1), s("dr_low", 0.12f, 2), s("hp", 4f, 3));
        branch("chakra", "well", 2, s("chakra_max", 0.05f, 1), s("chakra_max", 0.06f, 1), s("chakra_max", 0.08f, 2), s("chakra_max", 0.12f, 4));
        branch("chakra", "flow", 3, s("regen", 0.10f, 1), s("regen", 0.12f, 1), s("cost", 0.05f, 2), s("regen", 0.20f, 3));
        branch("chakra", "surge", 4, s("charge", 0.20f, 1), s("charge", 0.25f, 1), s("exhaust", 0.25f, 2), s("exhaust", 0.35f, 3));
        branch("shinobi", "growth", 2, s("xp", 0.03f, 1), s("xp", 0.04f, 1), s("mastery", 0.10f, 2), s("xp", 0.06f, 4));
        branch("shinobi", "fortune", 3, s("ryo", 0.08f, 1), s("ryo", 0.10f, 1), s("sub_cd", 0.20f, 2), s("sub_cd", 0.25f, 3));
        branch("shinobi", "guard", 4, s("hp", 2f, 1), s("dr", 0.03f, 1), s("hp", 2f, 2), s("dr", 0.06f, 3));
    }

    public static Tree tree(String id) {
        for (Tree t : TREES) if (t.id().equals(id)) return t;
        return null;
    }

    public static List<Node> nodes(String tree) {
        List<Node> out = new ArrayList<>();
        for (Node n : NODES.values()) if (n.tree().equals(tree)) out.add(n);
        return out;
    }

    /** Which tree a jutsu's gold node sits in, or null for none (rare, beast and Mangekyo jutsu come with their power). */
    public static String treeOf(JutsuDef j) {
        if (j.isRare()) return null;
        if (j.elemental()) {
            for (Tree t : TREES) if (element(t.id()) == j.element()) return t.id();
            return null;
        }
        return switch (j.category()) {
            case "taijutsu" -> "taijutsu";
            case "genjutsu" -> "genjutsu";
            case "sage" -> "senjutsu";
            case "medical" -> "medical";
            case "none" -> "shinobi";
            default -> null;
        };
    }

    /** The tree's jutsu on its gold chain, by unlock level, up to the chain's length. */
    public static List<JNode> jutsuNodes(net.minecraft.core.RegistryAccess access, String tree) {
        List<JutsuDef> list = new ArrayList<>();
        for (JutsuDef j : com.tylermessick.shinobipath.data.SpRegistries.jutsu(access)) {
            if (!tree.equals(treeOf(j)) || !Versions.live(j.version())) continue;
            list.add(j);
        }
        list.sort(java.util.Comparator.comparingInt((JutsuDef j) -> j.rankReq().unlockLevel()).thenComparing(JutsuDef::id));
        List<JNode> out = new ArrayList<>();
        String prev = null;
        for (int i = 0; i < list.size() && i < CHAIN.length; i++) {
            out.add(new JNode(list.get(i).id(), tree, CHAIN[i][0], CHAIN[i][1], prev));
            prev = list.get(i).id();
        }
        return out;
    }

    // ------------------------------------------------------------------ points and rules

    public static int spent(ShinobiData d) {
        int s = 0;
        for (String id : d.perks) { Node n = NODES.get(id); if (n != null) s += n.cost(); }
        return s;
    }

    public static int jutsuSpent(ShinobiData d) {
        int s = 0;
        for (String id : d.perks) if (id.startsWith(JUTSU)) s++;
        return s;
    }

    /** Node points: one per level. */
    public static int points(ShinobiData d) { return Math.max(0, Math.min(Rank.LEVEL_CAP, d.level) - spent(d)); }

    /** Jutsu points: one every 5 levels. */
    public static int jutsuPoints(ShinobiData d) { return Math.max(0, Math.min(Rank.LEVEL_CAP, d.level) / JUTSU_EVERY - jutsuSpent(d)); }

    /** Next level that gives a jutsu point, or -1 at the cap. */
    public static int nextJutsuLevel(ShinobiData d) {
        int n = (d.level / JUTSU_EVERY + 1) * JUTSU_EVERY;
        return n > Rank.LEVEL_CAP ? -1 : n;
    }

    /** Null when the tree is open, else a lang key saying what opens it. */
    public static String treeLock(ShinobiData d, String tree) {
        Element e = element(tree);
        if (e != null && !d.elements.contains(e)) return "perk.shinobipath.lock.element";
        if (tree.equals("senjutsu") && d.sage.isEmpty()) return "perk.shinobipath.lock.sage";
        if (tree.equals("bloodline") && d.rare == null && d.bijuu.isEmpty() && d.mangekyo.isEmpty() && d.implants.isEmpty())
            return "perk.shinobipath.lock.bloodline";
        return null;
    }

    /** Null when the stat node can be picked now, else a lang key with the reason. */
    public static String block(ShinobiData d, String id) {
        Node n = NODES.get(id);
        if (n == null) return "perk.shinobipath.why.unknown";
        if (d.perks.contains(id)) return "perk.shinobipath.why.owned";
        String lock = treeLock(d, n.tree());
        if (lock != null) return lock;
        if (d.level < n.level()) return "perk.shinobipath.why.level";
        if (n.parent() != null && !d.perks.contains(n.parent())) return "perk.shinobipath.why.parent";
        if (points(d) < n.cost()) return "perk.shinobipath.why.points";
        return null;
    }

    /** Null when the jutsu node can be taken now, else a lang key (shinobipath.learn.* for the jutsu's own rules). */
    public static String jutsuBlock(net.minecraft.core.RegistryAccess access, ShinobiData d, JutsuDef j) {
        if (d.learned.contains(j.id())) return "perk.shinobipath.why.owned";
        String b = com.tylermessick.shinobipath.move.Jutsus.learnBlock(access, d, j);
        if (b != null) return "shinobipath.learn." + b;
        if (jutsuPoints(d) <= 0) return "perk.shinobipath.why.jutsu_points";
        return null;
    }

    public static void pick(ServerPlayer p, String id) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (id.startsWith(JUTSU)) {
            var j = com.tylermessick.shinobipath.data.SpRegistries.jutsu(p.registryAccess(), id.substring(JUTSU.length()));
            if (j.isEmpty() || !j.get().id().equals(id.substring(JUTSU.length())) || treeOf(j.get()) == null) return;
            String why = jutsuBlock(p.registryAccess(), d, j.get());
            if (why != null) {
                p.displayClientMessage(Component.translatable(why, j.get().rankReq().unlockLevel()), true);
                return;
            }
            if (Actions.learn(p, j.get().id(), false) == null) d.perks.add(id);
            return;
        }
        String why = block(d, id);
        if (why != null) {
            Node n = NODES.get(id);
            p.displayClientMessage(Component.translatable(why, n == null ? 0 : n.level()), true);
            return;
        }
        d.perks.add(id);
        applyHealth(p);
        p.displayClientMessage(Component.translatable("perk.shinobipath.picked", Component.translatable("perk.shinobipath." + id)), true);
    }

    /** Refunds every node point. Jutsu taken from the trees stay learned and their points stay spent. */
    public static void reset(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (spent(d) == 0) return;
        if (!d.testMode && d.ryo < RESET_RYO) {
            p.displayClientMessage(Component.translatable("perk.shinobipath.reset_ryo", RESET_RYO), true);
            return;
        }
        if (!d.testMode) d.ryo -= RESET_RYO;
        d.perks.removeIf(NODES::containsKey);
        applyHealth(p);
        p.displayClientMessage(Component.translatable("perk.shinobipath.reset_done"), true);
    }

    // ------------------------------------------------------------------ effects

    static Element element(String tree) {
        return switch (tree) {
            case "fire" -> Element.FIRE;
            case "water" -> Element.WATER;
            case "wind" -> Element.WIND;
            case "earth" -> Element.EARTH;
            case "lightning" -> Element.LIGHTNING;
            default -> null;
        };
    }

    /** Whether a tree's scoped nodes cover this jutsu. The chakra tree covers every jutsu. */
    public static boolean covers(String tree, JutsuDef j) {
        if (j == null) return false;
        Element e = element(tree);
        if (e != null) return j.elemental() && j.element() == e;
        return switch (tree) {
            case "taijutsu" -> "taijutsu".equals(j.category());
            case "genjutsu" -> "genjutsu".equals(j.category());
            case "senjutsu" -> "sage".equals(j.category());
            case "medical" -> "medical".equals(j.category());
            case "bloodline" -> j.isRare() || "rare".equals(j.category()) || "mangekyo".equals(j.category()) || "bijuu".equals(j.category());
            case "chakra" -> true;
            default -> false;
        };
    }

    /** Sum of a scoped effect over owned nodes whose tree covers the jutsu. */
    public static float scoped(ShinobiData d, String effect, JutsuDef j) {
        if (d.perks.isEmpty() || j == null) return 0f;
        float s = 0f;
        for (String id : d.perks) {
            Node n = NODES.get(id);
            if (n != null && n.effect().equals(effect) && covers(n.tree(), j)) s += n.amount();
        }
        return s;
    }

    /** Sum of a global effect over owned nodes. */
    public static float global(ShinobiData d, String effect) {
        if (d.perks.isEmpty()) return 0f;
        float s = 0f;
        for (String id : d.perks) {
            Node n = NODES.get(id);
            if (n != null && n.effect().equals(effect)) s += n.amount();
        }
        return s;
    }

    /** Damage multiplier from perks for a jutsu (dmg nodes plus capstones). */
    public static float power(ShinobiData d, JutsuDef j) {
        return 1f + scoped(d, "dmg", j) + scoped(d, "cap", j);
    }

    public static float cut(float f) { return Math.max(0.2f, 1f - f); }

    /** Capstone on-hit effects, one per tree. */
    public static void onHit(Player attacker, LivingEntity target, JutsuDef j) {
        ShinobiData d = attacker.getData(ModAttachments.SHINOBI);
        if (d.perks.isEmpty() || j == null) return;
        for (String id : d.perks) {
            Node n = NODES.get(id);
            if (n == null || !n.effect().equals("cap") || !covers(n.tree(), j)) continue;
            switch (n.tree()) {
                case "fire" -> target.igniteForSeconds(3);
                case "water" -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                case "wind", "taijutsu" -> {
                    var dir = target.position().subtract(attacker.position()).normalize();
                    target.push(dir.x * 0.6, 0.2, dir.z * 0.6);
                    target.hurtMarked = true;
                }
                case "earth" -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
                case "lightning" -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3));
                case "genjutsu" -> target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                case "senjutsu", "medical" -> attacker.heal(1f);
                case "bloodline" -> d.chakra = Math.min(Chakra.max(d), d.chakra + 3f);
                default -> {}
            }
        }
    }

    private static final ResourceLocation HP_ID = ResourceLocation.fromNamespaceAndPath("shinobipath", "endurance");

    /** Max health from Endurance (+1 HP per 10 points) and HP nodes. */
    public static void applyHealth(Player p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        var inst = p.getAttribute(Attributes.MAX_HEALTH);
        if (inst == null) return;
        double amount = Math.floor(d.eff(Stat.ENDURANCE) / 10f) + global(d, "hp");
        var cur = inst.getModifier(HP_ID);
        if (cur != null && cur.amount() == amount) return;
        inst.removeModifier(HP_ID);
        if (amount > 0) inst.addPermanentModifier(new AttributeModifier(HP_ID, amount, AttributeModifier.Operation.ADD_VALUE));
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    /** Incoming damage cut: Endurance (0.1% per point, up to 10%), the shinobi guard node, and taijutsu's low-health node. */
    public static float damageTaken(Player p, float amount) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        float cut = Math.min(100f, d.eff(Stat.ENDURANCE)) * 0.001f + global(d, "dr");
        if (p.getHealth() < p.getMaxHealth() * 0.3f) cut += global(d, "dr_low");
        return amount * Math.max(0.4f, 1f - cut);
    }


    @net.neoforged.bus.api.SubscribeEvent
    static void onLogin(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) { applyHealth(e.getEntity()); }

    @net.neoforged.bus.api.SubscribeEvent
    static void onRespawn(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent e) { applyHealth(e.getEntity()); }

    @net.neoforged.bus.api.SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOW)
    static void onHurt(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent e) {
        if (e.getEntity() instanceof Player p && !p.level().isClientSide) e.setAmount(damageTaken(p, e.getAmount()));
    }
}
