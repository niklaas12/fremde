package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.Holzspaene;
import fantasyserver.fremde.kryptid.Kryptiden;
import fantasyserver.fremde.kryptid.KryptidDaten;
import fantasyserver.fremde.kryptid.SpurBlock;
import fantasyserver.fremde.welt.Spielzeit;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Holzweibel (docs/fremde/10-kryptiden.md, Abschnitt 3.2): passiv und scheu. Wer schleicht, scheucht sie nicht. Wer sich
 * schleichend auf {@link #GABE_WEITE} Bloecke naehert und sie nicht angegriffen hat, bekommt {@link #SPAENE} Holzspaene, einmal je
 * Spieltag. Nahe einem Kreuzstumpf flieht sie nicht.
 */
public class Holzweibel extends KryptidWesen
{
    public static final double GABE_WEITE = 4.0;
    public static final int SPAENE = 2;

    private final Set<UUID> angreifer = new HashSet<>();

    public Holzweibel(final EntityType<? extends Holzweibel> type, final Level level)
    {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 1)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals()
    {
        ziele(1.5);
    }

    @Override
    public int spurForm()
    {
        return SpurBlock.KLEIN;
    }

    @Override
    protected boolean beachtet(final Player p)
    {
        return !p.isCrouching() || angreifer.contains(p.getUUID());
    }

    @Override
    public boolean scheuJetzt()
    {
        return super.scheuJetzt() && !(level() instanceof ServerLevel sl && Kryptiden.stumpfNahe(sl, blockPosition()));
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (quelle.getEntity() instanceof Player p)
        {
            angreifer.add(p.getUUID());
        }
        return super.hurt(quelle, menge);
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level() instanceof ServerLevel sl && tickCount % 20 == 0)
        {
            for (final Player p : sl.players())
            {
                if (p.isCrouching() && !p.isSpectator() && !angreifer.contains(p.getUUID()) && p.distanceToSqr(this) <= GABE_WEITE * GABE_WEITE)
                {
                    schenke(sl, p);
                }
            }
        }
    }

    /** Schenkt dem Spieler Spaene, falls er heute noch keine bekommen hat. Liefert true, wenn geschenkt wurde. */
    public boolean schenke(final ServerLevel sl, final Player p)
    {
        final long heute = Spielzeit.spieltag(sl.getServer());
        if (KryptidDaten.get(sl.getServer()).spaeneSchonHeute(p.getUUID(), heute))
        {
            return false;
        }
        spawnAtLocation(Holzspaene.neu(heute, SPAENE), 0.5f);
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.WITCH_AMBIENT, SoundSource.NEUTRAL, 0.5f, 1.8f);
        return true;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        final ListTag liste = new ListTag();
        angreifer.forEach(u -> liste.add(NbtUtils.createUUID(u)));
        tag.put("Angreifer", liste);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        angreifer.clear();
        tag.getList("Angreifer", Tag.TAG_INT_ARRAY).forEach(e -> angreifer.add(NbtUtils.loadUUID(e)));
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.fliegenLaufen(this));
    }
}
