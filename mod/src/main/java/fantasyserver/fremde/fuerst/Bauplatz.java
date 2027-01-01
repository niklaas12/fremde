package fantasyserver.fremde.fuerst;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Eine unfertige Stadt in der Welt: wo ihr Grundstein liegt und wie sie gedreht ist. Alle Stellen sind im Entwurf angegeben, den
 * {@code werkzeuge/bauplatz.py} baut (x 0 bis 46, z 0 am Eingang bis 56 am Podest, Ebenen auf y = 0, 7 und 13). Beides zusammen aendern.
 */
public record Bauplatz(BlockPos stein, Rotation drehung)
{
    /** Ecke des Entwurfs in der Vorlage. */
    public static final BlockPos VERSATZ = new BlockPos(1, 12, 7);
    public static final BlockPos STEIN = new BlockPos(23, 7, 8);
    public static final BlockPos GROESSE = new BlockPos(47, 32, 57);
    /** Hier wartet er, und von hier aus baut er. */
    public static final Vec3 PLATZ = new Vec3(23.5, 10, 51.5);
    /** Erste Platte des Feldes. Es ist {@link #PARZELLEN} Parzellen breit und tief, jede {@link #PARZELLE} Platten gross. */
    public static final BlockPos FELD = new BlockPos(6, 6, 12);
    public static final int PARZELLE = 5;
    public static final int PARZELLEN = 7;
    /** Auf diesen Hoehen steht man auf dem Feld und auf dem Geruest. */
    public static final int BODEN = 7;
    public static final int GERUEST = 13;
    public static final int EINGANG_X = 23;
    /** Aeusserstes Feld des Vorplatzes. */
    public static final int VORPLATZ_Z = -7;

    /** Der Grundstein schaut in der Vorlage zum Eingang, nach Norden. */
    public static Bauplatz von(final BlockPos stein, final Direction blick)
    {
        return new Bauplatz(stein.immutable(), switch (blick)
        {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        });
    }

    public BlockPos feld(final BlockPos entwurf)
    {
        return stein.offset(entwurf.subtract(STEIN).rotate(drehung));
    }

    public Vec3 punkt(final Vec3 entwurf)
    {
        final double x = entwurf.x - STEIN.getX() - 0.5;
        final double z = entwurf.z - STEIN.getZ() - 0.5;
        final Vec3 v = switch (drehung)
        {
            case CLOCKWISE_90 -> new Vec3(-z, 0, x);
            case CLOCKWISE_180 -> new Vec3(-x, 0, -z);
            case COUNTERCLOCKWISE_90 -> new Vec3(z, 0, -x);
            default -> new Vec3(x, 0, z);
        };
        return new Vec3(stein.getX() + 0.5 + v.x, stein.getY() + entwurf.y - STEIN.getY(), stein.getZ() + 0.5 + v.z);
    }

    /** Hoehe im Entwurf. */
    public double hoehe(final double y)
    {
        return y - stein.getY() + STEIN.getY();
    }

    /** Alles, was zum Kampf gehoert. Nach oben weit offen: Im End darf man fliegen. */
    public AABB raum()
    {
        return new AABB(punkt(new Vec3(0, -1, 0)), punkt(new Vec3(GROESSE.getX(), GROESSE.getY() + 12, GROESSE.getZ())));
    }

    /** Blickrichtung zum Eingang. */
    public Direction blick()
    {
        return drehung.rotate(Direction.NORTH);
    }
}
