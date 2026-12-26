package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

/**
 * Eisnetz: ein Entity, kein Block (docs/fremde/02-wesen.md, Abschnitt 1.2). Es fesselt ein Lebewesen: Laufen und Springen
 * gehen nicht (Attribut-Modifikatoren, die auch beim Spieler greifen).
 * <ul>
 *     <li>Es haelt {@link #DAUER} Ticks und reisst nach {@link #TREFFER} Treffern. Der Gefesselte trifft beim Zuschlagen
 *     das Netz, weil er darin steht.</li>
 *     <li>Feuer, Lava und Brennen schmelzen es sofort.</li>
 *     <li>Es wird nicht gespeichert: Nach dem Neuladen ist niemand mehr gefesselt.</li>
 * </ul>
 */
public class Eisnetz extends Entity implements GeoEntity
{
    public static final int DAUER = 80;
    public static final int TREFFER = 3;
    public static final ResourceLocation GEFESSELT = Fremde.id("eisnetz");
    private static final RawAnimation ZITTERN = RawAnimation.begin().thenPlay("misc.spannen").thenLoop("misc.idle");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID gefangener;
    private int treffer = TREFFER;

    public Eisnetz(final EntityType<? extends Eisnetz> typ, final Level level)
    {
        super(typ, level);
    }

    /** Ob ein Lebewesen gerade in einem Eisnetz haengt. */
    public static boolean gefesselt(final LivingEntity l)
    {
        final AttributeInstance tempo = l.getAttribute(Attributes.MOVEMENT_SPEED);
        return tempo != null && tempo.hasModifier(GEFESSELT);
    }

    /**
     * Fesselt ein Lebewesen in einem neuen Netz, falls es nicht schon gefesselt ist.
     *
     * @return das Netz, oder null
     */
    public static Eisnetz fesseln(final ServerLevel level, final LivingEntity ziel)
    {
        return fesseln(level, ziel, FremdeEntities.EISNETZ.get());
    }

    /** Wie {@link #fesseln(ServerLevel, LivingEntity)}, mit einer anderen Art von Fessel ({@link Dornenranke}). */
    public static Eisnetz fesseln(final ServerLevel level, final LivingEntity ziel, final EntityType<? extends Eisnetz> typ)
    {
        if (gefesselt(ziel))
        {
            return null;
        }
        final Eisnetz netz = typ.create(level);
        if (netz == null)
        {
            return null;
        }
        netz.moveTo(ziel.getX(), ziel.getY(), ziel.getZ(), ziel.getYRot(), 0);
        netz.gefangener = ziel.getUUID();
        level.addFreshEntity(netz);
        modifikator(ziel, Attributes.MOVEMENT_SPEED, true);
        modifikator(ziel, Attributes.JUMP_STRENGTH, true);
        modifikator(ziel, Attributes.FLYING_SPEED, true);
        ziel.setDeltaMovement(0, Math.min(0, ziel.getDeltaMovement().y), 0);
        ziel.hurtMarked = true;
        if (ziel instanceof net.minecraft.world.entity.Mob mob)
        {
            mob.getNavigation().stop();
        }
        level.playSound(null, ziel.blockPosition(), netz.fangKlang(), SoundSource.HOSTILE, 1f, 0.8f);
        return netz;
    }

