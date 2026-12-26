package fantasyserver.fremde.kompat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;

/**
 * Die Getraenke fuer Let's Do Brauerei (docs/fremde/11-kompatibilitaet.md, Abschnitt 1). Rezepte und Bilder schreibt
 * werkzeuge/kompat.py. Diese Liste kennt die Brauerei nicht, sie laesst sich also auch ohne sie pruefen.
 * <p>
 * Die Dauer ist der Grundwert der Brauerei: ein Drittel ohne Stern, 1-, 3- und 5-fach mit einem bis drei Sternen, 7-fach gereift.
 * Namen mit {@code whiskey_} kommen in die Glasflasche, alle anderen in den Bierkrug. So entscheidet es die Brauerei.
 */
public enum Getraenk
{
    FREMDHONIGMET("beer_fremdhonigmet", "brewery:stoutheart", 600),
    GLIMMBRAEU("beer_glimmbraeu", "minecraft:night_vision", 600),
    WOLKENWEIZEN("beer_wolkenweizen", "minecraft:slow_falling", 600),
    BERNSTEINBRAEU("beer_bernsteinbraeu", "brewery:mining", 600),
    GLUTBRAND("whiskey_glutbrand", "fremde:kaelteschutz", 1200),
    FROSTKORN("whiskey_frostkorn", "fremde:hitzeschutz", 1200),
    THERIAKBITTER("whiskey_theriakbitter", "fremde:giftfest", 1200),
    MONDSCHEIN("whiskey_mondschein", "fremde:mondsegen", 1200),
    STERNHAGEL("whiskey_sternhagel", "fremde:himmelssegen", 1200),
    GELBER_ABSINTH("whiskey_gelber_absinth", "fremde:gelber_rausch", 1200);

    private final String name;
    private final ResourceLocation wirkung;
    private final int dauer;

    Getraenk(final String name, final String wirkung, final int dauer)
    {
        this.name = name;
        this.wirkung = ResourceLocation.parse(wirkung);
        this.dauer = dauer;
    }

    public String pfad()
    {
        return name;
    }

    public ResourceLocation wirkung()
    {
        return wirkung;
    }

    /** Die Wirkung selbst, oder null, wenn es sie nicht gibt (Wirkungen der Brauerei ohne die Brauerei). */
    public MobEffect effekt()
    {
        return BuiltInRegistries.MOB_EFFECT.get(wirkung);
    }

    public int dauer()
    {
        return dauer;
    }

    /** Macht zwei Stufen betrunken statt einer. */
    public boolean stark()
    {
        return this == STERNHAGEL;
    }

    /** Hat eine Besonderheit, die der Tooltip erklaert. */
    public boolean hinweis()
    {
        return this == STERNHAGEL || this == GELBER_ABSINTH;
    }
}
