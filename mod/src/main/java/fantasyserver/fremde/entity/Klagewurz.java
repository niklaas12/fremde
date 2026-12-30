package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Comparator;
import java.util.List;

/**
 * Klagewurz (Aschenland, feindlich, sitzt fest, Wurzelwerk der Tiefe). Ruft mit den Stimmen von Tieren, die es im Nether nicht gibt
 * (docs/fremde/15-welle10a-nether.md, Abschnitt 5.6).
 * <ul>
 *     <li>Kommt jemand auf {@link #GRIFF} Bloecke heran, leuchten {@link #WARNUNG} Ticks lang Wurzeln im Boden auf. Wer dann noch dort steht,
 *     wird von einem {@link Wurzelgriff} gehalten und zweimal geschlagen.</li>
 *     <li>Ein Treffer auf die Pflanze oder eine Schere in der Hand loest den Griff sofort. Danach {@link #PAUSE} Ticks Ruhe.</li>
 *     <li>An bewohnten Orten greift sie niemanden.</li>
 * </ul>
 */
public class Klagewurz extends Monster implements GeoEntity, FremdWesen
{
    public static final double GRIFF = 3.5;
    public static final int WARNUNG = 40;
    public static final int PAUSE = 120;
    /** Nie zwei naeher beieinander ({@link fantasyserver.fremde.spawn.Spawner}). */
    public static final double ABSTAND = 24;
    public static final double RUFT_WEIT = 24;
    private static final double RUFT_NAH = 5;
    private static final double WACH_WEIT = 28;
    /** Wann nach dem Zupacken sie schlaegt. */
    private static final List<Integer> SCHLAEGE = List.of(12, 42);
    /** Bis der Arm trifft. */
    private static final int AUSHOLEN = 6;
    private static final int LINIEN = 7;
    private static final RawAnimation SCHLAEFT = RawAnimation.begin().thenLoop("misc.schlafen");
    private static final RawAnimation RUFT = RawAnimation.begin().thenPlay("misc.rufen");
    private static final RawAnimation SCHLAEGT = RawAnimation.begin().thenPlay("attack.schlag");
    private static final EntityDataAccessor<Boolean> WACH = SynchedEntityData.defineId(Klagewurz.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int warnung;
    private int pause;
    private int ruft = 60;
    private Eisnetz griff;

    public Klagewurz(final EntityType<? extends Klagewurz> type, final Level level)
    {
        super(type, level);
        xpReward = 6;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.ARMOR, 2).add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(WACH, false);
    }

