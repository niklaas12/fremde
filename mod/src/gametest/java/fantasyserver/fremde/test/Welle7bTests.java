package fantasyserver.fremde.test;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.ausruestung.Satz;
import fantasyserver.fremde.ausruestung.Wurmzahnspeer;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Lindwurm;
import fantasyserver.fremde.entity.Schuppenaeltester;
import fantasyserver.fremde.entity.Schwingdrache;
import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.ohneKrit;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Welle 7b: Lindwurm und Schwingdrache (docs/fremde/12-drachen.md, Abschnitt 11). Beide suchen weit: Jeder Test mit einem frei handelnden
 * Drachen liegt in einem Batch fuer sich.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle7bTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "welle7b";
    /** Halbe Breite der Halle und des Beckens darin. */
    private static final int HALLE = 14;
    private static final int BECKEN = 6;
    private static final int TIEFE = 4;

    /** Halle mit einem Becken in der Mitte: Der Boden ringsum liegt auf {@code p}, das Wasser reicht bis einen Block darunter. */
    private static BlockPos teich(final GameTestHelper h, final int oben)
    {
        final BlockPos grund = plattform(h, oben, Blocks.STONE, HALLE, TIEFE + 6, true);
        for (int dx = 1 - HALLE; dx < HALLE; dx++)
        {
            for (int dz = 1 - HALLE; dz < HALLE; dz++)
            {
                final Block b = Math.abs(dx) <= BECKEN && Math.abs(dz) <= BECKEN ? Blocks.WATER : Blocks.STONE;
                for (int dy = 0; dy < TIEFE; dy++)
                {
                    h.getLevel().setBlock(grund.offset(dx, dy, dz), b.defaultBlockState(), 2);
                }
            }
        }
        return grund.above(TIEFE);
    }

    private static void teichWeg(final GameTestHelper h, final BlockPos p)
    {
        abbauen(h, p.below(TIEFE), HALLE, TIEFE + 6);
    }

    /** Der Testspieler tickt nicht von selbst: Ohne das gilt er nie als im Wasser. */
    private static void ticken(final GameTestHelper h, final ServerPlayer s)
    {
        h.onEachTick(() -> {
            if (!s.isRemoved())
            {
                s.baseTick();
            }
        });
    }

    /** Fuehrt etwas aus, waehrend jeder Ort als bewohnt gilt. Nur innerhalb eines Ticks. */
    private static void bewohnt(final Runnable was)
    {
        final double alt = Config.RUHE_SCHWELLE.get();
        Config.RUHE_SCHWELLE.set(0.0);
        try
        {
            was.run();
        }
        finally
        {
            Config.RUHE_SCHWELLE.set(alt);
        }
    }

    private static Cow angeleint(final GameTestHelper h, final BlockPos p)
    {
        final Cow rind = starr(h, EntityType.COW, p);
        h.getLevel().setBlock(p.east(), Blocks.OAK_FENCE.defaultBlockState(), 2);
        rind.setLeashedTo(LeashFenceKnotEntity.getOrCreateKnot(h.getLevel(), p.east()), true);
        return rind;
    }

    // ---------------------------------------------------------------- Daten

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void datenDerLindwuermer(final GameTestHelper h)
    {
        final WesenDefinition wurm = WesenRegister.get(Fremde.id("lindwurm"));
        final WesenDefinition drache = WesenRegister.get(Fremde.id("schwingdrache"));
        h.assertTrue(wurm != null && wurm.heimatring() == 3 && drache != null && drache.heimatring() == 4, "Ringe 3 und 4");
        for (final WesenDefinition d : List.of(wurm, drache))
        {
            h.assertTrue(d.wanderzeit() == 0 && d.grenze() == 2, d.id() + ": bleibt im Unbekannten");
            h.assertTrue(d.daten().familie().equals(Fremde.id("lindwuermer")), d.id() + ": Familie");
        }
        // Der Lindwurm kommt nur im Wasser, der Schwingdrache aus dem Flugbann und dazu an der Oberflaeche
        for (final Spawner.Lage lage : Spawner.Lage.values())
        {
            final boolean nass = lage == Spawner.Lage.WASSER || lage == Spawner.Lage.SEE;
            h.assertTrue(Spawner.lagePasst(wurm, Vorkommen.Grund.JA, lage, null) == nass, "Lindwurm: " + lage);
            h.assertTrue(Spawner.lagePasst(drache, Vorkommen.Grund.JA, lage, null) == (lage == Spawner.Lage.OBERFLAECHE), "Schwingdrache: " + lage);
        }
        h.assertTrue(Flugbann.himmelsjaeger(drache), "auch Himmelsjaeger");
        h.assertFalse(Spawner.lagePasst(WesenRegister.get(Fremde.id("sturmschwinge")), Vorkommen.Grund.JA, Spawner.Lage.OBERFLAECHE, null), "die Sturmschwinge nicht");
        h.succeed();
    }

    /** Der Lindwurm braucht einen tiefen, offenen See, der Schwingdrache erscheint in der Luft und zaehlt zu den Caps des Spawners. */
    @GameTest(template = TEMPLATE, batch = "welle7b_spawn", timeoutTicks = 200)
    public static void spawnOrte(final GameTestHelper h)
    {
        final BlockPos p = teich(h, 10);
        sobaldGeladen(h, p, HALLE + 2, () -> {
            h.assertFalse(Lindwurm.spawnOrt(h.getLevel(), p.below()), "Teich zu klein");
            h.assertTrue(Spawner.spawne(h.getLevel(), FremdeEntities.LINDWURM.get(), p.below(), MobSpawnType.EVENT) == null, "der Spawner fragt danach");
            for (int dx = -9; dx <= 9; dx++)
            {
                for (int dz = -9; dz <= 9; dz++)
                {
                    h.getLevel().setBlock(p.offset(dx, -1, dz), Blocks.WATER.defaultBlockState(), 2);
                    h.getLevel().setBlock(p.offset(dx, -2, dz), Blocks.WATER.defaultBlockState(), 2);
                }
            }
            h.assertTrue(Lindwurm.spawnOrt(h.getLevel(), p.below()), "See gross genug");
            final Mob wurm = Spawner.spawne(h.getLevel(), FremdeEntities.LINDWURM.get(), p.below(), MobSpawnType.EVENT);
            h.assertTrue(wurm != null && wurm.getY() < p.getY() - 1, "taucht im Wasser auf");
            teichWeg(h, p);
            final Mob drache = Spawner.spawne(h.getLevel(), FremdeEntities.SCHWINGDRACHE.get(), p, MobSpawnType.EVENT);
            h.assertTrue(drache != null && drache.getY() == p.getY() + Schwingdrache.SPAWN_HOEHE, "erscheint in der Luft");
            h.assertFalse(Spawner.eigenerSpawner(drache), "zaehlt mit");
            drache.discard();
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Lindwurm

    /** Er schwimmt zum Schwimmer, packt ihn, schleppt ihn aufs Trockene und kaempft dort ohne seinen Panzer. */
    @GameTest(template = TEMPLATE, batch = "welle7b_ufer", timeoutTicks = 900)
    public static void lindwurmSchlepptAnsUfer(final GameTestHelper h)
    {
        final BlockPos p = teich(h, 10);
        sobaldGeladen(h, p, HALLE + 2, () -> {
            final ServerPlayer s = ueberlebender(h, p.east(3).below(2));
            s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
            s.setHealth(200);
            ticken(h, s);
            final Lindwurm[] w = new Lindwurm[1];
            h.startSequence().thenWaitUntil(() -> h.assertTrue(s.isInWater(), "noch nicht im Wasser")).thenExecute(() -> w[0] = setze(h, FremdeEntities.LINDWURM.get(), p.west(3).below(3)))
                    .thenWaitUntil(() -> h.assertTrue(w[0].haelt(s), "noch nicht gepackt, Abstand " + w[0].distanceTo(s))).thenExecute(() -> {
                        h.assertTrue(s.getVehicle() == w[0], "haengt im Maul");
                        h.assertTrue(w[0].getArmorValue() == 2 + (int) Lindwurm.WASSER_PANZER, "im Wasser gepanzert: " + w[0].getArmorValue());
                    }).thenWaitUntil(() -> h.assertTrue(!w[0].haelt(s), "haelt noch, bei " + w[0].position().subtract(Vec3.atBottomCenterOf(p)))).thenExecute(() -> {
                        h.assertTrue(!w[0].isInWater() && w[0].onGround(), "an Land: " + w[0].position().subtract(Vec3.atBottomCenterOf(p)));
                        h.assertTrue(s.getY() >= p.getY() - 0.1 && s.getVehicle() == null, "die Beute auch: " + s.position().subtract(Vec3.atBottomCenterOf(p)));
                        h.assertTrue(w[0].griffAbklingen() > 0 && w[0].getTarget() == s, "kaempft an Land weiter");
                    }).thenIdle(3).thenExecute(() -> {
                        h.assertTrue(w[0].getArmorValue() == 2, "an Land verwundbar: " + w[0].getArmorValue());
                        weg(h, s);
                        teichWeg(h, p);
                    }).thenSucceed();
        });
    }

    /** Schleichen befreit nicht, ein Treffer schon. An bewohnten Orten und waehrend der Abklingzeit packt er nicht. */
    @GameTest(template = TEMPLATE, batch = "welle7b_griff", timeoutTicks = 300)
    public static void lindwurmLaesstBeiTrefferLos(final GameTestHelper h)
    {
        final BlockPos p = teich(h, 10);
        sobaldGeladen(h, p, HALLE + 2, () -> {
            final ServerPlayer s = ueberlebender(h, p.below(2));
            ticken(h, s);
            final Lindwurm w = starr(h, FremdeEntities.LINDWURM.get(), p.west(1).below(3));
            h.startSequence().thenWaitUntil(() -> h.assertTrue(s.isInWater() && w.isInWater(), "noch nicht im Wasser")).thenExecute(() -> {
                bewohnt(() -> h.assertFalse(w.packen(s), "nicht an bewohnten Orten"));
                h.assertTrue(w.packen(s), "packt zu");
                s.setShiftKeyDown(true);
                s.stopRiding();
                h.assertTrue(s.getVehicle() == w && w.haelt(s), "Schleichen befreit nicht");
                s.setShiftKeyDown(false);
                h.assertTrue(w.hurt(h.getLevel().damageSources().playerAttack(s), 1f), "getroffen");
                h.assertTrue(s.getVehicle() == null && !w.haelt(s), "ein Treffer befreit");
                h.assertFalse(w.packen(s), "packt nicht gleich wieder");
                // Wer im Griff stirbt, haengt nicht fest
                weg(h, s);
                teichWeg(h, p);
            }).thenSucceed();
        });
    }

    /** Ein Boot nimmt er gleich mit: Es bewegt sich auf ihn zu, der Spieler bleibt darin sitzen. */
    @GameTest(template = TEMPLATE, batch = "welle7b_boot", timeoutTicks = 300)
    public static void lindwurmZiehtDasBoot(final GameTestHelper h)
    {
        final BlockPos p = teich(h, 10);
        sobaldGeladen(h, p, HALLE + 2, () -> {
            final ServerPlayer s = ueberlebender(h, p.east(3));
            final Boat boot = setze(h, EntityType.BOAT, p.east(3));
            s.startRiding(boot, true);
            final Lindwurm w = starr(h, FremdeEntities.LINDWURM.get(), p.west(2).below(3));
            h.startSequence().thenWaitUntil(() -> h.assertTrue(w.isInWater(), "noch nicht im Wasser")).thenExecute(() -> {
                h.assertTrue(w.beute(s) && w.packen(s) && w.schleppt(boot), "packt das Boot");
                h.assertTrue(s.getVehicle() == boot, "der Spieler sitzt noch darin");
                w.ziehen(boot);
                h.assertTrue(boot.getDeltaMovement().x < -0.2, "zieht zu sich: " + boot.getDeltaMovement());
                h.assertTrue(w.hurt(h.getLevel().damageSources().playerAttack(s), 1f) && !w.schleppt(boot), "ein Schlag aus dem Boot befreit");
                weg(h, s);
                teichWeg(h, p);
            }).thenSucceed();
        });
    }

    /** Das angeleinte Rind lockt ihn an Land. Er frisst es, ist satt und kehrt ins Wasser zurueck. */
    @GameTest(template = TEMPLATE, batch = "welle7b_koeder", timeoutTicks = 1500)
    public static void koederLocktIhnAnLand(final GameTestHelper h)
    {
        final BlockPos p = teich(h, 10);
        sobaldGeladen(h, p, HALLE + 2, () -> {
            final Lindwurm w = setze(h, FremdeEntities.LINDWURM.get(), p.west(2).below(3));
            final Cow rind = angeleint(h, p.east(BECKEN + 4));
            h.startSequence().thenWaitUntil(() -> h.assertTrue(w.frisst(), "frisst noch nicht, bei " + w.position().subtract(Vec3.atBottomCenterOf(p)))).thenExecute(() -> {
                h.assertTrue(!rind.isAlive() && !w.isInWater() && w.satt(), "Koeder gefressen, an Land");
                h.assertTrue(w.sucheKoeder() == null, "satt lockt ihn nichts");
            }).thenWaitUntil(() -> h.assertTrue(!w.frisst() && w.isInWater(), "noch nicht zurueck, bei " + w.position().subtract(Vec3.atBottomCenterOf(p))))
                    .thenExecute(() -> teichWeg(h, p)).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle7b_koederregeln", timeoutTicks = 200)
    public static void wasAlsKoederZaehlt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.STONE, 8, 5, true);
        sobaldGeladen(h, p, 10, () -> {
            final Lindwurm w = starr(h, FremdeEntities.LINDWURM.get(), p.west(4));
            final ServerPlayer s = ueberlebender(h, p.south(5));
            final Cow rind = starr(h, EntityType.COW, p);
            h.assertFalse(w.lockt(rind), "ohne Leine nicht");
            rind.setLeashedTo(s, true);
            h.assertFalse(w.lockt(rind), "an der Hand nicht");
            rind.dropLeash(true, false);
            final Cow fest = angeleint(h, p.east(3));
            h.assertTrue(w.lockt(fest) && w.sucheKoeder() == fest, "am Zaun schon");
            bewohnt(() -> h.assertFalse(w.lockt(fest), "nie Weidevieh an bewohnten Orten"));
            final Pig schwein = starr(h, EntityType.PIG, p.north(3));
            schwein.setLeashedTo(LeashFenceKnotEntity.getOrCreateKnot(h.getLevel(), p.east(4)), true);
            h.assertFalse(w.lockt(schwein), "ein Schwein nicht");
            weg(h, s);
            abbauen(h, p, 8, 5);
            h.succeed();
        });
    }

    /** Auf dem Rueckzug laesst er sich nicht aufhalten, bis er im Wasser ist. */
    @GameTest(template = TEMPLATE, batch = "welle7b_rueckzug", timeoutTicks = 900)
    public static void lindwurmZiehtSichZurueck(final GameTestHelper h)
    {
        final BlockPos p = teich(h, 10);
        sobaldGeladen(h, p, HALLE + 2, () -> {
            final Lindwurm w = setze(h, FremdeEntities.LINDWURM.get(), p.east(BECKEN + 4));
            final ServerPlayer s = ueberlebender(h, p.east(BECKEN + 6).north(4));
            h.startSequence().thenIdle(5).thenExecute(() -> {
                w.setTarget(s);
                h.assertTrue(w.getTarget() == s, "kaempft an Land");
                w.zurueckziehen();
                w.setTarget(s);
                h.assertTrue(w.getTarget() == null && w.ziehtSichZurueck(), "laesst ab");
            }).thenWaitUntil(() -> h.assertTrue(w.isInWater(), "noch an Land, bei " + w.position().subtract(Vec3.atBottomCenterOf(p)))).thenExecute(() -> {
                weg(h, s);
                teichWeg(h, p);
            }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Schwingdrache

    /** Er stoesst herab, packt zu, traegt hoechstens 6 Bloecke hoch und laesst fallen. Danach sticht er. */
    @GameTest(template = TEMPLATE, batch = "welle7b_tragen", timeoutTicks = 1500, skyAccess = true)
    public static void schwingdracheTraegtHoch(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.STONE, 10, 4, false);
        sobaldGeladen(h, p, 40, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
            s.setHealth(200);
            final Schwingdrache[] d = new Schwingdrache[1];
            final double[] hoch = {0};
            h.onEachTick(() -> {
                if (d[0] != null && d[0].haelt(s))
                {
                    hoch[0] = Math.max(hoch[0], s.getY() - p.getY());
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(s.tickCount > 62, "noch geschuetzt")).thenExecute(() -> {
                h.assertTrue(Schwingdrache.bodenbeute(s), "Beute am Boden");
                d[0] = setze(h, FremdeEntities.SCHWINGDRACHE.get(), p.above(12).east(8));
                ohneKrit(d[0]);
            }).thenWaitUntil(() -> h.assertTrue(d[0].haelt(s), "noch nicht gepackt, Abstand " + d[0].distanceTo(s))).thenExecute(() -> h.assertTrue(s.getVehicle() == d[0], "haengt an ihm"))
                    .thenWaitUntil(() -> h.assertTrue(!d[0].haelt(s), "traegt noch, Hoehe " + hoch[0])).thenExecute(() -> {
                        h.assertTrue(hoch[0] > Schwingdrache.TRAGHOEHE - 1.2 && hoch[0] <= Schwingdrache.TRAGHOEHE + 0.01, "Traghoehe: " + hoch[0]);
                        h.assertTrue(s.getVehicle() == null && s.getY() <= p.getY() + Schwingdrache.TRAGHOEHE + 0.01, "faellt von dort: " + (s.getY() - p.getY()));
                        h.assertTrue(d[0].griffAbklingen() > 0, "packt nicht gleich wieder");
                        s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                    }).thenWaitUntil(() -> h.assertTrue(s.hasEffect(MobEffects.POISON), "noch nicht gestochen")).thenExecute(() -> {
                        d[0].discard();
                        weg(h, s);
                        abbauen(h, p, 10, 4);
                    }).thenSucceed();
        });
    }

    /** Ein Treffer befreit sofort, Schleichen nicht. An bewohnten Orten und unter einem Dach packt er niemanden. */
    @GameTest(template = TEMPLATE, batch = "welle7b_befreien", timeoutTicks = 300, skyAccess = true)
    public static void trefferBefreitDenGetragenen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.STONE, 5, 6, false);
        sobaldGeladen(h, p, 7, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Schwingdrache d = starr(h, FremdeEntities.SCHWINGDRACHE.get(), p.above(2));
            bewohnt(() -> {
                h.assertFalse(Schwingdrache.bodenbeute(s), "an bewohnten Orten keine Beute");
                h.assertFalse(d.greifen(s), "und packt niemanden");
            });
            h.getLevel().setBlock(p.above(5), Blocks.STONE.defaultBlockState(), 3);
            h.startSequence().thenWaitUntil(() -> TestHilfe.lichtDa(h, !Schwingdrache.bodenbeute(s), "ein Dach rettet")).thenExecute(() -> {
                h.assertFalse(d.greifen(s), "nicht unter einem Dach");
                h.getLevel().setBlock(p.above(5), Blocks.AIR.defaultBlockState(), 3);
            }).thenWaitUntil(() -> TestHilfe.lichtDa(h, Schwingdrache.bodenbeute(s), "wieder freier Himmel")).thenExecute(() -> {
                h.assertTrue(d.greifen(s) && s.getVehicle() == d, "packt zu");
                s.setShiftKeyDown(true);
                s.stopRiding();
                h.assertTrue(d.haelt(s) && s.getVehicle() == d, "Schleichen befreit nicht");
                s.setShiftKeyDown(false);
                h.assertTrue(d.hurt(h.getLevel().damageSources().playerAttack(s), 2f), "getroffen");
                h.assertTrue(!d.haelt(s) && s.getVehicle() == null, "ein Treffer befreit");
                h.assertTrue(s.getY() < p.getY() + 1, "dort, wo er hing: " + (s.getY() - p.getY()));
                h.assertFalse(d.greifen(s), "Abklingzeit");
                weg(h, s);
                abbauen(h, p, 5, 6);
            }).thenSucceed();
        });
    }

    /** Fliegende: Stoss mit Flugbann und Gift. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void schwingdracheBanntFliegende(final GameTestHelper h)
    {
        final BlockPos p = h.absolutePos(new BlockPos(1, 100, 1));
        final Schwingdrache d = starr(h, FremdeEntities.SCHWINGDRACHE.get(), p);
        final Pig ziel = starr(h, EntityType.PIG, p.south(2));
        h.assertTrue(d.inReichweite(ziel) && d.stossen(ziel), "Stoss trifft");
        final var bann = ziel.getEffect(FremdeEffekte.FLUGBANN);
        h.assertTrue(bann != null && bann.getDuration() >= (Schwingdrache.BANN_SEKUNDEN - 1) * 20, "Flugbann");
        h.assertTrue(ziel.hasEffect(MobEffects.POISON) && !ziel.hasEffect(MobEffects.SLOW_FALLING), "Gift, kein Langsamer Fall");
        h.assertTrue(d.stossPause() > 0, "steigt wieder auf");
        ziel.discard();
        d.discard();
        h.succeed();
    }

    // ---------------------------------------------------------------- Gegenstaende

    /** Lederschwingen tragen im Gleitflug, Raketen zuenden nicht, und der Flugbann beendet den Flug. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void lederschwingenGleitenNur(final GameTestHelper h)
    {
        final ServerPlayer s = ueberlebender(h, h.absolutePos(new BlockPos(1, 60, 1)));
        final ItemStack schwingen = new ItemStack(Ausruestung.LEDERSCHWINGEN.get());
        h.assertTrue(schwingen.canElytraFly(s), "traegt");
        h.assertTrue(schwingen.getItem().isValidRepairItem(schwingen, new ItemStack(FremdeItems.SCHWINGENLEDER.get())), "mit Schwingenleder zu flicken");
        s.setItemSlot(EquipmentSlot.CHEST, schwingen);
        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FIREWORK_ROCKET, 3));
        s.startFallFlying();
        h.assertTrue(NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(s, InteractionHand.MAIN_HAND)).isCanceled(), "Rakete zuendet nicht");
        s.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
        h.assertFalse(NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(s, InteractionHand.MAIN_HAND)).isCanceled(), "mit Elytren schon");
        s.setItemSlot(EquipmentSlot.CHEST, schwingen);
        h.assertTrue(Flugbann.durchsetzen(s) && !s.isFallFlying(), "der Flugbann gilt auch hier");
        weg(h, s);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "welle7b_waffen", timeoutTicks = 200)
    public static void waffenUndRuestungDerDrachen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 6, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Pig nass = starr(h, EntityType.PIG, p.east(2));
            final Pig trocken = starr(h, EntityType.PIG, p.west(2));
            h.getLevel().setBlock(p.east(2), Blocks.WATER.defaultBlockState(), 2);
            final ItemStack speer = new ItemStack(Ausruestung.WURMZAHNSPEER.get());
            final ItemStack dolch = new ItemStack(Ausruestung.STACHELDOLCH.get());
            h.startSequence().thenWaitUntil(() -> h.assertTrue(nass.isInWater(), "noch nicht nass")).thenExecute(() -> {
                final var schlag = h.getLevel().damageSources().playerAttack(s);
                h.assertTrue(speer.getItem().getAttackDamageBonus(nass, 8f, schlag) == Wurmzahnspeer.IM_WASSER, "Harpune im Wasser");
                h.assertTrue(speer.getItem().getAttackDamageBonus(trocken, 8f, schlag) == 0, "an Land ein Speer");
                dolch.getItem().hurtEnemy(dolch, trocken, s);
                h.assertTrue(trocken.hasEffect(MobEffects.POISON), "der Dolch vergiftet");
                final double[] werte = new double[2];
                new ItemStack(Ausruestung.RUESTUNGEN.get(Satz.LINDWURM).get(ArmorItem.Type.CHESTPLATE).get()).forEachModifier(EquipmentSlot.CHEST, (attribut, wert) -> {
                    werte[0] += attribut.equals(NeoForgeMod.SWIM_SPEED) ? wert.amount() : 0;
                    werte[1] += attribut.equals(Attributes.KNOCKBACK_RESISTANCE) ? wert.amount() : 0;
                });
                h.assertTrue(Math.abs(werte[0] - 0.1) < 1e-4 && Math.abs(werte[1] - 0.1) < 1e-4, "Schwimmen und Standfestigkeit: " + werte[0] + ", " + werte[1]);
                weg(h, s);
                abbauen(h, p, 5, 4);
            }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void aeltesterTauschtLindwurmschuppen(final GameTestHelper h)
    {
        final Schuppenaeltester alt = FremdeEntities.SCHUPPENAELTESTER.get().create(h.getLevel());
        h.assertTrue(alt.getOffers().stream().anyMatch(o -> o.getResult().is(FremdeItems.LINDWURMSCHUPPE.get()) && o.getBaseCostA().is(Items.GOLD_INGOT)), "Gold gegen Schuppen");
        h.assertTrue(alt.getOffers().stream().anyMatch(o -> o.getResult().is(FremdeItems.SCHUPPENTOTEM_ITEM.get())), "das Totem bleibt");
        alt.discard();
        h.succeed();
    }
}
