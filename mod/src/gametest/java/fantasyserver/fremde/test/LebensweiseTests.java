package fantasyserver.fremde.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Beziehungen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Glutsalamander;
import fantasyserver.fremde.entity.Lebensweise;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Alltag der Wesen: grasen, trinken, schlafen, lauern (docs/fremde/02-wesen.md, Abschnitt 1.7). Stellt die Tageszeit, deshalb je Test ein Batch. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class LebensweiseTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 9;
    private static final int HOCH = 6;

    /** Der Sporenhirsch grast am Tag, geht zum Trinken ans Wasser und schlaeft nachts, bis ihm jemand zu nahe kommt. */
    @GameTest(template = TEMPLATE, batch = "lebensweise_hirsch", timeoutTicks = 6000)
    public static void hirschGrastTrinktUndSchlaeft(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.GRASS_BLOCK, R, HOCH, false);
        sobaldGeladen(h, p, R + 3, () -> {
            final ServerLevel l = h.getLevel();
            final long zeit = l.getDayTime();
            l.setDayTime(5000);
            final BlockPos teich = p.offset(6, -1, 0);
            l.setBlock(teich.below(), Blocks.STONE.defaultBlockState(), 2);
            l.setBlock(teich, Blocks.WATER.defaultBlockState(), 2);
            final Mob hirsch = setze(h, FremdeEntities.SPORENHIRSCH.get(), p.west(5));
            final boolean[] war = new boolean[2];
            final ServerPlayer[] s = new ServerPlayer[1];
            h.onEachTick(() -> {
                if (!war[0] || !war[1])
                {
                    Lebensweise.wecke(hirsch);
                    final boolean frisst = Lebensweise.tun(hirsch) == Lebensweise.Tun.FRISST;
                    final boolean amTeich = hirsch.distanceToSqr(teich.getCenter()) < 6;
                    war[0] |= frisst && !amTeich;
                    war[1] |= frisst && amTeich;
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(war[0] && war[1], "gegrast: " + war[0] + ", getrunken: " + war[1]))
                    .thenExecute(() -> {
                        h.assertTrue(l.getBlockState(teich).is(Blocks.WATER) && l.getBlockState(p.below()).is(Blocks.GRASS_BLOCK), "Bloecke bleiben, wie sie sind");
                        l.setDayTime(16000);
                    })
                    .thenWaitUntil(() -> {
                        Lebensweise.wecke(hirsch);
                        h.assertTrue(Lebensweise.schlaeft(hirsch), "schlaeft nachts nicht");
                    })
                    .thenExecuteFor(200, () -> h.assertTrue(Lebensweise.schlaeft(hirsch), "wacht von selbst auf"))
                    .thenExecute(() -> s[0] = ueberlebender(h, hirsch.blockPosition().offset(0, 0, hirsch.getZ() > p.getZ() ? -3 : 3)))
                    .thenWaitUntil(() -> h.assertTrue(!Lebensweise.schlaeft(hirsch), "bemerkt den Spieler nicht"))
                    .thenExecute(() -> {
                        l.setDayTime(zeit);
                        weg(h, s[0]);
                        abbauen(h, p, R, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Von dreien schlaeft eines nicht. */
    @GameTest(template = TEMPLATE, batch = "lebensweise_wache", timeoutTicks = 2000)
    public static void inDerHerdeHaeltEinesWache(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 40, Blocks.STONE, 5, HOCH, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerLevel l = h.getLevel();
            final long zeit = l.getDayTime();
            l.setDayTime(16000);
            final Mob a = setze(h, FremdeEntities.MOOSBOCK.get(), p.west(2));
            final Mob b = setze(h, FremdeEntities.MOOSBOCK.get(), p.east(2));
            final Mob c = setze(h, FremdeEntities.MOOSBOCK.get(), p.south(2));
            h.onEachTick(() -> {
                for (final Mob m : List.of(a, b, c))
                {
                    if (!Lebensweise.schlaeft(m))
                    {
                        Lebensweise.wecke(m);
                    }
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(Lebensweise.schlaeft(b) && Lebensweise.schlaeft(c), "die beiden Juengeren schlafen nicht"))
                    .thenExecuteFor(100, () -> h.assertTrue(!Lebensweise.schlaeft(a), "keiner haelt Wache"))
                    .thenExecute(() -> {
                        l.setDayTime(zeit);
                        abbauen(h, p, 5, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Der Wolf doest mittags. Auf zehn Bloecke bemerkt er den Spieler nicht, auf vier schon. */
    @GameTest(template = TEMPLATE, batch = "lebensweise_wolf", timeoutTicks = 2000)
    public static void doesenderWolfBemerktSpielerSpaet(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.STONE, 12, HOCH, true);
        sobaldGeladen(h, p, 15, () -> {
            final ServerLevel l = h.getLevel();
            TestHilfe.unbewohnt(h, p);
            final long zeit = l.getDayTime();
            l.setDayTime(6500);
            final Mob wolf = setze(h, FremdeEntities.FROSTWOLF.get(), p);
            final ServerPlayer[] s = new ServerPlayer[1];
            h.startSequence().thenWaitUntil(() -> {
                Lebensweise.wecke(wolf);
                h.assertTrue(Lebensweise.schlaeft(wolf), "doest nicht");
            }).thenExecute(() -> s[0] = ueberlebender(h, BlockPos.containing(wolf.getX() + (wolf.getX() > p.getX() ? -10 : 10), p.getY(), wolf.getZ())))
                    .thenExecuteFor(100, () -> h.assertTrue(wolf.getTarget() == null && Lebensweise.schlaeft(wolf), "bemerkt ihn schon von weitem"))
                    .thenExecute(() -> s[0].moveTo(wolf.getX() + (wolf.getX() > p.getX() ? -4 : 4), p.getY(), wolf.getZ()))
                    .thenWaitUntil(() -> h.assertTrue(wolf.getTarget() == s[0] && !Lebensweise.schlaeft(wolf), "wacht nicht auf"))
                    .thenExecute(() -> {
                        l.setDayTime(zeit);
                        wolf.discard();
                        weg(h, s[0]);
                        abbauen(h, p, 12, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Halb Lava, halb Ufer. */
    private static void lavasee(final GameTestHelper h, final BlockPos p, final int r)
    {
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(-r + 1, 0, -r + 1), p.offset(r - 1, 1, r - 1)))
        {
            h.getLevel().setBlock(q, (q.getX() < p.getX() ? Blocks.STONE : Blocks.LAVA).defaultBlockState(), 2);
        }
    }

    /** Er bleibt in seiner Lava, bis er an Land will, und kehrt danach zurueck. */
    @GameTest(template = TEMPLATE, batch = "lebensweise_lava", timeoutTicks = 5000)
    public static void salamanderLebtInDerLava(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 80, Blocks.STONE, 8, HOCH, true);
        sobaldGeladen(h, p, 11, () -> {
            lavasee(h, p, 8);
            final Glutsalamander g = setze(h, FremdeEntities.GLUTSALAMANDER.get(), p.offset(4, 2, 0));
            final double[] strecke = {0, g.getX(), g.getZ()};
            h.startSequence().thenWaitUntil(() -> h.assertTrue(g.isInLava() && g.see() != null, "nicht in der Lava"))
                    .thenExecuteFor(800, () -> {
                        strecke[0] += Math.hypot(g.getX() - strecke[1], g.getZ() - strecke[2]);
                        strecke[1] = g.getX();
                        strecke[2] = g.getZ();
                        h.assertTrue(g.landgang() || g.getX() > p.getX() - 1, "verlaesst die Lava ohne Landgang: " + (g.getX() - p.getX()));
                    })
                    .thenExecute(() -> {
                        h.assertTrue(strecke[0] > 2, "schwimmt umher: " + strecke[0]);
                        g.geheAnLand();
                    })
                    .thenWaitUntil(() -> h.assertTrue(!g.isInLava() && g.onGround(), "geht nicht an Land"))
                    .thenWaitUntil(() -> h.assertTrue(g.isInLava() && !g.landgang(), "kehrt nicht zurueck: " + g.position().subtract(p.getCenter()) + ", Landgang " + g.landgang() + ", schlaeft " + g.schlaeft()))
                    .thenExecute(() -> {
                        abbauen(h, p, 8, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Ein Huhn am Ufer ist nah genug, eines weiter weg laesst er laufen. */
    @GameTest(template = TEMPLATE, batch = "lebensweise_lauern", timeoutTicks = 1500)
    public static void salamanderSchnapptWasNaheKommt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 100, Blocks.STONE, 12, HOCH, true);
        sobaldGeladen(h, p, 15, () -> {
            TestHilfe.unbewohnt(h, p);
            lavasee(h, p, 12);
            final Glutsalamander g = setze(h, FremdeEntities.GLUTSALAMANDER.get(), p.offset(2, 2, 0));
            // Nicht dauerhaft wie bei setze: Solche Tiere gelten als jemandes Eigentum
            final Mob nah = EntityType.CHICKEN.create(h.getLevel());
            nah.moveTo(p.getX() - 1.5, p.getY() + 2, p.getZ() + 0.5, 0, 0);
            h.getLevel().addFreshEntity(nah);
            final Mob fern = EntityType.CHICKEN.create(h.getLevel());
            fern.moveTo(p.getX() - 9.5, p.getY() + 2, p.getZ() + 0.5, 0, 0);
            fern.setNoAi(true);
            h.getLevel().addFreshEntity(fern);
            h.onEachTick(() -> {
                if (nah.isAlive())
                {
                    Beziehungen.wecke(g);
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(nah.isDeadOrDying(), "das Huhn lebt noch, entfernt " + g.distanceTo(nah)))
                    .thenExecute(() -> {
                        h.assertTrue(fern.isAlive() && g.getHealth() == g.getMaxHealth(), "das andere lebt");
                        abbauen(h, p, 12, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Hummeln landen nachts, sitzen still und fliegen morgens wieder. */
    @GameTest(template = TEMPLATE, batch = "lebensweise_hummel", timeoutTicks = 3000)
    public static void hummelRastetNachts(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 6, HOCH, true);
        sobaldGeladen(h, p, 9, () -> {
            final ServerLevel l = h.getLevel();
            final long zeit = l.getDayTime();
            l.setDayTime(16000);
            final Mob hummel = setze(h, FremdeEntities.WABENHUMMEL.get(), p.above(3));
            final double[] y = new double[1];
            h.startSequence().thenWaitUntil(() -> {
                        if (!Lebensweise.schlaeft(hummel))
                        {
                            Lebensweise.wecke(hummel);
                        }
                        h.assertTrue(Lebensweise.schlaeft(hummel) && hummel.onGround(), "sitzt nicht: " + hummel.position().subtract(p.getCenter()));
                    })
                    .thenExecute(() -> y[0] = hummel.position().lengthSqr())
                    .thenExecuteFor(200, () -> h.assertTrue(Lebensweise.schlaeft(hummel) && hummel.onGround() && Math.abs(hummel.position().lengthSqr() - y[0]) < 1,
                            "bleibt nicht sitzen: " + hummel.position().subtract(p.getCenter())))
                    .thenExecute(() -> l.setDayTime(24000))
                    .thenWaitUntil(() -> h.assertTrue(!Lebensweise.schlaeft(hummel) && hummel.getY() > p.getY() + 0.6, "fliegt morgens nicht"))
                    .thenExecute(() -> {
                        l.setDayTime(zeit);
                        abbauen(h, p, 6, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Pflanzenwesen bleiben in der Morgensonne stehen, bemerken aber weiter alles. Mittags laufen sie wieder. */
    @GameTest(template = TEMPLATE, batch = "lebensweise_wurzeln", timeoutTicks = 3000)
    public static void dornlingWurzeltInDerSonne(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.GRASS_BLOCK, 6, HOCH, false);
        sobaldGeladen(h, p, 9, () -> {
            final ServerLevel l = h.getLevel();
            final long zeit = l.getDayTime();
            l.setDayTime(1000);
            final Mob dorn = setze(h, FremdeEntities.DORNLING.get(), p);
            final ServerPlayer[] s = new ServerPlayer[1];
            h.startSequence().thenWaitUntil(() -> {
                        if (!Lebensweise.wurzelt(dorn))
                        {
                            Lebensweise.wecke(dorn);
                        }
                        h.assertTrue(Lebensweise.wurzelt(dorn), "wurzelt nicht");
                    })
                    .thenExecuteFor(100, () -> h.assertTrue(dorn.getNavigation().isDone(), "laeuft herum"))
                    .thenExecute(() -> s[0] = ueberlebender(h, p.offset(0, 0, 4)))
                    .thenWaitUntil(() -> h.assertTrue(dorn.getTarget() == s[0] && !Lebensweise.wurzelt(dorn), "bemerkt den Spieler nicht"))
                    .thenExecute(() -> {
                        l.setDayTime(zeit);
                        weg(h, s[0]);
                        abbauen(h, p, 6, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Der Flusskiesler faengt sich im Wasser einen Fisch. */
    @GameTest(template = TEMPLATE, batch = "lebensweise_fischen", timeoutTicks = 3000)
    public static void flusskieslerFaengtFisch(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.STONE, 6, HOCH, true);
        sobaldGeladen(h, p, 9, () -> {
            TestHilfe.unbewohnt(h, p);
            final ServerLevel l = h.getLevel();
            final long zeit = l.getDayTime();
            l.setDayTime(6000);
            BlockPos.betweenClosed(p.offset(-5, 0, -5), p.offset(5, 1, 5)).forEach(b -> l.setBlock(b, b.getX() < p.getX() - 2 ? Blocks.STONE.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2));
            final Mob otter = setze(h, FremdeEntities.FLUSSKIESLER.get(), p.offset(-4, 2, 0));
            final Mob fisch = EntityType.COD.create(l);
            fisch.moveTo(p.getX() + 1.5, p.getY() + 0.5, p.getZ() + 0.5, 0, 0);
            l.addFreshEntity(fisch);
            h.onEachTick(() -> {
                if (fisch.isAlive())
                {
                    Beziehungen.wecke(otter);
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(fisch.isDeadOrDying(), "der Fisch lebt noch, entfernt " + otter.distanceTo(fisch)))
                    .thenExecute(() -> {
                        l.setDayTime(zeit);
                        abbauen(h, p, 6, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Die Sturmschwinge jagt am Tag von ihrem Horst aus und sitzt nachts darin, bleibt aber wachsam. */
    @GameTest(template = TEMPLATE, batch = "lebensweise_horst", timeoutTicks = 4000)
    public static void sturmschwingeJagtUndSitztImHorst(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 120, Blocks.GRASS_BLOCK, 20, 3, false);
        sobaldGeladen(h, p, 23, () -> {
            TestHilfe.unbewohnt(h, p);
            final ServerLevel l = h.getLevel();
            final long zeit = l.getDayTime();
            l.setDayTime(6000);
            fantasyserver.fremde.flug.Horste.baue(l, fantasyserver.fremde.wesen.WesenRegister.get(Fremde.id("sturmschwinge")), p, l.getRandom());
            final List<Mob> voegel = fantasyserver.fremde.flug.Horste.bewohner(l, p);
            final var vogel = (fantasyserver.fremde.entity.Sturmschwinge) voegel.get(0);
            final Mob hase = EntityType.RABBIT.create(l);
            hase.moveTo(p.getX() + 10.5, p.getY(), p.getZ() + 0.5, 0, 0);
            l.addFreshEntity(hase);
            // Er jagt nur unter freiem Himmel, und das Licht rechnet Minecraft in einem eigenen Thread
            h.startSequence().thenWaitUntil(() -> TestHilfe.lichtDa(h, l.canSeeSky(hase.blockPosition()), "noch kein Himmelslicht"))
                    .thenExecute(() -> vogel.horst().hungrig())
                    .thenWaitUntil(() -> h.assertTrue(hase.isDeadOrDying(), "der Hase lebt noch, entfernt " + vogel.distanceTo(hase) + ", fort " + hase.getRemovalReason()
                            + ", Himmel " + l.canSeeSky(hase.blockPosition()) + ", jagt " + vogel.horst().wild() + ", Ziel " + vogel.getTarget()
                            + ", Beute " + fantasyserver.fremde.entity.Beziehungen.beute(vogel, hase) + ", Zivilisation " + fantasyserver.fremde.zivil.Zivilisation.grad(l, hase.blockPosition())
                            + ", Kataklysmus " + fantasyserver.fremde.entity.Aufruhr.kataklysmus(vogel) + ", Zeit " + l.getDayTime() + ", Nest " + vogel.horst().nest() + ", Vogel " + vogel.position().subtract(p.getCenter())
                            + ", Hase " + hase.position().subtract(p.getCenter())))
                    .thenExecute(() -> {
                        h.assertTrue(vogel.horst().wild() == null && vogel.getTarget() == null, "satt");
                        l.setDayTime(16000);
                    })
                    .thenWaitUntil(() -> h.assertTrue(vogel.onGround() && vogel.position().distanceTo(p.getCenter()) < 5, "sitzt nicht am Horst: " + vogel.position().subtract(p.getCenter())))
                    .thenExecuteFor(200, () -> h.assertTrue(vogel.onGround(), "bleibt nicht sitzen: " + vogel.position().subtract(p.getCenter())))
                    .thenExecute(() -> l.setDayTime(24000 + 6000))
                    .thenWaitUntil(() -> h.assertTrue(vogel.getY() > p.getY() + 5, "fliegt morgens nicht"))
                    .thenExecute(() -> {
                        l.setDayTime(zeit);
                        voegel.forEach(Mob::discard);
                        abbauen(h, p, 20, 3);
                        h.succeed();
                    });
        });
    }

    /** Wer laut Tags grast, trinkt oder schlaeft, dessen Modell kann das auch zeigen. */
    @GameTest(template = TEMPLATE, batch = "lebensweise_daten")
    public static void haltungenSindVorhanden(final GameTestHelper h) throws java.io.IOException
    {
        final List<String> fehlt = new ArrayList<>();
        int arten = 0;
        for (final var typ : FremdeEntities.TYPEN.getEntries())
        {
            final String name = typ.getId().getPath();
            final boolean frisst = im(typ.get(), "trinkt") || BuiltInRegistries.BLOCK.getTag(TagKey.create(Registries.BLOCK, Fremde.id("futter/von/" + name))).isPresent();
            // Fluginsekten sitzen schon in misc.idle
            final boolean ruht = !im(typ.get(), "rastet") && (im(typ.get(), "nachts") || im(typ.get(), "tags") || im(typ.get(), "mittags") || im(typ.get(), "sonnt")
                    || im(typ.get(), "schuebe"));
            if (!frisst && !ruht)
            {
                continue;
            }
            arten++;
            final String datei = "/assets/fremde/animations/entity/" + ("aschkraehen".equals(name) ? "aschkraehe" : name) + ".animation.json";
            try (var ein = Fremde.class.getResourceAsStream(datei))
            {
                final JsonObject a = JsonParser.parseReader(new InputStreamReader(ein, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("animations");
                if (frisst && !a.has("misc.fressen") || ruht && !a.has("misc.ruhen"))
                {
                    fehlt.add(name);
                }
            }
        }
        h.assertTrue(arten >= 35 && fehlt.isEmpty(), arten + " Arten, ohne Haltung: " + fehlt);
        h.succeed();
    }

    private static boolean im(final EntityType<?> typ, final String merkmal)
    {
        return typ.is(TagKey.create(Registries.ENTITY_TYPE, Fremde.id("lebensweise/" + merkmal)));
    }
}
