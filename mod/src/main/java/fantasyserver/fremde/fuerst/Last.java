package fantasyserver.fremde.fuerst;

import fantasyserver.fremde.inhalt.FremdeEffekte;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import org.joml.Vector3f;

import java.util.function.Supplier;

/** Die fuenf Lasten des Suendenbocks (docs/fremde/16-welle10b-nether.md, Abschnitt 5). Was sie einem Spieler nehmen, steht in {@link Lasten}. */
public enum Last
{
    ZORN(0xe0451f, () -> FremdeEffekte.LAST_ZORN),
    GIER(0xf0b83c, () -> FremdeEffekte.LAST_GIER),
    TRAEGHEIT(0x6ab4e8, () -> FremdeEffekte.LAST_TRAEGHEIT),
    NEID(0x58d070, () -> FremdeEffekte.LAST_NEID),
    HOCHMUT(0xd8d0dc, () -> FremdeEffekte.LAST_HOCHMUT);

    private final Supplier<Holder<MobEffect>> effekt;
    private final DustParticleOptions staub;

    Last(final int farbe, final Supplier<Holder<MobEffect>> effekt)
    {
        this.effekt = effekt;
        staub = new DustParticleOptions(new Vector3f((farbe >> 16 & 255) / 255f, (farbe >> 8 & 255) / 255f, (farbe & 255) / 255f), 1.3f);
    }

    public Holder<MobEffect> effekt()
    {
        return effekt.get();
    }

    public DustParticleOptions staub()
    {
        return staub;
    }

    /** Name in Animationen und Knochen. */
    public String schluessel()
    {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public Component anzeige()
    {
        return Component.translatable("last.fremde." + schluessel()).withColor(staub.getColor().x() > 0 ? net.minecraft.util.FastColor.ARGB32.colorFromFloat(1,
                staub.getColor().x(), staub.getColor().y(), staub.getColor().z()) & 0xffffff : 0xffffff);
    }

    public int bit()
    {
        return 1 << ordinal();
    }
}
