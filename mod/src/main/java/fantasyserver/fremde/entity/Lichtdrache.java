package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.drache.Drachenelement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Lichtdrache (docs/fremde/13-echte-drachen.md, Abschnitt 4). Sein Odem ist ein schmaler, weiter Strahl, der kurz blendet. Elementarfeld:
 * drei Lichtinseln, die ihn heilen, bis man sie verdeckt, indem man sich hineinstellt oder einen Block darauf setzt. Schwaeche: Nachts
 * macht er ein Viertel weniger Schaden und legt keine Lichtinseln.
 */
public class Lichtdrache extends EchterDrache
{
    public static final int BLENDUNG = 40;
    public static final int INSELN = 3;
    public static final double INSEL_ABSTAND = 6;
    public static final double INSEL_RADIUS = 1.6;
    /** So viel seines Lebens heilt jede Insel je Sekunde. */
    public static final float INSEL_HEILUNG = 0.006f;
    public static final double NACHT = -0.25;
    private static final ResourceLocation MUEDE = Fremde.id("lichtdrache_nacht");

    private final List<Vec3> inseln = new ArrayList<>();

    public Lichtdrache(final EntityType<? extends Lichtdrache> typ, final Level level)
    {
        super(typ, level, BossEvent.BossBarColor.PINK);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return EchterDrache.attribute().add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.ARMOR, 10);
    }

    @Override
    public Drachenelement element()
    {
        return Drachenelement.LICHT;
    }

    // ---------------------------------------------------------------- Tag und Nacht

    public boolean muede()
    {
        return !level().isDay();
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!level().isClientSide() && tickCount % 20 == 0)
        {
            final AttributeInstance biss = getAttribute(Attributes.ATTACK_DAMAGE);
            if (biss.hasModifier(MUEDE) != muede())
            {
                biss.removeModifier(MUEDE);
                if (muede())
                {
                    biss.addTransientModifier(new AttributeModifier(MUEDE, NACHT, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            }
        }
    }

    // ---------------------------------------------------------------- Odem

    @Override
    public double odemWeite()
    {
        return super.odemWeite() * 1.6;
    }

    @Override
    protected double odemEnge()
    {
        return 0.94;
    }

    @Override
    protected void odemBild(final ServerLevel level, final Vec3 p, final int i)
    {
        level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 4, 0.25, 0.25, 0.25, 0.01);
    }

    @Override
    protected boolean odemTrifft(final ServerLevel level, final LivingEntity e, final float schaden)
    {
        final boolean getroffen = e.hurt(level.damageSources().source(DamageTypes.INDIRECT_MAGIC, this), schaden);
        if (getroffen)
        {
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLENDUNG), this);
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- Lichtinseln

    @Override
    protected boolean feldBereit()
    {
        return !muede();
    }

    @Override
    protected void feldBild(final ServerLevel level, final Vec3 m, final boolean warnung)
    {
        if (warnung)
        {
            level.sendParticles(ParticleTypes.END_ROD, m.x, m.y + 0.3, m.z, 12, feldRadius() * 0.4, 0.1, feldRadius() * 0.4, 0.01);
            return;
        }
        for (final Vec3 i : inseln)
        {
            level.sendParticles(ParticleTypes.END_ROD, i.x, i.y + 1, i.z, 12, INSEL_RADIUS * 0.4, 0.8, INSEL_RADIUS * 0.4, 0.005);
        }
    }

    @Override
    protected void feldWirkt(final ServerLevel level, final List<LivingEntity> darin, final int t)
    {
        if (t == 1)
        {
            inselnLegen(level, feldMitte());
        }
        verdecken(level);
        if (t % 20 == 0 && !inseln.isEmpty())
        {
            heal(getMaxHealth() * INSEL_HEILUNG * inseln.size());
            level.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), inseln.size(), 0.8, 0.3, 0.8, 0);
        }
    }

    /** Drei Inseln im Kreis um diese Stelle, jede auf festem Boden. @return Anzahl der Inseln */
    public int inselnLegen(final ServerLevel level, final Vec3 mitte)
    {
        inseln.clear();
        final double anfang = getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < INSELN; i++)
        {
            final double w = anfang + Math.PI * 2 * i / INSELN;
            final BlockPos um = BlockPos.containing(mitte.x + Math.cos(w) * INSEL_ABSTAND, mitte.y, mitte.z + Math.sin(w) * INSEL_ABSTAND);
            for (int dy = 3; dy >= -4; dy--)
            {
                final BlockPos p = um.above(dy);
                if (level.getBlockState(p).canBeReplaced() && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP))
                {
                    inseln.add(Vec3.atBottomCenterOf(p));
                    break;
                }
            }
        }
        return inseln.size();
    }

    public List<Vec3> inseln()
    {
        return List.copyOf(inseln);
    }

    /** Loescht jede Insel, in der ein Gegner steht oder auf der ein Block liegt. @return Anzahl der geloeschten */
    public int verdecken(final ServerLevel level)
    {
        int n = 0;
        for (final Vec3 i : List.copyOf(inseln))
        {
            final boolean zu = !level.getBlockState(BlockPos.containing(i)).canBeReplaced()
                    || !level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(i.add(0, 1, 0), INSEL_RADIUS * 2, 3, INSEL_RADIUS * 2), this::schadet).isEmpty();
            if (zu)
            {
                inseln.remove(i);
                level.sendParticles(ParticleTypes.SMOKE, i.x, i.y + 0.5, i.z, 15, 0.6, 0.4, 0.6, 0.01);
                level.playSound(null, BlockPos.containing(i), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1f, 1.4f);
                n++;
            }
        }
        return n;
    }
}
