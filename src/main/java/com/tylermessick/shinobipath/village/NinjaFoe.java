package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.gear.GearReg;
import com.tylermessick.shinobipath.gear.ThrownTool;
import com.tylermessick.shinobipath.move.NpcCast;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Hostile shinobi: bandits (blades and thrown kunai), rogue ninja (tools plus a couple of jutsu), rank exam opponents
 * (yield at low health) and the Land of Waves pair. Jutsu go through {@link NpcCast} so they look and hit exactly like a
 * player's.
 */
public class NinjaFoe extends Monster implements HasRole {
    private static final EntityDataAccessor<String> ROLE = SynchedEntityData.defineId(NinjaFoe.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(NinjaFoe.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(NinjaFoe.class, EntityDataSerializers.INT);
    /** Game time until which this foe is forming hand signs (drives the signing pose on clients). */
    private static final EntityDataAccessor<Long> SIGN_UNTIL = SynchedEntityData.defineId(NinjaFoe.class, EntityDataSerializers.LONG);

    /** Exam opponents fight only this player and yield instead of dying. */
    @Nullable public UUID examFor;
    public int examRank = -1;
    private int jutsuCd = 60, throwCd = 30, specialCd = 140, subCd = 0;
    @Nullable private ServerBossEvent bar;
    private boolean configured;
    /** A swordsman water clone: one hit bursts it. */
    public boolean waterClone;
    /** An echo raised by Impure World Reincarnation: the player it fights for, and when it crumbles (game time). */
    @Nullable public UUID allyOf;
    public long allyUntil;
    /** Forest of Death: the exam scroll this examinee carries (heaven or earth), dropped when it falls. */
    public String carries = "";
    /** Tournament entrant name, shown over its head. */
    public String entrant = "";

    public NinjaFoe(EntityType<? extends NinjaFoe> type, Level level) {
        super(type, level);
        xpReward = 12;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ARMOR, 2);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(SIGN_UNTIL, 0L);
        b.define(ROLE, Role.BANDIT.id());
        b.define(SKIN, 0);
        b.define(TIER, 0);
    }

    public Role role() { return Role.byId(entityData.get(ROLE)); }
    public int skin() { return entityData.get(SKIN); }
    public int tier() { return entityData.get(TIER); }

    /** Sets role, look, jutsu tier and the matching health, damage and gear. */
    public NinjaFoe setup(Role r, int skin, int tier) {
        configured = true;
        entityData.set(ROLE, r.id());
        entityData.set(SKIN, Math.floorMod(skin, r.skins));
        entityData.set(TIER, tier);
        double hp, dmg, speed = 0.3;
        switch (r) {
            case BANDIT -> { hp = 24; dmg = 4; }
            case ROGUE -> { hp = 40 + tier * 10; dmg = 5; speed = 0.32; }
            case SPAR -> { hp = 30 + tier * 30; dmg = 3 + tier * 1.5; speed = 0.32; }
            case SWORDSMAN -> { hp = 260; dmg = 11; speed = 0.3; }
            case MIRROR -> { hp = 160; dmg = 6; speed = 0.36; }
            case EXAMINEE -> { hp = 34 + tier * 12; dmg = 4 + tier; speed = 0.32; }
            case AMBUSHER -> { hp = 240; dmg = 9; speed = 0.36; }
            case SOUND -> { hp = 40 + tier * 10; dmg = 5; speed = 0.32; }
            case SAND_SHINOBI -> { hp = 40 + tier * 10; dmg = 5; speed = 0.31; }
            case PUPPETEER -> { hp = 34; dmg = 3; speed = 0.28; }
            case SOUND_ELITE -> { hp = 140; dmg = 8; speed = 0.34; }
            case SERPENT -> { hp = 420; dmg = 11; speed = 0.36; }
            case SAND_WARDEN -> { hp = 380; dmg = 9; speed = 0.3; }
            case BONE_WRAITH -> { hp = 400; dmg = 12; speed = 0.35; }
            case DEFECTOR -> { hp = 360; dmg = 10; speed = 0.38; }
            case AWAKENED -> { hp = 700; dmg = 14; speed = 0.42; }
            case CLAY_ARTIST -> { hp = 520; dmg = 10; speed = 0.36; }
            case STITCHED -> { hp = 300; dmg = 13; speed = 0.32; }
            case ZEALOT -> { hp = 560; dmg = 15; speed = 0.4; }
            case CROW -> { hp = 760; dmg = 14; speed = 0.4; }
            case SHARK -> { hp = 820; dmg = 16; speed = 0.36; }
            case VESSEL -> { hp = 380; dmg = 12; speed = 0.36; }
            case DARK_SELF -> { hp = 300; dmg = 11; speed = 0.4; }
            case MASKED_MAN -> { hp = 1300; dmg = 16; speed = 0.42; }
            case SPORE -> { hp = 40 + tier * 6; dmg = 5; speed = 0.34; }
            case OLD_GHOST -> { hp = 2200; dmg = 18; speed = 0.42; }
            case SENTINEL -> { hp = 1600; dmg = 14; speed = 0.3; }
            case EMPRESS -> { hp = 4000; dmg = 18; speed = 0.36; }
            case HOLLOW_HEIR -> { hp = 2400; dmg = 13; speed = 0.4; }
            case HOLLOW_ELDER -> { hp = 2000; dmg = 20; speed = 0.28; }
            case DREAM_ECHO -> { hp = 50; dmg = 5; speed = 0.33; }
            case REANIMATED -> { hp = 90 + tier * 15; dmg = 9; speed = 0.36; }
            case RAIN_LORD -> { hp = 600; dmg = 8; speed = 0.0; }
            case RAIN_SHINOBI -> { hp = 60 + tier * 10; dmg = 6; speed = 0.33; }
            default -> { hp = 30; dmg = 4; }
        }
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(dmg);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed);
        if (r.boss()) getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.6);
        setHealth((float) hp);
        ItemStack main = switch (r) {
            case BANDIT -> new ItemStack(skin == 0 ? Items.IRON_SWORD : Items.IRON_AXE);
            case SWORDSMAN -> new ItemStack(Items.NETHERITE_SWORD);
            case MIRROR -> ItemStack.EMPTY;
            default -> new ItemStack(GearReg.KUNAI.get());
        };
        setItemSlot(EquipmentSlot.MAINHAND, main);
        setDropChance(EquipmentSlot.MAINHAND, r == Role.ROGUE ? 0.25f : 0f);
        if (r == Role.ROGUE || r == Role.SPAR || r == Role.EXAMINEE || r == Role.SOUND || r == Role.SAND_SHINOBI || r == Role.SOUND_ELITE || r == Role.AWAKENED) setItemSlot(EquipmentSlot.HEAD, new ItemStack(GearReg.HEADBAND.get()));
        setDropChance(EquipmentSlot.HEAD, 0f);
        setCustomName(Component.translatable(r.langKey()));
        setCustomNameVisible(r.boss() || r == Role.SPAR);
        if (r.boss() || r == Role.SPAR) {
            bar = new ServerBossEvent(getDisplayName(), r.boss() ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10);
            setPersistenceRequired();
        }
        xpReward = r.boss() ? 200 : r == Role.ROGUE ? 20 : 10;
        return this;
    }

    // ------------------------------------------------------------- AI

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                e -> allyOf == null && (examFor == null || examFor.equals(e.getUUID()))));
    }

    /** Jutsu this foe knows, by role, look and tier. */
    public void signFor(int ticks) { entityData.set(SIGN_UNTIL, level().getGameTime() + ticks); }

    /** True while forming hand signs (client pose). */
    public boolean signing() { return entityData.get(SIGN_UNTIL) > level().getGameTime(); }

    /** Boss intro (GDD: bosses have a cinematic intro): the first time a boss turns on a player, everyone near gets its title card. */
    void intro() {
        getPersistentData().putBoolean("sp_intro", true);
        Role r = role();
        boolean named = r.akatsuki() || r == Role.RAIN_LORD || r == Role.MASKED_MAN || r == Role.OLD_GHOST || r == Role.SENTINEL
                || r == Role.EMPRESS || r == Role.HOLLOW_HEIR || r == Role.HOLLOW_ELDER;
        String title = r.langKey() + (named ? ".name" : "");
        Integer bounty = com.tylermessick.shinobipath.item.BingoBookItem.bounty(r);
        String sub = bounty != null ? "boss.shinobipath.intro_bounty|" + bounty : "boss.shinobipath.intro_sub";
        var b = new com.tylermessick.shinobipath.net.S2CBanner("boss", title, sub, hard() ? 0xFFC040 : 0xE03030);
        for (ServerPlayer p : ((ServerLevel) level()).getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(48)))
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, b);
        level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.RAID_HORN.value(), net.minecraft.sounds.SoundSource.HOSTILE, 1.2f, 0.9f);
    }

    /** The element of this foe's first elemental jutsu (for elemental advantage), else none. */
    public com.tylermessick.shinobipath.core.Element nature() {
        for (String id : jutsu()) {
            var jd = com.tylermessick.shinobipath.data.SpRegistries.jutsu(level().registryAccess(), id);
            if (jd.isPresent() && jd.get().elemental()) return jd.get().element();
        }
        return com.tylermessick.shinobipath.core.Element.NONE;
    }

    public List<String> jutsuIds() { return jutsu(); }

    List<String> jutsu() {
        return switch (role()) {
            case ROGUE -> skin() == 0 ? List.of("great_fireball", "phoenix_flower") : List.of("great_breakthrough", "earth_dragon_bullets");
            case SPAR -> switch (examRank) {
                case 1 -> List.of();
                case 2 -> List.of("great_fireball", "great_breakthrough");
                case 3 -> List.of("water_dragon", "lightning_current", "earth_dragon_bullets");
                default -> List.of("vacuum_blade", "water_shark_bomb", "great_fire_annihilation", "lightning_hound");
            };
            case SWORDSMAN -> List.of("water_dragon", "exploding_water_shockwave");
            case EXAMINEE -> switch (skin()) {
                case 0 -> tier() >= 2 ? List.of("great_breakthrough", "earth_dragon_bullets") : List.of("great_breakthrough");
                case 3 -> tier() >= 2 ? List.of("earth_dragon_bullets") : List.of("great_breakthrough");
                case 1 -> tier() >= 2 ? List.of("water_shark_bomb", "ice_senbon") : List.of("water_shark_bomb");
                default -> tier() >= 2 ? List.of("great_fireball", "phoenix_flower") : List.of("phoenix_flower");
            };
            case AMBUSHER -> List.of("great_fire_annihilation", "earth_dragon_bullets", "water_shark_bomb", "vacuum_blade");
            case SOUND -> List.of("great_breakthrough");
            case SAND_SHINOBI -> skin() == 0 ? List.of("great_breakthrough", "vacuum_blade") : List.of("earth_dragon_bullets");
            case SOUND_ELITE -> skin() == 0 ? List.of("great_fireball", "earth_dragon_bullets") : List.of("water_shark_bomb", "vacuum_blade");
            case SERPENT -> List.of("vacuum_blade", "great_breakthrough", "great_fire_annihilation");
            case SAND_WARDEN -> List.of("sand_coffin", "sand_burial", "drilling_air_bullet");
            case BONE_WRAITH -> List.of("finger_bullets", "larch_dance");
            case DEFECTOR -> List.of("chidori", "great_fireball", "phoenix_flower");
            case AWAKENED -> List.of("chidori", "great_fire_annihilation", "kirin", "lightning_hound", "dragon_flame");
            case CLAY_ARTIST -> List.of("exploding_clay_birds", "clay_spiders");
            case STITCHED -> com.tylermessick.shinobipath.invasion.AkatsukiFoes.heartJutsu(this);
            case ZEALOT -> List.of();
            case CROW -> List.of("great_fireball", "phoenix_flower", "amaterasu");
            case SHARK -> List.of("water_shark_bomb", "water_prison", "exploding_water_shockwave");
            case VESSEL -> switch (skin()) {
                case 1 -> List.of("great_fireball", "earth_dragon_bullets", "lightning_hound");
                case 5 -> List.of("water_dragon");
                default -> List.of();
            };
            case DARK_SELF -> List.of("rasengan", "great_fireball", "chidori");
            case MASKED_MAN -> com.tylermessick.shinobipath.invasion.MaskedMan.jutsu(this);
            case SPORE -> List.of();
            case OLD_GHOST -> com.tylermessick.shinobipath.invasion.OldGhost.jutsu(this);
            case SENTINEL -> List.of();
            case EMPRESS -> List.of();
            case HOLLOW_HEIR, HOLLOW_ELDER -> com.tylermessick.shinobipath.invasion.Wanderers11.jutsu(this);
            case DREAM_ECHO -> List.of("great_fireball");
            case REANIMATED -> switch (skin() % 3) { case 0 -> List.of("great_fireball", "great_fire_annihilation"); case 1 -> List.of("water_dragon", "water_prison"); default -> List.of("earth_wall", "rasengan"); };
            case RAIN_LORD -> List.of("water_dragon", "lightning_hound", "vacuum_blade", "water_shark_bomb");
            case RAIN_SHINOBI -> List.of("water_shark_bomb", "vacuum_blade");
            case MIRROR -> List.of();
            default -> List.of();
        };
    }

    boolean throws_() {
        return role() != Role.SWORDSMAN;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (role().boss() && allyOf == null && !waterClone && !getPersistentData().getBoolean("sp_intro") && getTarget() instanceof ServerPlayer) intro();
        if (waterClone) { if (bar != null) { bar.removeAllPlayers(); bar = null; } }
        if (bar != null) bar.setProgress(getHealth() / getMaxHealth());
        if (role().akatsuki()) com.tylermessick.shinobipath.invasion.AkatsukiFoes.tick(this);
        if (allyOf != null) {
            Player owner = level().getPlayerByUUID(allyOf);
            if (owner == null || level().getGameTime() > allyUntil) {
                Bosses.fx((net.minecraft.server.level.ServerLevel) level(), "impure_coffin", position().add(0, 1, 0), 1f, 30, null);
                discard();
                return;
            }
            Squad.keepUp(this, owner);
            LivingEntity want = owner.getLastHurtMob() != null && owner.getLastHurtMob().isAlive() ? owner.getLastHurtMob()
                    : owner.getLastHurtByMob() != null && owner.getLastHurtByMob().isAlive() ? owner.getLastHurtByMob() : null;
            if (want == this || (want instanceof NinjaFoe nf && allyOf.equals(nf.allyOf))) want = null;
            if (getTarget() instanceof Player pl && pl.getUUID().equals(allyOf)) setTarget(null);
            if (want != null && getTarget() != want) setTarget(want);
            if (getTarget() == null && distanceTo(owner) > 6) getNavigation().moveTo(owner, 1.1);
        }
        if ((role().boss() || missionFoe()) && role() != Role.EMPRESS && allyOf == null && tickCount % 40 == 7) partyScale();
        if (role() == Role.VESSEL || role() == Role.RAIN_LORD) RainVillage.tick(this);
        if (role() == Role.MASKED_MAN) com.tylermessick.shinobipath.invasion.MaskedMan.tick(this);
        if (role() == Role.OLD_GHOST) com.tylermessick.shinobipath.invasion.OldGhost.tick(this);
        if (role() == Role.SENTINEL) com.tylermessick.shinobipath.invasion.Ruins09.tick(this);
        if (role() == Role.EMPRESS) com.tylermessick.shinobipath.invasion.Empress.tick(this);
        if (role() == Role.HOLLOW_HEIR || role() == Role.HOLLOW_ELDER) com.tylermessick.shinobipath.invasion.Wanderers11.tick(this);
        LivingEntity t = getTarget();
        if (t == null || !t.isAlive()) return;
        double d = distanceTo(t);
        if (subCd > 0) subCd--;
        // thrown tools from range, kept up while closing in
        if (throws_() && --throwCd <= 0 && d > 5 && d < 20 && hasLineOfSight(t)) {
            throwAt(t, role() == Role.MIRROR ? 3 : role() == Role.BANDIT ? 1 : 1 + random.nextInt(2));
            throwCd = role() == Role.MIRROR ? 22 : role() == Role.BANDIT ? 50 : 34;
        }
        List<String> js = jutsu();
        if (hard() && !js.isEmpty()) {
            js = new java.util.ArrayList<>(js);
            js.addAll(hardExtra());
        }
        if (!js.isEmpty() && --jutsuCd <= 0 && d > 4 && d < 22 && hasLineOfSight(t)) {
            NpcCast.cast(this, js.get(random.nextInt(js.size())), t);
            jutsuCd = role().boss() ? 90 : role() == Role.SPAR ? 110 - Math.min(60, examRank * 12) : 160;
            if (hard()) jutsuCd = jutsuCd * 7 / 10;
            getNavigation().stop();
        }
        if ((role().boss() || com.tylermessick.shinobipath.invasion.ArcFoes.hasSpecial(role())) && !waterClone && --specialCd <= 0) {
            Bosses.special(this, t);
            specialCd = (role() == Role.SWORDSMAN ? 240 : 200) * (hard() ? 7 : 10) / 10;
        }
    }

    void throwAt(LivingEntity t, int n) {
        boolean star = role() == Role.MIRROR || random.nextBoolean();
        for (int i = 0; i < n; i++) {
            ItemStack s = new ItemStack(star ? GearReg.SHURIKEN.get() : GearReg.KUNAI.get());
            ThrownTool p = new ThrownTool(star ? GearReg.THROWN_SHURIKEN.get() : GearReg.THROWN_KUNAI.get(), this, level(), s);
            Vec3 aim = t.getEyePosition().add(0, -0.4, 0).subtract(getEyePosition());
            p.shoot(aim.x, aim.y + aim.horizontalDistance() * 0.08, aim.z, star ? 2.6f : 2.2f, 4f + i * 3f);
            p.setBaseDamage(star ? 1.0 : 1.6);
            p.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
            level().addFreshEntity(p);
        }
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.6f, 1.8f);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (waterClone && !level().isClientSide && !isRemoved()) {
            Bosses.fx((ServerLevel) level(), "water_burst", position().add(0, 0.9, 0), 1.3f, 14, null);
            discard();
            return true;
        }
        // Substitution: rogue ninja and bosses sometimes swap with a log as a heavy hit lands
        if (!level().isClientSide && subCd <= 0 && (role() == Role.ROGUE || role().boss() || (role() == Role.SPAR && examRank >= 3))
                && amount >= 6 && random.nextFloat() < (role().boss() ? 0.3f : 0.2f) && src.getEntity() != null) {
            subCd = 200;
            Bosses.substitute(this, src.getEntity());
            return false;
        }
        if (allyOf != null && src.getEntity() != null && (src.getEntity().getUUID().equals(allyOf)
                || src.getEntity() instanceof NinjaFoe nf && allyOf.equals(nf.allyOf))) return false;
        if (!level().isClientSide && role() == Role.MASKED_MAN) {
            amount = com.tylermessick.shinobipath.invasion.MaskedMan.onHurt(this, src, amount);
            if (amount <= 0) return false;
        }
        if (!level().isClientSide && role() == Role.OLD_GHOST) amount = com.tylermessick.shinobipath.invasion.OldGhost.onHurt(this, src, amount);
        if (!level().isClientSide && role() == Role.EMPRESS) amount = com.tylermessick.shinobipath.invasion.Empress.onHurt(this, src, amount);
        if (!level().isClientSide && role() == Role.HOLLOW_HEIR) {
            amount = com.tylermessick.shinobipath.invasion.Wanderers11.onHurt(this, src, amount);
            if (amount <= 0) return false;
        }
        if (!level().isClientSide && role() == Role.SENTINEL) {
            amount = com.tylermessick.shinobipath.invasion.Ruins09.onHurt(this, src, amount);
            if (amount <= 0) return false;
        }
        if (!level().isClientSide && role() == Role.REANIMATED && amount >= getHealth() && com.tylermessick.shinobipath.invasion.War08.reform(this)) return false;
        if (!level().isClientSide && role() == Role.VESSEL) {
            amount = RainVillage.onHurt(this, src, amount);
            if (amount <= 0) return false;
        }
        if (!level().isClientSide && role().akatsuki()) {
            float a = com.tylermessick.shinobipath.invasion.AkatsukiFoes.onHurt(this, src, amount);
            if (a <= 0) return false;
            amount = a;
        }
        boolean r = super.hurt(src, amount);
        if (!level().isClientSide && role() == Role.SPAR && getHealth() <= getMaxHealth() * 0.15f && isAlive()) {
            Exams.opponentYields(this);
        }
        if (!level().isClientSide && isAlive() && com.tylermessick.shinobipath.invasion.ArcFoes.yieldAt(this) > 0 && getHealth() <= getMaxHealth() * com.tylermessick.shinobipath.invasion.ArcFoes.yieldAt(this)) {
            com.tylermessick.shinobipath.invasion.ArcFoes.yielded(this);
        }
        if (!level().isClientSide && role() == Role.AMBUSHER && getHealth() <= getMaxHealth() * 0.35f && isAlive()) {
            ChuninExam.ambusherYields(this);
        }
        return r;
    }

    @Override
    public void die(DamageSource src) {
        if (allyOf != null) { super.die(src); return; }
        if (role() == Role.DARK_SELF && level() instanceof net.minecraft.server.level.ServerLevel msl) com.tylermessick.shinobipath.invasion.Mindscape.darkBeaten(msl);
        if (role() == Role.EMPRESS && !level().isClientSide) com.tylermessick.shinobipath.invasion.Empress.defeated(this);
        if (role() == Role.HOLLOW_HEIR && !level().isClientSide && allyOf == null) com.tylermessick.shinobipath.invasion.Wanderers11.heirDown(this, src);
        if (role() == Role.DREAM_ECHO && !level().isClientSide) com.tylermessick.shinobipath.invasion.Empress.echoDown(this);
        if (!level().isClientSide && role().boss() && !waterClone && src.getEntity() instanceof net.minecraft.server.level.ServerPlayer killer) {
            com.tylermessick.shinobipath.core.ShinobiData kd = killer.getData(com.tylermessick.shinobipath.core.ModAttachments.SHINOBI);
            boolean first = !kd.echoes.contains(role().id());
            kd.echoes.add(role().id());
            com.tylermessick.shinobipath.item.BingoBookItem.claim(killer, role(), first);
        }
        // boss drops (GDD): the Bone Wraith's blade and the Sand Warden's gourd, for whoever beats them
        if (!level().isClientSide && src.getEntity() instanceof net.minecraft.server.level.ServerPlayer) {
            if (role() == Role.BONE_WRAITH) spawnAtLocation(new ItemStack(com.tylermessick.shinobipath.invasion.InvasionReg.BONE_BLADE.get()));
            if (role() == Role.SAND_WARDEN) spawnAtLocation(new ItemStack(com.tylermessick.shinobipath.invasion.InvasionReg.SAND_GOURD.get()));
            // every boss leaves blood tags (GDD: crafting resources), more in Hard Mode
            if (role().boss() && allyOf == null && !waterClone) spawnAtLocation(new ItemStack(com.tylermessick.shinobipath.invasion.InvasionReg.BLOOD_TAG.get(), hard() ? 3 : 1 + random.nextInt(2)));
        }
        if (role() == Role.SPAR && !level().isClientSide) {
            Exams.opponentYields(this);
            return;
        }
        if (role() == Role.AMBUSHER && !level().isClientSide) {
            ChuninExam.ambusherYields(this);
            return;
        }
        if (role() == Role.EXAMINEE && !level().isClientSide && !carries.isEmpty()) ChuninExam.dropScroll(this);
        if (!level().isClientSide) com.tylermessick.shinobipath.invasion.ArcFoes.down(this, src);
        if (!level().isClientSide && role().boss() && src.getEntity() instanceof ServerPlayer killer) com.tylermessick.shinobipath.invasion.Rings.bossKilled(killer);
        super.die(src);
        if (!level().isClientSide) Missions.onFoeDown(this, src);
    }

    // ------------------------------------------------------------- boss bar and saving

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        if (bar != null) bar.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        if (bar != null) bar.removePlayer(p);
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return examFor == null && !role().boss() && role() != Role.EXAMINEE && super.removeWhenFarAway(d);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance diff, MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData out = super.finalizeSpawn(level, diff, reason, data);
        if (!configured) {
            Role r = getType() == VillageReg.ROGUE_NINJA.get() ? Role.ROGUE : Role.BANDIT;
            setup(r, random.nextInt(r.skins), r == Role.ROGUE ? 1 + random.nextInt(2) : 0);
        }
        return out;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putString("Role", entityData.get(ROLE));
        t.putInt("Skin", skin());
        t.putInt("Tier", tier());
        if (examFor != null) t.putUUID("ExamFor", examFor);
        if (allyOf != null) { t.putUUID("AllyOf", allyOf); t.putLong("AllyUntil", allyUntil); }
        t.putInt("ExamRank", examRank);
        t.putString("Carries", carries);
        t.putString("Entrant", entrant);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        float hp = getHealth();
        if (t.contains("Role")) setup(Role.byId(t.getString("Role")), t.getInt("Skin"), t.getInt("Tier"));
        setHealth(hp);
        if (t.hasUUID("ExamFor")) examFor = t.getUUID("ExamFor");
        if (t.hasUUID("AllyOf")) { allyOf = t.getUUID("AllyOf"); allyUntil = t.getLong("AllyUntil"); }
        examRank = t.getInt("ExamRank");
        carries = t.getString("Carries");
        entrant = t.getString("Entrant");
        if (examFor != null) discard(); // an exam does not survive a restart
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (bar != null) bar.removeAllPlayers();
    }

    /** Impure World Reincarnation: an echo of {@code role} rises beside {@code owner} and fights for them. */
    public static void raiseEcho(net.minecraft.server.level.ServerLevel sl, net.minecraft.server.level.ServerPlayer owner, Role role, net.minecraft.world.phys.Vec3 at, int life) {
        NinjaFoe f = VillageReg.SHINOBI.get().create(sl);
        if (f == null) return;
        f.setup(role, 0, 4);
        f.allyOf = owner.getUUID();
        f.allyUntil = sl.getGameTime() + life;
        f.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(f.getMaxHealth() * 0.6);
        f.setHealth(f.getMaxHealth());
        f.setCustomName(net.minecraft.network.chat.Component.translatable("npc.shinobipath.echo", net.minecraft.network.chat.Component.translatable(role.langKey())));
        f.moveTo(at.x, at.y, at.z, owner.getYRot(), 0);
        sl.addFreshEntity(f);
        Bosses.fx(sl, "impure_coffin", at.add(0, 1, 0), 1.2f, 30, null);
    }

    private static final net.minecraft.resources.ResourceLocation PARTY_HP = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("shinobipath", "party_hp");

    /** Bosses get tougher for a party (GDD: 1 to 8 players): +60% health and +15% damage per extra shinobi, never shrinking back mid-fight. */
    private void partyScale() {
        if (!(level() instanceof ServerLevel sl)) return;
        int n = (int) sl.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(48), p -> !p.isSpectator() && p.isAlive()).size();
        n = Math.min(n, 8);
        int seen = getPersistentData().getInt("sp_party");
        if (n <= seen || n <= 1) return;
        getPersistentData().putInt("sp_party", n);
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp == null) return;
        float ratio = getHealth() / getMaxHealth();
        hp.removeModifier(PARTY_HP);
        hp.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(PARTY_HP, (role().boss() ? 0.6 : 0.35) * (n - 1),
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        setHealth(getMaxHealth() * ratio);
        var dmg = getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.removeModifier(PARTY_DMG);
            dmg.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(PARTY_DMG, 0.15 * (n - 1),
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private static final net.minecraft.resources.ResourceLocation MISSION_HP = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("shinobipath", "mission_hp");
    private static final net.minecraft.resources.ResourceLocation MISSION_DMG = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("shinobipath", "mission_dmg");

    public boolean missionFoe() { return getPersistentData().getBoolean("sp_mission"); }

    /** Mission enemies hit harder and last longer than wandering ones (+40% health, +25% damage), and grow with a squad. */
    public NinjaFoe asMissionFoe() {
        getPersistentData().putBoolean("sp_mission", true);
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null && !hp.hasModifier(MISSION_HP)) {
            hp.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(MISSION_HP, 0.4,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            setHealth(getMaxHealth());
        }
        var dmg = getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null && !dmg.hasModifier(MISSION_DMG)) dmg.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(MISSION_DMG, 0.25,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        return this;
    }

    private static final net.minecraft.resources.ResourceLocation PARTY_DMG = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("shinobipath", "party_dmg");
    private static final net.minecraft.resources.ResourceLocation HARD_HP = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("shinobipath", "hard_hp");
    private static final net.minecraft.resources.ResourceLocation HARD_DMG = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("shinobipath", "hard_dmg");

    /** Hard Mode (GDD: unlocked after a first clear): more health and damage, extra jutsu, and a gold name. */
    public void makeHard() {
        getPersistentData().putBoolean("sp_hard", true);
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.removeModifier(HARD_HP);
            hp.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(HARD_HP, 0.5, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            setHealth(getMaxHealth());
        }
        var dmg = getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.removeModifier(HARD_DMG);
            dmg.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(HARD_DMG, 0.4, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        setCustomName(Component.translatable("npc.shinobipath.hard", getDisplayName()).withStyle(net.minecraft.ChatFormatting.GOLD));
        if (bar != null) bar.setName(getDisplayName());
    }

    public boolean hard() { return getPersistentData().getBoolean("sp_hard"); }

    /** Hard Mode's added jutsu: each named rogue gets moves from its own style, everyone else the heavy elemental three. */
    List<String> hardExtra() {
        return switch (role()) {
            case SWORDSMAN -> List.of("water_shark_bomb", "vacuum_blade");
            case SERPENT -> List.of("earth_dragon_bullets", "water_dragon");
            case SAND_WARDEN -> List.of("vacuum_blade", "great_breakthrough");
            case BONE_WRAITH -> List.of("earth_dragon_bullets", "vacuum_blade");
            case DEFECTOR -> List.of("kirin", "lightning_hound");
            case CROW -> List.of("dragon_flame", "great_fire_annihilation");
            case SHARK -> List.of("water_dragon", "vacuum_blade");
            case CLAY_ARTIST -> List.of("great_breakthrough", "phoenix_flower");
            default -> List.of("great_fire_annihilation", "lightning_hound", "water_shark_bomb");
        };
    }
}
