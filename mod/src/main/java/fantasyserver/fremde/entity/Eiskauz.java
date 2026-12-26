package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Eiskauz (verborgene Art, Ring 4, Schnee-Biome, nachts, passiv, Greifvoegel). Ein kleiner, schneeweisser Kauz.
 * <ul>
 *     <li>Scheu: Kommt ein Spieler auf {@link #SCHEU} Bloecke heran, ohne zu schleichen und ohne Fisch in der Hand, fliegt
 *     er lautlos davon und landet mindestens {@link #FLUG_MIN} Bloecke von ihm entfernt.</li>
 *     <li>Zaehmen mit rohem Kabeljau oder Lachs (1 zu 3). Zahm folgt er, zieht nie weiter und schenkt seinem Besitzer nachts
 *     Nachtsicht, solange der nicht weiter als {@link #SICHT_WEITE} Bloecke entfernt ist.</li>
 * </ul>
 */
public class Eiskauz extends Begleiter implements SeltenesWesen
{
    public static final double SCHEU = 10;
    public static final int FLUG_MIN = 10;
    public static final double SICHT_WEITE = 16;
    /** Dauer der Nachtsicht je Auffrischung: lang genug, dass sie nicht flackert (unter 10 Sekunden blinkt sie). */
    public static final int SICHT_TICKS = 400;

    private final Verweilen verweilen = new Verweilen();

    public Eiskauz(final EntityType<? extends Eiskauz> type, final Level level)
    {
        super(type, level);
        moveControl = new Vogelflug.Steuerung(this);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FLYING_SPEED, 0.5);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        final FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new PanicGoal(this, 1.4));
        goalSelector.addGoal(3, new Auffliegen());
        goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.0, 8f, 3f));
        // wild sitzt er meist reglos, zahm fliegt er mit
        goalSelector.addGoal(6, new Vogelflug.Umherfliegen(this, 0, () -> !isTame()));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected boolean zaehmfutter(final ItemStack stack)
    {
        return stack.is(Items.COD) || stack.is(Items.SALMON);
    }

    @Override
    public boolean isFood(final ItemStack stack)
    {
        return false;
    }

    @Override
    public boolean wild()
    {
        return false;
    }

    @Override
    public boolean zahm()
    {
        return isTame();
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner)
    {
        return null;
    }

    /** Wer nicht schleicht und keinen Fisch zeigt, verscheucht ihn. */
    public boolean verscheucht(final Player p)
    {
        return Mondhirsch.verscheucht(p) && !zaehmfutter(p.getMainHandItem()) && !zaehmfutter(p.getOffhandItem());
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final ServerLevel level = (ServerLevel) level();
        if (!isTame())
        {
            if (verweilen.tick(this))
            {
                SeltenesWesen.weiterziehen(this);
                return;
            }
            return;
        }
        if (tickCount % 20 == 0)
        {
            nachtsicht(level);
        }
    }

    /** Wer ihn gerade verscheucht, oder null. */
    public Player scheucher()
    {
        return isTame() ? null : level().getNearestPlayer(getX(), getY(), getZ(), SCHEU, e -> e instanceof Player p && verscheucht(p));
    }

    /** Fliegt lautlos davon und landet ein Stueck weiter, am liebsten auf einer Erhoehung. Ein paar Federn bleiben in der Luft. */
    private class Auffliegen extends Vogelflug.Davonfliegen
    {
        Auffliegen()
        {
            super(Eiskauz.this, FLUG_MIN + 2, Eiskauz.this::scheucher);
        }

        @Override
        public void start()
        {
            super.start();
            federn((ServerLevel) level(), blockPosition());
        }
    }

    private void federn(final ServerLevel level, final BlockPos pos)
    {
        level.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.02);
        level.sendParticles(ParticleTypes.WHITE_ASH, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.02);
    }

    /**
     * Zahm: Nachts bekommt der Besitzer in der Naehe Nachtsicht.
     *
     * @return true, wenn der Besitzer Nachtsicht bekommen hat
     */
    public boolean nachtsicht(final ServerLevel level)
    {
        return nachtsicht(!level.isDay());
    }

    /**
     * @param nacht ob es Nacht ist (fest im Test)
     */
    public boolean nachtsicht(final boolean nacht)
    {
        final LivingEntity herr = getOwner();
        if (!nacht || herr == null || herr.level() != level() || distanceToSqr(herr) > SICHT_WEITE * SICHT_WEITE)
        {
            return false;
        }
        herr.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, SICHT_TICKS, 0, true, false, true), this);
        return true;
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
    public boolean causeFallDamage(final float distanz, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    @Override
    protected void checkFallDamage(final double y, final boolean amBoden, final BlockState zustand, final BlockPos pos)
    {
    }

    @Override
    public boolean isFlapping()
    {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return level().isDay() ? null : FremdeSounds.EISKAUZ_RUF.get();
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 400;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.EISKAUZ_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.EISKAUZ_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(bewegung(true));
    }
}
