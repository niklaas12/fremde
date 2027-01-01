package fantasyserver.fremde.entity;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.zivil.Zivilisation;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Was die Wesen der Fremde miteinander zu tun haben. Wer mit wem, steht in Entity-Tags und laesst sich per Datapack aendern:
 * <ul>
 *     <li>{@code fremde:beute/<wesen>}: Das jagt es, wenn es hungrig ist. Danach ist es lange satt. Beute flieht vor ihm.</li>
 *     <li>{@code fremde:rivalen/<wesen>}: Damit gibt es Streit. Wer zu viel einsteckt, zieht sich zurueck, gestorben wird selten.</li>
 *     <li>{@code fremde:freunde/<wesen>}: Dem gesellt es sich gern zu. Die Verspielten ({@code fremde:verspielt}) spielen dann Fangen.</li>
 * </ul>
 * Zahme, benannte und angeleinte Tiere, Reittiere mit Reiter und seltene Arten sind nie Beute, und an bewohnten Orten wird weder gejagt
 * noch gestritten. Die Jagd laeuft ueber eigene Goals statt ueber {@code setTarget}: Zorn, Alarm und Musik, die sich nach dem Ziel richten,
 * gelten weiter den Spielern. Alle Zeiten und Weiten sind Startwerte.
 */
public final class Beziehungen
{
    /** So weit wittert ein Jaeger Beute (Bloecke). */
    public static final double WITTERUNG = 16;
    /** So nah laesst Beute einen Jaeger heran, der gerade nicht jagt. Jagt er, flieht sie von weiter weg. */
    private static final double SCHEU = 6;
    private static final double ALARM = 11;
    private static final double HEIMLICH = 3.5;
    /** Eine Hetzjagd dauert hoechstens so lange (Ticks). */
    private static final int AUSDAUER = 220;
    private static final int SATT = 8000;
    /** Lauerer ({@code fremde:lebensweise/lauert}) schnappen nur, was so nah kommt, hetzen kaum und werden schneller wieder hungrig. */
    public static final double LAUERWEITE = 7;
    private static final int LAUER_AUSDAUER = 60;
    private static final int LAUER_SATT = 2400;
    /** Pirschende ({@code fremde:lebensweise/pirscht}) schleichen sich bis auf diese Weite heran. */
    private static final double SPRUNGWEITE = 6;
    /** Unter diesem Anteil seines Lebens gibt ein Rivale auf. */
    public static final float AUFGEBEN = 0.4f;
    /** Tiere aus Vanilla nur hier jagen: Darueber gehoeren sie vermutlich jemandem. */
    private static final double HERDE_ZIVIL = Ziegensauger.HERDE_ZIVIL;
    private static final TagKey<EntityType<?>> VERSPIELT = TagKey.create(Registries.ENTITY_TYPE, Fremde.id("verspielt"));

    private Beziehungen()
    {
    }

    /** Steht dieses Wesen auf dem Speiseplan des Jaegers, und darf er es sich nehmen? */
    public static boolean beute(final Mob jaeger, final Mob e)
    {
        return e.getType().is(tag("beute", jaeger.getType())) && e.isAlive() && vogelfrei(e);
    }

    private static TagKey<EntityType<?>> tag(final String art, final EntityType<?> typ)
    {
        return TagKey.create(Registries.ENTITY_TYPE, Fremde.id(art + "/" + BuiltInRegistries.ENTITY_TYPE.getKey(typ).getPath()));
    }

    private static boolean gibtEs(final TagKey<EntityType<?>> tag)
    {
        return BuiltInRegistries.ENTITY_TYPE.getTag(tag).map(t -> t.size() > 0).orElse(false);
    }

    // ---------------------------------------------------------------- Wer darf

