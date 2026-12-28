package fantasyserver.fremde.drache;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * Stufe eines echten Drachen (docs/fremde/13-echte-drachen.md, Abschnitt 3). Massstab ist der Durchschnitt der Fremdfuersten: 290 Leben,
 * 11,5 Schaden. Jede Stufe kann alles, was die vorige kann, und etwas dazu.
 */
public enum Drachenstufe implements StringRepresentable
{
    /** Streift umher, kurzer Odem, kein Flug, flieht schwer verletzt. */
    JUNG(220, 9, 0.7, 100),
    /** Hort, voller Odem, Flug und Sturzangriff. */
    ERWACHSEN(300, 12, 1.2, 200),
    /** Dazu das Elementarfeld. */
    ALT(450, 15, 1.5, 350),
    /** Dazu der Drachenruf. */
    URALT(675, 19, 1.85, 600),
    /** An einem Heiligtum. Greift nicht von selbst an, und seine Wunden schliessen sich, solange ein Siegelstein steht. */
    HEILIG(975, 24, 2.2, 1000),
    /** Nur durch das Ritual am Drachenaltar, eigener Kampf in fuenf Phasen ({@link Urkampf}). Leben und Schaden: 90 % der Bosse aus Kataklysmen. */
    ERSTGEBOREN(2230, 35, 3.0, 5000);

    public static final Codec<Drachenstufe> CODEC = StringRepresentable.fromEnum(Drachenstufe::values);

    public final double leben;
    public final double schaden;
    public final double groesse;
    public final int erfahrung;

    Drachenstufe(final double leben, final double schaden, final double groesse, final int erfahrung)
    {
        this.leben = leben;
        this.schaden = schaden;
        this.groesse = groesse;
        this.erfahrung = erfahrung;
    }

    public boolean ab(final Drachenstufe andere)
    {
        return ordinal() >= andere.ordinal();
    }

    @Override
    public String getSerializedName()
    {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Unbekanntes gilt als erwachsen. */
    public static Drachenstufe von(final String name)
    {
        for (final Drachenstufe s : values())
        {
            if (s.getSerializedName().equals(name))
            {
                return s;
            }
        }
        return ERWACHSEN;
    }
}
