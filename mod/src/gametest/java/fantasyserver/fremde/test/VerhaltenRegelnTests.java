package fantasyserver.fremde.test;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Dornling;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Holzweibel;
import fantasyserver.fremde.entity.Leitwolf;
import fantasyserver.fremde.entity.Lotverderber;
import fantasyserver.fremde.entity.Stueckwerk;
import fantasyserver.fremde.entity.Zehrling;
import fantasyserver.fremde.entity.Ziele;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Regeln, die nach der Durchsicht des Verhaltens entschieden wurden (docs/fremde/02-wesen.md, Abschnitt 6, Punkt 8). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class VerhaltenRegelnTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "verhalten_regeln";
    private static final String BATCH_SCHEU = "verhalten_regeln_scheu";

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

    /** Groesste Luecke (Grad) zwischen den Dornlingen, vom Ziel aus gesehen. Alle auf einer Seite: weit ueber 200. */
    private static double luecke(final ServerPlayer ziel, final List<Dornling> gruppe)
    {
        final double[] w = gruppe.stream().mapToDouble(d -> Math.toDegrees(Math.atan2(d.getZ() - ziel.getZ(), d.getX() - ziel.getX()))).sorted().toArray();
        double groesste = w[0] + 360 - w[w.length - 1];
        for (int i = 1; i < w.length; i++)
        {
            groesste = Math.max(groesste, w[i] - w[i - 1]);
        }
        return groesste;
    }

    /**
     * Drei Dornlinge starten auf derselben Seite und kommen von verschiedenen Seiten an. Gemessen wird vor dem Kontakt: Im Gedraenge
     * schieben sie sich auch ohne Umzingeln auseinander.
     */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void dornlingeUmzingeln(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 10, 4, true);
        sobaldGeladen(h, p, 12, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            s.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 4));
            final List<Dornling> gruppe = new ArrayList<>();
            for (int i = -1; i <= 1; i++)
            {
                final Dornling d = setze(h, FremdeEntities.DORNLING.get(), p.offset(-8, 0, i));
                d.setTarget(s);
                gruppe.add(d);
            }
            h.startSequence().thenWaitUntil(() -> {
                h.assertTrue(gruppe.stream().allMatch(d -> d.distanceTo(s) < 5) && gruppe.stream().filter(d -> d.distanceTo(s) > 1.3).count() >= 2,
                        "nicht im Anlauf");
                h.assertTrue(luecke(s, gruppe) < 200, "Luecke von " + Math.round(luecke(s, gruppe)) + " Grad");
            }).thenWaitUntil(() -> h.assertTrue(s.getLastHurtByMob() instanceof Dornling, "keiner greift an")).thenExecute(() -> {
                gruppe.forEach(Dornling::discard);
                weg(h, s);
                abbauen(h, p, 10, 4);
            }).thenSucceed();
        });
    }

    /** Aberrationen und das Gefolge der Fuersten lassen Spieler an bewohnten Orten in Ruhe, auch mitten in der Jagd. Andere nicht. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void aberrationenUndGefolgeHaltenRuhe(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 40, Blocks.STONE, 7, 5, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Stueckwerk st = starr(h, FremdeEntities.STUECKWERK.get(), p.west(3));
            final Zehrling z = starr(h, FremdeEntities.ZEHRLING.get(), p.east(2));
            final Lotverderber lot = starr(h, FremdeEntities.LOTVERDERBER.get(), p.north(2));
            final Dornling dorn = starr(h, FremdeEntities.DORNLING.get(), p.south(3));
            final Leitwolf wolf = starr(h, FremdeEntities.LEITWOLF.get(), p.east(5));
            final List<Mob> gefolge = new ArrayList<>();
            mitSchwelle(1.0, () -> {
                st.setTarget(s);
                h.assertTrue(st.getTarget() == s, "in der Wildnis greift das Stueckwerk an");
                h.assertTrue(z.inReichweite().contains(s) && lot.inDerFalte().contains(s), "in der Wildnis zehren und ziehen sie");
                wolf.rufeGefolge(h.getLevel(), s);
                gefolge.addAll(wolf.gefolge());
                h.assertTrue(!gefolge.isEmpty() && gefolge.stream().allMatch(m -> m.getTarget() == s), "das Gefolge greift an");
            });
            mitSchwelle(0.0, () -> {
                Ziele.pruefen(st);
                h.assertTrue(st.getTarget() == null, "wer sich an einen bewohnten Ort rettet, wird vergessen");
                st.setTarget(s);
                h.assertTrue(st.getTarget() == null, "und wird dort kein neues Ziel");
                h.assertTrue(z.inReichweite().isEmpty() && lot.inDerFalte().isEmpty(), "auch Zehren und Schwerefalte ruhen");
                gefolge.forEach(Ziele::pruefen);
                h.assertTrue(gefolge.stream().allMatch(m -> m.getTarget() == null), "das Gefolge laesst ab");
                dorn.setTarget(s);
                h.assertTrue(dorn.getTarget() == s, "gewoehnliche Feindliche greifen weiter an");
            });
            gefolge.forEach(Mob::discard);
            List.of(st, z, lot, dorn, wolf).forEach(Mob::discard);
            weg(h, s);
            abbauen(h, p, 7, 5);
            h.succeed();
        });
    }

    /** Ein Kryptid verschwindet erst, wenn niemand nah ist und niemand hinsieht: nicht hinter der Wand, nicht vor dem Fernrohr. */
    @GameTest(template = TEMPLATE, batch = BATCH_SCHEU, timeoutTicks = 1200)
    public static void kryptidVerschwindetNichtVorAllerAugen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 200, Blocks.STONE, 12, 5, false);
        sobaldGeladen(h, p, 30, () -> {
            final ServerPlayer s = ueberlebender(h, p.below(8));
            final Holzweibel w = FremdeEntities.HOLZWEIBEL.get().create(h.getLevel());
            w.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
            h.getLevel().addFreshEntity(w);
            w.fliehe(s);
            h.startSequence()
                    .thenExecuteFor(230, () -> h.assertTrue(w.isAlive() && !s.hasLineOfSight(w), "nah, aber unter der Plattform: bleibt"))
                    .thenExecute(() -> s.moveTo(p.getX() + 0.5, p.getY() + 40, p.getZ() + 0.5))
                    .thenExecuteFor(230, () -> {
                        s.lookAt(EntityAnchorArgument.Anchor.EYES, w.getEyePosition());
                        h.assertTrue(w.isAlive(), "aus der Ferne angesehen: bleibt");
                    })
                    .thenExecute(() -> s.setXRot(-90))
                    .thenWaitUntil(() -> h.assertTrue(w.isRemoved(), "weit weg und unbeobachtet: verschwindet. Es ist bei " + w.position() + ", Spieler: " + h.getLevel().players()))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 12, 5);
                    })
                    .thenSucceed();
        });
    }
}
