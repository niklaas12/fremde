package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.ausruestung.AusruestungEreignisse;
import fantasyserver.fremde.ausruestung.Federpfeil;
import fantasyserver.fremde.ausruestung.Ruestung;
import fantasyserver.fremde.ausruestung.Satz;
import fantasyserver.fremde.ausruestung.Schattenstein;
import fantasyserver.fremde.ausruestung.Sturmfaecher;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Ausruestung aus den Materialien der Wesen (docs/fremde/07-ausruestung.md).
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class AusruestungTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "ausruestung";

    // ---------------------------------------------------------------- Helfer

    private static void ziehAn(final LivingEntity wer, final Satz satz)
    {
        Ausruestung.RUESTUNGEN.get(satz).forEach((teil, item) -> wer.setItemSlot(teil.getSlot(), new ItemStack(item.get())));
    }

    private static void ziehEisenAn(final LivingEntity wer)
    {
        wer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        wer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        wer.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        wer.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
    }

    /** Fuegt Schaden zu, gibt den Verlust zurueck und heilt wieder. */
    private static float schaden(final LivingEntity wer, final DamageSource quelle, final float menge)
    {
        if (quelle.getEntity() instanceof LivingEntity angreifer)
        {
            TestHilfe.ohneKrit(angreifer);
        }
        wer.setHealth(wer.getMaxHealth());
        wer.invulnerableTime = 0;
        wer.hurt(quelle, menge);
        final float verlust = wer.getMaxHealth() - wer.getHealth();
        wer.setHealth(wer.getMaxHealth());
        return verlust;
    }

    private static boolean gibt(final Item item, final Holder<Attribute> attribut, final double wert)
    {
        return new ItemStack(item).getAttributeModifiers().modifiers().stream()
                .anyMatch(m -> m.attribute().is(attribut) && Math.abs(m.modifier().amount() - wert) < 1.0E-6);
    }

    private static ItemStack ergebnis(final GameTestHelper h, final RecipeHolder<?> r)
    {
        return r.value().getResultItem(h.getLevel().registryAccess());
    }

    private static List<RecipeHolder<?>> eigene(final GameTestHelper h)
    {
        return h.getLevel().getRecipeManager().getRecipes().stream().filter(r -> r.id().getNamespace().equals(Fremde.MOD_ID)).toList();
    }

    // ---------------------------------------------------------------- Rezepte

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void jederGegenstandHatEinRezept(final GameTestHelper h)
    {
        final List<RecipeHolder<?>> rezepte = eigene(h);
        final List<String> ohne = new ArrayList<>();
        for (final var eintrag : Ausruestung.alle())
        {
            final Item item = eintrag.asItem();
            // Die Beute des Suendenbocks und des Letzten Erbauers gibt es nur von ihnen
            if (item != Ausruestung.LETZTER_BAUPLAN.get() && item != Ausruestung.HORNHELM.get() && item != Ausruestung.SUEHNEGLOCKE.get() && rezepte.stream().noneMatch(r -> ergebnis(h, r).is(item)))
            {
                ohne.add(BuiltInRegistries.ITEM.getKey(item).getPath());
            }
        }
        h.assertTrue(ohne.isEmpty(), "ohne Rezept: " + ohne);
        h.succeed();
    }

    /** Alle Gegenstaende des Mods, die weder Ausruestung noch Ausnahme sind, brauchen eine Verwendung. */
    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void jedesMaterialHatEineVerwendung(final GameTestHelper h)
    {
        final List<RecipeHolder<?>> rezepte = eigene(h);
        final List<String> ohne = new ArrayList<>();
        for (final Item item : BuiltInRegistries.ITEM)
        {
            // Nur schlichte Materialien: Gegenstaende mit eigener Klasse, Nahrung und Bloecke haben ihre Verwendung selbst
            if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Fremde.MOD_ID) || item.getClass() != Item.class
                    || item.components().has(DataComponents.FOOD) || Ausruestung.hinweis(item) != null)
            {
                continue;
            }
            final ItemStack stack = new ItemStack(item);
            final boolean rezept = rezepte.stream().anyMatch(r -> r.value().getIngredients().stream().anyMatch(i -> i.test(stack))
                    || r.value() instanceof SmithingRecipe s && (s.isTemplateIngredient(stack) || s.isAdditionIngredient(stack)));
            if (!rezept && !h.getLevel().potionBrewing().isIngredient(stack) && !stack.is(ItemTags.TRIM_MATERIALS) && stack.getBurnTime(null) <= 0)
            {
                ohne.add(BuiltInRegistries.ITEM.getKey(item).getPath());
            }
        }
        h.assertTrue(ohne.isEmpty(), "ohne Verwendung: " + ohne);
        h.succeed();
    }

    /** Kein Muster trifft zugleich ein anderes Rezept, auch keines aus Vanilla. */
    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void rezepteSindEindeutig(final GameTestHelper h)
    {
        final var manager = h.getLevel().getRecipeManager();
        for (final RecipeHolder<CraftingRecipe> r : manager.getAllRecipesFor(RecipeType.CRAFTING))
        {
            if (!r.id().getNamespace().equals(Fremde.MOD_ID))
            {
                continue;
            }
            final int breite = r.value() instanceof ShapedRecipe s ? s.getWidth() : 3;
            final List<ItemStack> feld = new ArrayList<>();
            r.value().getIngredients().forEach(i -> feld.add(i.isEmpty() ? ItemStack.EMPTY : i.getItems()[0].copy()));
            while (feld.size() % breite != 0)
            {
                feld.add(ItemStack.EMPTY);
            }
            final CraftingInput eingabe = CraftingInput.of(breite, feld.size() / breite, feld);
            final List<String> treffer = manager.getRecipesFor(RecipeType.CRAFTING, eingabe, h.getLevel()).stream().map(t -> t.id().toString()).toList();
            h.assertTrue(treffer.equals(List.of(r.id().toString())), r.id() + " trifft auf " + treffer);
        }
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void schmiedenBehaeltVerzauberungen(final GameTestHelper h)
    {
        final var haltbar = h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.UNBREAKING);
        final Item[][] faelle = {
                {FremdeItems.GEZEITENPERLE.get(), Ausruestung.GEZEITENHELM.get(), FremdeItems.QUALLENKRONE.get(), Ausruestung.QUALLENHELM.get()},
                {FremdeItems.STEINSCHUPPE.get(), Ausruestung.RUESTUNGEN.get(Satz.STEINSCHUPPEN).get(ArmorItem.Type.CHESTPLATE).get(),
                        FremdeItems.URALTPANZER.get(), Ausruestung.URALTER_HARNISCH.get()},
                {FremdeItems.STERNSTAUB.get(), Items.ELYTRA, FremdeItems.STERNENHAUT.get(), Ausruestung.STERNENSCHWINGEN.get()}};
        for (final Item[] f : faelle)
        {
            final ItemStack grund = new ItemStack(f[1]);
            grund.enchant(haltbar, 2);
            final SmithingRecipeInput eingabe = new SmithingRecipeInput(new ItemStack(f[0]), grund, new ItemStack(f[2]));
            final ItemStack e = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.SMITHING, eingabe, h.getLevel())
                    .map(r -> r.value().assemble(eingabe, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
            h.assertTrue(e.is(f[3]), "Schmieden ergibt " + e + " statt " + f[3]);
            h.assertTrue(e.getEnchantmentLevel(haltbar) == 2, "Verzauberung bleibt: " + f[3]);
        }
        final long besatz = h.getLevel().registryAccess().registryOrThrow(Registries.TRIM_MATERIAL).keySet().stream()
                .filter(k -> k.getNamespace().equals(Fremde.MOD_ID)).count();
        h.assertTrue(besatz == 10, "zehn Besatzmaterialien: " + besatz);
        // Nur mit Iron's Jewelry vorhanden: Schmuckmaterialien
        h.getLevel().registryAccess().registry(ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("irons_jewelry", "material"))).ifPresent(r -> {
            final long schmuck = r.keySet().stream().filter(k -> k.getNamespace().equals(Fremde.MOD_ID)).count();
            Fremde.LOGGER.info("Schmuckmaterialien: {}", schmuck);
            h.assertTrue(schmuck == 4, "vier Schmuckmaterialien: " + schmuck);
        });
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void namenUndHinweiseVorhanden(final GameTestHelper h)
    {
        final List<String> fehlt = new ArrayList<>();
        for (final var eintrag : Ausruestung.alle())
        {
            final Item item = eintrag.asItem();
            if (!Language.getInstance().has(item.getDescriptionId()))
            {
                fehlt.add(item.getDescriptionId());
            }
            final var hinweis = Ausruestung.hinweis(item);
            if (hinweis != null && hinweis.getContents() instanceof TranslatableContents t && !Language.getInstance().has(t.getKey()))
            {
                fehlt.add(t.getKey());
            }
        }
        h.assertTrue(fehlt.isEmpty(), "Texte fehlen: " + fehlt);
        h.assertTrue(Ausruestung.hinweis(Items.STONE) == null, "andere Gegenstaende ohne Hinweis");
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void traenkeGegenKaelteUndHitze(final GameTestHelper h)
    {
        final var brauen = h.getLevel().potionBrewing();
        final ItemStack basis = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
        final ItemStack kalt = brauen.mix(new ItemStack(FremdeItems.FROSTESSENZ.get()), basis);
        final ItemStack heiss = brauen.mix(new ItemStack(FremdeItems.FLIMMERSTAUB.get()), basis);
        h.assertTrue(wirkdauer(kalt, FremdeEffekte.KAELTESCHUTZ) == 3600, "Frostessenz braut Kaelteschutz");
        h.assertTrue(wirkdauer(heiss, FremdeEffekte.HITZESCHUTZ) == 3600, "Flimmerstaub braut Hitzeschutz");
        h.assertTrue(wirkdauer(brauen.mix(new ItemStack(Items.REDSTONE), kalt), FremdeEffekte.KAELTESCHUTZ) == 9600, "Redstone verlaengert");

        final BlockPos p = plattform(h, 100, Blocks.STONE, 3, 4, false);
        final Mob m = starr(h, EntityType.ZOMBIE, p);
        final var quellen = h.getLevel().damageSources();
        m.addEffect(new MobEffectInstance(FremdeEffekte.HITZESCHUTZ, 200));
        h.assertTrue(schaden(m, quellen.hotFloor(), 4) == 0 && schaden(m, quellen.onFire(), 4) == 0, "heisser Boden und Nachbrennen schaden nicht");
        h.assertTrue(schaden(m, quellen.lava(), 4) > 0, "Lava schon");
        m.addEffect(new MobEffectInstance(FremdeEffekte.KAELTESCHUTZ, 200));
        h.assertTrue(schaden(m, quellen.freeze(), 4) == 0, "kein Frostschaden");
        m.addEffect(new MobEffectInstance(FremdeEffekte.UNTERKUEHLUNG, 200));
        h.assertFalse(m.hasEffect(FremdeEffekte.UNTERKUEHLUNG), "keine Unterkuehlung");
        abbauen(h, p, 3, 4);
        h.succeed();
    }

    private static int wirkdauer(final ItemStack trank, final Holder<net.minecraft.world.effect.MobEffect> effekt)
    {
        for (final MobEffectInstance e : trank.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects())
        {
            if (e.is(effekt))
            {
                return e.getDuration();
            }
        }
        return 0;
    }

    // ---------------------------------------------------------------- Ruestung

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void pelzeSchuetzenVorKaelte(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 110, Blocks.STONE, 3, 4, false);
        final Mob m = starr(h, EntityType.VILLAGER, p);
        pruefeKaelte(h, m, Satz.MOOSFELL, 120);
        pruefeKaelte(h, m, Satz.BAERENFELL, 40);
        pruefeKaelte(h, m, Satz.FIRNPELZ, 0);
        pruefeKaelte(h, m, Satz.WANDLER, 200);
        for (final EquipmentSlot s : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS))
        {
            m.setItemSlot(s, ItemStack.EMPTY);
        }
        m.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ausruestung.RUESTUNGEN.get(Satz.FIRNPELZ).get(ArmorItem.Type.BOOTS).get()));
        h.assertTrue(Ruestung.teile(m, Satz.FIRNPELZ) == 1 && Math.abs(AusruestungEreignisse.kaelteschutz(m) - 0.25) < 1.0E-5, "ein Teil: 25 %");
        abbauen(h, p, 3, 4);
        h.succeed();
    }

    private static void pruefeKaelte(final GameTestHelper h, final Mob m, final Satz satz, final int erwartet)
    {
        m.removeAllEffects();
        ziehAn(m, satz);
        m.addEffect(new MobEffectInstance(FremdeEffekte.UNTERKUEHLUNG, 200));
        final int dauer = m.hasEffect(FremdeEffekte.UNTERKUEHLUNG) ? m.getEffect(FremdeEffekte.UNTERKUEHLUNG).getDuration() : 0;
        h.assertTrue(Math.abs(dauer - erwartet) <= 1, satz + ": Unterkuehlung " + dauer + " statt " + erwartet);
        h.assertTrue(m.canFreeze() == (satz == Satz.WANDLER), satz + ": Erfrieren");
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void ruestungWirktGegenGeschosseFeuerUndHiebe(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 120, Blocks.STONE, 5, 4, false);
        final var quellen = h.getLevel().damageSources();
        final Mob m = starr(h, EntityType.ZOMBIE, p);
        final Mob angreifer = starr(h, EntityType.HUSK, p.east(2));
        final AbstractArrow pfeil = new Arrow(h.getLevel(), p.getX(), p.getY(), p.getZ(), new ItemStack(Items.ARROW), null);

        ziehEisenAn(m);
        final float eisenPfeil = schaden(m, quellen.arrow(pfeil, angreifer), 10);
        final float eisenHieb = schaden(m, quellen.mobAttack(angreifer), 10);
        h.assertTrue(angreifer.getHealth() == angreifer.getMaxHealth(), "Eisen sticht nicht");

        ziehAn(m, Satz.PLATTEN);
        final float plattenPfeil = schaden(m, quellen.arrow(pfeil, angreifer), 10);
        final float plattenHieb = schaden(m, quellen.mobAttack(angreifer), 10);
        h.assertTrue(Math.abs(plattenPfeil - plattenHieb * 0.68f) < 0.2f, "Platten gegen Pfeile: " + plattenPfeil + ", Hieb " + plattenHieb);
        h.assertTrue(Math.abs(eisenPfeil - eisenHieb) < 0.01f, "Eisen unterscheidet nicht");

        // Nachbrennen geht an der Ruestung vorbei, nur die Wirkung des Glutfells zaehlt
        ziehAn(m, Satz.GLUTFELL);
        final float glut = schaden(m, quellen.onFire(), 10);
        h.assertTrue(Math.abs(glut - 4) < 0.1f, "Glutfell gegen Feuer: " + glut + " statt 4");

        // Die Elementruestungen der echten Drachen: Sturz und Magie gehen an der Ruestung vorbei, dort zaehlt nur die Wirkung
        ziehAn(m, Satz.LUFTDRACHEN);
        final float sturz = schaden(m, quellen.fall(), 10);
        h.assertTrue(Math.abs(sturz - 2) < 0.1f, "Luftdrachen gegen Sturz: " + sturz + " statt 2");
        ziehAn(m, Satz.LICHTDRACHEN);
        final float licht = schaden(m, quellen.magic(), 10);
        h.assertTrue(Math.abs(licht - 4) < 0.1f, "Lichtdrachen gegen Magie: " + licht + " statt 4");
        ziehAn(m, Satz.SCHATTENDRACHEN);
        final float dunkel = schaden(m, quellen.magic(), 10);
        h.assertTrue(Math.abs(dunkel - 8) < 0.1f, "Schattendrachen gegen Magie: " + dunkel + " statt 8");
        final float knallOhne = schaden(m, quellen.explosion(null, null), 10);
        ziehAn(m, Satz.ERDDRACHEN);
        final float knall = schaden(m, quellen.explosion(null, null), 10);
        h.assertTrue(knall < knallOhne * 0.6f, "Erddrachen gegen Explosionen: " + knall + " statt " + knallOhne);

        ziehAn(m, Satz.DORNEN);
        angreifer.setHealth(angreifer.getMaxHealth());
        angreifer.invulnerableTime = 0;
        schaden(m, quellen.mobAttack(angreifer), 4);
        h.assertTrue(angreifer.getHealth() < angreifer.getMaxHealth(), "Dornen stechen den Angreifer");
        angreifer.setHealth(angreifer.getMaxHealth());
        angreifer.invulnerableTime = 0;
        schaden(m, quellen.arrow(pfeil, angreifer), 4);
        h.assertTrue(angreifer.getHealth() == angreifer.getMaxHealth(), "Schuetzen stechen sie nicht");
        abbauen(h, p, 5, 4);
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void ruestungGibtAttribute(final GameTestHelper h)
    {
        for (final Satz s : Satz.SAETZE)
        {
            h.assertTrue(Ausruestung.RUESTUNGEN.get(s).size() == 4, s + " hat vier Teile");
            Ausruestung.RUESTUNGEN.get(s).forEach((teil, item) -> {
                final ItemStack stack = new ItemStack(item.get());
                h.assertTrue(stack.is(ItemTags.TRIMMABLE_ARMOR) && stack.isDamageableItem() && gibt(stack.getItem(), Attributes.ARMOR, item.get().getDefense()),
                        s + " " + teil.getName() + ": Schutz, Haltbarkeit und Besatz");
            });
        }
        h.assertTrue(gibt(Ausruestung.RUESTUNGEN.get(Satz.SCHLINGER).get(ArmorItem.Type.BOOTS).get(), NeoForgeMod.SWIM_SPEED, 0.15), "Schlinger schwimmen schneller");
        h.assertTrue(gibt(Ausruestung.RUESTUNGEN.get(Satz.FROSTSEIDE).get(ArmorItem.Type.HELMET).get(), Attributes.MOVEMENT_SPEED, 0.03), "Frostseide ist schneller");
        h.assertTrue(gibt(Ausruestung.RUESTUNGEN.get(Satz.WASSERDRACHEN).get(ArmorItem.Type.HELMET).get(), Attributes.OXYGEN_BONUS, 1), "Wasserdrachen halten laenger die Luft an");
        h.assertTrue(gibt(Ausruestung.DISTELSTIEFEL.get(), Attributes.JUMP_STRENGTH, 0.11), "Distelstiefel springen hoeher");
        h.assertTrue(gibt(Ausruestung.STEIGEISEN.get(), Attributes.STEP_HEIGHT, 0.5), "Steigeisen steigen einen Block");
        h.assertTrue(gibt(Ausruestung.GEZEITENHELM.get(), Attributes.OXYGEN_BONUS, 3), "Gezeitenhelm: vierfache Luft");
        h.assertTrue(gibt(Ausruestung.RIESENKEULE.get(), Attributes.ATTACK_KNOCKBACK, 1.5), "Riesenkeule stoesst zurueck");
        h.assertTrue(Ausruestung.URALTER_HARNISCH.get().getDefense() == 9, "Uralter Harnisch");
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void wandlerTarnenUndEulenSchweigen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 130, Blocks.STONE, 3, 4, false);
        final Mob m = starr(h, EntityType.VILLAGER, p);
        final Mob zombie = starr(h, EntityType.ZOMBIE, p.east());
        final double vorher = m.getVisibilityPercent(zombie);
        ziehAn(m, Satz.WANDLER);
        final double nachher = m.getVisibilityPercent(zombie);
        h.assertTrue(Math.abs(nachher - vorher * 0.52) < 0.01, "voller Wandlersatz: " + nachher + " statt " + vorher * 0.52);

        h.assertFalse(still(h, m, GameEvent.STEP), "Wandlerstiefel sind zu hoeren");
        m.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ausruestung.LEISE_SOHLEN.get()));
        h.assertTrue(still(h, m, GameEvent.STEP) && still(h, m, GameEvent.HIT_GROUND), "Schritte und Landungen sind still");
        h.assertFalse(still(h, m, GameEvent.BLOCK_DESTROY), "Abbauen nicht");
        abbauen(h, p, 3, 4);
        h.succeed();
    }

    private static boolean still(final GameTestHelper h, final Mob wer, final Holder<GameEvent> was)
    {
        return NeoForge.EVENT_BUS.post(new VanillaGameEvent(h.getLevel(), was, wer.position(), GameEvent.Context.of(wer))).isCanceled();
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void helmUndAmulette(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 140, Blocks.STONE, 3, 4, false);
        final ServerPlayer s = ueberlebender(h, p);
        s.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Ausruestung.QUALLENHELM.get()));
        AusruestungEreignisse.wirke(s);
        h.assertFalse(s.hasEffect(MobEffects.WATER_BREATHING), "an Land wirkt der Quallenhelm nicht");
        s.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);

        final long zeit = h.getLevel().getDayTime();
        s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Ausruestung.MONDAMULETT.get()));
        h.getLevel().setDayTime(6000);
        h.getLevel().updateSkyBrightness();
        AusruestungEreignisse.wirke(s);
        final boolean tags = s.hasEffect(MobEffects.NIGHT_VISION);
        h.getLevel().setDayTime(18000);
        h.getLevel().updateSkyBrightness();
        AusruestungEreignisse.wirke(s);
        final boolean nachts = s.hasEffect(MobEffects.NIGHT_VISION);
        h.getLevel().setDayTime(zeit);
        h.getLevel().updateSkyBrightness();
        h.assertTrue(nachts && !tags, "Nachtsicht nur nachts: nachts " + nachts + ", tags " + tags);

        s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Ausruestung.STERNENAMULETT.get()));
        final LivingFallEvent sturz = new LivingFallEvent(s, 20f, 1f);
        NeoForge.EVENT_BUS.post(sturz);
        h.assertTrue(sturz.isCanceled() || sturz.getDamageMultiplier() == 0f, "Sternenamulett: kein Fallschaden");
        weg(h, s);
        abbauen(h, p, 3, 4);
        h.succeed();
    }

    // ---------------------------------------------------------------- Waffen und Werkzeuge

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void frostwaffenUnterkuehlen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 150, Blocks.STONE, 5, 4, false);
        final ServerPlayer s = ueberlebender(h, p);
        final Mob m = starr(h, EntityType.HUSK, p.east(2));
        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        s.attack(m);
        h.assertFalse(m.hasEffect(FremdeEffekte.UNTERKUEHLUNG), "Eisen unterkuehlt nicht");
        m.invulnerableTime = 0;
        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ausruestung.FROSTKLINGE.get()));
        s.attack(m);
        h.assertTrue(m.hasEffect(FremdeEffekte.UNTERKUEHLUNG), "Frostklinge unterkuehlt");
        m.removeAllEffects();
        final ItemStack munition = new ItemStack(Ausruestung.WINDPFEIL.get());
        final AbstractArrow pfeil = ((ArrowItem) munition.getItem()).createArrow(h.getLevel(), munition, s, new ItemStack(Ausruestung.FROSTBOGEN.get()));
        schaden(m, h.getLevel().damageSources().arrow(pfeil, s), 2);
        h.assertTrue(m.hasEffect(FremdeEffekte.UNTERKUEHLUNG), "Pfeil vom Frostbogen unterkuehlt");
        weg(h, s);
        abbauen(h, p, 5, 4);
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void riesenhammerBautDreiMalDrei(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 160, Blocks.STONE, 4, 5, false);
        for (int dx = -2; dx <= 2; dx++)
        {
            for (int dy = 0; dy <= 3; dy++)
            {
                h.getLevel().setBlock(p.offset(dx, dy, 2), Blocks.STONE.defaultBlockState(), 2);
            }
        }
        h.getLevel().setBlock(p.offset(1, 0, 2), Blocks.OBSIDIAN.defaultBlockState(), 2);
        h.getLevel().setBlock(p.offset(-1, 0, 2), Blocks.OAK_PLANKS.defaultBlockState(), 2);
        final ServerPlayer s = ueberlebender(h, p);
        final ItemStack hammer = new ItemStack(Ausruestung.RIESENHAMMER.get());
        s.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        final BlockPos mitte = p.offset(0, 1, 2);

        s.setShiftKeyDown(true);
        s.gameMode.destroyBlock(mitte);
        h.assertTrue(h.getLevel().isEmptyBlock(mitte) && !h.getLevel().isEmptyBlock(mitte.above()), "geduckt nur einer");
        s.setShiftKeyDown(false);
        h.getLevel().setBlock(mitte, Blocks.STONE.defaultBlockState(), 2);
        s.gameMode.destroyBlock(mitte);
        int offen = 0;
        for (int dx = -1; dx <= 1; dx++)
        {
            for (int dy = -1; dy <= 1; dy++)
            {
                offen += h.getLevel().isEmptyBlock(mitte.offset(dx, dy, 0)) ? 1 : 0;
            }
        }
        h.assertTrue(offen == 7, "sieben von neun abgebaut, nicht Obsidian und Holz: " + offen);
        h.assertFalse(h.getLevel().isEmptyBlock(p.offset(2, 1, 2)), "der Rand bleibt");
        h.assertFalse(h.getLevel().isEmptyBlock(p.below()), "der Boden bleibt");
        h.assertTrue(hammer.getDamageValue() == 8, "jeder Block kostet Haltbarkeit: " + hammer.getDamageValue());
        // Die Wyrmschaufel ebenso, aber nur, was man schaufelt
        for (int dx = -1; dx <= 1; dx++)
        {
            for (int dy = 0; dy <= 2; dy++)
            {
                h.getLevel().setBlock(p.offset(dx, dy, 2), (dx == 1 ? Blocks.STONE : Blocks.DIRT).defaultBlockState(), 2);
            }
        }
        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ausruestung.WYRMSCHAUFEL.get()));
        s.gameMode.destroyBlock(mitte);
        final long erde = BlockPos.betweenClosedStream(p.offset(-1, 0, 2), p.offset(1, 2, 2)).filter(b -> h.getLevel().isEmptyBlock(b)).count();
        h.assertTrue(erde == 6, "Wyrmschaufel: sechs Bloecke Erde, kein Stein: " + erde);
        weg(h, s);
        abbauen(h, p, 4, 5);
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void schattensteinSpringtNieDurchWaende(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 170, Blocks.STONE, 11, 4, false);
        final ServerPlayer s = ueberlebender(h, p);
        final Vec3 frei = Schattenstein.ziel(h.getLevel(), s);
        h.assertTrue(frei != null && Math.abs(frei.z - s.getZ() - 8) < 0.6 && Math.abs(frei.y - s.getY()) < 0.01, "freier Sprung: " + frei + " von " + s.position());
        for (int dx = -3; dx <= 3; dx++)
        {
            for (int dy = 0; dy <= 4; dy++)
            {
                h.getLevel().setBlock(p.offset(dx, dy, 5), Blocks.STONE.defaultBlockState(), 2);
            }
        }
        final Vec3 wand = Schattenstein.ziel(h.getLevel(), s);
        h.assertTrue(wand != null && wand.z < p.getZ() + 5 && wand.z > p.getZ() + 3.5, "vor der Wand: " + wand);
        final ItemStack stein = new ItemStack(Ausruestung.SCHATTENSTEIN.get());
        s.setItemInHand(InteractionHand.MAIN_HAND, stein);
        stein.use(h.getLevel(), s, InteractionHand.MAIN_HAND);
        h.assertTrue(s.position().distanceTo(wand) < 0.01, "Spieler steht vor der Wand: " + s.position());
        h.assertTrue(s.getCooldowns().isOnCooldown(stein.getItem()) && stein.getDamageValue() == 1, "Abklingzeit und Haltbarkeit");
        weg(h, s);
        abbauen(h, p, 11, 4);
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void sturmfaecherTrifftNurAngreifer(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 180, Blocks.STONE, 8, 4, false);
        final ServerPlayer s = ueberlebender(h, p);
        final Mob husk = starr(h, EntityType.HUSK, p.south(3));
        final Mob kuh = starr(h, EntityType.COW, p.south(3).east());
        Sturmfaecher.faecher(h.getLevel(), s);
        h.assertTrue(husk.getDeltaMovement().z > 0.5 && husk.getHealth() == husk.getMaxHealth(), "fliegt weg, ohne Schaden: " + husk.getDeltaMovement());
        h.assertTrue(kuh.getDeltaMovement().horizontalDistance() < 0.01, "die Kuh bleibt stehen");
        weg(h, s);
        abbauen(h, p, 8, 4);
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 100)
    public static void stachelfalleStichtNurMonster(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 190, Blocks.STONE, 5, 4, false);
        for (final BlockPos q : List.of(p.east(3), p.west(3)))
        {
            h.getLevel().setBlock(q, Ausruestung.STACHELFALLE.get().defaultBlockState(), 2);
        }
        final Mob monster = starr(h, EntityType.HUSK, p.east(3));
        final Mob bauer = starr(h, EntityType.VILLAGER, p.west(3));
        monster.setNoAi(false);
        monster.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        h.runAfterDelay(30, () -> {
            h.assertTrue(monster.getHealth() < monster.getMaxHealth(), "Monster wird gestochen");
            h.assertTrue(bauer.getHealth() == bauer.getMaxHealth(), "Dorfbewohner nicht");
            h.getLevel().setBlock(p.offset(3, -1, 0), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            h.assertTrue(h.getLevel().isEmptyBlock(p.east(3)), "ohne Boden faellt sie ab");
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 100)
    public static void federpfeileFallenLangsamer(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 205, Blocks.STONE, 8, 8, false);
        final List<AbstractArrow> pfeile = new ArrayList<>();
        pfeile.add(new Arrow(h.getLevel(), p.getX(), p.getY() + 7, p.getZ() - 2, new ItemStack(Items.ARROW), null));
        pfeile.add((AbstractArrow) Ausruestung.KRAEHENPFEIL.get().asProjectile(h.getLevel(), new Vec3(p.getX(), p.getY() + 7, p.getZ()),
                new ItemStack(Ausruestung.KRAEHENPFEIL.get()), Direction.EAST));
        pfeile.add((AbstractArrow) Ausruestung.WINDPFEIL.get().asProjectile(h.getLevel(), new Vec3(p.getX(), p.getY() + 7, p.getZ() + 2),
                new ItemStack(Ausruestung.WINDPFEIL.get()), Direction.EAST));
        h.assertTrue(pfeile.get(1) instanceof Federpfeil && pfeile.get(2) instanceof Federpfeil, "eigene Pfeile");
        pfeile.forEach(a -> {
            a.setDeltaMovement(0.2, 0, 0);
            h.getLevel().addFreshEntity(a);
        });
        h.runAfterDelay(12, () -> {
            final double normal = pfeile.get(0).getY();
            final double kraehe = pfeile.get(1).getY();
            final double wind = pfeile.get(2).getY();
            h.assertTrue(normal < kraehe - 0.5 && kraehe < wind - 0.3, "Hoehe nach 12 Ticks: " + normal + " / " + kraehe + " / " + wind);
            abbauen(h, p, 8, 8);
            h.succeed();
        });
    }
}