    private static void modifikator(final LivingEntity l, final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr,
                                    final boolean an)
    {
        final AttributeInstance a = l.getAttribute(attr);
        if (a == null)
        {
            return;
        }
        a.removeModifier(GEFESSELT);
        if (an)
        {
            a.addTransientModifier(new AttributeModifier(GEFESSELT, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Laesst ein Lebewesen frei (auch wenn das Netz schon fort ist). */
    public static void loslassen(final LivingEntity l)
    {
        modifikator(l, Attributes.MOVEMENT_SPEED, false);
        modifikator(l, Attributes.JUMP_STRENGTH, false);
        modifikator(l, Attributes.FLYING_SPEED, false);
    }

    /** Sicherung: Ein Spieler ohne Netz in der Naehe ist nie gefesselt (etwa nach einem Teleport). */
    public static void onPlayerTick(final net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event)
    {
        final net.minecraft.world.entity.player.Player p = event.getEntity();
        if (!p.level().isClientSide() && p.tickCount % 20 == 0 && gefesselt(p)
                && p.level().getEntitiesOfClass(Eisnetz.class, p.getBoundingBox().inflate(3), n -> p.getUUID().equals(n.gefangener)).isEmpty())
        {
            loslassen(p);
        }
    }

    public LivingEntity gefangener()
    {
        return gefangener != null && level() instanceof ServerLevel sl && sl.getEntity(gefangener) instanceof LivingEntity l ? l : null;
    }

    public int treffer()
    {
        return treffer;
    }

    @Override
    public void tick()
    {
        super.tick();
        if (!(level() instanceof ServerLevel sl))
        {
            return;
        }
        final LivingEntity g = gefangener();
        if (g == null || !g.isAlive() || g.distanceToSqr(this) > 9 || tickCount > dauer() || g.isOnFire() || g.isInLava() || isInLava())
        {
            zerbrechen(sl);
            return;
        }
        setPos(g.getX(), g.getY(), g.getZ());
        if (g.getDeltaMovement().horizontalDistanceSqr() > 0.0001 || g.getDeltaMovement().y > 0)
        {
            g.setDeltaMovement(0, Math.min(0, g.getDeltaMovement().y), 0);
        }
        halten(sl, g);
    }

    // ---------------------------------------------------------------- Eigenheiten der Fessel

    protected int dauer()
    {
        return DAUER;
    }

    /** Jeden Tick, solange es haelt. */
    protected void halten(final ServerLevel level, final LivingEntity gefangener)
    {
        if (tickCount % 10 == 0)
        {
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1, getZ(), 3, 0.4, 0.6, 0.4, 0.01);
        }
    }

    /** Block, dessen Splitter beim Reissen fliegen. */
    protected net.minecraft.world.level.block.state.BlockState splitter()
    {
        return Blocks.PACKED_ICE.defaultBlockState();
    }

    protected net.minecraft.sounds.SoundEvent reissKlang()
    {
        return FremdeSounds.EISNETZ_REISSEN.get();
    }

    protected net.minecraft.sounds.SoundEvent fangKlang()
    {
        return net.minecraft.sounds.SoundEvents.POWDER_SNOW_PLACE;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (isRemoved() || !(level() instanceof ServerLevel sl))
        {
            return false;
        }
        if (quelle.is(DamageTypeTags.IS_FIRE) || --treffer <= 0)
        {
            zerbrechen(sl);
        }
        else
        {
            sl.playSound(null, blockPosition(), reissKlang(), SoundSource.HOSTILE, 0.6f, 1.4f);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, splitter()), getX(), getY() + 1, getZ(),
                    10, 0.4, 0.6, 0.4, 0.1);
        }
        return true;
    }

    /** Das Netz reisst oder schmilzt: Der Gefangene ist frei. */
    public void zerbrechen(final ServerLevel level)
    {
        level.playSound(null, blockPosition(), reissKlang(), SoundSource.HOSTILE, 1f, 1f);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, splitter()), getX(), getY() + 1, getZ(),
                30, 0.4, 0.8, 0.4, 0.15);
        discard();
    }

    @Override
    public void remove(final RemovalReason grund)
    {
        final LivingEntity g = gefangener();
        if (g != null)
        {
            loslassen(g);
        }
        super.remove(grund);
    }

    @Override
    public boolean isPickable()
    {
        return !isRemoved();
    }

    @Override
    public boolean isAttackable()
    {
        return true;
    }

    @Override
    public boolean shouldBeSaved()
    {
        return false;
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
    }

    @Override
    protected void readAdditionalSaveData(final CompoundTag tag)
    {
    }

    @Override
    protected void addAdditionalSaveData(final CompoundTag tag)
    {
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new AnimationController<>(this, "zittern", 0, state -> state.setAndContinue(ZITTERN)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
