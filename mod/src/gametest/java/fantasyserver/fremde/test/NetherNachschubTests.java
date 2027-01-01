package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.ausruestung.Reiherfaecher;
import fantasyserver.fremde.ausruestung.Spuerzahn;
import fantasyserver.fremde.entity.Aschenhase;
import fantasyserver.fremde.entity.Beziehungen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Glutreiher;
import fantasyserver.fremde.entity.Kettenhund;
import fantasyserver.fremde.entity.Lebensweise;
import fantasyserver.fremde.entity.Russwolke;
import fantasyserver.fremde.entity.Schwammbaer;
import fantasyserver.fremde.entity.Seelenschlinger;
import fantasyserver.fremde.entity.Warzling;
import fantasyserver.fremde.entity.Wirrhirsch;
import fantasyserver.fremde.fluch.Erloesung;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.ohneKrit;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Nether-Nachschub 0.13.0: sechs Arten und ihre Gegenstaende (docs/fremde/17-nether-nachschub.md). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NetherNachschubTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 12;
    private static final int HOCH = 6;

    private NetherNachschubTests()
    {
    }

    private static <M extends Mob> M wach(final GameTestHelper h, final EntityType<M> art, final BlockPos p)
    {
        final M m = setze(h, art, p);
        m.getPersistentData().putInt(Lebensweise.RHYTHMUS, (int) Math.floorMod(12000 - h.getLevel().getGameTime(), 24000L));
        return m;
    }

    private static int liegt(final GameTestHelper h, final BlockPos p, final ItemLike was)
    {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(R + 2), i -> i.getItem().is(was.asItem())).stream().mapToInt(i -> i.getItem().getCount()).sum();
    }

    private static void haelt(final ServerPlayer s, final ItemStack was)
    {
        s.setItemInHand(InteractionHand.MAIN_HAND, was);
    }

    private static void schaut(final ServerPlayer s, final Vec3 wohin)
    {
        s.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, wohin);
    }

    // ---------------------------------------------------------------- Aschenhase

    @GameTest(template = TEMPLATE, batch = "nachschub_hase", timeoutTicks = 1600)
    public static void haseGraebtSichEin(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final Aschenhase hase = wach(h, FremdeEntities.ASCHENHASE.get(), p.east(3));
            final ServerPlayer s = ueberlebender(h, p.west(1));
            s.setShiftKeyDown(true);
            final float hoch = hase.getBbHeight();
            final Kettenhund[] hund = new Kettenhund[1];
            h.startSequence().thenExecuteFor(60, () -> h.assertTrue(!hase.vergraben(), "Vor einem Schleichenden vergraebt er sich nicht"))
                    .thenExecute(() -> {
                        s.setShiftKeyDown(false);
                        s.setSprinting(true);
                        s.setPos(hase.getX() - 3, hase.getY(), hase.getZ());
                    })
                    .thenWaitUntil(() -> h.assertTrue(hase.vergraben(), "Wer auf ihn zurennt, vor dem graebt er sich ein"))
                    .thenExecute(() -> {
                        h.assertTrue(hase.getBbHeight() < hoch * 0.6f, "nur die Ohren schauen heraus");
                        s.setSprinting(false);
                        s.setPos(p.getX() - 9, p.getY(), p.getZ());
                        s.setShiftKeyDown(true);
                        hund[0] = wach(h, FremdeEntities.KETTENHUND.get(), p.offset(0, 0, 5));
                        h.assertTrue(Beziehungen.beute(hund[0], hase), "Beute ist er trotzdem");
                    })
                    .thenExecuteFor(90, () -> {
                        Beziehungen.wecke(hund[0]);
                        h.assertTrue(!Beziehungen.jagt(hund[0], hase), "vergraben findet ihn kein Jaeger");
                    })
                    .thenExecute(() -> {
                        h.assertTrue(hase.vergraben(), "bleibt unten, solange der Hund da ist");
                        hund[0].discard();
                        s.setPos(hase.getX() - 1, hase.getY(), hase.getZ());
                        haelt(s, new ItemStack(Items.IRON_SHOVEL));
                        s.interactOn(hase, InteractionHand.MAIN_HAND);
                        h.assertTrue(!hase.vergraben() && hase.getHealth() == hase.getMaxHealth() && s.getMainHandItem().getDamageValue() == 1, "unversehrt herausgehoben");
                        h.assertTrue(liegt(h, p, FremdeItems.ASCHENFLAUM) == 1, "Aschenflaum bleibt zurueck");
                    })
                    .thenExecuteAfter(Aschenhase.PAUSE + 5, () -> hase.grabe())
                    .thenWaitUntil(() -> {
                        hase.grabe();
                        h.assertTrue(hase.vergraben(), "graebt sich wieder ein");
                    })
                    .thenExecute(() -> {
                        s.getInventory().clearContent();
                        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(R)).forEach(ItemEntity::discard);
                        haelt(s, new ItemStack(Items.IRON_SHOVEL));
                        s.interactOn(hase, InteractionHand.MAIN_HAND);
                        h.assertTrue(!hase.vergraben() && liegt(h, p, FremdeItems.ASCHENFLAUM) == 0, "so bald kein zweiter Flaum");
                    })
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, R, HOCH);
                        h.succeed();
                    });
        });
    }

    // ---------------------------------------------------------------- Warzling

    @GameTest(template = TEMPLATE, batch = "nachschub_warzling", timeoutTicks = 1600)
    public static void warzlingIstNurEinPilz(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.CRIMSON_NYLIUM, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final Warzling w = wach(h, FremdeEntities.WARZLING.get(), p.east(3));
            final ServerPlayer s = ueberlebender(h, p.west(6));
            final Vec3[] ort = new Vec3[1];
            final boolean[] hin = {true};
            h.onEachTick(() -> {
                if (w.isAlive())
                {
                    schaut(s, hin[0] ? w.position().add(0, 0.5, 0) : s.getEyePosition().scale(2).subtract(w.position()));
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(w.getarnt(), "Sieht jemand hin, ist er ein Pilz"))
                    .thenExecuteAfter(5, () -> ort[0] = w.position())
                    .thenExecuteFor(200, () -> h.assertTrue(w.getarnt() && w.position().distanceToSqr(ort[0]) < 0.01, "Solange jemand hinsieht, steht er still"))
                    .thenExecute(() -> hin[0] = false)
                    .thenWaitUntil(() -> h.assertTrue(!w.getarnt() && w.position().distanceToSqr(ort[0]) > 0.3, "Unbeobachtet laeuft er herum"))
                    .thenExecute(() -> {
                        s.setPos(w.getX() - 1, w.getY(), w.getZ());
                        haelt(s, new ItemStack(Items.BONE_MEAL, 5));
                        s.interactOn(w, InteractionHand.MAIN_HAND);
                        h.assertTrue(liegt(h, p, FremdeItems.GLUTSPORE) == 1 && s.getMainHandItem().getCount() == 4, "Knochenmehl gegen eine Glutspore");
                        s.interactOn(w, InteractionHand.MAIN_HAND);
                        h.assertTrue(liegt(h, p, FremdeItems.GLUTSPORE) == 1 && s.getMainHandItem().getCount() == 4, "so bald keine zweite, und nichts verbraucht");
                        final BlockPos feld = w.blockPosition().offset(2, 0, 1);
                        h.getLevel().setBlock(feld.below(), Blocks.SOUL_SAND.defaultBlockState(), 2);
                        h.getLevel().setBlock(feld, Blocks.NETHER_WART.defaultBlockState(), 2);
                        h.assertTrue(w.duenge() == 1 && h.getLevel().getBlockState(feld).getValue(NetherWartBlock.AGE) == 1, "Netherwarze waechst");
                        final Husk husk = starr(h, EntityType.HUSK, w.blockPosition().west(2));
                        w.hurt(h.getLevel().damageSources().mobAttack(husk), 1);
                        h.assertTrue(husk.hasEffect(MobEffects.BLINDNESS) && !w.getarnt(), "Wer ihn schlaegt, sieht nichts mehr");
                        weg(h, s);
                        abbauen(h, p, R, HOCH);
                        h.succeed();
                    });
        });
    }

    // ---------------------------------------------------------------- Schwammbaer

    @GameTest(template = TEMPLATE, batch = "nachschub_baer", timeoutTicks = 2400)
    public static void schwammbaerWirdGeerntet(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.CRIMSON_NYLIUM, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final Schwammbaer b = wach(h, FremdeEntities.SCHWAMMBAER.get(), p.east(3));
            final ServerPlayer s = ueberlebender(h, p);
            haelt(s, new ItemStack(Items.SHEARS));
            s.interactOn(b, InteractionHand.MAIN_HAND);
            final int n = liegt(h, p, FremdeItems.RUECKENPILZ);
            h.assertTrue(b.geerntet() && n >= 2 && n <= 3, "2 bis 3 Rueckenpilze, sind " + n);
            s.interactOn(b, InteractionHand.MAIN_HAND);
            h.assertTrue(liegt(h, p, FremdeItems.RUECKENPILZ) == n, "erst nachwachsen lassen");
            b.setzeGeerntet(false);
            b.wuetend(s);
            h.assertTrue(b.getTarget() == s, "wuetend");
            b.setTarget(null);
            b.setLastHurtByMob(null);
            s.setPos(p.getX() - 9, p.getY(), p.getZ());
            s.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            h.assertTrue(!b.schlaeft() && !b.hungrig(), "kein Winterschlaf, kein Fruehlingshunger");
            final Warzling w = wach(h, FremdeEntities.WARZLING.get(), p.west(3));
            h.assertTrue(Beziehungen.beute(b, w), "Warzlinge sind Beute");
            h.startSequence().thenWaitUntil(() -> {
                Beziehungen.wecke(b);
                h.assertTrue(w.isDeadOrDying(), "der Warzling lebt noch, Baer in " + b.distanceTo(w));
            }).thenExecute(() -> {
                weg(h, s);
                abbauen(h, p, R, HOCH);
                h.succeed();
            });
        });
    }

    // ---------------------------------------------------------------- Wirrhirsch

    @GameTest(template = TEMPLATE, batch = "nachschub_hirsch", timeoutTicks = 1600)
    public static void dieGanzeHerdeSpringt(final GameTestHelper h)
    {
        final int r = 16;
        final BlockPos p = plattform(h, 20, Blocks.WARPED_NYLIUM, r, HOCH, true);
        // Ein Lavasee an einer Seite: Dorthin springt keiner
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(5, -1, -r + 1), p.offset(r - 1, -1, r - 1)))
        {
            h.getLevel().setBlock(q.below(), Blocks.STONE.defaultBlockState(), 2);
            h.getLevel().setBlock(q, Blocks.LAVA.defaultBlockState(), 2);
        }
        sobaldGeladen(h, p, r, () -> {
            final List<Wirrhirsch> herde = List.of(wach(h, FremdeEntities.WIRRHIRSCH.get(), p), wach(h, FremdeEntities.WIRRHIRSCH.get(), p.south(3)),
                    wach(h, FremdeEntities.WIRRHIRSCH.get(), p.north(3)));
            final ServerPlayer s = ueberlebender(h, p.west(7));
            s.setShiftKeyDown(true);
            final Map<Wirrhirsch, Vec3> vorher = new LinkedHashMap<>();
            h.startSequence().thenExecuteFor(60, () -> h.assertTrue(herde.stream().noneMatch(Wirrhirsch::flackert), "Wer schleicht, erschreckt niemanden"))
                    .thenExecute(() -> {
                        herde.forEach(w -> vorher.put(w, w.position()));
                        s.setShiftKeyDown(false);
                        herde.getFirst().hurt(h.getLevel().damageSources().playerAttack(s), 1);
                        h.assertTrue(herde.stream().allMatch(Wirrhirsch::flackert), "die ganze Herde");
                    })
                    .thenExecuteAfter(6, () -> herde.forEach(w -> h.assertTrue(w.position().distanceTo(vorher.get(w)) >= Wirrhirsch.WEIT_MIN - 1.5,
                            "steht woanders: " + w.position().distanceTo(vorher.get(w)))))
                    .thenExecute(() -> {
                        for (int i = 0; i < 200; i++)
                        {
                            final Vec3 v = Wirrhirsch.platz(h.getLevel(), herde.getFirst(), 4, 11, null);
                            h.assertTrue(v == null || v.x < p.getX() + 4 && h.getLevel().getBlockState(BlockPos.containing(v).below()).is(Blocks.WARPED_NYLIUM), "nie an die Lava: " + v);
                        }
                        weg(h, s);
                        abbauen(h, p.below(), r, HOCH + 1);
                        h.succeed();
                    });
        });
    }

    // ---------------------------------------------------------------- Seelenschlinger

    @GameTest(template = TEMPLATE, batch = "nachschub_schlinger", timeoutTicks = 3000)
    public static void schlingerHoertNurSchritte(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.SOUL_SAND, R, HOCH, true);
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(4, -1, -R), p.offset(R, -1, R)))
        {
            h.getLevel().setBlock(q, Blocks.NETHERRACK.defaultBlockState(), 2);
        }
        sobaldGeladen(h, p, R, () -> {
            final Seelenschlinger e = setze(h, FremdeEntities.SEELENSCHLINGER.get(), p.west(6));
            final ServerPlayer s = ueberlebender(h, p);
            // 0 steht, 1 geht auf Seelensand, 2 geht auf Netherrack
            final int[] wie = {0};
            h.onEachTick(() -> {
                s.setHealth(s.getMaxHealth());
                e.setHealth(e.getMaxHealth());
                final double weg = Math.abs((h.getTick() * 0.2) % 8 - 4) - 2;
                if (wie[0] > 0)
                {
                    s.setPos(p.getX() + (wie[0] == 1 ? 0.5 : 8.5), p.getY(), p.getZ() + 0.5 + weg);
                }
                h.assertTrue(e.getX() < p.getX() + 4, "verlaesst den Seelensand nie");
            });
            h.startSequence().thenExecuteFor(120, () -> h.assertTrue(e.getTarget() == null, "Wer still steht, den hoert er nicht"))
                    .thenExecute(() -> {
                        s.setShiftKeyDown(true);
                        wie[0] = 1;
                    })
                    .thenExecuteFor(80, () -> h.assertTrue(e.getTarget() == null, "Wer schleicht, auch nicht"))
                    .thenExecute(() -> {
                        s.setShiftKeyDown(false);
                        s.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ausruestung.LEISE_SOHLEN.get()));
                    })
                    .thenExecuteFor(80, () -> h.assertTrue(e.getTarget() == null, "Leise Sohlen auch nicht"))
                    .thenExecute(() -> {
                        s.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
                        wie[0] = 2;
                    })
                    .thenExecuteFor(80, () -> h.assertTrue(e.getTarget() == null, "Wer nicht auf Seelensand geht, auch nicht"))
                    .thenExecute(() -> wie[0] = 1)
                    .thenWaitUntil(() -> h.assertTrue(e.getTarget() == s, "Schritte hoert er"))
                    .thenWaitUntil(() -> h.assertTrue(e.greiftAn(), "bricht aus"))
                    .thenExecute(() -> wie[0] = 0)
                    .thenExecuteAfter(200, () -> h.assertTrue(e.getTarget() == null, "Wer stehen bleibt, den vergisst er"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, R, HOCH);
                        h.succeed();
                    });
        });
    }

    @GameTest(template = TEMPLATE, batch = "nachschub_schlinger_b", timeoutTicks = 800)
    public static void schlingerStrandet(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.SOUL_SOIL, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final Seelenschlinger e = setze(h, FremdeEntities.SEELENSCHLINGER.get(), p);
            ohneKrit(e);
            final Pig[] schwein = new Pig[1];
            final var schaden = new Object()
            {
                float von(final float menge)
                {
                    e.setHealth(e.getMaxHealth());
                    e.invulnerableTime = 0;
                    e.hurt(h.getLevel().damageSources().magic(), menge);
                    return e.getMaxHealth() - e.getHealth();
                }
            };
            h.assertTrue(e.taucht() && schaden.von(8) == 4, "im Sand nur halb");
            e.brichAus(p.getBottomCenter().add(3, 0, 0));
            h.startSequence().thenExecuteFor(Seelenschlinger.AUSHOLEN - 3, () -> h.assertTrue(e.greiftAn() && !e.gestrandet(), "holt aus"))
                    .thenWaitUntil(() -> h.assertTrue(e.gestrandet(), "Fehlbiss: gestrandet"))
                    .thenExecute(() -> h.assertTrue(schaden.von(8) == 16, "gestrandet doppelt"))
                    .thenExecuteAfter(Seelenschlinger.GESTRANDET + 5, () -> h.assertTrue(e.taucht(), "taucht wieder ab"))
                    .thenExecute(() -> {
                        schwein[0] = starr(h, EntityType.PIG, e.blockPosition().east(3));
                        e.brichAus(schwein[0].position());
                    })
                    .thenWaitUntil(() -> h.assertTrue(schwein[0].getHealth() < schwein[0].getMaxHealth(), "Biss"))
                    .thenExecuteAfter(20, () -> h.assertTrue(e.taucht(), "nach einem Treffer strandet er nicht"))
                    .thenExecute(() -> {
                        abbauen(h, p, R, HOCH);
                        h.succeed();
                    });
        });
    }

    // ---------------------------------------------------------------- Glutreiher

    @GameTest(template = TEMPLATE, batch = "nachschub_reiher", timeoutTicks = 4000)
    public static void reiherWatetUndFischt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, R, HOCH, true);
        // Seichte Lava, dahinter tiefe
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(2, -4, -R + 1), p.offset(R - 1, -1, R - 1)))
        {
            final int tief = q.getX() - p.getX() < 7 ? 1 : 3;
            h.getLevel().setBlock(q, (q.getY() >= p.getY() - tief ? Blocks.LAVA : Blocks.NETHERRACK).defaultBlockState(), 2);
        }
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(1, -4, -R), p.offset(R, -2, R)))
        {
            if (q.getX() == p.getX() + 1 || q.getX() == p.getX() + R || Math.abs(q.getZ() - p.getZ()) == R)
            {
                h.getLevel().setBlock(q, Blocks.NETHERRACK.defaultBlockState(), 2);
            }
        }
        sobaldGeladen(h, p, R, () -> {
            final Glutreiher r = wach(h, FremdeEntities.GLUTREIHER.get(), p.west(3));
            h.onEachTick(() -> h.assertTrue(r.isRemoved() || r.getY() > p.getY() - 1.2 && r.getHealth() == r.getMaxHealth(), "nie in die tiefe Lava und nie verletzt: " + r.position()));
            h.startSequence().thenWaitUntil(() -> h.assertTrue(r.isInLava() && Glutreiher.seicht(h.getLevel(), r.blockPosition()), "watet in seichter Lava"))
                    .thenWaitUntil(() -> h.assertTrue(r.fischt(), "fischt"))
                    .thenExecute(() -> {
                        r.feder(h.getLevel());
                        final var federn = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(R), i -> i.getItem().is(FremdeItems.GLUTFEDER));
                        // Beim Fischen kann er vorher schon eine verloren haben
                        h.assertTrue(!federn.isEmpty() && federn.stream().noneMatch(f -> h.getLevel().getFluidState(f.blockPosition()).is(net.minecraft.tags.FluidTags.LAVA)),
                                "Die Feder treibt ans Ufer: " + federn);
                        r.discard();
                        abbauen(h, p.below(4), R, HOCH + 4);
                        h.succeed();
                    });
        });
    }

    // ---------------------------------------------------------------- Gegenstaende

    @GameTest(template = TEMPLATE, batch = "nachschub_dinge", timeoutTicks = 800)
    public static void wasManDarausMacht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            haelt(s, new ItemStack(Ausruestung.RAUCHBEUTEL.get(), 2));
            s.getMainHandItem().use(h.getLevel(), s, InteractionHand.MAIN_HAND);
            final Husk husk = starr(h, EntityType.HUSK, p.east(8));
            h.assertTrue(Russwolke.verbirgt(husk, s) && s.getMainHandItem().getCount() == 1, "Rauchbeutel: verborgen, einer verbraucht");

            final BlockPos feld = p.south(3);
            h.getLevel().setBlock(feld.below(), Blocks.SOUL_SAND.defaultBlockState(), 2);
            h.getLevel().setBlock(feld, Blocks.NETHER_WART.defaultBlockState(), 2);
            haelt(s, new ItemStack(Ausruestung.SPORENDUENGER.get(), 5));
            for (int i = 0; i < 5; i++)
            {
                s.getMainHandItem().useOn(new UseOnContext(s, InteractionHand.MAIN_HAND, new BlockHitResult(feld.getCenter(), Direction.UP, feld, false)));
            }
            final BlockState warze = h.getLevel().getBlockState(feld);
            h.assertTrue(warze.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE && s.getMainHandItem().getCount() == 2, "Sporenduenger: drei Stufen, drei verbraucht");

            final Pig nah = starr(h, EntityType.PIG, p.west(3));
            final Pig fern = starr(h, EntityType.PIG, p.west(9));
            List.of(s, nah, fern, husk).forEach(l -> l.setRemainingFireTicks(200));
            h.getLevel().setBlock(p.north(2), Blocks.FIRE.defaultBlockState(), 2);
            Reiherfaecher.loesche(h.getLevel(), s);
            h.assertTrue(s.getRemainingFireTicks() <= 0 && nah.getRemainingFireTicks() <= 0 && fern.getRemainingFireTicks() > 0 && husk.getRemainingFireTicks() > 0,
                    "Reiherfaecher: du und wer nah ist, kein Feind");
            h.assertTrue(h.getLevel().getBlockState(p.north(2)).isAir(), "und die Flammen");

            haelt(s, new ItemStack(Ausruestung.SCHWAMMSUPPE.get()));
            s.getFoodData().setFoodLevel(5);
            final ItemStack rest = s.getMainHandItem().finishUsingItem(h.getLevel(), s);
            h.assertTrue(s.getFoodData().getFoodLevel() == 14 && (rest.is(Items.BOWL) || s.getInventory().contains(new ItemStack(Items.BOWL))), "Schwammsuppe: satt, die Schuessel bleibt");

            haelt(s, ItemStack.EMPTY);
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Ausruestung.SPUERZAHN.get()));
            husk.setDeltaMovement(0.1, 0, 0);
            husk.setOnGround(true);
            h.assertTrue(Spuerzahn.spuere(s) == 0 && Spuerzahn.spuere(s) == 0, "Spuerzahn: aufrecht nichts");
            s.setShiftKeyDown(true);
            Spuerzahn.spuere(s);
            h.assertTrue(Spuerzahn.spuere(s) == 1 && husk.hasEffect(MobEffects.GLOWING) && !nah.hasEffect(MobEffects.GLOWING), "Spuerzahn: nur, was sich bewegt");
            s.setPos(s.getX() + 1, s.getY(), s.getZ());
            h.assertTrue(Spuerzahn.spuere(s) == 0, "Spuerzahn: nur im Stillstand");

            final Vec3 vorher = nah.position();
            final var pfeil = Ausruestung.WIRRPFEIL.get().asProjectile(h.getLevel(), nah.position().add(0, 0.5, -2), new ItemStack(Ausruestung.WIRRPFEIL.get()), Direction.SOUTH);
            pfeil.setDeltaMovement(0, 0, 1);
            h.getLevel().addFreshEntity(pfeil);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(nah.position().distanceTo(vorher) > 3, "Wirrpfeil: steht woanders")).thenExecute(() -> {
                h.assertTrue(nah.position().distanceTo(vorher) < 11, "aber nicht zu weit");
                weg(h, s);
                abbauen(h, p, R, HOCH);
                h.succeed();
            });
        });
    }

    // ---------------------------------------------------------------- Erloesen, Heimat

    @GameTest(template = TEMPLATE, batch = "nachschub_erloesen", timeoutTicks = 400)
    public static void erloestWerdenSieWiederTiere(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.SOUL_SAND, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final ServerPlayer s = ueberlebender(h, p.south(8));
            final Map<EntityType<? extends Mob>, EntityType<? extends Mob>> soll = new LinkedHashMap<>();
            soll.put(FremdeEntities.ASCHENHASE.get(), FremdeEntities.DISTELHASE.get());
            soll.put(FremdeEntities.WARZLING.get(), FremdeEntities.PILZLING.get());
            soll.put(FremdeEntities.SCHWAMMBAER.get(), FremdeEntities.MOORBAER.get());
            soll.put(FremdeEntities.WIRRHIRSCH.get(), FremdeEntities.SPORENHIRSCH.get());
            soll.put(FremdeEntities.GLUTREIHER.get(), FremdeEntities.RIESENLAEUFER.get());
            int i = 0;
            for (final EntityType<? extends Mob> art : soll.keySet())
            {
                final Mob m = setze(h, art, p.offset(i++ * 4 - 8, 0, 0));
                h.assertTrue(Erloesung.verflucht(m), art.toShortString() + " ist verflucht");
                Erloesung.beginne(m, s);
                Erloesung.verkuerze(m, 5);
            }
            final Mob schlinger = setze(h, FremdeEntities.SEELENSCHLINGER.get(), p.offset(0, 0, -6));
            Erloesung.beginne(schlinger, s);
            Erloesung.verkuerze(schlinger, 5);
            h.startSequence().thenExecuteAfter(12, () -> {
                soll.forEach((art, tier) -> h.assertTrue(h.getLevel().getEntities(tier, new AABB(p).inflate(R), Erloesung::erloest).size() == 1, art.toShortString() + " wird " + tier.toShortString()));
                h.assertTrue(schlinger.isRemoved() && liegt(h, p, FremdeItems.SCHLINGERZAHN) == 1, "Der Seelenschlinger geht und laesst einen Zahn zurueck");
                weg(h, s);
                abbauen(h, p, R, HOCH);
                h.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "nether_welt")
    public static void heimatDesNachschubs(final GameTestHelper h)
    {
        h.assertTrue(NetherTiereTests.arten(h, 1, Biomes.NETHER_WASTES).contains("aschenhase"), "Aschenhase ab Ring 1");
        h.assertTrue(NetherTiereTests.arten(h, 2, Biomes.CRIMSON_FOREST).containsAll(List.of("warzling", "schwammbaer")) && !NetherTiereTests.arten(h, 1, Biomes.CRIMSON_FOREST).contains("warzling"),
                "Warzling und Schwammbaer ab Ring 2");
        h.assertTrue(NetherTiereTests.arten(h, 3, Biomes.WARPED_FOREST).contains("wirrhirsch") && !NetherTiereTests.arten(h, 2, Biomes.WARPED_FOREST).contains("wirrhirsch"), "Wirrhirsch ab Ring 3");
        h.assertTrue(NetherTiereTests.arten(h, 3, Biomes.SOUL_SAND_VALLEY).contains("seelenschlinger") && !NetherTiereTests.arten(h, 3, Biomes.NETHER_WASTES).contains("seelenschlinger"),
                "Seelenschlinger nur im Seelensandtal");
        h.assertTrue(!NetherTiereTests.arten(h, 4, Biomes.NETHER_WASTES).contains("glutreiher"), "Glutreiher nur am Lavaufer");
        h.succeed();
    }
}
