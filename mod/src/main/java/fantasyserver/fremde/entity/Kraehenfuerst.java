package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Kraehenfuerst (Fremdfuerst des Herbstes, Kraehenvoegel).
 * <ul>
 *     <li>Nebel: alle {@link #NEBEL_PAUSE} Ticks eine Wolke am Ziel. Wer darin steht, sieht kaum noch etwas.</li>
 *     <li>Loest sich in einen Schwarm auf und erscheint woanders beim Ziel: alle {@link #SCHWARM_PAUSE} Ticks und manchmal,
 *     wenn er getroffen wird.</li>
 *     <li>Gefolge: Aschkraehen, mehr als bei den anderen Fuersten.</li>
 * </ul>
 */
public class Kraehenfuerst extends Fremdfuerst
{
    public static final int NEBEL_PAUSE = 200;
    public static final int NEBEL_DAUER = 160;
    public static final float NEBEL_RADIUS = 4f;
    public static final int BLIND_TICKS = 60;
    public static final int SCHWARM_PAUSE = 160;
    /** Schnabelhagel beim Zusammensetzen neben dem Ziel, ruestungsfrei. */
    public static final float SCHNABELHAGEL = 2f;
    /** Mindestens so viele Ticks zwischen zwei Spruengen, auch wenn er getroffen wird. */
    public static final int SCHWARM_MIN = 40;
    public static final float SCHWARM_CHANCE = 0.35f;
    private static final RawAnimation RUFEN = RawAnimation.begin().thenPlay("misc.rufen");
    private static final RawAnimation NEBEL = RawAnimation.begin().thenPlay("misc.nebel");

    private int nebelUhr = 80;
    private int seitSchwarm;

    public Kraehenfuerst(final EntityType<? extends Kraehenfuerst> typ, final Level level)
    {
        super(typ, level, BossEvent.BossBarColor.PURPLE);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 260).add(Attributes.MOVEMENT_SPEED, 0.29)
                .add(Attributes.ATTACK_DAMAGE, 10).add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
                .add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected EntityType<? extends Mob> gefolgeTyp()
    {
        return FremdeEntities.ASCHKRAEHEN.get();
    }

    @Override
    protected int gefolgeJeRuf()
    {
        return 4;
    }

    @Override
    protected int gefolgeMax()
    {
        return 8;
    }

    @Override
    protected SoundEvent rufKlang()
    {
        return FremdeSounds.KRAEHENFUERST_RUFEN.get();
    }

    // ---------------------------------------------------------------- Kampf

    @Override
    protected void kampf(final ServerLevel level, final LivingEntity ziel)
    {
        seitSchwarm++;
        // Die Wolke blendet jeden, der darin steht: in Siedlungen legt er keine
        if (--nebelUhr <= 0 && distanceTo(ziel) < 24 && !Ziele.bewohnt(ziel))
        {
            nebel(level, ziel.position());
        }
        if (seitSchwarm >= SCHWARM_PAUSE)
        {
            schwarm(level, ziel);
        }
    }

    /** Legt eine Nebelwolke. Sie wirkt erst nach einer Sekunde, so lange kann man hinaus. */
    public AreaEffectCloud nebel(final ServerLevel level, final Vec3 stelle)
    {
        nebelUhr = NEBEL_PAUSE;
        final AreaEffectCloud wolke = new AreaEffectCloud(level, stelle.x, stelle.y, stelle.z);
        wolke.setOwner(this);
        wolke.setRadius(NEBEL_RADIUS);
        wolke.setWaitTime(20);
        wolke.setDuration(NEBEL_DAUER);
        wolke.setParticle(ParticleTypes.LARGE_SMOKE);
        wolke.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND_TICKS));
        level.addFreshEntity(wolke);
        triggerAnim("ausloeser", "nebel");
        level.playSound(null, stelle.x, stelle.y, stelle.z, FremdeSounds.KRAEHENFUERST_NEBEL.get(), SoundSource.HOSTILE, 1.5f, 1f);
        return wolke;
    }

    /**
     * Zerfaellt zu einem Schwarm und setzt sich 3 bis 8 Bloecke vom Ziel entfernt wieder zusammen.
     *
     * @return ob ein Platz frei war
     */
    public boolean schwarm(final ServerLevel level, final LivingEntity ziel)
    {
        seitSchwarm = 0;
        for (int i = 0; i < 24; i++)
        {
            final double winkel = getRandom().nextDouble() * Math.PI * 2;
            final double weit = 3 + getRandom().nextDouble() * 5;
            final BlockPos mitte = BlockPos.containing(ziel.getX() + Math.cos(winkel) * weit, ziel.getY(), ziel.getZ() + Math.sin(winkel) * weit);
            for (int dy = 3; dy >= -3; dy--)
            {
                final BlockPos p = mitte.above(dy);
                if (platz(p))
                {
                    wirbel(level);
                    teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                    getNavigation().stop();
                    lookAt(ziel, 360f, 360f);
                    wirbel(level);
                    // Sichtschutz hilft: kein Hagel durch Waende
                    if (ziel.distanceToSqr(this) < 100 && hasLineOfSight(ziel))
                    {
                        durchschlag(ziel, skaliert(SCHNABELHAGEL));
                    }
                    return true;
                }
            }
        }
        return false;
    }

    private boolean platz(final BlockPos p)
    {
        final AABB raum = getDimensions(getPose()).makeBoundingBox(Vec3.atBottomCenterOf(p));
        return level().getBlockState(p.below()).isFaceSturdy(level(), p.below(), Direction.UP) && level().noCollision(this, raum)
                && !level().containsAnyLiquid(raum);
    }

    private void wirbel(final ServerLevel level)
    {
        level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1.5, getZ(), 50, 0.6, 1.2, 0.6, 0.08);
        level.playSound(null, blockPosition(), FremdeSounds.KRAEHENFUERST_SCHWARM.get(), SoundSource.HOSTILE, 1.5f, 0.8f);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && isAlive() && level() instanceof ServerLevel sl && quelle.getEntity() instanceof LivingEntity && getTarget() != null
                && seitSchwarm >= SCHWARM_MIN && getRandom().nextFloat() < SCHWARM_CHANCE)
        {
            schwarm(sl, getTarget());
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- Klang und Bewegung

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.KRAEHENFUERST_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.KRAEHENFUERST_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.KRAEHENFUERST_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_SWING);
        controllers.add(Animationen.ausloeser(this, "rufen", RUFEN).triggerableAnim("nebel", NEBEL));
    }
}
