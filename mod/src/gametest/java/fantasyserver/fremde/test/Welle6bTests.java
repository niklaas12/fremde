package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.Brockengespenst;
import fantasyserver.fremde.entity.Dornling;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Hemann;
import fantasyserver.fremde.entity.Holzweibel;
import fantasyserver.fremde.entity.Jagdhund;
import fantasyserver.fremde.entity.Rotauge;
import fantasyserver.fremde.entity.SchwarzerHund;
import fantasyserver.fremde.entity.WilderJaeger;
import fantasyserver.fremde.fuerst.Fuersten;
import fantasyserver.fremde.kryptid.Kryptiden;
import fantasyserver.fremde.kryptid.Vorzeichen;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.wesen.FrontStand;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.Blocks;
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

/**
 * Welle 6b: Vorboten und Waldspuk (docs/fremde/10-kryptiden.md, Abschnitte 3.5 und 3.6). Der Hund sucht einsame Spieler im Umkreis von
 * 32 Bloecken: Die Tests liegen deshalb mindestens 40 Bloecke uebereinander. Die Jagd liest die Hoehenkarte und muss ganz oben liegen.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle6bTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "welle6b";

    private static int stufe(final ServerPlayer s, final String art)
    {
        return Bestiarium.wissen(s).stufe(Fremde.id(art));
    }

    /** Klasse, Ereigniswesen nicht im normalen Spawner, Vorstoss-Rechnung. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void vorbotenGrundlagen(final GameTestHelper h)
    {
        for (final String n : List.of("rotauge", "schwarzer_hund", "brockengespenst", "hemann", "wilder_jaeger"))
        {
            h.assertTrue(Kryptiden.kryptid(WesenRegister.get(Fremde.id(n))), n + " ist ein Kryptid");
        }
        h.assertTrue(Art.get(Fremde.id("huettenmops")) != null, "Huettenmops im Bestiarium");
        for (final String n : List.of("rotauge", "brockengespenst", "wilder_jaeger"))
        {
            h.assertFalse(Spawner.ortPasst(WesenRegister.get(Fremde.id(n)), Vorkommen.Grund.JA, Spawner.Lage.OBERFLAECHE, "sommer"), n + " nur als Ereignis");
        }
        for (final String n : List.of("schwarzer_hund", "hemann"))
        {
            h.assertTrue(Spawner.ortPasst(WesenRegister.get(Fremde.id(n)), Vorkommen.Grund.JA, Spawner.Lage.OBERFLAECHE, "sommer"), n + " normal");
        }
        final WesenDefinition d = WesenRegister.alle().stream().filter(x -> Ruhe.feindlich(x) && !x.ausserhalb() && !Fuersten.istFuerst(x)
                && x.wanderzeit() > 10 && x.heimatring() > x.grenze()).findFirst().orElseThrow();
        final FrontStand start = new FrontStand(d.heimatring(), 0);
        h.assertTrue(Vorzeichen.vorstoss(d, start, d.wanderzeit() - 1, d.heimatring() - 1), "einen Tag vor dem Einruecken");
        h.assertFalse(Vorzeichen.vorstoss(d, start, d.wanderzeit() - 1, d.heimatring()), "anderer Ring");
        h.assertFalse(Vorzeichen.vorstoss(d, start, d.wanderzeit() - 5, d.heimatring() - 1), "zu frueh");
        h.assertFalse(Vorzeichen.vorstoss(d, start, d.wanderzeit(), d.heimatring() - 1), "schon da");
        h.succeed();
    }

    /** Rotauge: fuenf Sekunden Blick machen uebel, Naehe verscheucht es. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void rotauge(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.STONE, 3, 4, false);
        // weit genug: Es fliegt nach Osten davon und verschwindet vor dem ersten Chunk, der nicht tickt
        sobaldGeladen(h, p, 40, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            Bestiarium.wissen(s).leeren();
            final BlockPos sitz = p.east(20);
            h.getLevel().setBlock(sitz.below(), Blocks.STONE.defaultBlockState(), 2);
            final Rotauge r = setze(h, FremdeEntities.ROTAUGE.get(), sitz);
            s.lookAt(EntityAnchorArgument.Anchor.EYES, r.getEyePosition());
            h.startSequence().thenWaitUntil(() -> h.assertTrue(s.hasEffect(MobEffects.CONFUSION), "Uebelkeit")).thenExecute(() -> {
                h.assertTrue(stufe(s, "rotauge") == BestiariumWissen.ERFORSCHT, "erforscht");
                h.assertFalse(r.fliegt(), "sitzt noch");
                s.moveTo(p.getX() + 8.5, p.getY(), p.getZ() + 0.5);
            }).thenWaitUntil(() -> h.assertTrue(r.fliegt() && r.getY() > sitz.getY() + 3, "fliegt auf"))
                    .thenWaitUntil(() -> h.assertTrue(!r.isAlive(), "ist fort")).thenExecute(() -> {
                        weg(h, s);
                        h.getLevel().setBlock(sitz.below(), Blocks.AIR.defaultBlockState(), 2);
                        abbauen(h, p, 3, 4);
                        h.succeed();
                    });
        });
    }

    /** Schwarzer Hund: Feinde lassen den Begleiteten in Ruhe, Angriff bringt Pech, der Huettenmops meldet den Blitz. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void schwarzerHund(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 55, Blocks.STONE, 14, 4, false);
        sobaldGeladen(h, p, 18, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p);
            final Dornling d = starr(h, FremdeEntities.DORNLING.get(), p.west(4));
            d.setTarget(s);
            h.assertTrue(d.getTarget() == s, "ohne Hund greift der Dornling an");
            h.assertTrue(SchwarzerHund.fuerchtetIhn(d), "Dornling fuerchtet ihn");
            h.assertFalse(SchwarzerHund.fuerchtetIhn(FremdeEntities.DORNENKOENIGIN.get().create(l)), "Fuersten nicht");
            final SchwarzerHund hund = setze(h, FremdeEntities.SCHWARZER_HUND.get(), p.east(10));
            hund.setzeVariante(SchwarzerHund.HUETTENMOPS);
            h.assertTrue(hund.sucheEinsamen() == s, "findet den einsamen Spieler");
            final LightningBolt[] blitz = new LightningBolt[1];
            h.startSequence().thenWaitUntil(() -> h.assertTrue(d.getTarget() == null, "Dornling laesst ab")).thenExecute(() -> {
                d.setTarget(s);
                h.assertTrue(d.getTarget() == null, "und faengt nicht neu an");
                h.assertTrue(hund.hurt(l.damageSources().playerAttack(s), 1f) && s.hasEffect(MobEffects.UNLUCK), "Pech");
                h.assertTrue(s.getEffect(MobEffects.UNLUCK).getDuration() > SchwarzerHund.PECH_TICKS - 100, "einen Spieltag lang");
                final LightningBolt b = EntityType.LIGHTNING_BOLT.create(l);
                b.moveTo(Vec3.atBottomCenterOf(p.north(8)));
                b.setVisualOnly(true);
                h.assertFalse(l.addFreshEntity(b), "Blitz wartet");
                blitz[0] = b;
            }).thenIdle(SchwarzerHund.BLITZ_TICKS / 2).thenExecute(() -> h.assertFalse(blitz[0].isAddedToLevel(), "noch nicht"))
                    .thenWaitUntil(() -> h.assertTrue(blitz[0].isAddedToLevel(), "Blitz schlaegt ein")).thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 14, 4);
                        h.succeed();
                    });
        });
    }

    /** Brockengespenst: unverwundbar, faellt nicht, vergeht, wenn man naeher kommt. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void brockengespenst(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 100, Blocks.STONE, 3, 4, false);
        sobaldGeladen(h, p, 34, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            Bestiarium.wissen(s).leeren();
            final Brockengespenst b = setze(h, FremdeEntities.BROCKENGESPENST.get(), p.east(30));
            final double y = b.getY();
            h.assertFalse(b.hurt(h.getLevel().damageSources().playerAttack(s), 50f), "nicht zu greifen");
            h.startSequence().thenIdle(30).thenExecute(() -> {
                h.assertTrue(b.isAlive() && b.getY() == y, "steht im Nebel");
                s.moveTo(p.getX() + 15.5, p.getY(), p.getZ() + 0.5);
            }).thenWaitUntil(() -> h.assertTrue(!b.isAlive(), "vergeht")).thenExecute(() -> {
                h.assertTrue(stufe(s, "brockengespenst") == BestiariumWissen.ERFORSCHT, "erforscht");
                weg(h, s);
                abbauen(h, p, 3, 4);
                h.succeed();
            });
        });
    }

    /** Hemann: unsichtbar, springt auf den Ruecken, Licht vertreibt ihn. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void hemann(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 145, Blocks.STONE, 9, 4, false);
        sobaldGeladen(h, p, 12, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            Bestiarium.wissen(s).leeren();
            final Hemann m = setze(h, FremdeEntities.HEMANN.get(), p.east(4));
            h.assertTrue(m.verborgen() && m.isInvisible() && m.getarnt(), "verborgen");
            h.startSequence().thenWaitUntil(() -> h.assertTrue(m.getVehicle() == s, "sitzt auf dem Ruecken")).thenWaitUntil(() -> {
                h.assertTrue(s.hasEffect(MobEffects.HUNGER) && s.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Langsamkeit und Hunger");
            }).thenExecute(() -> {
                h.assertTrue(s.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() == 1, "Langsamkeit II");
                h.assertFalse(m.isInvisible(), "jetzt sichtbar");
                h.assertTrue(stufe(s, "hemann") == BestiariumWissen.GESICHTET, "gesichtet");
                h.getLevel().setBlock(p.south(1).above(), Blocks.GLOWSTONE.defaultBlockState(), 3);
            }).thenWaitUntil(() -> h.assertTrue(!m.isAlive(), "Licht vertreibt ihn")).thenExecute(() -> {
                h.assertTrue(s.getPassengers().isEmpty(), "Ruecken frei");
                h.assertTrue(stufe(s, "hemann") == BestiariumWissen.ERFORSCHT, "erforscht");
                weg(h, s);
                abbauen(h, p, 9, 4);
                h.succeed();
            });
        });
    }

    /** Wilde Jagd: trifft einmal, reisst Holzweibel mit, endet von selbst. Am Kreuzstumpf geschieht niemandem etwas. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 800)
    public static void wildeJagd(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 190, Blocks.DIRT, 12, 6, false);
        sobaldGeladen(h, p, 48, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p);
            Bestiarium.wissen(s).leeren();
            final Holzweibel w = starr(h, FremdeEntities.HOLZWEIBEL.get(), p.east(5).south());
            final Holzweibel[] zweites = new Holzweibel[1];
            final WilderJaeger[] j = new WilderJaeger[1];
            final List<Jagdhund> meute = new java.util.ArrayList<>();
            // Frisch angemeldete Spieler sind 60 Ticks lang unverwundbar
            h.startSequence().thenIdle(65).thenExecute(() -> {
                j[0] = jagd(h, p);
                meute.addAll(j[0].meute());
                h.assertTrue(meute.size() >= WilderJaeger.HUNDE_MIN && meute.size() <= WilderJaeger.HUNDE_MAX, "Meute: " + meute.size());
                h.assertFalse(j[0].hurt(l.damageSources().playerAttack(s), 50f), "nicht zu toeten");
            }).thenWaitUntil(() -> h.assertTrue(!j[0].isAlive(), "Ritt endet")).thenExecute(() -> {
                h.assertTrue(meute.stream().noneMatch(Jagdhund::isAlive), "Meute vergeht");
                h.assertTrue(s.getHealth() < s.getMaxHealth() && s.isAlive(), "getroffen, einmal: " + s.getHealth());
                h.assertTrue(s.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "umgeworfen");
                h.assertTrue(stufe(s, "wilder_jaeger") == BestiariumWissen.ERFORSCHT, "erforscht");
                h.assertFalse(w.isAlive(), "Holzweibel mitgerissen");
                // dasselbe am Kreuzstumpf
                s.removeAllEffects();
                s.setHealth(s.getMaxHealth());
                s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                l.setBlock(p.north(8), Blocks.OAK_LOG.defaultBlockState(), 3);
                h.assertTrue(Kryptiden.kreuze(l, p.north(8)), "Kreuzstumpf");
                zweites[0] = starr(h, FremdeEntities.HOLZWEIBEL.get(), p.east(5).south());
                j[0] = jagd(h, p);
            }).thenWaitUntil(() -> h.assertTrue(!j[0].isAlive(), "zweiter Ritt endet")).thenExecute(() -> {
                h.assertTrue(!s.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && s.getHealth() == s.getMaxHealth(), "am Kreuzstumpf sicher: " + s.getHealth() + " " + s.getActiveEffects());
                h.assertTrue(zweites[0].isAlive(), "Holzweibel am Kreuzstumpf sicher");
                // Der Beginn liegt ausserhalb der Plattform: Je nach Lage im Testfeld steht dort die Kiste eines anderen Tests
                final Vec3 mitte = Vec3.atBottomCenterOf(p);
                final WilderJaeger k = java.util.stream.Stream.of(new Vec3(0, 0, 1), new Vec3(1, 0, 0), new Vec3(0, 0, -1), new Vec3(-1, 0, 0), new Vec3(0.8, 0, 0.6), new Vec3(0.6, 0, -0.8))
                        .map(r -> Vorzeichen.reite(l, mitte, r)).filter(java.util.Objects::nonNull).findFirst().orElse(null);
                h.assertTrue(k != null && k.reitet() && k.position().subtract(mitte).horizontalDistance() > 30, "Ereignis beginnt vor dem Spieler: " + (k == null ? null : k.position().subtract(mitte)));
                k.ende();
                weg(h, s);
                abbauen(h, p, 12, 6);
                h.succeed();
            });
        });
    }

    private static WilderJaeger jagd(final GameTestHelper h, final BlockPos p)
    {
        final WilderJaeger j = setze(h, FremdeEntities.WILDER_JAEGER.get(), p.west(10));
        j.reite(new Vec3(1, 0, 0), 20);
        return j;
    }
}
