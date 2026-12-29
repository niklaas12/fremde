package fantasyserver.fremde.drache;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.fremde.Fremde;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.joml.Vector3f;

/**
 * Der Odem der Drachen, wie man ihn sieht (docs/fremde/13-echte-drachen.md, Abschnitt 21). Der Server gibt nur Richtung und Weite bekannt, das
 * Bild macht jeder Client selbst: Schwaden, die aus dem Maul schiessen, sich aufblaehen, verfaerben, zerfallen und sich an Boden und Waenden
 * ausbreiten. Treffer berechnen {@code speien} beim wilden und beim eigenen Drachen.
 */
public final class Odem
{
    public static final DeferredRegister<ParticleType<?>> TEILCHEN = DeferredRegister.create(Registries.PARTICLE_TYPE, Fremde.MOD_ID);
    /** Zuengelnd: Feuer und Dunkelheit. */
    public static final DeferredHolder<ParticleType<?>, Art> FLAMME = TEILCHEN.register("odem_flamme", Art::new);
    /** Rund und dicht: Staub, Gischt und Wind. */
    public static final DeferredHolder<ParticleType<?>, Art> WOLKE = TEILCHEN.register("odem_wolke", Art::new);
    /** Strahlend: Licht. */
    public static final DeferredHolder<ParticleType<?>, Art> GLANZ = TEILCHEN.register("odem_glanz", Art::new);

    /** So viele Ticks lebt ein Schwaden im Mittel. */
    public static final int LEBEN = 15;
    /** So viel seines Schwungs behaelt er je Tick. */
    public static final float BREMSE = 0.92f;
    private static final double WEG = (1 - Math.pow(BREMSE, LEBEN)) / (1 - BREMSE);

    private Odem()
    {
    }

    public static final class Art extends ParticleType<Schwaden>
    {
        Art()
        {
            super(true);
        }

        @Override
        public MapCodec<Schwaden> codec()
        {
            return RecordCodecBuilder.mapCodec(i -> i.group(Drachenelement.CODEC.fieldOf("element").forGetter(Schwaden::element),
                    Codec.FLOAT.fieldOf("groesse").forGetter(Schwaden::groesse)).apply(i, Schwaden::new));
        }

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, Schwaden> streamCodec()
        {
            return STROM;
        }
    }

    private static final StreamCodec<ByteBuf, Schwaden> STROM = StreamCodec.composite(ByteBufCodecs.VAR_INT.map(i -> Drachenelement.values()[Math.floorMod(i, Drachenelement.values().length)],
            Drachenelement::ordinal), Schwaden::element, ByteBufCodecs.FLOAT, Schwaden::groesse, Schwaden::new);

    /** @param groesse halbe Kantenlaenge am Ende seines Lebens, in Bloecken */
    public record Schwaden(Drachenelement element, float groesse) implements ParticleOptions
    {
        @Override
        public ParticleType<?> getType()
        {
            return switch (element)
            {
                case FEUER, DUNKELHEIT -> FLAMME.get();
                case ERDE, WASSER, LUFT -> WOLKE.get();
                case LICHT -> GLANZ.get();
            };
        }
    }

    public static void register(final IEventBus modBus)
    {
        TEILCHEN.register(modBus);
    }

    /**
     * Ein Tick des Bildes, nur auf dem Client.
     *
     * @param von   das Maul
     * @param strom Richtung, so lang wie die Weite des Odems. Null: Er speit nicht
     * @param enge  wie bei den Treffern: 1 waere eine Linie, 0 ein Halbkreis
     */
    public static void zeige(final Level level, final RandomSource zufall, final Vec3 von, final Vector3f strom, final Drachenelement element, final double enge)
    {
        final double weite = strom.length();
        if (weite < 0.5)
        {
            return;
        }
        final Vec3 richtung = new Vec3(strom).scale(1 / weite);
        final Vec3 quer = Math.abs(richtung.y) > 0.95 ? new Vec3(1, 0, 0) : richtung.cross(new Vec3(0, 1, 0)).normalize();
        final Vec3 hoch = quer.cross(richtung);
        // Der Kegel, in dem er trifft, ist etwas weiter als der sichtbare Kern: Die Schwaden selbst sind breit
        final double breite = Math.tan(Math.acos(enge) * 0.6);
        final double tempo = weite / WEG;
        final float groesse = (float) (0.3 + weite * breite * 0.14);
        final int n = (int) Math.min(16, 6 + weite * 0.6);
        for (int i = 0; i < n; i++)
        {
            final double w = zufall.nextDouble() * Math.PI * 2;
            final double r = Math.sqrt(zufall.nextDouble()) * breite;
            final Vec3 schwung = richtung.add(quer.scale(Math.cos(w) * r)).add(hoch.scale(Math.sin(w) * r)).scale(tempo * (0.8 + zufall.nextDouble() * 0.35));
            // Zwischen zwei Ticks verteilt, sonst kommt er in Stoessen
            final Vec3 p = von.add(schwung.scale(zufall.nextDouble()));
            level.addAlwaysVisibleParticle(new Schwaden(element, groesse * (0.8f + zufall.nextFloat() * 0.5f)), true, p.x, p.y, p.z, schwung.x, schwung.y, schwung.z);
        }
        final ParticleOptions funke = switch (element)
        {
            case FEUER -> zufall.nextInt(3) == 0 ? ParticleTypes.LAVA : ParticleTypes.SMALL_FLAME;
            case ERDE -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
            case WASSER -> ParticleTypes.SPLASH;
            case LUFT -> null;
            case LICHT -> ParticleTypes.END_ROD;
            case DUNKELHEIT -> ParticleTypes.SMOKE;
        };
        if (funke != null)
        {
            final Vec3 p = von.add(richtung.scale(zufall.nextDouble() * weite * 0.7)).add(zufall.nextGaussian() * 0.4, zufall.nextGaussian() * 0.3, zufall.nextGaussian() * 0.4);
            level.addParticle(funke, p.x, p.y, p.z, richtung.x * 0.2, richtung.y * 0.2, richtung.z * 0.2);
        }
    }
}
