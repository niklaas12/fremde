package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.ausruestung.Ruestung;
import fantasyserver.fremde.ausruestung.Satz;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.drache.DrachenaltarBlock;
import fantasyserver.fremde.drache.DrachenaltarBlockEntity;
import fantasyserver.fremde.drache.DrachenaltarBlockEntity.Grund;
import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.drache.Drachenherz;
import fantasyserver.fremde.drache.Drachenhort;
import fantasyserver.fremde.drache.Drachenstufe;
import fantasyserver.fremde.drache.EigeneDrachen;
import fantasyserver.fremde.drache.Erstgeborene;
import fantasyserver.fremde.drache.UrDaten;
import fantasyserver.fremde.drache.Urkampf;
import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Jungdrache;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.unbewohnt;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 8g: Drachenaltar, Kampf der Erstgeborenen, Urschuppe (docs/fremde/13-echte-drachen.md, Abschnitt 19). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle8gTests
{
    private static final String TEMPLATE = "leer";
    /** Ein Erstgeborener braucht Platz. */
    private static final int WEIT = 17;
    private static final int HOCH = 11;

    private static DrachenaltarBlockEntity altar(final GameTestHelper h, final BlockPos p)
    {
        h.getLevel().setBlockAndUpdate(p, Erstgeborene.DRACHENALTAR.get().defaultBlockState());
        return (DrachenaltarBlockEntity) h.getLevel().getBlockEntity(p);
    }

    private static EchterDrache erstgeborener(final GameTestHelper h, final BlockPos p, final Drachenelement element)
    {
        final EchterDrache d = starr(h, Drachenhort.typ(element), p);
        d.setzeStufe(Drachenstufe.ERSTGEBOREN);
        d.setHealth(d.getMaxHealth());
        return d;
    }

    private static List<ItemEntity> gegenstaende(final GameTestHelper h, final BlockPos p)
    {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(WEIT, HOCH, WEIT));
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

    @GameTest(template = TEMPLATE, batch = "welle8g_altar", timeoutTicks = 200)
    public static void altarNimmtNurPassendes(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, 4, 5, true);
        sobaldGeladen(h, p, 6, () -> {
            final ServerLevel l = h.getLevel();
            final DrachenaltarBlockEntity a = altar(h, p);
            final ItemStack blut = new ItemStack(FremdeItems.DRACHENBLUT.get());
            h.assertTrue("altar.fremde.stufe".equals(a.lege(new ItemStack(FremdeItems.DRACHENHERZ.get()))), "Herz ohne Herkunft");
            h.assertTrue("altar.fremde.stufe".equals(a.lege(DrachenaltarBlockEntity.herz(Drachenelement.FEUER, Drachenstufe.ERWACHSEN))), "zu jung");
            h.assertTrue(a.lege(DrachenaltarBlockEntity.herz(Drachenelement.FEUER, Drachenstufe.ALT)) == null, "Herz eines Alten");
            h.assertTrue("altar.fremde.doppelt".equals(a.lege(DrachenaltarBlockEntity.herz(Drachenelement.FEUER, Drachenstufe.ALT))), "doppelt");
            h.assertTrue("altar.fremde.element".equals(a.lege(DrachenaltarBlockEntity.herz(Drachenelement.ERDE, Drachenstufe.URALT))), "anderes Element");
            h.assertTrue(a.lege(DrachenaltarBlockEntity.herz(Drachenelement.FEUER, Drachenstufe.HEILIG)) == null, "Herz eines Heiligen");
            for (int i = 0; i < DrachenaltarBlockEntity.BLUT; i++)
            {
                h.assertTrue(a.lege(blut) == null, "Blut " + i);
            }
            h.assertTrue("altar.fremde.blut".equals(a.lege(blut)) && !a.vollstaendig(), "genug Blut, aber ein Herz fehlt");
            h.assertTrue(a.lege(DrachenaltarBlockEntity.herz(Drachenelement.FEUER, Drachenstufe.URALT)) == null && a.vollstaendig(), "vollstaendig");

            final BlockEntity kopie = BlockEntity.loadStatic(p, l.getBlockState(p), a.saveWithFullMetadata(l.registryAccess()), l.registryAccess());
            h.assertTrue(kopie instanceof DrachenaltarBlockEntity k && k.vollstaendig() && k.element() == Drachenelement.FEUER, "gespeichert");
            final List<ItemStack> raus = a.nimmAlles();
            h.assertTrue(raus.size() == 4 && raus.getLast().getCount() == DrachenaltarBlockEntity.BLUT && a.element() == null && a.blut() == 0, "alles zurueck: " + raus);
            ende(h, p, 4);
        });
    }

    /** Vom Ruf bis zum Sieg, wie im Spiel. */
    @GameTest(template = TEMPLATE, batch = "welle8g_ruf", timeoutTicks = 600)
    public static void ritualKampfUndSieg(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, WEIT, HOCH, false);
        sobaldGeladen(h, p, WEIT + 2, () -> {
            unbewohnt(h, p);
            final ServerLevel l = h.getLevel();
            final Drachenelement e = Drachenelement.FEUER;
            final ServerPlayer s = ueberlebender(h, p.offset(-14, 0, 0));
            final DrachenaltarBlockEntity a = altar(h, p);
            a.fuelle(e);
            l.setBlockAndUpdate(p.above(6), Blocks.STONE.defaultBlockState());
            h.startSequence().thenWaitUntil(() -> h.assertTrue(DrachenaltarBlockEntity.pruefe(l, p, e) == Grund.HIMMEL, "unter einem Dach: " + DrachenaltarBlockEntity.pruefe(l, p, e)))
                    .thenExecute(() -> l.setBlockAndUpdate(p.above(6), Blocks.AIR.defaultBlockState()))
                    .thenWaitUntil(() -> h.assertTrue(DrachenaltarBlockEntity.pruefe(l, p, e) == Grund.JA, "hier geht es: " + DrachenaltarBlockEntity.pruefe(l, p, e)))
                    .thenExecute(() -> {
                        a.beginne();
                        h.assertTrue(a.aktiv() && "altar.fremde.aktiv".equals(a.lege(new ItemStack(FremdeItems.DRACHENBLUT.get()))), "gebunden");
                    })
                    .thenWaitUntil(() -> h.assertTrue(UrDaten.get(l).lebt(l, e), "er erscheint"))
                    .thenExecute(() -> {
                        final EchterDrache d = l.getEntitiesOfClass(EchterDrache.class, new AABB(p).inflate(WEIT + 4)).getFirst();
                        d.setNoAi(true);
                        h.assertTrue(d.erstgeboren() && d.getAttributeBaseValue(Attributes.MAX_HEALTH) == 2230 && d.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) == 35,
                                "Werte: " + d.getAttributeBaseValue(Attributes.MAX_HEALTH) + ", " + d.getAttributeBaseValue(Attributes.ATTACK_DAMAGE));
                        h.assertTrue(DrachenaltarBlockEntity.pruefe(l, p, e) == Grund.LEBT && DrachenaltarBlockEntity.pruefe(l, p, Drachenelement.LUFT) != Grund.LEBT, "je Element einer");
                        final UrDaten daten = UrDaten.laden(UrDaten.get(l).save(new CompoundTag(), l.registryAccess()), l.registryAccess());
                        h.assertTrue(daten.istEr(e, d.getUUID()), "gespeichert");

                        d.invulnerableTime = 0;
                        final float vorher = d.getHealth();
                        d.hurt(l.damageSources().playerAttack(s), 5000);
                        final float schaden = vorher - d.getHealth();
                        h.assertTrue(schaden > 1 && schaden <= d.getMaxHealth() * Urkampf.TREFFER + 0.1f, "hoechstens zwei Hundertstel: " + schaden + " von " + d.getMaxHealth());

                        d.kill();
                        h.assertTrue(d.isDeadOrDying() && !UrDaten.get(l).lebt(l, e), "gefallen");
                        h.assertTrue(!a.aktiv() && a.element() == null && a.blut() == 0 && !l.getBlockState(p).getValue(DrachenaltarBlock.AKTIV), "alles verbraucht");
                        h.assertTrue(Bestiarium.wissen(s).erstgeborene().equals(Set.of(e)), "im Bestiarium: " + Bestiarium.wissen(s).erstgeborene());
                        ende(h, p, WEIT, s);
                    });
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8g_verlassen", timeoutTicks = 300)
    public static void ohneGegnerVerschwindetEr(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, WEIT, HOCH, true);
        sobaldGeladen(h, p, WEIT + 2, () -> {
            final ServerLevel l = h.getLevel();
            final DrachenaltarBlockEntity a = altar(h, p);
            a.fuelle(Drachenelement.ERDE);
            final EchterDrache d = a.erscheine(l);
            h.assertTrue(d != null && UrDaten.get(l).lebt(l, Drachenelement.ERDE), "er ist da");
            d.setNoAi(true);
            d.tickCount = 20;
            for (int i = 20; i < Urkampf.VERLASSEN; i += 20)
            {
                h.assertTrue(d.urkampf().tick(l) && !d.isRemoved(), "noch wartet er: " + i);
            }
            h.assertTrue(d.urkampf().gegner(l).isEmpty(), "Spieler eines anderen Tests in der Naehe: " + d.urkampf().gegner(l));
            h.assertTrue(!d.urkampf().tick(l) && d.isRemoved() && !UrDaten.get(l).lebt(l, Drachenelement.ERDE), "dann ist er fort");
            h.assertTrue(a.herzen().get(0).isEmpty() && a.herzen().get(1).isEmpty() && a.blut() == 1, "zwei Herzen und das meiste Blut sind verloren");
            h.assertTrue(new Drachenherz.Herkunft(Drachenelement.ERDE, Drachenstufe.HEILIG).equals(a.herzen().get(2).get(Drachenherz.HERKUNFT)), "das Herz des Heiligen bleibt");
            h.assertTrue(gegenstaende(h, p).isEmpty(), "keine Beute");
            ende(h, p, WEIT);
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8g_geschwister", timeoutTicks = 300)
    public static void geschwisterKommenOhneBeute(final GameTestHelper h)
    {
        final float[][] phasen = {{1, 1}, {0.81f, 1}, {0.8f, 2}, {0.6f, 3}, {0.4f, 4}, {0.2f, 5}, {0.01f, 5}};
        for (final float[] f : phasen)
        {
            h.assertTrue(Urkampf.phaseFuer(f[0]) == (int) f[1], "Phase bei " + f[0]);
        }
        final BlockPos p = plattform(h, 12, Blocks.STONE, WEIT, HOCH, true);
        sobaldGeladen(h, p, WEIT + 2, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.offset(-14, 0, 0));
            final EchterDrache d = erstgeborener(h, p, Drachenelement.WASSER);
            final Set<Drachenelement> elemente = new HashSet<>();
            for (int i = 0; i < Urkampf.GESCHWISTER; i++)
            {
                final EchterDrache g = d.urkampf().rufeGeschwister(l, s);
                h.assertTrue(g != null && g.stufe() == Drachenstufe.ERWACHSEN && EchterDrache.istGefolge(g) && d.gefolge().contains(g), "Geschwister " + i);
                g.setNoAi(true);
                elemente.add(g.element());
            }
            h.assertTrue(elemente.size() == Urkampf.GESCHWISTER && !elemente.contains(Drachenelement.WASSER), "andere Elemente: " + elemente);
            final CompoundTag tag = new CompoundTag();
            d.urkampf().speichern(tag);
            h.assertTrue(tag.getIntArray("Geschwister").length == Urkampf.GESCHWISTER, "gespeichert");
            d.gefolge().forEach(g -> g.kill());
            h.startSequence().thenIdle(25).thenExecute(() -> {
                h.assertTrue(gegenstaende(h, p).isEmpty(), "sie hinterlassen nichts: " + gegenstaende(h, p));
                ende(h, p, WEIT, s);
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8g_atem", timeoutTicks = 400)
    public static void letzterAtemToetetOhneDeckung(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, WEIT, HOCH, true);
        sobaldGeladen(h, p, WEIT + 2, () -> {
            unbewohnt(h, p);
            final ServerLevel l = h.getLevel();
            final EchterDrache d = erstgeborener(h, p, Drachenelement.LUFT);
            final ServerPlayer frei = ueberlebender(h, p.offset(12, 0, 0));
            final ServerPlayer gedeckt = ueberlebender(h, p.offset(-12, 0, 0));
            for (int dz = -2; dz <= 2; dz++)
            {
                for (int dy = 0; dy < 5; dy++)
                {
                    l.setBlockAndUpdate(p.offset(-10, dy, dz), Blocks.COBBLESTONE.defaultBlockState());
                }
            }
            final Wolf hund = starr(h, EntityType.WOLF, p.offset(0, 0, 12));
            hund.tame(gedeckt);
            hund.setHealth(hund.getMaxHealth());
            // Neue Spieler sind 60 Ticks lang unverwundbar
            h.startSequence().thenIdle(70).thenExecute(() -> {
                frei.setHealth(frei.getMaxHealth());
                d.urkampf().atemBeginnt(l);
                d.tickCount = 1;
                for (int i = 1; i < Urkampf.ATEM_LADEN; i++)
                {
                    h.assertTrue(!d.urkampf().tick(l) && d.urkampf().laedt() && frei.isAlive(), "er holt aus: " + i);
                }
                d.urkampf().tick(l);
                h.assertTrue(!d.urkampf().laedt() && frei.isDeadOrDying(), "wer frei steht, stirbt: " + frei.getHealth());
                h.assertTrue(gedeckt.isAlive() && gedeckt.getHealth() == gedeckt.getMaxHealth(), "hinter der Mauer nicht: " + gedeckt.getHealth());
                h.assertTrue(hund.isAlive() && Math.abs(hund.getHealth() - hund.getMaxHealth() / 2) < 0.6f, "Zahme verlieren die Haelfte: " + hund.getHealth() + " von " + hund.getMaxHealth());
                ende(h, p, WEIT, frei, gedeckt);
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8g_beute", timeoutTicks = 100)
    public static void beuteUndRuestung(final GameTestHelper h)
    {
        final ServerLevel l = h.getLevel();
        for (final Drachenelement e : Drachenelement.values())
        {
            final EchterDrache d = Drachenhort.typ(e).create(l);
            d.setzeStufe(Drachenstufe.ERSTGEBOREN);
            final LootParams params = new LootParams.Builder(l).withParameter(LootContextParams.THIS_ENTITY, d).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                    .withParameter(LootContextParams.DAMAGE_SOURCE, l.damageSources().generic()).create(LootContextParamSets.ENTITY);
            final List<ItemStack> beute = l.getServer().reloadableRegistries().getLootTable(d.getLootTable()).getRandomItems(params);
            final int schuppen = beute.stream().filter(i -> i.is(Erstgeborene.URSCHUPPE.get()) && i.get(Erstgeborene.ELEMENT) == e).mapToInt(ItemStack::getCount).sum();
            h.assertTrue(schuppen >= 4 && schuppen <= 6, "genug fuer eine Ruestung: " + schuppen + " bei " + e);
            h.assertTrue(beute.stream().anyMatch(i -> i.is(Erstgeborene.TROPHAEEN.get(e).get().asItem())), "Trophaee " + e);
        }

        final Satz[] saetze = {Satz.DRACHEN, Satz.ERDDRACHEN, Satz.WASSERDRACHEN, Satz.LUFTDRACHEN, Satz.LICHTDRACHEN, Satz.SCHATTENDRACHEN};
        final Drachenelement[] elemente = {Drachenelement.FEUER, Drachenelement.ERDE, Drachenelement.WASSER, Drachenelement.LUFT, Drachenelement.LICHT, Drachenelement.DUNKELHEIT};
        for (int i = 0; i < saetze.length; i++)
        {
            for (final ArmorItem.Type t : List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS))
            {
                final ItemStack grund = new ItemStack(Ausruestung.RUESTUNGEN.get(saetze[i]).get(t).get());
                grund.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Probe"));
                final ItemStack e = schmiede(l, grund, elemente[i]);
                h.assertTrue(e.is(grund.getItem()) && Ruestung.ur(e) && !e.isDamageableItem() && e.has(DataComponents.CUSTOM_NAME), "Schmieden: " + e + " aus " + grund);
                h.assertTrue(wert(e, t, Attributes.ARMOR_TOUGHNESS) == wert(grund, t, Attributes.ARMOR_TOUGHNESS) + Ruestung.UR_HAERTE
                        && wert(e, t, Attributes.MAX_HEALTH) == wert(grund, t, Attributes.MAX_HEALTH) + Ruestung.UR_LEBEN, "Werte von " + e);
                h.assertTrue(schmiede(l, grund, elemente[(i + 1) % elemente.length]).isEmpty(), "falsches Element: " + grund);
            }
        }
        h.succeed();
    }

    private static ItemStack schmiede(final ServerLevel l, final ItemStack grund, final Drachenelement e)
    {
        final SmithingRecipeInput eingabe = new SmithingRecipeInput(new ItemStack(FremdeItems.DRACHENBLUT.get()), grund, Erstgeborene.urschuppe(e));
        return l.getRecipeManager().getRecipeFor(RecipeType.SMITHING, eingabe, l).map(r -> r.value().assemble(eingabe, l.registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static double wert(final ItemStack stack, final ArmorItem.Type t, final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> was)
    {
        final double[] summe = {0};
        stack.forEachModifier(t.getSlot(), (a, m) -> summe[0] += a.is(was) ? m.amount() : 0);
        return summe[0];
    }

    @GameTest(template = TEMPLATE, batch = "welle8g_kleid", timeoutTicks = 200)
    public static void eigenerDracheTraegtDieUrschuppe(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, 9, HOCH, true);
        sobaldGeladen(h, p, 11, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.north(5));
            final Jungdrache d = starr(h, FremdeEntities.JUNGDRACHE.get(), p);
            d.praege(Drachenelement.LICHT, true);
            d.setzeStufe(Drachenstufe.JUNG, false);
            d.zaehmversuch(s, true);
            h.assertTrue(gib(d, s, Drachenelement.LICHT).getCount() == 1 && !d.urkleid(), "zu jung");
            d.setzeStufe(Drachenstufe.ERWACHSEN, false);
            final double leben = d.getMaxHealth();
            h.assertTrue(gib(d, s, Drachenelement.FEUER).getCount() == 1 && !d.urkleid(), "falsches Element");
            h.assertTrue(gib(d, s, Drachenelement.LICHT).isEmpty() && d.urkleid() && d.getMaxHealth() == leben, "die erste wird verbraucht, die Werte bleiben");
            final Jungdrache kopie = FremdeEntities.JUNGDRACHE.get().create(l);
            kopie.load(d.saveWithoutId(new CompoundTag()));
            h.assertTrue(kopie.urkleid(), "gespeichert");
            h.assertTrue(gib(d, s, Drachenelement.LICHT).getCount() == 1 && !d.urkleid(), "jede weitere schaltet nur um");
            EigeneDrachen.get(l.getServer()).vergiss(s.getUUID());
            ende(h, p, 9, s);
        });
    }

    private static ItemStack gib(final Jungdrache d, final ServerPlayer s, final Drachenelement e)
    {
        s.setItemInHand(InteractionHand.MAIN_HAND, Erstgeborene.urschuppe(e));
        d.mobInteract(s, InteractionHand.MAIN_HAND);
        return s.getMainHandItem();
    }
}
