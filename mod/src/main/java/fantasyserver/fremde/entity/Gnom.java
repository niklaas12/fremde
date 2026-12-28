package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.kryptid.Feenvolk;
import fantasyserver.fremde.kryptid.SpurBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Gnom (Wichtel, 2026-12-22). Kommt nachts an die Felder bewohnter Orte (Spawn: {@link Feenvolk}). Unbeobachtet erntet er reife
 * Feldfruechte, saet nach und traegt die Ernte in die naechste Truhe oder das naechste Fass, ohne Truhe mit Platz erntet er nicht. Schaut ihn jemand an, erstarrt er wie
 * ein Gartenzwerg aus Stein. Schlaegt ihn ein Spieler, verschwinden alle Gnome der Gegend fuer einige Spieltage. Bei Tag geht er,
 * sobald niemand hinsieht. Alle Zahlen sind Startwerte (10-kryptiden.md, Abschnitt Feenvolk).
 */
public class Gnom extends KryptidWesen implements Ereigniswesen
{
    public static final int ERNTE_WEITE = 12;
    public static final int TRUHE_WEITE = 32;
    public static final int TRUHE_HOEHE = 8;
    public static final int ERNTE_PAUSE = 60;
    /** So lange wartet er, wenn keine Truhe die Ernte aufnimmt. */
    public static final int TRUHE_PAUSE = 200;
    /** So viele Ticks ohne Blick, bis er sich wieder bewegt. */
    public static final int STARRE_NACH = 40;
    /** So oft setzt er neu an, bevor er ein Feld aufgibt, das er nicht erreicht (Zaun, Mauer, Graben). */
    public static final int VERSUCHE = 3;
    private static final EntityDataAccessor<Boolean> ERSTARRT = SynchedEntityData.defineId(Gnom.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation STARRE = RawAnimation.begin().thenLoop("misc.starre");
    private static final RawAnimation ERNTEN = RawAnimation.begin().thenPlay("misc.ernten");
    /** Felder, zu denen er keinen Weg fand. Erst wenn sonst keines reif ist, versucht er sie wieder. */
    private final Set<BlockPos> gemieden = new HashSet<>();
    private int ohneBlick;
    private boolean starr;
    private int erntePause;

    public Gnom(final EntityType<? extends Gnom> type, final Level level)
    {
        super(type, level);
        xpReward = 2;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(ERSTARRT, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new Helfen());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public int spurForm()
    {
        return SpurBlock.KLEIN;
    }

    /** Er flieht nicht, er erstarrt. */
    @Override
    public boolean scheuJetzt()
    {
        return false;
    }

    public boolean erstarrt()
    {
        return entityData.get(ERSTARRT);
    }

    public void setzeErstarrt(final boolean wert)
    {
        entityData.set(ERSTARRT, wert);
        if (wert)
        {
            getNavigation().stop();
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
            stopTriggeredAnim("ausloeser", "ernten");
        }
        ohneBlick = 0;
    }

    /** Stein denkt nicht und geht nicht: Die Ziele ruhen, bis niemand mehr hinsieht. */
    @Override
    protected boolean isImmobile()
    {
        return erstarrt() || super.isImmobile();
    }

    /** Auch Leib und Kopf stehen still, beim Server wie beim Spieler. Sonst drehte er sich als Stein noch in seine Laufrichtung. */
    @Override
    public void tick()
    {
        final float leib = yBodyRot;
        final float kopf = yHeadRot;
        final float gier = getYRot();
        final float nick = getXRot();
        super.tick();
        if (!erstarrt() || !starr)
        {
            starr = erstarrt();
            return;
        }
        setYRot(gier);
        yRotO = gier;
        setXRot(nick);
        xRotO = nick;
        yBodyRot = leib;
        yBodyRotO = leib;
        yHeadRot = kopf;
        yHeadRotO = kopf;
    }

    /** Ein Gartenzwerg gibt keinen Laut. */
    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound()
    {
        return erstarrt() ? null : super.getAmbientSound();
    }

    @Override
    public boolean isPushable()
    {
        return !erstarrt() && super.isPushable();
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel))
        {
            return;
        }
        if (erstarrt())
        {
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        }
        // Wer eben noch lief, erstarrt im selben Augenblick, in dem ihn ein Blick trifft
        final boolean blick = angeschautVon() != null;
        if (blick)
        {
            ohneBlick = 0;
            if (!erstarrt())
            {
                setzeErstarrt(true);
            }
        }
        else if (erstarrt() && ++ohneBlick >= STARRE_NACH)
        {
            setzeErstarrt(false);
        }
        // Bei Tag geht er heim, sobald niemand hinsieht. Das Zuhause am Feld macht ihn dauerhaft (setzeZuhause), das zaehlt hier nicht
        if (tickCount % 100 == 0 && level().isDay() && !blick && (zuhause() != null || !isPersistenceRequired()) && !hasCustomName()
                && !Bestiarium.kuenstlich(this))
        {
            discard();
        }
    }

