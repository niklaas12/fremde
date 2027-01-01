package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.entity.Abgrundwal;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Halbgesicht;
import fantasyserver.fremde.entity.Leerenrochen;
import fantasyserver.fremde.entity.Schalenwanderer;
import fantasyserver.fremde.entity.Vergessener;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.spawn.Endboden;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 10c, Teil 2: die fuenf Arten aus Ring 3 und 4 des Ends (docs/fremde/19-welle10c-end.md, Abschnitt 4). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EndAussenTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 12;
    private static final int HOCH = 7;

    private EndAussenTests()
    {
    }

    private static BlockPos insel(final GameTestHelper h)
    {
        return plattform(h, 20, Blocks.END_STONE, R, HOCH, false);
    }

    private static <T extends PathfinderMob> T ruhig(final T m)
    {
        m.goalSelector.removeAllGoals(g -> g instanceof RandomStrollGoal);
        return m;
    }

    private static long liegt(final GameTestHelper h, final BlockPos p, final net.minecraft.world.item.Item was)
    {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(R, 4, R), i -> i.getItem().is(was)).size();
    }

    private static void raeume(final GameTestHelper h, final BlockPos p)
    {
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(R + 2, 6, R + 2)).forEach(ItemEntity::discard);
        abbauen(h, p, R, HOCH);
    }

    /** Stellt den Spieler dorthin und laesst ihn jemanden ansehen. */
    private static void blicke(final ServerPlayer s, final Vec3 wo, final Vec3 hin)
    {
        final Vec3 v = hin.subtract(wo.add(0, s.getEyeHeight(), 0));
        s.moveTo(wo.x, wo.y, wo.z, (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90, (float) -(Mth.atan2(v.y, v.horizontalDistance()) * Mth.RAD_TO_DEG));
        s.setYHeadRot(s.getYRot());
    }

    // ---------------------------------------------------------------- Leerenrochen

    private static void chunks(final ServerLevel e, final BlockPos p, final boolean geladen)
    {
        for (int x = -3; x <= 3; x++)
        {
            for (int z = -2; z <= 2; z++)
            {
                e.setChunkForced((p.getX() >> 4) + x, (p.getZ() >> 4) + z, geladen);
            }
        }
    }

    /** Im echten End, weil im Testfeld ueberall Boden ist: eine kleine Insel in der Leere. */
    @GameTest(template = TEMPLATE, batch = "end_rochen", timeoutTicks = 4000)
    public static void rochenTauchtUnterDerInselDurch(final GameTestHelper h)
    {
        final ServerLevel e = h.getLevel().getServer().getLevel(Level.END);
        final BlockPos p = new BlockPos(648, 70, 8);
        // Ohne Spieler und ohne erzwungene Chunks ruht das End nach 300 Ticks
        chunks(e, p, true);
        final Leerenrochen[] r = new Leerenrochen[1];
        final boolean[] darunter = new boolean[1];
        h.startSequence().thenWaitUntil(() -> {
            final boolean da = e.isPositionEntityTicking(p) && e.isPositionEntityTicking(p.offset(-32, 0, 0)) && e.isPositionEntityTicking(p.offset(32, 0, 0));
            if (!da)
            {
                TestHilfe.verschnaufen(h);
            }
            h.assertTrue(da, "geladen");
        })
                .thenExecute(() -> {
                    for (final BlockPos q : BlockPos.betweenClosed(p.offset(-4, -2, -7), p.offset(4, 0, 7)))
                    {
                        e.setBlock(q, Blocks.END_STONE.defaultBlockState(), 2);
                    }
                    h.assertTrue(Leerenrochen.unterseite(e, p.getX(), p.getZ()) == p.getY() - 2 && Double.isNaN(Leerenrochen.unterseite(e, p.getX() + 20, p.getZ())), "Unterseite der Insel, daneben keine");
                    final Vec3 insel = Abgrundwal.naechsteInsel(e, new Vec3(p.getX() - 20, 20, p.getZ() + 0.5), null);
                    h.assertTrue(insel != null && insel.y == p.getY() + 1 && insel.x < p.getX() && Endboden.trittfest(e, BlockPos.containing(insel)), "naechste Insel: " + insel);
                    h.assertTrue(Abgrundwal.naechsteInsel(e, new Vec3(p.getX() - 20, 20, p.getZ() + 0.5), new Vec3(-1, 0, 0)) == null, "nicht in der anderen Richtung");
                    r[0] = FremdeEntities.LEERENROCHEN.get().create(e);
                    r[0].moveTo(p.getX() - 18, p.getY(), p.getZ() + 0.5, -90, 0);
                    r[0].setPersistenceRequired();
                    r[0].setNoAi(false);
                    e.addFreshEntity(r[0]);
                })
                .thenWaitUntil(() -> {
                    final boolean drunter = Math.abs(r[0].getX() - p.getX()) < 3;
                    darunter[0] |= drunter && r[0].getY() < p.getY() - 2;
                    h.assertTrue(darunter[0], "unter der Insel: " + r[0].position().subtract(Vec3.atLowerCornerOf(p)));
                })
                .thenWaitUntil(() -> h.assertTrue(r[0].isAlive() && Math.abs(r[0].getX() - p.getX()) > 6, "und drueben wieder heraus: " + r[0].position().subtract(Vec3.atLowerCornerOf(p))))
                .thenExecute(() -> {
                    r[0].discard();
                    for (final BlockPos q : BlockPos.betweenClosed(p.offset(-4, -2, -7), p.offset(4, 0, 7)))
                    {
                        e.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
                    }
                    chunks(e, p, false);
                }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = "end_rochen_b", timeoutTicks = 800)
    public static void rochenBegleitetFliegende(final GameTestHelper h)
    {
        final Vec3 eben = Leerenrochen.sog(new Vec3(0.9, -0.2, 0), new Vec3(1, 0, 0));
        h.assertTrue(eben.x > 0.9 && eben.y > -0.2, "der Sog traegt: " + eben);
        final Vec3 sturz = new Vec3(0.5, -1, 0);
        h.assertTrue(Leerenrochen.sog(sturz, new Vec3(0.5, -0.86, 0)).equals(sturz), "wer hinabsticht, faellt heraus");
        final BlockPos p = h.absolutePos(new BlockPos(1, 40, 1));
        sobaldGeladen(h, p, 34, () -> {
            final Leerenrochen r = setze(h, FremdeEntities.LEERENROCHEN.get(), p.offset(0, 0, -8));
            final ServerPlayer s = ueberlebender(h, p);
            final boolean[] gleitet = {true};
            h.onEachTick(() -> {
                if (!s.isRemoved())
                {
                    s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
                    if (gleitet[0])
                    {
                        s.startFallFlying();
                    }
                    else
                    {
                        s.stopFallFlying();
                    }
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(r.begleitet() && r.position().distanceTo(Vec3.atBottomCenterOf(p).add(0, -0.6, 9)) < 2, "fliegt vor ihm her: " + r.begleitet() + " "
                    + r.position().subtract(Vec3.atLowerCornerOf(p)))).thenExecute(() -> gleitet[0] = false)
                    .thenWaitUntil(() -> h.assertFalse(r.begleitet(), "gelandet: er zieht weiter")).thenExecute(() -> gleitet[0] = true)
                    .thenExecuteAfter(40, () -> {
                        h.assertFalse(r.begleitet(), "danach ruht er eine Weile");
                        weg(h, s);
                        r.discard();
                        TestChunks.freigeben(h, p, 34);
                    }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Schalenwanderer

    @GameTest(template = TEMPLATE, batch = "end_schale", timeoutTicks = 800)
    public static void wandererZiehtUm(final GameTestHelper h)
    {
        final BlockPos p = insel(h);
        sobaldGeladen(h, p, R, () -> {
            final Schalenwanderer w = ruhig(setze(h, FremdeEntities.SCHALENWANDERER.get(), p));
            w.setzeTauschPause(100000);
            final int vorher = w.farbe();
            final ItemEntity schale = new ItemEntity(h.getLevel(), p.getX() + 5.5, p.getY(), p.getZ() + 0.5, new ItemStack(Items.SHULKER_SHELL, 2));
            h.getLevel().addFreshEntity(schale);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(w.farbe() != vorher, "neue Schale")).thenExecute(() -> {
                h.assertTrue(schale.getItem().getCount() == 1, "eine genommen");
                h.assertTrue(w.zufrieden() && !w.nimm(), "mehr braucht er heute nicht");
                h.assertTrue(liegt(h, p, FremdeItems.SCHALENSTUECK.get()) > 0, "die alte bleibt liegen");
                schale.discard();
            }).thenWaitUntil(() -> h.assertFalse(w.ziehtUm(), "fertig")).thenExecute(() -> {
                final ServerPlayer s = ueberlebender(h, p.east(8));
                final float leben = w.getHealth();
                h.assertTrue(w.hurt(s.damageSources().playerAttack(s), 4) && w.istZu(), "getroffen macht er zu");
                final float danach = w.getHealth();
                w.invulnerableTime = 0;
                h.assertFalse(w.hurt(s.damageSources().arrow(new net.minecraft.world.entity.projectile.Arrow(h.getLevel(), s, new ItemStack(Items.ARROW), null), s), 8), "Pfeile prallen ab");
                w.invulnerableTime = 0;
                w.hurt(s.damageSources().playerAttack(s), 10);
                h.assertTrue(danach < leben && danach - w.getHealth() < 2.5f, "zu kommt wenig durch: " + (danach - w.getHealth()));
                weg(h, s);
            }).thenWaitUntil(() -> h.assertFalse(w.istZu(), "und macht wieder auf")).thenExecute(() -> {
                w.discard();
                raeume(h, p);
            }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "end_schale_b", timeoutTicks = 800)
    public static void zweiWandererTauschen(final GameTestHelper h)
    {
        final BlockPos p = insel(h);
        sobaldGeladen(h, p, R, () -> {
            final Schalenwanderer a = ruhig(setze(h, FremdeEntities.SCHALENWANDERER.get(), p.west(3)));
            final Schalenwanderer b = ruhig(setze(h, FremdeEntities.SCHALENWANDERER.get(), p.east(3)));
            a.setzeFarbe(1);
            b.setzeFarbe(4);
            a.setzeTauschPause(0);
            b.setzeTauschPause(0);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(a.farbe() == 4 && b.farbe() == 1, "getauscht: " + a.farbe() + ", " + b.farbe())).thenExecute(() -> {
                h.assertTrue(liegt(h, p, FremdeItems.SCHALENSTUECK.get()) == 0, "ohne Geschenk");
                a.discard();
                b.discard();
                raeume(h, p);
            }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Halbgesicht

    @GameTest(template = TEMPLATE, batch = "end_halb", timeoutTicks = 800)
    public static void halbgesichtMagKeineBlicke(final GameTestHelper h)
    {
        final BlockPos p = insel(h);
        sobaldGeladen(h, p, R, () -> {
            final Halbgesicht w = ruhig(setze(h, FremdeEntities.HALBGESICHT.get(), p));
            w.setzeTuerPause(100000);
            final ServerPlayer s = ueberlebender(h, p.east(9));
            final Runnable fest = () -> {
                w.setYRot(0);
                w.setYHeadRot(0);
                w.yBodyRot = 0;
            };
            fest.run();
            // Er blickt nach Sueden: links von ihm ist Osten
            blicke(s, Vec3.atBottomCenterOf(p.west(7)), w.getEyePosition());
            h.assertTrue(!w.menschlich(s.position()) && !w.gesehen(s), "die schwarze Seite darf man ansehen");
            blicke(s, Vec3.atBottomCenterOf(p.east(7)), w.getEyePosition());
            h.assertTrue(w.menschlich(s.position()) && w.gesehen(s), "die menschliche merkt es");
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Ausruestung.ABGEWANDTE_MASKE.get()));
            h.assertFalse(w.gesehen(s), "ausser mit der Maske");
            s.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            blicke(s, Vec3.atBottomCenterOf(p.east(7)), w.getEyePosition().add(0, 0, 9));
            h.assertFalse(w.gesehen(s), "wer vorbeisieht, tut nichts");
            // Wer stehen bleibt und wegsieht, dem dreht es die schwarze Seite zu
            h.startSequence().thenExecuteAfter(70, () -> {
                h.assertTrue(!w.menschlich(s.position()) && w.getTarget() == null, "abgewandt");
                s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 11.5);
            }).thenExecute(() -> w.goalSelector.removeAllGoals(g -> g.getClass().getSimpleName().equals("Abwenden") || g.getClass().getSimpleName().startsWith("RandomLook"))).thenExecuteAfter(2, () -> {
                fest.run();
                blicke(s, Vec3.atBottomCenterOf(p.east(7)), w.getEyePosition());
            }).thenWaitUntil(() -> {
                if (w.getTarget() == null)
                {
                    fest.run();
                }
                h.assertTrue(w.getTarget() == s, "nach einer Sekunde wird es boese: " + w.angesehen());
            }).thenExecute(() -> {
                // Wegsehen hilft
                blicke(s, s.position(), s.position().add(20, 1, 0));
                s.setInvulnerable(true);
            }).thenWaitUntil(() -> {
                blicke(s, s.position(), s.position().subtract(w.position()).multiply(1, 0, 1).normalize().scale(20).add(s.position()).add(0, 1, 0));
                h.assertTrue(w.getTarget() == null, "es laesst ab");
            }).thenExecute(() -> {
                weg(h, s);
                w.discard();
                raeume(h, p);
            }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "end_halb_b", timeoutTicks = 1200)
    public static void halbgesichtKlopftAn(final GameTestHelper h)
    {
        final BlockPos p = insel(h);
        sobaldGeladen(h, p, R, () -> {
            final BlockPos tuer = p.south(5);
            final var unten = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
            h.getLevel().setBlock(tuer, unten, 2);
            h.getLevel().setBlock(tuer.above(), unten.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
            final Halbgesicht w = ruhig(setze(h, FremdeEntities.HALBGESICHT.get(), p.north(2)));
            w.setzeTuerPause(0);
            final ServerPlayer s = ueberlebender(h, p.south(9));
            h.startSequence().thenWaitUntil(() -> h.assertTrue(w.position().distanceTo(Vec3.atBottomCenterOf(tuer)) < 2.2, "geht zur Tuer: " + w.position().subtract(Vec3.atLowerCornerOf(p))))
                    .thenExecuteAfter(50, () -> {
                        h.assertTrue(w.position().distanceTo(Vec3.atBottomCenterOf(tuer)) < 2.2 && !w.zufrieden() && !h.getLevel().getBlockState(tuer).getValue(DoorBlock.OPEN), "wartet, macht nicht selbst auf");
                        h.getLevel().setBlock(tuer, h.getLevel().getBlockState(tuer).setValue(DoorBlock.OPEN, true), 2);
                    }).thenWaitUntil(() -> h.assertTrue(liegt(h, p, FremdeItems.GESICHTSSCHERBE.get()) > 0, "laesst etwas da")).thenExecuteAfter(5, () -> {
                        h.assertTrue(w.zufrieden() && w.isAlive() && w.position().distanceTo(Vec3.atBottomCenterOf(tuer)) > 5, "und geht");
                        weg(h, s);
                        w.discard();
                        h.getLevel().setBlock(tuer.above(), Blocks.AIR.defaultBlockState(), 18);
                        h.getLevel().setBlock(tuer, Blocks.AIR.defaultBlockState(), 18);
                        raeume(h, p);
                    }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Vergessener

    @GameTest(template = TEMPLATE, batch = "end_vergessener", timeoutTicks = 900)
    public static void vergessenerHoertNur(final GameTestHelper h)
    {
        final BlockPos p = insel(h);
        sobaldGeladen(h, p, R, () -> {
            final Vergessener v = ruhig(setze(h, FremdeEntities.VERGESSENER.get(), p.west(8)));
            final ServerPlayer s = ueberlebender(h, p.east(5));
            s.moveTo(p.getX() + 2.5, p.getY(), p.getZ() + 0.5);
            s.setShiftKeyDown(true);
            h.startSequence().thenExecuteAfter(70, () -> {
                h.getLevel().gameEvent(GameEvent.STEP, s.position(), GameEvent.Context.of(s));
                h.assertTrue(v.spur() == null, "wer schleicht, ist still");
                s.setShiftKeyDown(false);
                h.getLevel().gameEvent(GameEvent.STEP, s.position(), GameEvent.Context.of(s));
                h.assertTrue(v.spur() != null && v.spur().distanceTo(s.position()) < 0.1, "einen Schritt hoert er");
                // Ein Schneeball in die andere Richtung lenkt ihn ab
                final var ball = new net.minecraft.world.entity.projectile.Snowball(h.getLevel(), s);
                h.getLevel().gameEvent(GameEvent.PROJECTILE_LAND, Vec3.atBottomCenterOf(p.offset(-8, 0, 8)), GameEvent.Context.of(ball));
                h.assertTrue(v.spur().z > p.getZ() + 7, "das juengste Geraeusch zaehlt");
            }).thenWaitUntil(() -> h.assertTrue(v.holtAus(), "fegt, wo es war")).thenExecute(() -> h.assertTrue(v.getZ() > p.getZ() + 4, "dort: " + v.position().subtract(Vec3.atLowerCornerOf(p))))
                    .thenWaitUntil(() -> h.assertTrue(v.lauscht(), "und lauscht")).thenExecute(() -> {
                        h.assertTrue(s.getHealth() == s.getMaxHealth() && v.getTarget() == null, "den Stillen findet er nicht");
                        h.getLevel().gameEvent(GameEvent.BLOCK_PLACE, s.position(), GameEvent.Context.of(s));
                    }).thenWaitUntil(() -> h.assertTrue(s.getHealth() < s.getMaxHealth(), "wer laut ist, wird getroffen")).thenExecute(() -> {
                        weg(h, s);
                        v.discard();
                        raeume(h, p);
                    }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Abgrundwal

    @GameTest(template = TEMPLATE, batch = "end_wal", timeoutTicks = 1200)
    public static void walFaengtUndBringtZurInsel(final GameTestHelper h)
    {
        final BlockPos p = insel(h);
        sobaldGeladen(h, p, R + 24, () -> {
            final Abgrundwal wal = setze(h, FremdeEntities.ABGRUNDWAL.get(), p.offset(R + 20, -14, 0));
            final ServerPlayer s = ueberlebender(h, p.east(R - 1));
            s.moveTo(p.getX() + R + 18.5, p.getY() - 6, p.getZ() + 0.5);
            s.fallDistance = 60;
            h.assertFalse(Abgrundwal.stuerzt(s), "hier ist ueberall Boden darunter, da hilft er nicht");
            wal.fange(s);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(s.getVehicle() == wal, "gefangen")).thenExecute(() -> {
                h.assertTrue(s.fallDistance == 0 && s.getHealth() == s.getMaxHealth(), "ohne Schaden");
                wal.trage(Vec3.atBottomCenterOf(p.east(R - 2)));
            }).thenWaitUntil(() -> h.assertTrue(!s.isPassenger(), "abgesetzt: " + wal.position().subtract(Vec3.atLowerCornerOf(p)))).thenExecute(() -> {
                h.assertTrue(s.position().distanceTo(Vec3.atBottomCenterOf(p.east(R - 2))) < 1, "auf der Insel: " + s.position().subtract(Vec3.atLowerCornerOf(p)));
                h.assertTrue(s.getInventory().countItem(FremdeItems.ABGRUNDTRAN.get()) == 1, "etwas Tran bleibt haengen");
                h.assertTrue(wal.zustand() == Abgrundwal.Zustand.TREIBT, "und er zieht weiter");
                weg(h, s);
                wal.discard();
                raeume(h, p);
                TestChunks.freigeben(h, p, R + 24);
            }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "end_wal_b", timeoutTicks = 1200)
    public static void walKommtAufsHorn(final GameTestHelper h)
    {
        final BlockPos p = insel(h);
        sobaldGeladen(h, p, R + 24, () -> {
            final Abgrundwal wal = setze(h, FremdeEntities.ABGRUNDWAL.get(), p.offset(R + 20, -10, 10));
            final ServerPlayer s = ueberlebender(h, p.east(R - 1));
            s.moveTo(p.getX() + R + 0.5, p.getY(), p.getZ() + 0.5, 90, 0);
            s.setOnGround(true);
            final ItemStack horn = new ItemStack(Ausruestung.ABGRUNDHORN.get());
            s.setItemInHand(InteractionHand.MAIN_HAND, horn);
            horn.use(h.getLevel(), s, InteractionHand.MAIN_HAND);
            h.assertTrue(wal.zustand() == Abgrundwal.Zustand.TREIBT && horn.getDamageValue() == 0, "mit dem Blick zur Insel ist kein Platz");
            s.setYRot(-90);
            horn.use(h.getLevel(), s, InteractionHand.MAIN_HAND);
            h.assertTrue(wal.zustand() == Abgrundwal.Zustand.KOMMT && horn.getDamageValue() == 1, "er kommt");
            h.startSequence().thenWaitUntil(() -> h.assertTrue(wal.zustand() == Abgrundwal.Zustand.WARTET, "und wartet: " + wal.position().subtract(s.position()))).thenExecute(() -> {
                h.assertTrue(wal.position().subtract(s.position()).horizontalDistance() < 4.5, "dicht an der Kante: " + wal.position().subtract(s.position()));
                wal.steigEin(s);
                h.assertTrue(s.getVehicle() == wal, "eingestiegen");
            }).thenWaitUntil(() -> h.assertTrue(!s.isPassenger(), "im Testfeld gibt es keine Insel hinter Leere")).thenExecute(() -> {
                h.assertTrue(s.position().distanceTo(new Vec3(p.getX() + R + 0.5, p.getY(), p.getZ() + 0.5)) < 0.5 && wal.zustand() == Abgrundwal.Zustand.TREIBT, "zurueck an die Kante: " + s.position().subtract(Vec3.atLowerCornerOf(p)));
                weg(h, s);
                wal.discard();
                raeume(h, p);
                TestChunks.freigeben(h, p, R + 24);
            }).thenSucceed();
        });
    }
}
