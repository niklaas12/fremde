package fantasyserver.fremde.kompat;

import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.Wandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import snownee.jade.api.Accessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Jade verraet keine getarnten Wesen (docs/fremde/11-kompatibilitaet.md, Abschnitt 5): Der Wandler erscheint als das Tier, das er
 * vorgibt, alle anderen Getarnten gar nicht. Jade findet und laedt die Klasse selbst.
 */
@WailaPlugin
public class JadeAnbindung implements IWailaPlugin
{
    private final Map<Wandler, Entity> attrappen = new WeakHashMap<>();

    @Override
    public void registerClient(final IWailaClientRegistration anmeldung)
    {
        anmeldung.addRayTraceCallback((treffer, ziel, original) -> {
            if (!(ziel instanceof EntityAccessor e) || !(e.getEntity() instanceof FremdWesen wesen) || !wesen.getarnt())
            {
                return ziel;
            }
            final Entity tier = wesen instanceof Wandler w ? attrappe(w) : null;
            final Accessor<?> falsch = tier == null ? null : anmeldung.entityAccessor().from(e).entity(tier).serverData(new CompoundTag()).build();
            return falsch;
        });
    }

    /** Ein Tier der vorgegebenen Art mit Ort und Kennung des Wandlers, nur fuer die Anzeige. */
    private Entity attrappe(final Wandler w)
    {
        final EntityType<?> typ = w.tarnTyp();
        if (typ == null)
        {
            return null;
        }
        Entity a = attrappen.get(w);
        if (a == null || a.getType() != typ)
        {
            a = typ.create(w.level());
            if (a == null)
            {
                return null;
            }
            // Dieselbe Kennung: Fragt Jade den Server, darf nicht irgendein anderes Wesen antworten
            a.setId(w.getId());
            attrappen.put(w, a);
        }
        a.setPos(w.position());
        return a;
    }
}
