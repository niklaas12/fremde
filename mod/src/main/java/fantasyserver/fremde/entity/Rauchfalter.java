package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Gefahr;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.HoverRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.EnumSet;
import java.util.List;

/**
 * Rauchfalter (Aschenland, passiv, Schwarm, Russgefieder). Ein Glutfalter, dem das Feuer ausgegangen ist
 * (docs/fremde/15-welle10a-nether.md, Abschnitt 5.7).
 * <ul>
 *     <li>Tanzt um Lichter und begleitet, wer eins traegt (Listen {@code fremde:falterlicht}).</li>
 *     <li>Warnt: Kommt etwas Feindliches auf {@link #HORCHT} Bloecke heran, erstarrt der Schwarm {@link #STARR} Ticks lang und stiebt davon.
 *     Vor Spielern weicht er nur ruhig aus.</li>
 * </ul>
 */
public class Rauchfalter extends NeutralesWesen
{
    public static final TagKey<Block> LICHT = TagKey.create(Registries.BLOCK, Fremde.id("falterlicht"));
    public static final TagKey<Item> LICHT_IN_DER_HAND = TagKey.create(Registries.ITEM, Fremde.id("falterlicht"));
    public static final double HORCHT = 20;
    public static final int STARR = 20;
    public static final int FLUCHT = 80;
    /** So lange danach erschrickt er nicht wieder. */
    private static final int PAUSE = 200;
    private static final double SCHWARM = 12;
    private static final double BEGLEITET = 10;
    private static final int LICHT_WEIT = 8;
    private static final RawAnimation ERSTARRT = RawAnimation.begin().thenLoop("misc.erstarrt");
    private static final EntityDataAccessor<Boolean> STEHT = SynchedEntityData.defineId(Rauchfalter.class, EntityDataSerializers.BOOLEAN);

    /** Zaehlt von STARR + FLUCHT herab, danach bis -PAUSE. */
    private int alarm = -PAUSE;
    private Vec3 vor = Vec3.ZERO;

