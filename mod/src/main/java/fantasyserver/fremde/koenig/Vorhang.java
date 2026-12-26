package fantasyserver.fremde.koenig;

import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.KoenigInGelb;
import fantasyserver.fremde.spawn.Staerke;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Der Vorhang: Wer den zweiten Akt unter den richtigen Bedingungen liest, steht {@link #DUNST_TICKS} Ticks im gelben Dunst,
 * dann erscheint der Koenig am Rand der Sicht (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 5.1).
 * Der Dunst lebt nur im Speicher: Nach einem Neustart ist er verflogen, das Stueck laesst sich erneut lesen.
 */
public final class Vorhang
{
    public static final int DUNST_TICKS = 900;
    /** Welt-Stufe, ab der der Koenig kommt: Summit. */
    public static final int STUFE_AB = 3;
    /** Hoechster Zivilisationsgrad, bei dem das Stueck wirkt. */
    public static final double STILLE = 0.1;
    public static final double ABSTAND = 24;
    private static final Vector3f GELB = new Vector3f(0.86f, 0.74f, 0.22f);
    private static final Map<UUID, Integer> LAUFEND = new HashMap<>();

    /** Warum der Koenig (nicht) kommt. */
    public enum Grund
    {
        BEREIT, STUFE, RING, NACHT, HIMMEL, ZIVILISATION, LAEUFT
    }

    private Vorhang()
    {
    }

    public static Grund bereit(final ServerPlayer sp)
    {
        final ServerLevel level = sp.serverLevel();
        final BlockPos p = sp.blockPosition();
        if (Staerke.weltStufe(sp) < STUFE_AB)
        {
            return Grund.STUFE;
        }
        if (Ringe.ring(Ringe.ringWert(level, p)) < 4)
        {
            return Grund.RING;
        }
        if (!level.isNight())
        {
            return Grund.NACHT;
        }
        if (!level.canSeeSky(p.above()) && level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()) > p.getY() + 1)
        {
            return Grund.HIMMEL;
        }
        if (Zivilisation.grad(level, p) >= STILLE)
        {
            return Grund.ZIVILISATION;
        }
        if (laeuft(sp.getUUID()) || !level.getEntitiesOfClass(KoenigInGelb.class, new AABB(p).inflate(128), KoenigInGelb::isAlive).isEmpty())
        {
            return Grund.LAEUFT;
        }
        return Grund.BEREIT;
    }

    public static boolean laeuft(final UUID spieler)
    {
        return LAUFEND.containsKey(spieler);
    }

    /** Restliche Ticks des Dunsts, -1 ohne. */
    public static int rest(final UUID spieler)
    {
        return LAUFEND.getOrDefault(spieler, -1);
    }

    public static void beginne(final ServerPlayer sp)
    {
        LAUFEND.put(sp.getUUID(), DUNST_TICKS);
        sp.displayClientMessage(Component.translatable("stueck.fremde.dunst").withStyle(ChatFormatting.ITALIC, ChatFormatting.YELLOW), false);
        sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 1f, 0.5f);
    }

    public static void abbrechen(final UUID spieler)
    {
        LAUFEND.remove(spieler);
    }

    public static void onServerTick(final MinecraftServer server)
    {
        final Iterator<Map.Entry<UUID, Integer>> it = LAUFEND.entrySet().iterator();
        while (it.hasNext())
        {
            final Map.Entry<UUID, Integer> e = it.next();
            final ServerPlayer sp = server.getPlayerList().getPlayer(e.getKey());
            if (sp == null || !sp.isAlive())
            {
                it.remove();
                continue;
            }
            final int rest = e.getValue() - 1;
            if (rest <= 0)
            {
                it.remove();
                if (verflogen(sp))
                {
                    sp.displayClientMessage(Component.translatable("stueck.fremde.verflogen").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY), false);
                }
                else
                {
                    erscheine(sp);
                }
                continue;
            }
            e.setValue(rest);
            if (rest == DUNST_TICKS / 3)
            {
                sp.displayClientMessage(Component.translatable("stueck.fremde.naht").withStyle(ChatFormatting.ITALIC, ChatFormatting.YELLOW), false);
            }
            if (rest % 10 == 0)
            {
                // Der Dunst wird dichter, je naeher der Koenig ist
                final int dichte = 4 + (DUNST_TICKS - rest) * 24 / DUNST_TICKS;
                sp.serverLevel().sendParticles(new DustParticleOptions(GELB, 2.5f), sp.getX(), sp.getY() + 1, sp.getZ(), dichte, 6, 2, 6, 0);
            }
            if (rest % 400 == 0)
            {
                sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 0.8f, 0.4f);
            }
        }
    }

    /** Nur in eine Welt ohne Himmel folgt er nicht. Wer nach Hause laeuft, zu dem kommt er trotzdem. */
    private static boolean verflogen(final ServerPlayer sp)
    {
        final ServerLevel level = sp.serverLevel();
        return !level.dimensionType().hasSkyLight();
    }

    /** Hoechster Unterschied zwischen seinem Boden und dem des Lesers: Hinter einer Klippe saehe ihn niemand. */
    private static final int GEFAELLE = 6;

    /**
     * Wo er erscheint: schraeg zur Blickrichtung, moeglichst {@link #ABSTAND} Bloecke entfernt, auf etwa gleicher Hoehe wie der Leser. Findet sich
     * kein Boden (Klippe, See), schwebt er naeher bei ihm in der Luft.
     */
    static Vec3 auftrittsort(final ServerLevel level, final ServerPlayer sp)
    {
        final int seite = sp.getRandom().nextBoolean() ? 1 : -1;
        final var masse = FremdeEntities.KOENIG_IN_GELB.get().getDimensions();
        for (final double weit : new double[] {ABSTAND, 18, 12, 8})
        {
            for (final int winkel : new int[] {55, -55, 35, -35, 80, -80, 0, 120, -120, 180})
            {
                final Vec3 o = sp.position().add(Vec3.directionFromRotation(0, sp.getYRot() + winkel * seite).scale(weit));
                final BlockPos b = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(o));
                final Vec3 mitte = Vec3.atBottomCenterOf(b);
                if (Math.abs(b.getY() - sp.getY()) <= GEFAELLE && level.getFluidState(b.below()).isEmpty() && level.noCollision(masse.makeBoundingBox(mitte)))
                {
                    return mitte;
                }
            }
        }
        return sp.position().add(Vec3.directionFromRotation(0, sp.getYRot() + 35 * seite).scale(8)).add(0, 1, 0);
    }

    /** Der Koenig tritt auf: {@link #ABSTAND} Bloecke entfernt, schraeg zur Blickrichtung. */
    public static KoenigInGelb erscheine(final ServerPlayer sp)
    {
        final ServerLevel level = sp.serverLevel();
        final Vec3 ort = auftrittsort(level, sp);
        final KoenigInGelb k = FremdeEntities.KOENIG_IN_GELB.get().create(level);
        if (k == null)
        {
            return null;
        }
        final BlockPos boden = BlockPos.containing(ort);
        final double dx = sp.getX() - ort.x;
        final double dz = sp.getZ() - ort.z;
        k.moveTo(ort.x, ort.y, ort.z, (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f, 0);
        k.finalizeSpawn(level, level.getCurrentDifficultyAt(boden), MobSpawnType.EVENT, null);
        k.auftritt(sp, KoenigDaten.get(level.getServer()).koenigRest());
        level.addFreshEntity(k);
        sp.displayClientMessage(Component.translatable("entity.fremde.koenig_in_gelb.auftritt"), true);
        level.playSound(null, boden, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.5f, 0.5f);
        return k;
    }
}
