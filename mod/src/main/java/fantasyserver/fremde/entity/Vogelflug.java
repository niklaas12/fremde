package fantasyserver.fremde.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.HoverRandomPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Flug der kleinen Flieger: Kraehen, Elstern, Eulen ({@link Steuerung}, {@link Umherfliegen}, {@link Davonfliegen}) und Falter, Motten,
 * Hummeln ({@link Flattern}, {@link Umherflattern}).
 * <p>
 * Die Steuerung von Vanilla ({@code FlyingMoveControl}) schaltet am Ende jedes Wegs die Schwerkraft voll ein: Die Voegel fielen dann wie Steine
 * zu Boden, die Falter schon beim Erscheinen. Hier gleitet ein Vogel ohne Ziel sacht hinab, und er fliegt von Sitzplatz zu Sitzplatz, am
 * liebsten auf Baeume, Zaeune und Daecher. Alle Zahlen sind Startwerte.
 */
public final class Vogelflug
{
    /** Bloecke je Tick im vollen Flug je 1,0 {@link Attributes#FLYING_SPEED}. */
    private static final double TEMPO_VOGEL = 0.75;
    private static final double TEMPO_FALTER = 0.36;
    /** Schneller sinkt kein Vogel, der gerade kein Ziel hat (Bloecke je Tick). */
    public static final double GLEITEN = 0.12;
    /** Hoeher ueber dem Boden halten sich Falter nicht auf. */
    private static final int FALTER_HOCH = 4;
    /** Ab so viel Tiefe ringsum gilt ein Platz als Erhoehung (vier Seiten, je bis zu vier Bloecke). */
    public static final int ERHOEHT = 5;

    private Vogelflug()
    {
    }

    // ---------------------------------------------------------------- Steuerung

    /** Fliegt in weichen Boegen, bremst vor dem Ziel, geht kurze Wege am Boden zu Fuss und gleitet ohne Ziel hinab. */
    static class Steuerung extends MoveControl
    {
        Steuerung(final Mob mob)
        {
            super(mob);
        }

        /** Ende des ganzen Wegs, nicht nur der naechste Block. */
        private Vec3 ende()
        {
            final Path weg = mob.getNavigation().getPath();
            return weg == null || weg.isDone() ? new Vec3(wantedX, wantedY, wantedZ) : Vec3.atBottomCenterOf(weg.getTarget());
        }

        @Override
        public void tick()
        {
            if (operation != Operation.MOVE_TO)
            {
                mob.setNoGravity(false);
                mob.setYya(0);
                mob.setZza(0);
                final Vec3 v = mob.getDeltaMovement();
                if (!mob.onGround() && v.y < -GLEITEN)
                {
                    mob.setDeltaMovement(v.x, -GLEITEN, v.z);
                }
                return;
            }
            final Vec3 ende = ende();
            if (mob.onGround() && Math.abs(ende.y - mob.getY()) < 0.6 && mob.distanceToSqr(ende) < 3.5 * 3.5)
            {
                mob.setNoGravity(false);
                super.tick();
                return;
            }
            operation = Operation.WAIT;
            fliege(mob, new Vec3(wantedX, wantedY, wantedZ), ende, speedModifier * mob.getAttributeValue(Attributes.FLYING_SPEED) * TEMPO_VOGEL, 0.3, 14f, Vec3.ZERO);
        }
    }

    /** Falter: ohne Schwerkraft, taumelnd. Ohne Ziel bleiben sie flatternd in Bodennaehe in der Luft. */
    static class Flattern extends MoveControl
    {
        Flattern(final Mob mob)
        {
            super(mob);
        }

        /** Auf und ab, dazu seitliches Taumeln, bei jedem Falter in eigenem Takt. */
        private Vec3 taumeln()
        {
            final double t = mob.tickCount + mob.getId() * 7.3;
            return new Vec3(Math.sin(t * 0.31) * 0.035, Math.sin(t * 0.55) * 0.05, Math.cos(t * 0.23) * 0.035);
        }

