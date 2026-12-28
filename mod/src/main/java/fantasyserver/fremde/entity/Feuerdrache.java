package fantasyserver.fremde.entity;

import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.inhalt.GlutfeuerBlock;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Feuerdrache (docs/fremde/13-echte-drachen.md, Abschnitt 4). Sein Odem zuendet an und hinterlaesst kurzlebiges Glutfeuer auf natuerlichem,
 * unbebautem Boden. Elementarfeld: Glutboden, wer darauf stehen bleibt, verbrennt sich. Schwaeche: Nass speit er {@link #NASS} Ticks nicht.
 */
public class Feuerdrache extends EchterDrache
{
    public static final int NASS = 100;
    /** Wer sich in so vielen Ticks nicht {@link #STEHT} Bloecke weit bewegt, steht. */
    public static final int GLUT_TAKT = 20;
    public static final double STEHT = 1.2;
    public static final float GLUT_SCHADEN = 4f;

    private final Map<UUID, Vec3> standort = new HashMap<>();
    private int nass;

    public Feuerdrache(final EntityType<? extends Feuerdrache> typ, final Level level)
    {
        super(typ, level, BossEvent.BossBarColor.RED);
    }

    @Override
    public Drachenelement element()
    {
        return Drachenelement.FEUER;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level() instanceof ServerLevel level)
        {
            if (isInWaterRainOrBubble())
            {
                if (nass == 0)
                {
                    level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight() * 0.7, getZ(), 12, 0.8, 0.4, 0.8, 0.02);
                }
                nass = NASS;
            }
            else if (nass > 0)
            {
                nass--;
            }
        }
    }

    @Override
    public boolean odemBereit()
    {
        return nass <= 0;
    }

    @Override
    protected void odemBild(final ServerLevel level, final Vec3 p, final int i)
    {
        level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 2 + i / 2, i * 0.12, i * 0.1, i * 0.12, 0.02);
    }

    @Override
    protected boolean odemTrifft(final ServerLevel level, final LivingEntity e, final float schaden)
    {
        e.igniteForSeconds(4);
        return brenne(level, e, schaden);
    }

    /** Feuer. Gegen einen Erstgeborenen hilft Schutz vor Feuer nur zur Haelfte: Den Rest macht seine Magie. */
    private boolean brenne(final ServerLevel level, final LivingEntity e, final float schaden)
    {
        final net.minecraft.world.damagesource.DamageSource feuer = level.damageSources().source(DamageTypes.IN_FIRE, this);
        final boolean frei = e.invulnerableTime <= 10;
        return e.hurt(feuer, schaden) || erstgeboren() && frei && !e.isDamageSourceBlocked(feuer)
                && e.hurt(level.damageSources().source(DamageTypes.INDIRECT_MAGIC, this), schaden / 2);
    }

    @Override
    protected void odemBoden(final ServerLevel level, final BlockPos p)
    {
        entzuende(level, p);
    }

    /** Kurzlebiges Glutfeuer, nur auf natuerlichem Boden und nie, wo gebaut wurde. */
    public static boolean entzuende(final ServerLevel level, final BlockPos um)
    {
        for (BlockPos p = um; p.getY() >= um.getY() - 3; p = p.below())
        {
            final BlockState boden = level.getBlockState(p.below());
            if (level.getBlockState(p).isAir() && !boden.isAir())
            {
                return (boden.is(BlockTags.BASE_STONE_OVERWORLD) || boden.is(BlockTags.DIRT) || boden.is(BlockTags.SAND))
                        && Zivilisation.grad(level, p) <= Glutfalter.ZIVIL_GRENZE && GlutfeuerBlock.setze(level, p);
            }
        }
        return false;
    }

    @Override
    protected void feldBild(final ServerLevel level, final Vec3 m, final boolean warnung)
    {
        level.sendParticles(warnung ? ParticleTypes.SMOKE : ParticleTypes.SMALL_FLAME, m.x, m.y + 0.1, m.z, warnung ? 40 : 60, feldRadius() * 0.5, 0.05, feldRadius() * 0.5, 0.005);
        if (!warnung)
        {
            level.sendParticles(ParticleTypes.LAVA, m.x, m.y + 0.1, m.z, 2, feldRadius() * 0.5, 0.05, feldRadius() * 0.5, 0);
        }
    }

    @Override
    protected void feldWirkt(final ServerLevel level, final List<LivingEntity> darin, final int t)
    {
        if (t == 1)
        {
            standort.clear();
        }
        if (t % GLUT_TAKT == 1)
        {
            verbrennen(level, darin);
        }
    }

    /** Verbrennt alle, die seit dem letzten Mal stehen geblieben sind. @return Anzahl der Getroffenen */
    public int verbrennen(final ServerLevel level, final List<LivingEntity> darin)
    {
        int n = 0;
        for (final LivingEntity e : darin)
        {
            final Vec3 vorher = standort.put(e.getUUID(), e.position());
            if (vorher != null && e.onGround() && vorher.distanceTo(e.position()) < STEHT
                    && brenne(level, e, skaliert(GLUT_SCHADEN)))
            {
                e.igniteForSeconds(2);
                n++;
            }
        }
        return n;
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }
}
