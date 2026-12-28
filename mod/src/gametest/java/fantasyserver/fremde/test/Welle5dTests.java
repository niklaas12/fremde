package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.entity.FahlerGast;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.KoenigInGelb;
import fantasyserver.fremde.entity.Stueckwerk;
import fantasyserver.fremde.inhalt.Einladung;
import fantasyserver.fremde.inhalt.Entrueckung;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.KnochenhortBlockEntity;
import fantasyserver.fremde.inhalt.Stueck;
import fantasyserver.fremde.koenig.Koenig;
import fantasyserver.fremde.koenig.KoenigDaten;
import fantasyserver.fremde.koenig.StueckText;
import fantasyserver.fremde.koenig.Vorhang;
import fantasyserver.fremde.spawn.Einbruch;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Welle 5d: Der Koenig in Gelb, das Stueck und die Einladung (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitte 5.1, 5.2, 6.2).
 * Der Kampf mit dem Koenig liegt in einem eigenen Batch: Sein Sieg laesst das Stueck ruhen, das darf die Einladung nicht stoeren.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle5dTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "welle5d";
    private static final String BATCH_KOENIG = "welle5d_koenig";

    // ---------------------------------------------------------------- Definition und Stueck

    /** Der Koenig steht ausserhalb der Ringe, bricht nie ein und hat kein Spawn-Ei. Das Stueck ist nur in Ring 4 zu finden. */
    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void definition(final GameTestHelper h)
    {
        final WesenDefinition d = WesenRegister.get(Fremde.id("koenig_in_gelb"));
        h.assertTrue(d != null && d.ausserhalb() && d.pruefe().isEmpty(), "geladen und gueltig");
        h.assertTrue(Art.von(d).ring() == Art.RING_AUSSERHALB, "ausserhalb der Ringe");
        h.assertFalse(BuiltInRegistries.ITEM.containsKey(Fremde.id("koenig_in_gelb_spawn_egg")), "ohne Spawn-Ei");
        final var ebene = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS);
        h.assertTrue(Einbruch.chance(d, new Spawner.Umstaende(4, Stufe.AUFGEWUEHLT, 0, "sommer", ebene, Spawner.Lage.OBERFLAECHE, 15, true)) == 0,
                "bricht nie ein");
        h.assertTrue(BuiltInRegistries.LOOT_CONDITION_TYPE.containsKey(Fremde.id("stueck_moeglich")), "Loot-Bedingung registriert");
        h.assertFalse(Koenig.stueckMoeglich(h.getLevel(), h.getLevel().getSharedSpawnPos()), "nicht in Ring 0");
        h.assertTrue(Koenig.stueckMoeglich(h.getLevel(), h.absolutePos(BlockPos.ZERO)), "im Testfeld (Ring 4) moeglich");
        h.succeed();
    }

    /** Die Buchdatei: zwei Akte, der zweite verschleiert bis auf Woerter in eckigen Klammern, auch in Regieanweisungen. */
    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void buchdatei(final GameTestHelper h)
    {
        final var akte = StueckText.akte(List.of("# Anmerkung", "== Akt 1 ==", "TITEL", "", "---", "CASSILDA:", "Zeile [eins]",
                "== Akt 2 ==", "(Nacht [Mond].)", "fremd [lesbar] fremd", "(Ein Saal", "am See.)", "fremd"));
        h.assertTrue(akte.get(0).size() == 2 && akte.get(1).size() == 1, "Seiten je Akt: " + akte.get(0).size() + "/" + akte.get(1).size());
        h.assertTrue(StueckText.seite(akte.get(0).get(1), false).getString().equals("CASSILDA:\nZeile eins"), "Akt 1 lesbar, ohne Klammern");
        final Component zwei = StueckText.seite(akte.get(1).get(0), true);
        h.assertTrue(zwei.getString().equals("(Nacht Mond.)\nfremd lesbar fremd\n(Ein Saal\nam See.)\nfremd"), "Text des zweiten Akts: " + zwei.getString());
        final List<Component> teile = zwei.toFlatList();
        h.assertTrue(teile.stream().anyMatch(c -> c.getStyle().isObfuscated() && c.getString().contains("fremd")), "verschleiert");
        h.assertTrue(teile.stream().anyMatch(c -> !c.getStyle().isObfuscated() && c.getString().equals("lesbar")), "Klammerwort lesbar");
        h.assertTrue(teile.stream().anyMatch(c -> c.getStyle().isObfuscated() && c.getStyle().isItalic() && c.getString().equals("(Nacht")), "Regieanweisung verschleiert und kursiv");
        h.assertTrue(teile.stream().anyMatch(c -> !c.getStyle().isObfuscated() && c.getString().equals("Mond")), "Klammerwort in Regieanweisung lesbar");
        h.assertTrue(teile.stream().anyMatch(c -> c.getStyle().isObfuscated() && c.getStyle().isItalic() && c.getString().equals("am See.)")), "Regieanweisung ueber zwei Zeilen kursiv");
        h.assertTrue(teile.stream().filter(c -> c.getString().equals("fremd")).allMatch(c -> c.getStyle().isObfuscated() && !c.getStyle().isItalic()), "nach der Anweisung nicht mehr kursiv");
        // Nahezu unleserlich: von Anfang an fast alles, nach wenigen Seiten alles
        h.assertTrue(StueckText.wahn(0, 30) == StueckText.WAHN_START && StueckText.wahn(1, 30) > StueckText.WAHN_START && StueckText.wahn(3, 30) == 1 && StueckText.wahn(29, 30) == 1,
                "Anteil steigt: " + StueckText.wahn(0, 30) + " " + StueckText.wahn(1, 30));
        // Ein Buch: der zweite Akt folgt direkt auf den ersten
        final StueckText.Gebunden gebunden = StueckText.binde(List.of("== Akt 1 ==", "eins", "---", "zwei", "== Akt 2 ==", "fremd [Gelb]"));
        h.assertTrue(gebunden.seiten().size() == 3 && gebunden.akt2() == 2, "beide Akte in einem Buch: " + gebunden.seiten().size() + "/" + gebunden.akt2());
        h.assertTrue(gebunden.seiten().get(1).getString().equals("zwei") && gebunden.seiten().get(2).toFlatList().stream()
                .anyMatch(c -> c.getStyle().isObfuscated()), "erster Akt lesbar, zweiter verschleiert");
        final List<String> lang = List.of("eins zwei drei vier fuenf sechs sieben acht neun zehn elf zwoelf", "(dreizehn vierzehn fuenfzehn sechzehn)");
        final Component halb = StueckText.seite(lang, 0.5, 3);
        h.assertTrue(halb.getString().equals(String.join("\n", lang)), "Text bleibt gleich: " + halb.getString());
        h.assertTrue(halb.toFlatList().stream().anyMatch(c -> c.getStyle().isObfuscated() && !c.getString().isBlank())
                && halb.toFlatList().stream().anyMatch(c -> !c.getStyle().isObfuscated() && !c.getString().isBlank()), "halb verschleiert");
        h.assertTrue(halb.toFlatList().equals(StueckText.seite(lang, 0.5, 3).toFlatList()), "feste Auswahl");
        final var datei = StueckText.akte(StueckText.lies(h.getLevel().getServer()));
        h.assertTrue(datei.get(0).size() >= 3 && !datei.get(1).isEmpty(), "Buchdatei mit zwei Akten im Mod");
        h.assertTrue(datei.get(0).size() + datei.get(1).size() <= StueckText.SEITEN_MAX && datei.stream().allMatch(a -> a.stream().allMatch(s -> s.size() <= 14)),
                "beide Akte in einem Buch, hoechstens 14 Zeilen je Seite: " + datei.get(0).size() + " + " + datei.get(1).size());
        int lesbar = 0;
        int alle = 0;
        final var ganzes = StueckText.binde(StueckText.lies(h.getLevel().getServer()));
        for (final Component seite : ganzes.seiten().subList(ganzes.akt2(), ganzes.seiten().size()))
        {
            for (final Component teil : seite.toFlatList())
            {
                final int n = teil.getString().replaceAll("\\s", "").length();
                alle += n;
                lesbar += teil.getStyle().isObfuscated() ? 0 : n;
            }
        }
        h.assertTrue(alle > 1000 && lesbar < alle * 0.03, "zweiter Akt nahezu unleserlich: " + lesbar + " von " + alle + " Zeichen lesbar");
        h.assertTrue(StueckText.seite(datei.get(0).stream().filter(s -> s.contains("Keine Maske? Keine")).findFirst().orElseThrow(), false)
                .getString().contains("Keine Maske? Keine"), "Dialog der Maske im ersten Akt");
        h.succeed();
    }

    /** Aufschlagen: Entrueckung I. Weiterblaettern in den zweiten Akt: Entrueckung III, ohne Summit kommt der Koenig nicht. */
    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 200)
    public static void stueckLesen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 4, 4, true);
        sobaldGeladen(h, p, 6, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final ItemStack buch = new ItemStack(FremdeItems.STUECK.get());
            s.setItemInHand(InteractionHand.MAIN_HAND, buch);
            h.assertFalse(Stueck.zweiterAkt(s), "ohne Aufschlagen zaehlt der zweite Akt nicht");
            final int akt2 = Stueck.schlageAuf(s, buch);
            final WrittenBookContent inhalt = buch.get(DataComponents.WRITTEN_BOOK_CONTENT);
            h.assertTrue(inhalt != null && akt2 >= 3 && inhalt.pages().size() > akt2 && Entrueckung.stufe(s) == 1,
                    "beide Akte im Buch, Entrueckung I");
            h.assertFalse(Stueck.zweiterAkt(s), "zweiter Akt hier ohne Koenig");
            h.assertTrue(Entrueckung.stufe(s) == 3, "zweiter Akt: Entrueckung III");
            h.assertTrue(Vorhang.bereit(s) != Vorhang.Grund.BEREIT && !Vorhang.laeuft(s.getUUID()), "kein Vorhang");
            h.assertFalse(Stueck.zweiterAkt(s) || Entrueckung.stufe(s) != 3, "eine Meldung je Aufschlagen");
            weg(h, s);
            abbauen(h, p, 4, 4);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Einladung

    /** Horte melden sich. Die Einladung fuehrt zu einem Hort, der Eingeladene findet dort das Stueck, dann verfaellt die Karte. */
    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 200)
    public static void einladung(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.STONE, 4, 4, true);
        sobaldGeladen(h, p, 6, () -> {
            final BlockPos hortPos = p.east(2);
            h.getLevel().setBlockAndUpdate(hortPos, FremdeItems.KNOCHENHORT.get().defaultBlockState());
            final KoenigDaten d = KoenigDaten.get(h.getLevel().getServer());
            h.assertTrue(d.horte(h.getLevel()).contains(hortPos.asLong()), "Hort gemeldet");
            TestHilfe.unbewohnt(h, hortPos);
            h.assertTrue(Einladung.passt(h.getLevel(), hortPos), "Hort in Ring 4 ohne Zivilisation passt, bewohnt " + fantasyserver.fremde.zivil.Zivilisation.grad(h.getLevel(), hortPos));
            h.assertFalse(Einladung.passt(h.getLevel(), h.getLevel().getSharedSpawnPos()), "am Weltspawn (Ring 0) nicht");
            h.assertTrue(Einladung.richtung(0, -10) == 0 && Einladung.richtung(-10, 0) == 6 && Einladung.richtung(10, 10) == 3, "Himmelsrichtung");
            h.assertTrue(Einladung.entfernung(20).equals("nah") && Einladung.entfernung(5000).equals("weit"), "Entfernung");
            final ServerPlayer s = ueberlebender(h, p);
            h.assertTrue(Einladung.vergib(s) && hortPos.equals(d.einladungVon(h.getLevel(), s.getUUID())), "Einladung zum naechsten Hort");
            final ItemStack karte = s.getInventory().items.stream().filter(i -> i.is(FremdeItems.EINLADUNG.get())).findFirst().orElseThrow();
            h.assertTrue(hortPos.equals(Einladung.ziel(karte)), "Karte fuehrt zum Hort");
            h.assertTrue(Einladung.pruefe(karte, h.getLevel(), s) && karte.has(DataComponents.LORE), "Karte zeigt den Weg");
            h.assertTrue(karte.has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE), "nahe schimmert sie");
            final KnochenhortBlockEntity hort = (KnochenhortBlockEntity) h.getLevel().getBlockEntity(hortPos);
            h.assertTrue(Einladung.liefere(h.getLevel(), hortPos, hort, s), "Stueck geliefert");
            h.assertTrue(java.util.stream.IntStream.range(0, hort.getContainerSize()).anyMatch(i -> hort.getItem(i).is(FremdeItems.STUECK.get())),
                    "Stueck liegt im Hort");
            h.assertFalse(Einladung.liefere(h.getLevel(), hortPos, hort, s), "genau einmal");
            h.assertTrue(!Einladung.pruefe(karte, h.getLevel(), s) && karte.isEmpty(), "Karte verfaellt nach dem Fund");
            d.lade(h.getLevel(), hortPos, s.getUUID());
            h.getLevel().removeBlock(hortPos, false);
            h.assertTrue(!d.horte(h.getLevel()).contains(hortPos.asLong()) && d.eingeladen(h.getLevel(), hortPos) == null, "Hort fort, Einladung fort");
            h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(hortPos).inflate(3))
                    .forEach(net.minecraft.world.entity.Entity::discard);
            weg(h, s);
            abbauen(h, p, 4, 4);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Blasse Maske und Gelbes Zeichen

    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 300)
    public static void maskeUndZeichen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 100, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 7, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(FremdeItems.BLASSE_MASKE.get()));
            h.assertTrue(Entrueckung.grenze(s) == 0 && Entrueckung.steigere(s, 3, 200) == 0, "Blasse Maske: immun");
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(FremdeItems.GELBES_ZEICHEN.get()));
            final Stueckwerk aberration = starr(h, FremdeEntities.STUECKWERK.get(), p.east(3));
            final Zombie zombie = starr(h, EntityType.ZOMBIE, p.west(3));
            h.assertTrue(Koenig.zeichen(s) && Koenig.verschont(aberration, s), "Aberration verschont den Traeger");
            h.assertFalse(Koenig.verschont(zombie, s), "andere Wesen nicht");
            aberration.setTarget(s);
            h.assertTrue(aberration.getTarget() == null, "Zielwahl abgewiesen");
            aberration.setLastHurtByMob(s);
            h.assertFalse(Koenig.verschont(aberration, s), "wer angreift, wird angegriffen");
            h.startSequence().thenWaitUntil(() -> h.assertTrue(Entrueckung.stufe(s) >= 1, "Preis: Entrueckung I"))
                    .thenExecute(() -> {
                        aberration.discard();
                        zombie.discard();
                        weg(h, s);
                        abbauen(h, p, 5, 4);
                        h.succeed();
                    });
        });
    }

    // ---------------------------------------------------------------- Der Koenig

    /** Hof, Zeichen, Szenenwechsel, Maskenspiel, Sonnen, Schatten und Sieg. */
    @GameTest(batch = BATCH_KOENIG, template = TEMPLATE, timeoutTicks = 400)
    public static void koenigSzenen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 8, 5, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(5));
            s.getInventory().add(new ItemStack(FremdeItems.STUECK.get()));
            final KoenigInGelb k = starr(h, FremdeEntities.KOENIG_IN_GELB.get(), p.east(2));
            k.auftritt(s, 1f);
            h.assertTrue(k.szene() == 1 && k.fuerstenProfil() && k.entrueckung() == 2, "Szene I, Fuersten-Profil");
            h.assertTrue(k.rufeHof(h.getLevel(), 3) == 3 && k.hof().size() == 3 && k.hof().stream().allMatch(FahlerGast::hof), "drei Gaeste am Hof");
            h.assertTrue(k.zeichenTrifft(s), "Zeichen trifft bei Sicht");
            for (int y = 0; y < 4; y++)
            {
                h.getLevel().setBlockAndUpdate(p.offset(-2, y, 0), Blocks.STONE.defaultBlockState());
                h.getLevel().setBlockAndUpdate(p.offset(-2, y, 1), Blocks.STONE.defaultBlockState());
                h.getLevel().setBlockAndUpdate(p.offset(-2, y, -1), Blocks.STONE.defaultBlockState());
            }
            h.assertFalse(k.zeichenTrifft(s), "hinter dem Block sicher");
            h.assertTrue(KoenigInGelb.sonnenLage(0)[0] == -KoenigInGelb.SONNEN_WEITE, "Sonnen beginnen am Rand");
            final double[] mitte = KoenigInGelb.sonnenLage(KoenigInGelb.SONNEN_WARNUNG + KoenigInGelb.SONNEN_DAUER / 2);
            h.assertTrue(Math.abs(mitte[0]) < 0.01 && Math.abs(mitte[1]) < 0.01, "Sonnen kreuzen sich in der Mitte");
            h.assertTrue(KoenigInGelb.sonnenLage(KoenigInGelb.SONNEN_WARNUNG + KoenigInGelb.SONNEN_DAUER + 1) == null, "und gehen unter");
            k.setHealth(k.getMaxHealth() * 0.5f);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(k.szene() == 2, "Szene II ab zwei Dritteln"))
                    .thenExecute(() -> {
                        h.assertTrue(k.verbergen(h.getLevel()) && k.verborgen(), "verbirgt sich im Hof");
                        final float leben = k.getHealth();
                        h.assertFalse(k.hurt(h.getLevel().damageSources().playerAttack(s), 10), "verborgen nicht zu treffen");
                        final FahlerGast traeger = k.hof().stream().filter(k::istTraeger).findFirst().orElseThrow();
                        final FahlerGast falscher = k.hof().stream().filter(g -> !k.istTraeger(g)).findFirst().orElseThrow();
                        final float gast = falscher.getHealth();
                        falscher.hurt(h.getLevel().damageSources().playerAttack(s), 5);
                        h.assertTrue(falscher.getHealth() < gast && k.getHealth() == leben, "falscher Gast: nur er nimmt Schaden");
                        traeger.hurt(h.getLevel().damageSources().playerAttack(s), 10);
                        h.assertTrue(k.getHealth() < leben && !k.verborgen(), "richtiger Gast: der Koenig zeigt sich und nimmt Schaden");
                        k.szeneWechsel(h.getLevel(), 3);
                        h.assertTrue(Entrueckung.stufe(s) == 3, "Karkosa: Entrueckung III");
                        k.wirfSchatten(s.position());
                        h.assertTrue(k.imSchatten(s.position()) && !k.imSchatten(s.position().add(8, 0, 0)), "Schatten");
                        final float vorher = k.getHealth();
                        k.invulnerableTime = 0;
                        k.hurt(h.getLevel().damageSources().playerAttack(s), 1_000_000);
                        h.assertTrue(vorher - k.getHealth() <= k.getMaxHealth() * KoenigInGelb.TREFFER + 0.1, "kein Schlag nimmt ihm mehr als einen Bruchteil");
                        k.setHealth(0);
                        h.assertFalse(k.geht(), "ohne Treffer faellt er nicht");
                        k.regeln().treffer(() -> {
                            k.setHealth(0);
                            return true;
                        });
                        h.assertTrue(k.isAlive() && k.geht() && !k.isRemoved(), "er stirbt nicht, er geht");
                        h.assertFalse(k.hurt(h.getLevel().damageSources().playerAttack(s), 50), "auf dem Weg hinaus ist er nicht zu treffen");
                        for (int i = 0; i < KoenigInGelb.ABGANG_DAUER; i++)
                        {
                            k.aiStep();
                        }
                        h.assertTrue(k.isRemoved(), "fort");
                        final var gaben = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(p).inflate(9));
                        final boolean maske = gaben.stream().anyMatch(g -> g.getItem().is(FremdeItems.BLASSE_MASKE.get())) || s.getInventory().contains(new ItemStack(FremdeItems.BLASSE_MASKE.get()));
                        gaben.forEach(net.minecraft.world.entity.Entity::discard);
                        h.assertTrue(maske, "laesst die Blasse Maske da");
                        final KoenigDaten d = KoenigDaten.get(h.getLevel().getServer());
                        h.assertTrue(k.hof().isEmpty(), "Hof geht mit ihm");
                        final long jetzt = fantasyserver.fremde.welt.FremdeDaten.get(h.getLevel().getServer()).aktiveTicks();
                        h.assertTrue(d.stueckRuht(s.getUUID(), jetzt) && Koenig.ruht(s), "Stueck ruht fuer den Sieger");
                        h.assertFalse(d.stueckRuht(java.util.UUID.randomUUID(), jetzt), "fuer andere nicht");
                        h.assertFalse(s.getInventory().contains(new ItemStack(FremdeItems.STUECK.get())), "Stueck zerfallen");
                        d.setzeStueckRuhe(s.getUUID(), 0, jetzt);
                        final KoenigInGelb zwei = starr(h, FremdeEntities.KOENIG_IN_GELB.get(), p.east(4));
                        zwei.setHealth(zwei.getMaxHealth() * 0.5f);
                        zwei.zuklappen(h.getLevel());
                        h.assertTrue(Math.abs(d.koenigRest() - 0.5f) < 0.01 && zwei.isRemoved(), "klappt zu, ohne zu heilen");
                        d.setzeKoenigRest(1f);
                        weg(h, s);
                        abbauen(h, p, 8, 5);
                        h.succeed();
                    });
        });
    }
}
