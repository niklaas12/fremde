package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Aschbaer;
import fantasyserver.fremde.entity.Aschkraehe;
import fantasyserver.fremde.entity.Bernsteinkaefer;
import fantasyserver.fremde.entity.Felsenmurmel;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Frostwolf;
import fantasyserver.fremde.entity.Horntraeger;
import fantasyserver.fremde.entity.Moorbaer;
import fantasyserver.fremde.entity.Moosbock;
import fantasyserver.fremde.entity.Nebeleule;
import fantasyserver.fremde.entity.Reifgams;
import fantasyserver.fremde.entity.Steinschild;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.HonigvorratBlock;
import fantasyserver.fremde.welt.Jahreszeit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.kreativer;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Verhalten der Begleiter, Reittiere, Kraehen und Baeren: Folgen, Sammeln, Ablassen, Fliehen, Schonen. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class VerhaltenBegleiterTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "verhalten_begleiter";

    /** Goals laufen nur in jedem zweiten Tick, je nach Kennung in den geraden oder ungeraden. Beide muessen handeln. */
    private static <T extends Mob> T mitKennung(final GameTestHelper h, final EntityType<T> typ, final BlockPos p, final boolean ungerade)
    {
        T e = setze(h, typ, p);
        while ((e.getId() % 2 != 0) != ungerade)
        {
            e.discard();
            e = setze(h, typ, p);
        }
        return e;
    }

    private static ItemEntity liegend(final GameTestHelper h, final BlockPos p, final Item was)
    {
        final ItemEntity i = new ItemEntity(h.getLevel(), p.getX() + 0.5, p.getY() + 0.1, p.getZ() + 0.5, new ItemStack(was));
        i.setDeltaMovement(Vec3.ZERO);
        h.getLevel().addFreshEntity(i);
        return i;
    }

    private static boolean laeuft(final Mob m, final int rang)
    {
        return m.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && g.getPriority() == rang);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void zahmeKraeheFolgt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 8, 5, true);
        sobaldGeladen(h, p, 12, () -> {
            final ServerPlayer s = kreativer(h);
            s.moveTo(p.getX() + 6.5, p.getY(), p.getZ() + 0.5);
            final Aschkraehe k = mitKennung(h, FremdeEntities.ASCHKRAEHEN.get(), p.west(6), true);
            k.zaehmversuch(s, true);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(k.distanceToSqr(s) < 5 * 5, "Kraehe mit ungerader Kennung folgt nicht"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 8, 5);
                    })
                    .thenSucceed();
        });
    }

    /** Der naechste Gegenstand liegt hinter Glas: Sie laesst nach einer Weile davon ab und nimmt den anderen. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void kraeheLaesstUnerreichbaresLiegen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 36, Blocks.STONE, 7, 5, true);
        final BlockPos glas = p.east(2);
        for (final BlockPos q : new BlockPos[] {glas.north(), glas.south(), glas.east(), glas.west(), glas.above()})
        {
            h.getLevel().setBlock(q, Blocks.GLASS.defaultBlockState(), 2);
        }
        sobaldGeladen(h, p, 11, () -> {
            liegend(h, glas, Items.DIAMOND);
            liegend(h, p.west(5), Items.GOLD_INGOT);
            final Aschkraehe k = mitKennung(h, FremdeEntities.ASCHKRAEHEN.get(), p.west(1), true);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(!k.schnabel().isEmpty(), "sammelt nichts"))
                    .thenExecute(() -> {
                        h.assertTrue(k.schnabel().is(Items.GOLD_INGOT), "nicht durch das Glas: " + k.schnabel());
                        abbauen(h, p, 7, 5);
                    })
                    .thenSucceed();
        });
    }

    /** Bei vollem Inventar bleibt das Mitbringsel liegen. Sie hob es sonst sofort wieder auf und legte es endlos ab. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void kraeheHebtAbgelegtesNichtAuf(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 52, Blocks.STONE, 4, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = kreativer(h);
            s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            final Aschkraehe k = mitKennung(h, FremdeEntities.ASCHKRAEHEN.get(), p.east(1), false);
            k.zaehmversuch(s, true);
            h.assertTrue(k.nimm(liegend(h, p.east(1), Items.GOLD_INGOT)), "traegt etwas");
            k.abgeben(s);
            // Am Gegenstand gemessen: Aufheben und Ablegen fielen in denselben Tick, der Schnabel sah immer leer aus
            final ItemEntity gold = h.getLevel().getEntitiesOfClass(ItemEntity.class, s.getBoundingBox().inflate(2)).getFirst();
            h.startSequence()
                    .thenExecuteFor(80, () -> h.assertTrue(gold.isAlive() && k.schnabel().isEmpty(), "hebt das Abgelegte wieder auf"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 4, 4);
                    })
                    .thenSucceed();
        });
    }

    /** Wird der Besitzer mitten im Folgen zum Zuschauer (oder wechselt die Dimension), springt sie ihm nicht nach. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void kraeheFolgtKeinemZuschauer(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 68, Blocks.STONE, 8, 5, true);
        sobaldGeladen(h, p, 12, () -> {
            final ServerPlayer s = ueberlebender(h, p.east(6));
            final Aschkraehe k = mitKennung(h, FremdeEntities.ASCHKRAEHEN.get(), p.west(6), false);
            k.zaehmversuch(s, true);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(k.distanceToSqr(s) < 11 * 11, "fliegt noch nicht los"))
                    .thenExecute(() -> {
                        s.setGameMode(GameType.SPECTATOR);
                        s.moveTo(p.getX() + 40.5, p.getY(), p.getZ() + 0.5);
                    })
                    .thenExecuteFor(20, () -> h.assertTrue(k.distanceToSqr(Vec3.atCenterOf(p)) < 15 * 15, "dem Zuschauer nachgesprungen"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 8, 5);
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void wilderSchwarmRuftKeineZahmen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 84, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 9, () -> {
            final ServerPlayer s = kreativer(h);
            s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 3.5);
            final Aschkraehe a = setze(h, FremdeEntities.ASCHKRAEHEN.get(), p.west(2));
            final Aschkraehe b = setze(h, FremdeEntities.ASCHKRAEHEN.get(), p.west(3));
            final Aschkraehe zahm = setze(h, FremdeEntities.ASCHKRAEHEN.get(), p.south(2));
            final Pig schwein = starr(h, EntityType.PIG, p.east(3));
            zahm.zaehmversuch(s, true);
            h.startSequence()
                    // Nicht im ersten Tick: Dann gleicht der Zeitstempel des Treffers dem Startwert des Vergeltungs-Goals
                    .thenIdle(5)
                    .thenExecute(() -> a.hurt(h.getLevel().damageSources().mobAttack(schwein), 1f))
                    .thenWaitUntil(() -> h.assertTrue(b.getTarget() == schwein, "der wilde Schwarm hilft"))
                    .thenExecuteFor(20, () -> h.assertTrue(zahm.getTarget() == null, "die zahme Kraehe zieht mit"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 5, 4);
                    })
                    .thenSucceed();
        });
    }

    /** Ein getroffener wilder Welpe ruft das Rudel, greift aber nicht selbst an. Zahme mit abwesendem Besitzer ruft das Rudel nicht. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void frostwolfWelpeBleibtFriedlich(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 100, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 9, () -> {
            final Frostwolf welpe = setze(h, FremdeEntities.FROSTWOLF.get(), p.west(3));
            welpe.setAge(-24000);
            final Frostwolf alt = setze(h, FremdeEntities.FROSTWOLF.get(), p.north(3));
            final Frostwolf zahm = setze(h, FremdeEntities.FROSTWOLF.get(), p.south(3));
            zahm.setOwnerUUID(UUID.randomUUID());
            zahm.setTame(true, true);
            final Pig schwein = starr(h, EntityType.PIG, p.east(3));
            h.startSequence()
                    // Nicht im ersten Tick: Dann gleicht der Zeitstempel des Treffers dem Startwert des Vergeltungs-Goals
                    .thenIdle(5)
                    .thenExecute(() -> welpe.hurt(h.getLevel().damageSources().mobAttack(schwein), 1f))
                    .thenWaitUntil(() -> h.assertTrue(alt.getTarget() == schwein, "das Rudel hilft dem Welpen"))
                    .thenExecuteFor(20, () -> {
                        h.assertTrue(welpe.getTarget() == null, "wilder Welpe greift an");
                        h.assertTrue(zahm.getTarget() == null, "zahmer Wolf kaempft mit dem wilden Rudel");
                    })
                    .thenExecute(() -> abbauen(h, p, 5, 4))
                    .thenSucceed();
        });
    }

    /** Die Zeit des Umkreisens zaehlt in Ticks. Vorher lief sie nur jeden zweiten Tick ab. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void frostwolfKreistNichtDoppeltSoLange(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 116, Blocks.STONE, 8, 4, true);
        sobaldGeladen(h, p, 12, () -> {
            final Frostwolf wolf = setze(h, FremdeEntities.FROSTWOLF.get(), p.west(5));
            final Pig schwein = starr(h, EntityType.PIG, p);
            wolf.setTarget(schwein);
            final long[] beginn = new long[2];
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(wolf.umkreisen() > 0, "umkreist noch nicht"))
                    .thenExecute(() -> {
                        beginn[0] = h.getTick();
                        beginn[1] = wolf.umkreisen();
                    })
                    .thenWaitUntil(() -> h.assertTrue(wolf.umkreisen() <= 0, "umkreist noch: " + wolf.umkreisen()))
                    .thenExecute(() -> {
                        final long dauer = h.getTick() - beginn[0];
                        h.assertTrue(dauer <= beginn[1] + 15, "umkreist " + dauer + " statt " + beginn[1] + " Ticks");
                        abbauen(h, p, 8, 4);
                    })
                    .thenSucceed();
        });
    }

    /** Kaempft nicht gegen zahme Tiere und Ruestungsstaender. Beim Hinsetzen vergisst er sein Ziel endgueltig. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void zahmerWolfSchontUndLaesstAb(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 132, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 9, () -> {
            final ServerPlayer s = kreativer(h);
            s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 2.5);
            final Frostwolf wolf = setze(h, FremdeEntities.FROSTWOLF.get(), p.west(3));
            wolf.zaehmversuch(s, true);
            final Horntraeger horn = starr(h, FremdeEntities.HORNTRAEGER.get(), p.north(2));
            final Moosbock bock = starr(h, FremdeEntities.MOOSBOCK.get(), p.east(1));
            h.assertTrue(wolf.wantsToAttack(horn, s) && wolf.wantsToAttack(bock, s), "wilde Tiere ja");
            horn.zaehmversuch(s, true);
            bock.setzeZahm(true);
            h.assertFalse(wolf.wantsToAttack(horn, s) || wolf.wantsToAttack(bock, s), "zahme Tiere nie");
            h.assertFalse(wolf.wantsToAttack(EntityType.ARMOR_STAND.create(h.getLevel()), s), "Ruestungsstaender nie");
            final Pig schwein = starr(h, EntityType.PIG, p.east(3));
            h.startSequence()
                    // Nicht im ersten Tick: Dann gleicht der Zeitstempel des Treffers dem Startwert des Vergeltungs-Goals
                    .thenIdle(5)
                    .thenExecute(() -> wolf.hurt(h.getLevel().damageSources().mobAttack(schwein), 1f))
                    .thenWaitUntil(() -> h.assertTrue(wolf.getTarget() == schwein, "wehrt sich"))
                    .thenExecute(() -> {
                        // Beim ersten Zaehmen bekam er das Bestiarium in die Hand
                        s.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                        wolf.mobInteract(s, InteractionHand.MAIN_HAND);
                        h.assertTrue(wolf.isOrderedToSit(), "sitzt");
                    })
                    .thenExecuteFor(20, () -> h.assertTrue(wolf.getTarget() == null, "Ziel kehrt im Sitzen zurueck"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 5, 4);
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void kaeferFliehtNachDemEinigeln(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 148, Blocks.SANDSTONE, 7, 4, true);
        sobaldGeladen(h, p, 11, () -> {
            final Bernsteinkaefer k = setze(h, FremdeEntities.BERNSTEINKAEFER.get(), p);
            k.hurt(h.getLevel().damageSources().magic(), 1f);
            h.assertTrue(k.eingeigelt(), "eingeigelt");
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(!k.eingeigelt() && k.goalSelector.getAvailableGoals().stream()
                            .anyMatch(g -> g.isRunning() && g.getGoal() instanceof PanicGoal), "flieht nach dem Einigeln nicht"))
                    .thenExecute(() -> abbauen(h, p, 7, 4))
                    .thenSucceed();
        });
    }

    /** Ist ein Fisch faellig, sucht er flaches Wasser. Das Umherstreifen meidet Wasser, von selbst fischte er nie. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void moorbaerWatetZumFischen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 164, Blocks.STONE, 7, 5, true);
        for (int dx = 2; dx <= 5; dx++)
        {
            for (int dz = -2; dz <= 2; dz++)
            {
                h.getLevel().setBlock(p.offset(dx, -2, dz), Blocks.STONE.defaultBlockState(), 2);
                h.getLevel().setBlock(p.offset(dx, -1, dz), Blocks.WATER.defaultBlockState(), 2);
            }
        }
        sobaldGeladen(h, p, 11, () -> {
            final Moorbaer b = setze(h, FremdeEntities.MOORBAER.get(), p.west(3));
            b.setzeFischPause(0);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(b.fischPause() > 0, "geht nicht ins Wasser"))
                    .thenExecute(() -> {
                        abbauen(h, p, 7, 5);
                        for (int dx = 2; dx <= 5; dx++)
                        {
                            for (int dz = -2; dz <= 2; dz++)
                            {
                                h.getLevel().setBlock(p.offset(dx, -2, dz), Blocks.AIR.defaultBlockState(), 2);
                            }
                        }
                    })
                    .thenSucceed();
        });
    }

    /** Hinter einer Scheibe ist das Ziel sicher, ohne sie trifft der Ansturm. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 700)
    public static void horntraegerRammtNichtDurchScheiben(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 180, Blocks.STONE, 8, 5, true);
        for (int dz = -7; dz <= 7; dz++)
        {
            for (int dy = 0; dy < 5; dy++)
            {
                h.getLevel().setBlock(p.offset(0, dy, dz), Blocks.GLASS_PANE.defaultBlockState().setValue(IronBarsBlock.NORTH, true)
                        .setValue(IronBarsBlock.SOUTH, true), 2);
            }
        }
        sobaldGeladen(h, p, 12, () -> {
            final Horntraeger horn = setze(h, FremdeEntities.HORNTRAEGER.get(), p.west(4));
            final Pig schwein = starr(h, EntityType.PIG, p.east(1));
            schwein.moveTo(p.getX() + 1.1, p.getY(), p.getZ() + 0.5);
            horn.standIfPossible();
            h.assertFalse(horn.isStanding() || horn.isImmobile(), "erstarrt beim Aufbaeumen");
            horn.setTarget(schwein);
            h.startSequence()
                    .thenExecuteFor(160, () -> h.assertTrue(schwein.getHealth() == schwein.getMaxHealth(), "durch die Scheibe gerammt"))
                    .thenExecute(() -> {
                        for (int dz = -7; dz <= 7; dz++)
                        {
                            for (int dy = 0; dy < 5; dy++)
                            {
                                h.getLevel().setBlock(p.offset(0, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                            }
                        }
                    })
                    .thenWaitUntil(() -> h.assertTrue(schwein.getHealth() < schwein.getMaxHealth(), "rammt nicht"))
                    .thenExecute(() -> abbauen(h, p, 8, 5))
                    .thenSucceed();
        });
    }

    /** Ein Kreativer (oder Schleichender) direkt daneben haelt die Flucht vor dem anderen Spieler nicht auf. Beim Grasen Gespeicherte erstarren nicht. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void reifgamsFliehtTrotzHarmlosemNachbarn(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 196, Blocks.STONE, 9, 5, true);
        sobaldGeladen(h, p, 13, () -> {
            final Reifgams alt = FremdeEntities.REIFGAMS.get().create(h.getLevel());
            alt.setEating(true);
            final CompoundTag tag = new CompoundTag();
            alt.addAdditionalSaveData(tag);
            final Reifgams geladen = FremdeEntities.REIFGAMS.get().create(h.getLevel());
            geladen.readAdditionalSaveData(tag);
            h.assertFalse(geladen.canEatGrass() || geladen.isEating() || geladen.isImmobile(), "erstarrt beim Grasen");

            final ServerPlayer harmlos = kreativer(h);
            harmlos.moveTo(p.getX() - 1.5, p.getY(), p.getZ() + 0.5);
            final ServerPlayer jaeger = ueberlebender(h, p.west(6));
            final Reifgams gams = setze(h, FremdeEntities.REIFGAMS.get(), p);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(laeuft(gams, 2), "flieht nicht"))
                    .thenExecute(() -> {
                        weg(h, harmlos);
                        weg(h, jaeger);
                        abbauen(h, p, 9, 5);
                    })
                    .thenSucceed();
        });
    }

    /** Ohne Besitzer in der Naehe galt jedes ziellose Wesen als Angreifer. Wilde Frostwoelfe sind feindlich, obwohl sie kein Monster sind. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void warnerErkennenFeinde(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 232, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 9, () -> {
            final Felsenmurmel murmel = starr(h, FremdeEntities.FELSENMURMEL.get(), p);
            murmel.setOwnerUUID(UUID.randomUUID());
            murmel.setTame(true, true);
            final ServerPlayer s = kreativer(h);
            s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 2.5);
            final Nebeleule eule = starr(h, FremdeEntities.NEBELEULE.get(), p.south(3));
            eule.zaehmversuch(s, true);
            final Steinschild neutral = starr(h, FremdeEntities.STEINSCHILD.get(), p.west(3));
            h.assertTrue(murmel.gefahr() == 0, "warnt ohne Besitzer vor friedlichen Wesen");
            h.assertFalse(eule.gefahrFuerBesitzer(), "Eule warnt vor friedlichen Wesen");
            starr(h, FremdeEntities.FROSTWOLF.get(), p.north(3));
            h.assertTrue(murmel.gefahr() == 1, "wilder Frostwolf: " + murmel.gefahr());
            h.assertTrue(eule.gefahrFuerBesitzer(), "Eule warnt nicht vor dem wilden Frostwolf");
            neutral.discard();
            weg(h, s);
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    /** Beim Laden fasst der Honigbaer die Bloecke ringsum nicht an (Nachbarchunks), beim Verwandeln schon. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void honigbaerLaedtOhneBloecke(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 256, Blocks.STONE, 3, 4, true);
        sobaldGeladen(h, p, 7, () -> {
            final Aschbaer baer = starr(h, FremdeEntities.ASCHBAER.get(), p);
            baer.setzeVariante(Aschbaer.HONIGBAER);
            final CompoundTag tag = new CompoundTag();
            baer.addAdditionalSaveData(tag);
            h.getLevel().setBlock(p.east(2), FremdeItems.HONIGVORRAT.get().defaultBlockState(), 2);
            final Aschbaer geladen = FremdeEntities.ASCHBAER.get().create(h.getLevel());
            geladen.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            geladen.readAdditionalSaveData(tag);
            h.assertTrue(geladen.honigbaer(), "Variante geladen");
            h.assertFalse(h.getLevel().getBlockState(p.east(2)).getValue(HonigvorratBlock.GROSS), "beim Laden Bloecke veraendert");
            geladen.setzeVariante(Aschbaer.HONIGBAER);
            h.assertTrue(h.getLevel().getBlockState(p.east(2)).getValue(HonigvorratBlock.GROSS), "beim Verwandeln wird der Vorrat gross");
            abbauen(h, p, 3, 4);
            h.succeed();
        });
    }

    /** Eigener Batch: Die Jahreszeit gilt fuer alle Tests zugleich. */
    @GameTest(template = TEMPLATE, batch = BATCH + "_saison", timeoutTicks = 300)
    public static void sattGewordenerBaerLaesstAb(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 8, 5, true);
        sobaldGeladen(h, p, 12, () -> {
            Jahreszeit.erzwinge("fruehling");
            final ServerPlayer s = ueberlebender(h, p.east(6));
            final Aschbaer baer = setze(h, FremdeEntities.ASCHBAER.get(), p.west(6));
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(baer.getTarget() == s, "im Fruehling hungrig"))
                    .thenExecute(() -> Jahreszeit.erzwinge("sommer"))
                    .thenIdle(3)
                    .thenExecuteFor(20, () -> h.assertTrue(baer.getTarget() == null, "jagt satt weiter"))
                    .thenExecute(() -> {
                        Jahreszeit.erzwinge(null);
                        weg(h, s);
                        abbauen(h, p, 8, 5);
                    })
                    .thenSucceed();
        });
    }
}
