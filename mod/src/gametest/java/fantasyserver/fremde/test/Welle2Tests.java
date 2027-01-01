package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Frostwolf;
import fantasyserver.fremde.entity.Glanzelster;
import fantasyserver.fremde.entity.Moosbock;
import fantasyserver.fremde.entity.Nebeleule;
import fantasyserver.fremde.entity.Reifgams;
import fantasyserver.fremde.entity.Rindenhueter;
import fantasyserver.fremde.entity.Schneehermelin;
import fantasyserver.fremde.entity.Sporenhirsch;
import fantasyserver.fremde.entity.Wabenhummel;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.kreativer;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;

/**
 * Welle 2a (Wildnis, Landwesen): Frostwolf, Sporenhirsch, Reifgams, Rindenhueter, Schneehermelin, Glanzelster,
 * Nebeleule und Wabenhummel (docs/fremde/02-wesen.md und 05-systematik.md).
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle2Tests
{
    private static final String TEMPLATE = "leer";

    private static BlockPos hoch(final GameTestHelper h, final int x, final int z)
    {
        final BlockPos p = h.absolutePos(new BlockPos(x, 0, z)).above(75);
        // Wesen stehen hier einige Bloecke auseinander, je nach Testposition in Nachbarchunks
        TestChunks.laden(h, p, 24);
        return p;
    }

    private static void aufraeumen(final GameTestHelper h, final BlockPos mitte, final ServerPlayer spieler)
    {
        h.getLevel().getEntitiesOfClass(Entity.class, new AABB(mitte).inflate(24, 16, 24),
                e -> e instanceof FremdWesen || e instanceof ItemEntity).forEach(Entity::discard);
        if (spieler != null)
        {
            h.getLevel().getServer().getPlayerList().remove(spieler);
        }
    }

    @GameTest(template = TEMPLATE)
    public static void datenVollstaendig(final GameTestHelper h)
    {
        for (final String n : List.of("frostwolf", "sporenhirsch", "reifgams", "rindenhueter", "schneehermelin", "glanzelster", "nebeleule", "wabenhummel"))
        {
            final var def = WesenRegister.get(Fremde.id(n));
            h.assertTrue(def != null && def.heimatring() == 2, n + " fehlt oder nicht in Ring 2");
            final LootTable t = h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("entities/" + n)));
            h.assertTrue(t != LootTable.EMPTY, "Loot-Tabelle fehlt: " + n);
        }
        h.assertTrue(h.getLevel().getServer().reloadableRegistries().getLootTable(Glanzelster.MITBRINGSEL_ELSTER) != LootTable.EMPTY, "Elster-Mitbringsel");
        h.assertTrue(FremdeSounds.SOUNDS.getEntries().size() >= 54, "Sounds registriert: " + FremdeSounds.SOUNDS.getEntries().size());
        h.assertTrue(WesenRegister.get(Fremde.id("frostwolf")).daten().biome().saison().containsKey("winter"), "Frostwolf: im Winter ueberall");
        h.succeed();
    }

    // Eigener Batch: Im Standard-Batch stehen viele Tests auf Hoehe 75, und ihr aufraeumen entfernt Wolf und Bock, bevor sie einmal ticken
    @GameTest(template = TEMPLATE, batch = "frostwolf", timeoutTicks = 200)
    public static void frostwolfUmkreistUndUnterkuehlt(final GameTestHelper h)
    {
        final BlockPos p = hoch(h, 1, 1);
        // Der Wolf bemerkt sein Ziel erst, wenn er tickt: auf die erzwungenen Chunks warten, nicht auf eine feste Zeit
        sobaldGeladen(h, p, 8, () -> {
            h.getLevel().setBlock(p.below(), Blocks.STONE.defaultBlockState(), 3);
            final Frostwolf wolf = FremdeEntities.FROSTWOLF.get().create(h.getLevel());
            final Moosbock bock = FremdeEntities.MOOSBOCK.get().create(h.getLevel());
            wolf.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            bock.moveTo(p.getX() + 4.5, p.getY(), p.getZ() + 0.5);
            // Wilde Wesen despawnen sofort, wenn irgendwo ein Spieler weiter als 128 Bloecke weg ist (Mock-Spieler anderer Tests)
            wolf.setPersistenceRequired();
            bock.setPersistenceRequired();
            h.getLevel().addFreshEntity(wolf);
            h.getLevel().addFreshEntity(bock);
            wolf.setTarget(bock);
            h.startSequence().thenWaitUntil(() -> {
                wolf.setTarget(bock);
                h.assertTrue(wolf.umkreisen() > 0, "neues Ziel: Wolf umkreist es erst");
            }).thenExecute(() -> {
                wolf.doHurtTarget(bock);
                h.assertTrue(bock.hasEffect(FremdeEffekte.UNTERKUEHLUNG), "Biss unterkuehlt");
                wolf.hurt(h.getLevel().damageSources().mobAttack(bock), 1f);
                h.assertTrue(wolf.umkreisen() == 0, "Treffer durch das Ziel beendet das Umkreisen");
                aufraeumen(h, p, null);
            }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void frostwolfWelpeZaehmen(final GameTestHelper h)
    {
        final ServerPlayer spieler = kreativer(h);
        final Frostwolf erwachsen = h.spawn(FremdeEntities.FROSTWOLF.get(), new BlockPos(1, 2, 1));
        final ItemStack fleisch = new ItemStack(Items.BEEF);
        spieler.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, fleisch);
        h.assertTrue(erwachsen.mobInteract(spieler, net.minecraft.world.InteractionHand.MAIN_HAND) == net.minecraft.world.InteractionResult.PASS,
                "erwachsene wilde Woelfe lassen sich nicht zaehmen");
        final Frostwolf welpe = h.spawn(FremdeEntities.FROSTWOLF.get(), new BlockPos(3, 2, 1));
        welpe.setAge(-24000);
        welpe.zaehmversuch(spieler, true);
        h.assertTrue(welpe.isTame() && welpe.isOwnedBy(spieler) && !welpe.wild(), "Welpe gezaehmt, zaehlt nicht mehr als wild");
        h.assertFalse(welpe.canBeAffected(new MobEffectInstance(FremdeEffekte.UNTERKUEHLUNG, 100)), "zahm immun gegen Unterkuehlung");
        h.assertTrue(erwachsen.canBeAffected(new MobEffectInstance(FremdeEffekte.UNTERKUEHLUNG, 100)), "wild nicht immun");
        h.assertFalse(welpe.removeWhenFarAway(200), "zahm despawnt nie");
        aufraeumen(h, h.absolutePos(BlockPos.ZERO), spieler);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "welle2_geweih")
    public static void sporenhirschGeweihUndSporen(final GameTestHelper h)
    {
        final ServerPlayer spieler = kreativer(h);
        final Sporenhirsch hirsch = h.spawn(FremdeEntities.SPORENHIRSCH.get(), new BlockPos(1, 2, 1));
        h.assertTrue(hirsch.hatGeweih(), "mit Geweih gespawnt");
        hirsch.geweihPruefen("sommer");
        h.assertTrue(hirsch.hatGeweih(), "im Sommer bleibt das Geweih");
        hirsch.geweihAbwerfen();
        h.assertFalse(hirsch.hatGeweih(), "abgeworfen");
        h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, hirsch.getBoundingBox().inflate(4),
                i -> i.getItem().is(FremdeItems.GEWEIH.get())).isEmpty(), "Geweih liegt am Boden");
        hirsch.geweihPruefen("fruehling");
        h.assertFalse(hirsch.hatGeweih(), "waechst nicht im selben Fruehling nach");
        hirsch.geweihPruefen("sommer");
        h.assertTrue(hirsch.hatGeweih(), "nach dem Fruehling nachgewachsen");
        hirsch.sporen(List.of(spieler));
        h.assertTrue(spieler.hasEffect(MobEffects.CONFUSION) && spieler.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Verfolger benommen");
        aufraeumen(h, h.absolutePos(BlockPos.ZERO), spieler);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void reittiereZaehmen(final GameTestHelper h)
    {
        final ServerPlayer spieler = kreativer(h);
        final Reifgams gams = h.spawn(FremdeEntities.REIFGAMS.get(), new BlockPos(1, 2, 1));
        h.assertFalse(gams.isSaddleable(), "wild kein Sattel");
        spieler.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(gams.mobInteract(spieler, net.minecraft.world.InteractionHand.MAIN_HAND) == net.minecraft.world.InteractionResult.PASS,
                "kein Zureiten wie beim Pferd");
        h.assertFalse(gams.isVehicle(), "Spieler sitzt nicht auf");
        gams.zaehmversuch(spieler, true);
        h.assertTrue(gams.isTamed() && spieler.getUUID().equals(gams.getOwnerUUID()) && gams.isSaddleable() && !gams.wild(), "gezaehmt, sattelbar");
        h.assertTrue(gams.getAttributeValue(Attributes.STEP_HEIGHT) >= 1.5, "steigt ganze Bloecke ohne Sprung");
        final Sporenhirsch hirsch = h.spawn(FremdeEntities.SPORENHIRSCH.get(), new BlockPos(4, 2, 1));
        hirsch.zaehmversuch(spieler, true);
        h.assertTrue(hirsch.isTamed() && hirsch.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.28, "Hirsch zahm und schnell");
        aufraeumen(h, h.absolutePos(BlockPos.ZERO), spieler);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void rindenhueterZornUndPflanzen(final GameTestHelper h)
    {
        // Mock-Spieler sind im Kreativmodus; Kreative erzuernen den Rindenhueter nicht
        final ServerPlayer spieler = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        final BlockPos p = hoch(h, 7, 7);
        // Die Umkreissuche findet Wesen erst in geladenen Chunks
        TestHilfe.sobaldGeladen(h, p, 9, () -> {
            for (int x = -7; x <= 7; x++)
            {
                for (int z = -7; z <= 7; z++)
                {
                    h.getLevel().setBlock(p.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                }
            }
            final Rindenhueter r = FremdeEntities.RINDENHUETER.get().create(h.getLevel());
            r.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            r.setPersistenceRequired();
            h.getLevel().addFreshEntity(r);
            Rindenhueter.baumGefaellt(h.getLevel(), p.offset(3, 0, 0), spieler);
            h.assertTrue(r.getTarget() == spieler, "Baumfaellen in der Naehe macht ihn zornig");
            r.besaenftigen();
            h.assertTrue(r.getTarget() == null && r.besaenftigt(), "Knochenmehl besaenftigt");
            Rindenhueter.baumGefaellt(h.getLevel(), p.offset(3, 0, 0), spieler);
            h.assertTrue(r.getTarget() == null, "besaenftigt nimmt er das Faellen hin");
            BlockPos setzling = null;
            for (int i = 0; i < 10 && setzling == null; i++)
            {
                setzling = r.pflanze(h.getLevel());
            }
            h.assertTrue(setzling != null && h.getLevel().getBlockState(setzling).is(net.minecraft.tags.BlockTags.SAPLINGS), "pflanzt einen Setzling auf Gras");
            h.assertFalse(r.removeWhenFarAway(200), "besaenftigt bleibt er");
            for (int x = -7; x <= 7; x++)
            {
                for (int z = -7; z <= 7; z++)
                {
                    h.getLevel().setBlock(p.offset(x, -1, z), Blocks.AIR.defaultBlockState(), 3);
                    h.getLevel().setBlock(p.offset(x, 0, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
            aufraeumen(h, p, null);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void hermelinWittertUndFell(final GameTestHelper h)
    {
        final ServerPlayer spieler = kreativer(h);
        final BlockPos p = hoch(h, 1, 1);
        final Schneehermelin hermelin = FremdeEntities.SCHNEEHERMELIN.get().create(h.getLevel());
        hermelin.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
        hermelin.setPersistenceRequired();
        h.getLevel().addFreshEntity(hermelin);
        hermelin.zaehmversuch(spieler, true);
        h.assertFalse(hermelin.wittert(), "nichts Seltenes in der Naehe");
        final var kroete = FremdeEntities.NEBELKROETE.get().create(h.getLevel());
        kroete.moveTo(p.getX() + 20.5, p.getY(), p.getZ() + 0.5);
        kroete.setPersistenceRequired();
        h.getLevel().addFreshEntity(kroete);
        h.assertTrue(hermelin.wittert(), "verborgene Art in 20 Bloecken gewittert");
        kroete.discard();
        h.assertFalse(hermelin.wittert(), "wieder nichts");
        hermelin.fellFuer("winter");
        h.assertTrue(hermelin.winterfell(), "im Winter weiss");
        hermelin.fellFuer("sommer");
        h.assertFalse(hermelin.winterfell(), "im Sommer braun");
        aufraeumen(h, p, spieler);
        h.succeed();
    }

    /** Eigener Batch: Den Ruf hoert jeder stille Spieler in der Naehe, auch der eines Nachbartests. */
    @GameTest(template = TEMPLATE, batch = "welle2_eule")
    public static void euleRuftNurStillenUndWarnt(final GameTestHelper h)
    {
        final ServerPlayer spieler = kreativer(h);
        final ServerLevel level = h.getLevel();
        final Nebeleule eule = h.spawn(FremdeEntities.NEBELEULE.get(), new BlockPos(1, 2, 1));
        spieler.moveTo(eule.getX() + 5, eule.getY(), eule.getZ());
        eule.merkePositionen();
        h.assertTrue(eule.rufen(level) == 1, "stiller Spieler hoert den Ruf");
        eule.merkePositionen();
        spieler.moveTo(spieler.getX() + 2, spieler.getY(), spieler.getZ());
        h.assertTrue(eule.rufen(level) == 0, "wer sich bewegt, hoert nichts");
        eule.zaehmversuch(spieler, true);
        h.assertFalse(eule.gefahrFuerBesitzer(), "keine Gefahr");
        final var dornling = h.spawn(FremdeEntities.DORNLING.get(), new BlockPos(3, 2, 3));
        dornling.moveTo(spieler.getX() + 4, spieler.getY(), spieler.getZ());
        h.assertTrue(eule.gefahrFuerBesitzer(), "Dornling nahe am Besitzer: Gefahr");
        aufraeumen(h, h.absolutePos(BlockPos.ZERO), spieler);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void elsterSammeltGlaenzendes(final GameTestHelper h)
    {
        final Glanzelster elster = h.spawn(FremdeEntities.GLANZELSTER.get(), new BlockPos(1, 2, 1));
        h.assertTrue(elster.sammelt(new ItemStack(Items.GOLD_NUGGET)) && elster.sammelt(new ItemStack(Items.DIAMOND)), "Nuggets und Edelsteine");
        h.assertFalse(elster.sammelt(new ItemStack(Items.DIRT)), "keine Erde");
        final ItemEntity erde = new ItemEntity(h.getLevel(), elster.getX(), elster.getY(), elster.getZ(), new ItemStack(Items.DIRT));
        final ItemEntity gold = new ItemEntity(h.getLevel(), elster.getX(), elster.getY(), elster.getZ(), new ItemStack(Items.GOLD_NUGGET, 3));
        h.getLevel().addFreshEntity(erde);
        h.getLevel().addFreshEntity(gold);
        h.assertFalse(elster.nimm(erde), "nimmt keine Erde");
        h.assertTrue(elster.nimm(gold) && elster.schnabel().is(Items.GOLD_NUGGET), "nimmt das Gold");
        final ItemStack mitbringsel = elster.mitbringselWuerfeln(h.getLevel());
        h.assertTrue(!mitbringsel.isEmpty() && mitbringsel.is(Glanzelster.GLAENZEND) || mitbringsel.is(Items.LAPIS_LAZULI), "Mitbringsel glaenzt: " + mitbringsel);
        aufraeumen(h, h.absolutePos(BlockPos.ZERO), null);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public static void hummelGibtHonig(final GameTestHelper h)
    {
        TestHilfe.sobaldGeladen(h, h.absolutePos(BlockPos.ZERO), 6, () -> {
        final Wabenhummel hummel = h.spawn(FremdeEntities.WABENHUMMEL.get(), new BlockPos(1, 2, 1));
        h.assertTrue(hummel.fuettern(), "gefuettert gibt sie Honig");
        h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, hummel.getBoundingBox().inflate(4),
                i -> i.getItem().is(FremdeItems.FREMDHONIG.get())).isEmpty(), "Fremdhonig liegt am Boden");
        h.assertFalse(hummel.fuettern(), "danach satt");
        h.assertTrue(FremdeItems.FREMDHONIG.get().components().has(net.minecraft.core.component.DataComponents.FOOD), "Fremdhonig ist essbar");
        aufraeumen(h, h.absolutePos(BlockPos.ZERO), null);
        h.succeed();
        });
    }
}
