package fantasyserver.fremde.test;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.effect.MobEffects;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.entity.Sturmschwinge;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Windreisser;
import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.flug.Horst;
import fantasyserver.fremde.flug.Horste;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.welt.Ringwechsel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.unbewohnt;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Greifenhorste (06, Abschnitt 10) und der Schriftzug beim Betreten eines Rings. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class HorstTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "horst";

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void voegelVerteidigenIhrenHorst(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 170, Blocks.STONE, 4, 12, false);
        sobaldGeladen(h, p, 7, () -> {
            unbewohnt(h, p);
            final int n = Horste.baue(h.getLevel(), WesenRegister.get(Fremde.id("windreisser")), p, h.getLevel().getRandom());
            final List<Mob> voegel = Horste.bewohner(h.getLevel(), p);
            voegel.forEach(v -> v.setNoAi(true));
            final boolean nest = h.getLevel().getBlockState(p).is(FremdeItems.GREIFENHORST.get());
            final Windreisser vogel = (Windreisser) voegel.get(0);
            final ServerPlayer s = ueberlebender(h, p.offset(3, 0, 0));
            final boolean amNest = vogel.horst().jagt(s);
            s.moveTo(p.getX() + 20.5, p.getY(), p.getZ() + 0.5);
            final boolean spaziergang = vogel.horst().jagt(s);
            s.getAbilities().mayfly = true;
            s.getAbilities().flying = true;
            Flugbann.pruefe(h.getLevel(), s, 20);
            final boolean imRevier = vogel.horst().jagt(s);
            s.moveTo(p.getX() + Windreisser.REVIER + 6, p.getY(), p.getZ() + 0.5);
            final boolean draussen = vogel.horst().jagt(s);
            vogel.setTarget(s);
            final boolean setztNach = vogel.horst().jagt(s);
            vogel.setTarget(null);

            // Das Nest uebersteht das Speichern
            final CompoundTag tag = new CompoundTag();
            vogel.addAdditionalSaveData(tag);
            final Windreisser geladen = FremdeEntities.WINDREISSER.get().create(h.getLevel());
            geladen.readAdditionalSaveData(tag);
            final boolean gespeichert = p.equals(geladen.horst().nest());

            // Wer das Nest zerstoert, wird auch ausserhalb des Reviers verfolgt
            s.moveTo(p.getX() + 20.5, p.getY(), p.getZ() + 0.5);
            s.getAbilities().flying = false;
            final int zornig = Horste.gestoert(h.getLevel(), p, s);
            final boolean verfolgt = vogel.horst().jagt(s) && vogel.getTarget() == s;
            voegel.forEach(Entity::discard);
            weg(h, s);
            Flugbann.abgemeldet(s.getUUID());
            abbauen(h, p, 4, 12);
            h.assertTrue(n >= 2 && voegel.size() == n && nest, "Nest mit " + n + " Voegeln");
            h.assertTrue(amNest && !spaziergang, "zu Fuss nur dicht am Nest: " + amNest + ", " + spaziergang);
            h.assertTrue(imRevier && !draussen && setztNach, "Fliegende im Revier: " + imRevier + ", " + draussen + ", " + setztNach);
            h.assertTrue(gespeichert, "Nest gespeichert");
            h.assertTrue(zornig == n && verfolgt, "Zorn: " + zornig);
            h.succeed();
        });
    }

    /** Rueckmeldung vom 2026-12-29: Nach einem Treffer dreht sie ab, wer landet, ist vergessen, und der Langsame Fall entfaellt. Wer angreift, hat einen Kampf. */
    @GameTest(template = TEMPLATE, batch = "horst_abdrehen", timeoutTicks = 500)
    public static void sturmschwingeDrehtAbUndVergisst(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 200, Blocks.STONE, 4, 12, false);
        sobaldGeladen(h, p, 7, () -> {
            final ServerPlayer s = ueberlebender(h, p.offset(3, 0, 0));
            s.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400);
            // Neue Spieler sind 60 Ticks lang unverwundbar
            h.runAfterDelay(80, () -> {
                unbewohnt(h, p);
                Horste.baue(h.getLevel(), WesenRegister.get(Fremde.id("sturmschwinge")), p, h.getLevel().getRandom());
                final List<Mob> voegel = Horste.bewohner(h.getLevel(), p);
                voegel.forEach(v -> v.setNoAi(true));
                final Sturmschwinge vogel = (Sturmschwinge) voegel.get(0);
                final Vec3 fern = p.offset(30, 5, 0).getCenter();
                s.setHealth(400);
                s.moveTo(fern);
                fliegen(h, s, true);

                // Treffer: Bann ohne Langsamen Fall, danach ist die Jagd vorbei, auch wenn er gleich wieder fliegt
                final boolean jagt = vogel.horst().jagt(s);
                vogel.setTarget(s);
                final boolean trifft = vogel.stossen(s);
                final boolean bann = s.hasEffect(FremdeEffekte.FLUGBANN) && !s.hasEffect(MobEffects.SLOW_FALLING);
                final boolean dreht = vogel.getTarget() == null && !vogel.ziehtAb();
                s.removeAllEffects();
                fliegen(h, s, true);
                final boolean ruhe = !vogel.horst().jagt(s);

                // Ohne Angriff: Wer landet, ist vergessen
                s.moveTo(fern);
                vogel.horst().gelandet(s);
                fliegen(h, s, false);
                final boolean vergessen = vogel.horst().gelandet(s) && !vogel.horst().jagt(s);

                // Er greift sie an, vom Boden aus: Es kommt zum Kampf, trotz der Ruhe
                vogel.setLastHurtByMob(s);
                final boolean kampf = vogel.getTarget() == s;
                // Weder ein Treffer noch das Landen beendet ihn
                fliegen(h, s, true);
                final boolean fliegend = !vogel.horst().gelandet(s) && vogel.horst().jagt(s);
                s.invulnerableTime = 0;
                final boolean trifftWieder = vogel.stossen(s) && vogel.getTarget() == s;
                s.removeAllEffects();
                fliegen(h, s, false);
                final boolean bleibtDran = !vogel.horst().gelandet(s) && vogel.horst().jagt(s) && !vogel.ziehtAb();
                // Bis lange niemand mehr trifft
                for (int i = 0; i < Horst.ZORN_TICKS; i++)
                {
                    vogel.horst().tick();
                }
                final boolean ende = !vogel.horst().zornig(s) && !vogel.horst().jagt(s);

                // Ohne Horst zieht sie nach dem Treffer ganz ab
                final Sturmschwinge frei = FremdeEntities.STURMSCHWINGE.get().create(h.getLevel());
                frei.setNoAi(true);
                frei.moveTo(s.getX(), s.getY() + 1, s.getZ() + 2);
                h.getLevel().addFreshEntity(frei);
                fliegen(h, s, true);
                s.invulnerableTime = 0;
                frei.setTarget(s);
                final boolean ziehtAb = frei.stossen(s) && frei.getTarget() == null && frei.ziehtAb();

                frei.discard();
                voegel.forEach(Entity::discard);
                weg(h, s);
                Flugbann.abgemeldet(s.getUUID());
                abbauen(h, p, 4, 12);
                h.assertTrue(jagt && trifft, "jagt und trifft: " + jagt + ", " + trifft);
                h.assertTrue(bann, "Flugbann ohne Langsamen Fall");
                h.assertTrue(dreht && ruhe, "dreht ab: " + dreht + ", laesst ihn in Ruhe: " + ruhe);
                h.assertTrue(vergessen, "gelandet: vergessen");
                h.assertTrue(kampf && fliegend && trifftWieder && bleibtDran, "Kampf: " + kampf + ", " + fliegend + ", " + trifftWieder + ", " + bleibtDran);
                h.assertTrue(ende, "der Kampf endet irgendwann");
                h.assertTrue(ziehtAb, "ohne Horst zieht sie ab");
                h.succeed();
            });
        });
    }

    /** Rueckmeldung vom 2026-12-29: Wer auf sie schiesst, wird angegriffen. Echter Pfeil, echter Flug, der Schuetze steht ausserhalb des Reviers. */
    @GameTest(template = TEMPLATE, batch = "horst_schuss", timeoutTicks = 900)
    public static void werSchiesstWirdAngegriffen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 210, Blocks.STONE, 26, 3, false);
        sobaldGeladen(h, p, 27, () -> {
            final ServerPlayer s = ueberlebender(h, p.offset(22, 0, 0));
            // Ein kritischer Treffer (Apothic Attributes) soll ihn nicht toeten, sonst ist das Ziel weg
            s.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
            s.setHealth(200);
            // Neue Spieler sind 60 Ticks lang unverwundbar
            h.runAfterDelay(80, () -> {
                unbewohnt(h, p);
                Horste.baue(h.getLevel(), WesenRegister.get(Fremde.id("sturmschwinge")), p, h.getLevel().getRandom());
                final Sturmschwinge vogel = (Sturmschwinge) Horste.bewohner(h.getLevel(), p).get(0);
                h.startSequence().thenIdle(20).thenExecute(() -> {
                    h.assertTrue(vogel.getTarget() == null, "zu Fuss ausserhalb des Reviers in Ruhe");
                    final net.minecraft.world.entity.projectile.Arrow pfeil = new net.minecraft.world.entity.projectile.Arrow(h.getLevel(), s,
                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOW));
                    pfeil.moveTo(vogel.getX(), vogel.getY() + 3, vogel.getZ());
                    pfeil.shoot(0, -1, 0, 2f, 0f);
                    h.getLevel().addFreshEntity(pfeil);
                }).thenWaitUntil(() -> h.assertTrue(vogel.getHealth() < vogel.getMaxHealth(), "Pfeil trifft nicht"))
                        .thenExecute(() -> h.assertTrue(vogel.getTarget() == s, "nimmt den Schuetzen nicht ins Ziel"))
                        .thenWaitUntil(() -> h.assertTrue(s.getLastDamageSource() != null && s.getLastDamageSource().getEntity() == vogel,
                                "greift nicht an, Abstand " + vogel.distanceTo(s)))
                        .thenExecute(() -> {
                            h.assertTrue(vogel.getTarget() == s && vogel.horst().zornig(s), "bleibt nach dem Treffer dran: Ziel " + vogel.getTarget() + ", zornig "
                                    + vogel.horst().zornig(s) + ", Leben " + s.getHealth() + ", Abstand " + vogel.distanceTo(s));
                            // Ein bewohnter Ort schuetzt den Schuetzen nicht, jeden anderen schon, sogar dicht am Nest
                            final List<BlockPos> lager = VerhaltenMonsterTests.siedlung(h, p.above(2));
                            // Dieselbe Region wie die Siedlung
                            s.moveTo(p.above().getCenter());
                            final boolean bewohnt = fantasyserver.fremde.spawn.Ruhe.bewohnt(fantasyserver.fremde.zivil.Zivilisation.grad(h.getLevel(), s.blockPosition()));
                            final boolean schuetze = vogel.horst().jagt(s);
                            for (int i = 0; i < Horst.ZORN_TICKS; i++)
                            {
                                vogel.horst().tick();
                            }
                            final boolean anderer = vogel.horst().jagt(s);
                            for (final BlockPos q : lager)
                            {
                                h.getLevel().setBlock(q, Blocks.AIR.defaultBlockState(), 2);
                                fantasyserver.fremde.zivil.Zivilisation.geaendert(h.getLevel(), q);
                            }
                            h.assertTrue(bewohnt && schuetze && !anderer, "bewohnt: " + bewohnt + ", Schuetze: " + schuetze + ", anderer: " + anderer);
                            weg(h, s);
                            Flugbann.abgemeldet(s.getUUID());
                            abbauen(h, p, 26, 3);
                            vogel.discard();
                        }).thenSucceed();
            });
        });
    }

    /** Rueckmeldung vom 2026-12-29: Nach einem getoeteten Vogel zieht nicht gleich der naechste ein. */
    @GameTest(template = TEMPLATE, batch = "horst_pause", timeoutTicks = 400)
    public static void nachDemTodEineWeileKeinNeuerHorst(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 180, Blocks.STONE, 4, 12, false);
        sobaldGeladen(h, p, 7, () -> {
            final boolean vorher = Horste.pausiert(h.getLevel(), p);
            Horste.baue(h.getLevel(), WesenRegister.get(Fremde.id("sturmschwinge")), p, h.getLevel().getRandom());
            final Mob vogel = Horste.bewohner(h.getLevel(), p).get(0);
            vogel.setNoAi(true);
            vogel.hurt(h.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
            final boolean nah = Horste.pausiert(h.getLevel(), p.east(100));
            final boolean fern = Horste.pausiert(h.getLevel(), p.east(200));
            Horste.zuruecksetzen();
            abbauen(h, p, 4, 12);
            h.assertTrue(!vorher && nah && !fern, "vorher " + vorher + ", nah " + nah + ", fern " + fern);
            h.succeed();
        });
    }

    private static void fliegen(final GameTestHelper h, final ServerPlayer s, final boolean fliegt)
    {
        s.getAbilities().mayfly = fliegt;
        s.getAbilities().flying = fliegt;
        Flugbann.pruefe(h.getLevel(), s, 20);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void nistendeKommenNichtAusDemNichts(final GameTestHelper h)
    {
        for (final String wer : List.of("windreisser", "sturmschwinge", "schwingdrache"))
        {
            h.assertTrue(Horste.nistet(WesenRegister.get(Fremde.id(wer))), wer + " nistet");
        }
        h.assertFalse(Horste.nistet(WesenRegister.get(Fremde.id("wolkenrochen"))), "der Wolkenrochen nicht");
        h.assertFalse(Horste.greifvogel(WesenRegister.get(Fremde.id("schwingdrache"))), "der Schwingdrache hat sein eigenes Nest");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void ringSchriftzug(final GameTestHelper h)
    {
        final Ringwechsel.Stand s = new Ringwechsel.Stand();
        h.assertFalse(s.schritt(1) || s.schritt(1), "beim Einloggen nichts");
        h.assertFalse(s.schritt(2), "ein Schritt ueber die Grenze reicht nicht");
        h.assertTrue(s.schritt(2), "nach zwei Sekunden im neuen Ring");
        h.assertFalse(s.schritt(2), "nur einmal");
        h.assertFalse(s.schritt(1) || s.schritt(1) || s.schritt(2) || s.schritt(2), "nicht staendig an der Grenze");
        for (int i = 0; i < Ringwechsel.PAUSE; i++)
        {
            s.schritt(2);
        }
        h.assertTrue(!s.schritt(1) && s.schritt(1), "spaeter wieder, auch auf dem Heimweg");
        for (int i = 0; i < Ringe.ANZAHL; i++)
        {
            h.assertTrue(Language.getInstance().has("ring.fremde." + i) && Language.getInstance().has("ring.fremde." + i + ".zeile"), "Text zu Ring " + i);
        }
        h.succeed();
    }
}
