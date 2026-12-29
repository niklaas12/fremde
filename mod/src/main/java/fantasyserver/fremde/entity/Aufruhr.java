package fantasyserver.fremde.entity;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.welt.Jahreszeit;
import fantasyserver.fremde.welt.Kataklysmus;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.wesen.Front;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.Zurueckdraengen;
import fantasyserver.fremde.zivil.Zivilisation;
import java.util.EnumSet;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Wie sich die Wesen im Ausbruch eines Kataklysmus verhalten (docs/fremde/04-kataklysmen.md, Abschnitt 4).
 * <ul>
 *     <li>Getriebene, also Arten mit Vorstoss in diesem Kataklysmus ({@code vorstoss.kataklysmus}): schneller, mit weiterem Blick und
 *     haerterem Schlag. Sie ziehen in Richtung Weltspawn, so weit ihre Front reicht, und ihre Treffer tragen den Kataklysmus weiter.
 *     Wer sonst nur zurueckschlaegt, geht jetzt von sich aus auf Spieler los.</li>
 *     <li>Alle uebrigen: Sie jagen und streiten nicht, sehen halb so weit, weichen den Getriebenen aus und suchen sich ein Dach.</li>
 *     <li>An bewohnten Orten faellt niemand zusaetzlich Spieler an, und kein Zug fuehrt hinein. Zahme Wesen betrifft nichts davon.</li>
 * </ul>
 * Alle Zahlen sind Startwerte.
 */
public final class Aufruhr
{
    public static final double TEMPO = 0.2;
    public static final double SICHT = 0.5;
    public static final double SCHLAG = 0.25;
    /** Die uebrigen bemerken Spieler erst auf halbe Entfernung. */
    public static final double SICHT_VERKROCHEN = -0.5;
    /** So nah reizt ein Spieler ein sonst neutrales Wesen. */
    public static final double REIZWEITE = 12;
    private static final ResourceLocation MERKMAL = Fremde.id("aufruhr");

    private Aufruhr()
    {
    }

    /** Der Kataklysmus, der fuer dieses Wesen gerade zaehlt, oder null (keiner, andere Dimension, zahm, Fuerst oder Gefolge). */
    public static String kataklysmus(final Mob m)
    {
        final String k = Kataklysmus.in(m.level());
        return k == null || !Config.AUFRUHR.get() || !beteiligt(m) ? null : k;
    }

    private static boolean beteiligt(final Mob m)
    {
        if (!(m instanceof FremdWesen f) || m instanceof Fremdfuerst || m instanceof Abkoemmling || Fremdfuerst.istGefolge(m))
        {
            return false;
        }
        return m instanceof SeltenesWesen s ? !s.zahm() : f.wild();
    }

    /** Stoesst die Art dieses Wesens im laufenden Kataklysmus vor? */
    public static boolean getrieben(final Mob m)
    {
        final String k = kataklysmus(m);
        final WesenDefinition def = k == null ? null : Zurueckdraengen.definition(m.getType());
        return def != null && Vorkommen.kataklysmusVorstoss(def, k) > 0;
    }

    static boolean feindlich(final Mob m)
    {
        final WesenDefinition def = Zurueckdraengen.definition(m.getType());
        return def != null && Ruhe.feindlich(def);
    }

    // ---------------------------------------------------------------- Ereignisse

