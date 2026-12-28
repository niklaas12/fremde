package fantasyserver.fremde.flug;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Der Horst eines Greifvogels (docs/fremde/06-flugbann.md, Abschnitt 10): Windreisser und Sturmschwinge bleiben bei ihrem Nest und
 * verteidigen es. Fliegende greifen sie im Revier an, Fussgaenger erst dicht am Nest. Wer das Nest zerstoert oder einen der Voegel
 * angreift, wird {@link #ZORN_TICKS} Ticks lang auch darueber hinaus verfolgt.
 */
public final class Horst
{
    public static final int ZORN_TICKS = 600;
    /** So weit ueber die Reviergrenze hinaus setzt er einem Eindringling nach. */
    public static final double NACHSETZEN = 1.5;
    /** Im Zorn verfolgt er hoechstens so weit weg vom Nest. */
    public static final double ZORN_WEITE = 128;

    /** Ein Wesen mit Horst. */
    public interface Vogel
    {
        Horst horst();
    }

    private final Mob vogel;
    private final double revier;
    private final double nah;
    private BlockPos nest;
    private UUID zorn;
    private int zornTicks;

    /**
     * @param revier so nah duerfen Fliegende dem Nest kommen
     * @param nah    so nah duerfen Fussgaenger dem Nest kommen
     */
    public Horst(final Mob vogel, final double revier, final double nah)
    {
        this.vogel = vogel;
        this.revier = revier;
        this.nah = nah;
    }

    public BlockPos nest()
    {
        return nest;
    }

    public void setze(final BlockPos pos)
    {
        nest = pos;
    }

    public double revier()
    {
        return revier;
    }

    /** Jeden Tick auf dem Server. Ist das Nest weg, ist er ein Vogel ohne Horst und zieht bald ab. */
    public void tick()
    {
        if (zornTicks > 0 && --zornTicks == 0)
        {
            zorn = null;
        }
        if (nest != null && vogel.tickCount % 20 == 0 && vogel.level().isLoaded(nest) && !vogel.level().getBlockState(nest).is(FremdeItems.GREIFENHORST.get()))
        {
            nest = null;
        }
    }

    public void zuernen(final Player p)
    {
        if (p.isCreative() || p.isSpectator())
        {
            return;
        }
        zorn = p.getUUID();
        zornTicks = ZORN_TICKS;
        if (jagt(p))
        {
            vogel.setTarget(p);
        }
    }

    public boolean zornig(final Player p)
    {
        return p.getUUID().equals(zorn);
    }

    /** Darf der Vogel diesen Spieler angreifen? Ohne Nest und ohne Zorn jagt er wie jeder Himmelsjaeger nur Fliegende. */
    public boolean jagt(final Player p)
    {
        if (zornig(p) && greifbar(p) && (nest == null || p.position().distanceTo(Vec3.atCenterOf(nest)) <= ZORN_WEITE))
        {
            return true;
        }
        if (nest == null)
        {
            return Flugbann.beute(p);
        }
        final double dx = p.getX() - (nest.getX() + 0.5);
        final double dz = p.getZ() - (nest.getZ() + 0.5);
        final double weit = Math.sqrt(dx * dx + dz * dz);
        final double hoch = Math.abs(p.getY() - nest.getY());
        final double mal = vogel.getTarget() == p ? NACHSETZEN : 1;
        if (Flugbann.fliegt(p))
        {
            return weit <= revier * mal && hoch <= revier * mal && Flugbann.beute(p);
        }
        return weit <= nah * mal && hoch <= nah * mal && greifbar(p);
    }

    /** Im Ueberlebensmodus, im Freien, nicht auf Friedlich, ohne Himmelssegen und nie im Heimatland oder an einem bewohnten Ort. */
    private static boolean greifbar(final Player p)
    {
        return p.isAlive() && !p.isCreative() && !p.isSpectator() && p.level() instanceof ServerLevel level && level.getDifficulty() != Difficulty.PEACEFUL
                && !Flugbann.gesegnet(p) && !Flugbann.gefuerchtet(p) && Flugbann.imFreien(p)
                && !Flugbann.frei(Ringe.ring(Ringe.ringWert(level, p.blockPosition())), Zivilisation.grad(level, p.blockPosition()));
    }

    public void speichern(final CompoundTag tag)
    {
        if (nest != null)
        {
            tag.putLong("Greifenhorst", nest.asLong());
        }
    }

    public void laden(final CompoundTag tag)
    {
        nest = tag.contains("Greifenhorst") ? BlockPos.of(tag.getLong("Greifenhorst")) : null;
    }
}
