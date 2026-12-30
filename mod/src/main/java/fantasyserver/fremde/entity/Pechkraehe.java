package fantasyserver.fremde.entity;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.welt.Wegweiser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.AirRandomPos;
import net.minecraft.world.entity.ai.util.HoverRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Pechkraehe (Vorhoelle, neutral, Schwarm, Russgefieder). Eine Aschkraehe, die Gold sammelt
 * (docs/fremde/15-welle10a-nether.md, Abschnitt 5.3).
 * <ul>
 *     <li>Hebt Gold vom Boden auf (Liste {@code fremde:kraehengold}) und laesst es beim Tod fallen.</li>
 *     <li>Wirft ihr jemand einen Goldklumpen hin, fliegt sie voraus zur naechsten Festung oder Bastion ({@link Wegweiser}), wartet auf ihn und
 *     setzt sich spaetestens nach {@link #WEIT} Bloecken hin und zeigt weiter. Je Spieler alle {@link #RUHE} Ticks.</li>
 *     <li>Schlaegt man eine, wehrt sich der Schwarm {@link #WEHRT} Ticks lang.</li>
 * </ul>
 */
public class Pechkraehe extends NeutralesWesen
{
    public static final TagKey<Item> GOLD = TagKey.create(Registries.ITEM, Fremde.id("kraehengold"));
    public static final double WEIT = 250;
    /** So nah am Ziel ist sie fertig: Von hier sieht oder findet man es. */
    public static final double NAH = 40;
    public static final int RUHE = 12000;
    public static final int WEHRT = 300;
    public static final int ZEIGT = 400;
    /** So weit fliegt sie voraus, bevor sie wartet, und so lange wartet sie. */
    private static final double VORAUS = 14;
    private static final int WARTET = 1200;
    private static final int GEDULD = 200;
    private static final String GEFUEHRT = "fremde.pechkraehe";
    private static final RawAnimation WEIST = RawAnimation.begin().thenLoop("misc.weisen");
    private static final EntityDataAccessor<Boolean> TRAEGT = SynchedEntityData.defineId(Pechkraehe.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ZEIGEND = SynchedEntityData.defineId(Pechkraehe.class, EntityDataSerializers.BOOLEAN);

    private ItemStack schnabel = ItemStack.EMPTY;
    private int wehrtSeit;
    private UUID gast;
    private BlockPos ziel;

    public Pechkraehe(final EntityType<? extends Pechkraehe> type, final Level level)
    {
        super(type, level);
        xpReward = 2;
        moveControl = new Vogelflug.Steuerung(this);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FLYING_SPEED, 0.5)
                .add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(TRAEGT, false);
        builder.define(ZEIGEND, false);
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
        super.registerGoals();
        goalSelector.addGoal(3, new Fuehren());
        goalSelector.addGoal(4, new Sammeln());
        goalSelector.addGoal(5, new Vogelflug.Umherfliegen(this, 0.35, () -> Lebensweise.ruhezeit(this)));
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return schnabel.isEmpty();
    }

    // ---------------------------------------------------------------- Wehren

    @Override
    public void setTarget(final LivingEntity neu)
    {
        if (neu != null && neu != getTarget())
        {
            wehrtSeit = tickCount;
        }
        super.setTarget(neu);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        wehrtSeit = tickCount;
        return super.hurt(quelle, menge);
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (getTarget() != null && tickCount - wehrtSeit > WEHRT)
        {
            Ziele.vergessen(this);
        }
    }

    // ---------------------------------------------------------------- Gold

    public ItemStack schnabel()
    {
        return schnabel;
    }

    /** Traegt sie etwas im Schnabel? Auch auf dem Client. */
    public boolean traegt()
    {
        return entityData.get(TRAEGT);
    }

    private void nimm(final ItemStack was)
    {
        schnabel = was;
        entityData.set(TRAEGT, !was.isEmpty());
    }

    /** Nimmt sie das? Einen Klumpen, der gerade nichts bewirkt, laesst sie liegen, statt ihn zu stehlen. */
    private boolean will(final ItemEntity item)
    {
        if (!item.isAlive() || item.hasPickUpDelay() || !item.getItem().is(GOLD) || item.getOwner() instanceof Pechkraehe)
        {
            return false;
        }
        return angebot(item) == null ? schnabel.isEmpty() : fuehrtJetzt(angebot(item));
    }

    /** Der Spieler, der ihr diesen Klumpen hingeworfen hat, oder null. */
    private static Player angebot(final ItemEntity item)
    {
        return item.getItem().is(Items.GOLD_NUGGET) && item.getOwner() instanceof Player p ? p : null;
    }

    private boolean fuehrtJetzt(final Player p)
    {
        final CompoundTag daten = p.getPersistentData();
        final long jetzt = level().getGameTime();
        return ziel == null && !(daten.contains(GEFUEHRT) && jetzt >= daten.getLong(GEFUEHRT) && jetzt - daten.getLong(GEFUEHRT) < RUHE);
    }

    public void aufheben(final ItemEntity item)
    {
        if (!(level() instanceof ServerLevel sl))
        {
            return;
        }
        final Player p = angebot(item);
        sl.playSound(null, blockPosition(), FremdeSounds.PECHKRAEHE_PICKEN.get(), SoundSource.NEUTRAL, 0.8f, 1f);
        if (p == null)
        {
            nimm(item.getItem().copy());
            item.discard();
            return;
        }
        final BlockPos dorthin = level().dimension() == Level.NETHER ? Wegweiser.naechstes(sl, blockPosition(), Wegweiser.KRAEHENZIEL, Config.NETHER_KRAEHE_SUCHWEITE.get()) : null;
        if (dorthin == null || Wegweiser.flach(dorthin, blockPosition()) < NAH * NAH)
        {
            // Kennt keinen Ort: Sie legt ihn zurueck. Wer als Werfer eingetragen ist, hebt ihn nicht noch einmal auf
            item.setThrower(this);
            item.setDeltaMovement(p.position().subtract(item.position()).normalize().scale(0.15).add(0, 0.2, 0));
            sl.playSound(null, blockPosition(), FremdeSounds.PECHKRAEHE_RUF.get(), SoundSource.NEUTRAL, 0.8f, 0.7f);
            return;
        }
        fuehre(p, dorthin);
        if (schnabel.isEmpty())
        {
            nimm(item.getItem().copyWithCount(1));
        }
        if (item.getItem().getCount() <= 1)
        {
            item.discard();
            return;
        }
        // Der Rest bleibt fuer ihn liegen
        item.setItem(item.getItem().copyWithCount(item.getItem().getCount() - 1));
        item.setThrower(this);
    }

    public void fuehre(final Player p, final BlockPos dorthin)
    {
        gast = p.getUUID();
        ziel = dorthin;
        p.getPersistentData().putLong(GEFUEHRT, level().getGameTime());
    }

    public BlockPos ziel()
    {
        return ziel;
    }

    /** Sitzt sie und zeigt den Rest des Wegs? */
    public boolean zeigt()
    {
        return entityData.get(ZEIGEND);
    }

    @Override
    protected void dropCustomDeathLoot(final ServerLevel level, final DamageSource quelle, final boolean vonSpieler)
    {
        super.dropCustomDeathLoot(level, quelle, vonSpieler);
        if (!schnabel.isEmpty())
        {
            spawnAtLocation(schnabel);
            nimm(ItemStack.EMPTY);
        }
    }

    // ---------------------------------------------------------------- Speichern, Animation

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
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        if (!schnabel.isEmpty())
        {
            tag.put("Schnabel", schnabel.save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        nimm(tag.contains("Schnabel") ? ItemStack.parse(registryAccess(), tag.getCompound("Schnabel")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY);
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(!onGround() ? DefaultAnimations.FLY : zeigt() ? WEIST
                : state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
    }

    // ---------------------------------------------------------------- Ziele

    /** Holt Gold in 8 Bloecken. Was sie nicht erreicht, laesst sie nach {@link #GEDULD} Ticks liegen. */
    private final class Sammeln extends Goal
    {
        private final Set<Integer> unerreichbar = new HashSet<>();
        private ItemEntity item;
        private int suche;
        private int neuerWeg;
        private int geduld;

        Sammeln()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            if (getTarget() != null || ziel != null || --suche > 0)
            {
                return false;
            }
            suche = reducedTickDelay(20);
            item = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(8), i -> !unerreichbar.contains(i.getId()) && will(i)).stream()
                    .min(Comparator.comparingDouble(Pechkraehe.this::distanceToSqr)).orElse(null);
            return item != null;
        }

        @Override
        public boolean canContinueToUse()
        {
            return item != null && getTarget() == null && geduld > 0 && will(item);
        }

        @Override
        public void start()
        {
            neuerWeg = 0;
            geduld = adjustedTickDelay(GEDULD);
        }

        @Override
        public void tick()
        {
            geduld--;
            if (distanceToSqr(item) < 2.0 && getSensing().hasLineOfSight(item))
            {
                aufheben(item);
                item = null;
            }
            else if (--neuerWeg <= 0)
            {
                neuerWeg = adjustedTickDelay(10);
                getNavigation().moveTo(item.getX(), item.getY() + 0.3, item.getZ(), 1.1);
            }
        }

        @Override
        public void stop()
        {
            if (item != null && item.isAlive() && geduld <= 0)
            {
                if (unerreichbar.size() >= 64)
                {
                    unerreichbar.clear();
                }
                unerreichbar.add(item.getId());
            }
            item = null;
            getNavigation().stop();
        }
    }

    /** Fliegt voraus, wartet, wenn er zurueckbleibt, und zeigt am Ende den Rest des Wegs. */
    private final class Fuehren extends Goal
    {
        private Vec3 start;
        private Vec3 zuletzt;
        private int neuerWeg;
        private int wartet;
        private int festgefahren;
        private int zeigt;

        Fuehren()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return ziel != null && getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void start()
        {
            start = position();
            zuletzt = position();
            neuerWeg = 0;
            wartet = 0;
            festgefahren = 0;
            zeigt = 0;
        }

        @Override
        public void tick()
        {
            if (ziel == null)
            {
                // Ob sie weiter fuehrt, wird nur jeden zweiten Tick geprueft: Dazwischen ist hier schon Schluss
                return;
            }
            final Player p = level().getPlayerByUUID(gast);
            if (zeigt > 0)
            {
                zeigen();
                return;
            }
            final double fern = p == null ? Double.MAX_VALUE : flachWeit(p.position());
            if (fern > VORAUS)
            {
                // Zurueckgeblieben: Sie wartet und ruft
                getNavigation().stop();
                if (++wartet % 80 == 0)
                {
                    playAmbientSound();
                }
                if (p != null)
                {
                    getLookControl().setLookAt(p, 30f, 30f);
                }
                if (wartet > WARTET)
                {
                    ziel = null;
                }
                return;
            }
            wartet = 0;
            final Vec3 dort = Vec3.atCenterOf(ziel);
            if (flachWeit(dort) < NAH || flachWeit(start) > WEIT || festgefahren > 12)
            {
                zeigt = ZEIGT;
                getNavigation().stop();
                return;
            }
            if (--neuerWeg <= 0 || getNavigation().isDone())
            {
                neuerWeg = 30;
                festgefahren = position().distanceToSqr(zuletzt) < 2 ? festgefahren + 1 : 0;
                zuletzt = position();
                final Vec3 q = naechsterPunkt(dort);
                if (q != null)
                {
                    getNavigation().moveTo(q.x, q.y, q.z, 1.1);
                }
            }
        }

        /** Ein Stueck naeher heran, um Hindernisse herum notfalls erst zur Seite. */
        private Vec3 naechsterPunkt(final Vec3 dort)
        {
            final Vec3 hin = new Vec3(dort.x, getY(), dort.z);
            final Vec3 p = festgefahren > 2 ? null : AirRandomPos.getPosTowards(Pechkraehe.this, 12, 6, 1, hin, Mth.PI / 5);
            final Vec3 richtung = hin.subtract(position());
            return p != null ? p : HoverRandomPos.getPos(Pechkraehe.this, 10, 7, richtung.x, richtung.z, festgefahren > 2 ? Mth.PI : Mth.PI / 2, 4, 1);
        }

        private double flachWeit(final Vec3 p)
        {
            return p.subtract(position()).horizontalDistance();
        }

        private void zeigen()
        {
            zeigt--;
            entityData.set(ZEIGEND, onGround());
            final float dreh = (float) (Mth.atan2(ziel.getZ() + 0.5 - getZ(), ziel.getX() + 0.5 - getX()) * Mth.RAD_TO_DEG) - 90;
            setYRot(dreh);
            yBodyRot = dreh;
            yHeadRot = dreh;
            if (zeigt % 60 == 0)
            {
                playAmbientSound();
            }
            if (zeigt <= 0)
            {
                ziel = null;
            }
        }

        @Override
        public void stop()
        {
            // Wer sie unterwegs schlaegt, hat seinen Fuehrer verloren
            ziel = null;
            gast = null;
            entityData.set(ZEIGEND, false);
            getNavigation().stop();
        }
    }
}
