package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.BuessermalBlock;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Netherboden;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Buesser (Aschenland, friedlich, Zug, Schuldtraeger). Gehen hintereinander, jeder mit einem Stein vor der Brust
 * (docs/fremde/15-welle10a-nether.md, Abschnitt 5.5).
 * <ul>
 *     <li>Der Zug ordnet sich nach der UUID: Der Erste fuehrt, jeder andere geht seinem Vordermann nach. So bleibt die Reihe auch nach dem
 *     Neuladen dieselbe.</li>
 *     <li>Wer {@link #MIT} Ticks lang schleichend in {@link #NAH} Bloecken mitgeht, den fuehren sie an einen vergessenen Ort. Dort legen sie die Steine
 *     nieder und knien, es bleibt ein {@link BuessermalBlock}. Je Spieler einmal je Spieltag, nur auf natuerlichem Boden, nie an bewohnten Orten.</li>
 *     <li>Wer einen schlaegt, bekommt dessen Stein aufgebuerdet ({@link FremdeEffekte#BUSSLAST}). Gegenwehr gibt es nicht.</li>
 * </ul>
 */
public class Buesser extends NeutralesWesen
{
    public static final double NAH = 6;
    public static final int MIT = 60;
    /** So weit fuehren sie: Luftlinie oder gelaufener Weg, und spaetestens nach so vielen Ticks. */
    public static final double LUFTLINIE = 45;
    public static final double WEG = 75;
    public static final int FRIST = 2000;
    public static final int LAST_DAUER = 1200;
    public static final int STEIN_WIEDER = 24000;
    /** So lange knien sie, und wann danach die Steine liegen. */
    public static final int KNIEN = 220;
    private static final int NIEDERLEGEN = 90;
    private static final double ZUG = 24;
    private static final double REIHE = 2.0;
    private static final int VERLOREN = 200;
    private static final double KREIS = 1.9;
    private static final String TAG = "fremde.buesser";
    private static final RawAnimation KNIET = RawAnimation.begin().thenLoop("misc.knien");
    private static final RawAnimation GIBT = RawAnimation.begin().thenPlay("misc.geben");
    private static final EntityDataAccessor<Boolean> STEIN = SynchedEntityData.defineId(Buesser.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> KNIEND = SynchedEntityData.defineId(Buesser.class, EntityDataSerializers.BOOLEAN);

    private int steinWieder;
    private List<Buesser> zug = List.of(this);

    // Nur beim Ersten des Zugs
    private Player gast;
    private int mit;
    private int verloren;
    private int unterwegs;
    private double gelaufen;
    private Vec3 aufbruch;
    private Vec3 zuletzt = Vec3.ZERO;
    private BlockPos mal;
    private int knien;
    private int halt;
    private int tausch = 600;

    public Buesser(final EntityType<? extends Buesser> type, final Level level)
    {
        super(type, level);
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.15).add(Attributes.FOLLOW_RANGE, 24)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(STEIN, true);
        builder.define(KNIEND, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ImZug());
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    /** Einer von vieren geht leer: Er kann einem anderen die Last abnehmen. */
    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance schwierigkeit, final MobSpawnType grund, final SpawnGroupData gruppe)
    {
        stein(random.nextInt(4) != 0);
        return super.finalizeSpawn(level, schwierigkeit, grund, gruppe);
    }

    // ---------------------------------------------------------------- Stein

    public boolean stein()
    {
        return entityData.get(STEIN);
    }

    public void stein(final boolean da)
    {
        entityData.set(STEIN, da);
        steinWieder = da ? 0 : STEIN_WIEDER;
    }

    /** Beim Erloesen, wenn er selbst nicht mehr handelt. */
    public void knie()
    {
        entityData.set(KNIEND, true);
    }

    public boolean kniet()
    {
        return entityData.get(KNIEND);
    }

    private void steinFaellt()
    {
        if (level() instanceof ServerLevel sl)
        {
            stein(false);
            sl.playSound(null, blockPosition(), FremdeSounds.BUESSER_STEIN.get(), SoundSource.NEUTRAL, 1f, 0.8f);
            final Vec3 vorn = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.4));
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()), vorn.x, getY() + 0.9, vorn.z, 16, 0.2, 0.2, 0.2, 0.05);
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && stein() && quelle.getEntity() instanceof LivingEntity taeter && taeter != this)
        {
            steinFaellt();
            taeter.addEffect(new MobEffectInstance(FremdeEffekte.BUSSLAST, LAST_DAUER), this);
        }
        return getroffen;
    }

    @Override
    public void die(final DamageSource quelle)
    {
        super.die(quelle);
        if (stein())
        {
            steinFaellt();
        }
    }

    // ---------------------------------------------------------------- Zug

    public Buesser erster()
    {
        return zug.getFirst();
    }

    /** Fuehrt der Zug gerade jemanden? */
    public Player gast()
    {
        return erster().gast;
    }

    /** Wo sie die Steine niederlegen, sobald sie dort sind. */
    public BlockPos mal()
    {
        return erster().mal;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (tickCount % 20 == 0 || zug.stream().anyMatch(b -> !b.isAlive()))
        {
            zug = level().getEntitiesOfClass(Buesser.class, getBoundingBox().inflate(ZUG, 10, ZUG), b -> b == this || b.isAlive()).stream()
                    .sorted(Comparator.comparing(b -> b.getUUID())).toList();
        }
        if (steinWieder > 0 && --steinWieder == 0)
        {
            stein(true);
        }
        if (erster() == this && level() instanceof ServerLevel sl)
        {
            fuehren(sl);
        }
        else if (gast != null || mal != null)
        {
            aufhoeren();
        }
        entityData.set(KNIEND, mal() != null && erster().knien > 0);
    }

    private void aufhoeren()
    {
        gast = null;
        mal = null;
        mit = 0;
        knien = 0;
    }

    private static boolean gehtMit(final Player p, final List<Buesser> zug)
    {
        return p.isAlive() && !p.isSpectator() && p.isShiftKeyDown() && zug.stream().anyMatch(b -> b.distanceToSqr(p) < NAH * NAH);
    }

    private void fuehren(final ServerLevel sl)
    {
        if (mal != null)
        {
            niederlegen(sl);
            return;
        }
        if (halt > 0)
        {
            halt--;
        }
        if (gast == null)
        {
            tauschen();
            if (tickCount % 10 == 0)
            {
                final Player p = sl.players().stream().filter(s -> gehtMit(s, zug)).findFirst().orElse(null);
                mit = p == null ? 0 : mit + 10;
                if (mit >= MIT && darf(p))
                {
                    gast = p;
                    aufbruch = position();
                    zuletzt = position();
                    gelaufen = 0;
                    unterwegs = 0;
                    verloren = 0;
                    halt = 0;
                }
            }
            return;
        }
        unterwegs++;
        verloren = gehtMit(gast, zug) ? 0 : verloren + 1;
        if (verloren > VERLOREN || gast.level() != sl)
        {
            aufhoeren();
            return;
        }
        if (unterwegs % 20 != 0)
        {
            return;
        }
        gelaufen += position().subtract(zuletzt).horizontalDistance();
        zuletzt = position();
        final double weit = position().subtract(aufbruch).horizontalDistance();
        if (weit >= LUFTLINIE || gelaufen >= WEG || unterwegs >= FRIST)
        {
            mal = platz(sl);
            if (mal == null && unterwegs >= FRIST + 600)
            {
                aufhoeren();
            }
        }
    }

    /** Einmal je Spieltag, und nur, wenn noch jemand einen Stein traegt. */
    public boolean darf(final Player p)
    {
        final CompoundTag bleibt = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        return zug.stream().anyMatch(Buesser::stein) && !Ziele.bewohnt(p) && p.getServer() != null
                && !(bleibt.contains(TAG) && bleibt.getLong(TAG) == FremdeDaten.get(p.getServer()).spieltag());
    }

    /** Natuerlicher Boden in der Naehe, an keinem bewohnten Ort. */
    private BlockPos platz(final ServerLevel sl)
    {
        if (Ruhe.bewohnt(Zivilisation.grad(sl, blockPosition())))
        {
            return null;
        }
        for (int i = 0; i < 40; i++)
        {
            final BlockPos p = blockPosition().offset(random.nextInt(9) - 4, random.nextInt(5) - 2, random.nextInt(9) - 4);
            if (Netherboden.lage(sl, p) != null && sl.getBlockState(p).canBeReplaced() && FremdeItems.BUESSERMAL.get().defaultBlockState().canSurvive(sl, p))
            {
                return p;
            }
        }
        return null;
    }

    /** Alle im Kreis um die Stelle: hinknien, Steine niederlegen, noch eine Weile bleiben. */
    private void niederlegen(final ServerLevel sl)
    {
        if (knien == 0)
        {
            unterwegs++;
            final boolean alleDa = zug.stream().allMatch(b -> b.distanceToSqr(Vec3.atBottomCenterOf(mal)) < (KREIS + 1.2) * (KREIS + 1.2));
            if (!alleDa && unterwegs < FRIST + 800 || position().distanceToSqr(Vec3.atBottomCenterOf(mal)) > 5 * 5)
            {
                if (unterwegs > FRIST + 1200)
                {
                    aufhoeren();
                }
                return;
            }
            knien = 1;
            return;
        }
        knien++;
        if (knien == NIEDERLEGEN - 20)
        {
            zug.stream().filter(Buesser::stein).forEach(b -> b.triggerAnim("ausloeser", "geben"));
        }
        if (knien == NIEDERLEGEN)
        {
            ablegen(sl);
        }
        if (knien > KNIEN)
        {
            aufhoeren();
            halt = 40;
        }
    }

    private void ablegen(final ServerLevel sl)
    {
        if (!sl.getBlockState(mal).canBeReplaced() || !FremdeItems.BUESSERMAL.get().defaultBlockState().canSurvive(sl, mal))
        {
            return;
        }
        zug.forEach(b -> b.stein(false));
        BuessermalBlock.setze(sl, mal);
        sl.playSound(null, mal, FremdeSounds.BUESSER_STEIN.get(), SoundSource.NEUTRAL, 1f, 0.6f);
        if (gast != null && gast.getServer() != null)
        {
            final CompoundTag bleibt = gast.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            bleibt.putLong(TAG, FremdeDaten.get(gast.getServer()).spieltag());
            gast.getPersistentData().put(Player.PERSISTED_NBT_TAG, bleibt);
        }
    }

    /** Von Zeit zu Zeit haelt der Zug, und einer ohne Stein nimmt einem anderen seinen ab. */
    private void tauschen()
    {
        if (--tausch > 0)
        {
            if (halt != 20)
            {
                return;
            }
            // Mitten im Halt wechselt der Stein den Traeger
            final Buesser gibt = zug.stream().filter(b -> b.geben != null).findFirst().orElse(null);
            if (gibt != null)
            {
                if (gibt.stein() && gibt.geben.isAlive() && !gibt.geben.stein())
                {
                    gibt.stein(false);
                    gibt.geben.stein(true);
                }
                gibt.geben = null;
            }
            return;
        }
        tausch = 900 + random.nextInt(900);
        final Buesser nimmt = zug.stream().filter(b -> !b.stein()).findFirst().orElse(null);
        final Buesser gibt = nimmt == null ? null : zug.stream().filter(b -> b.stein() && b.distanceToSqr(nimmt) < 5 * 5).min(Comparator.comparingDouble(nimmt::distanceToSqr)).orElse(null);
        if (gibt != null)
        {
            halt = 40;
            gibt.geben = nimmt;
            gibt.getLookControl().setLookAt(nimmt);
            gibt.triggerAnim("ausloeser", "geben");
        }
    }

    /** Wem er gerade seinen Stein gibt. */
    private Buesser geben;

    // ---------------------------------------------------------------- Speichern, Animation

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Stein", stein());
        tag.putInt("SteinWieder", steinWieder);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        stein(!tag.contains("Stein") || tag.getBoolean("Stein"));
        steinWieder = tag.getInt("SteinWieder");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(kniet() ? KNIET : state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        controllers.add(Animationen.ausloeser(this, "geben", GIBT));
    }

    // ---------------------------------------------------------------- Ziel

    /** Der Erste geht, die anderen folgen ihrem Vordermann. Beim Mal stellen sich alle im Kreis auf. */
    private final class ImZug extends Goal
    {
        private float richtung = random.nextFloat() * 360;
        private int neuerWeg;
        private int rast;

        ImZug()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            final Buesser vorn = erster();
            if (vorn.mal != null)
            {
                zumMal(vorn);
            }
            else if (vorn.halt > 0)
            {
                getNavigation().stop();
                if (geben != null)
                {
                    getLookControl().setLookAt(geben, 30f, 30f);
                }
            }
            else if (vorn == Buesser.this)
            {
                vorangehen();
            }
            else
            {
                folgen(zug.get(Math.max(0, zug.indexOf(Buesser.this) - 1)));
            }
        }

        private void folgen(final Buesser vordermann)
        {
            final double weit = distanceToSqr(vordermann);
            if (weit < REIHE * REIHE)
            {
                getNavigation().stop();
            }
            else if (--neuerWeg <= 0)
            {
                neuerWeg = 8;
                getNavigation().moveTo(vordermann, weit > 5 * 5 ? 1.35 : 1.05);
            }
        }

        private void vorangehen()
        {
            // Bleibt einer zurueck, wartet der Zug
            if (zug.stream().anyMatch(b -> b.distanceToSqr(Buesser.this) > 14 * 14) && gast == null || !getNavigation().isDone() && --neuerWeg > 0)
            {
                return;
            }
            if (gast == null && --rast > 0)
            {
                return;
            }
            neuerWeg = 200;
            rast = random.nextInt(4) == 0 ? 100 + random.nextInt(160) : 0;
            for (int i = 0; i < 8; i++)
            {
                final Vec3 hin = position().add(Vec3.directionFromRotation(0, richtung).scale(16));
                final Vec3 p = DefaultRandomPos.getPosTowards(Buesser.this, 12, 6, hin, Mth.PI / 5);
                if (p != null && p.distanceToSqr(position()) > 4 * 4 && getNavigation().moveTo(p.x, p.y, p.z, 1.0))
                {
                    richtung += random.nextFloat() * 16 - 8;
                    return;
                }
                // Hier geht es nicht weiter: ein Stueck drehen
                richtung += (random.nextBoolean() ? 1 : -1) * (30 + random.nextInt(50));
            }
        }

        private void zumMal(final Buesser vorn)
        {
            final Vec3 mitte = Vec3.atBottomCenterOf(vorn.mal);
            if (vorn.knien > 0)
            {
                getNavigation().stop();
                getLookControl().setLookAt(mitte.x, mitte.y, mitte.z, 30f, 40f);
                final float dreh = (float) (Mth.atan2(mitte.z - getZ(), mitte.x - getX()) * Mth.RAD_TO_DEG) - 90;
                setYRot(Mth.approachDegrees(getYRot(), dreh, 12));
                yBodyRot = getYRot();
                return;
            }
            if (--neuerWeg <= 0 || neuerWeg > 20)
            {
                neuerWeg = 20;
                final double w = Math.PI * 2 * Math.max(0, vorn.zug.indexOf(Buesser.this)) / vorn.zug.size();
                getNavigation().moveTo(mitte.x + Math.cos(w) * KREIS, mitte.y, mitte.z + Math.sin(w) * KREIS, 1.05);
            }
        }
    }
}
