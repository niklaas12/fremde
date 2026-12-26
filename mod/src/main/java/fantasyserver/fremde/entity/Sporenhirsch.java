package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.welt.Jahreszeit;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Sporenhirsch (Wildnis, passiv). Scheu, flieht. Wer ihn verfolgt (sprintend oder nachdem er ihn verletzt hat), geraet
 * in seine Sporen und wird benommen.
 * <ul>
 *     <li>Zaehmen mit Suessbeeren (1 zu 3), dann mit Sattel ein schnelles Reittier.</li>
 *     <li>Wirft im Fruehling sein Geweih ab (ein Geweih je Jahr), es waechst bis zum naechsten Fruehling nach.</li>
 * </ul>
 */
public class Sporenhirsch extends Reittier
{
    public static final double SPOREN_REICHWEITE = 4;
    private static final EntityDataAccessor<Boolean> GEWEIH = SynchedEntityData.defineId(Sporenhirsch.class, EntityDataSerializers.BOOLEAN);
    private int sporenPause;

    public Sporenhirsch(final EntityType<? extends Sporenhirsch> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return createBaseHorseAttributes().add(Attributes.MAX_HEALTH, 22).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.JUMP_STRENGTH, 0.75);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(GEWEIH, true);
    }

    public boolean hatGeweih()
    {
        return entityData.get(GEWEIH);
    }

    @Override
    protected boolean zaehmfutter(final ItemStack stack)
    {
        return stack.is(Items.SWEET_BERRIES);
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (sporenPause > 0)
        {
            sporenPause--;
        }
        else if (!isTamed() && tickCount % 10 == 0)
        {
            final List<Player> verfolger = level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(SPOREN_REICHWEITE),
                    p -> !p.isCreative() && !p.isSpectator() && (p.isSprinting() || p == getLastHurtByMob()));
            if (!verfolger.isEmpty())
            {
                sporen(verfolger);
            }
        }
        if (tickCount % 100 == 0)
        {
            geweihPruefen(Jahreszeit.aktuell(level()));
        }
    }

    /** Sporenwolke: Uebelkeit und Langsamkeit fuer die Verfolger. */
    public void sporen(final List<Player> verfolger)
    {
        sporenPause = 100;
        for (final Player p : verfolger)
        {
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0), this);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0), this);
        }
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 1.6, getZ(), 40, 1.2, 0.6, 1.2, 0.01);
        }
        level().playSound(null, blockPosition(), FremdeSounds.SPORENHIRSCH_SPOREN.get(), SoundSource.NEUTRAL, 0.8f, 1f);
    }

    /**
     * Im Fruehling faellt das Geweih irgendwann ab (im Schnitt nach gut einer Stunde Spielzeit), ausserhalb waechst es nach.
     */
    public void geweihPruefen(final String saison)
    {
        if ("fruehling".equals(saison))
        {
            if (hatGeweih() && !isBaby() && getRandom().nextInt(40) == 0)
            {
                geweihAbwerfen();
            }
        }
        else if (saison != null && !hatGeweih())
        {
            entityData.set(GEWEIH, true);
        }
    }

    public void geweihAbwerfen()
    {
        entityData.set(GEWEIH, false);
        spawnAtLocation(new ItemStack(FremdeItems.GEWEIH.get()), 1.5f);
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Geweih", hatGeweih());
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(GEWEIH, !tag.contains("Geweih") || tag.getBoolean("Geweih"));
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.SPORENHIRSCH_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.SPORENHIRSCH_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.SPORENHIRSCH_TOD.get();
    }
}
