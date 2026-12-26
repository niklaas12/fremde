package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Riese (Das Unbekannte, Huenen, gross). Eine riesige, menschenaehnliche Gestalt.
 * <ul>
 *     <li>Neutral. Ab der Unruhe-Stufe "Unruhig" greift er Spieler an, die ihm nahe kommen, aber nie an bewohnten Orten
 *     (Ruhe fuer Bauende).</li>
 *     <li>Felswurf: Steht sein Ziel {@link #WURF_MIN} bis {@link #WURF_MAX} Bloecke entfernt in Sicht, wirft er alle
 *     {@link #WURF_PAUSE} Ticks einen {@link Felsbrocken} (ohne Blockschaden).</li>
 *     <li>Stampfen: Ist sein Ziel naeher als {@link #STAMPF_WEITE}, stampft er alle {@link #STAMPF_PAUSE} Ticks:
 *     {@link #STAMPF_SCHADEN} Schaden und starker Rueckstoss fuer alles im Umkreis ausser Wesen der Fremde.</li>
 *     <li>Beides kuendigt er an: {@link #WURF_AUSHOLEN} Ticks stemmt er den Fels hoch, {@link #STAMPF_AUSHOLEN} Ticks hebt er das Knie. So
 *     fallen Wirkung und Bewegung zusammen. Solange steht er und schlaegt nicht zu.</li>
 *     <li>Drops: Riesenknochen (Baumaterial, spaeter schwere Werkzeuge).</li>
 * </ul>
 */
public class Riese extends NeutralesWesen
{
    public static final double WURF_MIN = 7;
    public static final double WURF_MAX = 28;
    public static final int WURF_PAUSE = 100;
    public static final double STAMPF_WEITE = 4.5;
    public static final int STAMPF_PAUSE = 80;
    public static final float STAMPF_SCHADEN = 10f;
    /** Bis der Fels die Haende verlaesst (attack.werfen bei 0,35 s, dazu 2 Ticks Uebergang). Startwert. */
    public static final int WURF_AUSHOLEN = 9;
    /** Bis der Fuss aufschlaegt (attack.stampfen bei 0,5 s, dazu 2 Ticks Uebergang). Startwert. */
    public static final int STAMPF_AUSHOLEN = 12;
    private static final RawAnimation WERFEN = RawAnimation.begin().thenPlay("attack.werfen");
    private static final RawAnimation STAMPFEN = RawAnimation.begin().thenPlay("attack.stampfen");
    private int wurfPause = 40;
    private int stampfPause;
    private int holtAus;
    private boolean stampft;
    private boolean unruhig;
    private boolean bewohnt;
    private int ortGeprueft;

    public Riese(final EntityType<? extends Riese> type, final Level level)
    {
        super(type, level);
        xpReward = 30;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 150).add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 14).add(Attributes.ATTACK_KNOCKBACK, 1.5).add(Attributes.ARMOR, 8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.STEP_HEIGHT, 1.6);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> feindlich()));
    }

    /** Moosriese (seltene Art, docs/fremde/03-bestiarium.md, Abschnitt 5d): nie feindlich, wirft nie. */
    public static final String MOOSRIESE = "moosriese";

    public boolean moosriese()
    {
        return MOOSRIESE.equals(variante());
    }

    /** Feindlich ab "Unruhig", aber nie an bewohnten Orten. Der Moosriese nie. */
    public boolean feindlich()
    {
        return unruhig && !bewohnt && !moosriese();
    }

    /** Unruhe und Zivilisation sofort neu pruefen (Test und alle 5 Sekunden). */
    public void ortPruefen()
    {
        if (level() instanceof ServerLevel sl)
        {
            ortGeprueft = 100;
            unruhig = Unruhe.stufe(sl.getServer(), blockPosition()).ordinal() >= Stufe.UNRUHIG.ordinal();
            bewohnt = Ruhe.bewohnt(Zivilisation.grad(sl, blockPosition()));
        }
    }

    protected boolean bewohnt()
    {
        return bewohnt;
    }

    /** Ob er sich gerade gegen dieses Ziel wehrt, statt es von sich aus zu jagen. */
    private boolean wehrtSichGegen(final LivingEntity ziel)
    {
        return getLastHurtByMob() == ziel
                || targetSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && g.getGoal() instanceof HurtByTargetGoal);
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (--ortGeprueft <= 0)
        {
            ortPruefen();
            // Ruhe fuer Bauende: Von sich aus verfolgt er niemanden bis in eine Siedlung
            if (bewohnt && getTarget() instanceof Player p && !wehrtSichGegen(p))
            {
                Ziele.vergessen(this);
            }
        }
        if (wurfPause > 0)
        {
            wurfPause--;
        }
        if (stampfPause > 0)
        {
            stampfPause--;
        }
        final LivingEntity ziel = getTarget();
        final boolean lebt = ziel != null && ziel.isAlive();
        if (!(level() instanceof ServerLevel sl))
        {
            return;
        }
        if (holtAus > 0)
        {
            getNavigation().stop();
            if (lebt)
            {
                getLookControl().setLookAt(ziel, 30f, 30f);
            }
            if (--holtAus == 0)
            {
                if (stampft)
                {
                    stampfen(sl);
                }
                else if (lebt)
                {
                    werfen(ziel);
                }
            }
            return;
        }
        if (!lebt)
        {
            return;
        }
        final double abstand = distanceTo(ziel);
        if (abstand < STAMPF_WEITE && stampfPause <= 0)
        {
            holeAus(true);
        }
        else if (abstand >= WURF_MIN && abstand <= WURF_MAX && wurfPause <= 0 && !moosriese() && hasLineOfSight(ziel))
        {
            holeAus(false);
        }
    }

    /** Hebt das Knie oder stemmt den Fels hoch. Die Wirkung folgt, wenn die Bewegung dort ankommt. */
    private void holeAus(final boolean stampfen)
    {
        stampft = stampfen;
        if (stampfen)
        {
            stampfPause = STAMPF_PAUSE;
            holtAus = STAMPF_AUSHOLEN;
        }
        else
        {
            wurfPause = WURF_PAUSE;
            holtAus = WURF_AUSHOLEN;
        }
        triggerAnim("ausloeser", stampfen ? "stampfen" : "werfen");
    }

    public boolean holtAus()
    {
        return holtAus > 0;
    }

    @Override
    public boolean isWithinMeleeAttackRange(final LivingEntity ziel)
    {
        return holtAus <= 0 && super.isWithinMeleeAttackRange(ziel);
    }

    /**
     * Wirft einen Felsbrocken auf das Ziel, in einem Bogen wie ein Schneeball.
     *
     * @return der Brocken
     */
    public Felsbrocken werfen(final LivingEntity ziel)
    {
        final Felsbrocken brocken = new Felsbrocken(level(), this);
        brocken.setPos(getX(), getEyeY() + 0.3, getZ());
        final double dx = ziel.getX() - getX();
        final double dz = ziel.getZ() - getZ();
        final double dy = ziel.getY(0.5) - brocken.getY();
        final double weit = Math.sqrt(dx * dx + dz * dz);
        brocken.shoot(dx, dy + weit * 0.18, dz, 1.4f, 4f);
        level().addFreshEntity(brocken);
        level().playSound(null, blockPosition(), FremdeSounds.RIESE_WURF.get(), SoundSource.HOSTILE, 1.6f, 0.6f);
        return brocken;
    }

    /**
     * Stampft: Schaden und Rueckstoss im Umkreis, ausser fuer Wesen der Fremde und Spieler im Kreativmodus.
     *
     * @return Anzahl getroffener Lebewesen
     */
    public int stampfen(final ServerLevel level)
    {
        level.playSound(null, blockPosition(), FremdeSounds.RIESE_STAMPFEN.get(), SoundSource.HOSTILE, 2f, 0.7f);
        final BlockState boden = level.getBlockState(blockPosition().below());
        if (!boden.isAir())
        {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, boden), getX(), getY() + 0.1, getZ(), 60, STAMPF_WEITE / 2, 0.1,
                    STAMPF_WEITE / 2, 0.2);
        }
        int n = 0;
        for (final LivingEntity l : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(STAMPF_WEITE, 1.0, STAMPF_WEITE),
                l -> l != this && l.isAlive() && !(l instanceof FremdWesen) && !(l instanceof Player p && (p.isCreative() || p.isSpectator()))))
        {
            if (l.distanceTo(this) > STAMPF_WEITE + getBbWidth() / 2)
            {
                continue;
            }
            if (l.hurt(damageSources().mobAttack(this), STAMPF_SCHADEN))
            {
                final Vec3 weg = l.position().subtract(position()).multiply(1, 0, 1).normalize();
                l.push(weg.x * 1.4, 0.6, weg.z * 1.4);
                l.hurtMarked = true;
                n++;
            }
        }
        return n;
    }

    public int wurfPause()
    {
        return wurfPause;
    }

    public void pausenZuruecksetzen()
    {
        wurfPause = 0;
        stampfPause = 0;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("WurfPause", wurfPause);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        wurfPause = tag.getInt("WurfPause");
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.RIESE_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.RIESE_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.RIESE_TOD.get();
    }

    @Override
    protected float getSoundVolume()
    {
        return 1.6f;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_SWING);
        controllers.add(Animationen.ausloeser(this, "werfen", WERFEN).triggerableAnim("stampfen", STAMPFEN));
    }
}