        @Override
        public void tick()
        {
            mob.setNoGravity(true);
            if (operation == Operation.MOVE_TO)
            {
                operation = Operation.WAIT;
                final Vec3 ziel = new Vec3(wantedX, wantedY, wantedZ);
                fliege(mob, ziel, ziel, speedModifier * mob.getAttributeValue(Attributes.FLYING_SPEED) * TEMPO_FALTER, 0.25, 20f, taumeln());
                return;
            }
            mob.setYya(0);
            mob.setZza(0);
            double hoch = 0;
            final int boden = boden(mob);
            if (boden == 0 || mob.isInWater())
            {
                hoch = 0.05;
            }
            else if (boden > FALTER_HOCH)
            {
                hoch = -0.06;
            }
            mob.setDeltaMovement(mob.getDeltaMovement().lerp(taumeln().add(0, hoch, 0), 0.25));
        }

        /** Freie Bloecke unter ihm, hoechstens {@link #FALTER_HOCH} + 1. */
        private static int boden(final Mob mob)
        {
            final BlockPos.MutableBlockPos p = mob.blockPosition().mutable();
            for (int i = 0; i <= FALTER_HOCH; i++)
            {
                p.move(Direction.DOWN);
                if (!mob.level().getBlockState(p).getCollisionShape(mob.level(), p).isEmpty() || !mob.level().getFluidState(p).isEmpty())
                {
                    return i;
                }
            }
            return FALTER_HOCH + 1;
        }
    }

    private static void fliege(final Mob mob, final Vec3 ziel, final Vec3 ende, final double tempo, final double zug, final float drehung, final Vec3 dazu)
    {
        mob.setNoGravity(true);
        mob.setYya(0);
        mob.setZza(0);
        final Vec3 hin = ziel.subtract(mob.position());
        final double weit = hin.length();
        if (weit < 0.05)
        {
            mob.setDeltaMovement(mob.getDeltaMovement().scale(0.6));
            return;
        }
        final double schnell = Math.min(tempo, 0.06 + 0.2 * Math.sqrt(mob.distanceToSqr(ende)));
        Vec3 v = mob.getDeltaMovement().lerp(hin.scale(schnell / weit).add(dazu), zug);
        if (mob.onGround() && hin.y > -0.2)
        {
            v = v.add(0, 0.18, 0);
        }
        else if (mob.horizontalCollision && hin.y > -1)
        {
            v = v.add(0, 0.08, 0);
        }
        mob.setDeltaMovement(v);
        if (hin.x * hin.x + hin.z * hin.z > 0.04)
        {
            mob.setYRot(Mth.approachDegrees(mob.getYRot(), (float) (Mth.atan2(hin.z, hin.x) * Mth.RAD_TO_DEG) - 90f, drehung));
        }
        mob.setXRot(Mth.approachDegrees(mob.getXRot(), Mth.clamp((float) (-v.y * 90), -30f, 30f), 6f));
        mob.setSpeed((float) tempo);
    }

    // ---------------------------------------------------------------- Sitzplaetze

    /** Ein Landeplatz: Stelle der Fuesse und wie frei er steht. */
    public record Sitzplatz(Vec3 ort, int frei)
    {
        public boolean erhoeht()
        {
            return frei >= ERHOEHT;
        }
    }

