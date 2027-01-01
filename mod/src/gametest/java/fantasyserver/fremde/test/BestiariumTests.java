package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumDaten;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.kreativer;

/**
 * M9: Bestiarium (docs/fremde/03-bestiarium.md, Abschnitt 1).
 * Jeder Test laeuft in einem Tick: Die Fund-Pruefung wird mit festen Tick-Werten direkt aufgerufen.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class BestiariumTests
{
    private static final String TEMPLATE = "leer";

    private static BlockPos hoch(final GameTestHelper h, final int x, final int z)
    {
        return h.absolutePos(new BlockPos(x, 0, z)).above(90);
    }

    private static ServerPlayer spieler(final GameTestHelper h, final BlockPos pos)
    {
        final ServerPlayer s = kreativer(h);
        s.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        Bestiarium.wissen(s).leeren();
        Bestiarium.wissen(s).setzeBuchErhalten(false);
        s.getInventory().clearContent();
        return s;
    }

    private static Mob wesen(final GameTestHelper h, final EntityType<?> typ, final BlockPos pos, final MobSpawnType grund)
    {
        final Mob m = Spawner.spawne(h.getLevel(), typ, pos, grund);
        h.assertTrue(m != null, "Wesen gespawnt");
        m.setNoAi(true);
        m.setNoGravity(true);
        return m;
    }

    private static void ende(final GameTestHelper h, final ServerPlayer s, final Mob... wesen)
    {
        for (final Mob m : wesen)
        {
            m.discard();
        }
        Bestiarium.abgemeldet(s.getUUID());
        h.getLevel().getServer().getPlayerList().remove(s);
        h.succeed();
    }

    private static WesenDefinition def(final String name)
    {
        return WesenRegister.get(Fremde.id(name));
    }

    @GameTest(template = TEMPLATE)
    public static void fundNachEinerSekunde(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 1, 1);
        TestHilfe.sobaldGeladen(h, pos, 14, () -> {
            final ServerPlayer s = spieler(h, pos);
            final Mob bock = wesen(h, FremdeEntities.MOOSBOCK.get(), pos.east(4), MobSpawnType.EVENT);
            final BestiariumWissen w = Bestiarium.wissen(s);
            Bestiarium.pruefe(s, 1000);
            Bestiarium.pruefe(s, 1010);
            h.assertTrue(w.stufe(def("moosbock").id()) == BestiariumWissen.UNBEKANNT, "nach einer halben Sekunde noch nicht eingetragen");
            Bestiarium.pruefe(s, 1020);
            h.assertTrue(w.stufe(def("moosbock").id()) == BestiariumWissen.GESICHTET, "nach einer Sekunde gesichtet");
            h.assertTrue(s.getInventory().contains(FremdeItems.BESTIARIUM.get().getDefaultInstance()), "Buch beim ersten Fund geschenkt");
            Bestiarium.pruefe(s, 1040);
            Bestiarium.pruefe(s, 1080);
            h.assertTrue(w.eintrag(def("moosbock").id()).funde() == 1, "dasselbe Wesen zaehlt nur einmal");
            ende(h, s, bock);
        });
    }

    @GameTest(template = TEMPLATE)
    public static void zuWeitWegZaehltNicht(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 3, 1);
        TestHilfe.sobaldGeladen(h, pos, 14, () -> {
            final ServerPlayer s = spieler(h, pos);
            final Mob hase = wesen(h, FremdeEntities.DISTELHASE.get(), pos.east(12), MobSpawnType.EVENT);
            Bestiarium.pruefe(s, 1000);
            Bestiarium.pruefe(s, 1100);
            h.assertTrue(Bestiarium.wissen(s).stufe(def("distelhase").id()) == BestiariumWissen.UNBEKANNT, "12 Bloecke sind zu weit, wenn man wegschaut");
            schaue(s, hase);
            Bestiarium.pruefe(s, 1200);
            Bestiarium.pruefe(s, 1220);
            h.assertTrue(Bestiarium.wissen(s).stufe(def("distelhase").id()) == BestiariumWissen.GESICHTET, "angesehen: gesichtet");
            ende(h, s, hase);
        });
    }

    @GameTest(template = TEMPLATE)
    public static void spawnEiZaehltNicht(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 5, 1);
        TestHilfe.sobaldGeladen(h, pos, 14, () -> {
            final ServerPlayer s = spieler(h, pos);
            final Mob ei = wesen(h, FremdeEntities.DORNLING.get(), pos.east(3), MobSpawnType.SPAWN_EGG);
            final Mob befehl = wesen(h, FremdeEntities.PILZLING.get(), pos.west(3), MobSpawnType.COMMAND);
            h.assertTrue(Bestiarium.kuenstlich(ei) && Bestiarium.kuenstlich(befehl), "Spawn-Ei und Befehl markiert");
            Bestiarium.pruefe(s, 1000);
            Bestiarium.pruefe(s, 1100);
            befehl.hurt(s.damageSources().playerAttack(s), 1000f);
            final BestiariumWissen w = Bestiarium.wissen(s);
            h.assertTrue(w.anzahlGefunden() == 0, "nichts eingetragen, ist " + w.anzahlGefunden());
            h.assertFalse(w.buchErhalten(), "kein Buch geschenkt");
            ende(h, s, ei, befehl);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public static void wissensstufen(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 7, 1);
        TestHilfe.sobaldGeladen(h, pos, 14, () -> {
            final ServerPlayer s = spieler(h, pos);
            final BestiariumWissen w = Bestiarium.wissen(s);

            // Erlegen verraet nur Anatomie: erst die Beute, nach mehreren den Koerperbau. Sonst bleibt es beim Gesichteten
            final Mob dorn = wesen(h, FremdeEntities.DORNLING.get(), pos.east(2), MobSpawnType.EVENT);
            dorn.hurt(s.damageSources().playerAttack(s), 1000f);
            h.assertTrue(w.eintrag(def("dornling").id()).anatomie() == BestiariumWissen.BEUTE, "einer erlegt = Beute bekannt");
            final int noetig = Bestiarium.noetig(Art.von(def("dornling")));
            h.assertTrue(noetig == 6, "Rudelwesen: sechs, ist " + noetig);
            for (int i = 2; i <= noetig; i++)
            {
                h.assertTrue(w.eintrag(def("dornling").id()).anatomie() == BestiariumWissen.BEUTE, "noch nicht nach " + (i - 1));
                Bestiarium.erlegt(s, Art.von(def("dornling")));
            }
            h.assertTrue(w.eintrag(def("dornling").id()).anatomie() == BestiariumWissen.KOERPERBAU, "sechs erlegt = Koerperbau");
            h.assertTrue(w.stufe(def("dornling").id()) == BestiariumWissen.GESICHTET, "Erlegen verraet weder Lebensraum noch Umgang");
            h.assertTrue(Bestiarium.noetig(Art.von(def("glutwurm"))) == 1 && Bestiarium.noetig(Art.get(fantasyserver.fremde.Fremde.id("mondhirsch"))) == 1
                    && Bestiarium.noetig(Art.get(fantasyserver.fremde.Fremde.id("silberbock"))) == 1, "Fuersten und seltene Arten: einer genuegt");

            // Beruehren zaehlt einmal je Wesen wie einige Sekunden Beobachtung
            final Mob hase = wesen(h, FremdeEntities.DISTELHASE.get(), pos.west(2), MobSpawnType.EVENT);
            s.interactOn(hase, InteractionHand.MAIN_HAND);
            s.interactOn(hase, InteractionHand.MAIN_HAND);
            h.assertTrue(w.stufe(def("distelhase").id()) == BestiariumWissen.GESICHTET && w.eintrag(def("distelhase").id()).beobachtet() == 100,
                    "einmal 5 Sekunden, ist " + w.eintrag(def("distelhase").id()));

            // Gegenstand aufheben: Beute bekannt, aber nur, wenn schon gesichtet
            Bestiarium.aufgehoben(s, FremdeItems.SPORENBEUTEL.get());
            h.assertTrue(w.stufe(def("pilzling").id()) == BestiariumWissen.UNBEKANNT, "Sporenbeutel verraet keinen unbekannten Pilzling");
            Bestiarium.aufgehoben(s, FremdeItems.DISTELFELL.get());
            h.assertTrue(w.eintrag(def("distelhase").id()).anatomie() == BestiariumWissen.BEUTE, "Distelfell aufgehoben: Beute bekannt");

            // Nur ansehen reicht nie weiter als gesichtet
            for (int i = 0; i < 30; i++)
            {
                Bestiarium.gefunden(s, def("knochensammler"));
            }
            h.assertTrue(w.stufe(def("knochensammler").id()) == BestiariumWissen.GESICHTET, "dreissig gesehen = immer noch nur gesichtet");
            ende(h, s, hase);
        });
    }

    private static void schaue(final ServerPlayer s, final Mob m)
    {
        s.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, m.getBoundingBox().getCenter());
    }

    private static void sekunden(final ServerPlayer s, final int n)
    {
        for (int i = 0; i < 2 * n; i++)
        {
            Bestiarium.pruefe(s, 100000 + i * 10L);
        }
    }

    /** Beobachten: aus der Naehe mit dem Blick darauf oder durchs Fernrohr, ein einzelnes Wesen gibt nur begrenzt viel her. */
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void beobachtenAusDerNaeheUndDurchsFernrohr(final GameTestHelper h)
    {
        final BlockPos pos = h.absolutePos(new BlockPos(1, 0, 1)).above(150);
        final ServerPlayer s = spieler(h, pos);
        final BestiariumWissen w = Bestiarium.wissen(s);
        final var id = def("moosbock").id();
        final Mob a = wesen(h, FremdeEntities.MOOSBOCK.get(), pos.east(6), MobSpawnType.EVENT);
        // In der Naehe, aber weggeschaut: gesichtet, nicht beobachtet
        s.setYRot(90);
        s.setXRot(0);
        sekunden(s, 20);
        h.assertTrue(w.stufe(id) == BestiariumWissen.GESICHTET && w.eintrag(id).beobachtet() == 0, "weggeschaut: " + w.eintrag(id));
        schaue(s, a);
        sekunden(s, 5);
        h.assertTrue(w.stufe(id) == BestiariumWissen.GESICHTET && w.eintrag(id).beobachtet() == 100, "5 Sekunden: " + w.eintrag(id));
        sekunden(s, 5);
        h.assertTrue(w.stufe(id) == BestiariumWissen.BEOBACHTET, "10 Sekunden: Lebensraum");
        sekunden(s, 100);
        h.assertTrue(w.stufe(id) == BestiariumWissen.BEOBACHTET && w.eintrag(id).beobachtet() == 600, "eines bringt hoechstens 30 Sekunden: " + w.eintrag(id));
        a.discard();

        // Ein zweites, 40 Bloecke entfernt: mit blossem Auge nichts, durchs Fernrohr schon
        TestHilfe.sobaldGeladen(h, pos.east(20), 26, () -> {
            final Mob b = wesen(h, FremdeEntities.MOOSBOCK.get(), pos.east(40), MobSpawnType.EVENT);
            schaue(s, b);
            sekunden(s, 5);
            h.assertTrue(w.eintrag(id).beobachtet() == 600, "zu weit fuers blosse Auge");
            s.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SPYGLASS));
            s.startUsingItem(InteractionHand.MAIN_HAND);
            h.assertTrue(s.isScoping(), "schaut durchs Fernrohr");
            sekunden(s, 30);
            h.assertTrue(w.stufe(id) == BestiariumWissen.ERFORSCHT, "60 Sekunden an zweien: Umgang, ist " + w.eintrag(id));
            h.assertTrue(w.eintrag(id).anatomie() == 0, "Beobachten verraet keine Anatomie");
            ende(h, s, a, b);
        });
    }

    /** Zaehmen: sofort der Umgang, nach langem Zusammenleben alles. */
    @GameTest(template = TEMPLATE)
    public static void zusammenlebenBringtAlles(final GameTestHelper h)
    {
        final BlockPos pos = h.absolutePos(new BlockPos(1, 0, 1)).above(170);
        final ServerPlayer s = spieler(h, pos);
        final BestiariumWissen w = Bestiarium.wissen(s);
        final Art art = Art.von(def("frostwolf"));
        final var wolf = (fantasyserver.fremde.entity.Begleiter) wesen(h, FremdeEntities.FROSTWOLF.get(), pos.east(3), MobSpawnType.EVENT);
        Bestiarium.zusammen(s);
        h.assertTrue(w.stufe(art.id()) == BestiariumWissen.UNBEKANNT, "ein wildes lehrt nichts");
        wolf.tame(s);
        Bestiarium.gezaehmt(wolf, s);
        h.assertTrue(w.stufe(art.id()) == BestiariumWissen.ERFORSCHT && w.eintrag(art.id()).anatomie() == 0 && !Bestiarium.vertraut(s, art), "gezaehmt: Umgang");
        for (int i = 0; i < 2 * fantasyserver.fremde.Config.BESTIARIUM_VERTRAUT_AB.get(); i++)
        {
            Bestiarium.zusammen(s);
        }
        final BestiariumDaten.Seite seite = Bestiarium.daten(s).seiten().stream().filter(x -> x.wesen().equals(art.id())).findFirst().orElseThrow();
        h.assertTrue(Bestiarium.vertraut(s, art) && seite.vertraut() == 100 && seite.koerper().size() == 4 && seite.koerper().get(0) > 0 && !seite.beute().isEmpty(),
                "vertraut: Koerperbau und Beute " + seite.koerper() + ", " + seite.beute());
        h.assertTrue(seite.faehrte().bekannt(), "und wo die Art gerade lebt");
        h.assertTrue(Bestiarium.erkannt(s, wolf) != null, "erkennt sie auf einen Blick");
        ende(h, s, wolf);
    }

    /** Eine Familie steht erst im Buch, wenn ein Vertreter gefunden ist. Alte Buecher behalten, was sie wussten. */
    @GameTest(template = TEMPLATE)
    public static void nurGefundeneFamilienUndAlteBuecher(final GameTestHelper h)
    {
        final ServerPlayer s = spieler(h, hoch(h, 11, 1));
        h.assertTrue(Bestiarium.daten(s).gefundeneFamilien().isEmpty(), "leeres Buch: keine Familie");
        Bestiarium.gefunden(s, def("moosbock"));
        final BestiariumDaten d = Bestiarium.daten(s);
        h.assertTrue(d.gefundeneFamilien().size() == 1 && d.gefundeneFamilien().get(0).id().equals(Art.von(def("moosbock")).familie()), "nur die des Moosbocks");
        h.assertTrue(d.familien().size() > 30 && !d.alleVollstaendig(), "die uebrigen zaehlen weiter fuer den Goldschnitt");

        final net.minecraft.nbt.CompoundTag alt = new net.minecraft.nbt.CompoundTag();
        alt.putInt("funde", 1);
        alt.putInt("stufe", BestiariumWissen.ERFORSCHT);
        final var e = BestiariumWissen.Eintrag.CODEC.parse(NbtOps.INSTANCE, alt).getOrThrow();
        h.assertTrue(e.stufe() == BestiariumWissen.ERFORSCHT && e.anatomie() == BestiariumWissen.KOERPERBAU, "alter Eintrag behaelt alles: " + e);

        // Jede Art hat Angaben zum Koerperbau, und die Beutetabellen lassen sich lesen
        final StringBuilder ohne = new StringBuilder();
        final StringBuilder karg = new StringBuilder();
        for (final Art a : Art.alle())
        {
            if (fantasyserver.fremde.bestiarium.Anatomie.koerper(a).size() != 4)
            {
                ohne.append(a.id().getPath()).append(' ');
            }
            if (fantasyserver.fremde.bestiarium.Anatomie.beute(h.getLevel().getServer(), a).isEmpty())
            {
                karg.append(a.id().getPath()).append(' ');
            }
        }
        Fremde.LOGGER.info("Ohne Beutetabelle: {}", karg);
        h.assertTrue(ohne.isEmpty(), "ohne Koerperbau: " + ohne);
        ende(h, s);
    }

    @GameTest(template = TEMPLATE)
    public static void buchinhaltUndSpeichern(final GameTestHelper h)
    {
        final ServerLevel level = h.getLevel();
        final ServerPlayer s = spieler(h, hoch(h, 9, 1));
        Bestiarium.hebe(s, def("moosbock"), BestiariumWissen.ERFORSCHT);
        Bestiarium.gefunden(s, def("irrlicht"));
        Bestiarium.alles(s, Art.von(def("dornling")));

        final BestiariumDaten d = Bestiarium.daten(s);
        h.assertTrue(d.seiten().size() == Art.alle().size(), "alle Arten im Buch, auch unbekannte");
        h.assertTrue(d.seiten().stream().filter(x -> x.stufe() > 0).count() == 3, "drei gefunden");
        final RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
        BestiariumDaten.CODEC.encode(buf, d);
        final BestiariumDaten zurueck = BestiariumDaten.CODEC.decode(buf);
        h.assertTrue(zurueck.seiten().equals(d.seiten()) && zurueck.spieler().equals(d.spieler())
                && zurueck.chronik().size() == d.chronik().size(), "Paket uebersteht Kodieren und Dekodieren");

        final Tag nbt = BestiariumWissen.CODEC.encodeStart(NbtOps.INSTANCE, Bestiarium.wissen(s)).getOrThrow();
        final BestiariumWissen geladen = BestiariumWissen.CODEC.parse(NbtOps.INSTANCE, nbt).getOrThrow();
        h.assertTrue(geladen.alle().equals(Bestiarium.wissen(s).alle()) && geladen.buchErhalten(), "Wissen wird gespeichert und geladen");

        h.assertTrue(level.getRecipeManager().byKey(Fremde.id("bestiarium")).isPresent(), "Rezept Bestiarium");
        ende(h, s);
    }
}
