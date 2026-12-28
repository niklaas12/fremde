package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Windreisser;
import fantasyserver.fremde.flug.Flugbann;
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
