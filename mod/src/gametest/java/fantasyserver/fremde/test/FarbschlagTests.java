package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumDaten;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.Varianten;
import fantasyserver.fremde.entity.Variantentraeger;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;

import static fantasyserver.fremde.test.TestHilfe.kreativer;

/** Farbschlaege: andere Farbe, gleiche Art (docs/fremde/03-bestiarium.md, Abschnitt 2.3). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class FarbschlagTests
{
    private static final String TEMPLATE = "leer";
    private static final Map<String, String> FARBEN = Map.of("grabwuehler", "albino_grabwuehler", "staublaeufer", "albino_staublaeufer",
            "reifgams", "kohlgams", "nebeleule", "russeule", "glanzelster", "zimtelster");

    private static Mob wesen(final GameTestHelper h, final String name, final BlockPos pos)
    {
        final Mob m = Spawner.spawne(h.getLevel(), BuiltInRegistries.ENTITY_TYPE.get(Fremde.id(name)), pos, MobSpawnType.EVENT);
        h.assertTrue(m != null, "gespawnt: " + name);
        m.setNoAi(true);
        m.setNoGravity(true);
        return m;
    }

    @GameTest(template = TEMPLATE, batch = "farbschlag")
    public static void farbschlagIstKeineEigeneArt(final GameTestHelper h)
    {
        final BlockPos pos = h.absolutePos(new BlockPos(1, 0, 1)).above(90);
        FARBEN.forEach((name, farbe) -> {
            final WesenDefinition def = WesenRegister.get(Fremde.id(name));
            h.assertTrue(farbe.equals(Varianten.waehle(def, "sommer", 0.005)), "Wurf unter 1 % = " + farbe);
            h.assertTrue(Varianten.waehle(def, "sommer", 0.5).isEmpty(), "Wurf 50 % = Grundform");
            h.assertTrue(Art.get(Fremde.id(farbe)) == null, farbe + " hat keinen eigenen Eintrag");
            final Mob m = wesen(h, name, pos);
            final var loot = m.getLootTable();
            ((Variantentraeger) m).setzeVariante(farbe);
            h.assertTrue(Fremde.id(farbe).equals(Varianten.farbschlag(m)), "Farbschlag erkannt: " + farbe);
            h.assertTrue(m.getLootTable().equals(loot), "gleiche Drops wie die Grundform: " + m.getLootTable());
            h.assertTrue(Art.von(m).id().equals(Fremde.id(name)), "zaehlt als Grundform: " + Art.von(m));
            final CompoundTag tag = new CompoundTag();
            m.saveWithoutId(tag);
            final Mob kopie = (Mob) m.getType().create(h.getLevel());
            kopie.load(tag);
            h.assertTrue(farbe.equals(((Variantentraeger) kopie).variante()), "Farbe gespeichert: " + farbe);
            kopie.discard();
            m.discard();
        });
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "farbschlag")
    public static void farbschlagWirdVermerkt(final GameTestHelper h)
    {
        final BlockPos pos = h.absolutePos(new BlockPos(1, 0, 1)).above(110);
        final ServerPlayer s = kreativer(h);
        s.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        final BestiariumWissen w = Bestiarium.wissen(s);
        w.leeren();
        w.setzeBuchErhalten(true);
        final Mob gams = wesen(h, "reifgams", pos.east(3));
        Bestiarium.pruefe(s, 1000);
        Bestiarium.pruefe(s, 1030);
        h.assertTrue(farben(s).isEmpty(), "gewoehnliche Reifgams: kein Vermerk");
        final Mob kohl = wesen(h, "reifgams", pos.east(3).south(2));
        ((Variantentraeger) kohl).setzeVariante("kohlgams");
        Bestiarium.pruefe(s, 1100);
        Bestiarium.pruefe(s, 1130);
        h.assertTrue(w.eintrag(Fremde.id("reifgams")).funde() == 2, "zaehlt als Fund der Reifgams");
        h.assertTrue(w.stufe(Fremde.id("kohlgams")) == BestiariumWissen.UNBEKANNT, "kein eigener Eintrag");
        h.assertTrue(farben(s).equals(List.of("variante.fremde.kohlgams")), "Vermerk auf der Seite der Reifgams: " + farben(s));
        final var nbt = BestiariumWissen.CODEC.encodeStart(NbtOps.INSTANCE, w).getOrThrow();
        h.assertTrue(BestiariumWissen.CODEC.parse(NbtOps.INSTANCE, nbt).getOrThrow().kenntFarbschlag(Fremde.id("kohlgams")), "Vermerk gespeichert");
        h.assertFalse(BestiariumWissen.CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow().kenntFarbschlag(Fremde.id("kohlgams")),
                "alter Spielstand ohne Vermerke laedt");
        gams.discard();
        kohl.discard();
        Bestiarium.abgemeldet(s.getUUID());
        h.getLevel().getServer().getPlayerList().remove(s);
        h.succeed();
    }

    /** Vermerke der Reifgams, einmal ueber das Netzwerkformat geschickt. */
    private static List<String> farben(final ServerPlayer s)
    {
        final BestiariumDaten.Seite seite = Bestiarium.daten(s).seiten().stream().filter(x -> x.wesen().equals(Fremde.id("reifgams")))
                .findFirst().orElseThrow();
        final var buf = Unpooled.buffer();
        BestiariumDaten.Seite.CODEC.encode(buf, seite);
        return BestiariumDaten.Seite.CODEC.decode(buf).farbschlaege();
    }
}