    /** Die Goals sind immer dabei und ruhen ohne Kataklysmus: So wirkt ein Ausbruch auch auf Wesen, die laengst da sind. */
    public static void onJoin(final EntityJoinLevelEvent event)
    {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof PathfinderMob m) || !(m instanceof FremdWesen)
                || m instanceof Fremdfuerst || m instanceof Abkoemmling || m.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof Zug))
        {
            return;
        }
        final WesenDefinition def = Zurueckdraengen.definition(m.getType());
        if (def == null)
        {
            return;
        }
        if (m.getNavigation() instanceof GroundPathNavigation)
        {
            m.goalSelector.addGoal(4, new Zug(m));
            m.goalSelector.addGoal(4, new Unterschlupf(m, x -> kataklysmus(x) != null && !getrieben(x)));
        }
        if ("neutral".equals(def.daten().verhalten()) && !def.daten().vorstoss().kataklysmus().isEmpty())
        {
            m.targetSelector.addGoal(3, new Gereizt(m));
        }
    }

    /** Alle {@link Ziele#TAKT} Ticks: Eigenschaften anpassen, Teilchen zeigen. */
    public static void takt(final Mob m)
    {
        final String k = kataklysmus(m);
        final boolean an = k != null && getrieben(m);
        setze(m, Attributes.MOVEMENT_SPEED, an ? TEMPO : 0);
        setze(m, Attributes.FLYING_SPEED, an ? TEMPO : 0);
        setze(m, Attributes.ATTACK_DAMAGE, an ? SCHLAG : 0);
        setze(m, Attributes.FOLLOW_RANGE, an ? SICHT : k != null ? SICHT_VERKROCHEN : 0);
        if (an && !m.isInvisible() && !((FremdWesen) m).getarnt() && m.level() instanceof ServerLevel sl)
        {
            sl.sendParticles(teilchen(k), m.getX(), m.getY(0.6), m.getZ(), 4, m.getBbWidth() * 0.5, m.getBbHeight() * 0.3, m.getBbWidth() * 0.5, 0.01);
        }
    }

    private static void setze(final Mob m, final Holder<Attribute> attribut, final double wert)
    {
        final AttributeInstance a = m.getAttributes().hasAttribute(attribut) ? m.getAttribute(attribut) : null;
        if (a == null)
        {
            return;
        }
        final AttributeModifier da = a.getModifier(MERKMAL);
        if (wert == 0)
        {
            if (da != null)
            {
                a.removeModifier(MERKMAL);
            }
        }
        else if (da == null || da.amount() != wert)
        {
            // Nicht gespeichert: Nach einem Neustart gilt, was dann gerade ist
            a.addOrUpdateTransientModifier(new AttributeModifier(MERKMAL, wert, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private static ParticleOptions teilchen(final String kataklysmus)
    {
        return switch (kataklysmus)
        {
            case "ewiger_winter" -> ParticleTypes.SNOWFLAKE;
            case "aschesommer" -> ParticleTypes.SMALL_FLAME;
            case "sturmfront" -> ParticleTypes.ELECTRIC_SPARK;
            case "wucherung" -> ParticleTypes.SPORE_BLOSSOM_AIR;
            default -> ParticleTypes.SMOKE;
        };
    }

    /** Der Treffer eines Getriebenen traegt den Kataklysmus weiter. */
    public static void onTreffer(final LivingDamageEvent.Post event)
    {
        final LivingEntity opfer = event.getEntity();
        if (event.getNewDamage() <= 0 || opfer.level().isClientSide() || !(event.getSource().getDirectEntity() instanceof Mob m) || !getrieben(m)
                || opfer instanceof Player p && p.isCreative())
        {
            return;
        }
        switch (kataklysmus(m))
        {
            case "ewiger_winter" ->
            {
                if (opfer.canFreeze())
                {
                    opfer.setTicksFrozen(Math.min(opfer.getTicksRequiredToFreeze() + 60, opfer.getTicksFrozen() + 70));
                }
            }
            case "aschesommer" -> opfer.igniteForSeconds(3);
            case "sturmfront" -> opfer.knockback(0.7, m.getX() - opfer.getX(), m.getZ() - opfer.getZ());
            case "wucherung" -> opfer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1), m);
            default -> opfer.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0), m);
        }
    }

    // ---------------------------------------------------------------- Verhalten

    /** Zieht Stueck fuer Stueck in Richtung Weltspawn. Halt macht er an der eigenen Front und vor bewohnten Orten. */
    static final class Zug extends Goal
    {
        private final PathfinderMob mob;
        private int naechste;

        Zug(final PathfinderMob mob)
        {
            this.mob = mob;
            naechste = 60 + mob.getRandom().nextInt(100);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            if (mob.tickCount < naechste || mob.getTarget() != null || mob.isBaby() || !Beziehungen.frei(mob) || !getrieben(mob)
                    || !(mob.level() instanceof ServerLevel sl))
            {
                return false;
            }
            naechste = mob.tickCount + 60 + mob.getRandom().nextInt(80);
            final Vec3 spawn = sl.getSharedSpawnPos().getCenter();
            final Vec3 p = DefaultRandomPos.getPosTowards(mob, 16, 7, new Vec3(spawn.x, mob.getY(), spawn.z), Math.PI / 4);
            return p != null && darfHin(sl, mob, BlockPos.containing(p)) && mob.getNavigation().moveTo(p.x, p.y, p.z, 1.0);
        }

        @Override
        public boolean canContinueToUse()
        {
            return mob.getTarget() == null && !mob.getNavigation().isDone() && getrieben(mob);
        }

        @Override
        public void stop()
        {
            mob.getNavigation().stop();
        }
    }

    /** Reicht die Front dieser Art bis dorthin, und wohnt dort niemand? */
    public static boolean darfHin(final ServerLevel level, final Mob mob, final BlockPos ziel)
    {
        final WesenDefinition def = Zurueckdraengen.definition(mob.getType());
        final double grad = Zivilisation.grad(level, ziel);
        if (def == null || Ruhe.bewohnt(grad))
        {
            return false;
        }
        final double front = Vorkommen.effektiveFront(def, Front.grundfront(level.getServer(), def),
                Vorkommen.saisonVorstoss(def, Jahreszeit.aktuell(level)) + Vorkommen.kataklysmusVorstoss(def, Kataklysmus.in(level)),
                Vorkommen.biomVorstoss(def, level.getBiome(ziel)), Zivilisation.frontBremse(grad));
        return Ringe.ring(Ringe.ringWert(level, ziel)) >= Math.floor(front);
    }

    /** Sucht ein Dach (Baum, Hoehle, Ueberhang) und bleibt dort, bis es weitergeht. */
    static final class Unterschlupf extends Goal
    {
        private final PathfinderMob mob;
        private final Predicate<Mob> wann;
        private Vec3 dach;
        private int naechste;

        Unterschlupf(final PathfinderMob mob, final Predicate<Mob> wann)
        {
            this.mob = mob;
            this.wann = wann;
            naechste = 20 + mob.getRandom().nextInt(100);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean will()
        {
            return mob.getTarget() == null && Beziehungen.frei(mob) && wann.test(mob);
        }

        @Override
        public boolean canUse()
        {
            if (!will())
            {
                return false;
            }
            // Ohne Wartezeit: Wer beim Streifen zufaellig unter ein Dach geraet, bleibt auch dort
            if (gedeckt(mob.blockPosition()))
            {
                dach = null;
                return true;
            }
            if (mob.tickCount < naechste)
            {
                return false;
            }
            naechste = mob.tickCount + 80 + mob.getRandom().nextInt(80);
            for (int i = 0; i < 12; i++)
            {
                final Vec3 p = DefaultRandomPos.getPos(mob, 16, 6);
                if (p != null && (i < 8 ? mittenDrunter(BlockPos.containing(p)) : gedeckt(BlockPos.containing(p))) && mob.getNavigation().moveTo(p.x, p.y, p.z, 1.3))
                {
                    dach = p;
                    return true;
                }
            }
            return false;
        }

        /** Nicht an der Dachkante: Dort stuende es halb im Freien. */
        private boolean mittenDrunter(final BlockPos p)
        {
            return gedeckt(p) && Direction.Plane.HORIZONTAL.stream().noneMatch(d -> mob.level().canSeeSky(p.relative(d)));
        }

        private boolean gedeckt(final BlockPos p)
        {
            return !mob.level().canSeeSky(p) && !mob.level().getBlockState(p).liquid();
        }

        @Override
        public boolean canContinueToUse()
        {
            return will() && (dach != null && !mob.getNavigation().isDone() || gedeckt(mob.blockPosition()));
        }

        @Override
        public void stop()
        {
            mob.getNavigation().stop();
            dach = null;
        }
    }

    /** Sonst neutrale Getriebene greifen Spieler in ihrer Naehe an, nie an bewohnten Orten. */
    static final class Gereizt extends NearestAttackableTargetGoal<Player>
    {
        Gereizt(final Mob mob)
        {
            super(mob, Player.class, 10, true, false, p -> mob.distanceToSqr(p) < REIZWEITE * REIZWEITE && !Ziele.bewohnt(p) && !Ziele.bewohnt(mob));
        }

        @Override
        public boolean canUse()
        {
            return getrieben(mob) && !mob.isBaby() && super.canUse();
        }

        /** Ist der Ausbruch vorbei oder der Spieler zu Hause, laesst es ab. */
        @Override
        public boolean canContinueToUse()
        {
            if (mob.getTarget() instanceof Player p && (!getrieben(mob) || Ziele.bewohnt(p)))
            {
                return false;
            }
            return super.canContinueToUse();
        }
    }
}
