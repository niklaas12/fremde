package fantasyserver.fremde.entity;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.wesen.Heimat;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Der Alltag der Wesen (docs/fremde/02-wesen.md, Abschnitt 1.7): grasen, trinken, schlafen, beisammenbleiben, in der Sonne liegen, vor Regen
 * unterschluepfen, im Meer auf- und absteigen, landen, wurzeln. Wer was tut, steht in Tags (werkzeuge/tagewerk.py): {@code fremde:lebensweise/<merkmal>} fuer
 * Wesen, {@code fremde:futter/von/<wesen>} fuer die Bloecke, die es abweidet. Die Jagd steht in {@link Beziehungen}.
 * <p>
 * Nichts davon veraendert Bloecke. Kampf, Flucht und Kataklysmen gehen immer vor. Alle Zeiten und Weiten sind Startwerte.
 */
public final class Lebensweise
{
    /** Was man ihm gerade ansieht. Wird an die Clients uebertragen, {@link Bewegung} zeigt die passende Haltung. */
    public enum Tun
    {
        NICHTS(null), FRISST("misc.fressen"), RUHT("misc.ruhen");

        public final String name;
        public final RawAnimation anim;

        Tun(final String name)
        {
            this.name = name;
            anim = name == null ? null : RawAnimation.begin().thenLoop(name);
        }
    }

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Fremde.MOD_ID);
    private static final Supplier<AttachmentType<Tun>> TUN = ATTACHMENTS.register("tun",
            () -> AttachmentType.builder(() -> Tun.NICHTS).sync(ByteBufCodecs.idMapper(i -> Tun.values()[Mth.clamp(i, 0, 2)], Tun::ordinal).cast()).build());

    /** Persistente Daten: Jemand hat es woanders hingebracht, es geht nicht mehr zurueck ({@link Heimkehr}). */
    public static final String UMGEZOGEN = "fremde_umgezogen";
    /** So nah weckt ein Spieler ein schlafendes Wesen, schleichend erst ganz nah. */
    public static final double WECKEN = 6;
    public static final double WECKEN_SCHLEICHEND = 2;
    /** So weit sucht es Wasser. */
    public static final int WASSER_WEITE = 14;
    /** Merkmal {@code schuebe}: So viele Ticks je Spieltag ruht es, und so heisst der gespeicherte Versatz. */
    public static final int SCHUB = 6000;
    public static final String RHYTHMUS = "fremde.rhythmus";
    /** Merkmal {@code waermt}: So weit sucht es einen Platz an der Lava. */
    private static final int WAERME_WEITE = 12;
    private static final double HERDE_WEIT = 24;
    private static final double HERDE_NAH = 8;

    private Lebensweise()
    {
    }

    public static void register(final IEventBus modBus)
    {
        ATTACHMENTS.register(modBus);
    }

    // ---------------------------------------------------------------- Zustand

    public static Tun tun(final net.minecraft.world.entity.Entity e)
    {
        return e.hasData(TUN) ? e.getData(TUN) : Tun.NICHTS;
    }

    static void setze(final Mob m, final Tun tun)
    {
        if (tun(m) != tun)
        {
            m.setData(TUN, tun);
        }
    }

    public static boolean schlaeft(final net.minecraft.world.entity.Entity e)
    {
        return tun(e) == Tun.RUHT;
    }

    static boolean hat(final Mob m, final String merkmal)
    {
        return m.getType().is(TagKey.create(Registries.ENTITY_TYPE, Fremde.id("lebensweise/" + merkmal)));
    }

    /** Hat es Zeit fuer seinen Alltag? Zahme Begleiter folgen ihrem Besitzer und richten sich nicht danach, zahme Herden und Reittiere schon. */
    static boolean kann(final Mob m)
    {
        return m.isAlive() && m.getTarget() == null && !m.isLeashed() && !m.isPassenger() && !m.isVehicle() && !m.isNoAi()
                && !(m instanceof TamableAnimal t && t.isTame()) && !(m instanceof SeltenesWesen s && s.zahm()) && !Fremdfuerst.istGefolge(m)
                && (m.getLastHurtByMob() == null || m.tickCount - m.getLastHurtByMobTimestamp() > 200) && Aufruhr.kataklysmus(m) == null;
    }

    /** Seine Schlafenszeit, je Wesen um bis zu 40 Sekunden versetzt. */
    public static boolean ruhezeit(final Mob m)
    {
        if (hat(m, "schuebe"))
        {
            return Math.floorMod(m.level().getGameTime() + versatz(m), 24000) < SCHUB;
        }
        if (m.level().dimensionType().hasFixedTime())
        {
            return false;
        }
        final long zeit = Math.floorMod(m.level().getDayTime() - Math.floorMod(m.getUUID().hashCode(), 800), 24000);
        return hat(m, "nachts") && zeit > 13000 && zeit < 22800 || hat(m, "tags") && zeit > 800 && zeit < 11800 || hat(m, "mittags") && zeit > 4500 && zeit < 8500;
    }

    /**
     * Wo es weder Tag noch Nacht gibt, ruht jede Gegend zu ihrer eigenen Zeit. Wer zu einer Herde stoesst, uebernimmt ihren Rhythmus und behaelt
     * ihn: Sonst schliefe eine wandernde Herde nicht mehr gemeinsam.
     */
    private static int versatz(final Mob m)
    {
        final var daten = m.getPersistentData();
        if (!daten.contains(RHYTHMUS))
        {
            final int hier = Math.floorMod(new net.minecraft.world.level.ChunkPos(m.blockPosition().getX() >> 7, m.blockPosition().getZ() >> 7).hashCode() * 31, 24) * 1000;
            daten.putInt(RHYTHMUS, m instanceof PathfinderMob p ? artgenossen(p, 16).stream().map(a -> a.getPersistentData()).filter(d -> d.contains(RHYTHMUS))
                    .mapToInt(d -> d.getInt(RHYTHMUS)).findFirst().orElse(hier) : hier);
        }
        return daten.getInt(RHYTHMUS);
    }

    // ---------------------------------------------------------------- Ereignisse

    /** Nach {@link Beziehungen#onJoin}. */
    public static void onJoin(final EntityJoinLevelEvent event)
    {
        if (event.getLevel().isClientSide() || !Config.LEBENSWEISE.get() || !(event.getEntity() instanceof PathfinderMob m) || !(m instanceof FremdWesen)
                || m instanceof Fremdfuerst || m instanceof Abkoemmling || m.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof Alltag))
        {
            return;
        }
        final TagKey<Block> futter = TagKey.create(Registries.BLOCK, Fremde.id("futter/von/" + BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath()));
        if (hat(m, "trinkt"))
        {
            m.goalSelector.addGoal(4, new Trinken(m));
        }
        if (hat(m, "steigt_nachts"))
        {
            m.goalSelector.addGoal(3, new Steigen(m));
        }
        if (hat(m, "herde"))
        {
            m.goalSelector.addGoal(5, new Herde(m));
        }
        if (hat(m, "rastet"))
        {
            m.goalSelector.addGoal(3, new Rasten(m));
        }
        else if (hat(m, "nachts") || hat(m, "tags") || hat(m, "mittags") || hat(m, "schuebe"))
        {
            m.goalSelector.addGoal(5, new Ruhen(m, false));
        }
        if (hat(m, "sonnt"))
        {
            m.goalSelector.addGoal(5, new Ruhen(m, true));
        }
        if (hat(m, "regenscheu") && m.getNavigation() instanceof GroundPathNavigation)
        {
            m.goalSelector.addGoal(5, new Aufruhr.Unterschlupf(m, Lebensweise::willInsTrockene));
        }
        if (hat(m, "wurzelt") || hat(m, "regenfroh"))
        {
            m.goalSelector.addGoal(4, new Wurzeln(m));
        }
        if (hat(m, "schattig") && m.getNavigation() instanceof GroundPathNavigation)
        {
            m.goalSelector.addGoal(5, new Aufruhr.Unterschlupf(m, Lebensweise::willInDenSchatten));
        }
        if (BuiltInRegistries.BLOCK.getTag(futter).map(t -> t.size() > 0).orElse(false))
        {
            m.goalSelector.addGoal(5, new Weiden(m, futter));
        }
        if (!fantasyserver.fremde.spawn.Spawner.eigenerSpawner(m) && !Heimat.von(m.getType()).isEmpty())
        {
            m.goalSelector.addGoal(5, new Heimkehr(m));
        }
    }

    private static boolean willInsTrockene(final Mob m)
    {
        return regnet(m) && kann(m) && !schlaeft(m);
    }

    private static boolean regnet(final Mob m)
    {
        return m.level().isRaining() && m.level().getBiome(m.blockPosition()).value().getPrecipitationAt(m.blockPosition()) != Biome.Precipitation.NONE;
    }

    /** Nur der Weg dorthin: Im Schatten angekommen, streift es wieder umher. */
    private static boolean willInDenSchatten(final Mob m)
    {
        return m.level().isDay() && !m.level().isRaining() && m.level().canSeeSky(m.blockPosition()) && kann(m);
    }

    /** Steht es gerade verwurzelt da? */
    public static boolean wurzelt(final Mob m)
    {
        return m.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && g.getGoal() instanceof Wurzeln);
    }

    /** Wer schlaeft, bemerkt Spieler erst aus der Naehe. Wer seine Artgenossen angreift, weckt alle. */
    public static void onZiel(final LivingChangeTargetEvent event)
    {
        if (event.getNewAboutToBeSetTarget() instanceof Player p && event.getEntity() instanceof Mob m && schlaeft(m) && m.getLastHurtByMob() != p && !stoert(p, m)
                && !(p.getLastHurtMob() != null && p.getLastHurtMob().getType() == m.getType() && p.tickCount - p.getLastHurtMobTimestamp() < 200))
        {
            event.setCanceled(true);
        }
    }

    private static boolean stoert(final Player p, final Mob m)
    {
        final double weit = p.isShiftKeyDown() ? WECKEN_SCHLEICHEND : WECKEN;
        return !p.isSpectator() && !p.isCreative() && p.isAlive() && p.distanceToSqr(m) < weit * weit;
    }

    private static List<? extends PathfinderMob> artgenossen(final PathfinderMob m, final double weit)
    {
        return m.level().getEntitiesOfClass(PathfinderMob.class, m.getBoundingBox().inflate(weit, 6, weit), a -> a != m && a.getType() == m.getType() && a.isAlive());
    }

    private static <T extends Goal> T ziel(final Mob m, final Class<T> art)
    {
        return m.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal).filter(art::isInstance).map(art::cast).findFirst().orElse(null);
    }

    /** Fuer Tests: alles sofort bereit. */
    public static void wecke(final Mob m)
    {
        m.goalSelector.getAvailableGoals().forEach(g -> {
            if (g.getGoal() instanceof Alltag a)
            {
                a.naechste = 0;
            }
        });
    }

    // ---------------------------------------------------------------- Goals

    /** Gemeinsames: laeuft hoechstens alle paar Sekunden an und nie waehrend Kampf, Flucht oder Kataklysmus. */
    abstract static class Alltag extends Goal
    {
        final PathfinderMob mob;
        int naechste;

        Alltag(final PathfinderMob mob, final int erst)
        {
            this.mob = mob;
            naechste = mob.tickCount + erst / 4 + mob.getRandom().nextInt(erst);
        }

        /** @return ob es jetzt an der Reihe ist. Danach fragt es erst nach {@code pause} Ticks wieder */
        boolean dran(final int pause)
        {
            if (mob.tickCount < naechste || !kann(mob))
            {
                return false;
            }
            spaeter(pause, pause);
            return true;
        }

        void spaeter(final int mindestens, final int zufall)
        {
            naechste = mob.tickCount + mindestens + mob.getRandom().nextInt(zufall);
        }

        void geh(final Vec3 ort, final double tempo)
        {
            mob.getNavigation().moveTo(ort.x, ort.y, ort.z, tempo);
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }
    }

    /** Senkt den Kopf, frisst eine Weile, geht ein paar Schritte und frisst weiter. */
    static final class Weiden extends Alltag
    {
        private final TagKey<Block> futter;
        private Vec3 ort;
        private BlockState bissen;
        private int rest;
        private boolean weiter;

        Weiden(final PathfinderMob mob, final TagKey<Block> futter)
        {
            super(mob, 400);
            this.futter = futter;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        /** Was hier waechst oder liegt: die Pflanze selbst oder der Boden darunter. */
        private BlockState futterBei(final BlockPos p)
        {
            final BlockState hier = mob.level().getBlockState(p);
            if (hier.is(futter))
            {
                return hier;
            }
            final BlockState unten = mob.level().getBlockState(p.below());
            return unten.is(futter) && hier.getCollisionShape(mob.level(), p).isEmpty() && hier.getFluidState().isEmpty() ? unten : null;
        }

        @Override
        public boolean canUse()
        {
            if (mob.tickCount < naechste || !mob.onGround() || mob.isInWater() || !dran(60) || ruhezeit(mob))
            {
                return false;
            }
            for (int i = 0; i < 6; i++)
            {
                final Vec3 p = DefaultRandomPos.getPos(mob, weiter ? 4 : 8, 3);
                if (p != null && futterBei(BlockPos.containing(p)) != null)
                {
                    ort = p;
                    return true;
                }
            }
            ort = mob.position();
            return futterBei(mob.blockPosition()) != null;
        }

        @Override
        public void start()
        {
            rest = 80 + mob.getRandom().nextInt(140);
            bissen = null;
            geh(ort, 0.8);
        }

        @Override
        public boolean canContinueToUse()
        {
            return rest > 0 && kann(mob) && !mob.isInWater();
        }

        @Override
        public void tick()
        {
            if (bissen == null)
            {
                if (!mob.getNavigation().isDone())
                {
                    return;
                }
                bissen = futterBei(mob.blockPosition());
                if (bissen == null)
                {
                    rest = 0;
                    return;
                }
                setze(mob, Tun.FRISST);
            }
            rest--;
            if (rest % 25 == 0 && mob.level() instanceof ServerLevel sl)
            {
                final Vec3 maul = mob.position().add(Vec3.directionFromRotation(0, mob.yBodyRot).scale(mob.getBbWidth() * 0.5 + 0.4));
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, bissen), maul.x, maul.y + 0.15, maul.z, 3, 0.1, 0.05, 0.1, 0.02);
                if (mob.getRandom().nextBoolean())
                {
                    mob.playSound(bissen.getSoundType(sl, mob.blockPosition(), mob).getStepSound(), 0.25f, 1.1f + mob.getRandom().nextFloat() * 0.3f);
                }
            }
        }

        @Override
        public void stop()
        {
            setze(mob, Tun.NICHTS);
            mob.getNavigation().stop();
            final boolean satt = rest <= 0 && bissen != null;
            if (satt)
            {
                mob.heal(1);
                if (mob instanceof AgeableMob a && a.isBaby())
                {
                    a.ageUp(30);
                }
            }
            weiter = satt && mob.getRandom().nextInt(10) < 7;
            spaeter(weiter ? 20 : 400, weiter ? 100 : 900);
        }
    }

    /** Geht ans Wasser (oder an einen Kessel) und trinkt. Die Herde kommt mit. */
    static final class Trinken extends Alltag
    {
        private BlockPos wasser;
        private Vec3 ufer;
        private int schluck;
        private int dauer;

        Trinken(final PathfinderMob mob)
        {
            super(mob, 5000);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        /** Wo es stehen kann, um hier zu trinken, oder null. */
        private BlockPos uferVon(final BlockPos p)
        {
            final Level l = mob.level();
            final BlockState s = l.getBlockState(p);
            final boolean kessel = s.is(Blocks.WATER_CAULDRON);
            if (!kessel && !(s.is(Blocks.WATER) && l.getBlockState(p.above()).isAir()))
            {
                return null;
            }
            BlockPos best = null;
            for (final Direction d : Direction.Plane.HORIZONTAL)
            {
                final BlockPos q = kessel ? p.relative(d) : p.relative(d).above();
                if (l.getBlockState(q).getCollisionShape(l, q).isEmpty() && l.getFluidState(q).isEmpty() && l.getBlockState(q.below()).isFaceSturdy(l, q.below(), Direction.UP)
                        && (best == null || q.distSqr(mob.blockPosition()) < best.distSqr(mob.blockPosition())))
                {
                    best = q;
                }
            }
            return best;
        }

        @Override
        public boolean canUse()
        {
            if (mob.tickCount < naechste || !mob.onGround() || mob.isInWater() || !dran(600) || ruhezeit(mob))
            {
                return false;
            }
            wasser = BlockPos.findClosestMatch(mob.blockPosition(), WASSER_WEITE, 4, p -> uferVon(p) != null).map(BlockPos::immutable).orElse(null);
            if (wasser == null)
            {
                return false;
            }
            final BlockPos u = uferVon(wasser);
            final Path weg = mob.getNavigation().createPath(u, 0);
            if (weg == null || !weg.canReach())
            {
                return false;
            }
            ufer = Vec3.atBottomCenterOf(u);
            return true;
        }

        @Override
        public void start()
        {
            schluck = 0;
            dauer = 0;
            geh(ufer, 0.95);
            if (hat(mob, "herde"))
            {
                for (final PathfinderMob a : artgenossen(mob, 10))
                {
                    final Trinken t = ziel(a, Trinken.class);
                    // Wer eben erst getrunken hat, bleibt
                    if (t != null && t.naechste - a.tickCount < 4000)
                    {
                        t.naechste = Math.min(t.naechste, a.tickCount + 10 + mob.getRandom().nextInt(50));
                    }
                }
            }
        }

        @Override
        public boolean canContinueToUse()
        {
            return schluck < 80 && dauer < 600 && kann(mob) && (schluck > 0 || !mob.getNavigation().isDone() || mob.position().distanceToSqr(ufer) < 4);
        }

        @Override
        public void tick()
        {
            dauer++;
            if (schluck == 0 && !mob.getNavigation().isDone())
            {
                return;
            }
            schluck++;
            final double x = wasser.getX() + 0.5 - mob.getX();
            final double z = wasser.getZ() + 0.5 - mob.getZ();
            mob.setYRot(Mth.approachDegrees(mob.getYRot(), (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90, 15));
            mob.yBodyRot = mob.getYRot();
            mob.yHeadRot = mob.getYRot();
            if (schluck == 8)
            {
                setze(mob, Tun.FRISST);
            }
            if (schluck % 20 == 0 && mob.level() instanceof ServerLevel sl)
            {
                mob.playSound(SoundEvents.GENERIC_DRINK, 0.25f, 0.8f + mob.getRandom().nextFloat() * 0.3f);
                sl.sendParticles(ParticleTypes.SPLASH, wasser.getX() + 0.5, wasser.getY() + 1, wasser.getZ() + 0.5, 3, 0.15, 0, 0.15, 0);
            }
        }

        @Override
        public void stop()
        {
            setze(mob, Tun.NICHTS);
            mob.getNavigation().stop();
            if (schluck >= 80)
            {
                mob.heal(1);
                spaeter(5000, 5000);
            }
        }
    }

    /**
     * Schlaeft zu seiner Zeit, gern unter einem Baum, oder liegt morgens in der Sonne. In einer Gruppe ab drei haelt eines Wache. Kommt
     * jemand zu nah, steht es auf und weckt die anderen.
     */
    static final class Ruhen extends Alltag
    {
        private final boolean sonne;
        private Vec3 platz;
        private boolean liegt;
        private boolean gestoert;
        private int rest;

        Ruhen(final PathfinderMob mob, final boolean sonne)
        {
            super(mob, sonne ? 1200 : 400);
            this.sonne = sonne;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean zeit()
        {
            if (!sonne)
            {
                return ruhezeit(mob);
            }
            final long t = mob.level().getDayTime() % 24000;
            return t > 500 && t < 4500 && !mob.level().isRaining() && !mob.level().dimensionType().hasFixedTime() && mob.level().dimensionType().hasSkyLight();
        }

        private boolean stoerung()
        {
            return mob instanceof FremdWesen f && f.wild() && mob.level().players().stream().anyMatch(p -> stoert(p, mob));
        }

        private boolean haeltWache()
        {
            if (!hat(mob, "herde"))
            {
                return false;
            }
            final List<? extends PathfinderMob> andere = artgenossen(mob, 10);
            return andere.size() >= 2 && !mob.isBaby() && andere.stream().allMatch(a -> a.isBaby() || a.getId() > mob.getId());
        }

        @Override
        public boolean canUse()
        {
            if (mob.tickCount < naechste || !mob.onGround() || mob.isInWater() || !dran(60) || !zeit() || stoerung() || !sonne && haeltWache())
            {
                return false;
            }
            platz = null;
            if (mob.level().canSeeSky(mob.blockPosition()) != sonne && mob.getNavigation() instanceof GroundPathNavigation)
            {
                for (int i = 0; i < 6 && platz == null; i++)
                {
                    final Vec3 p = DefaultRandomPos.getPos(mob, 8, 4);
                    platz = p != null && mob.level().canSeeSky(BlockPos.containing(p)) == sonne ? p : null;
                }
            }
            if (!sonne && hat(mob, "waermt") && !anLava(mob.blockPosition()))
            {
                for (int i = 0; i < 12 && (platz == null || !anLava(BlockPos.containing(platz))); i++)
                {
                    platz = DefaultRandomPos.getPos(mob, WAERME_WEITE, 5);
                }
                // Keine Lava in der Naehe: Dann eben hier
                platz = platz != null && anLava(BlockPos.containing(platz)) ? platz : null;
            }
            return platz != null || !sonne || mob.level().canSeeSky(mob.blockPosition());
        }

        /** Liegt Lava zwei Bloecke weiter und hoechstens zwei tiefer? */
        private boolean anLava(final BlockPos p)
        {
            for (final BlockPos q : BlockPos.betweenClosed(p.offset(-2, -2, -2), p.offset(2, 0, 2)))
            {
                if (mob.level().getFluidState(q).is(FluidTags.LAVA))
                {
                    return true;
                }
            }
            return false;
        }

        @Override
        public void start()
        {
            liegt = false;
            gestoert = false;
            rest = sonne ? 400 + mob.getRandom().nextInt(500) : Integer.MAX_VALUE;
            if (platz != null)
            {
                geh(platz, 0.8);
            }
            else
            {
                mob.getNavigation().stop();
            }
        }

        @Override
        public boolean canContinueToUse()
        {
            if (rest <= 0 || gestoert || !kann(mob) || mob.isInWater() || !mob.onGround() && liegt || mob.tickCount % 10 < 2 && !zeit())
            {
                return false;
            }
            gestoert = mob.tickCount % 10 < 2 && stoerung();
            return !gestoert;
        }

        @Override
        public void tick()
        {
            if (!liegt && mob.getNavigation().isDone())
            {
                liegt = true;
                setze(mob, Tun.RUHT);
            }
            if (liegt)
            {
                rest--;
                // Schlaeft leise
                mob.ambientSoundTime = -mob.getAmbientSoundInterval();
            }
        }

        @Override
        public void stop()
        {
            setze(mob, Tun.NICHTS);
            mob.getNavigation().stop();
            final boolean schreck = gestoert || mob.getLastHurtByMob() != null && mob.tickCount - mob.getLastHurtByMobTimestamp() < 20;
            spaeter(schreck ? 400 : sonne ? 3000 : 100, 200);
            if (schreck && liegt)
            {
                for (final PathfinderMob a : artgenossen(mob, 10))
                {
                    final Ruhen r = a.goalSelector.getAvailableGoals().stream().filter(WrappedGoal::isRunning).map(WrappedGoal::getGoal).filter(Ruhen.class::isInstance)
                            .map(Ruhen.class::cast).findFirst().orElse(null);
                    if (r != null)
                    {
                        // Nur diese Runde: Sie wecken nicht wieder andere
                        r.rest = 0;
                    }
                }
            }
            liegt = false;
        }
    }

    /** Fluginsekten: landen zu ihrer Ruhezeit und bei Regen, dann moeglichst unter einem Dach oder Blatt, und sitzen dort still. */
    static final class Rasten extends Alltag
    {
        private BlockPos platz;
        private int dauer;
        private boolean sitzt;
        private boolean gestoert;

        Rasten(final PathfinderMob mob)
        {
            super(mob, 100);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean zeit()
        {
            return ruhezeit(mob) || regnet(mob);
        }

        private boolean stoerung()
        {
            return mob instanceof FremdWesen f && f.wild() && mob.level().players().stream().anyMatch(p -> stoert(p, mob));
        }

        /** Der Boden, ein Blatt oder ein Dach unter dieser Stelle, oder null. */
        private BlockPos landeplatz(final BlockPos von)
        {
            final Level l = mob.level();
            final BlockPos.MutableBlockPos p = von.mutable();
            for (int i = 0; i < 12; i++, p.move(Direction.DOWN))
            {
                if (!l.getFluidState(p).isEmpty() || !l.getBlockState(p).getCollisionShape(l, p).isEmpty())
                {
                    return null;
                }
                final BlockPos unten = p.below();
                if (!l.getBlockState(unten).getCollisionShape(l, unten).isEmpty())
                {
                    return p.immutable();
                }
            }
            return null;
        }

        @Override
        public boolean canUse()
        {
            if (mob.tickCount < naechste || !dran(60) || !zeit() || stoerung())
            {
                return false;
            }
            final boolean nass = regnet(mob);
            for (int i = 0; i < 12; i++)
            {
                platz = landeplatz(mob.blockPosition().offset(mob.getRandom().nextInt(13) - 6, mob.getRandom().nextInt(4) - 1, mob.getRandom().nextInt(13) - 6));
                if (platz == null || nass && i < 9 && mob.level().canSeeSky(platz))
                {
                    continue;
                }
                final Path weg = mob.getNavigation().createPath(platz, 0);
                if (weg != null && weg.canReach())
                {
                    mob.getNavigation().moveTo(weg, 0.9);
                    return true;
                }
            }
            return false;
        }

        @Override
        public void start()
        {
            dauer = 0;
            sitzt = false;
            gestoert = false;
        }

        @Override
        public boolean canContinueToUse()
        {
            if (gestoert || !kann(mob) || !sitzt && dauer > 300 || mob.tickCount % 10 < 2 && !zeit())
            {
                return false;
            }
            gestoert = mob.tickCount % 10 < 2 && stoerung();
            return !gestoert;
        }

        @Override
        public void tick()
        {
            dauer++;
            if (!sitzt)
            {
                if (!mob.getNavigation().isDone())
                {
                    return;
                }
                sitzt = mob.onGround() || Math.abs(mob.getY() - platz.getY()) < 0.1;
                mob.getMoveControl().setWantedPosition(platz.getX() + 0.5, platz.getY(), platz.getZ() + 0.5, 0.6);
                if (!sitzt)
                {
                    return;
                }
                setze(mob, Tun.RUHT);
            }
            // Leicht nach unten, damit es den Boden behaelt und nicht wieder schwebt
            mob.getMoveControl().setWantedPosition(mob.getX(), mob.getY(), mob.getZ(), 0);
            mob.setDeltaMovement(0, -0.05, 0);
            mob.ambientSoundTime = -mob.getAmbientSoundInterval();
        }

        @Override
        public void stop()
        {
            setze(mob, Tun.NICHTS);
            mob.getNavigation().stop();
            if (sitzt)
            {
                mob.setDeltaMovement(0, 0.25, 0);
            }
            spaeter(gestoert ? 400 : 100, 200);
        }
    }

    /**
     * Pflanzenwesen stehen in der Morgensonne, im Regen und nachts eine Weile still wie ein Gewaechs, Pilze nur im Regen. Sonne und Regen
     * tun ihnen gut. Kein Schlaf: Sie bemerken alles.
     */
    static final class Wurzeln extends Alltag
    {
        private int rest;

        Wurzeln(final PathfinderMob mob)
        {
            super(mob, 400);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean gutes()
        {
            final Level l = mob.level();
            final long t = l.getDayTime() % 24000;
            return l.isRainingAt(mob.blockPosition().above())
                    || hat(mob, "wurzelt") && !l.dimensionType().hasFixedTime() && t > 500 && t < 4500 && !l.isRaining() && l.canSeeSky(mob.blockPosition());
        }

        private boolean nacht()
        {
            final long t = mob.level().getDayTime() % 24000;
            return hat(mob, "wurzelt") && !mob.level().dimensionType().hasFixedTime() && t > 13500 && t < 22500;
        }

        @Override
        public boolean canUse()
        {
            return mob.tickCount >= naechste && mob.onGround() && !mob.isInWater() && dran(100) && (gutes() || nacht());
        }

        @Override
        public void start()
        {
            rest = 300 + mob.getRandom().nextInt(500);
            mob.getNavigation().stop();
        }

        @Override
        public boolean canContinueToUse()
        {
            return --rest > 0 && kann(mob) && !mob.isInWater();
        }

        @Override
        public void tick()
        {
            if (rest % 50 == 0 && gutes() && mob.level() instanceof ServerLevel sl)
            {
                mob.heal(1);
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY(0.8), mob.getZ(), 2, mob.getBbWidth() * 0.4, 0.2, mob.getBbWidth() * 0.4, 0);
            }
        }

        @Override
        public void stop()
        {
            spaeter(nacht() ? 60 : 300, nacht() ? 100 : 500);
        }
    }

    /** Wer sich zu weit entfernt hat, schliesst wieder zur Herde auf. */
    static final class Herde extends Alltag
    {
        private PathfinderMob freund;

        Herde(final PathfinderMob mob)
        {
            super(mob, 200);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            if (mob.tickCount < naechste || !dran(80))
            {
                return false;
            }
            freund = null;
            double nah = Double.MAX_VALUE;
            for (final PathfinderMob a : artgenossen(mob, HERDE_WEIT))
            {
                final double d = a.distanceToSqr(mob);
                if (d < nah && !a.isBaby())
                {
                    nah = d;
                    freund = a;
                }
            }
            return freund != null && nah > HERDE_NAH * HERDE_NAH && mob.getNavigation().moveTo(freund, 0.95);
        }

        @Override
        public boolean canContinueToUse()
        {
            return kann(mob) && freund.isAlive() && !mob.getNavigation().isDone() && mob.distanceToSqr(freund) > 16;
        }

        @Override
        public void stop()
        {
            mob.getNavigation().stop();
            freund = null;
        }
    }

    /**
     * Hat es sich aus seinem Lieblingsbiom verlaufen ({@link Heimat}), geht es in Etappen zurueck. Wer einmal an der Leine, im Boot oder zahm war,
     * lebt fortan dort, wo man ihn hingebracht hat.
     */
    static final class Heimkehr extends Alltag
    {
        private static final int PAUSE = 300;
        private static final int ETAPPE = 40;

        Heimkehr(final PathfinderMob mob)
        {
            super(mob, PAUSE);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            if ((mob.isLeashed() || mob.isPassenger()) && !mob.getPersistentData().getBoolean(UMGEZOGEN))
            {
                mob.getPersistentData().putBoolean(UMGEZOGEN, true);
            }
            if (mob.tickCount < naechste || !Config.SPAWNER_HEIMAT.get() || !(mob.level() instanceof ServerLevel sl) || !dran(PAUSE) || !(mob instanceof FremdWesen w)
                    || !w.wild() || mob.hasRestriction() || mob.isPersistenceRequired() || mob.getPersistentData().getBoolean(UMGEZOGEN) || schlaeft(mob) || Aufruhr.getrieben(mob))
            {
                return false;
            }
            final List<String> heimat = Heimat.von(mob.getType());
            if (heimat.isEmpty() || Heimat.daheim(sl, mob.blockPosition(), heimat))
            {
                return false;
            }
            final BlockPos ziel = Heimat.naechste(sl, mob.blockPosition(), heimat);
            final Vec3 etappe = ziel == null ? null : DefaultRandomPos.getPosTowards(mob, 16, 7, Vec3.atBottomCenterOf(ziel), Math.PI / 3);
            if (etappe == null)
            {
                return false;
            }
            naechste = mob.tickCount + ETAPPE + mob.getRandom().nextInt(ETAPPE);
            return mob.getNavigation().moveTo(etappe.x, etappe.y, etappe.z, 1.0);
        }

        @Override
        public boolean canContinueToUse()
        {
            return kann(mob) && !mob.getNavigation().isDone();
        }

        @Override
        public void stop()
        {
            mob.getNavigation().stop();
        }
    }

    /** Steigt bei Nacht zur Oberflaeche und sinkt bei Tag in die Tiefe, wie das Leben im offenen Meer. */
    static final class Steigen extends Alltag
    {
        Steigen(final PathfinderMob mob)
        {
            super(mob, 200);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            if (mob.tickCount < naechste || !mob.isInWater() || !dran(200))
            {
                return false;
            }
            final int y = tiefe(mob);
            if (Math.abs(y - mob.getBlockY()) < 5)
            {
                return false;
            }
            final double x = mob.getX() + mob.getRandom().nextInt(9) - 4;
            final double z = mob.getZ() + mob.getRandom().nextInt(9) - 4;
            return mob.getNavigation().moveTo(x, Mth.clamp(y, mob.getY() - 8, mob.getY() + 8), z, 1.0);
        }

        @Override
        public boolean canContinueToUse()
        {
            return kann(mob) && !mob.getNavigation().isDone();
        }
    }

    /** Hoehe, in der ein Tier des offenen Meeres gerade sein will: nachts knapp unter der Oberflaeche, tags ueber dem Grund. */
    static int tiefe(final Mob m)
    {
        final boolean hoch = !m.level().isDay();
        final BlockPos.MutableBlockPos p = m.blockPosition().mutable();
        for (int i = 0; i < 48 && m.level().getFluidState(p).is(FluidTags.WATER); i++)
        {
            p.move(hoch ? Direction.UP : Direction.DOWN);
        }
        return hoch ? p.getY() - 2 : p.getY() + 3;
    }
}
