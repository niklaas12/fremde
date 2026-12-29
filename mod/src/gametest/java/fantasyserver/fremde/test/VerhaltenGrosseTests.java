package fantasyserver.fremde.test;

import fantasyserver.fremde.inhalt.Entrueckung;
import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Brutsack;
import fantasyserver.fremde.entity.Dornenranke;
import fantasyserver.fremde.entity.Dunkelgestirn;
import fantasyserver.fremde.entity.Eisnetz;
import fantasyserver.fremde.entity.FahlerGast;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Gliederwurm;
import fantasyserver.fremde.entity.GliederwurmGlied;
import fantasyserver.fremde.entity.Glutwurm;
import fantasyserver.fremde.entity.KoenigInGelb;
import fantasyserver.fremde.entity.Kraehenfuerst;
import fantasyserver.fremde.entity.Leitwolf;
import fantasyserver.fremde.entity.Tauschling;
import fantasyserver.fremde.entity.Tiefenchor;
import fantasyserver.fremde.entity.Zehrling;
import fantasyserver.fremde.koenig.Vorhang;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Verhalten der grossen Wesen: Fremdfuersten, Jenseitige und Aberrationen. Jeder Test gehoert zu einer Fehlerbehebung. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class VerhaltenGrosseTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "verhalten_grosse";
    /** Marke des Dunkelgestirns an gehaltenen Gegenstaenden: Weltzeit, zu der es sie gefangen hat. */
    private static final String GEHALTEN = "fremde_gestirn_seit";

    /** Fuehrt etwas aus, waehrend jeder Ort (0) oder keiner (1) als bewohnt gilt. Nur innerhalb eines Ticks. */
    private static void mitSchwelle(final double schwelle, final Runnable tun)
    {
        final double vorher = Config.RUHE_SCHWELLE.get();
        Config.RUHE_SCHWELLE.set(schwelle);
        try
        {
            tun.run();
        }
        finally
        {
            Config.RUHE_SCHWELLE.set(vorher);
        }
    }

    private static ItemEntity lege(final GameTestHelper h, final BlockPos p, final Item item)
    {
        final ItemEntity e = new ItemEntity(h.getLevel(), p.getX() + 0.5, p.getY(), p.getZ() + 0.5, new ItemStack(item));
        h.getLevel().addFreshEntity(e);
        return e;
    }

    // ---------------------------------------------------------------- Fremdfuersten

    /** An bewohnten Orten laesst er alle in Ruhe, ausser wer ihn selbst verletzt hat. Dorthin kommt er ohne Rudel, und der Tod suehnt. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void fuerstLaesstBewohnteInRuhe(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final Leitwolf l = starr(h, FremdeEntities.LEITWOLF.get(), p.west(2));
            final ServerPlayer s = ueberlebender(h, p.east(2));
            mitSchwelle(1.0, () -> h.assertTrue(l.canAttack(s), "in der Wildnis ein Ziel"));
            final ServerPlayer nachbar = ueberlebender(h, p.south(2));
            mitSchwelle(0.0, () -> h.assertFalse(l.canAttack(s), "wer nur nach Hause flieht, ist sicher"));
            h.assertTrue(l.hurt(h.getLevel().damageSources().playerAttack(s), 5f), "getroffen");
            mitSchwelle(0.0, () -> {
                h.assertTrue(l.canAttack(s), "wer ihn verletzt hat, bleibt sein Ziel");
                h.assertFalse(l.canAttack(nachbar), "der Nachbar nicht");
                h.assertTrue(l.rufeGefolge(h.getLevel(), s) == 0, "in die Siedlung kommt er allein");
            });
            weg(h, nachbar);
            weg(h, s);
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    /** Der Brutsack setzt keinen Brutling auf Spieler an, die an einem bewohnten Ort stehen. */
    @GameTest(template = TEMPLATE, batch = "verhalten_grosse_brut", timeoutTicks = 200)
    public static void brutsackLaesstBewohnteInRuhe(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final Brutsack b = starr(h, FremdeEntities.BRUTSACK.get(), p.west(2));
            final ServerPlayer s = ueberlebender(h, p.east(2));
            mitSchwelle(1.0, () -> h.assertTrue(b.opfer(h.getLevel()) == s, "in der Wildnis ein Opfer"));
            mitSchwelle(0.0, () -> h.assertTrue(b.opfer(h.getLevel()) == null, "an bewohnten Orten nicht"));
            b.discard();
            weg(h, s);
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void glutwurmHoltUntenNichtAus(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 52, Blocks.STONE, 5, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final Glutwurm w = starr(h, FremdeEntities.GLUTWURM.get(), p);
            final Pig schwein = starr(h, EntityType.PIG, p.east());
            h.assertTrue(w.isWithinMeleeAttackRange(schwein), "oben in Reichweite");
            w.eingraben(h.getLevel());
            h.assertFalse(w.isWithinMeleeAttackRange(schwein), "eingegraben holt er nicht zum Biss aus");
            abbauen(h, p, 5, 5);
            h.succeed();
        });
    }

    /** Das Ziel sitzt in einer geschlossenen Zelle, der Fuerst erscheint draussen: Der Schnabelhagel kommt nicht durch die Wand. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void schnabelhagelNichtDurchWaende(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 70, Blocks.STONE, 10, 5, true);
        for (int dx = -2; dx <= 2; dx++)
        {
            for (int dz = -2; dz <= 2; dz++)
            {
                for (int dy = 0; dy < 5 && Math.max(Math.abs(dx), Math.abs(dz)) == 2; dy++)
                {
                    h.getLevel().setBlock(p.offset(dx, dy, dz), Blocks.STONE.defaultBlockState(), 2);
                }
            }
        }
        sobaldGeladen(h, p, 12, () -> {
            final Kraehenfuerst f = starr(h, FremdeEntities.KRAEHENFUERST.get(), p.offset(-8, 0, -8));
            final Pig schwein = starr(h, EntityType.PIG, p);
            h.assertTrue(f.schwarm(h.getLevel(), schwein), "Platz gefunden");
            h.assertFalse(f.hasLineOfSight(schwein), "Wand dazwischen");
            h.assertTrue(schwein.getHealth() == schwein.getMaxHealth(), "kein Hagel durch die Wand: " + schwein.getHealth());
            abbauen(h, p, 10, 5);
            h.succeed();
        });
    }

    /** Drei Sekunden Haltedauer, ein Stich je Sekunde: drei Stiche. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void rankeStichtDreimal(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 86, Blocks.STONE, 4, 4, true);
        sobaldGeladen(h, p, 6, () -> {
            final Pig schwein = starr(h, EntityType.PIG, p);
            final Eisnetz ranke = Eisnetz.fesseln(h.getLevel(), schwein, FremdeEntities.DORNENRANKE.get());
            h.assertTrue(ranke != null, "gefesselt");
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(ranke.isRemoved(), "haelt noch"))
                    .thenExecute(() -> {
                        final float verloren = schwein.getMaxHealth() - schwein.getHealth();
                        h.assertTrue(Math.abs(verloren - 3 * Dornenranke.STICH) < 0.01, "drei Stiche, verloren: " + verloren);
                        abbauen(h, p, 4, 4);
                    })
                    .thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Hof von Karkosa

    /** Wer das Stueck gelesen hat, zu dem kommt der Koenig auch nach Hause. Die Nachbarn gehoeren nicht zum Stueck. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void koenigKommtAuchNachHause(final GameTestHelper h)
    {
        // Eigene Hoehe: Sonst tritt er auf dem Dach eines Nachbartests auf und wird mit ihm abgeraeumt
        final BlockPos p = plattform(h, 250, Blocks.STONE, 4, 4, true);
        sobaldGeladen(h, p, 28, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            Vorhang.beginne(s);
            mitSchwelle(0.0, () -> {
                for (int i = 0; i < Vorhang.DUNST_TICKS; i++)
                {
                    Vorhang.onServerTick(h.getLevel().getServer());
                }
            });
            h.assertFalse(Vorhang.laeuft(s.getUUID()), "Dunst vorbei");
            h.startSequence().thenIdle(2).thenExecute(() -> {
                final List<KoenigInGelb> koenige = h.getLevel().getEntitiesOfClass(KoenigInGelb.class, new AABB(p).inflate(40, 400, 40));
                h.assertTrue(koenige.size() == 1, "der Koenig kommt: " + koenige.size());
                final KoenigInGelb k = koenige.getFirst();
                k.setNoAi(true);
                final ServerPlayer nachbar = ueberlebender(h, p.north(2));
                mitSchwelle(0.0, () -> {
                    h.assertTrue(k.gegner(KoenigInGelb.BUEHNE).equals(List.of(s)) && k.canAttack(s), "nur der Leser steht auf der Buehne");
                    h.assertFalse(k.canAttack(nachbar) || k.publikum(KoenigInGelb.BUEHNE).contains(nachbar), "der Nachbar nicht");
                    k.beteilige(h.getLevel().damageSources().playerAttack(nachbar));
                    h.assertTrue(k.gegner(KoenigInGelb.BUEHNE).contains(nachbar), "bis er mitkaempft");
                });
                k.discard();
                weg(h, nachbar);
                weg(h, s);
                abbauen(h, p, 4, 4);
            }).thenSucceed();
        });
    }

    /** Fremde Entrueckung endet zuhause sofort, selbst verschuldete klingt dort nur ab wie ueberall. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void selbstVerschuldeteEntrueckungBleibtZuhause(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 36, Blocks.STONE, 4, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            mitSchwelle(1.0, () -> h.assertTrue(Entrueckung.steigere(s, 2, 2400) == 2, "in der Wildnis"));
            mitSchwelle(0.0, () -> {
                h.assertTrue(Entrueckung.abbau(s, 20) == 0, "von aussen: zuhause sofort fort");
                h.assertTrue(Entrueckung.steigere(s, 2, 2400) == 0, "und kommt dort nicht dazu");
                h.assertTrue(Entrueckung.steigere(s, 3, 2400, true) == 3, "der zweite Akt wirkt auch zuhause");
                h.assertTrue(Entrueckung.abbau(s, 20) == 3, "und bleibt");
                Entrueckung.senke(s, 3);
                h.assertFalse(Entrueckung.selbstVerschuldet(s), "danach ist es vergessen");
            });
            weg(h, s);
            abbauen(h, p, 4, 4);
            h.succeed();
        });
    }

    /** Der Gast wehrt sich allein. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void gastRuftKeineGaeste(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 102, Blocks.STONE, 6, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final FahlerGast a = setze(h, FremdeEntities.FAHLER_GAST.get(), p.west(3));
            final FahlerGast b = setze(h, FremdeEntities.FAHLER_GAST.get(), p.east(3));
            final ServerPlayer s = ueberlebender(h, p.north(4));
            h.startSequence()
                    // Nicht im ersten Tick: Dann gleicht der Zeitstempel des Treffers dem Startwert des Vergeltungs-Goals
                    .thenIdle(5)
                    .thenExecute(() -> a.hurt(h.getLevel().damageSources().playerAttack(s), 1f))
                    .thenWaitUntil(() -> h.assertTrue(a.getTarget() == s, "wehrt sich"))
                    .thenExecuteFor(20, () -> h.assertTrue(b.getTarget() == null, "der andere Gast haelt sich heraus"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 6, 4);
                    })
                    .thenSucceed();
        });
    }

    /** Nach dem Laden kennt der Koenig seinen Hof nur, weil die Gaeste sich bei ihm melden. */
    @GameTest(template = TEMPLATE, batch = "verhalten_grosse_koenig", timeoutTicks = 200)
    public static void koenigKenntSeinenHofWieder(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 6, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.north(4));
            final KoenigInGelb k = starr(h, FremdeEntities.KOENIG_IN_GELB.get(), p.west(3));
            final FahlerGast g = FremdeEntities.FAHLER_GAST.get().create(h.getLevel());
            g.moveTo(Vec3.atBottomCenterOf(p.east(3)));
            g.setNoAi(true);
            g.zumHof(k);
            h.getLevel().addFreshEntity(g);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(k.hof().contains(g), "Gast gehoert zum Hof"))
                    .thenExecute(() -> {
                        k.discard();
                        g.discard();
                        weg(h, s);
                        abbauen(h, p, 6, 5);
                    })
                    .thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Himmelsfremde

    /** Ein Auftrag bewegt FlyingMoveControl nur einen Tick weit: Es blieb am Boden, statt aufzusteigen. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 500)
    public static void gestirnSteigtAuf(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 122, Blocks.STONE, 9, 10, true);
        sobaldGeladen(h, p, 12, () -> {
            final Dunkelgestirn g = setze(h, FremdeEntities.DUNKELGESTIRN.get(), p);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(g.getY() > p.getY() + 3, "steigt auf: " + (g.getY() - p.getY())))
                    .thenExecute(() -> abbauen(h, p, 9, 10))
                    .thenSucceed();
        });
    }

    /** Nach der Haltezeit faellt der Gegenstand und wird nicht gleich wieder gefangen. Aufgesammelte belegen keinen Platz mehr. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void gestirnLaesstGegenstaendeFallen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 150, Blocks.STONE, 6, 9, true);
        sobaldGeladen(h, p, 8, () -> {
            final Dunkelgestirn g = starr(h, FremdeEntities.DUNKELGESTIRN.get(), p.above(5));
            final ItemEntity stein = lege(h, p.east(3), Items.COBBLESTONE);
            final ItemEntity[] erde = new ItemEntity[1];
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(g.beuteAnzahl() == 1 && stein.isNoGravity(), "gefangen"))
                    .thenExecute(() -> stein.getPersistentData().putLong(GEHALTEN, h.getLevel().getGameTime() - Dunkelgestirn.HALTEN_TICKS))
                    .thenWaitUntil(() -> h.assertFalse(stein.isNoGravity(), "faellt nach der Haltezeit"))
                    .thenExecuteFor(20, () -> h.assertTrue(g.beuteAnzahl() == 0 && !stein.isNoGravity(), "wieder eingefangen"))
                    .thenExecute(() -> erde[0] = lege(h, p.west(3), Items.DIRT))
                    .thenWaitUntil(() -> h.assertTrue(g.beuteAnzahl() == 1, "der naechste wird gefangen"))
                    .thenExecute(() -> {
                        g.tickCount = 1000;
                        erde[0].discard();
                    })
                    .thenWaitUntil(() -> h.assertTrue(g.beuteAnzahl() == 0, "aufgesammelt: Platz frei"))
                    .thenExecute(() -> abbauen(h, p, 6, 9))
                    .thenSucceed();
        });
    }

    /** Wasserbecken mit Steinrand, darueber Luft. */
    private static BlockPos becken(final GameTestHelper h, final int hoehe, final int r, final int tiefe)
    {
        final BlockPos p = h.absolutePos(new BlockPos(1, 0, 1)).above(hoehe);
        TestChunks.laden(h, p, r + 4);
        for (int dx = -r - 1; dx <= r + 1; dx++)
        {
            for (int dz = -r - 1; dz <= r + 1; dz++)
            {
                final boolean rand = Math.abs(dx) > r || Math.abs(dz) > r;
                h.getLevel().setBlock(p.offset(dx, -1, dz), Blocks.STONE.defaultBlockState(), 3);
                for (int dy = 0; dy < tiefe + 3; dy++)
                {
                    final Block b = dy < tiefe ? (rand ? Blocks.STONE : Blocks.WATER) : Blocks.AIR;
                    h.getLevel().setBlock(p.offset(dx, dy, dz), b.defaultBlockState(), 3);
                }
            }
        }
        return p;
    }

    /** Ohne Pfad steht SmoothSwimmingMoveControl still: Der Saenger kam weder in den Ring noch zum Schwimmer. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void tiefenchorSchwimmt(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 200, 7, 4);
        sobaldGeladen(h, p, 10, () -> {
            final Vec3 mitte = Vec3.atBottomCenterOf(p.above());
            final Tiefenchor t = FremdeEntities.TIEFENCHOR.get().create(h.getLevel());
            t.moveTo(mitte);
            t.setPersistenceRequired();
            // Schon gebunden: ruft keine weiteren Saenger
            t.binde(UUID.randomUUID(), mitte, 0);
            h.getLevel().addFreshEntity(t);
            // Testspieler merken nicht, dass sie im Wasser sind (ohne Verbindungstakt): ein Schwein als Schwimmer
            final Pig[] s = new Pig[1];
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(t.position().distanceTo(t.platzImRing(0, t.ringZeit())) < 2.2, "haelt seinen Platz im Ring"))
                    .thenExecute(() -> {
                        // Gegenueber im Wasser, 8 Bloecke entfernt
                        final Vec3 fern = mitte.add(mitte.subtract(t.platzImRing(0, t.ringZeit())));
                        s[0] = starr(h, EntityType.PIG, BlockPos.containing(fern));
                    })
                    .thenWaitUntil(() -> {
                        if (s[0].isInWater() && t.getTarget() == null)
                        {
                            t.setTarget(s[0]);
                        }
                        h.assertTrue(t.distanceTo(s[0]) < 2.5, "schwimmt zum Schwimmer: " + t.distanceTo(s[0]));
                    })
                    .thenExecute(() -> {
                        s[0].discard();
                        t.discard();
                        abbauen(h, p, 8, 7);
                    })
                    .thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Aberrationen

    /** Er flieht zuegig (frueher bewegte ihn nur jeder zehnte Tick) und kehrt danach zurueck. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void zehrlingFliehtUndKehrtZurueck(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 178, Blocks.STONE, 12, 7, true);
        sobaldGeladen(h, p, 14, () -> {
            final BlockPos ort = p.west(7).above(2);
            final Zehrling z = setze(h, FremdeEntities.ZEHRLING.get(), ort);
            final ServerPlayer s = ueberlebender(h, p.west(10));
            z.hurt(h.getLevel().damageSources().playerAttack(s), 1f);
            final Vec3 getroffen = z.position();
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(z.getX() > getroffen.x + 8, "flieht: " + (z.getX() - getroffen.x)))
                    .thenExecute(() -> {
                        h.assertTrue(z.flucht() > Zehrling.FLUCHT_TICKS - 250, "zu langsam: " + (Zehrling.FLUCHT_TICKS - z.flucht()) + " Ticks fuer 8 Bloecke");
                        // Flucht vorspulen
                        final CompoundTag tag = new CompoundTag();
                        z.addAdditionalSaveData(tag);
                        tag.putInt("Flucht", 1);
                        z.readAdditionalSaveData(tag);
                    })
                    .thenWaitUntil(() -> h.assertTrue(z.position().distanceTo(getroffen) < 2.5, "kehrt zurueck: " + z.position().distanceTo(getroffen)))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 12, 7);
                    })
                    .thenSucceed();
        });
    }

    /** Mit der Wand im Ruecken steckte das Glied im Stein und erstickte. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void gliedLoestSichNichtInDerWand(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 216, Blocks.STONE, 5, 4, true);
        for (int dy = 0; dy < 2; dy++)
        {
            h.getLevel().setBlock(p.north(1).above(dy), Blocks.STONE.defaultBlockState(), 2);
            h.getLevel().setBlock(p.north(2).above(dy), Blocks.STONE.defaultBlockState(), 2);
        }
        sobaldGeladen(h, p, 8, () -> {
            final Gliederwurm w = starr(h, FremdeEntities.GLIEDERWURM.get(), p);
            w.setYRot(0);
            final GliederwurmGlied g = w.loeseGlied();
            h.assertTrue(g != null && h.getLevel().noCollision(g), "Glied steht frei");
            w.discard();
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void tauschHoltVomReittier(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 232, Blocks.STONE, 5, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final Pig schwein = starr(h, EntityType.PIG, p.west(3));
            final ServerPlayer s = ueberlebender(h, p.west(3));
            h.assertTrue(s.startRiding(schwein, true), "sitzt auf");
            final Tauschling t = starr(h, FremdeEntities.TAUSCHLING.get(), p.east(3));
            final Vec3 ort = t.position();
            h.assertTrue(t.tauschen(s), "tauscht");
            h.assertTrue(!s.isPassenger() && s.position().distanceTo(ort) < 0.1, "abgestiegen und getauscht: " + s.position());
            weg(h, s);
            abbauen(h, p, 5, 5);
            h.succeed();
        });
    }
}
