package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.drache.Drachenherz;
import fantasyserver.fremde.drache.Drachenhort;
import fantasyserver.fremde.drache.DrachenhortBlockEntity;
import fantasyserver.fremde.drache.Drachenstufe;
import fantasyserver.fremde.drache.HortDaten;
import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.entity.Erddrache;
import fantasyserver.fremde.entity.Feuerdrache;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.ohneKrit;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;

/**
 * Welle 8a: Stufen und Elemente der echten Drachen, Feuerdrache und Erddrache (docs/fremde/13-echte-drachen.md).
 * Gegner ist hier ein Schwein: Es ist sofort verwundbar und hat keinen Einfluss auf Nachbartests.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle8aTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "welle8a";
    private static final int R = 10;
    private static final int HOCH = 8;
    private static final long REGION = 8_880_888L;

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
        ohneKrit(d);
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

    private static float verlust(final LivingEntity e, final Runnable was)
    {
        e.invulnerableTime = 0;
        final float vorher = e.getHealth();
        was.run();
        return vorher - e.getHealth();
    }

    @GameTest(template = TEMPLATE, batch = "welle8a_stufen", timeoutTicks = 300)
    public static void stufenSetzenWerte(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final ServerLevel l = h.getLevel();
            for (final EntityType<? extends EchterDrache> typ : List.of(FremdeEntities.FEUERDRACHE.get(), FremdeEntities.ERDDRACHE.get(),
                    FremdeEntities.WASSERDRACHE.get(), FremdeEntities.LUFTDRACHE.get(), FremdeEntities.LICHTDRACHE.get(), FremdeEntities.SCHATTENDRACHE.get()))
            {
                for (final Drachenstufe s : Drachenstufe.values())
                {
                    final EchterDrache d = drache(h, typ, p, s);
                    h.assertTrue(d.getAttributeBaseValue(Attributes.MAX_HEALTH) == s.leben && d.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) == s.schaden
                            && d.getAttributeBaseValue(Attributes.SCALE) == s.groesse, typ + " Werte " + s);
                    d.setHealth(d.getMaxHealth() / 2);
                    final CompoundTag tag = d.saveWithoutId(new CompoundTag());
                    final EchterDrache neu = typ.create(l);
                    neu.load(tag);
                    h.assertTrue(neu.stufe() == s && Math.abs(neu.getHealth() - d.getHealth()) < 0.5f, typ + " merkt sich Stufe und Leben: " + s);
                    final ResourceKey<LootTable> beute = d.getLootTable();
                    h.assertTrue(l.getServer().reloadableRegistries().getLootTable(beute) != LootTable.EMPTY, "Beute fehlt: " + beute.location());
                    d.discard();
                }
                final EchterDrache wild = typ.create(l);
                wild.finalizeSpawn(l, l.getCurrentDifficultyAt(p), MobSpawnType.EVENT, null);
                h.assertTrue(wild.stufe() == Drachenstufe.JUNG, "von selbst erscheinen nur junge");
            }
            fertig(h, p);
        });
    }

    /** Jeder Hort hat Beute seines Elements, und ein Drachenherz weiss, von wem es stammt. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void beuteNachElementUndStufe(final GameTestHelper h)
    {
        final ServerLevel l = h.getLevel();
        for (final Drachenelement e : Drachenelement.values())
        {
            for (final Drachenstufe s : Drachenstufe.values())
            {
                // Erstgeborene haben keinen Hort
                if (s != Drachenstufe.JUNG && s != Drachenstufe.ERSTGEBOREN)
                {
                    final var ort = DrachenhortBlockEntity.beute(e, s);
                    h.assertTrue(l.getServer().reloadableRegistries().getLootTable(ort) != LootTable.EMPTY, "Hortbeute fehlt: " + ort.location());
                }
                final EchterDrache d = Drachenhort.typ(e).create(l);
                h.assertTrue(d.element() == e, "Element des Drachen " + e);
                d.setzeStufe(s);
                final LootParams params = new LootParams.Builder(l).withParameter(LootContextParams.THIS_ENTITY, d).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                        .withParameter(LootContextParams.DAMAGE_SOURCE, l.damageSources().generic()).create(LootContextParamSets.ENTITY);
                final List<ItemStack> herzen = l.getServer().reloadableRegistries().getLootTable(d.getLootTable()).getRandomItems(params).stream()
                        .filter(i -> i.is(FremdeItems.DRACHENHERZ.get())).toList();
                if (s == Drachenstufe.JUNG)
                {
                    h.assertTrue(herzen.isEmpty(), "junge haben kein Drachenherz");
                }
                else
                {
                    h.assertTrue(!herzen.isEmpty() && new Drachenherz.Herkunft(e, s).equals(herzen.getFirst().get(Drachenherz.HERKUNFT)), "Drachenherz kennt " + e + " " + s);
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void hortWahl(final GameTestHelper h)
    {
        h.assertTrue(Drachenhort.waehleElement(true, false, -40, 0) == Drachenelement.FEUER, "Badlands immer Feuer");
        h.assertTrue(Drachenhort.waehleElement(false, false, -20, 0.7) == Drachenelement.ERDE && Drachenhort.waehleElement(false, false, 40, 0.7) == Drachenelement.FEUER, "tief meist Erde");
        h.assertTrue(Drachenhort.waehleStufe(false, 0.05) == Drachenstufe.URALT && Drachenhort.waehleStufe(true, 0.05) == Drachenstufe.ALT, "kein zweiter Uralter in der Naehe");
        h.assertTrue(Drachenhort.waehleStufe(false, 0.2) == Drachenstufe.ALT && Drachenhort.waehleStufe(false, 0.9) == Drachenstufe.ERWACHSEN, "alt und erwachsen");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "welle8a_hort", timeoutTicks = 400)
    public static void hortDesErddrachen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, 15, 11, true);
        sobaldGeladen(h, p, 17, () -> {
            final ServerLevel l = h.getLevel();
            final EchterDrache d = Drachenhort.errichte(l, p, REGION, Drachenelement.ERDE, Drachenstufe.ALT);
            h.assertTrue(d instanceof Erddrache && d.stufe() == Drachenstufe.ALT && d.schlaeft(), "alter Erddrache schlaeft am Hort");
            final HortDaten daten = HortDaten.get(l);
            final HortDaten geladen = HortDaten.laden(daten.save(new CompoundTag(), l.registryAccess()), l.registryAccess());
            final HortDaten.Hort hort = geladen.hort(p);
            h.assertTrue(hort.element() == Drachenelement.ERDE && hort.stufe() == Drachenstufe.ALT, "Hort merkt sich Element und Stufe");
            h.assertTrue(geladen.wohnt(Drachenstufe.ALT, p, 64) && !geladen.wohnt(Drachenstufe.URALT, p, 64), "wer wohnt hier");
            daten.entferne(p);
            daten.setzeRuhe(REGION, 0);
            abbauen(h, p, 15, 11);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8a_feuer", timeoutTicks = 300)
    public static void feuerdracheNassUndGlut(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final ServerLevel l = h.getLevel();
            final Feuerdrache d = drache(h, FremdeEntities.FEUERDRACHE.get(), p.west(4), Drachenstufe.ALT);
            final Pig s = schwein(h, p.east(4));
            h.assertTrue(d.odemBereit(), "trocken speit er");
            h.assertTrue(d.verbrennen(l, List.of(s)) == 0, "beim ersten Blick noch nicht");
            h.assertTrue(verlust(s, () -> d.verbrennen(l, List.of(s))) > 0, "wer steht, verbrennt sich");
            s.setPos(s.getX(), s.getY(), s.getZ() + 3);
            h.assertTrue(verlust(s, () -> d.verbrennen(l, List.of(s))) == 0, "wer laeuft, nicht");
            l.setBlock(d.blockPosition(), Blocks.WATER.defaultBlockState(), 2);
            h.startSequence().thenWaitUntil(() -> h.assertFalse(d.odemBereit(), "nass speit er nicht")).thenExecute(() -> fertig(h, p));
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8a_erde", timeoutTicks = 300)
    public static void erddracheSplitterBebenPanzer(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final ServerLevel l = h.getLevel();
            final Erddrache d = drache(h, FremdeEntities.ERDDRACHE.get(), p.west(4), Drachenstufe.ERWACHSEN);
            final Pig s = schwein(h, p.east(1));
            d.setYRot(-90);
            d.setYHeadRot(-90);
            s.getAttribute(Attributes.ARMOR).setBaseValue(20);
            h.assertTrue(verlust(s, () -> d.speien(l, true)) > 0 && s.hasEffect(FremdeEffekte.BRUECHIG), "Splitter treffen");
            h.assertTrue(Math.abs(s.getAttributeValue(Attributes.ARMOR) - 15) < 0.01, "ein Viertel weniger Ruestung: " + s.getAttributeValue(Attributes.ARMOR));
            h.assertTrue(verlust(s, () -> d.beben(l, List.of(s))) > 0, "am Boden trifft das Beben");
            s.setOnGround(false);
            h.assertTrue(verlust(s, () -> d.beben(l, List.of(s))) == 0, "im Sprung nicht");
            final Pig oben = schwein(h, p.offset(-4, 5, 0));
            final float seitlich = verlust(d, () -> d.hurt(l.damageSources().mobAttack(s), 20));
            final float hinab = verlust(d, () -> d.hurt(l.damageSources().mobAttack(oben), 20));
            h.assertTrue(seitlich > 0 && hinab > seitlich * 1.5f, "von oben ohne Panzer: " + seitlich + " / " + hinab);
            fertig(h, p);
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8a_ruf", timeoutTicks = 300)
    public static void rufDesUralten(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final ServerLevel l = h.getLevel();
            final Feuerdrache d = drache(h, FremdeEntities.FEUERDRACHE.get(), p.west(5), Drachenstufe.URALT);
            final Pig frei = schwein(h, p.offset(3, 0, -5));
            final Pig gedeckt = schwein(h, p.offset(7, 0, 5));
            for (final BlockPos q : BlockPos.betweenClosed(p.offset(5, 0, 2), p.offset(5, HOCH - 1, 9)))
            {
                l.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
            }
            for (final BlockPos q : BlockPos.betweenClosed(p.offset(5, 0, 2), p.offset(9, HOCH - 1, 2)))
            {
                l.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
            }
            final float weh = verlust(frei, () -> d.druckwelle(l));
            h.assertTrue(weh > 0 && gedeckt.getHealth() == gedeckt.getMaxHealth(), "Deckung hilft: " + weh + ", gedeckt " + gedeckt.getHealth());
            final EchterDrache jung = d.rufeJungen(l, frei);
            h.assertTrue(jung instanceof Feuerdrache && jung.stufe() == Drachenstufe.JUNG && jung.getTarget() == frei, "ein junger kommt zu Hilfe");
            fertig(h, p);
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8a_jung", timeoutTicks = 300)
    public static void jungerFlieht(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final Pig s = schwein(h, p.east(3));
            final Erddrache jung = drache(h, FremdeEntities.ERDDRACHE.get(), p.west(4), Drachenstufe.JUNG);
            jung.setTarget(s);
            h.assertFalse(jung.flieht(), "gesund kaempft er");
            jung.setHealth(jung.getMaxHealth() * 0.2f);
            h.assertTrue(jung.flieht(), "schwer verletzt flieht er");
            jung.setzeStufe(Drachenstufe.ERWACHSEN);
            h.assertFalse(jung.flieht(), "erwachsene fliehen nie");
            fertig(h, p);
        });
    }
}
