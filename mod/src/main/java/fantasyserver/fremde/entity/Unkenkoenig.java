package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Unkenkoenig (Lurche, selten, Sumpf, docs/fremde/03-bestiarium.md). Eine Unke mit goldener Krone. Startwerte.
 * <ul>
 *     <li>Hof: Solange er lebt, greifen Moorgaenger im Umkreis von {@link #HOF} Bloecken keine Spieler an.</li>
 *     <li>Krone: Wer ein weisses Tuch (weisser Teppich oder weisse Wolle) neben ihm fallen laesst, auf das legt er seine Krone und
 *     zieht kurz darauf weiter. Einmal je Koenig.</li>
 *     <li>Wer ihn toetet, hat einen Spieltag lang Pech.</li>
 * </ul>
 */
public class Unkenkoenig extends NeutralesWesen implements SeltenesWesen
{
    public static final double HOF = 16.0;
    public static final double TUCH_WEITE = 4.0;
    public static final int PECH_TICKS = 24_000;
    public static final int ABSCHIED_TICKS = 100;
    private final Verweilen verweilen = new Verweilen();
    private boolean kroneAbgelegt;
    private int abschied = -1;

    public Unkenkoenig(final EntityType<? extends Unkenkoenig> type, final Level level)
    {
        super(type, level);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 0).add(Attributes.FOLLOW_RANGE, 12);
    }

    /** Haelt hier ein Unkenkoenig Hof? */
    public static boolean hof(final Level level, final Vec3 pos)
    {
        return !level.getEntitiesOfClass(Unkenkoenig.class, new AABB(pos, pos).inflate(HOF), LivingEntity::isAlive).isEmpty();
    }

    /** Ein weisses Tuch: weisser Teppich oder weisse Wolle. */
    public static boolean tuch(final ItemStack s)
    {
        return s.is(Items.WHITE_CARPET) || s.is(Items.WHITE_WOOL);
    }

    public boolean kroneAbgelegt()
    {
        return kroneAbgelegt;
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new AmphibiousPathNavigation(this, level);
    }

    @Override
    public boolean canDrownInFluidType(final net.neoforged.neoforge.fluids.FluidType typ)
    {
        return false;
    }

    @Override
    public boolean isPushedByFluid()
    {
        return false;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (verweilen.tick(this) || abschied == 0)
        {
            SeltenesWesen.weiterziehen(this);
            return;
        }
        if (abschied > 0)
        {
            abschied--;
        }
        if (!kroneAbgelegt && tickCount % 20 == 0 && level() instanceof ServerLevel sl)
        {
            sl.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(TUCH_WEITE), i -> tuch(i.getItem())).stream().findFirst()
                    .ifPresent(i -> legeKrone(sl, i));
        }
    }

    /** Legt die Krone auf das Tuch (oeffentlich fuer Tests). */
    public boolean legeKrone(final ServerLevel level, final ItemEntity tuch)
    {
        if (kroneAbgelegt)
        {
            return false;
        }
        kroneAbgelegt = true;
        abschied = ABSCHIED_TICKS;
        // Eine Kopie setzen: Nur so sehen die Spieler, dass vom Stapel eines fehlt
        final ItemStack rest = tuch.getItem().copy();
        rest.shrink(1);
        if (rest.isEmpty())
        {
            tuch.discard();
        }
        else
        {
            tuch.setItem(rest);
        }
        level.addFreshEntity(new ItemEntity(level, tuch.getX(), tuch.getY() + 0.2, tuch.getZ(), new ItemStack(FremdeItems.UNKENKRONE.get())));
        level.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1f, 1.2f);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, tuch.getX(), tuch.getY() + 0.3, tuch.getZ(), 8, 0.3, 0.2, 0.3, 0.0);
        return true;
    }

    @Override
    public void die(final DamageSource quelle)
    {
        super.die(quelle);
        if (quelle.getEntity() instanceof Player p)
        {
            p.addEffect(new MobEffectInstance(MobEffects.UNLUCK, PECH_TICKS, 0), this);
        }
    }

    @Override
    public void travel(final Vec3 eingabe)
    {
        if (isControlledByLocalInstance() && isInWater())
        {
            moveRelative(0.04f, eingabe);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.85));
            return;
        }
        super.travel(eingabe);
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
        tag.putBoolean("KroneAbgelegt", kroneAbgelegt);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
        kroneAbgelegt = tag.getBoolean("KroneAbgelegt");
        // Ohne Krone zieht er weiter, auch wenn der Chunk waehrend des Abschieds entladen wurde
        abschied = kroneAbgelegt ? ABSCHIED_TICKS : -1;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.laufen(this));
    }
}