    /** Er veraendert Felder: nur mit der Spielregel mobGriefing, wie die Bauern im Dorf. */
    public boolean darfErnten()
    {
        return net.neoforged.neoforge.event.EventHooks.canEntityGrief(level(), this);
    }

    /** Um diesen Ort arbeitet er: sein Zuhause am Feld, sonst wo er steht. */
    private BlockPos mitte()
    {
        return zuhause() != null ? zuhause() : blockPosition();
    }

    /** Das naechste reife Feld um sein Zuhause (oder um ihn), zu dem er nicht schon vergeblich ging, sonst null. */
    public BlockPos sucheFeld()
    {
        final BlockPos mitte = mitte();
        BlockPos best = null;
        double abstand = Double.MAX_VALUE;
        for (final BlockPos p : BlockPos.betweenClosed(mitte.offset(-ERNTE_WEITE, -2, -ERNTE_WEITE), mitte.offset(ERNTE_WEITE, 2, ERNTE_WEITE)))
        {
            final BlockState s = level().getBlockState(p);
            if (s.getBlock() instanceof CropBlock c && c.isMaxAge(s) && p.distSqr(blockPosition()) < abstand && !gemieden.contains(p))
            {
                abstand = p.distSqr(blockPosition());
                best = p.immutable();
            }
        }
        if (best == null)
        {
            gemieden.clear();
        }
        return best;
    }

