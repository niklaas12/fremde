package fantasyserver.fremde.flug;

import fantasyserver.fremde.entity.Beziehungen;
import fantasyserver.fremde.entity.Aufruhr;
import fantasyserver.fremde.Config;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import java.util.Comparator;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Der Horst eines Greifvogels (docs/fremde/06-flugbann.md, Abschnitt 10): Windreisser und Sturmschwinge bleiben bei ihrem Nest und
 * verteidigen es. Fliegende greifen sie im Revier an, Fussgaenger erst dicht am Nest. Nach einem Treffer lassen sie ab, und wer landet, ist vergessen. Wer aber
 * das Nest zerstoert oder den Vogel angreift, hat einen Kampf: Bis {@link #ZORN_TICKS} Ticks lang keiner den anderen mehr trifft, verfolgt
 * er ihn auch ausserhalb des Reviers, zu Fuss und an bewohnten Orten.
 */
public final class Horst
{
    public static final int ZORN_TICKS = 600;
    /** So lange laesst er den in Ruhe, den er gerade getroffen hat. */
    public static final int RUHE_TICKS = 600;
    /** So weit ueber die Reviergrenze hinaus setzt er einem Eindringling nach. */
    public static final double NACHSETZEN = 1.5;
    /** Im Zorn verfolgt er hoechstens so weit weg vom Nest. */
    public static final double ZORN_WEITE = 128;

    /** Ein Wesen mit Horst. */
    public interface Vogel
    {
        Horst horst();
    }

    private final Mob vogel;
    private final double revier;
    private final double nah;
    private BlockPos nest;
    /** Mit wem er kaempft und wie viele Ticks noch. */
    private final Map<UUID, Integer> zorn = new HashMap<>();
    private UUID ruhe;
    private int ruheTicks;
    private boolean beuteFlog;

    /**
     * @param revier so nah duerfen Fliegende dem Nest kommen
     * @param nah    so nah duerfen Fussgaenger dem Nest kommen
     */
    public Horst(final Mob vogel, final double revier, final double nah)
    {
        this.vogel = vogel;
        this.revier = revier;
        this.nah = nah;
    }

    public BlockPos nest()
    {
        return nest;
    }

    public void setze(final BlockPos pos)
    {
        nest = pos;
    }

    public double revier()
    {
        return revier;
    }

    /** Jeden Tick auf dem Server. Ist das Nest weg, ist er ein Vogel ohne Horst und zieht bald ab. */
    public void tick()
    {
        zorn.values().removeIf(rest -> rest <= 1);
        zorn.replaceAll((wer, rest) -> rest - 1);
        if (ruheTicks > 0 && --ruheTicks == 0)
        {
            ruhe = null;
        }
        if (nest != null && vogel.tickCount % 20 == 0 && vogel.level().isLoaded(nest) && !vogel.level().getBlockState(nest).is(FremdeItems.GREIFENHORST.get()))
        {
            nest = null;
        }
    }

    /** Jemand hat ihn angegriffen oder sein Nest zerstoert: Es kommt zum Kampf, auch zu Fuss. Ein weiterer Treffer verlaengert ihn. */
    public void zuernen(final Player p)
    {
        if (p.isCreative() || p.isSpectator())
        {
            return;
        }
        zorn.put(p.getUUID(), ZORN_TICKS);
        ruheVorbei(p);
        if (jagt(p))
        {
            vogel.setTarget(p);
        }
    }

    /**
     * Er hat einen Spieler getroffen. Im Kampf bleibt er dran, sonst laesst er ihn {@link #RUHE_TICKS} Ticks lang in Ruhe.
     *
     * @return ob er ablaesst
     */
    public boolean getroffen(final Player p)
    {
        if (zornig(p))
        {
            zorn.put(p.getUUID(), ZORN_TICKS);
            return false;
        }
        ruhe = p.getUUID();
        ruheTicks = RUHE_TICKS;
        beuteFlog = false;
        vogel.setTarget(null);
        return true;
    }

    private void ruheVorbei(final Player p)
    {
        if (p.getUUID().equals(ruhe))
        {
            ruhe = null;
            ruheTicks = 0;
        }
    }

    /** Jeden Tick fuer das Ziel: Ist es gerade gelandet, ist die Jagd vorbei, ausser es ist ein Kampf. */
    public boolean gelandet(final Player p)
    {
        if (Flugbann.fliegt(p))
        {
            beuteFlog = true;
            return false;
        }
        final boolean flog = beuteFlog;
        beuteFlog = false;
        return flog && !zornig(p);
    }

    public boolean zornig(final Player p)
    {
        return zorn.containsKey(p.getUUID());
    }

    /** Darf der Vogel diesen Spieler angreifen? Ohne Nest und ohne Zorn jagt er wie jeder Himmelsjaeger nur Fliegende. */
    public boolean jagt(final Player p)
    {
        if (p.getUUID().equals(ruhe))
        {
            return false;
        }
        if (zornig(p) && erreichbar(p) && (nest == null || p.position().distanceTo(Vec3.atCenterOf(nest)) <= ZORN_WEITE))
        {
            return true;
        }
        if (nest == null)
        {
            return Flugbann.beute(p);
        }
        final double dx = p.getX() - (nest.getX() + 0.5);
        final double dz = p.getZ() - (nest.getZ() + 0.5);
        final double weit = Math.sqrt(dx * dx + dz * dz);
        final double hoch = Math.abs(p.getY() - nest.getY());
        final double mal = vogel.getTarget() == p ? NACHSETZEN : 1;
        if (Flugbann.fliegt(p))
        {
            return weit <= revier * mal && hoch <= revier * mal && Flugbann.beute(p);
        }
        return weit <= nah * mal && hoch <= nah * mal && erreichbar(p)
                && !Flugbann.frei(Ringe.ring(Ringe.ringWert((ServerLevel) p.level(), p.blockPosition())), Zivilisation.grad((ServerLevel) p.level(), p.blockPosition()));
    }

    /** Im Ueberlebensmodus, im Freien, nicht auf Friedlich und ohne Himmelssegen. */
    private static boolean erreichbar(final Player p)
    {
        return p.isAlive() && !p.isCreative() && !p.isSpectator() && p.level() instanceof ServerLevel level && level.getDifficulty() != Difficulty.PEACEFUL
                && !Flugbann.gesegnet(p) && !Flugbann.gefuerchtet(p) && Flugbann.imFreien(p);
    }

    // ---------------------------------------------------------------- Alltag (02, Abschnitt 1.7)

    /** So weit vom Nest entfernt sucht er Beute. */
    public static final double JAGDREVIER = 40;
    private static final int JAGD_DAUER = 400;
    private static final int SATT = 6000;
    private Mob wild;
    private int hunger = -1;
    private int jagdZeit;
    private int schlagPause;
    private int reihe = -1;

    public Mob wild()
    {
        return wild;
    }

    /** Fuer Tests: sofort hungrig. */
    public void hungrig()
    {
        hunger = 0;
    }

    private static boolean nacht(final Level l)
    {
        final long t = l.getDayTime() % 24000;
        return !l.dimensionType().hasFixedTime() && t > 13500 && t < 22800;
    }

    /**
     * Am Tag stuerzt er sich ab und zu auf ein Tier unter freiem Himmel. Aufrufen, wenn er kein Ziel hat.
     *
     * @return ob er gerade jagt und seinen Flug selbst steuert
     */
    public boolean jagen()
    {
        if (hunger < 0)
        {
            hunger = 1200 + vogel.getRandom().nextInt(4800);
        }
        if (nest == null || !Config.BEZIEHUNGEN.get() || nacht(vogel.level()) || Aufruhr.kataklysmus(vogel) != null)
        {
            wild = null;
            return false;
        }
        if (wild == null)
        {
            if (hunger-- > 0)
            {
                return false;
            }
            hunger = 100;
            wild = vogel.level().getEntitiesOfClass(Mob.class, new AABB(nest).inflate(JAGDREVIER, 24, JAGDREVIER),
                    e -> Beziehungen.beute(vogel, e) && vogel.level().canSeeSky(e.blockPosition())).stream()
                    .filter(e -> vogel.getSensing().hasLineOfSight(e)).min(Comparator.comparingDouble(vogel::distanceToSqr)).orElse(null);
            jagdZeit = 0;
            schlagPause = 0;
            return wild != null;
        }
        if (!Beziehungen.beute(vogel, wild) || ++jagdZeit > JAGD_DAUER || wild.distanceToSqr(Vec3.atCenterOf(nest)) > 2 * JAGDREVIER * JAGDREVIER)
        {
            wild = null;
            hunger = 1200;
            return false;
        }
        if (schlagPause > 0)
        {
            // Zieht hoch und setzt neu an
            schlagPause--;
            vogel.getMoveControl().setWantedPosition(wild.getX(), wild.getY() + 7, wild.getZ(), 1.2);
            return true;
        }
        vogel.getMoveControl().setWantedPosition(wild.getX(), wild.getY(0.6), wild.getZ(), 1.8);
        if (vogel.getBoundingBox().inflate(0.6).intersects(wild.getBoundingBox()))
        {
            schlagPause = 40;
            vogel.swing(InteractionHand.MAIN_HAND);
            wild.hurt(vogel.damageSources().mobAttack(vogel), (float) vogel.getAttributeValue(Attributes.ATTACK_DAMAGE));
            if (!wild.isAlive())
            {
                vogel.playSound(SoundEvents.GENERIC_EAT, 1f, 0.7f);
                vogel.heal(4);
                wild = null;
                hunger = SATT + vogel.getRandom().nextInt(SATT);
            }
        }
        return true;
    }

    /**
     * Nachts sitzt er am Nest, der erste darin, die anderen daneben. Er schlaeft nicht: Eindringlinge bemerkt er wie am Tag.
     *
     * @return ob er sitzt oder zum Nest fliegt
     */
    public boolean nachtruhe()
    {
        if (nest == null || !zorn.isEmpty() || !Config.LEBENSWEISE.get() || !nacht(vogel.level()) || !(vogel.level() instanceof ServerLevel sl))
        {
            return false;
        }
        if (reihe < 0 || vogel.tickCount % 200 == 0)
        {
            reihe = (int) Horste.bewohner(sl, nest).stream().filter(v -> v.getId() < vogel.getId()).count();
        }
        final double weit = reihe == 0 ? 0 : vogel.getBbWidth() + 0.6;
        final double x = nest.getX() + 0.5 + Math.cos(reihe * 2.4) * weit - vogel.getX();
        final double z = nest.getZ() + 0.5 + Math.sin(reihe * 2.4) * weit - vogel.getZ();
        if (x * x + z * z > 1)
        {
            vogel.getMoveControl().setWantedPosition(vogel.getX() + x, nest.getY() + (x * x + z * z > 36 ? 6 : 2.5), vogel.getZ() + z, 0.8);
        }
        else if (!vogel.onGround())
        {
            vogel.getMoveControl().setWantedPosition(vogel.getX() + x, nest.getY() - 1, vogel.getZ() + z, 0.4);
        }
        else
        {
            // Leicht nach unten, damit er den Boden behaelt
            vogel.getMoveControl().setWantedPosition(vogel.getX(), vogel.getY(), vogel.getZ(), 0);
            vogel.setDeltaMovement(0, -0.05, 0);
        }
        return true;
    }

    public void speichern(final CompoundTag tag)
    {
        if (nest != null)
        {
            tag.putLong("Greifenhorst", nest.asLong());
        }
    }

    public void laden(final CompoundTag tag)
    {
        nest = tag.contains("Greifenhorst") ? BlockPos.of(tag.getLong("Greifenhorst")) : null;
    }
}
