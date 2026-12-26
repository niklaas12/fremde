package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.inhalt.Fuerstenschatz;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Weisser Leitwolf (Fremdfuerst des Winters, Wolfsartige).
 * <ul>
 *     <li>Schneesturm: Wer ihm im Kampf naeher als {@link #sturmRadius()} kommt, unterkuehlt und friert nach einigen Sekunden.
 *     Ein brennendes Lagerfeuer in {@link #FEUER_NAEHE} Bloecken schuetzt.</li>
 *     <li>Rudelruf: ruft Frostwoelfe und macht sie schneller.</li>
 *     <li>Springt Ziele an, die Abstand halten.</li>
 * </ul>
 */
public class Leitwolf extends Fremdfuerst
{
    public static final double STURM_RADIUS = 8;
    public static final double STURM_RADIUS_ZORN = 12;
    public static final int FEUER_NAEHE = 4;
    /** Frost je Sekunde. Minecraft taut 40 je Sekunde auf, es bleiben 20: Nach etwa 7 Sekunden beginnt der Frostschaden. */
    public static final int FROST_JE_SEKUNDE = 60;
    /** Eisbiss je Sekunde bei durchgefrorenem Ziel, ruestungsfrei (Frost). Zuschlag gegenueber dem Grundwert nur mit Welt-Stufe. */
    public static final float EISBISS = 2f;
    public static final int SPRUNG_PAUSE = 100;
    private static final RawAnimation RUFEN = RawAnimation.begin().thenPlay("misc.rufen");
    private static final RawAnimation SPRUNG = RawAnimation.begin().thenPlay("misc.sprung");

    private int sprungUhr = 40;

    public Leitwolf(final EntityType<? extends Leitwolf> typ, final Level level)
    {
        super(typ, level, BossEvent.BossBarColor.WHITE);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 280).add(Attributes.MOVEMENT_SPEED, 0.31)
                .add(Attributes.ATTACK_DAMAGE, 12).add(Attributes.ARMOR, 5).add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected EntityType<? extends Mob> gefolgeTyp()
    {
        return FremdeEntities.FROSTWOLF.get();
    }

    @Override
    protected int gefolgeJeRuf()
    {
        return 3;
    }

    @Override
    protected int gefolgeMax()
    {
        return 6;
    }

    @Override
    protected SoundEvent rufKlang()
    {
        return FremdeSounds.LEITWOLF_RUFEN.get();
    }

    @Override
    public int rufeGefolge(final ServerLevel level, final LivingEntity ziel)
    {
        final int n = super.rufeGefolge(level, ziel);
        gefolge().forEach(w -> w.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0), this));
        return n;
    }

    // ---------------------------------------------------------------- Kampf

    public double sturmRadius()
    {
        return phase() >= 3 ? STURM_RADIUS_ZORN : STURM_RADIUS;
    }

    @Override
    protected void kampf(final ServerLevel level, final LivingEntity ziel)
    {
        if (tickCount % 5 == 0)
        {
            final double r = sturmRadius();
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.5, getZ(), 30, r / 2, 1.2, r / 2, 0.08);
        }
        if (tickCount % 20 == 0)
        {
            sturm(level);
        }
        final double abstand = distanceTo(ziel);
        if (--sprungUhr <= 0 && abstand > 4 && abstand < 12 && onGround() && hasLineOfSight(ziel))
        {
            sprungUhr = SPRUNG_PAUSE;
            final Vec3 r = ziel.position().subtract(position()).multiply(1, 0, 1).normalize();
            setDeltaMovement(r.x * abstand * 0.14, 0.45, r.z * abstand * 0.14);
            triggerAnim("ausloeser", "sprung");
        }
    }

    /** Eine Sekunde Schneesturm fuer alle Gegner im Umkreis. */
    public void sturm(final ServerLevel level)
    {
        for (final Player p : gegner(sturmRadius()))
        {
            if (Fuerstenschatz.traegt(p, FremdeItems.LEITWOLFZAHN.get()) || amFeuer(level, p.blockPosition()))
            {
                continue;
            }
            p.addEffect(new MobEffectInstance(FremdeEffekte.UNTERKUEHLUNG, 60, phase() >= 3 ? 1 : 0), this);
            if (p.canFreeze())
            {
                p.setTicksFrozen(Math.min(p.getTicksRequiredToFreeze() + FROST_JE_SEKUNDE, p.getTicksFrozen() + FROST_JE_SEKUNDE));
                final float zuschlag = skaliert(EISBISS) - EISBISS;
                if (zuschlag > 0 && p.isFullyFrozen())
                {
                    p.hurt(damageSources().freeze(), zuschlag);
                }
            }
        }
    }

    /** Ob ein brennendes Lagerfeuer nahe genug ist, um zu waermen. */
    public static boolean amFeuer(final Level level, final BlockPos pos)
    {
        return BlockPos.betweenClosedStream(pos.offset(-FEUER_NAEHE, -2, -FEUER_NAEHE), pos.offset(FEUER_NAEHE, 2, FEUER_NAEHE))
                .anyMatch(p -> CampfireBlock.isLitCampfire(level.getBlockState(p)));
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && ziel instanceof LivingEntity l)
        {
            l.addEffect(new MobEffectInstance(FremdeEffekte.UNTERKUEHLUNG, 100, 0), this);
        }
        return getroffen;
    }

    @Override
    public boolean canBeAffected(final MobEffectInstance effekt)
    {
        return !effekt.getEffect().is(FremdeEffekte.UNTERKUEHLUNG.getKey()) && super.canBeAffected(effekt);
    }

    // ---------------------------------------------------------------- Klang und Bewegung

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.LEITWOLF_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.LEITWOLF_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.LEITWOLF_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_BITE);
        controllers.add(Animationen.ausloeser(this, "rufen", RUFEN).triggerableAnim("sprung", SPRUNG));
    }
}
