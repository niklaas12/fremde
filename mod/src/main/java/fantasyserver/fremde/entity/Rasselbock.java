package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.welt.Jahreszeit;
import fantasyserver.fremde.welt.Spielzeit;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Rasselbock (Mischwesen, Thueringen, docs/fremde/10-kryptiden.md, Abschnitt 3.3). Ein Hase mit Rehgeweih, wie der Wolpertinger
 * mit Laterne und Fangsack zu fangen, aber ohne Fluegel: Er gleitet nicht. Startwerte.
 * <ul>
 *     <li>Geweihabwurf: Im Fruehling wirft er sein Geweih ab ({@link #ABWURF_ABSTAND} Spieltage Abstand). Ohne Jahreszeiten alle
 *     {@link #ABWURF_OHNE_SAISON} Spieltage.</li>
 * </ul>
 */
public class Rasselbock extends Wolpertinger
{
    public static final int ABWURF_ABSTAND = 20;
    public static final int ABWURF_OHNE_SAISON = 8;
    private long letzterAbwurf = -1;

    public Rasselbock(final EntityType<? extends Rasselbock> type, final Level level)
    {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.42)
                .add(Attributes.ATTACK_DAMAGE, 1).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected boolean gleitet()
    {
        return false;
    }

    /** Ob heute Abwurfzeit ist. Der erste Tag nach dem Erscheinen zaehlt als letzter Abwurf. */
    public boolean abwurfZeit(final ServerLevel level, final long heute)
    {
        if (letzterAbwurf < 0)
        {
            letzterAbwurf = heute;
            return false;
        }
        final String saison = Jahreszeit.aktuell(level);
        if (saison == null)
        {
            return heute - letzterAbwurf >= ABWURF_OHNE_SAISON;
        }
        return "fruehling".equals(saison) && heute - letzterAbwurf >= ABWURF_ABSTAND;
    }

    /** Wirft das Geweih ab (oeffentlich fuer Tests). */
    public void werfeAb(final ServerLevel level, final long heute)
    {
        letzterAbwurf = heute;
        spawnAtLocation(new ItemStack(FremdeItems.RASSELBOCKGEWEIH.get()));
        level.playSound(null, blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 1f, 0.7f);
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (tickCount % 200 == 0 && level() instanceof ServerLevel sl && getRandom().nextInt(10) == 0)
        {
            final long heute = Spielzeit.spieltag(sl.getServer());
            if (abwurfZeit(sl, heute))
            {
                werfeAb(sl, heute);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putLong("LetzterAbwurf", letzterAbwurf);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        letzterAbwurf = tag.contains("LetzterAbwurf") ? tag.getLong("LetzterAbwurf") : -1;
    }
}
