package fantasyserver.fremde.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.drache.Drachenhort;
import fantasyserver.fremde.drache.Drachenstufe;
import fantasyserver.fremde.drache.EigeneDrachen;
import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.entity.Erddrache;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Jungdrache;
import fantasyserver.fremde.flug.Flugbann;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Grundformen der echten Drachen: Wer Fluegel hat, fliegt, wer keine hat, springt (docs/fremde/13-echte-drachen.md, Abschnitt 16). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class DrachenformTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 10;
    private static final int HOCH = 12;

    private static void inHalle(final GameTestHelper h, final java.util.function.Consumer<BlockPos> test)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, R, HOCH, true);
        sobaldGeladen(h, p, R + 2, () -> test.accept(p));
    }

    private static void fertig(final GameTestHelper h, final BlockPos p)
    {
        abbauen(h, p, R, HOCH);
        h.succeed();
    }

    private static <T extends EchterDrache> T drache(final GameTestHelper h, final EntityType<T> typ, final BlockPos p, final Drachenstufe stufe)
    {
        final T d = starr(h, typ, p);
        d.setzeStufe(stufe);
        d.setHealth(d.getMaxHealth());
        return d;
    }

    private static Pig schwein(final GameTestHelper h, final BlockPos p)
    {
        final Pig s = starr(h, EntityType.PIG, p);
        s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        s.setHealth(500);
        s.setOnGround(true);
        return s;
    }

    private static Jungdrache eigener(final GameTestHelper h, final BlockPos p, final ServerPlayer s, final Drachenelement e)
    {
        final Jungdrache d = starr(h, FremdeEntities.JUNGDRACHE.get(), p);
        d.praege(e, true);
        d.setzeStufe(Drachenstufe.ERWACHSEN, false);
        d.setHealth(d.getMaxHealth());
        d.zaehmversuch(s, true);
        s.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return d;
    }

    private static JsonElement datei(final String pfad)
    {
        try (InputStreamReader r = new InputStreamReader(DrachenformTests.class.getResourceAsStream("/assets/fremde/" + pfad), StandardCharsets.UTF_8))
        {
            return JsonParser.parseReader(r);
        }
        catch (final IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    /** Breite des Modells von Fluegelspitze zu Fluegelspitze in Bloecken, 0 ohne Fluegel. */
    private static double spannweite(final String name)
    {
        double weit = 0;
        final JsonArray knochen = datei("geo/entity/" + name + ".geo.json").getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones");
        for (final JsonElement k : knochen)
        {
            if (k.getAsJsonObject().get("name").getAsString().startsWith("wing_") && k.getAsJsonObject().has("cubes"))
            {
                for (final JsonElement c : k.getAsJsonObject().getAsJsonArray("cubes"))
                {
                    final double x = c.getAsJsonObject().getAsJsonArray("origin").get(0).getAsDouble();
                    weit = Math.max(weit, Math.max(Math.abs(x), Math.abs(x + c.getAsJsonObject().getAsJsonArray("size").get(0).getAsDouble())));
                }
            }
        }
        return weit * 2 / 16;
    }

    @GameTest(template = TEMPLATE, batch = "drachenform_modelle")
    public static void werFliegtHatGrosseFluegel(final GameTestHelper h)
    {
        for (final Drachenelement e : Drachenelement.values())
        {
            final String name = BuiltInRegistries.ENTITY_TYPE.getKey(Drachenhort.typ(e)).getPath();
            final double weit = spannweite(name);
            h.assertTrue(e == Drachenelement.ERDE ? weit == 0 : weit >= 8, name + ": Spannweite " + weit);
            final var bewegungen = datei("animations/entity/" + name + ".animation.json").getAsJsonObject().getAsJsonObject("animations");
            h.assertTrue(bewegungen.has("move.fly") && bewegungen.has("move.swim") == (e == Drachenelement.WASSER), name + ": Bewegungen");
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "drachenform_sprung", timeoutTicks = 400)
    public static void wilderErddracheSpringt(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final Erddrache d = drache(h, FremdeEntities.ERDDRACHE.get(), p.west(6), Drachenstufe.ERWACHSEN);
            final Pig s = schwein(h, p.east(5));
            final double vorher = d.distanceTo(s);
            final double[] hoch = {0};
            d.setNoAi(false);
            d.setOnGround(true);
            d.setTarget(s);
            d.abheben();
            h.assertTrue(d.fliegt() && !d.isNoGravity(), "ohne Fluegel wirkt die Schwerkraft weiter");
            h.onEachTick(() -> hoch[0] = Math.max(hoch[0], d.getY() - p.getY()));
            h.startSequence().thenWaitUntil(() -> h.assertTrue(!d.fliegt(), "springt noch")).thenExecute(() -> {
                h.assertTrue(hoch[0] > 1.5 && hoch[0] < 8, "ein Sprung, kein Flug: " + hoch[0]);
                h.assertTrue(d.distanceTo(s) < vorher - 3, "auf das Ziel zu: " + vorher + " / " + d.distanceTo(s));
                h.assertTrue(s.getHealth() < s.getMaxHealth(), "der Aufprall trifft");
                fertig(h, p);
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "drachenform_ritt", timeoutTicks = 300)
    public static void eigenerErddracheFliegtNicht(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final ServerPlayer s = ueberlebender(h, p.north(5));
            final Jungdrache d = eigener(h, p, s, Drachenelement.ERDE);
            d.setNoAi(false);
            d.mobInteract(s, InteractionHand.MAIN_HAND);
            h.assertTrue(s.getVehicle() == d && !d.hatFluegel() && !d.hatKraft(s), "traegt, aber fliegt nicht");
            h.assertTrue(d.getAttributeValue(Attributes.STEP_HEIGHT) > 2, "steigt zwei Bloecke hoch");
            for (int i = 0; i < 20; i++)
            {
                d.setPos(p.getX() + 0.5, p.getY() + 5 + i * 0.01, p.getZ() + 0.5);
                d.setOnGround(false);
                d.aiStep();
            }
            h.assertFalse(d.inDerLuft() || d.isNoGravity() || Flugbann.fliegt(s, true), "ein Sprung zaehlt nicht als Flug");
            h.assertTrue(d.stuerzen(), "aus dem Sprung stoesst er hinab");
            s.stopRiding();
            EigeneDrachen.get(h.getLevel().getServer()).vergiss(s.getUUID());
            weg(h, s);
            fertig(h, p);
        });
    }
}
