package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Hoehlenbaer (Baeren, neutral, gross, Untergrund, docs/fremde/02-wesen.md). Ein massiger Baer, der das ganze Jahr in Hoehlen ruht.
 * <ul>
 *     <li>Spawnt schlafend unter Tage (nicht aus dem Spawn-Ei), unabhaengig von der Jahreszeit.</li>
 *     <li>Wer ohne zu schleichen naeher als {@link #LAUSCH_WEITE} Bloecke kommt, weckt ihn je Sekunde mit {@link #WECKCHANCE_LAUT}.
 *     Ein Treffer weckt ihn immer. Geweckt bruellt er und greift den Stoerenfried wuetend an (wie der Aschbaer).</li>
 *     <li>Hat er {@link #WIEDER_EINSCHLAFEN} Ticks kein Ziel mehr und liegt er unter Dach, legt er sich wieder hin.</li>
 *     <li>Drops: Baerenfell.</li>
 * </ul>
 */
public class Hoehlenbaer extends Aschbaer
{
    public static final double LAUSCH_WEITE = 5;
    public static final float WECKCHANCE_LAUT = 0.1f;
    public static final int WIEDER_EINSCHLAFEN = 1200;
    private int ruhe;

    public Hoehlenbaer(final EntityType<? extends Hoehlenbaer> type, final Level level)
    {
        super(type, level);
        xpReward = 20;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 80).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 11).add(Attributes.ARMOR, 5).add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
                .add(Attributes.FOLLOW_RANGE, 20).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    public boolean hungrig()
    {
        return false;
    }

    @Override
    protected boolean legtVorrat()
    {
        return false;
    }

    /** Ruht ganzjaehrig: kein Aufwachen zum Ende einer Jahreszeit. */
    @Override
    public boolean winterendePruefen()
    {
        return false;
    }

    /** Fester Block ueber ihm (Hoehle). */
    public static boolean unterDach(final LevelReader level, final net.minecraft.core.BlockPos pos)
    {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) > pos.getY() + 1;
    }

    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance schwierigkeit, final MobSpawnType grund,
                                        final SpawnGroupData daten)
    {
        final SpawnGroupData d = super.finalizeSpawn(level, schwierigkeit, grund, daten);
        if (grund != MobSpawnType.SPAWN_EGG && !schlaeft() && unterDach(level, blockPosition()))
        {
            einschlafen();
        }
        return d;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (schlaeft())
        {
            ruhe = 0;
            if (tickCount % 20 == 0 && level() instanceof ServerLevel sl)
            {
                lauschen(sl, getRandom().nextFloat());
            }
            return;
        }
        ruhe = getTarget() == null ? ruhe + 1 : 0;
        if (ruhe >= WIEDER_EINSCHLAFEN && unterDach(level(), blockPosition()))
        {
            ruhe = 0;
            einschlafen();
        }
    }

    /**
     * Lauscht im Schlaf: Ist ein lauter Spieler in der Naehe und faellt der Wurf, wacht er wuetend auf.
     *
     * @param wurf Zufallswert 0..1 (fest im Test)
     * @return ob er aufgewacht ist
     */
    public boolean lauschen(final ServerLevel level, final float wurf)
    {
        if (!schlaeft() || wurf >= WECKCHANCE_LAUT)
        {
            return false;
        }
        final Player laut = level.getNearestPlayer(getX(), getY(), getZ(), LAUSCH_WEITE, e -> e instanceof Player p && Firnbaer.stoertSchlaf(p));
        if (laut == null)
        {
            return false;
        }
        aufwachen(laut, true);
        return true;
    }

    /** Fuer den Test: Ticks ohne Ziel. */
    public void setzeRuhe(final int ticks)
    {
        ruhe = ticks;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Ruhe", ruhe);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        ruhe = tag.getInt("Ruhe");
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return schlaeft() ? null : FremdeSounds.stimme(this, "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.stimme(this, "hurt");
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.stimme(this, "death");
    }
}