    /** Gehoert niemandem und handelt frei. */
    static boolean frei(final Mob m)
    {
        if (!m.isAlive() || m.isLeashed() || m.isPassenger() || m.isVehicle() || m.isNoAi() || m instanceof TamableAnimal t && t.isTame()
                || Fremdfuerst.istGefolge(m))
        {
            return false;
        }
        return !(m instanceof FremdWesen f) || (m instanceof SeltenesWesen s ? !s.zahm() : f.wild());
    }

    /** Taugt als Beute fuer irgendwen: wild, namenlos, keine seltene Art, weit weg von Haus und Hof. */
    public static boolean vogelfrei(final LivingEntity e)
    {
        if (!(e instanceof Mob m) || !frei(m) || m.hasCustomName() || m instanceof SeltenesWesen || m instanceof Bucketable b && b.fromBucket()
                || !(m.level() instanceof ServerLevel sl))
        {
            return false;
        }
        final double grad = Zivilisation.grad(sl, m.blockPosition());
        return m instanceof FremdWesen ? !Ruhe.bewohnt(grad) : !m.isPersistenceRequired() && grad < HERDE_ZIVIL;
    }

    /** Ob {@code jaeger} gerade Jagd auf {@code opfer} macht. */
    public static boolean jagt(final Entity jaeger, final Entity opfer)
    {
        return jaeger instanceof fantasyserver.fremde.flug.Horst.Vogel v && v.horst().wild() == opfer && opfer != null || jaeger instanceof Mob m && m.goalSelector.getAvailableGoals().stream()
                .anyMatch(g -> g.getGoal() instanceof Jagd j && j.jagd && j.opfer == opfer);
    }

