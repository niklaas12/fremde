package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.kompat.Getraenk;
import fantasyserver.fremde.kompat.Riesentoeter;
import fantasyserver.fremde.kompat.Zauberschutz;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Anbindungen mit den echten Mods: {@code werkzeuge/test.sh kompat} startet zwei Testserver mit ihren Jars (build.gradle). Fehlt einem
 * Lauf die Mod, endet der Test sofort. Im normalen Testlauf ist der Namensraum abgeschaltet. NeoForge waehlt Tests nach dem Namensraum
 * der Vorlage aus, deshalb liegt {@code leer} auch unter data/fremde_kompat/structure.
 */
@GameTestHolder(Fremde.MOD_ID + "_kompat")
@PrefixGameTestTemplate(false)
public final class KompatModTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "kompat_mods";

    private KompatModTests()
    {
    }

    /** True, wenn die Mod fehlt. Der Test ist dann fertig. */
    private static boolean ohne(final GameTestHelper h, final String mod)
    {
        if (ModList.get().isLoaded(mod))
        {
            return false;
        }
        h.succeed();
        return true;
    }

    private static Item item(final String name)
    {
        return BuiltInRegistries.ITEM.getOptional(Fremde.id(name)).orElseThrow(() -> new IllegalStateException(name + " fehlt"));
    }

    private static List<RecipeHolder<?>> rezepte(final GameTestHelper h, final String ordner)
    {
        return h.getLevel().getRecipeManager().getRecipes().stream()
                .filter(r -> r.id().getNamespace().equals(Fremde.MOD_ID) && r.id().getPath().startsWith(ordner + "/")).toList();
    }

    private static MobEffectInstance wirkung(final LivingEntity wer, final String id)
    {
        return BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(id)).map(wer::getEffect).orElse(null);
    }

    // ---------------------------------------------------------------- Brauerei

    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 300)
    public static void brauerei(final GameTestHelper h)
    {
        if (ohne(h, "brewery"))
        {
            return;
        }
        h.assertTrue(rezepte(h, "brauen").size() == Getraenk.values().length, "Braurezepte geladen: " + rezepte(h, "brauen").size());
        final BlockPos p = plattform(h, 100, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 7, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            for (final Getraenk g : Getraenk.values())
            {
                final ItemStack stack = new ItemStack(item(g.pfad()));
                MitBrauerei.pruefe(h, g, stack);
                // Abstellen: der Speicher der Brauerei nimmt den Block an
                h.getLevel().setBlockAndUpdate(p.east(2), Block.byItem(stack.getItem()).defaultBlockState());
                final BlockEntity lager = h.getLevel().getBlockEntity(p.east(2));
                h.assertTrue(lager != null && lager.getType().isValid(h.getLevel().getBlockState(p.east(2))), g + ": laesst sich abstellen");
                h.getLevel().setBlockAndUpdate(p.east(2), Blocks.AIR.defaultBlockState());
                // Trinken: drei Sterne, fuenffache Dauer
                s.removeAllEffects();
                MitBrauerei.qualitaet(stack, 3);
                stack.finishUsingItem(h.getLevel(), s);
                final MobEffectInstance e = wirkung(s, g.wirkung().toString());
                h.assertTrue(e != null && e.getDuration() == g.dauer() * 5, g + ": Wirkung " + e);
                final MobEffectInstance rausch = wirkung(s, "brewery:drunk");
                h.assertTrue(rausch != null && rausch.getAmplifier() == (g.stark() ? 1 : 0), g + ": Rausch " + rausch);
            }
            weg(h, s);
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    /** Eigene Klasse, damit ohne die Brauerei nichts davon geladen wird. */
    private static final class MitBrauerei
    {
        static void pruefe(final GameTestHelper h, final Getraenk g, final ItemStack stack)
        {
            h.assertTrue(net.satisfy.brewery.core.block.entity.BigBarrelBlockEntity.canAge(stack), g + ": reift im grossen Fass");
            h.assertTrue(net.satisfy.brewery.core.item.DrinkBlockItem.isBottled(stack) == g.pfad().startsWith("whiskey_"), g + ": Krug oder Flasche");
        }

        static void qualitaet(final ItemStack stack, final int sterne)
        {
            net.satisfy.brewery.core.item.DrinkBlockItem.addQuality(stack, sterne);
        }
    }

    // ---------------------------------------------------------------- Herbal Brews

    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 300)
    public static void teekueche(final GameTestHelper h)
    {
        if (ohne(h, "herbalbrews"))
        {
            return;
        }
        h.assertTrue(rezepte(h, "tee").size() == 3, "Teerezepte geladen: " + rezepte(h, "tee").size());
        final BlockPos p = plattform(h, 116, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 7, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            for (final RecipeHolder<?> r : rezepte(h, "tee"))
            {
                final ItemStack tee = r.value().getResultItem(h.getLevel().registryAccess()).copy();
                h.assertTrue(tee.getCount() > 1, r.id() + ": mehrere Tassen");
                h.getLevel().setBlockAndUpdate(p.east(2), Block.byItem(tee.getItem()).defaultBlockState());
                h.assertTrue(h.getLevel().getBlockEntity(p.east(2)) != null, r.id() + ": laesst sich abstellen");
                h.getLevel().setBlockAndUpdate(p.east(2), Blocks.AIR.defaultBlockState());
            }
            // Ruebezahls Kraeutertee: Der Hitzeschutz kommt aus dem Ergebnis des Rezepts, den Kaelteschutz fuegt der Kessel hinzu
            final ItemStack tee = rezepte(h, "tee").stream().map(r -> r.value().getResultItem(h.getLevel().registryAccess()).copy())
                    .filter(t -> t.is(item("ruebezahls_kraeutertee"))).findFirst().orElseThrow();
            tee.update(DataComponents.POTION_CONTENTS, PotionContents.EMPTY, c -> c.withEffectAdded(new MobEffectInstance(FremdeEffekte.KAELTESCHUTZ, 9600)));
            tee.finishUsingItem(h.getLevel(), s);
            h.assertTrue(s.hasEffect(FremdeEffekte.KAELTESCHUTZ) && s.hasEffect(FremdeEffekte.HITZESCHUTZ), "Kaelte- und Hitzeschutz zugleich");
            weg(h, s);
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Better Combat

    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 300)
    public static void betterCombat(final GameTestHelper h)
    {
        if (ohne(h, "bettercombat"))
        {
            return;
        }
        h.assertTrue(MitBetterCombat.schlaege(Ausruestung.GEWEIHKLINGE.get()) == 3, "Geweihklinge: Folge des Schwerts");
        h.assertTrue(MitBetterCombat.schlaege(Ausruestung.FROSTKLINGE.get()) == 3, "Frostklinge: Folge des Schwerts");
        h.assertTrue(MitBetterCombat.schlaege(Ausruestung.GEWEIHAXT.get()) >= 1, "Geweihaxt");
        h.assertTrue(MitBetterCombat.zweihaendig(Ausruestung.RIESENHAMMER.get()), "Riesenhammer: zweihaendig, kein Streitkolben");
        h.assertTrue(MitBetterCombat.schlaege(Ausruestung.RIESENKEULE.get()) == 3 && MitBetterCombat.zweihaendig(Ausruestung.RIESENKEULE.get()), "Riesenkeule");
        h.assertTrue(MitBetterCombat.schlaege(Ausruestung.GLIEDERKETTE.get()) == 2, "Gliederkette");
        final BlockPos p = plattform(h, 132, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 7, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Zombie ziel = starr(h, EntityType.ZOMBIE, p.east(2));
            final Zombie dahinter = starr(h, EntityType.ZOMBIE, p.east(3));
            final ItemStack kette = new ItemStack(Ausruestung.GLIEDERKETTE.get());
            kette.getItem().hurtEnemy(kette, ziel, s);
            h.assertTrue(dahinter.getHealth() == dahinter.getMaxHealth(), "kein zusaetzlicher Treffer, den macht schon der Schwung");
            weg(h, s);
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    private static final class MitBetterCombat
    {
        static int schlaege(final Item item)
        {
            final var a = net.bettercombat.logic.WeaponRegistry.getAttributes(new ItemStack(item));
            return a == null || a.attacks() == null ? 0 : a.attacks().length;
        }

        static boolean zweihaendig(final Item item)
        {
            final var a = net.bettercombat.logic.WeaponRegistry.getAttributes(new ItemStack(item));
            return a != null && a.isTwoHanded();
        }
    }

    // ---------------------------------------------------------------- Koeder, Verzauberungstisch, Tragen, Kopfgeld

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void koeder(final GameTestHelper h)
    {
        if (ohne(h, "tide"))
        {
            return;
        }
        MitTide.pruefe(h, FremdeItems.LEUCHTDRUESE.get(), 0, 2);
        MitTide.pruefe(h, FremdeItems.GLIMMHAUT.get(), 1, 1);
        MitTide.pruefe(h, FremdeItems.GLUTSCHLEIM.get(), 0, 1);
        h.succeed();
    }

    private static final class MitTide
    {
        static void pruefe(final GameTestHelper h, final Item item, final int glueck, final int tempo)
        {
            final ItemStack s = new ItemStack(item);
            final var d = com.li64.tide.util.BaitUtils.getBaitData(s).orElse(null);
            h.assertTrue(d != null, item + ": kein Koeder");
            final int g = com.li64.tide.util.BaitUtils.getBaitLuck(s);
            final int t = com.li64.tide.util.BaitUtils.getBaitSpeed(s);
            h.assertTrue(g == glueck && t == tempo, item + ": Glueck " + g + ", Tempo " + t);
        }
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void verzauberungstisch(final GameTestHelper h)
    {
        if (ohne(h, "apothic_enchanting"))
        {
            return;
        }
        MitApothic.pruefe(h, FremdeItems.PRISMENKRISTALL.get(), 1, 2);
        MitApothic.pruefe(h, FremdeItems.REIFLATERNE.get(), 0, 0.5f);
        MitApothic.pruefe(h, FremdeItems.KNOCHENHORT.get(), 2, 0);
        h.succeed();
    }

    private static final class MitApothic
    {
        static void pruefe(final GameTestHelper h, final Block block, final float quanta, final float arcana)
        {
            final BlockPos p = h.absolutePos(BlockPos.ZERO);
            final float q = dev.shadowsoffire.apothic_enchanting.table.EnchantingStatRegistry.getQuanta(block.defaultBlockState(), h.getLevel(), p);
            final float a = dev.shadowsoffire.apothic_enchanting.table.EnchantingStatRegistry.getArcana(block.defaultBlockState(), h.getLevel(), p);
            h.assertTrue(q == quanta && a == arcana, block + ": Quanta " + q + ", Arcana " + a);
        }
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void tragen(final GameTestHelper h)
    {
        if (ohne(h, "carryon"))
        {
            return;
        }
        h.assertTrue(MitCarryOn.erlaubt(FremdeEntities.DISTELHASE.get().create(h.getLevel())), "Distelhase darf getragen werden");
        for (final EntityType<? extends Mob> typ : List.of(FremdeEntities.DORNLING.get(), FremdeEntities.LEITWOLF.get(), FremdeEntities.MONDHIRSCH.get(),
                FremdeEntities.STUECKWERK.get(), FremdeEntities.WOLPERTINGER.get()))
        {
            h.assertFalse(MitCarryOn.erlaubt(typ.create(h.getLevel())), EntityType.getKey(typ) + " darf nicht getragen werden");
        }
        h.assertFalse(MitCarryOn.erlaubt(FremdeItems.KNOCHENHORT.get()), "Knochenhort bleibt stehen");
        h.succeed();
    }

    private static final class MitCarryOn
    {
        static boolean erlaubt(final net.minecraft.world.entity.Entity e)
        {
            return tschipp.carryon.common.config.ListHandler.isPermitted(e);
        }

        static boolean erlaubt(final Block b)
        {
            return tschipp.carryon.common.config.ListHandler.isPermitted(b);
        }
    }

    /** Mit unseren Wesen in den Listen stellt das Brett weiter Auftraege aus. */
    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void kopfgeld(final GameTestHelper h)
    {
        if (ohne(h, "wildernature"))
        {
            return;
        }
        h.assertTrue(MitWilderNature.auftraege(h) > 0, "Auftraege");
        h.succeed();
    }

    private static final class MitWilderNature
    {
        static int auftraege(final GameTestHelper h)
        {
            return net.satisfy.wildernature.core.bounty.BountyGenerator.generateDailyBounties(h.getLevel()).size();
        }
    }

    /** LiteMiner nimmt den Riesenhammer aus: Er schlaegt schon selbst 3 x 3. Prueft gegen LiteMiners eigenen Tag. */
    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void liteminer(final GameTestHelper h)
    {
        if (ohne(h, "liteminer"))
        {
            return;
        }
        h.assertTrue(MitLiteMiner.ausgenommen(new ItemStack(Ausruestung.RIESENHAMMER.get())), "Riesenhammer ausgenommen");
        h.assertFalse(MitLiteMiner.ausgenommen(new ItemStack(Ausruestung.GEWEIHSPITZHACKE.get())), "andere Werkzeuge nicht ausgenommen");
        h.succeed();
    }

    private static final class MitLiteMiner
    {
        static boolean ausgenommen(final ItemStack werkzeug)
        {
            return werkzeug.is(com.iamkaf.liteminer.tags.LiteminerTags.Items.EXCLUDED_TOOLS);
        }
    }

    /** TrimsEffects: Besatz aus Mondsplitter gibt Nachtsicht statt der Wirkung des Musters (Pack-Config aus werkzeuge/kompat.py). */
    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 600)
    public static void besatzWirkt(final GameTestHelper h)
    {
        if (ohne(h, "trimeffects"))
        {
            return;
        }
        final var zugriff = h.getLevel().registryAccess();
        final var besatz = new net.minecraft.world.item.armortrim.ArmorTrim(
                zugriff.registryOrThrow(net.minecraft.core.registries.Registries.TRIM_MATERIAL).getHolderOrThrow(
                        net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.TRIM_MATERIAL, Fremde.id("mond"))),
                zugriff.registryOrThrow(net.minecraft.core.registries.Registries.TRIM_PATTERN).getHolderOrThrow(
                        net.minecraft.world.item.armortrim.TrimPatterns.SENTRY));
        // Die Wirkung kommt im Tick des Traegers, er muss also ticken
        sobaldGeladen(h, h.absolutePos(new BlockPos(1, 2, 1)), 2, () -> {
            final Zombie zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
            zombie.setNoAi(true);
            for (final var teil : List.of(net.minecraft.world.item.Items.IRON_HELMET, net.minecraft.world.item.Items.IRON_CHESTPLATE,
                    net.minecraft.world.item.Items.IRON_LEGGINGS))
            {
                final ItemStack ruestung = new ItemStack(teil);
                ruestung.set(DataComponents.TRIM, besatz);
                zombie.setItemSlot(zombie.getEquipmentSlotForItem(ruestung), ruestung);
            }
            h.succeedWhen(() -> {
                h.assertTrue(zombie.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "Nachtsicht vom Mondbesatz");
                h.assertFalse(zombie.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE), "Wirkung des Musters ersetzt");
            });
        });
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void riesentoeterGedeckelt(final GameTestHelper h)
    {
        if (ohne(h, "apothic_attributes"))
        {
            return;
        }
        final var quelle = new net.minecraft.world.damagesource.DamageSource(h.getLevel().registryAccess()
                .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(Riesentoeter.CURRENT_HP));
        final float[] verlust = new float[2];
        final List<Mob> ziele = List.of(h.spawn(FremdeEntities.DORNLING.get(), new BlockPos(1, 2, 1)), h.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 1)));
        for (int i = 0; i < 2; i++)
        {
            final Mob m = ziele.get(i);
            m.setNoAi(true);
            m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            m.setHealth(1000);
            m.hurt(quelle, 200);
            verlust[i] = 1000 - m.getHealth();
        }
        // 20 % von 1000 Leben: Wesen der Fremde zaehlen hoechstens 100 Leben, also hoechstens 20 Schaden; der Zombie bekommt fast alles
        h.assertTrue(verlust[0] > 0 && verlust[0] <= 20.01f, "Dornling gedeckelt, Verlust " + verlust[0]);
        h.assertTrue(verlust[1] > 100, "Zombie ungedeckelt, Verlust " + verlust[1]);
        h.succeed();
    }

    // ---------------------------------------------------------------- Iron's Spellbooks

    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 300)
    public static void zauberschutz(final GameTestHelper h)
    {
        if (ohne(h, "irons_spellbooks"))
        {
            return;
        }
        final BlockPos p = plattform(h, 148, Blocks.STONE, 5, 5, true);
        final List<String> fehler = new ArrayList<>();
        wert(fehler, starr(h, FremdeEntities.FROSTWOLF.get(), p), 1 + Zauberschutz.EIGENE, 1 + Zauberschutz.ANDERE);
        wert(fehler, starr(h, FremdeEntities.GLUTMADE.get(), p), 1 + Zauberschutz.ANDERE, 1 + Zauberschutz.EIGENE);
        wert(fehler, starr(h, FremdeEntities.DORNLING.get(), p), 1, 1);
        abbauen(h, p, 5, 5);
        h.assertTrue(fehler.isEmpty(), String.join(", ", fehler));
        h.succeed();
    }

    private static void wert(final List<String> fehler, final LivingEntity wer, final double eis, final double feuer)
    {
        final double e = wer.getAttributeValue(BuiltInRegistries.ATTRIBUTE.getHolder(Zauberschutz.EIS).orElseThrow());
        final double f = wer.getAttributeValue(BuiltInRegistries.ATTRIBUTE.getHolder(Zauberschutz.FEUER).orElseThrow());
        if (e != eis || f != feuer)
        {
            fehler.add(EntityType.getKey(wer.getType()) + ": Eis " + e + ", Feuer " + f);
        }
    }
}
