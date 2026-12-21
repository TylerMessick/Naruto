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
 * Skill trees (Y). Twelve separate trees, one per discipline. Each tree is four rows: a root, two branches, two
 * deeper nodes and a capstone that needs either deep node. A node point comes every 5 levels (12 by level 60).
 * Row r opens at level 5 / 15 / 30 / 45. Element, senjutsu and bloodline trees open once you have that power.
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = com.tylermessick.shinobipath.ShinobiPath.MOD_ID)
public final class Perks {
    private Perks() {}

    public static final int EVERY = 5;
    public static final int[] ROW_LEVEL = {5, 15, 30, 45};
    public static final int RESET_RYO = 500;

    public record Tree(String id, int color) {}

    /** effect: dmg/cost/signs/cd/cap are scoped to the tree's jutsu; the rest are global. amount is a fraction or HP. */
    public record Node(String id, String tree, int row, int col, List<String> parents, String effect, float amount) {}

    public static final List<Tree> TREES = List.of(
            new Tree("fire", Element.FIRE.mid), new Tree("water", Element.WATER.mid), new Tree("wind", Element.WIND.mid),
            new Tree("earth", Element.EARTH.mid), new Tree("lightning", Element.LIGHTNING.mid),
            new Tree("taijutsu", 0xC85A2A), new Tree("genjutsu", 0x9A3AD0), new Tree("senjutsu", 0xE0A020),
            new Tree("medical", 0x3AC070), new Tree("bloodline", 0xD02040), new Tree("chakra", 0x3A8AE8),
            new Tree("shinobi", 0x5A6A7A));

    public static final Map<String, Node> NODES = new LinkedHashMap<>();

    private static void tree(String t, String e1, float a1, String e2, float a2, String e3, float a3, String e4, float a4,
                             String e5, float a5, String e6, float a6) {
        add(new Node(t + "_1", t, 0, 1, List.of(), e1, a1));
        add(new Node(t + "_2", t, 1, 0, List.of(t + "_1"), e2, a2));
        add(new Node(t + "_3", t, 1, 2, List.of(t + "_1"), e3, a3));
        add(new Node(t + "_4", t, 2, 0, List.of(t + "_2"), e4, a4));
        add(new Node(t + "_5", t, 2, 2, List.of(t + "_3"), e5, a5));
        add(new Node(t + "_6", t, 3, 1, List.of(t + "_4", t + "_5"), e6, a6));
    }

    private static void add(Node n) { NODES.put(n.id(), n); }

    static {
        for (String t : List.of("fire", "water", "wind", "earth", "lightning", "genjutsu", "senjutsu", "medical", "bloodline"))
            tree(t, "dmg", 0.10f, "cost", 0.15f, "signs", 0.30f, "cd", 0.20f, "dmg", 0.15f, "cap", 0.20f);
        tree("taijutsu", "dmg", 0.10f, "dash", 0.50f, "hp", 4f, "cd", 0.20f, "dr_low", 0.20f, "cap", 0.20f);
        tree("chakra", "chakra_max", 0.15f, "regen", 0.30f, "charge", 0.50f, "exhaust", 0.50f, "cost", 0.10f, "chakra_max", 0.25f);
        tree("shinobi", "xp", 0.10f, "sub_cd", 0.40f, "ryo", 0.20f, "mastery", 0.15f, "hp", 4f, "dr", 0.10f);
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

    // ------------------------------------------------------------------ points and rules

    public static int earned(ShinobiData d) { return Math.min(Rank.LEVEL_CAP, d.level) / EVERY; }

    public static int points(ShinobiData d) { return Math.max(0, earned(d) - d.perks.size()); }

    /** Next level that gives a node point, or -1 at the cap. */
    public static int nextPointLevel(ShinobiData d) {
        int n = (d.level / EVERY + 1) * EVERY;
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

    /** Null when the node can be picked now, else a lang key with the reason. */
    public static String block(ShinobiData d, String id) {
        Node n = NODES.get(id);
        if (n == null) return "perk.shinobipath.why.unknown";
        if (d.perks.contains(id)) return "perk.shinobipath.why.owned";
        String lock = treeLock(d, n.tree());
        if (lock != null) return lock;
        if (d.level < ROW_LEVEL[n.row()]) return "perk.shinobipath.why.level";
        boolean parent = n.parents().isEmpty();
        for (String p : n.parents()) if (d.perks.contains(p)) parent = true;
        if (!parent) return "perk.shinobipath.why.parent";
        if (points(d) <= 0) return "perk.shinobipath.why.points";
        return null;
    }

    public static void pick(ServerPlayer p, String id) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        String why = block(d, id);
        if (why != null) {
            Node n = NODES.get(id);
            p.displayClientMessage(Component.translatable(why, n == null ? 0 : ROW_LEVEL[n.row()]), true);
            return;
        }
        d.perks.add(id);
        applyHealth(p);
        p.displayClientMessage(Component.translatable("perk.shinobipath.picked", Component.translatable("perk.shinobipath." + id)), true);
    }

    public static void reset(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (d.perks.isEmpty()) return;
        if (!d.testMode && d.ryo < RESET_RYO) {
            p.displayClientMessage(Component.translatable("perk.shinobipath.reset_ryo", RESET_RYO), true);
            return;
        }
        if (!d.testMode) d.ryo -= RESET_RYO;
        d.perks.clear();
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