    private static <T extends Goal> T ziel(final Mob m, final Class<T> art)
    {
        return m.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal).filter(art::isInstance).map(art::cast).findFirst().orElse(null);
    }

    // ---------------------------------------------------------------- Ereignisse

    public static void onJoin(final EntityJoinLevelEvent event)
    {
        if (event.getLevel().isClientSide() || !Config.BEZIEHUNGEN.get() || !(event.getEntity() instanceof PathfinderMob m) || !(m instanceof FremdWesen)
                || m instanceof Fremdfuerst || m instanceof Abkoemmling || ziel(m, Scheu.class) != null)
        {
            return;
        }
        m.goalSelector.addGoal(2, new Scheu(m));
        // Greife am Horst jagen im Flug (Horst.jagen)
        if (gibtEs(tag("beute", m.getType())) && !(m instanceof fantasyserver.fremde.flug.Horst.Vogel))
        {
            m.goalSelector.addGoal(4, new Jagd(m, true));
        }
        if (gibtEs(tag("rivalen", m.getType())))
        {
            m.goalSelector.addGoal(3, new Jagd(m, false));
        }
        if (gibtEs(tag("freunde", m.getType())))
        {
            m.goalSelector.addGoal(4, new Gesellig(m));
        }
    }

    /** Was ein Jaeger reisst, frisst er: Vor der Haustuer eines Rudels sammelt sich keine Beute an. */
    public static void onDrops(final LivingDropsEvent event)
    {
        if (event.getSource().getEntity() != null && jagt(event.getSource().getEntity(), event.getEntity()))
        {
            event.setCanceled(true);
        }
    }

    /** Alle {@link Ziele#TAKT} Ticks: Ist einer von zwei Streitenden angeschlagen, lassen beide voneinander ab, und er zieht sich zurueck. */
    public static void schlichten(final Mob m)
    {
        if (m instanceof FremdWesen && m.getTarget() instanceof Mob o && o instanceof FremdWesen && rivalen(m, o)
                && (angeschlagen(m) || angeschlagen(o)))
        {
            trennen(m, o);
        }
    }

    private static boolean rivalen(final Mob a, final Mob b)
    {
        return b.getType().is(tag("rivalen", a.getType())) || a.getType().is(tag("rivalen", b.getType()));
    }

    private static boolean angeschlagen(final LivingEntity e)
    {
        return e.getHealth() <= AUFGEBEN * e.getMaxHealth();
    }

    private static void trennen(final Mob a, final Mob b)
    {
        for (final Mob[] paar : new Mob[][] {{a, b}, {b, a}})
        {
            if (paar[0].getTarget() == paar[1])
            {
                Ziele.vergessen(paar[0]);
            }
            final Scheu scheu = ziel(paar[0], Scheu.class);
            if (angeschlagen(paar[0]) && scheu != null)
            {
                scheu.weicht(paar[1]);
            }
        }
    }

    // ---------------------------------------------------------------- Jagd und Streit

    /** Verfolgt Beute oder geht auf einen Rivalen los. */
    static final class Jagd extends Goal
    {
        private final PathfinderMob mob;
        private final boolean jagd;
        private final TagKey<EntityType<?>> wen;
        private Mob opfer;
        private int naechste;
        private int dauer;
        private int schlag;
        private int frisst;
        private final boolean lauert;
        private final boolean pirscht;
        private boolean schleicht;

        Jagd(final PathfinderMob mob, final boolean jagd)
        {
            this.mob = mob;
            this.jagd = jagd;
            wen = tag(jagd ? "beute" : "rivalen", mob.getType());
            lauert = jagd && Lebensweise.hat(mob, "lauert");
            pirscht = jagd && Lebensweise.hat(mob, "pirscht");
            naechste = lauert ? 100 + mob.getRandom().nextInt(600) : 600 + mob.getRandom().nextInt(jagd ? 5000 : 2000);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        /** Sofort hungrig oder streitlustig (Rudel, Tests). */
        void bereit()
        {
            naechste = 0;
        }

        private boolean kann()
        {
            // Im Kataklysmus jagen nur noch die Getriebenen, und niemand streitet mehr um sein Revier
            return mob.getTarget() == null && frei(mob) && !mob.isBaby() && !Lebensweise.schlaeft(mob) && (Aufruhr.kataklysmus(mob) == null || jagd && Aufruhr.getrieben(mob));
        }

        private boolean taugt(final Mob e)
        {
            if (e == mob || !e.getType().is(wen) || !e.isAlive() || e.isInWater() && !mob.isInWater() && !mob.canBreatheUnderwater()
                    || (mob instanceof WaterAnimal || mob instanceof Schwimmwesen) && !e.isInWater())
            {
                return false;
            }
            return jagd ? vogelfrei(e) && !verborgen(e) : frei(e) && !angeschlagen(e) && !angeschlagen(mob) && mob.level() instanceof ServerLevel sl
                    && !Ruhe.bewohnt(Zivilisation.grad(sl, e.blockPosition()));
        }

        @Override
        public boolean canUse()
        {
            if (mob.tickCount < naechste || !kann())
            {
                return false;
            }
            naechste = mob.tickCount + 40 + mob.getRandom().nextInt(40);
            final double weit = lauert ? LAUERWEITE : WITTERUNG;
            opfer = mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(weit, lauert ? 3 : 6, weit), this::taugt).stream()
                    .filter(e -> mob.getSensing().hasLineOfSight(e)).min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
            if (opfer == null)
            {
                return false;
            }
            // Das Rudel jagt mit
            for (final PathfinderMob art : mob.level().getEntitiesOfClass(PathfinderMob.class, mob.getBoundingBox().inflate(12), a -> a != mob && a.getType() == mob.getType()))
            {
                final Jagd j = art.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal).filter(Jagd.class::isInstance).map(Jagd.class::cast)
                        .filter(x -> x.jagd == jagd).findFirst().orElse(null);
                if (j != null && j.opfer == null)
                {
                    j.bereit();
                }
            }
            return true;
        }

        @Override
        public void start()
        {
            dauer = 0;
            schlag = 10;
            frisst = 0;
            schleicht = pirscht && mob.distanceToSqr(opfer) > SPRUNGWEITE * SPRUNGWEITE;
            mob.setAggressive(!schleicht);
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public boolean canContinueToUse()
        {
            if (opfer == null || !kann())
            {
                return false;
            }
            return frisst > 0 || !verborgen(opfer) && dauer < (lauert ? LAUER_AUSDAUER : schleicht ? 2 * AUSDAUER : AUSDAUER) && opfer.isAlive() && (jagd || !angeschlagen(opfer) && !angeschlagen(mob)) && mob.distanceToSqr(opfer) < 28 * 28;
        }

        @Override
        public void tick()
        {
            if (frisst > 0)
            {
                frisst--;
                Lebensweise.setze(mob, Lebensweise.Tun.FRISST);
                if (frisst % 14 == 0)
                {
                    mob.playSound(SoundEvents.GENERIC_EAT, 0.5f, 0.8f + mob.getRandom().nextFloat() * 0.3f);
                }
                return;
            }
            dauer++;
            mob.getLookControl().setLookAt(opfer, 30, 30);
            if (schleicht && (mob.distanceToSqr(opfer) < SPRUNGWEITE * SPRUNGWEITE || opfer.getNavigation().isInProgress() && ziel(opfer, Scheu.class) instanceof Scheu s && s.vor == mob))
            {
                // Nah genug, oder sie hat ihn bemerkt: Jetzt gilt es
                schleicht = false;
                dauer = 1;
                mob.setAggressive(true);
            }
            if (dauer % 5 == 1)
            {
                mob.getNavigation().moveTo(opfer, schleicht ? 0.7 : jagd ? 1.35 : 1.15);
            }
            if (--schlag > 0 || !reicht() || !mob.getSensing().hasLineOfSight(opfer))
            {
                return;
            }
            schlag = 20;
            final boolean kraeftig = mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE);
            if (kraeftig)
            {
                mob.swing(InteractionHand.MAIN_HAND);
            }
            opfer.hurt(mob.damageSources().mobAttack(mob), Math.max(2, kraeftig ? (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0));
            if (!jagd && angeschlagen(opfer))
            {
                trennen(mob, opfer);
            }
            else if (!opfer.isAlive())
            {
                mob.getNavigation().stop();
                frisst = jagd ? 60 : 0;
                mob.heal(jagd ? 4 : 0);
            }
        }

        /** Im Russ verschwunden, vergraben oder als Pilz getarnt. */
        private boolean verborgen(final Mob e)
        {
            return e instanceof Getarnt g && g.getarnt() || Russwolke.verbirgt(mob, e);
        }

        /** Im Wasser auch nach oben und unten: Sonst schwimmt ein Fisch dicht ueber seinem Jaeger unbehelligt davon. */
        private boolean reicht()
        {
            return mob.isWithinMeleeAttackRange(opfer) || mob.isInWater() && opfer.isInWater() && mob.getBoundingBox().inflate(0.9).intersects(opfer.getBoundingBox());
        }

        @Override
        public void stop()
        {
            mob.setAggressive(false);
            mob.getNavigation().stop();
            schleicht = false;
            Lebensweise.setze(mob, Lebensweise.Tun.NICHTS);
            final boolean erlegt = opfer != null && !opfer.isAlive();
            naechste = mob.tickCount + (lauert ? (erlegt ? LAUER_SATT : 200) + mob.getRandom().nextInt(LAUER_SATT / 4)
                    : (erlegt ? SATT : jagd ? 1200 : 3000) + mob.getRandom().nextInt(SATT / 2));
            if (!jagd && opfer != null && opfer.getTarget() == mob && mob.getTarget() != opfer)
            {
                Ziele.vergessen(opfer);
            }
            opfer = null;
        }
    }

    // ---------------------------------------------------------------- Flucht

    /** Laeuft vor Jaegern davon, die es auf seine Art abgesehen haben, und nach einem verlorenen Streit vor dem Rivalen. */
    static final class Scheu extends Goal
    {
        private final PathfinderMob mob;
        private Mob vor;
        private Mob gewinner;
        private int bis;

        Scheu(final PathfinderMob mob)
        {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        void weicht(final Mob sieger)
        {
            gewinner = sieger;
            bis = mob.tickCount + 200;
        }

        private boolean gefaehrlich(final Mob j)
        {
            if (j == mob || !frei(j))
            {
                return false;
            }
            if (!mob.getType().is(tag("beute", j.getType())))
            {
                // Vor den getriebenen Feindlichen weicht im Kataklysmus alles Uebrige
                return Aufruhr.kataklysmus(mob) != null && !Aufruhr.getrieben(mob) && Aufruhr.getrieben(j) && Aufruhr.feindlich(j)
                        && mob.distanceToSqr(j) < ALARM * ALARM && mob.getSensing().hasLineOfSight(j);
            }
            // Unter demselben Dach herrscht Waffenruhe: Wer selbst Schutz sucht, jagt nicht
            if (Aufruhr.kataklysmus(j) != null && !Aufruhr.getrieben(j))
            {
                return false;
            }
            // Einen schlafenden fuerchtet niemand, einen lauernden oder schleichenden bemerkt sie erst spaet
            if (Lebensweise.schlaeft(j))
            {
                return false;
            }
            final double weit = schleicht(j) || Lebensweise.hat(j, "lauert") ? HEIMLICH : jagt(j) ? ALARM : SCHEU;
            return mob.distanceToSqr(j) < weit * weit && mob.getSensing().hasLineOfSight(j);
        }

        private static boolean schleicht(final Mob j)
        {
            return j.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && g.getGoal() instanceof Jagd x && x.schleicht);
        }

        private static boolean jagt(final Mob j)
        {
            return j.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && g.getGoal() instanceof Jagd x && x.jagd && x.frisst == 0);
        }

        @Override
        public boolean canUse()
        {
            if (gewinner != null && (mob.tickCount > bis || !gewinner.isAlive()))
            {
                gewinner = null;
            }
            if (mob.getRandom().nextInt(reducedTickDelay(8)) != 0 || !frei(mob) || mob.getTarget() != null)
            {
                return false;
            }
            vor = gewinner != null ? gewinner
                    : mob.level().getEntitiesOfClass(PathfinderMob.class, mob.getBoundingBox().inflate(ALARM, 5, ALARM), j -> j instanceof FremdWesen && gefaehrlich(j))
                            .stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
            return vor != null && laufe();
        }

        private boolean laufe()
        {
            final Vec3 p = DefaultRandomPos.getPosAway(mob, 14, 6, vor.position());
            return p != null && vor.distanceToSqr(p) > vor.distanceToSqr(mob) && mob.getNavigation().moveTo(p.x, p.y, p.z, 1.5);
        }

        @Override
        public boolean canContinueToUse()
        {
            return vor != null && vor.isAlive() && !mob.getNavigation().isDone();
        }

        @Override
        public void stop()
        {
            vor = null;
        }
    }

    // ---------------------------------------------------------------- Geselligkeit

    /** Geht von Zeit zu Zeit zu einem Freund, beide sehen sich an. Verspielte jagen danach im Wechsel hintereinander her. */
    static final class Gesellig extends Goal
    {
        private static final int BESUCH = 100;
        private static final int SPIEL = 160;
        private final PathfinderMob mob;
        private final TagKey<EntityType<?>> freunde;
        private Mob freund;
        private int naechste;
        private int da;
        private int dauer;
        private boolean faengt;
        private boolean spielt;

        Gesellig(final PathfinderMob mob)
        {
            this.mob = mob;
            freunde = tag("freunde", mob.getType());
            naechste = 200 + mob.getRandom().nextInt(1200);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        void bereit()
        {
            naechste = 0;
        }

        private boolean kann()
        {
            return mob.getTarget() == null && !mob.isLeashed() && !mob.isPassenger() && !mob.isVehicle() && !Lebensweise.schlaeft(mob)
                    && !(mob instanceof TamableAnimal t && t.isOrderedToSit());
        }

        @Override
        public boolean canUse()
        {
            if (mob.tickCount < naechste || !kann())
            {
                return false;
            }
            naechste = mob.tickCount + 100;
            final Predicate<Mob> passt = e -> e != mob && e.isAlive() && e.getType().is(freunde) && e.getTarget() == null && !e.isInvisible() && !Lebensweise.schlaeft(e);
            final List<Mob> nah = mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(14, 5, 14), passt);
            if (nah.isEmpty())
            {
                return false;
            }
            freund = nah.get(mob.getRandom().nextInt(nah.size()));
            spielt = mob.getType().is(VERSPIELT) && freund.getType().is(VERSPIELT);
            return mob.getNavigation().moveTo(freund, 1.0);
        }

        @Override
        public void start()
        {
            da = 0;
            dauer = 0;
            faengt = true;
        }

        @Override
        public boolean canContinueToUse()
        {
            return freund != null && freund.isAlive() && kann() && dauer < 500 && da < BESUCH + (spielt ? SPIEL : 0) && mob.distanceToSqr(freund) < 20 * 20;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            dauer++;
            final double nah = 2.2 + (mob.getBbWidth() + freund.getBbWidth()) / 2;
            if (da >= BESUCH)
            {
                da++;
                spiele(nah);
                return;
            }
            mob.getLookControl().setLookAt(freund, 30, 30);
            if (mob.distanceToSqr(freund) > nah * nah)
            {
                if (dauer % 10 == 0)
                {
                    mob.getNavigation().moveTo(freund, 1.0);
                }
                return;
            }
            mob.getNavigation().stop();
            if (freund.getNavigation().isDone())
            {
                freund.getLookControl().setLookAt(mob, 20, 20);
            }
            da++;
            if (da == 20)
            {
                mob.playAmbientSound();
            }
            else if (da == 50 && mob.getRandom().nextBoolean())
            {
                freund.playAmbientSound();
            }
            else if (da == 60 && spielt && mob.level() instanceof ServerLevel sl)
            {
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY() + mob.getBbHeight() + 0.2, mob.getZ(), 3, 0.2, 0.1, 0.2, 0);
            }
        }

        /** Fangen: Erst rennt er dem Freund nach, hat er ihn, rennt er selbst davon. */
        private void spiele(final double nah)
        {
            if (faengt)
            {
                if (da % 30 == 1)
                {
                    laufWeg(freund, mob);
                }
                if (da % 5 == 0)
                {
                    mob.getNavigation().moveTo(freund, 1.35);
                }
                if (da > BESUCH + 20 && mob.distanceToSqr(freund) < nah * nah)
                {
                    faengt = false;
                    mob.getJumpControl().jump();
                    laufWeg(mob, freund);
                }
            }
            else if (da % 5 == 0)
            {
                freund.getNavigation().moveTo(mob, 1.35);
                if (mob.getNavigation().isDone())
                {
                    faengt = true;
                }
            }
        }

        private static void laufWeg(final Mob wer, final Mob vor)
        {
            if (wer instanceof PathfinderMob p && p.getTarget() == null && !(p instanceof TamableAnimal t && t.isOrderedToSit()))
            {
                final Vec3 ort = DefaultRandomPos.getPosAway(p, 8, 4, vor.position());
                if (ort != null)
                {
                    p.getNavigation().moveTo(ort.x, ort.y, ort.z, 1.4);
                }
            }
        }

        @Override
        public void stop()
        {
            mob.getNavigation().stop();
            naechste = mob.tickCount + 1200 + mob.getRandom().nextInt(2400);
            freund = null;
        }
    }

    // ---------------------------------------------------------------- Fuer Tests

    /** Alle Triebe sofort bereit. */
    public static void wecke(final Mob m)
    {
        m.goalSelector.getAvailableGoals().forEach(g -> {
            if (g.getGoal() instanceof Jagd j)
            {
                j.bereit();
            }
            else if (g.getGoal() instanceof Gesellig b)
            {
                b.bereit();
            }
        });
    }
}
