package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Nebeleule (Wildnis, passiv). Fliegt lautlos. Ihren Ruf hoert nur, wer still steht.
 * <ul>
 *     <li>Zaehmen mit rohem Kaninchenfleisch (1 zu 4). Zahm bleibt sie in der Naehe und ruft laut, wenn sich feindliche
 *     Wesen dem Besitzer naehern ({@link #GEFAHR} Bloecke).</li>
 *     <li>Drops: Eulenfedern.</li>
 * </ul>
 */
public class Nebeleule extends Begleiter
{
    public static final double HOERWEITE = 32;
    public static final double GEFAHR = 16;
    public static final double SCHEU = 10;
    private final Map<UUID, Vec3> letztePos = new HashMap<>();
    /** In Sekunden, siehe {@link #customServerAiStep}. */
    private int rufPause = 10;
    private int warnPause;

    public Nebeleule(final EntityType<? extends Nebeleule> type, final Level level)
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
        goalSelector.addGoal(3, new Vogelflug.Davonfliegen(this, 14, this::scheucher));
        goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.0, 8f, 3f));
        // tagsueber sitzt sie meist still
        goalSelector.addGoal(6, new Vogelflug.Umherfliegen(this, 0, () -> level().isDay()));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    /** Wer die wilde Eule aufscheucht: Spieler, die in {@link #SCHEU} Bloecken nicht schleichen und ihr kein Futter zeigen. */
    public Player scheucher()
    {
        return isTame() ? null : level().getNearestPlayer(getX(), getY(), getZ(), SCHEU, e -> e instanceof Player p && Mondhirsch.verscheucht(p)
                && !zaehmfutter(p.getMainHandItem()) && !zaehmfutter(p.getOffhandItem()));
    }

    @Override
    protected boolean zaehmfutter(final ItemStack stack)
    {
        return stack.is(Items.RABBIT);
    }

    @Override
    protected int zaehmChance()
    {
        return 4;
    }

    @Override
    public boolean isFood(final ItemStack stack)
    {
        return false;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel level))
        {
            return;
        }
        if (warnPause > 0)
        {
            warnPause--;
        }
        if (tickCount % 20 != 0)
        {
            return;
        }
        if (isTame() && warnPause <= 0 && gefahrFuerBesitzer())
        {
            warnen();
        }
        if (--rufPause <= 0 && (!level.isDay() || isTame()))
        {
            rufPause = 10 + getRandom().nextInt(20);
            rufen(level);
        }
        letztePos.clear();
        for (final ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(HOERWEITE)))
        {
            letztePos.put(p.getUUID(), p.position());
        }
    }

    /**
     * Ruft: Hoeren koennen es nur Spieler, die seit der letzten Pruefung (eine Sekunde) still gestanden haben.
     *
     * @return wie viele Spieler den Ruf gehoert haben
     */
    public int rufen(final ServerLevel level)
    {
        int gehoert = 0;
        for (final ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(HOERWEITE)))
        {
            final Vec3 vorher = letztePos.get(p.getUUID());
            if (vorher != null && vorher.distanceToSqr(p.position()) < 0.01)
            {
                p.connection.send(new ClientboundSoundEntityPacket(FremdeSounds.EULE_RUF, SoundSource.NEUTRAL, this, 1.2f,
                        0.9f + getRandom().nextFloat() * 0.2f, getRandom().nextLong()));
                gehoert++;
            }
        }
        return gehoert;
    }

    /** Merkt sich die aktuellen Spielerpositionen (fuer den Test). */
    public void merkePositionen()
    {
        letztePos.clear();
        level().getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(HOERWEITE)).forEach(p -> letztePos.put(p.getUUID(), p.position()));
    }

    /**
     * @return ob ein feindliches Wesen dem Besitzer naeher als {@link #GEFAHR} Bloecke ist
     */
    public boolean gefahrFuerBesitzer()
    {
        final LivingEntity herr = getOwner();
        if (herr == null || herr.level() != level() || distanceToSqr(herr) > 48 * 48)
        {
            return false;
        }
        return !level().getEntitiesOfClass(Mob.class, herr.getBoundingBox().inflate(GEFAHR),
                m -> m.isAlive() && (feindlich(m) || m.getTarget() == herr) && !(m instanceof Begleiter b && b.isTame())).isEmpty();
    }

    /** Von Natur aus feindlich. Der wilde Frostwolf gehoert dazu, ist aber als zaehmbares Tier kein {@link Enemy}. */
    static boolean feindlich(final Mob m)
    {
        return m instanceof Enemy || m instanceof Frostwolf w && w.wild() && !w.isBaby();
    }

    /** Lauter Warnruf, dann eine Weile Ruhe. */
    public void warnen()
    {
        warnPause = 200;
        level().playSound(null, blockPosition(), FremdeSounds.EULE_WARNEN.get(), SoundSource.NEUTRAL, 2f, 1f);
    }

    @Override
    public AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner)
    {
        return null;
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
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.EULE_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.EULE_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(bewegung(true));
    }
}
