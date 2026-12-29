package fantasyserver.fremde.client;

import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.drache.Odem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Ein Schwaden des Drachenodems ({@link Odem}): blaeht sich auf, wechselt die Farbe, zerfaellt und fliesst an Boden und Waenden auseinander. */
public class OdemPartikel extends TextureSheetParticle
{
    private static final float ANFANG = 0.14f;

    private final SpriteSet bilder;
    private final int[] farben;
    private final boolean leuchtet;
    private final float ende;
    private final float dreht;

    OdemPartikel(final ClientLevel level, final Odem.Schwaden art, final SpriteSet bilder, final Vec3 p, final Vec3 schwung)
    {
        super(level, p.x, p.y, p.z);
        this.bilder = bilder;
        farben = farben(art.element());
        leuchtet = art.element() == Drachenelement.FEUER || art.element() == Drachenelement.LICHT || art.element() == Drachenelement.DUNKELHEIT;
        ende = art.groesse();
        setSize(0.2f, 0.2f);
        setPos(p.x, p.y, p.z);
        xo = x;
        yo = y;
        zo = z;
        xd = schwung.x;
        yd = schwung.y;
        zd = schwung.z;
        friction = Odem.BREMSE;
        // Hitze steigt, Steine und Wasser fallen
        gravity = switch (art.element())
        {
            case FEUER -> -0.12f;
            case ERDE, WASSER -> 0.3f;
            default -> 0f;
        };
        lifetime = Math.round(Odem.LEBEN * (0.75f + random.nextFloat() * 0.5f));
        roll = random.nextInt(4) * Mth.HALF_PI;
        oRoll = roll;
        dreht = (random.nextFloat() - 0.5f) * 0.12f;
        faerben(0);
        setSpriteFromAge(bilder);
    }

    /** Vier Farben: aus dem Maul, im Flug, am Ende, Rest. */
    private static int[] farben(final Drachenelement element)
    {
        return switch (element)
        {
            case FEUER -> new int[] {0xFFF6C0, 0xFFB730, 0xE8501A, 0x3A2420};
            case ERDE -> new int[] {0xC9A877, 0xA08055, 0x7A6248, 0x5A4A3A};
            case WASSER -> new int[] {0xF0FCFF, 0x8FD4F0, 0x3F9AD6, 0x2E6FB0};
            case LUFT -> new int[] {0xFFFFFF, 0xE6F2F8, 0xC6DCE8, 0xAFC8D8};
            case LICHT -> new int[] {0xFFFFFF, 0xFFF3B8, 0xFFD968, 0xFFC040};
            case DUNKELHEIT -> new int[] {0xB070F0, 0x6A2FA8, 0x2E1448, 0x140A20};
        };
    }

    private void faerben(final float t)
    {
        final float s = Mth.clamp(t, 0, 0.999f) * (farben.length - 1);
        final int von = farben[(int) s];
        final int zu = farben[(int) s + 1];
        final float a = s - (int) s;
        setColor(Mth.lerp(a, von >> 16 & 255, zu >> 16 & 255) / 255f, Mth.lerp(a, von >> 8 & 255, zu >> 8 & 255) / 255f, Mth.lerp(a, von & 255, zu & 255) / 255f);
        // Erst dicht, im letzten Drittel duenner
        setAlpha(t < 0.6f ? 0.9f : 0.9f - (t - 0.6f) * 1.5f);
    }

    @Override
    public void tick()
    {
        super.tick();
        oRoll = roll;
        roll += dreht;
        faerben((float) age / lifetime);
        if (!removed)
        {
            setSpriteFromAge(bilder);
        }
    }

    /** Vanilla haelt ein Teilchen am ersten Hindernis fest. Ein Schwaden fliesst daran entlang weiter. */
    @Override
    public void move(final double dx, final double dy, final double dz)
    {
        final Vec3 frei = Entity.collideBoundingBox(null, new Vec3(dx, dy, dz), getBoundingBox(), level, List.of());
        setBoundingBox(getBoundingBox().move(frei));
        setLocationFromBoundingbox();
        if (Math.abs(frei.y - dy) > 1.0E-5)
        {
            final double druck = 1 + Math.min(0.6, Math.abs(yd) * 1.5);
            xd *= druck;
            zd *= druck;
            yd = 0;
        }
        if (Math.abs(frei.x - dx) > 1.0E-5)
        {
            yd += Math.abs(xd) * 0.4;
            zd += (random.nextDouble() - 0.5) * Math.abs(xd);
            xd = 0;
        }
        if (Math.abs(frei.z - dz) > 1.0E-5)
        {
            yd += Math.abs(zd) * 0.4;
            xd += (random.nextDouble() - 0.5) * Math.abs(zd);
            zd = 0;
        }
    }

    @Override
    public float getQuadSize(final float teil)
    {
        final float t = Mth.clamp((age + teil) / lifetime, 0, 1);
        return Mth.lerp(1 - (1 - t) * (1 - t), ANFANG, ende);
    }

    @Override
    protected int getLightColor(final float teil)
    {
        return leuchtet ? LightTexture.FULL_BRIGHT : super.getLightColor(teil);
    }

    @Override
    public ParticleRenderType getRenderType()
    {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Macher(SpriteSet bilder) implements ParticleProvider<Odem.Schwaden>
    {
        @Override
        public Particle createParticle(final Odem.Schwaden art, final ClientLevel level, final double x, final double y, final double z, final double xd, final double yd, final double zd)
        {
            return new OdemPartikel(level, art, bilder, new Vec3(x, y, z), new Vec3(xd, yd, zd));
        }
    }
}
