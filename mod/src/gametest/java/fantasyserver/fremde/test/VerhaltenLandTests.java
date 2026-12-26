package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Distelhase;
import fantasyserver.fremde.entity.Echoschnecke;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Frostmotte;
import fantasyserver.fremde.entity.Frostwolf;
import fantasyserver.fremde.entity.Haintraeger;
import fantasyserver.fremde.entity.Mondhirsch;
import fantasyserver.fremde.entity.Sternling;
import fantasyserver.fremde.entity.Wanderer;
import fantasyserver.fremde.selten.Selten;
import fantasyserver.fremde.selten.SeltenRegister;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Verhalten der Landwesen (Frostmotte, Mondhirsch, Haintraeger, Echoschnecke, Sternling, Distelhase, Wanderer) und des Spawners. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class VerhaltenLandTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "verhalten_land";

    private static WesenDefinition def(final String name)
    {
        return WesenRegister.get(Fremde.id(name));
    }

    private static Holder<Biome> biom(final GameTestHelper h, final ResourceKey<Biome> key)
    {
        return h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
    }

    // ---------------------------------------------------------------- Wesen

    /** Die Flucht dauert an: Sie ruckt nicht nur einen Tick lang und steht dann in der Luft. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void frostmotteFlattertDavon(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 210, Blocks.STONE, 3, 12, false);
        sobaldGeladen(h, p, 16, () -> {
            final Frostmotte motte = setze(h, FremdeEntities.FROSTMOTTE.get(), p.above(2));
            final Vec3 start = motte.position();
            motte.fliehen(start.add(-2, 0, 0));
            h.startSequence()
                    .thenIdle(45)
                    .thenExecute(() -> {
                        final double weit = motte.position().subtract(start).horizontalDistance();
                        motte.discard();
                        abbauen(h, p, 3, 12);
                        h.assertTrue(weit >= 4, "flattert davon: nur " + weit + " Bloecke in 45 Ticks");
                    })
                    .thenSucceed();
        });
    }

    /** Der erlegte Mondhirsch bleibt liegen, auch wenn der Jaeger danebensteht und nicht schleicht. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void toterMondhirschSpringtNicht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 40, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(3));
            final Mondhirsch hirsch = setze(h, FremdeEntities.MONDHIRSCH.get(), p.east(1));
            hirsch.setCustomName(Component.literal("Testhirsch"));
            hirsch.kill();
            final Vec3 ort = hirsch.position();
            h.assertTrue(!hirsch.isAlive() && !hirsch.isRemoved(), "erlegt, der Koerper liegt noch da");
            h.startSequence()
                    .thenExecuteFor(12, () -> h.assertTrue(!hirsch.isRemoved() && hirsch.position().distanceToSqr(ort) < 1,
                            "der tote Mondhirsch verschwindet oder springt weg: " + hirsch.position()))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 5, 4);
                    })
                    .thenSucceed();
        });
    }

    /** Benannte Wesen verschwinden nie von selbst (01, Abschnitt 10): auch die Legenden nicht bei Tag oder nach dem Regen. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void benannteLegendenBleiben(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.STONE, 7, 8, true);
        final ServerLevel level = h.getLevel();
        sobaldGeladen(h, p, 10, () -> {
            final long zeit = level.getDayTime();
            level.setDayTime(6000);
            final Mondhirsch hirsch = starr(h, FremdeEntities.MONDHIRSCH.get(), p.west(5));
            hirsch.setCustomName(Component.literal("Testhirsch"));
            final Haintraeger hain = starr(h, FremdeEntities.HAINTRAEGER.get(), p.east(2));
            hain.setCustomName(Component.literal("Testhain"));
            for (int i = 0; i <= Haintraeger.TROCKEN_ABZUG + 1; i++)
            {
                hain.aiStep();
            }
            h.assertFalse(hain.isRemoved(), "der benannte Haintraeger bleibt ohne Regen");
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(level.isDay(), "es wird Tag"))
                    .thenExecuteFor(5, () -> h.assertFalse(hirsch.isRemoved(), "der benannte Mondhirsch bleibt am Tag"))
                    .thenExecute(() -> {
                        level.setDayTime(zeit);
                        abbauen(h, p, 7, 8);
                    })
                    .thenSucceed();
        });
    }

    /** Solange jemand danebensteht, bleibt sie im Gehaeuse und zuckt nicht alle fuenf Sekunden auf. Danach kommt sie hervor. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 500)
    public static void echoschneckeBleibtImGehaeuse(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.SCULK, 4, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(2));
            final Echoschnecke schnecke = starr(h, FremdeEntities.ECHOSCHNECKE.get(), p);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(schnecke.verborgen(), "erschrickt"))
                    .thenExecuteFor(Echoschnecke.VERSTECK_TICKS + 20, () -> h.assertTrue(schnecke.verborgen(), "bleibt im Gehaeuse, solange er danebensteht"))
                    .thenExecute(() -> s.setShiftKeyDown(true))
                    .thenWaitUntil(() -> h.assertTrue(!schnecke.verborgen(), "kommt hervor, wenn er schleicht"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 4, 4);
                    })
                    .thenSucceed();
        });
    }

    /** Wird der Chunk waehrend des Aufstiegs entladen, steigt er danach weiter auf, statt schwerelos haengen zu bleiben. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void sternlingSteigtNachDemLadenWeiter(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 90, Blocks.STONE, 3, 4, true);
        final ServerPlayer s = ueberlebender(h, p.west(1));
        s.setShiftKeyDown(true);
        final Sternling stern = starr(h, FremdeEntities.STERNLING.get(), p);
        stern.setCustomName(Component.literal("Teststern"));
        h.assertTrue(stern.wuensche(s) && stern.steigtAuf(), "erfuellt den Wunsch und steigt auf");
        final Sternling geladen = FremdeEntities.STERNLING.get().create(h.getLevel());
        geladen.load(stern.saveWithoutId(new CompoundTag()));
        h.assertTrue(geladen.steigtAuf(), "steigt nach dem Laden weiter auf");
        h.assertFalse(geladen.wuensche(s), "kein zweiter Wunsch");
        geladen.discard();
        stern.discard();
        weg(h, s);
        abbauen(h, p, 3, 4);
        h.succeed();
    }

    /** Haken schlaegt er schon auf der Flucht vor einem Spieler, nicht erst nach einem Treffer. In der flachen Kammer springt er sonst nie. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1200)
    public static void distelhaseSchlaegtHaken(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 110, Blocks.STONE, 8, 4, true);
        sobaldGeladen(h, p, 12, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(3));
            final Distelhase hase = setze(h, FremdeEntities.DISTELHASE.get(), p);
            h.startSequence()
                    .thenIdle(5)
                    .thenWaitUntil(() -> {
                        if (!hase.getNavigation().isInProgress())
                        {
                            // zwischen Hase und Wand (nicht in der Wand, sonst sieht er ihn nicht): So flieht er quer durch die Kammer
                            final Vec3 mitte = Vec3.atBottomCenterOf(p);
                            final Vec3 aussen = hase.position().subtract(mitte).multiply(1, 0, 1).normalize();
                            s.moveTo(Mth.clamp(hase.getX() + aussen.x, mitte.x - 7, mitte.x + 7), p.getY(), Mth.clamp(hase.getZ() + aussen.z, mitte.z - 7, mitte.z + 7));
                        }
                        h.assertTrue(hase.getLastHurtByMob() == null && hase.getY() > p.getY() + 0.1, "schlaegt auf der Flucht einen Haken");
                    })
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 8, 4);
                    })
                    .thenSucceed();
        });
    }

    /** Unter einer Decke oder Baumkrone klettert niemand in den Block hinein. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void wandererBrauchtPlatzUeberSich(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 170, Blocks.GRASS_BLOCK, 6, 10, false);
        final Wanderer w = starr(h, FremdeEntities.WANDERER.get(), p);
        final ServerPlayer s = ueberlebender(h, p);
        s.teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 5.0);
        final BlockPos decke = BlockPos.containing(w.getX(), w.getBoundingBox().maxY + 1.0, w.getZ());
        h.getLevel().setBlock(decke, Blocks.STONE.defaultBlockState(), 2);
        h.assertFalse(w.hinaufklettern(s), "kein Platz ueber dem Ruecken");
        h.assertFalse(w.aufDemRuecken(s), "bleibt unten");
        h.getLevel().setBlock(decke, Blocks.AIR.defaultBlockState(), 2);
        h.assertTrue(w.hinaufklettern(s) && w.aufDemRuecken(s), "mit Platz klettert er hinauf");
        w.discard();
        weg(h, s);
        abbauen(h, p, 6, 10);
        h.succeed();
    }

    // ---------------------------------------------------------------- Spawner

    /** Ruhe fuer Bauende (01, Abschnitt 10a): Auch Feindliche mit Licht "egal" spawnen an bewohnten Orten nur im Dunkeln. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void bewohntFeindlicheNurImDunkeln(final GameTestHelper h)
    {
        for (final String name : List.of("frostwolf", "nebelspinne", "wandler", "sandlaeufer"))
        {
            h.assertTrue(Ruhe.feindlich(def(name)) && "egal".equals(def(name).daten().spawn().licht()), name + " ist feindlich, Licht egal");
        }
        h.assertTrue(wolfGewicht(h, 0, 15) > 0, "Frostwolf draussen auch am Tag");
        h.assertTrue(wolfGewicht(h, 0.35, 15) == 0, "bewohnt: nicht bei Licht");
        h.assertTrue(wolfGewicht(h, 0.35, 5) > 0, "bewohnt: im Dunkeln schon");
        h.succeed();
    }

    private static double wolfGewicht(final GameTestHelper h, final double zivil, final int licht)
    {
        return Spawner.gewicht(def("frostwolf"), 2, 1.0, winter(h, zivil, licht), 0, 0.3, 0.03);
    }

    private static Spawner.Umstaende winter(final GameTestHelper h, final double zivil, final int licht)
    {
        return new Spawner.Umstaende(2, Stufe.STILL, zivil, "winter", biom(h, Biomes.SNOWY_PLAINS), Spawner.Lage.OBERFLAECHE, licht, licht > 7);
    }

    /** Der Frostwolf ist als zaehmbares Tier kein Enemy, zaehlt aber fuer "hoechstens 4 feindliche Wesen". */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void frostwolfZaehltAlsFeindlich(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 130, Blocks.STONE, 3, 4, true);
        sobaldGeladen(h, p, 6, () -> {
            final int vorher = Spawner.anzahlFeindlichNahe(h.getLevel(), p);
            final Frostwolf wolf = starr(h, FremdeEntities.FROSTWOLF.get(), p);
            final int nachher = Spawner.anzahlFeindlichNahe(h.getLevel(), p);
            wolf.discard();
            abbauen(h, p, 3, 4);
            h.assertTrue(nachher == vorher + 1, "Frostwolf zaehlt als feindlich: " + vorher + " -> " + nachher);
            h.succeed();
        });
    }

    /** Auf "Friedlich" waehlt der Spawner nichts Feindliches (es verschwaende im naechsten Tick wieder). */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void friedlichWaehltNichtsFeindliches(final GameTestHelper h)
    {
        final ServerLevel level = h.getLevel();
        final Spawner.Umstaende u = winter(h, 0, 4);
        final Difficulty vorher = level.getDifficulty();
        final int normal;
        final int friedlich;
        try
        {
            level.getServer().setDifficulty(Difficulty.NORMAL, true);
            normal = feindlicheVon(level, u);
            level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
            friedlich = feindlicheVon(level, u);
        }
        finally
        {
            level.getServer().setDifficulty(vorher, true);
        }
        h.assertTrue(normal > 0, "normal kommt auch Feindliches");
        h.assertTrue(friedlich == 0, "auf Friedlich nicht: " + friedlich + " von 300");
        h.succeed();
    }

    private static int feindlicheVon(final ServerLevel level, final Spawner.Umstaende u)
    {
        int n = 0;
        for (int i = 0; i < 300; i++)
        {
            final WesenDefinition d = Spawner.auswahl(level, u, 0, 0);
            if (d != null && Ruhe.feindlich(d))
            {
                n++;
            }
        }
        return n;
    }

    /** Die Gruppe steht auf festem Boden: Neben einer schmalen Saeule spawnt niemand in der Luft (oder ueber Lava). */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void gruppeNichtUeberDemAbgrund(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 290, Blocks.AIR, 5, 6, false);
        final ServerLevel level = h.getLevel();
        level.setBlock(p.below(), Blocks.STONE.defaultBlockState(), 2);
        sobaldGeladen(h, p, 8, () -> {
            final int n = Spawner.spawneGruppe(level, def("pilzling"), new Spawner.Ort(p, Spawner.Lage.UNTERGRUND), 4, RandomSource.create(7), 1, Stufe.STILL, 0);
            final List<Mob> gruppe = level.getEntitiesOfClass(Mob.class, new AABB(p).inflate(6), e -> e instanceof FremdWesen);
            final long inDerLuft = gruppe.stream()
                    .filter(m -> !level.getBlockState(m.blockPosition().below()).isFaceSturdy(level, m.blockPosition().below(), Direction.UP)).count();
            gruppe.forEach(Mob::discard);
            abbauen(h, p, 5, 6);
            h.assertTrue(n >= 1, "der erste spawnt auf der Saeule");
            h.assertTrue(inDerLuft == 0, inDerLuft + " von " + n + " spawnen in der Luft");
            h.succeed();
        });
    }

    /** Seltene Wasserarten leben im Meer, im Fluss oder im See, nicht im Wasser einer Hoehle darunter. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void hoehlenseeIstKeinMeer(final GameTestHelper h)
    {
        for (final String name : List.of("tiefennautilus", "neumondqualle"))
        {
            h.assertTrue(Selten.amOrt(SeltenRegister.get(Fremde.id(name)), biom(h, Biomes.DEEP_OCEAN), Spawner.Lage.WASSER) == Selten.Grund.JA, name + " in der Tiefsee");
            h.assertTrue(Selten.amOrt(SeltenRegister.get(Fremde.id(name)), biom(h, Biomes.DEEP_OCEAN), Spawner.Lage.HOEHLENSEE) == Selten.Grund.LAGE,
                    name + " nicht im Hoehlensee unter der Tiefsee");
        }
        h.succeed();
    }

    /** Was ohne Ereignis verschwindet (Feuer, Kolben), zaehlt nach dem naechsten Laden des Chunks nicht mehr (01, Abschnitt 8). */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void zivilisationNachDemLadenNeuGezaehlt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 150, Blocks.STONE, 2, 3, false);
        final ServerLevel level = h.getLevel();
        sobaldGeladen(h, p, 4, () -> {
            Zivilisation.geaendert(level, p);
            final double vorher = Zivilisation.bewerte(level, p).punkte();
            level.setBlock(p, Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
            Zivilisation.geaendert(level, p);
            final double mit = Zivilisation.bewerte(level, p).punkte();
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            Zivilisation.entladen(level, new ChunkPos(p));
            final double danach = Zivilisation.bewerte(level, p).punkte();
            Zivilisation.geaendert(level, p);
            abbauen(h, p, 2, 3);
            h.assertTrue(mit > vorher, "Werkbank zaehlt: " + vorher + " -> " + mit);
            h.assertTrue(Math.abs(danach - vorher) < 1e-9, "nach dem Laden neu gezaehlt: " + danach + " statt " + vorher);
            h.succeed();
        });
    }
}
