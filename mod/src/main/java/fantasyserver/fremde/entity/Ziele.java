package fantasyserver.fremde.entity;

import fantasyserver.fremde.spawn.Einbruch;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.Zurueckdraengen;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

import java.util.EnumSet;

/**
 * Vom Ziel ablassen. {@code setTarget(null)} allein reicht nicht: Laeuft noch ein Ziel-Goal (Vergeltung, naechstes Opfer), setzt es das
 * gemerkte Opfer im naechsten Takt wieder ein ({@code TargetGoal.canContinueToUse}).
 */
public final class Ziele
{
    /** So oft (Ticks) prueft {@link #pruefen}, ob das Ziel noch taugt. */
    public static final int TAKT = 20;
    /** Weiter als so viele Suchweiten verfolgt niemand ein Ziel, mindestens aber {@link #MINDESTENS} Bloecke. Startwerte. */
    public static final double SUCHWEITEN = 2.0;
    public static final double MINDESTENS = 48.0;

    private Ziele()
    {
    }

    /** Vergisst das Ziel und den letzten Angreifer endgueltig, bis ein neuer Anlass kommt. */
    public static void vergessen(final Mob mob)
    {
        mob.targetSelector.getAvailableGoals().forEach(WrappedGoal::stop);
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
    }

    /**
     * Laesst von Zielen ab, die es nicht mehr gibt oder die laengst entkommen sind. Noetig fuer Wesen, deren Ziel kein Goal ueberwacht:
     * von Artgenossen alarmierte und von Hand gesetzte. Sie behielten sonst auch ein totes Ziel und galten fuer immer als gereizt.
     */
    public static void pruefen(final Mob mob)
    {
        final LivingEntity ziel = mob.getTarget();
        if (ziel != null && !taugt(mob, ziel))
        {
            vergessen(mob);
        }
    }

    /**
     * Wer flieht, schaut nach vorn. Vanillas Flucht-Goals belegen nur {@code MOVE}: Daneben laeuft {@code LookAtPlayerGoal} weiter, das Tier
     * rennt mit zurueckgedrehtem Kopf und sieht aus, als schoebe es jemand rueckwaerts.
     */
    public static void onJoin(final EntityJoinLevelEvent event)
    {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof FremdWesen && event.getEntity() instanceof Mob m)
        {
            if (m.goalSelector.getAvailableGoals().stream().anyMatch(g -> flucht(g.getGoal())))
            {
                m.goalSelector.addGoal(0, new Voraus(m));
            }
        }
    }

    private static boolean flucht(final Goal g)
    {
        return g instanceof AvoidEntityGoal<?> || g instanceof PanicGoal || g instanceof Beziehungen.Scheu;
    }

    /** Haelt waehrend der Flucht den Blick auf dem Weg. */
    private static final class Voraus extends Goal
    {
        private static final float ZURUECK = 45;
        private final Mob mob;

        Voraus(final Mob mob)
        {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            if (mob.getNavigation().isDone())
            {
                return false;
            }
            // Auch beim Schlendern: Dem Spieler nachsehen ja, aber nicht rueckwaerts
            final boolean zurueck = Math.abs(Mth.wrapDegrees(mob.getYHeadRot() - mob.yBodyRot)) > ZURUECK;
            return mob.goalSelector.getAvailableGoals().stream()
                    .anyMatch(g -> g.isRunning() && (flucht(g.getGoal()) || zurueck && g.getGoal() instanceof net.minecraft.world.entity.ai.goal.LookAtPlayerGoal));
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            final float leib = mob.getYRot() * Mth.DEG_TO_RAD;
            mob.getLookControl().setLookAt(mob.getX() - Mth.sin(leib) * 4, mob.getEyeY() - 0.2, mob.getZ() + Mth.cos(leib) * 4, 50, 30);
        }
    }

    // ---------------------------------------------------------------- Ruhe fuer Bauende

    /** Steht dieses Wesen an einem bewohnten Ort? */
    public static boolean bewohnt(final LivingEntity p)
    {
        return p.level() instanceof ServerLevel sl && Ruhe.bewohnt(Zivilisation.grad(sl, p.blockPosition()));
    }

    /**
     * Wesen, die Spieler an bewohnten Orten nie angreifen, auch nicht zur Vergeltung: Aberrationen samt Abkoemmlingen, der Traumschlaefer
     * (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 1) und das Gefolge der Fremdfuersten. Die Fuersten regeln es selbst.
     */
    public static boolean haeltRuhe(final Mob mob)
    {
        if (mob instanceof Abkoemmling || mob instanceof Traumschlaefer || Fremdfuerst.istGefolge(mob))
        {
            return true;
        }
        final WesenDefinition def = mob instanceof FremdWesen ? Zurueckdraengen.definition(mob.getType()) : null;
        return def != null && Einbruch.aberration(def);
    }

    /** Kein neues Ziel an einem bewohnten Ort. Wer sich erst waehrend der Jagd dorthin rettet, den vergisst {@link #pruefen}. */
    public static void onZiel(final LivingChangeTargetEvent event)
    {
        if (event.getNewAboutToBeSetTarget() instanceof Player p && event.getEntity() instanceof Mob mob && haeltRuhe(mob) && bewohnt(p))
        {
            event.setCanceled(true);
        }
    }

    private static boolean taugt(final Mob mob, final LivingEntity ziel)
    {
        if (!ziel.isAlive() || ziel.level() != mob.level() || ziel instanceof Player p && (p.isSpectator() || p.getAbilities().invulnerable))
        {
            return false;
        }
        if (ziel instanceof Player p && haeltRuhe(mob) && bewohnt(p))
        {
            return false;
        }
        final double weite = Math.max(MINDESTENS, SUCHWEITEN * mob.getAttributeValue(Attributes.FOLLOW_RANGE));
        return mob.distanceToSqr(ziel) <= weite * weite;
    }
}
