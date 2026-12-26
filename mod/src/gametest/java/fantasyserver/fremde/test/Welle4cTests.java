package fantasyserver.fremde.test;

import com.mojang.authlib.GameProfile;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Himmelsjaeger;
import fantasyserver.fremde.entity.Sturmschwinge;
import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/**
 * Welle 4c (Das Unbekannte, Himmelsjaeger): die Sturmschwinge (docs/fremde/06-flugbann.md).
 * Alle Wesen stehen hoch ueber dem Testfeld, ueber den Hoehen der anderen Testklassen.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle4cTests
{
    private static final String TEMPLATE = "leer";

    private static FakePlayer flieger(final GameTestHelper h, final String name)
    {
        final FakePlayer p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
        p.removeAllEffects();
        p.getAbilities().mayfly = true;
        p.getAbilities().flying = true;
        p.stopFallFlying();
        return p;
    }

    private static void abmelden(final FakePlayer p)
    {
        p.removeAllEffects();
        p.getAbilities().flying = false;
        p.getAbilities().mayfly = false;
        Flugbann.abgemeldet(p.getUUID());
    }

    private static <T extends Entity> T setze(final GameTestHelper h, final EntityType<T> typ, final BlockPos p)
    {
        final T e = typ.create(h.getLevel());
        e.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0f, 0f);
        if (e instanceof Mob mob)
        {
            mob.setPersistenceRequired();
        }
        h.getLevel().addFreshEntity(e);
        return e;
    }

    @GameTest(template = TEMPLATE)
    public static void datenUndRegeln(final GameTestHelper h)
    {
        final WesenDefinition def = WesenRegister.get(Fremde.id("sturmschwinge"));
        h.assertTrue(def != null && def.heimatring() == 4 && def.grenze() == 2, "Sturmschwinge: Ring 4, Grenze 2");
        h.assertTrue(Flugbann.himmelsjaeger(def), "Sturmschwinge ist Himmelsjaeger");
        h.assertTrue(def.daten().familie().equals(Fremde.id("greifvoegel")), "Familie Greifvoegel");
        h.assertTrue(Art.get(Fremde.id("sturmschwinge")) != null, "Eintrag im Bestiarium");
        h.assertTrue(def.daten().elite().isPresent(), "Hat eine Elite");
        final LootTable t = h.getLevel().getServer().reloadableRegistries()
                .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("entities/sturmschwinge")));
        h.assertTrue(t != LootTable.EMPTY, "Loot-Tabelle fehlt");
        h.assertTrue(FremdeSounds.STURMSCHWINGE_SCHWINGEN.get() != null, "Sounds registriert");

        // Der normale Spawner laesst sie aus, ueberall
        final var ebene = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS);
        for (final Spawner.Lage lage : Spawner.Lage.values())
        {
            final double g = Spawner.gewicht(def, def.heimatring(), 1.0, new Spawner.Umstaende(4, Stufe.ERWACHT, 0, "herbst", ebene, lage, 0, false), 0, 0.3, 0.03);
            h.assertTrue(g == 0, "Normaler Spawner nimmt die Sturmschwinge nicht (" + lage + ")");
        }

        // Spieler am Boden nimmt sie nie ins Ziel, auch nicht, wenn er sie trifft
        final Sturmschwinge s = setze(h, FremdeEntities.STURMSCHWINGE.get(), h.absolutePos(new BlockPos(1, 360, 1)));
        h.assertTrue(s instanceof Himmelsjaeger, "Zaehlt zu den Himmelsjaegern (eigene Obergrenze)");
        final FakePlayer boden = flieger(h, "sturmtest_boden");
        boden.getAbilities().flying = false;
        s.setLastHurtByMob(boden);
        h.assertTrue(s.getTarget() == null, "Am Boden kein Ziel");
        s.discard();
        abmelden(boden);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void stossBanntUndSchleudert(final GameTestHelper h)
    {
        final BlockPos p = h.absolutePos(new BlockPos(1, 364, 1));
        final Sturmschwinge s = setze(h, FremdeEntities.STURMSCHWINGE.get(), p);
        final Pig ziel = setze(h, EntityType.PIG, p.offset(0, 0, 2));
        ziel.setNoGravity(true);
        h.assertTrue(s.inReichweite(ziel), "Ziel in Reichweite");
        h.assertTrue(s.stossen(ziel), "Stoss trifft");
        final var bann = ziel.getEffect(FremdeEffekte.FLUGBANN);
        h.assertTrue(bann != null && bann.getDuration() >= (Sturmschwinge.BANN_SEKUNDEN - 1) * 20,
                "30 Sekunden Flugbann: " + (bann == null ? 0 : bann.getDuration()));
        h.assertTrue(ziel.hasEffect(MobEffects.SLOW_FALLING), "Langsamer Fall statt Absturz");
        final Vec3 v = ziel.getDeltaMovement();
        h.assertTrue(v.z > 1.0 && v.y > 0, "Zurueckgeschleudert, weg von ihr: " + v);
        h.assertTrue(s.stossPause() > 0, "Nach dem Stoss steigt sie wieder auf");
        ziel.discard();
        s.discard();
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 320)
    public static void verfolgtBisZurLandung(final GameTestHelper h)
    {
        final BlockPos p = h.absolutePos(new BlockPos(1, 368, 1));
        TestChunks.laden(h, p, 4);
        final Sturmschwinge s = setze(h, FremdeEntities.STURMSCHWINGE.get(), p);
        // Wesen ticken nur in geladenen Chunks (TestChunks): Sie bleibt an ihrem Platz, gemessen wird, wohin sie fliegen will
        h.onEachTick(() -> s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5));
        final FakePlayer beute = flieger(h, "sturmtest_beute");
        // Weit weg, weiter als ein Windreisser sucht: Sie haelt das Ziel trotzdem
        beute.moveTo(p.getX() + 90.5, p.getY() + 4, p.getZ() + 0.5);
        Flugbann.pruefe(h.getLevel(), beute, 20);
        if (!Flugbann.beute(beute))
        {
            // Zivilisationsbloecke anderer Tests machen den Ort bewohnt: dort jagt sie nicht
            h.assertTrue(Flugbann.zustand(beute).frei(), "Fliegt, ist aber keine Beute");
            s.discard();
            abmelden(beute);
            h.succeed();
            return;
        }
        s.setTarget(beute);
        h.runAfterDelay(10, () -> {
            h.assertTrue(s.getTarget() == beute, "Haelt die Beute auf 90 Bloecke");
            h.assertTrue(s.getDeltaMovement().x > 0.5, "Fliegt ihr nach: " + s.getDeltaMovement());
            // Die Beute landet, nicht weit von ihr
            beute.moveTo(p.getX() + 10.5, p.getY(), p.getZ() + 0.5);
            beute.getAbilities().flying = false;
        });
        h.runAfterDelay(30, () -> {
            h.assertTrue(s.getTarget() == beute && s.warten() > 0, "Gelandet: Sie wartet und kreist (" + s.warten() + ")");
            h.assertFalse(beute.hasEffect(FremdeEffekte.FLUGBANN), "Wer am Boden ist, wird nicht angegriffen");
            // Wieder abheben: Die Jagd geht weiter
            beute.getAbilities().flying = true;
        });
        h.runAfterDelay(33, () -> {
            h.assertTrue(s.getTarget() == beute && s.warten() == 0, "Hebt die Beute wieder ab, jagt sie weiter");
            beute.removeAllEffects();
            beute.getAbilities().flying = false;
        });
        h.runAfterDelay(33 + Sturmschwinge.WARTEN + 10, () -> {
            h.assertTrue(s.getTarget() == null, "Nach der Wartezeit laesst sie ab. Stand: ziel=" + s.getTarget() + " beute=" + (s.getTarget() == beute) + " warten=" + s.warten() + " fliegt=" + beute.getAbilities().flying + " mayfly=" + beute.getAbilities().mayfly + " istBeute=" + Flugbann.beute(beute));
            h.assertFalse(beute.hasEffect(FremdeEffekte.FLUGBANN), "Kein Angriff am Boden");
            s.setTarget(beute);
            beute.moveTo(p.getX() + Sturmschwinge.VERFOLGWEITE + 60, p.getY(), p.getZ());
            beute.getAbilities().flying = true;
        });
        h.runAfterDelay(33 + Sturmschwinge.WARTEN + 13, () -> {
            h.assertTrue(s.getTarget() == null, "Ausser Verfolgweite laesst sie ab");
            s.discard();
            abmelden(beute);
            h.succeed();
        });
    }
}