    /** Der Platz auf dem obersten festen Block dieser Saeule, von {@code hoch} bis {@code tief}, oder null. */
    static Sitzplatz platz(final Level level, final int x, final int z, final int hoch, final int tief)
    {
        if (!level.hasChunk(x >> 4, z >> 4))
        {
            return null;
        }
        final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, hoch, z);
        // Beginnt die Saeule in einer Decke, dann erst darunter
        for (int i = 0; i < 7 && !frei(level, p); i++)
        {
            p.move(Direction.DOWN);
        }
        if (!frei(level, p) || !frei(level, p.above()) && !frei(level, p.below()))
        {
            return null;
        }
        while (p.getY() > tief)
        {
            p.move(Direction.DOWN);
            final BlockState s = level.getBlockState(p);
            if (!s.getFluidState().isEmpty() || s.is(Blocks.CACTUS) || s.is(Blocks.MAGMA_BLOCK) || s.is(BlockTags.CAMPFIRES) || s.is(BlockTags.FIRE)
                    || s.is(Blocks.POWDER_SNOW) || s.is(Blocks.COBWEB))
            {
                return null;
            }
            final double oben = s.getCollisionShape(level, p).max(Direction.Axis.Y, 0.5, 0.5);
            if (oben > 0)
            {
                return new Sitzplatz(new Vec3(x + 0.5, p.getY() + oben, z + 0.5), freiheit(level, p));
            }
        }
        return null;
    }

    private static boolean frei(final Level level, final BlockPos p)
    {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getFluidState(p).isEmpty();
    }

    /** Wie tief es an den vier Seiten hinabgeht, zwei Bloecke daneben gemessen (0 bis 16). */
    private static int freiheit(final Level level, final BlockPos unten)
    {
        int n = 0;
        for (final Direction d : Direction.Plane.HORIZONTAL)
        {
            if (!frei(level, unten.relative(d).above()))
            {
                // Dahinter liegt eine Wand: Was jenseits davon ist, macht den Platz nicht hoeher
                continue;
            }
            final BlockPos.MutableBlockPos q = unten.relative(d, 2).mutable();
            for (int i = 0; i < 4 && frei(level, q); i++)
            {
                n++;
                q.move(Direction.DOWN);
            }
        }
        return n;
    }

    /** Saeulen, die ihre Nachbarn zwei Bloecke weiter an mindestens zwei Seiten um zwei Bloecke ueberragen, in zufaelliger Folge. */
    private static List<BlockPos> spitzen(final Level level, final Mob vogel, final int weite)
    {
        final int n = 2 * weite + 5;
        final int[][] hoch = new int[n][n];
        for (int x = 0; x < n; x++)
        {
            for (int z = 0; z < n; z++)
            {
                final int bx = vogel.getBlockX() + x - weite - 2;
                final int bz = vogel.getBlockZ() + z - weite - 2;
                hoch[x][z] = level.hasChunk(bx >> 4, bz >> 4) ? level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz) : Integer.MAX_VALUE / 2;
            }
        }
        final List<BlockPos> aus = new ArrayList<>();
        for (int x = 2; x < n - 2; x++)
        {
            for (int z = 2; z < n - 2; z++)
            {
                final int h = hoch[x][z] - 2;
                final int seiten = (h >= hoch[x - 2][z] ? 1 : 0) + (h >= hoch[x + 2][z] ? 1 : 0) + (h >= hoch[x][z - 2] ? 1 : 0) + (h >= hoch[x][z + 2] ? 1 : 0);
                if (seiten >= 2 && Math.abs(h - vogel.getBlockY()) <= 14)
                {
                    aus.add(new BlockPos(vogel.getBlockX() + x - weite - 2, 0, vogel.getBlockZ() + z - weite - 2));
                }
            }
        }
        Collections.shuffle(aus, new Random(vogel.getRandom().nextLong()));
        return aus;
    }

    /**
     * Sucht Landeplaetze in der Umgebung, die besten zuerst: hoch und frei stehende vor ebenem Boden.
     *
     * @param fern wer gemieden wird, oder null
     * @param mindestens so weit ist der Platz mindestens entfernt, von {@code fern} oder sonst vom Vogel
     */
    public static List<Sitzplatz> suche(final Mob vogel, final int weite, final Vec3 fern, final double mindestens, final boolean boden)
    {
        final Level level = vogel.level();
        final RandomSource zufall = vogel.getRandom();
        final Vec3 von = fern == null ? vogel.position() : fern;
        final List<Sitzplatz> plaetze = new ArrayList<>();
        final List<Double> wert = new ArrayList<>();
        boolean gefunden = false;
        final boolean dach = level.getHeight(Heightmap.Types.MOTION_BLOCKING, vogel.getBlockX(), vogel.getBlockZ()) > vogel.getBlockY() + 1;
        // Im Freien zeigt die Hoehenkarte sofort jeden Baum und jeden Zaunpfahl. Unter einem Dach muss er laenger probieren
        final List<BlockPos> spitzen = dach || boden ? List.of() : spitzen(level, vogel, weite);
        for (int i = 0; i < 400 && (i < 80 || dach && !boden && !gefunden); i++)
        {
            final boolean spitze = i < 40 && i < spitzen.size();
            final int x = spitze ? spitzen.get(i).getX() : vogel.getBlockX() + zufall.nextInt(2 * weite + 1) - weite;
            final int z = spitze ? spitzen.get(i).getZ() : vogel.getBlockZ() + zufall.nextInt(2 * weite + 1) - weite;
            if (!level.hasChunk(x >> 4, z >> 4))
            {
                continue;
            }
            // Im Freien von oben (Baumkronen, Daecher), unter einer Decke von etwas ueber dem Vogel
            final int oben = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            final int hoch = !dach && oben <= vogel.getBlockY() + 14 ? Math.max(oben, vogel.getBlockY() - 12) + 1 : vogel.getBlockY() + 8;
            final Sitzplatz s = platz(level, x, z, hoch, vogel.getBlockY() - 14);
            if (s == null || s.ort.distanceToSqr(von) < mindestens * mindestens)
            {
                continue;
            }
            gefunden |= s.erhoeht();
            final BlockState worauf = level.getBlockState(BlockPos.containing(s.ort.x, s.ort.y - 0.6, s.ort.z));
            final boolean ast = worauf.is(BlockTags.LEAVES) || worauf.is(BlockTags.LOGS) || worauf.is(BlockTags.FENCES) || worauf.is(BlockTags.WALLS);
            final double w = (boden ? -s.frei : s.frei + (ast ? 4 : 0)) + zufall.nextDouble() * 4 - 0.15 * Math.sqrt(vogel.distanceToSqr(s.ort));
            int stelle = 0;
            while (stelle < wert.size() && wert.get(stelle) > w)
            {
                stelle++;
            }
            wert.add(stelle, w);
            plaetze.add(stelle, s);
        }
        return plaetze;
    }

    // ---------------------------------------------------------------- Ziele

    /** Ein Flug ueber Zwischenpunkte zu einem Landeplatz, dort von oben herab. */
    private abstract static class Flug extends Goal
    {
        protected final PathfinderMob vogel;
        private final Deque<Vec3> punkte = new ArrayDeque<>();
        private Sitzplatz platz;
        private int geduld;
        private int neuerWeg;
        private boolean landet;

        Flug(final PathfinderMob vogel)
        {
            this.vogel = vogel;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
            // Wege durch die Luft verzweigen sich in drei Richtungen: Mit der ueblichen Grenze bricht die Suche ab, bevor sie oben ankommt
            vogel.getNavigation().setMaxVisitedNodesMultiplier(5f);
        }

        protected boolean kann()
        {
            return vogel.getTarget() == null && !vogel.isPassenger() && !vogel.isLeashed();
        }

        protected abstract double tempo();

        /** Nimmt den ersten erreichbaren der besten Plaetze. Geprueft wird die Stelle darueber: Ueber Zaeune findet Vanilla keinen Weg. */
        protected boolean waehle(final List<Sitzplatz> plaetze, final int zwischen)
        {
            platz = null;
            for (final Sitzplatz s : plaetze.subList(0, Math.min(5, plaetze.size())))
            {
                final Path weg = vogel.getNavigation().createPath(BlockPos.containing(s.ort.add(0, 1.1, 0)), 1);
                if (weg != null && weg.canReach())
                {
                    platz = s;
                    break;
                }
            }
            punkte.clear();
            for (int i = 0; platz != null && i < zwischen; i++)
            {
                final Vec3 p = HoverRandomPos.getPos(vogel, 12, 7, vogel.getRandom().nextDouble() - 0.5, vogel.getRandom().nextDouble() - 0.5, Mth.PI, 7, 4);
                if (p != null)
                {
                    punkte.add(p);
                }
            }
            return platz != null;
        }

        @Override
        public void start()
        {
            geduld = 200 + 100 * punkte.size();
            neuerWeg = 0;
            landet = false;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public boolean canContinueToUse()
        {
            return platz != null && geduld > 0 && kann();
        }

        @Override
        public void tick()
        {
            if (platz == null)
            {
                return;
            }
            geduld--;
            if (landet)
            {
                vogel.getMoveControl().setWantedPosition(platz.ort.x, platz.ort.y - 0.3, platz.ort.z, 0.6);
                if (vogel.onGround())
                {
                    platz = null;
                }
                return;
            }
            final Vec3 p = punkte.isEmpty() ? platz.ort.add(0, 1, 0) : punkte.peek();
            if (vogel.position().distanceToSqr(p) < (punkte.isEmpty() ? 1.2 : 4))
            {
                vogel.getNavigation().stop();
                neuerWeg = 0;
                if (punkte.isEmpty())
                {
                    landet = true;
                    geduld = 60;
                }
                else
                {
                    punkte.poll();
                }
                return;
            }
            if (--neuerWeg <= 0)
            {
                neuerWeg = 20;
                final Path weg = vogel.getNavigation().createPath(p.x, p.y, p.z, 1);
                final boolean fliegt = vogel.getNavigation().moveTo(weg, tempo());
                if (!punkte.isEmpty() && (!fliegt || !weg.canReach()))
                {
                    // Ein Zwischenpunkt ueber der Decke oder hinter einer Wand: gleich weiter zum naechsten
                    punkte.poll();
                    vogel.getNavigation().stop();
                    neuerWeg = 0;
                    return;
                }
            }
            if (vogel.getNavigation().isDone() && vogel.position().distanceToSqr(p) < 4 * 4)
            {
                // Der Weg endet oft einen Block neben dem Ziel. Das letzte Stueck geradeaus, sonst sackt er ab und setzt immer neu an
                vogel.getMoveControl().setWantedPosition(p.x, p.y, p.z, tempo());
            }
        }

        @Override
        public void stop()
        {
            platz = null;
            vogel.getNavigation().stop();
        }
    }

    /** Fliegt von Zeit zu Zeit zum naechsten Sitzplatz, manchmal mit einer Runde durch die Luft. */
    static class Umherfliegen extends Flug
    {
        private final double boden;
        private final BooleanSupplier traege;
        private int naechster;

        /**
         * @param boden Anteil der Fluege, die am Boden enden (Kraehen suchen dort Futter)
         * @param traege ob er gerade ruht und nur selten auffliegt
         */
        Umherfliegen(final PathfinderMob vogel, final double boden, final BooleanSupplier traege)
        {
            super(vogel);
            this.boden = boden;
            this.traege = traege;
            naechster = 20 + vogel.getRandom().nextInt(60);
        }

        @Override
        protected double tempo()
        {
            return 1.0;
        }

        @Override
        public boolean canUse()
        {
            if (vogel.tickCount < naechster || !kann())
            {
                return false;
            }
            naechster = vogel.tickCount + 60;
            final boolean unten = vogel.getRandom().nextDouble() < boden && !traege.getAsBoolean();
            return waehle(suche(vogel, 14, null, 4, unten), vogel.getRandom().nextInt(3) == 0 ? 1 + vogel.getRandom().nextInt(2) : 0);
        }

        @Override
        public void stop()
        {
            super.stop();
            final int pause = 120 + vogel.getRandom().nextInt(300);
            // Lange ruht er nur auf einem guten Platz. Am Boden sucht er bald weiter
            final boolean traege = this.traege.getAsBoolean();
            final Sitzplatz hier = traege && vogel.onGround()
                    ? platz(vogel.level(), vogel.getBlockX(), vogel.getBlockZ(), Mth.floor(vogel.getY() + 0.5) + 1, vogel.getBlockY() - 2) : null;
            naechster = vogel.tickCount + (!traege ? pause : hier != null && hier.erhoeht() ? pause * 4 : 60);
        }
    }

    /** Fliegt vor einer Gefahr auf und davon, auf einen Sitzplatz in sicherer Entfernung. */
    static class Davonfliegen extends Flug
    {
        private final Supplier<? extends LivingEntity> gefahr;
        private final double weit;
        private int naechster;

        /**
         * @param gefahr wer ihn gerade aufscheucht, oder null
         * @param weit so weit von der Gefahr entfernt landet er mindestens
         */
        Davonfliegen(final PathfinderMob vogel, final double weit, final Supplier<? extends LivingEntity> gefahr)
        {
            super(vogel);
            this.weit = weit;
            this.gefahr = gefahr;
        }

        @Override
        protected double tempo()
        {
            return 1.4;
        }

        @Override
        public boolean canUse()
        {
            if (vogel.tickCount < naechster || !kann())
            {
                return false;
            }
            naechster = vogel.tickCount + 5;
            final LivingEntity wer = gefahr.get();
            return wer != null && waehle(suche(vogel, (int) weit + 6, wer.position(), weit, false).stream()
                    .sorted(Comparator.comparingInt(s -> richtung(s, wer))).toList(), 0);
        }

        /** Erst die Plaetze, zu denen er nicht an der Gefahr vorbei muss. */
        private int richtung(final Sitzplatz s, final LivingEntity wer)
        {
            return s.ort.subtract(vogel.position()).dot(vogel.position().subtract(wer.position())) >= 0 ? 0 : 1;
        }
    }

    /** Falter und Hummeln ruhen kaum: Kurz schweben, dann zur naechsten Stelle dicht ueber dem Boden. */
    static class Umherflattern extends Goal
    {
        private final PathfinderMob falter;
        private final int ruhe;

        /** @param ruhe so viele Ticks schwebt er im Mittel auf der Stelle */
        Umherflattern(final PathfinderMob falter, final int ruhe)
        {
            this.falter = falter;
            this.ruhe = ruhe;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            if (falter.getTarget() != null || falter.isPassenger() || falter.getRandom().nextInt(reducedTickDelay(ruhe)) != 0)
            {
                return false;
            }
            final Vec3 blick = falter.getViewVector(0);
            final Vec3 p = HoverRandomPos.getPos(falter, 7, 4, blick.x, blick.z, Mth.PI * 0.75f, 3, 1);
            // HoverRandomPos weicht ueber festen Bloecken nach oben aus, unter einem Dach also bis aufs Dach
            if (p == null || p.y > falter.getY() + 3.5)
            {
                return false;
            }
            // Nie hoeher als ein paar Bloecke ueber dem Boden, sonst steigen sie von Mal zu Mal
            final BlockPos.MutableBlockPos unten = BlockPos.containing(p).mutable();
            double y = p.y;
            for (int i = 0; i < 12 && frei(falter.level(), unten.move(Direction.DOWN)); i++)
            {
                y = i >= FALTER_HOCH - 1 ? y - 1 : y;
            }
            return falter.getNavigation().moveTo(p.x, y, p.z, 1.0);
        }

        @Override
        public boolean canContinueToUse()
        {
            return !falter.getNavigation().isDone();
        }

        @Override
        public void stop()
        {
            falter.getNavigation().stop();
        }
    }
}
