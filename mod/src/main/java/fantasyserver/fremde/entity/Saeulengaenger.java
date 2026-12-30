package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.BlockEvent;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Saeulengaenger (Tiefe Glut, neutral, gross, Gefallene Tiere). Steht als Basaltsaeule in den Deltas, bis er losgeht
 * (docs/fremde/16-welle10b-nether.md, Abschnitt 2.2).
 * <ul>
 *     <li>Steht mehrere Minuten still, fest wie ein Block, zieht dann ein Stueck weiter. Staub und ein Glimmen in der Fuge verraten ihn.</li>
 *     <li>Wer in {@link #HOERT} Bloecken Basalt abbaut, stoert ihn. Beim {@link #GEDULD}. Mal erhebt er sich und geht fort.</li>
 *     <li>Greift nur an, wer ihn schlaegt: stampft mit {@link #AUSHOLEN} Ticks Ansage. Spitzhacken treffen ihn voll, alles andere zur Haelfte.</li>
 * </ul>
 */
public class Saeulengaenger extends NeutralesWesen
{
    public static final double HOERT = 7;
    public static final int GEDULD = 3;
    public static final int GESTOERT = 1200;
    public static final double STAMPF_WEITE = 3.5;
    /** Bis er aufschlaegt (attack.stampfen bei 0,7 s, dazu 2 Ticks Uebergang). */
    public static final int AUSHOLEN = 16;
    public static final int PAUSE = 60;
    public static final float OHNE_HACKE = 0.5f;
    private static final RawAnimation STEHEN = RawAnimation.begin().thenLoop("misc.stehen");
    private static final RawAnimation STAMPFEN = RawAnimation.begin().thenPlay("attack.stampfen");
    private static final EntityDataAccessor<Boolean> STEHT = SynchedEntityData.defineId(Saeulengaenger.class, EntityDataSerializers.BOOLEAN);

    private int wechsel = 200;
    private int gestoert;
    private int gestoertRest;
    private int holtAus;
    private int pause;

    public Saeulengaenger(final EntityType<? extends Saeulengaenger> type, final Level level)
    {
        super(type, level);
        xpReward = 15;
        setPathfindingMalus(PathType.LAVA, -1);
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 90).add(Attributes.ARMOR, 12).add(Attributes.ATTACK_DAMAGE, 12)
                .add(Attributes.MOVEMENT_SPEED, 0.16).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 20).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(STEHT, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true)
        {
            @Override
            protected void checkAndPerformAttack(final LivingEntity ziel)
            {
                if (holtAus <= 0 && pause <= 0 && distanceTo(ziel) < STAMPF_WEITE && getSensing().hasLineOfSight(ziel))
                {
                    holeAus();
                }
            }
        });
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9)
        {
            {
                // Er ist nur kurz unterwegs, also nicht erst nach langem Zoegern
                interval = 40;
            }

            @Override
            public boolean canUse()
            {
                return !steht() && super.canUse();
            }
        });
        goalSelector.addGoal(7, new RandomLookAroundGoal(this)
        {
            @Override
            public boolean canUse()
            {
                return !steht() && super.canUse();
            }
        });
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    // ---------------------------------------------------------------- Stehen

    public boolean steht()
    {
        return entityData.get(STEHT);
    }

    /** Fest wie ein Block, solange er steht. */
    @Override
    public boolean canBeCollidedWith()
    {
        return steht() && isAlive();
    }

    @Override
    public boolean isPushable()
    {
        return !steht() && super.isPushable();
    }

    /** Stellt sich gerade auf die Mitte des Blocks, wie eine Saeule. */
    public void stelleDich()
    {
        final Vec3 mitte = new Vec3(blockPosition().getX() + 0.5, getY(), blockPosition().getZ() + 0.5);
        if (level().noCollision(this, getBoundingBox().move(mitte.subtract(position()))))
        {
            setPos(mitte);
        }
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        gerade();
        gestoert = 0;
        entityData.set(STEHT, true);
        wechsel = 2400 + random.nextInt(3600);
    }

    private void gerade()
    {
        final float winkel = Math.round(getYRot() / 90f) * 90f;
        setYRot(winkel);
        yBodyRot = winkel;
        yHeadRot = winkel;
        setXRot(0);
    }

    /** Erhebt sich und zieht eine Weile umher. */
    public void erhebe()
    {
        if (!steht())
        {
            return;
        }
        entityData.set(STEHT, false);
        wechsel = 400 + random.nextInt(500);
        playSound(FremdeSounds.SAEULENGAENGER_ERHEBEN.get(), 1.4f, 0.8f);
        staub(24);
    }

    private void staub(final int n)
    {
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState()), getX(), getY() + 2.9, getZ(), n, 0.5, 0.9, 0.5, 0.02);
        }
    }

    private boolean beiBasalt()
    {
        for (final BlockPos q : BlockPos.betweenClosed(blockPosition().offset(-2, -1, -2), blockPosition().offset(2, 1, 2)))
        {
            if (basalt(level().getBlockState(q)))
            {
                return true;
            }
        }
        return false;
    }

    public static boolean basalt(final BlockState b)
    {
        return b.is(Blocks.BASALT) || b.is(Blocks.SMOOTH_BASALT) || b.is(Blocks.POLISHED_BASALT);
    }

    /** Basalt neben ihm wird abgebaut: Erst knirscht er nur, dann reicht es ihm. */
    public void stoere(final Player wer)
    {
        if (!steht())
        {
            return;
        }
        gestoertRest = GESTOERT;
        playSound(FremdeSounds.SAEULENGAENGER_KNIRSCHEN.get(), 1f + gestoert * 0.3f, 1f - gestoert * 0.15f);
        staub(8 + gestoert * 8);
        if (++gestoert < GEDULD)
        {
            return;
        }
        erhebe();
        for (int i = 0; i < 10; i++)
        {
            final Vec3 fort = DefaultRandomPos.getPosAway(this, 16, 5, wer.position());
            if (fort != null && fort.distanceTo(position()) > 5 && getNavigation().moveTo(fort.x, fort.y, fort.z, 1.1))
            {
                return;
            }
        }
    }

    public static void onBlockAbbau(final BlockEvent.BreakEvent e)
    {
        if (!e.isCanceled() && e.getLevel() instanceof ServerLevel sl && basalt(e.getState()))
        {
            sl.getEntitiesOfClass(Saeulengaenger.class, new AABB(e.getPos()).inflate(HOERT), s -> s.isAlive() && s.steht()).forEach(s -> s.stoere(e.getPlayer()));
        }
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        pause = Math.max(0, pause - 1);
        if (gestoertRest > 0 && --gestoertRest == 0)
        {
            gestoert = 0;
        }
        final LivingEntity ziel = getTarget();
        if (steht())
        {
            getNavigation().stop();
            gerade();
            if (tickCount % 90 == 0)
            {
                staub(3);
            }
            if (ziel != null || --wechsel <= 0)
            {
                erhebe();
            }
            return;
        }
        if (holtAus > 0)
        {
            getNavigation().stop();
            if (--holtAus == 0)
            {
                stampfe();
            }
            return;
        }
        if (ziel == null && onGround() && --wechsel <= 0)
        {
            // Lieber neben Basalt. Findet er lange keinen, bleibt er stehen, wo er ist
            if (beiBasalt() || wechsel < -600)
            {
                stelleDich();
            }
        }
    }

    // ---------------------------------------------------------------- Kampf

    public boolean holtAus()
    {
        return holtAus > 0;
    }

    public void holeAus()
    {
        holtAus = AUSHOLEN;
        pause = PAUSE;
        triggerAnim("ausloeser", "stampfen");
    }

    /** @return Anzahl getroffener Lebewesen */
    public int stampfe()
    {
        if (!(level() instanceof ServerLevel sl))
        {
            return 0;
        }
        sl.playSound(null, blockPosition(), FremdeSounds.SAEULENGAENGER_STAMPFEN.get(), SoundSource.NEUTRAL, 1.8f, 0.7f);
        final BlockState boden = sl.getBlockState(getOnPos());
        if (!boden.isAir())
        {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, boden), getX(), getY() + 0.1, getZ(), 50, STAMPF_WEITE / 2, 0.1, STAMPF_WEITE / 2, 0.2);
        }
        int n = 0;
        for (final LivingEntity l : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(STAMPF_WEITE, 1, STAMPF_WEITE),
                l -> l != this && l.isAlive() && l.distanceTo(this) <= STAMPF_WEITE && (l == getTarget() || l instanceof Player) && canAttack(l) && hasLineOfSight(l)))
        {
            if (l.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE)))
            {
                final Vec3 weg = l.position().subtract(position()).multiply(1, 0, 1).normalize();
                l.push(weg.x * 0.8, 0.4, weg.z * 0.8);
                l.hurtMarked = true;
                n++;
            }
        }
        return n;
    }

    /** Nur eine Spitzhacke in der Hand des Angreifers trifft ihn voll. */
    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean voll = quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || quelle.isDirect() && quelle.getEntity() instanceof LivingEntity l && l.getMainHandItem().is(ItemTags.PICKAXES);
        return super.hurt(quelle, voll ? menge : menge * OHNE_HACKE);
    }

    // ---------------------------------------------------------------- Speichern, Klang, Animation

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Steht", steht());
        tag.putInt("Wechsel", wechsel);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(STEHT, tag.getBoolean("Steht"));
        wechsel = Mth.clamp(tag.getInt("Wechsel"), -600, 6000);
    }

    /** Als Saeule bleibt er stumm. */
    @Override
    protected SoundEvent getAmbientSound()
    {
        return steht() ? null : super.getAmbientSound();
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 160;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(steht() ? STEHEN : state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        controllers.add(Animationen.ausloeser(this, "stampfen", STAMPFEN));
    }
}
