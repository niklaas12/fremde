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
    }

    @GameTest(template = TEMPLATE)
    public static void zuWeitWegZaehltNicht(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 3, 1);
        final ServerPlayer s = spieler(h, pos);
        final Mob hase = wesen(h, FremdeEntities.DISTELHASE.get(), pos.east(12), MobSpawnType.EVENT);
        Bestiarium.pruefe(s, 1000);
        Bestiarium.pruefe(s, 1100);
        h.assertTrue(Bestiarium.wissen(s).stufe(def("distelhase").id()) == BestiariumWissen.UNBEKANNT, "12 Bloecke sind zu weit");
        ende(h, s, hase);
    }

    @GameTest(template = TEMPLATE)
    public static void spawnEiZaehltNicht(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 5, 1);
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
    }

    @GameTest(template = TEMPLATE)
    public static void wissensstufen(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 7, 1);
        final ServerPlayer s = spieler(h, pos);
        final BestiariumWissen w = Bestiarium.wissen(s);

        // Erlegt: sofort erforscht, auch ohne vorher gesichtet
        final Mob dorn = wesen(h, FremdeEntities.DORNLING.get(), pos.east(2), MobSpawnType.EVENT);
        dorn.hurt(s.damageSources().playerAttack(s), 1000f);
        h.assertTrue(w.stufe(def("dornling").id()) == BestiariumWissen.ERFORSCHT, "erlegt = erforscht");

        // Interaktion: beobachtet
        final Mob hase = wesen(h, FremdeEntities.DISTELHASE.get(), pos.west(2), MobSpawnType.EVENT);
        s.interactOn(hase, InteractionHand.MAIN_HAND);
        h.assertTrue(w.stufe(def("distelhase").id()) == BestiariumWissen.BEOBACHTET, "Interaktion = beobachtet, ist " + w.stufe(def("distelhase").id()));

        // Gegenstand aufheben: erforscht, aber nur, wenn schon gesichtet
        Bestiarium.aufgehoben(s, FremdeItems.SPORENBEUTEL.get());
        h.assertTrue(w.stufe(def("pilzling").id()) == BestiariumWissen.UNBEKANNT, "Sporenbeutel verraet keinen unbekannten Pilzling");
        Bestiarium.aufgehoben(s, FremdeItems.DISTELFELL.get());
        h.assertTrue(w.stufe(def("distelhase").id()) == BestiariumWissen.ERFORSCHT, "Distelfell aufgehoben = erforscht");

        // Fuenf Funde: beobachtet
        for (int i = 0; i < 5; i++)
        {
            h.assertTrue(w.stufe(def("knochensammler").id()) < BestiariumWissen.BEOBACHTET, "vor dem fuenften Fund nur gesichtet");
            Bestiarium.gefunden(s, def("knochensammler"));
        }
        h.assertTrue(w.stufe(def("knochensammler").id()) == BestiariumWissen.BEOBACHTET, "fuenf Funde = beobachtet");
        ende(h, s, hase);
    }

    @GameTest(template = TEMPLATE)
    public static void buchinhaltUndSpeichern(final GameTestHelper h)
    {
        final ServerLevel level = h.getLevel();
        final ServerPlayer s = spieler(h, hoch(h, 9, 1));
        Bestiarium.hebe(s, def("moosbock"), BestiariumWissen.ERFORSCHT);
        Bestiarium.gefunden(s, def("irrlicht"));

        final BestiariumDaten d = Bestiarium.daten(s);
        h.assertTrue(d.seiten().size() == Art.alle().size(), "alle Arten im Buch, auch unbekannte");
        h.assertTrue(d.seiten().stream().filter(x -> x.stufe() > 0).count() == 2, "zwei gefunden");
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
