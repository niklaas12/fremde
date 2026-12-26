package fantasyserver.fremde.drache;

import com.mojang.serialization.Codec;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Blocks;

/** Element eines echten Drachen (docs/fremde/13-echte-drachen.md, Abschnitt 4). */
public enum Drachenelement implements StringRepresentable
{
    FEUER, ERDE, WASSER, LUFT, LICHT, DUNKELHEIT;

    public static final Codec<Drachenelement> CODEC = StringRepresentable.fromEnum(Drachenelement::values);

    @Override
    public String getSerializedName()
    {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Partikel fuer Odem und Schluepfen. */
    public ParticleOptions teilchen()
    {
        return switch (this)
        {
            case FEUER -> ParticleTypes.FLAME;
            case ERDE -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
            case WASSER -> ParticleTypes.SPLASH;
            case LUFT -> ParticleTypes.CLOUD;
            case LICHT -> ParticleTypes.END_ROD;
            case DUNKELHEIT -> ParticleTypes.SQUID_INK;
        };
    }

    /** Kreis der Elemente: Wasser schlaegt Feuer, Feuer Luft, Luft Erde, Erde Wasser. Licht und Dunkelheit schlagen einander. */
    public boolean schlaegt(final Drachenelement anderes)
    {
        return anderes == switch (this)
        {
            case WASSER -> FEUER;
            case FEUER -> LUFT;
            case LUFT -> ERDE;
            case ERDE -> WASSER;
            case LICHT -> DUNKELHEIT;
            case DUNKELHEIT -> LICHT;
        };
    }

    /** Unbekanntes gilt als Feuer. */
    public static Drachenelement von(final String name)
    {
        for (final Drachenelement e : values())
        {
            if (e.getSerializedName().equals(name))
            {
                return e;
            }
        }
        return FEUER;
    }
}
