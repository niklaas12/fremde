package fantasyserver.fremde.fuerst;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Ein Suendenbruch in der Welt: wo seine Schale steht und wie er gedreht ist. Alle Stellen sind im Entwurf angegeben, den
 * {@code werkzeuge/bruch.py} baut (x 0 bis 40, z 0 am Eingang bis 48 beim Bock, Ebenen auf y = 0, 6 und 12). Beides zusammen aendern.
 */
public record Bruch(BlockPos schale, Rotation drehung)
{
    /** Ecke des Entwurfs in der Vorlage. */
    public static final BlockPos VERSATZ = new BlockPos(2, 3, 6);
    public static final BlockPos SCHALE = new BlockPos(20, 0, 34);
    public static final BlockPos GROESSE = new BlockPos(41, 23, 49);
    /** Hier liegt der Bock. */
    public static final Vec3 PLATZ = new Vec3(20.5, 0, 40.5);
    /** Von hier wirft er Glut. */
    public static final Vec3 KANZEL = new Vec3(36.5, 12, 27.5);
    /** Hoehe des Eingangs. */
    public static final int KANTE = 12;
    public static final int EINGANG_X = 20;
    /** Aeusserstes Feld des Vorplatzes. */
    public static final int VORPLATZ_Z = -6;
    /** So hoch versperrt eine Kette den Weg. */
    public static final int SPERRE_HOCH = 3;

    /** Reihe von Feldern quer ueber einen Weg, entlang der Achse. */
    public record Sperre(BlockPos von, int laenge, Direction.Axis achse)
    {
    }

    /** Am Fuss der fuenf Rampen und mitten auf den beiden Bruecken. */
    public static final List<Sperre> SPERREN = List.of(
            new Sperre(new BlockPos(35, 6, 15), 6, Direction.Axis.X),
            new Sperre(new BlockPos(35, 0, 28), 6, Direction.Axis.X),
            new Sperre(new BlockPos(0, 6, 37), 6, Direction.Axis.X),
            new Sperre(new BlockPos(16, 0, 43), 5, Direction.Axis.Z),
            new Sperre(new BlockPos(14, 0, 21), 4, Direction.Axis.Z),
            new Sperre(new BlockPos(20, 6, 17), 4, Direction.Axis.Z),
            new Sperre(new BlockPos(20, 12, 25), 4, Direction.Axis.Z));

    /** Die Schale schaut in der Vorlage zum Eingang, nach Norden. */
    public static Bruch von(final BlockPos schale, final Direction blick)
    {
        return new Bruch(schale.immutable(), switch (blick)
        {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        });
    }

    public BlockPos feld(final BlockPos entwurf)
    {
        return schale.offset(entwurf.subtract(SCHALE).rotate(drehung));
    }

    public Vec3 punkt(final Vec3 entwurf)
    {
        final double x = entwurf.x - SCHALE.getX() - 0.5;
        final double z = entwurf.z - SCHALE.getZ() - 0.5;
        final Vec3 v = switch (drehung)
        {
            case CLOCKWISE_90 -> new Vec3(-z, 0, x);
            case CLOCKWISE_180 -> new Vec3(-x, 0, -z);
            case COUNTERCLOCKWISE_90 -> new Vec3(z, 0, -x);
            default -> new Vec3(x, 0, z);
        };
        return new Vec3(schale.getX() + 0.5 + v.x, schale.getY() + entwurf.y - SCHALE.getY(), schale.getZ() + 0.5 + v.z);
    }

    /** Alles, was zum Kampf gehoert. */
    public AABB raum()
    {
        return new AABB(punkt(new Vec3(0, -1, 0)), punkt(new Vec3(GROESSE.getX(), GROESSE.getY(), GROESSE.getZ())));
    }

    /** Blickrichtung zum Eingang. */
    public Direction blick()
    {
        return drehung.rotate(Direction.NORTH);
    }

    public List<BlockPos> felder(final Sperre s)
    {
        final List<BlockPos> felder = new ArrayList<>();
        for (int i = 0; i < s.laenge(); i++)
        {
            for (int h = 0; h < SPERRE_HOCH; h++)
            {
                felder.add(feld(s.von().relative(s.achse(), i).above(h)));
            }
        }
        return felder;
    }

    public Direction.Axis achse(final Sperre s)
    {
        final boolean quer = drehung == Rotation.CLOCKWISE_90 || drehung == Rotation.COUNTERCLOCKWISE_90;
        return !quer ? s.achse() : s.achse() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
    }
}
