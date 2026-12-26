package fantasyserver.fremde.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.HashSet;
import java.util.Set;

/**
 * Guetel (Berggeister, kleiner Grubengeist aus dem Erzgebirge, docs/fremde/10-kryptiden.md, Abschnitt 3.7). Selten. Startwerte.
 * <ul>
 *     <li>Flieht nicht (Berggeister). Ist ein Spieler naeher als {@link #SPIELER_WEITE} Bloecke, sucht er alle {@link #KLOPF_PAUSE}
 *     Ticks Erz in {@link #ERZ_WEITE} Bloecken, das an Luft grenzt, geht hin und klopft dreimal an die Wand davor.</li>
 *     <li>Nicht zu verletzen: Wer ihn schlaegt, dem verschwindet er.</li>
 * </ul>
 */
public class Guetel extends NeutralesWesen implements Kryptid, SeltenesWesen
{
    public static final int KLOPF_PAUSE = 200;
    public static final int ERZ_WEITE = 6;
    public static final double SPIELER_WEITE = 16.0;
    public static final double KLOPF_NAH = 2.5;
    private static final RawAnimation KLOPFEN = RawAnimation.begin().thenPlay("misc.klopfen");
    /** Abstand der drei Schlaege in Ticks, wie in misc.klopfen (0,3 s, 0,6 s, 0,9 s). */
    private static final int SCHLAG_TAKT = 6;
    private final Verweilen verweilen = new Verweilen();
    private int klopfPause = KLOPF_PAUSE / 4;
    private BlockPos erz;
    /** So lange ist er schon zum Erz unterwegs. */
    private int unterwegs;
    /** Erze, die er nicht erreicht hat (hoch in der Decke, hinter der Wand). Er versucht es erst mit den anderen. */
    private final Set<BlockPos> unerreicht = new HashSet<>();
    private BlockPos klopftAn;
    private int klopfUhr;

    public Guetel(final EntityType<? extends Guetel> type, final Level level)
    {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 0).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6)
        {
            /** Nicht auf dem Weg zum Erz und nicht beim Klopfen. */
            @Override
            public boolean canUse()
            {
                return erz == null && klopfUhr <= 0 && super.canUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public int spurForm()
    {
        return -1;
    }

    public static boolean erz(final BlockState s)
    {
        return s.is(Tags.Blocks.ORES);
    }

    public BlockPos ziel()
    {
        return erz;
    }

    /** Naechstes Erz in Reichweite, das an Luft grenzt (also in einer Wand sichtbar ist), oder null. */
    public BlockPos erzSuchen(final ServerLevel level)
    {
        BlockPos bestes = null;
        double abstand = Double.MAX_VALUE;
        for (final BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-ERZ_WEITE, -ERZ_WEITE, -ERZ_WEITE), blockPosition().offset(ERZ_WEITE, ERZ_WEITE, ERZ_WEITE)))
        {
            if (erz(level.getBlockState(p)) && !unerreicht.contains(p) && anLuft(level, p) && p.distSqr(blockPosition()) < abstand)
            {
                abstand = p.distSqr(blockPosition());
                bestes = p.immutable();
            }
        }
        return bestes;
    }

    private static boolean anLuft(final ServerLevel level, final BlockPos p)
    {
        for (final Direction d : Direction.values())
        {
            if (level.getBlockState(p.relative(d)).isAir())
            {
                return true;
            }
        }
        return false;
    }

    /** Klopft dreimal an das Erz (oeffentlich fuer Tests). */
    public void klopfe(final ServerLevel level, final BlockPos wo)
    {
        getLookControl().setLookAt(wo.getX() + 0.5, wo.getY() + 0.5, wo.getZ() + 0.5);
        triggerAnim("ausloeser", "klopfen");
        klopftAn = wo;
        klopfUhr = 3 * SCHLAG_TAKT;
    }

    /** Einer der drei Schlaege, zusammen mit der Hand in der Animation. */
    private void schlag(final ServerLevel level, final BlockPos wo, final int nummer)
    {
        level.playSound(null, wo, SoundEvents.STONE_HIT, SoundSource.NEUTRAL, 1.2f, 0.7f + nummer * 0.1f);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(wo)), wo.getX() + 0.5, wo.getY() + 0.5, wo.getZ() + 0.5,
                4, 0.4, 0.4, 0.4, 0.05);
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (verweilen.tick(this))
        {
            SeltenesWesen.weiterziehen(this);
            return;
        }
        if (!(level() instanceof ServerLevel sl))
        {
            return;
        }
        if (klopfUhr > 0 && --klopfUhr % SCHLAG_TAKT == 0)
        {
            schlag(sl, klopftAn, 2 - klopfUhr / SCHLAG_TAKT);
        }
        if (erz != null)
        {
            if (!erz(sl.getBlockState(erz)))
            {
                erz = null;
            }
            else if (distanceToSqr(erz.getCenter()) <= KLOPF_NAH * KLOPF_NAH)
            {
                getNavigation().stop();
                klopfe(sl, erz);
                erz = null;
            }
            else if (++unterwegs > KLOPF_PAUSE)
            {
                getNavigation().stop();
                unerreicht.add(erz);
                erz = null;
            }
            else if (tickCount % 20 == 0)
            {
                getNavigation().moveTo(erz.getX() + 0.5, erz.getY(), erz.getZ() + 0.5, 1.0);
            }
            return;
        }
        if (--klopfPause <= 0)
        {
            klopfPause = KLOPF_PAUSE;
            if (sl.getNearestPlayer(this, SPIELER_WEITE) != null)
            {
                erz = erzSuchen(sl);
                unterwegs = 0;
                if (erz == null)
                {
                    unerreicht.clear();
                }
            }
        }
    }

    @Override
    public boolean isInvulnerableTo(final DamageSource quelle)
    {
        return !quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (!isInvulnerableTo(quelle))
        {
            return super.hurt(quelle, menge);
        }
        if (level() instanceof ServerLevel sl && quelle.getEntity() instanceof Player)
        {
            sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.4, getZ(), 10, 0.2, 0.3, 0.2, 0.02);
            sl.playSound(null, blockPosition(), SoundEvents.STONE_BREAK, SoundSource.NEUTRAL, 0.8f, 1.6f);
            discard();
        }
        return false;
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return false;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        verweilen.speichern(tag);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.laufen(this));
        controllers.add(Animationen.ausloeser(this, "klopfen", KLOPFEN));
    }
}