    @Override
    protected void registerGoals()
    {
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    protected void doPush(final Entity wer)
    {
    }

    public boolean wach()
    {
        return entityData.get(WACH);
    }

    /** Leuchten gerade die Wurzeln im Boden? */
    public boolean warnt()
    {
        return warnung > 0;
    }

    /** Wen sie gerade haelt, oder null. */
    public LivingEntity haelt()
    {
        return griff == null || griff.isRemoved() ? null : griff.gefangener();
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl))
        {
            return;
        }
        if (tickCount % 10 == 0)
        {
            entityData.set(WACH, griff != null || sl.getNearestPlayer(getX(), getY(), getZ(), WACH_WEIT, false) != null);
        }
        if (griff != null)
        {
            halten(sl);
        }
        else if (warnung > 0)
        {
            warnen(sl);
        }
        else if (pause > 0)
        {
            pause--;
        }
        else if (tickCount % 4 == 0 && opfer() != null)
        {
            warnung = WARNUNG;
            sl.playSound(null, blockPosition(), FremdeSounds.KLAGEWURZ_WARNUNG.get(), SoundSource.HOSTILE, 1.2f, 0.7f);
        }
        rufen(sl);
    }

    /** Der Naechste in Reichweite, der sich greifen laesst. */
    public Player opfer()
    {
        if (level().getDifficulty() == Difficulty.PEACEFUL)
        {
            return null;
        }
        return level().players().stream().filter(p -> distanceToSqr(p) < GRIFF * GRIFF && p.isAlive() && !p.isPassenger() && !p.getAbilities().flying && p.getY() - getY() < 2
                && canAttack(p) && hasLineOfSight(p) && !Ziele.bewohnt(p)).min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    private void warnen(final ServerLevel sl)
    {
        // Leuchtende Wurzeln laufen im Boden nach aussen, bis dorthin, wo sie greifen kann
        final double weit = Math.min(1, (WARNUNG - warnung + 8) / 20.0) * GRIFF;
        for (int i = 0; i < LINIEN && warnung % 2 == 0; i++)
        {
            final double r = random.nextDouble() * weit;
            final double w = i * Math.PI * 2 / LINIEN + getId() + Math.sin(r * 2 + i) * 0.16;
            final double x = getX() + Math.cos(w) * r;
            final double z = getZ() + Math.sin(w) * r;
            sl.sendParticles(ParticleTypes.SMALL_FLAME, x, boden(x, z) + 0.06, z, 1, 0.02, 0, 0.02, 0);
            if (warnung % 8 == 0)
            {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SOUL_SAND.defaultBlockState()), x, boden(x, z) + 0.1, z, 2, 0.1, 0, 0.1, 0.02);
            }
        }
        if (--warnung > 0)
        {
            return;
        }
        final Player p = opfer();
        griff = p == null ? null : Eisnetz.fesseln(sl, p, FremdeEntities.WURZELGRIFF.get());
        if (griff == null)
        {
            pause = PAUSE / 4;
            return;
        }
        final double x = p.getX() - getX();
        final double z = p.getZ() - getZ();
        setYRot((float) Math.toDegrees(Math.atan2(z, x)) - 90);
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    /** Oberkante des Bodens an dieser Stelle, hoechstens zwei Bloecke ueber oder unter ihr. */
    private double boden(final double x, final double z)
    {
        final BlockPos.MutableBlockPos p = BlockPos.containing(x, getY() + 1.2, z).mutable();
        for (int i = 0; i < 4; i++)
        {
            final var form = level().getBlockState(p).getCollisionShape(level(), p);
            if (!form.isEmpty())
            {
                return p.getY() + form.max(net.minecraft.core.Direction.Axis.Y);
            }
            p.move(0, -1, 0);
        }
        return getY();
    }

    private void halten(final ServerLevel sl)
    {
        final LivingEntity g = griff.gefangener();
        if (griff.isRemoved() || g == null)
        {
            griff = null;
            pause = PAUSE;
            return;
        }
        for (final InteractionHand hand : InteractionHand.values())
        {
            final ItemStack schere = g.getItemInHand(hand);
            if (griff.tickCount > 2 && schere.is(Tags.Items.TOOLS_SHEAR))
            {
                schere.hurtAndBreak(1, g, LivingEntity.getSlotForHand(hand));
                sl.playSound(null, g.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1f, 1f);
                loslassen();
                return;
            }
        }
        if (SCHLAEGE.contains(griff.tickCount))
        {
            triggerAnim("ausloeser", "schlag");
        }
        else if (SCHLAEGE.contains(griff.tickCount - AUSHOLEN))
        {
            sl.playSound(null, blockPosition(), FremdeSounds.KLAGEWURZ_SCHLAG.get(), SoundSource.HOSTILE, 1f, 0.8f);
            doHurtTarget(g);
        }
    }

    /** Laesst los und braucht dann eine Weile. */
    public void loslassen()
    {
        if (griff != null && level() instanceof ServerLevel sl)
        {
            if (!griff.isRemoved())
            {
                griff.zerbrechen(sl);
            }
            griff = null;
            pause = PAUSE;
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen)
        {
            loslassen();
        }
        return getroffen;
    }

    @Override
    public void remove(final RemovalReason grund)
    {
        loslassen();
        super.remove(grund);
    }

    private void rufen(final ServerLevel sl)
    {
        if (--ruft > 0)
        {
            return;
        }
        ruft = 120 + random.nextInt(140);
        if (griff != null || warnung > 0 || sl.getNearestPlayer(getX(), getY(), getZ(), RUFT_WEIT, false) == null
                || sl.getNearestPlayer(getX(), getY(), getZ(), RUFT_NAH, false) != null)
        {
            return;
        }
        triggerAnim("ausloeser", "ruf");
        // Lautstaerke 1,6: hoerbar bis gut 24 Bloecke. Etwas zu tief, wer genau hinhoert, merkt es
        sl.playSound(null, blockPosition(), stimme(), SoundSource.NEUTRAL, 1.6f, 0.82f + random.nextFloat() * 0.12f);
    }

    /** Jede Pflanze hat ihre eigene Stimme. */
    private SoundEvent stimme()
    {
        return switch (Math.floorMod(getUUID().hashCode(), 4))
        {
            case 0 -> SoundEvents.SHEEP_AMBIENT;
            case 1 -> SoundEvents.COW_AMBIENT;
            case 2 -> SoundEvents.PIG_AMBIENT;
            default -> SoundEvents.VILLAGER_AMBIENT;
        };
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.stimme(this, "ambient");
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

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(wach() ? DefaultAnimations.IDLE : SCHLAEFT)));
        controllers.add(Animationen.ausloeser(this, "ruf", RUFT).triggerableAnim("schlag", SCHLAEGT));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