    /**
     * Erntet ein reifes Feld, saet mit einem Samen aus der Ernte neu und legt den Rest in die naechsten Truhen oder Faesser.
     * Ohne Truhe mit Platz fuer die Ernte bleibt das Feld stehen.
     *
     * @return ob geerntet wurde
     */
    public boolean ernte(final ServerLevel level, final BlockPos pos)
    {
        final BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof CropBlock c) || !c.isMaxAge(s) || !darfErnten())
        {
            return false;
        }
        final List<ItemStack> ernte = ertrag(level, pos, s, c);
        final List<Container> truhen = truhen(level, mitte());
        if (!passt(truhen, ernte))
        {
            return false;
        }
        level.setBlock(pos, c.getStateForAge(0), 3);
        for (ItemStack e : ernte)
        {
            for (final Container truhe : truhen)
            {
                if (e.isEmpty())
                {
                    break;
                }
                e = HopperBlockEntity.addItem(null, truhe, e, null);
            }
            if (!e.isEmpty())
            {
                Block.popResource(level, pos, e);
            }
        }
        triggerAnim("ausloeser", "ernten");
        return true;
    }

    /** Was das Feld abwirft, ohne den einen Samen zum Nachsaeen. */
    private static List<ItemStack> ertrag(final ServerLevel level, final BlockPos pos, final BlockState s, final CropBlock c)
    {
        final List<ItemStack> ernte = Block.getDrops(s, level, pos, null);
        final ItemStack saat = c.getCloneItemStack(level, pos, s);
        for (final ItemStack e : ernte)
        {
            if (ItemStack.isSameItem(e, saat))
            {
                e.shrink(1);
                break;
            }
        }
        return ernte;
    }

    /** Gibt es ueberhaupt eine Truhe, und ist fuer jedes Stueck der Ernte noch Platz? */
    private static boolean passt(final List<Container> truhen, final List<ItemStack> ernte)
    {
        return !truhen.isEmpty() && ernte.stream().allMatch(e -> e.isEmpty() || platz(truhen, e) >= e.getCount());
    }

    private static int platz(final List<Container> truhen, final ItemStack e)
    {
        int platz = 0;
        for (final Container t : truhen)
        {
            for (int i = 0; i < t.getContainerSize() && platz < e.getCount(); i++)
            {
                final ItemStack da = t.getItem(i);
                if (t.canPlaceItem(i, e) && (da.isEmpty() || ItemStack.isSameItemSameComponents(da, e)))
                {
                    platz += Math.max(0, t.getMaxStackSize(e) - da.getCount());
                }
            }
        }
        return platz;
    }

    /** Lohnt der Weg? Nur wenn eine Truhe in der Naehe die Ernte dieses Feldes aufnimmt. */
    public boolean kannAbliefern(final ServerLevel level, final BlockPos pos)
    {
        final BlockState s = level.getBlockState(pos);
        return s.getBlock() instanceof CropBlock c && passt(truhen(level, mitte()), ertrag(level, pos, s, c));
    }

    /**
     * Alle Truhen (auch doppelte) und Faesser um diesen Ort, die naechsten zuerst. Nur in geladenen Chunks. Behaelter mit noch nicht
     * ausgewuerfelter Beute bleiben aussen vor, sonst oeffnete er fremde Schatztruhen.
     */
    public static List<Container> truhen(final ServerLevel level, final BlockPos um)
    {
        final List<BlockPos> orte = new ArrayList<>();
        for (int cx = um.getX() - TRUHE_WEITE >> 4; cx <= um.getX() + TRUHE_WEITE >> 4; cx++)
        {
            for (int cz = um.getZ() - TRUHE_WEITE >> 4; cz <= um.getZ() + TRUHE_WEITE >> 4; cz++)
            {
                final LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null)
                {
                    continue;
                }
                for (final BlockEntity be : chunk.getBlockEntities().values())
                {
                    final BlockPos p = be.getBlockPos();
                    if ((be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity)
                            && ((RandomizableContainerBlockEntity) be).getLootTable() == null
                            && Math.abs(p.getX() - um.getX()) <= TRUHE_WEITE && Math.abs(p.getZ() - um.getZ()) <= TRUHE_WEITE
                            && Math.abs(p.getY() - um.getY()) <= TRUHE_HOEHE)
                    {
                        orte.add(p);
                    }
                }
            }
        }
        orte.sort(Comparator.comparingDouble(p -> p.distSqr(um)));
        return orte.stream().map(p -> HopperBlockEntity.getContainerAt(level, p)).filter(Objects::nonNull).toList();
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean ok = super.hurt(quelle, menge);
        if (ok && level() instanceof ServerLevel sl && quelle.getEntity() instanceof Player)
        {
            Feenvolk.vertreibe(sl, blockPosition());
        }
        return ok;
    }

    /** Nachts, unbeobachtet: zum naechsten reifen Feld gehen und ernten. */
    private class Helfen extends Goal
    {
        private BlockPos feld;
        private int versuche;
        private int warten;

        Helfen()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            if (erstarrt() || level().isDay() || --erntePause > 0 || !darfErnten())
            {
                return false;
            }
            erntePause = 20;
            feld = sucheFeld();
            if (feld != null && !kannAbliefern((ServerLevel) level(), feld))
            {
                feld = null;
                erntePause = reducedTickDelay(TRUHE_PAUSE);
            }
            return feld != null;
        }

        @Override
        public boolean canContinueToUse()
        {
            return feld != null && !erstarrt() && level().getBlockState(feld).getBlock() instanceof CropBlock;
        }

        @Override
        public void start()
        {
            versuche = 0;
            warten = 0;
            getNavigation().moveTo(feld.getX() + 0.5, feld.getY(), feld.getZ() + 0.5, 0.8);
        }

        @Override
        public void tick()
        {
            getLookControl().setLookAt(feld.getX() + 0.5, feld.getY(), feld.getZ() + 0.5);
            if (distanceToSqr(feld.getX() + 0.5, feld.getY(), feld.getZ() + 0.5) < 2.5)
            {
                ernte((ServerLevel) level(), feld);
                feld = null;
                // canUse laeuft nur jeden zweiten Tick
                erntePause = reducedTickDelay(ERNTE_PAUSE);
            }
            else if (getNavigation().isDone() && --warten <= 0)
            {
                warten = 5;
                if (++versuche > VERSUCHE)
                {
                    gemieden.add(feld);
                    feld = null;
                    return;
                }
                getNavigation().moveTo(feld.getX() + 0.5, feld.getY(), feld.getZ() + 0.5, 0.8);
            }
        }

        @Override
        public void stop()
        {
            feld = null;
            getNavigation().stop();
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (erstarrt())
            {
                return state.setAndContinue(STARRE);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
        controllers.add(Animationen.ausloeser(this, "ernten", ERNTEN));
    }
}
