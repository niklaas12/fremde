package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.kryptid.Bergbrot;
import fantasyserver.fremde.kryptid.Kryptiden;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Bergmoench (docs/fremde/10-kryptiden.md, Abschnitt 3.7): legendaer, tiefer Untergrund in Ring 3 und 4, nicht zu toeten. Startwerte.
 * <ul>
 *     <li>Sein Licht: Sieht ihn niemand, geht er durch den Fels an eine Stelle, die ein Spieler von fern sieht. Kommt ihm einer auf
 *     {@link #NAHE} Bloecke nahe, geht er fort.</li>
 *     <li>Grubenlampe: Wer im Dunkeln steht und kein Licht mehr bei sich hat ({@link #GRUBENLICHT}), dem stellt er eine hin, jedem
 *     einmal je Erscheinen.</li>
 *     <li>Pfennigbrot: Wo ein Spieler ihn sieht, merkt sich {@link Bergbrot} die Stelle.</li>
 *     <li>Wer ihn angreift, den haucht er an: Er holt {@link #HOLEN_TICKS} Ticks Luft, dann Dunkelheit und Verdorren,
 *     {@link #HAUCH_TICKS} Ticks. Wer bis dahin weiter als {@link #HAUCH_WEITE} Bloecke weg ist, den trifft es nicht.</li>
 * </ul>
 */
public class Bergmoench extends NeutralesWesen implements Kryptid, SeltenesWesen
{
    public static final TagKey<Item> GRUBENLICHT = TagKey.create(Registries.ITEM, Fremde.id("grubenlicht"));
    public static final double NAHE = 8.0;
    public static final double SICHT = 48.0;
    public static final double FERN_MIN = 16.0;
    public static final double FERN_MAX = 32.0;
    public static final int DUNKEL = 4;
    public static final int HAUCH_TICKS = 200;
    public static final double HAUCH_WEITE = 24.0;
    /** Bis er sich vorbeugt und ausatmet (attack.hauch bei 0,8 s, dazu 2 Ticks Uebergang). */
    public static final int HOLEN_TICKS = 18;
    /** So lange bleibt er nach Gabe oder Hauch stehen. */
    public static final int BLEIBT_TICKS = 60;

    private static final RawAnimation HAUCH = RawAnimation.begin().thenPlay("attack.hauch");
    private static final RawAnimation GEBEN = RawAnimation.begin().thenPlay("misc.geben");

    private final Verweilen verweilen = new Verweilen();
    private final Set<UUID> beschenkt = new HashSet<>();
    private final Set<UUID> bemerkt = new HashSet<>();
    private int bleibt;
    private int ungesehen;
    private int hauchPause;
    private int holt;
    private Player opfer;

    public Bergmoench(final EntityType<? extends Bergmoench> type, final Level level)
    {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200)
                .add(Attributes.MOVEMENT_SPEED, 0.16)
                .add(Attributes.ATTACK_DAMAGE, 1)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0, 0.0005f));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 32f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public int spurForm()
    {
        return -1;
    }

    @Override
    public boolean removeWhenFarAway(final double abstandQuadrat)
    {
        return false;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    protected void doPush(final Entity e)
    {
    }

    @Override
    public boolean isInvulnerableTo(final DamageSource quelle)
    {
        return !quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    // ---------------------------------------------------------------- Hauch

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (!isInvulnerableTo(quelle))
        {
            return super.hurt(quelle, menge);
        }
        if (level() instanceof ServerLevel && quelle.getEntity() instanceof Player p && !p.isCreative() && distanceTo(p) <= HAUCH_WEITE)
        {
            holeLuft(p);
        }
        return false;
    }

    /** Wendet sich dem Angreifer zu und holt Luft. Nicht waehrend der Pause. */
    private void holeLuft(final Player p)
    {
        if (hauchPause > 0)
        {
            return;
        }
        hauchPause = BLEIBT_TICKS;
        bleibt = BLEIBT_TICKS;
        getNavigation().stop();
        lookAt(p, 360f, 360f);
        yBodyRot = getYRot();
        holt = HOLEN_TICKS;
        opfer = p;
        triggerAnim("ausloeser", "hauch");
    }

    /** Atmet aus: Dunkelheit und Verdorren fuer den Angreifer, wenn er noch in Reichweite ist. */
    private void hauche(final ServerLevel sl, final Player p)
    {
        if (!p.isAlive() || p.level() != sl || distanceTo(p) > HAUCH_WEITE)
        {
            return;
        }
        lookAt(p, 360f, 360f);
        yBodyRot = getYRot();
        sl.playSound(null, blockPosition(), FremdeSounds.BERGMOENCH_HAUCH.get(), SoundSource.HOSTILE, 2f, 1f);
        final Vec3 zu = p.getEyePosition().subtract(getEyePosition());
        final int schritte = Math.max(4, (int) (zu.length() * 3));
        for (int i = 2; i < schritte; i++)
        {
            final Vec3 q = getEyePosition().add(zu.scale((double) i / schritte));
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, q.x, q.y, q.z, 2, 0.15, 0.15, 0.15, 0.01);
        }
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, HAUCH_TICKS), this);
        p.addEffect(new MobEffectInstance(MobEffects.WITHER, HAUCH_TICKS), this);
        if (p instanceof ServerPlayer sp)
        {
            Kryptiden.erfahren(sp, this, BestiariumWissen.BEOBACHTET);
        }
    }

    // ---------------------------------------------------------------- Ablauf

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || !isAlive())
        {
            return;
        }
        clearFire();
        if (hauchPause > 0)
        {
            hauchPause--;
        }
        if (bleibt > 0)
        {
            bleibt--;
            getNavigation().stop();
        }
        if (holt > 0 && --holt == 0)
        {
            hauche(sl, opfer);
            opfer = null;
        }
        if (verweilen.tick(this))
        {
            SeltenesWesen.weiterziehen(this);
            return;
        }
        if (isNoAi() || tickCount % 10 != 0)
        {
            return;
        }
        sichtung(sl);
        if (bleibt > 0)
        {
            return;
        }
        if (tickCount % 40 == 0)
        {
            for (final ServerPlayer p : sl.players())
            {
                if (p.distanceToSqr(this) <= SICHT * SICHT && imFinstern(p) && stelleLampe(p))
                {
                    return;
                }
            }
        }
        final Player naechster = sl.getNearestPlayer(getX(), getY(), getZ(), SICHT, true);
        if (naechster == null)
        {
            return;
        }
        if (distanceTo(naechster) < NAHE)
        {
            gehe(sl, naechster, FERN_MIN, FERN_MAX);
        }
        else if (ungesehen >= 200)
        {
            ungesehen = 0;
            gehe(sl, naechster, FERN_MIN, FERN_MAX);
        }
    }

    /** Wer ihn sieht: Die Stelle gilt fuers Pfennigbrot. */
    private void sichtung(final ServerLevel sl)
    {
        boolean gesehen = false;
        for (final ServerPlayer p : sl.players())
        {
            if (p.isSpectator() || p.distanceToSqr(this) > SICHT * SICHT || !p.hasLineOfSight(this))
            {
                continue;
            }
            gesehen = true;
            if (p.getViewVector(1f).dot(getEyePosition().subtract(p.getEyePosition()).normalize()) >= 0.85)
            {
                gesichtet(sl, p);
            }
        }
        ungesehen = gesehen ? 0 : ungesehen + 10;
    }

    /** Ein Spieler hat ihn hier gesehen. */
    public void gesichtet(final ServerLevel sl, final ServerPlayer p)
    {
        Kryptiden.erfahren(p, this, BestiariumWissen.GESICHTET);
        if (onGround())
        {
            Bergbrot.merke(sl, blockPosition());
        }
        if (bemerkt.add(p.getUUID()))
        {
            p.displayClientMessage(Component.translatable("entity.fremde.bergmoench.licht").withStyle(ChatFormatting.GRAY), true);
        }
    }

    /**
     * Geht durch den Fels an eine Stelle, die dieser Spieler sieht, {@code min} bis {@code max} Bloecke von ihm entfernt.
     *
     * @return false, wenn es keine gibt (dann bleibt er, wo er ist)
     */
    public boolean gehe(final ServerLevel sl, final Player p, final double min, final double max)
    {
        final BlockPos ziel = platz(sl, p, min, max);
        if (ziel == null)
        {
            return false;
        }
        verwehe(sl);
        moveTo(ziel.getX() + 0.5, ziel.getY(), ziel.getZ() + 0.5, getYRot(), 0);
        getNavigation().stop();
        lookAt(p, 360f, 360f);
        yBodyRot = getYRot();
        verwehe(sl);
        return true;
    }

    private void verwehe(final ServerLevel sl)
    {
        final BlockState boden = sl.getBlockState(blockPosition().below());
        if (!boden.isAir())
        {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, boden), getX(), getY() + 1.5, getZ(), 30, 0.5, 1.2, 0.5, 0.02);
        }
        sl.playSound(null, blockPosition(), FremdeSounds.BERGMOENCH_KLOPFEN.get(), SoundSource.NEUTRAL, 1.5f, 1f);
    }

    private BlockPos platz(final ServerLevel sl, final Player p, final double min, final double max)
    {
        for (int i = 0; i < 60; i++)
        {
            final double w = random.nextDouble() * Math.PI * 2;
            final double weit = min + random.nextDouble() * (max - min);
            final BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(Mth.floor(p.getX() + Math.cos(w) * weit), p.getBlockY() + 6, Mth.floor(p.getZ() + Math.sin(w) * weit));
            if (!sl.isPositionEntityTicking(q))
            {
                continue;
            }
            for (int dy = 0; dy < 14; dy++, q.move(0, -1, 0))
            {
                if (sl.getBlockState(q.below()).isFaceSturdy(sl, q.below(), Direction.UP) && sl.getFluidState(q).isEmpty() && !sl.canSeeSky(q)
                        && sl.noCollision(getType().getSpawnAABB(q.getX() + 0.5, q.getY(), q.getZ() + 0.5)) && sieht(sl, p, q))
                {
                    return q.immutable();
                }
            }
        }
        return null;
    }

    private static boolean sieht(final ServerLevel sl, final Player p, final BlockPos q)
    {
        return sl.clip(new ClipContext(p.getEyePosition(), Vec3.atBottomCenterOf(q).add(0, 2.8, 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p))
                .getType() == HitResult.Type.MISS;
    }

    // ---------------------------------------------------------------- Grubenlampe

    /** Steht unter Tage im Finstern und hat kein Licht mehr bei sich. */
    public boolean imFinstern(final ServerPlayer p)
    {
        if (p.isCreative() || p.isSpectator() || !p.isAlive() || beschenkt.contains(p.getUUID()) || level().canSeeSky(p.blockPosition())
                || level().getBrightness(LightLayer.BLOCK, p.blockPosition()) >= DUNKEL)
        {
            return false;
        }
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
        {
            final ItemStack s = p.getInventory().getItem(i);
            if (s.is(GRUBENLICHT))
            {
                return false;
            }
        }
        return true;
    }

    /** Stellt dem Spieler eine ewige Grubenlampe hin, jedem einmal je Erscheinen. */
    public boolean stelleLampe(final ServerPlayer p)
    {
        final ServerLevel sl = p.serverLevel();
        final BlockState lampe = FremdeItems.GRUBENLAMPE.get().defaultBlockState();
        for (final BlockPos q : BlockPos.withinManhattan(p.blockPosition(), 2, 1, 2))
        {
            if (q.equals(p.blockPosition()) || !sl.getBlockState(q).isAir() || !lampe.canSurvive(sl, q))
            {
                continue;
            }
            beschenkt.add(p.getUUID());
            gehe(sl, p, 3, 7);
            sl.setBlock(q, lampe, 3);
            sl.sendParticles(ParticleTypes.SMALL_FLAME, q.getX() + 0.5, q.getY() + 0.4, q.getZ() + 0.5, 12, 0.2, 0.2, 0.2, 0.01);
            sl.playSound(null, q, net.minecraft.sounds.SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 1f, 0.7f);
            triggerAnim("ausloeser", "geben");
            bleibt = BLEIBT_TICKS;
            p.displayClientMessage(Component.translatable("entity.fremde.bergmoench.lampe").withStyle(ChatFormatting.GOLD), true);
            Kryptiden.erfahren(p, this, BestiariumWissen.ERFORSCHT);
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- Speichern, Darstellung

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        verweilen.speichern(tag);
        final ListTag liste = new ListTag();
        beschenkt.forEach(u -> liste.add(NbtUtils.createUUID(u)));
        tag.put("Beschenkt", liste);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
        beschenkt.clear();
        tag.getList("Beschenkt", Tag.TAG_INT_ARRAY).forEach(e -> beschenkt.add(NbtUtils.loadUUID(e)));
    }

    @Override
    public void registerControllers(final software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, null);
        controllers.add(Animationen.ausloeser(this, "hauch", HAUCH).triggerableAnim("geben", GEBEN));
    }
}