    public Rauchfalter(final EntityType<? extends Rauchfalter> type, final Level level)
    {
        super(type, level);
        xpReward = 1;
        moveControl = new Vogelflug.Flattern(this);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 3).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FLYING_SPEED, 0.55)
                .add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(STEHT, false);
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
        goalSelector.addGoal(1, new Davonstieben());
        goalSelector.addGoal(3, new Ausweichen());
        goalSelector.addGoal(4, new Begleiten());
        goalSelector.addGoal(5, new Tanzen());
        goalSelector.addGoal(6, new Vogelflug.Umherflattern(this, 30));
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    // ---------------------------------------------------------------- Warnen

    public boolean erstarrt()
    {
        return entityData.get(STEHT);
    }

    public boolean flieht()
    {
        return alarm > 0;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (alarm > -PAUSE)
        {
            alarm--;
            if (alarm == FLUCHT)
            {
                entityData.set(STEHT, false);
                playSound(FremdeSounds.RAUCHFALTER_STIEBEN.get(), 0.6f, 1.2f + random.nextFloat() * 0.3f);
            }
        }
        else if ((tickCount + getId()) % 10 == 0)
        {
            final var feind = Gefahr.naechste(level(), position(), HORCHT);
            if (feind != null)
            {
                level().getEntitiesOfClass(Rauchfalter.class, getBoundingBox().inflate(SCHWARM)).forEach(f -> f.erschrickt(feind.position()));
            }
        }
        if (erstarrt())
        {
            setDeltaMovement(getDeltaMovement().scale(0.3));
        }
    }

    public void erschrickt(final Vec3 wovor)
    {
        if (alarm > -PAUSE)
        {
            return;
        }
        alarm = STARR + FLUCHT;
        vor = wovor;
        entityData.set(STEHT, true);
        getNavigation().stop();
    }

    // ---------------------------------------------------------------- Kleinkram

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
    public SoundSource getSoundSource()
    {
        return SoundSource.AMBIENT;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(erstarrt() ? ERSTARRT : !onGround() ? DefaultAnimations.FLY
                : state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
    }

    private static boolean traegtLicht(final Player p)
    {
        return p.getMainHandItem().is(LICHT_IN_DER_HAND) || p.getOffhandItem().is(LICHT_IN_DER_HAND);
    }

    // ---------------------------------------------------------------- Ziele

    /** Eine Sekunde regungslos, dann in die Gegenrichtung. */
    private final class Davonstieben extends Goal
    {
        private int neuerWeg;

        Davonstieben()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse()
        {
            return flieht();
        }

        @Override
        public void start()
        {
            neuerWeg = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            if (!erstarrt() && --neuerWeg <= 0)
            {
                neuerWeg = 15;
                final Vec3 weg = position().subtract(vor);
                Vec3 p = HoverRandomPos.getPos(Rauchfalter.this, 12, 5, weg.x, weg.z, Mth.PI / 3, 4, 1);
                if (p == null)
                {
                    p = HoverRandomPos.getPos(Rauchfalter.this, 8, 5, weg.x, weg.z, Mth.PI, 4, 1);
                }
                if (p != null)
                {
                    getNavigation().moveTo(p.x, p.y, p.z, 2.2);
                }
            }
        }

        @Override
        public void stop()
        {
            entityData.set(STEHT, false);
            getNavigation().stop();
        }
    }

    /** Vor Spielern weicht er ruhig aus, ausser sie tragen ein Licht oder schleichen. */
    private final class Ausweichen extends Goal
    {
        Ausweichen()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            final Player p = random.nextInt(reducedTickDelay(6)) == 0 ? level().getNearestPlayer(Rauchfalter.this, 3) : null;
            if (p == null || p.isShiftKeyDown() || traegtLicht(p))
            {
                return false;
            }
            final Vec3 weg = position().subtract(p.position());
            final Vec3 ort = HoverRandomPos.getPos(Rauchfalter.this, 6, 3, weg.x, weg.z, Mth.PI / 3, 3, 1);
            return ort != null && getNavigation().moveTo(ort.x, ort.y, ort.z, 1.0);
        }

        @Override
        public boolean canContinueToUse()
        {
            return !getNavigation().isDone();
        }
    }

    /** Zwei von dreien begleiten, wer Licht traegt. */
    private final class Begleiten extends Goal
    {
        private Player p;
        private int neuerWeg;

        Begleiten()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean passt()
        {
            return p != null && p.isAlive() && !p.isSpectator() && traegtLicht(p) && distanceToSqr(p) < BEGLEITET * BEGLEITET * 2;
        }

        @Override
        public boolean canUse()
        {
            if (getId() % 3 == 0 || random.nextInt(reducedTickDelay(10)) != 0)
            {
                return false;
            }
            p = level().getNearestPlayer(getX(), getY(), getZ(), BEGLEITET, e -> e instanceof Player s && !s.isSpectator() && traegtLicht(s));
            return passt();
        }

        @Override
        public boolean canContinueToUse()
        {
            return passt();
        }

        @Override
        public void start()
        {
            neuerWeg = 0;
        }

        @Override
        public void tick()
        {
            if (--neuerWeg <= 0)
            {
                neuerWeg = adjustedTickDelay(12 + random.nextInt(10));
                umkreise(p.getEyePosition(), 1.2, 1.6);
            }
        }

        @Override
        public void stop()
        {
            p = null;
            getNavigation().stop();
        }
    }

    private void umkreise(final Vec3 mitte, final double nah, final double tempo)
    {
        final double w = random.nextDouble() * Math.PI * 2;
        final double r = nah + random.nextDouble();
        getNavigation().moveTo(mitte.x + Math.cos(w) * r, mitte.y + random.nextDouble() * 1.4 - 0.6, mitte.z + Math.sin(w) * r, tempo);
    }

    /** Tanzt eine Weile um ein Licht in der Naehe. Der Schwarm teilt sich, was einer gefunden hat. */
    private final class Tanzen extends Goal
    {
        private BlockPos licht;
        private int suche;
        private int rest;
        private int neuerWeg;

        Tanzen()
        {
            setFlags(EnumSet.of(Flag.MOVE));
            suche = random.nextInt(100);
        }

        private boolean leuchtet(final BlockPos p)
        {
            return p != null && level().isLoaded(p) && level().getBlockState(p).is(LICHT) && distanceToSqr(p.getCenter()) < 24 * 24;
        }

        @Override
        public boolean canUse()
        {
            if (--suche > 0)
            {
                return false;
            }
            suche = reducedTickDelay(80 + random.nextInt(80));
            if (!leuchtet(licht))
            {
                licht = andere().stream().map(t -> t.licht).filter(this::leuchtet).findFirst()
                        .orElseGet(() -> BlockPos.findClosestMatch(blockPosition(), LICHT_WEIT, 5, q -> level().getBlockState(q).is(LICHT)).orElse(null));
            }
            return licht != null;
        }

        private List<Tanzen> andere()
        {
            return level().getEntitiesOfClass(Rauchfalter.class, getBoundingBox().inflate(SCHWARM), f -> f != Rauchfalter.this).stream()
                    .flatMap(f -> f.goalSelector.getAvailableGoals().stream()).map(g -> g.getGoal()).filter(Tanzen.class::isInstance).map(Tanzen.class::cast).toList();
        }

        @Override
        public void start()
        {
            rest = 300 + random.nextInt(400);
            neuerWeg = 0;
        }

        @Override
        public boolean canContinueToUse()
        {
            return --rest > 0 && leuchtet(licht);
        }

        @Override
        public void tick()
        {
            if (--neuerWeg <= 0)
            {
                neuerWeg = adjustedTickDelay(15 + random.nextInt(15));
                umkreise(licht.getCenter(), 1.4, 1.0);
            }
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
        }
    }
}
