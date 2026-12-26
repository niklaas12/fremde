package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.drache.Drachenelement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * Wasserdrache (docs/fremde/13-echte-drachen.md, Abschnitt 4). Sein Odem ist ein Druckstrahl: Er stoesst weit zurueck, loescht Feuer und
 * spuelt je Treffer einen nuetzlichen Trankeffekt ab. Elementarfeld: Nebel, in dem einem die Luft ausgeht und er schneller ist.
 * Schwaeche: {@link #FEUCHT} Ticks nach dem letzten Wasser ist er trocken, dann ist er langsam und ohne Nebel und sucht wieder Wasser.
 */
public class Wasserdrache extends EchterDrache
{
    public static final int FEUCHT = 200;
    public static final double WASSER_WEITE = 16;
    public static final int GANG_DAUER = 120;
    public static final int GANG_PAUSE = 300;
    /** So viel Luft verliert man im Nebel je Tick. An der Luft kehren 4 je Tick zurueck, nach etwa drei Sekunden ist sie also aus. */
    public static final int LUFT_VERLUST = 9;
    public static final float NEBEL_SCHADEN = 4f;
    private static final ResourceLocation TEMPO = Fremde.id("wasserdrache_tempo");

    private int feucht = FEUCHT;
    private BlockPos stelle;
    private int gang;
    private int gangPause;

    public Wasserdrache(final EntityType<? extends Wasserdrache> typ, final Level level)
    {
        super(typ, level, BossEvent.BossBarColor.BLUE);
        setPathfindingMalus(PathType.WATER, 0f);
        setPathfindingMalus(PathType.WATER_BORDER, 0f);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return EchterDrache.attribute().add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1);
    }

    @Override
    public Drachenelement element()
    {
        return Drachenelement.WASSER;
    }

    @Override
    protected boolean schwimmt()
    {
        return isInWater();
    }

    @Override
    public boolean isPushedByFluid()
    {
        return false;
    }

    // ---------------------------------------------------------------- Nass und trocken

    public boolean feucht()
    {
        return feucht > 0;
    }

    /** Testhilfe und Wirkung zugleich: laesst ihn austrocknen. */
    public void trockne()
    {
        feucht = 0;
        tempoSetzen();
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!level().isClientSide())
        {
            if (isInWaterRainOrBubble())
            {
                feucht = FEUCHT;
                if (isInWater())
                {
                    stelle = blockPosition();
                }
            }
            else if (feucht > 0)
            {
                feucht--;
            }
            if (tickCount % 10 == 0)
            {
                tempoSetzen();
            }
        }
    }

    /** Trocken 30 % langsamer, im eigenen Nebel 30 % schneller. */
    private void tempoSetzen()
    {
        final AttributeInstance tempo = getAttribute(Attributes.MOVEMENT_SPEED);
        final double w = !feucht() ? -0.3 : stehtImFeld(this) ? 0.3 : 0;
        final AttributeModifier alt = tempo.getModifier(TEMPO);
        if (alt == null ? w != 0 : alt.amount() != w)
        {
            tempo.removeModifier(TEMPO);
            if (w != 0)
            {
                tempo.addTransientModifier(new AttributeModifier(TEMPO, w, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    /** Das naechste Wasser in {@link #WASSER_WEITE} Bloecken, oder null. */
    public BlockPos wasserNahe(final ServerLevel level)
    {
        final int w = (int) WASSER_WEITE;
        return BlockPos.findClosestMatch(blockPosition(), w, 4, p -> level.isLoaded(p) && level.getFluidState(p).is(FluidTags.WATER)).map(BlockPos::immutable).orElse(null);
    }

    /** Trocken sucht er Wasser, statt weiterzukaempfen. */
    @Override
    protected boolean eigenes(final ServerLevel level, final LivingEntity ziel)
    {
        gangPause = Math.max(0, gangPause - 1);
        if (gang > 0)
        {
            gang = isInWater() ? 0 : gang - 1;
            if (gang > 0 && gang % 10 == 0)
            {
                getNavigation().moveTo(stelle.getX() + 0.5, stelle.getY(), stelle.getZ() + 0.5, 1.4);
            }
            return gang > 0;
        }
        if (feucht() || gangPause > 0)
        {
            return false;
        }
        gangPause = GANG_PAUSE;
        if (stelle == null || !level.getFluidState(stelle).is(FluidTags.WATER) || distanceToSqr(Vec3.atCenterOf(stelle)) > WASSER_WEITE * WASSER_WEITE)
        {
            stelle = wasserNahe(level);
        }
        gang = stelle == null ? 0 : GANG_DAUER;
        return gang > 0;
    }

    @Override
    protected boolean beschaeftigt()
    {
        return gang > 0 && getTarget() != null;
    }

    // ---------------------------------------------------------------- Odem

    @Override
    public double odemWeite()
    {
        return super.odemWeite() * 1.3;
    }

    @Override
    protected void odemBild(final ServerLevel level, final Vec3 p, final int i)
    {
        level.sendParticles(ParticleTypes.SPLASH, p.x, p.y, p.z, 8, i * 0.05, i * 0.05, i * 0.05, 0.1);
        level.sendParticles(ParticleTypes.BUBBLE_POP, p.x, p.y, p.z, 2, i * 0.05, i * 0.05, i * 0.05, 0.02);
    }

    @Override
    protected boolean odemTrifft(final ServerLevel level, final LivingEntity e, final float schaden)
    {
        final boolean getroffen = e.hurt(level.damageSources().source(DamageTypes.MOB_PROJECTILE, this), schaden);
        if (getroffen)
        {
            e.clearFire();
            e.knockback(1.8, getX() - e.getX(), getZ() - e.getZ());
            spuele(e);
        }
        return getroffen;
    }

    /** Spuelt den kuerzesten nuetzlichen Effekt ab. Dauerhafte Effekte und die von Leuchtfeuern bleiben. @return ob einer verschwand */
    public static boolean spuele(final LivingEntity e)
    {
        return e.getActiveEffects().stream().filter(w -> w.getEffect().value().isBeneficial() && !w.isInfiniteDuration() && !w.isAmbient())
                .min(Comparator.comparingInt(MobEffectInstance::getDuration)).map(w -> e.removeEffect(w.getEffect())).orElse(false);
    }

    // ---------------------------------------------------------------- Nebel

    @Override
    protected boolean feldBereit()
    {
        return feucht();
    }

    @Override
    protected void feldBild(final ServerLevel level, final Vec3 m, final boolean warnung)
    {
        level.sendParticles(warnung ? ParticleTypes.SPLASH : ParticleTypes.WHITE_SMOKE, m.x, m.y + (warnung ? 0.1 : 1.2), m.z, warnung ? 40 : 90,
                feldRadius() * 0.5, warnung ? 0.05 : 0.8, feldRadius() * 0.5, 0.005);
    }

    @Override
    protected void feldWirkt(final ServerLevel level, final List<LivingEntity> darin, final int t)
    {
        nebel(level, darin);
    }

    /** Ein Tick im Nebel: Die Luft geht aus, danach ertrinkt man. Wer unter Wasser atmen kann, merkt nichts. @return Anzahl der Verletzten */
    public int nebel(final ServerLevel level, final List<LivingEntity> darin)
    {
        int n = 0;
        for (final LivingEntity e : darin)
        {
            if (e.canBreatheUnderwater() || MobEffectUtil.hasWaterBreathing(e))
            {
                continue;
            }
            e.setAirSupply(e.getAirSupply() - LUFT_VERLUST);
            if (e.getAirSupply() <= -100)
            {
                e.setAirSupply(0);
                if (e.hurt(level.damageSources().source(DamageTypes.DROWN, this), skaliert(NEBEL_SCHADEN)))
                {
                    n++;
                }
            }
        }
        return n;
    }

    @Override
    protected void aufprall(final ServerLevel level)
    {
        level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.3, getZ(), 80, 2, 0.3, 2, 0.2);
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.HOSTILE, 1.5f, 0.6f);
    }
}
