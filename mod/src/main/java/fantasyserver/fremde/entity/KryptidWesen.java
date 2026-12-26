package fantasyserver.fremde.entity;

import fantasyserver.fremde.kryptid.Kryptiden;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Grundlage der Kryptiden (docs/fremde/10-kryptiden.md, Abschnitt 2). Startwerte:
 * <ul>
 *     <li>Scheu: Schaut ein Spieler das Wesen aus weniger als {@link #SCHEU_WEITE} Bloecken an (nicht durchs Fernrohr), flieht es
 *     {@link #FLUCHT_TICKS} Ticks lang.</li>
 *     <li>Verschwinden: Nach einer Flucht verschwindet es, sobald {@link #VERSCHWINDEN_TICKS} Ticks lang kein Spieler im Umkreis von
 *     {@link #SICHT_WEITE} Bloecken ist und es auch von weiter weg keiner ansieht ({@link #beobachtet}). Nicht, wenn es ein Zuhause hat, zahm ist oder Totenwache haelt.</li>
 *     <li>Spuren: alle {@link #SPUR_TICKS} Ticks im Laufen ein Abdruck ({@link Kryptiden#spur}).</li>
 * </ul>
 * Passive Unterarten ersetzen {@link #registerGoals()} mit {@link #ziele()}.
 */
public abstract class KryptidWesen extends NeutralesWesen implements Kryptid
{
    public static final double SCHEU_WEITE = 16.0;
    public static final double SCHEU_BLICK = 0.9;
    public static final int FLUCHT_TICKS = 100;
    public static final double SICHT_WEITE = 24.0;
    /** Kosinus des Winkels, in dem ein ferner Spieler es noch im Bild hat (60 Grad zu jeder Seite). */
    public static final double BLICKFELD = 0.5;
    public static final int VERSCHWINDEN_TICKS = 200;
    public static final int SPUR_TICKS = 200;

    private Player fluchtVor;
    private int fluchtBis;
    private boolean gesehen;
    private int unbeobachtet;
    private boolean zahm;
    private BlockPos zuhause;
    private Vec3 letzteSpur;

    protected KryptidWesen(final EntityType<? extends KryptidWesen> type, final Level level)
    {
        super(type, level);
    }

    /** Ziele fuer friedliche Kryptiden: fliehen, umherstreifen, schauen. */
    protected void ziele(final double fluchtTempo)
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, fluchtTempo));
        goalSelector.addGoal(2, new Flucht(this, fluchtTempo));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** Ob das Wesen gerade scheu ist. Unterarten schalten das ab (Totenwache, Kreuzstumpf, Laterne). */
    public boolean scheuJetzt()
    {
        return !zahm && getTarget() == null;
    }

    public boolean zahm()
    {
        return zahm;
    }

    /** Freigelassen oder gezaehmt: nicht mehr scheu, verschwindet nicht, zaehlt nicht als wild. */
    public void setzeZahm(final boolean wert)
    {
        zahm = wert;
        if (wert)
        {
            setPersistenceRequired();
        }
    }

    @Override
    public boolean wild()
    {
        return !zahm;
    }

    public BlockPos zuhause()
    {
        return zuhause;
    }

    /** Zuhause (Erdstall): verschwindet nicht und bleibt in der Naehe. */
    public void setzeZuhause(final BlockPos pos)
    {
        zuhause = pos;
        if (pos != null)
        {
            setPersistenceRequired();
            restrictTo(pos, 12);
        }
    }

    public boolean flieht()
    {
        return fluchtVor != null && tickCount < fluchtBis;
    }

    public Player fluchtVor()
    {
        return fluchtVor;
    }

    public boolean gesehen()
    {
        return gesehen;
    }

    /** Fliehen vor diesem Spieler (oeffentlich fuer Tests). */
    public void fliehe(final Player vor)
    {
        fluchtVor = vor;
        fluchtBis = tickCount + FLUCHT_TICKS;
        gesehen = true;
        unbeobachtet = 0;
    }

    /** Ob der Blick dieses Spielers das Wesen scheucht. Unterarten nehmen Spieler aus (Holzweibel: wer schleicht). */
    protected boolean beachtet(final Player p)
    {
        return true;
    }

    /** Schaut ein Spieler das Wesen gerade an (Startwerte siehe Klasse)? */
    public Player angeschautVon()
    {
        for (final Player p : level().players())
        {
            if (p.isSpectator() || p.isScoping() || !beachtet(p) || p.distanceToSqr(this) > SCHEU_WEITE * SCHEU_WEITE)
            {
                continue;
            }
            final Vec3 zu = getEyePosition().subtract(p.getEyePosition()).normalize();
            if (p.getViewVector(1f).dot(zu) >= SCHEU_BLICK && p.hasLineOfSight(this))
            {
                return p;
            }
        }
        return null;
    }

    /**
     * Darf es noch nicht verschwinden? Solange ein Spieler nah ist (auch ohne freie Sicht), und solange einer aus der Ferne hinsieht, mit
     * blossem Auge oder durchs Fernrohr: Es loest sich nie vor jemandes Augen auf.
     */
    public boolean beobachtet()
    {
        for (final Player p : level().players())
        {
            if (p.isSpectator())
            {
                continue;
            }
            final double abstand = p.distanceToSqr(this);
            if (abstand <= SICHT_WEITE * SICHT_WEITE || abstand <= Kryptiden.FERNROHR_WEITE * Kryptiden.FERNROHR_WEITE
                    && p.getViewVector(1f).dot(getEyePosition().subtract(p.getEyePosition()).normalize()) >= BLICKFELD && p.hasLineOfSight(this))
            {
                return true;
            }
        }
        return false;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || tickCount % 10 != 0)
        {
            return;
        }
        if (scheuJetzt())
        {
            final Player p = angeschautVon();
            if (p != null)
            {
                fliehe(p);
            }
        }
        if (gesehen && !zahm && zuhause == null && !isPersistenceRequired())
        {
            unbeobachtet = beobachtet() ? 0 : unbeobachtet + 10;
            if (unbeobachtet >= VERSCHWINDEN_TICKS)
            {
                discard();
                return;
            }
        }
        if (spurForm() >= 0 && tickCount % SPUR_TICKS == 0 && onGround())
        {
            if (letzteSpur == null || letzteSpur.distanceToSqr(position()) >= 1.0)
            {
                Kryptiden.spur(sl, this);
            }
            letzteSpur = position();
        }
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Zahm", zahm);
        if (zuhause != null)
        {
            tag.put("Zuhause", NbtUtils.writeBlockPos(zuhause));
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        zahm = tag.getBoolean("Zahm");
        NbtUtils.readBlockPos(tag, "Zuhause").ifPresent(this::setzeZuhause);
    }

    /** Flucht vor dem Spieler, der das Wesen angeschaut hat. */
    public static class Flucht extends Goal
    {
        private final KryptidWesen wesen;
        private final double tempo;

        public Flucht(final KryptidWesen wesen, final double tempo)
        {
            this.wesen = wesen;
            this.tempo = tempo;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            return wesen.flieht() && wesen.scheuJetzt();
        }

        @Override
        public boolean canContinueToUse()
        {
            return canUse() && !wesen.getNavigation().isDone();
        }

        @Override
        public void start()
        {
            final Vec3 ziel = DefaultRandomPos.getPosAway(wesen, 16, 7, wesen.fluchtVor().position());
            if (ziel != null)
            {
                wesen.getNavigation().moveTo(ziel.x, ziel.y, ziel.z, tempo);
            }
        }
    }
}
