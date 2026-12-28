package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.drache.Deckung;
import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.drache.Drachenhort;
import fantasyserver.fremde.drache.Drachenstufe;
import fantasyserver.fremde.drache.Nachsetzen;
import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Fremdfuerst;
import fantasyserver.fremde.fuerst.Bossregeln;
import fantasyserver.fremde.spawn.Staerke;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.unbewohnt;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 9a: Bossregeln gegen sehr starke Ausruestung, Staerke der Erstgeborenen, Ansage vor dem Schrei. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle9aTests
{
    private static final String TEMPLATE = "leer";
    private static final int WEIT = 17;
    private static final int HOCH = 11;
    private static final int PINNACLE = 4;

    private static EchterDrache erstgeborener(final GameTestHelper h, final BlockPos p, final Drachenelement element)
    {
        final EchterDrache d = starr(h, Drachenhort.typ(element), p);
        d.setzeStufe(Drachenstufe.ERSTGEBOREN);
        d.setHealth(d.getMaxHealth());
        Staerke.merkeStufe(d, PINNACLE);
        return d;
    }

    private static void ende(final GameTestHelper h, final BlockPos p, final int r, final ServerPlayer... spieler)
    {
        for (final ServerPlayer s : spieler)
        {
            weg(h, s);
        }
        abbauen(h, p, r, HOCH);
        h.succeed();
    }

    /** Wie lange er haelt, und dass ihn das Affix Executing nicht toetet: Das setzt das Leben auf 0 und ruft die(). */
    @GameTest(template = TEMPLATE, batch = "welle9a_dauer", timeoutTicks = 300)
    public static void haeltDurch(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, WEIT, HOCH, true);
        sobaldGeladen(h, p, WEIT + 2, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.offset(-14, 0, 0));
            final EchterDrache d = erstgeborener(h, p, Drachenelement.FEUER);
            final DamageSource schlag = l.damageSources().playerAttack(s);
            h.assertTrue(Math.abs(d.regeln().mindestSekunden() - 135) < 0.01, "90 % von 150 Sekunden: " + d.regeln().mindestSekunden());
            final float voll = d.getHealth();
            for (int i = 0; i < 20; i++)
            {
                d.invulnerableTime = 0;
                d.hurt(schlag, 100000);
            }
            final double auf_einmal = (voll - d.getHealth()) / d.getMaxHealth();
            h.assertTrue(auf_einmal > 0.03 && auf_einmal < Bossregeln.VORRAT / 0.9 + 0.001, "zwanzig Schlaege in einem Tick: " + auf_einmal);

            final float vor = d.getHealth();
            d.setHealth(0);
            d.die(schlag);
            h.assertTrue(d.isAlive() && !d.isDeadOrDying() && d.getHealth() == vor, "Executing wirkt nicht");
            final Fremdfuerst f = starr(h, FremdeEntities.GLUTWURM.get(), p.offset(8, 0, 0));
            f.setHealth(0);
            f.die(schlag);
            h.assertTrue(f.isAlive() && f.getHealth() > 0, "auch nicht bei Fuersten");

            final long ab = l.getGameTime();
            final float leben = d.getHealth();
            h.onEachTick(() -> {
                if (d.isAlive())
                {
                    d.invulnerableTime = 0;
                    d.hurt(schlag, 100000);
                }
            });
            h.startSequence().thenIdle(60).thenExecute(() -> {
                final double je = (leben - d.getHealth()) / d.getMaxHealth() / ((l.getGameTime() - ab) / 20.0);
                h.assertTrue(je > 0.5 / 135 && je < 1.1 / 135, "unter Dauerfeuer je Sekunde: " + je + " statt " + 1 / 135.0);
                f.kill();
                d.kill();
                h.assertTrue(d.isDeadOrDying() && f.isDeadOrDying(), "der Befehl kill wirkt weiter");
                ende(h, p, WEIT, s);
            });
        });
    }

    /** Ein Treffer ist immer zu spueren, und danach heilt man kurz nur langsam. */
    @GameTest(template = TEMPLATE, batch = "welle9a_wunde", timeoutTicks = 500)
    public static void trefferUndWunde(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, 5, 5, true);
        sobaldGeladen(h, p, 6, () -> {
            unbewohnt(h, p);
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.offset(3, 0, 0));
            final Fremdfuerst f = starr(h, FremdeEntities.GLUTWURM.get(), p);
            Staerke.merkeStufe(f, PINNACLE);
            f.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0.5);
            // Neue Spieler sind 60 Ticks lang unverwundbar
            h.startSequence().thenIdle(70).thenExecute(() -> {
                s.getFoodData().setFoodLevel(10);
                s.setHealth(s.getMaxHealth());
                s.hurt(l.damageSources().mobAttack(f), 0.5f);
                final float weh = s.getMaxHealth() - s.getHealth();
                h.assertTrue(Math.abs(weh - s.getMaxHealth() * 0.075f) < 0.05f, "halbes Gewicht, 7,5 % des Lebens: " + weh);
                h.assertTrue(Bossregeln.verwundet(s), "verwundet");
                s.setHealth(5);
                s.heal(10);
                h.assertTrue(s.getHealth() < 6.5f, "Heilung gebremst: " + s.getHealth());
                s.setAbsorptionAmount(0);
            }).thenIdle(20).thenExecute(() -> {
                s.heal(10);
                h.assertTrue(s.getHealth() > 5.5f && s.getHealth() < 8f, "nach einer Sekunde etwa 6 %: " + s.getHealth());
            }).thenWaitUntil(() -> h.assertFalse(Bossregeln.verwundet(s), "noch verwundet")).thenExecute(() -> {
                s.setHealth(5);
                s.heal(10);
                h.assertTrue(s.getHealth() == 15, "danach heilt man wieder ganz: " + s.getHealth());
                ende(h, p, 5, s);
            });
        });
    }

    /** Wer auf einem Fleck bleibt, wird getroffen. Wer sich bewegt, nicht. */
    @GameTest(template = TEMPLATE, batch = "welle9a_stehen", timeoutTicks = 500)
    public static void stehenbleibenTutWeh(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, WEIT, HOCH, true);
        sobaldGeladen(h, p, WEIT + 2, () -> {
            unbewohnt(h, p);
            final ServerLevel l = h.getLevel();
            final ServerPlayer steht = ueberlebender(h, p.offset(12, 0, 0));
            final ServerPlayer laeuft = ueberlebender(h, p.offset(-12, 0, 0));
            final EchterDrache d = erstgeborener(h, p, Drachenelement.ERDE);
            h.startSequence().thenIdle(70).thenExecute(() -> {
                steht.setHealth(steht.getMaxHealth());
                laeuft.setHealth(laeuft.getMaxHealth());
                d.setTarget(steht);
                h.onEachTick(() -> {
                    if (l.getGameTime() % 20 == 0)
                    {
                        laeuft.setPos(p.getX() - 11.5, p.getY(), p.getZ() + (l.getGameTime() % 40 == 0 ? 4.5 : -4.5));
                    }
                });
            }).thenWaitUntil(() -> h.assertTrue(steht.getHealth() < steht.getMaxHealth(), "noch nicht getroffen")).thenExecute(() -> {
                final float weh = steht.getMaxHealth() - steht.getHealth();
                h.assertTrue(Math.abs(weh - steht.getMaxHealth() * 0.18f) < 0.3f, "90 % von 20 % des Lebens: " + weh);
                h.assertTrue(laeuft.getHealth() == laeuft.getMaxHealth(), "wer laeuft, bleibt heil: " + laeuft.getHealth());
                ende(h, p, WEIT, steht, laeuft);
            });
        });
    }

    /** Der Wert ohne Obergrenze: Hier endet Leben bei 1024, im Modpack hebt AttributeFix das auf. */
    private static double roh(final EchterDrache d, final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribut)
    {
        double grund = 1;
        double gesamt = 1;
        for (final var m : d.getAttribute(attribut).getModifiers())
        {
            switch (m.operation())
            {
                case ADD_MULTIPLIED_BASE -> grund += m.amount();
                case ADD_MULTIPLIED_TOTAL -> gesamt *= 1 + m.amount();
                default -> throw new IllegalStateException("unerwartet: " + m);
            }
        }
        return d.getAttributeBaseValue(attribut) * grund * gesamt;
    }

    /** Leben, Schaden und Zahl der Gegner: 90 % der Bosse aus Kataklysmen (dort im Mittel 2480 x 32,4 Leben und 38,8 x 5,29 Schaden auf Pinnacle). */
    @GameTest(template = TEMPLATE, batch = "welle9a_staerke", timeoutTicks = 200)
    public static void staerkeDerErstgeborenen(final GameTestHelper h)
    {
        final EchterDrache d = (EchterDrache) Drachenhort.typ(Drachenelement.FEUER).create(h.getLevel());
        // Wie am Altar: erst erscheint er als Fuerst seiner Welt-Stufe, dann wird er zum Erstgeborenen
        Staerke.merkeStufe(d, PINNACLE);
        Staerke.fuerstProfil(d, PINNACLE);
        d.setzeStufe(Drachenstufe.ERSTGEBOREN);
        final double leben = roh(d, Attributes.MAX_HEALTH);
        final double schaden = roh(d, Attributes.ATTACK_DAMAGE);
        h.assertTrue(leben >= 0.9 * 80352 && leben < 1.05 * 80352, "Leben auf Pinnacle: " + leben);
        h.assertTrue(schaden >= 0.9 * 205 && schaden < 1.15 * 205, "Schaden auf Pinnacle: " + schaden);
        h.assertTrue(Drachenstufe.ERSTGEBOREN.leben >= 0.9 * 2480 - 5 && Drachenstufe.ERSTGEBOREN.schaden >= 0.9 * 38.8, "Haven");
        d.setHealth(d.getMaxHealth() / 2);
        d.urkampf().setzeGruppe(3);
        h.assertTrue(Math.abs(roh(d, Attributes.MAX_HEALTH) - leben * 2.35) < leben * 0.01 && Math.abs(d.getHealth() / d.getMaxHealth() - 0.5) < 0.01, "zu dritt: " + roh(d, Attributes.MAX_HEALTH));
        h.assertTrue(Math.abs(roh(d, Attributes.ATTACK_DAMAGE) - schaden * 1.18) < 1, "Schaden zu dritt");
        d.setzeStufe(Drachenstufe.ERSTGEBOREN);
        h.assertTrue(Math.abs(roh(d, Attributes.MAX_HEALTH) - leben * 2.35) < leben * 0.01, "bleibt beim Laden");
        h.succeed();
    }

    /** Drei Kreise, die auch den treffen, der steht. */
    @GameTest(template = TEMPLATE, batch = "welle9a_nachsetzen", timeoutTicks = 500)
    public static void setztNach(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, WEIT, HOCH, true);
        sobaldGeladen(h, p, WEIT + 2, () -> {
            unbewohnt(h, p);
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.offset(12, 0, 0));
            final EchterDrache d = erstgeborener(h, p, Drachenelement.FEUER);
            final Nachsetzen n = new Nachsetzen(d);
            final int[] meist = {0};
            h.startSequence().thenIdle(70).thenExecute(() -> {
                s.setHealth(s.getMaxHealth());
                for (int i = 0; i < 5; i++)
                {
                    n.tick(l, List.of(s), true);
                }
                h.assertTrue(n.angekuendigt() == 0, "ruht");
                h.onEachTick(() -> {
                    n.tick(l, s.isAlive() ? List.of(s) : List.of(), false);
                    meist[0] = Math.max(meist[0], n.angekuendigt());
                });
            }).thenWaitUntil(() -> h.assertTrue(s.getHealth() < s.getMaxHealth(), "noch kein Einschlag")).thenExecute(() -> {
                h.assertTrue(meist[0] >= 1 && meist[0] <= 3, "Kreise vorher angekuendigt: " + meist[0]);
                ende(h, p, WEIT, s);
            });
        });
    }

    /** Die Anzeige sagt dasselbe, was der Schrei dann tut. */
    @GameTest(template = TEMPLATE, batch = "welle9a_deckung", timeoutTicks = 400)
    public static void anzeigeStimmtMitSchreiUeberein(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, WEIT, HOCH, true);
        sobaldGeladen(h, p, WEIT + 2, () -> {
            unbewohnt(h, p);
            final ServerLevel l = h.getLevel();
            final EchterDrache d = erstgeborener(h, p, Drachenelement.FEUER);
            final ServerPlayer frei = ueberlebender(h, p.offset(12, 0, 0));
            final ServerPlayer hinten = ueberlebender(h, p.offset(-12, 0, 0));
            // Was man in der Eile schafft: drei Bloecke uebereinander direkt vor sich
            for (int dy = 0; dy < 3; dy++)
            {
                l.setBlockAndUpdate(p.offset(-11, dy, 0), Blocks.DIRT.defaultBlockState());
            }
            h.startSequence().thenIdle(70).thenExecute(() -> {
                frei.setHealth(frei.getMaxHealth());
                hinten.setHealth(hinten.getMaxHealth());
                h.assertTrue(Deckung.lage(d, frei, EchterDrache.RUF_WEITE) == Deckung.Lage.SIEHT, "frei");
                h.assertTrue(Deckung.lage(d, hinten, EchterDrache.RUF_WEITE) == Deckung.Lage.GEDECKT, "hinter drei Bloecken");
                h.assertTrue(Deckung.lage(d, frei, 5) == Deckung.Lage.WEIT, "weit weg");
                d.druckwelle(l);
                h.assertTrue(frei.isDeadOrDying() && hinten.getHealth() == hinten.getMaxHealth(), "getroffen wird nur, wen er sieht: " + frei.getHealth() + ", " + hinten.getHealth());
                final DamageSource schrei = l.damageSources().source(EchterDrache.SCHREI, d);
                h.assertTrue(schrei.getLocalizedDeathMessage(frei).getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                        && t.getKey().equals("death.attack.fremde.drachenschrei") && t.getArgs().length >= 2, "die Todesmeldung nennt den Grund und den Drachen");
                ende(h, p, WEIT, frei, hinten);
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle9a_druck_feuer", timeoutTicks = 2500)
    public static void druckFeuer(final GameTestHelper h)
    {
        druck(h, Drachenelement.FEUER);
    }

    @GameTest(template = TEMPLATE, batch = "welle9a_druck_erde", timeoutTicks = 2500)
    public static void druckErde(final GameTestHelper h)
    {
        druck(h, Drachenelement.ERDE);
    }

    /**
     * Wie viel ein Spieler mit fast undurchdringlicher Ruestung je Sekunde verliert, wenn er staendig um ihn herumlaeuft, je Phase 30 Sekunden. Massstab sind echte
     * Kaempfe gegen Kataklysmen-Bosse auf Pinnacle (logs/kataklysmen-kaempfe.log, 26.12.2026): 11 bis 24 % des Lebens je Sekunde.
     */
    private static void druck(final GameTestHelper h, final Drachenelement element)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, WEIT, HOCH, false);
        sobaldGeladen(h, p, WEIT + 2, () -> {
            unbewohnt(h, p);
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.offset(5, 0, 0));
            s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(22);
            s.getAttribute(Attributes.ARMOR).setBaseValue(30);
            s.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(20);
            s.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 100000, 3));
            final EchterDrache d = erstgeborener(h, p, element);
            // Ohne die Werte der Welt-Stufe: Die Ruestung schluckt fast alles, uebrig bleibt, was die Bossregeln sichern
            final double[] verlust = new double[3];
            final java.util.Map<String, Double> wovon = new java.util.TreeMap<>();
            final int[] t = {-70};
            h.onEachTick(() -> {
                if (++t[0] < 0 || t[0] >= 1800 || d.isRemoved())
                {
                    return;
                }
                d.setNoAi(false);
                d.setTarget(s);
                final int phase = t[0] / 600;
                d.setHealth(d.getMaxHealth() * new float[]{0.9f, 0.7f, 0.5f}[phase]);
                final float weh = s.getMaxHealth() - s.getHealth();
                if (weh > 0)
                {
                    verlust[phase] += weh;
                    wovon.merge(phase + 1 + " " + (s.getLastDamageSource() == null ? "?" : s.getLastDamageSource().getMsgId()), (double) weh, Double::sum);
                }
                s.setHealth(s.getMaxHealth());
                s.clearFire();
                // Kreis um ihn, so schnell wie ein rennender Spieler, auf Schwertlaenge
                final double r = 6;
                final double w = t[0] * 0.27 / r;
                s.setPos(p.getX() + 0.5 + Math.cos(w) * r, p.getY(), p.getZ() + 0.5 + Math.sin(w) * r);
                s.setOnGround(true);
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(t[0] >= 1800, "Kampf laeuft")).thenExecute(() -> {
                final StringBuilder b = new StringBuilder(element + ": Verlust je Sekunde in % des Lebens");
                for (int i = 0; i < 3; i++)
                {
                    b.append(String.format(java.util.Locale.ROOT, ", Phase %d: %.1f", i + 1, verlust[i] / 30 / s.getMaxHealth() * 100));
                }
                fantasyserver.fremde.Fremde.LOGGER.info("DRUCK {} {}", b, wovon);
                final double mittel = (verlust[0] + verlust[1] + verlust[2]) / 90 / s.getMaxHealth();
                h.assertTrue(mittel > 0.05 && mittel < 0.3, b.toString());
                d.discard();
                ende(h, p, WEIT, s);
            });
        });
    }
}
