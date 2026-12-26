package fantasyserver.fremde.drache;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Field;

/** Haelt der Spieler die Sprungtaste? Vanilla fuehrt das auf beiden Seiten, gibt es aber nicht heraus. */
public final class Springen
{
    private static final Field FELD = ObfuscationReflectionHelper.findField(LivingEntity.class, "jumping");

    private Springen()
    {
    }

    public static boolean gedrueckt(final Player p)
    {
        try
        {
            return FELD.getBoolean(p);
        }
        catch (final IllegalAccessException e)
        {
            throw new IllegalStateException(e);
        }
    }
}
