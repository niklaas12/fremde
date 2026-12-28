package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Elfentanz;
import fantasyserver.fremde.entity.Fee;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Gnom;
import fantasyserver.fremde.entity.Klabautermann;
import fantasyserver.fremde.entity.Mahr;
import fantasyserver.fremde.inhalt.FeeImGlas;
import fantasyserver.fremde.inhalt.Feenstaub;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.kryptid.Feenvolk;
import fantasyserver.fremde.kryptid.Kryptiden;
import fantasyserver.fremde.kryptid.Reigen;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Feenvolk: Fee, Gnom, Mahr, Klabautermann, Elfentanz (2026-12-22). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class FeenvolkTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "feenvolk";

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void feenvolkGrundlagen(final GameTestHelper h)
    {
        for (final String n : java.util.List.of("fee", "gnom", "mahr", "klabautermann", "elfentanz"))
        {
            h.assertTrue(Kryptiden.kryptid(WesenRegister.get(Fremde.id(n))), n + " ist ein Kryptid");
        }
        h.assertTrue(WesenRegister.get(Fremde.id("gnom")).daten().familie().equals(Fremde.id("wichtel")), "Gnom gehoert zu den Wichteln");
        h.assertTrue(WesenRegister.get(Fremde.id("mahr")).daten().orte().contains("ereignis"), "Mahr nur ueber Ereignis");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void feeUndFeenstaubLassenWachsen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.FARMLAND, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final var l = h.getLevel();
            l.setBlock(p.east(), Blocks.WHEAT.defaultBlockState(), 2);
            l.setBlock(p.west(3), Blocks.WHEAT.defaultBlockState(), 2);
            final Fee fee = starr(h, FremdeEntities.FEE.get(), p.east(2));
            h.assertTrue(fee.bluehe(l), "Fee laesst wachsen");
            h.assertTrue(l.getBlockState(p.east()).getValue(CropBlock.AGE) > 0 || l.getBlockState(p.west(3)).getValue(CropBlock.AGE) > 0, "Weizen gewachsen");
            l.setBlock(p.west(3), Blocks.WHEAT.defaultBlockState(), 2);
            h.assertTrue(Feenstaub.streue(l, p.west(3)) >= 1 && l.getBlockState(p.west(3)).getValue(CropBlock.AGE) > 0, "Feenstaub laesst wachsen");
            fee.discard();
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void feeFangenUndStehlen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 34, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final var l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p);
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
            final Fee fee = starr(h, FremdeEntities.FEE.get(), p.east(1));
            fee.interact(s, InteractionHand.MAIN_HAND);
            h.assertTrue(fee.isRemoved() && s.getInventory().hasAnyMatching(x -> x.is(FremdeItems.FEE_IM_GLAS.get())), "Fee im Glas");
            final Fee frei = FeeImGlas.freilassen(l, p.north(2));
            h.assertTrue(frei != null && frei.isAlive(), "freigelassen");
            frei.discard();
            // Stehlen: nie aus der gefuehrten Hand, und erst im Tod gibt sie es her
            s.getInventory().selected = 0;
            s.getInventory().setItem(0, new ItemStack(Items.STICK));
            s.getInventory().setItem(5, new ItemStack(Items.DIRT, 3));
            final Fee diebin = starr(h, FremdeEntities.FEE.get(), p.west(1));
            final ItemStack beute = diebin.stehle(s);
            h.assertTrue(beute.is(Items.DIRT) && s.getInventory().getItem(5).getCount() == 2 && s.getInventory().getItem(0).is(Items.STICK), "stiehlt einen Erdblock: " + beute);
            h.assertTrue(diebin.stehle(s).isEmpty(), "traegt nur eins");
            diebin.hurt(l.damageSources().playerAttack(s), 100f);
            h.assertTrue(!l.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(4), e -> e.getItem().is(Items.DIRT)).isEmpty(), "gibt es im Tod her");
            weg(h, s);
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void gnomErntetErstarrtUndGeht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 48, Blocks.FARMLAND, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final var l = h.getLevel();
            l.setBlock(p, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7), 2);
            l.setBlock(p.east(3), Blocks.CHEST.defaultBlockState(), 2);
            final Gnom g = starr(h, FremdeEntities.GNOM.get(), p.west(2));
            g.setzeZuhause(p);
            h.assertTrue(p.equals(g.sucheFeld()), "findet das reife Feld");
            h.assertTrue(g.ernte(l, p), "erntet");
            h.assertTrue(l.getBlockState(p).getValue(CropBlock.AGE) == 0, "neu gesaet");
            h.assertTrue(l.getBlockEntity(p.east(3)) instanceof ChestBlockEntity c && c.countItem(Items.WHEAT) >= 1, "Ernte in der Truhe");
            h.assertTrue(g.sucheFeld() == null, "nichts mehr reif");
            g.setzeErstarrt(true);
            h.assertTrue(g.erstarrt() && !g.isPushable(), "erstarrt");
            g.setzeErstarrt(false);
            final ServerPlayer s = ueberlebender(h, p.north(2));
            g.hurt(l.damageSources().playerAttack(s), 1f);
            h.assertTrue(g.isRemoved() && Feenvolk.groll(l, g.blockPosition()), "Schlag vertreibt die Gnome");
            weg(h, s);
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    /** Ohne Truhe, mit voller Truhe oder nur mit einer Schatztruhe bleibt das Feld stehen. Eine Truhe in 28 Bloecken findet er. */
    @GameTest(template = TEMPLATE, batch = "feenvolk_truhe", timeoutTicks = 400)
    public static void gnomErntetNurMitTruhe(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 48, Blocks.FARMLAND, 5, 4, true);
        sobaldGeladen(h, p, 32, () -> {
            final var l = h.getLevel();
            final BlockPos fern = p.east(28);
            l.setBlock(p, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7), 2);
            final Gnom g = starr(h, FremdeEntities.GNOM.get(), p.west(2));
            g.setzeZuhause(p);
            final boolean ohne = g.kannAbliefern(l, p) || g.ernte(l, p);
            l.setBlock(fern, Blocks.CHEST.defaultBlockState(), 2);
            final ChestBlockEntity c = (ChestBlockEntity) l.getBlockEntity(fern);
            c.setLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.SIMPLE_DUNGEON);
            final boolean schatz = g.kannAbliefern(l, p) || g.ernte(l, p);
            c.setLootTable(null);
            for (int i = 0; i < c.getContainerSize(); i++)
            {
                c.setItem(i, new ItemStack(Items.STICK, 64));
            }
            final boolean voll = g.kannAbliefern(l, p) || g.ernte(l, p);
            final int alter = l.getBlockState(p).getValue(CropBlock.AGE);
            c.clearContent();
            final boolean frei = g.kannAbliefern(l, p) && g.ernte(l, p);
            final int weizen = c.countItem(Items.WHEAT);
            final boolean liegt = !l.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(4)).isEmpty();
            c.clearContent();
            l.setBlock(fern, Blocks.AIR.defaultBlockState(), 2);
            g.discard();
            abbauen(h, p, 5, 4);
            h.assertTrue(!ohne && !schatz && !voll && alter == 7, "erntet nicht: ohne " + ohne + ", Schatz " + schatz + ", voll " + voll);
            h.assertTrue(frei && weizen >= 1 && !liegt, "erntet in die ferne Truhe: " + frei + ", " + weizen + ", liegt " + liegt);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void mahrUndHuehnergott(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 62, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final var l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p);
            final Mahr m = Feenvolk.drueckt(l, s);
            h.assertTrue(m != null && m.isAlive(), "Mahr erscheint");
            h.assertTrue(s.hasEffect(MobEffects.CONFUSION) && s.hasEffect(MobEffects.WEAKNESS), "keuchend erwacht");
            m.hurt(l.damageSources().playerAttack(s), 1f);
            h.assertTrue(m.isRemoved(), "vergeht beim ersten Schlag");
            s.getInventory().add(new ItemStack(FremdeItems.HUEHNERGOTT.get()));
            h.assertTrue(Feenvolk.drueckt(l, s) == null, "Huehnergott haelt sie fern");
            weg(h, s);
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void klabautermannFaehrtMit(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 76, Blocks.WATER, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final var l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p);
            final Boat boot = new Boat(l, p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            l.addFreshEntity(boot);
            s.startRiding(boot, true);
            final Klabautermann k = Feenvolk.anheuern(l, boot);
            h.assertTrue(k != null && k.getVehicle() == boot && k.isInvisible(), "faehrt unsichtbar mit");
            h.assertFalse(Feenvolk.anheuerbar(boot), "nur einer, und das Boot ist voll");
            boot.setDeltaMovement(0.2, 0, 0);
            h.assertTrue(k.schiebe(boot) && boot.getDeltaMovement().x > 0.2, "schiebt das Boot: " + boot.getDeltaMovement());
            k.klopfe();
            h.assertTrue(!k.isInvisible() && k.sichtbar() > 0, "zeigt sich beim Klopfen");
            k.gesehen(s);
            h.assertTrue(s.hasEffect(MobEffects.UNLUCK) && k.isRemoved(), "Pech, und er geht von Bord");
            s.stopRiding();
            boot.discard();
            weg(h, s);
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void elfentanzZiehtHineinUndWirdGerettet(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 90, Blocks.GRASS_BLOCK, 6, 4, true);
        sobaldGeladen(h, p, 10, () -> {
            final var l = h.getLevel();
            final Elfentanz ring = Feenvolk.rufeElfentanz(l, p);
            h.assertTrue(ring != null, "Ring erscheint");
            ring.setPersistenceRequired();
            final ServerPlayer s = ueberlebender(h, p.east());
            final ServerPlayer retter = ueberlebender(h, p.east(6));
            h.startSequence().thenWaitUntil(() -> h.assertTrue(Reigen.getanzt(s) > 20, "tanzt im Reigen")).thenExecute(() -> {
                final double r = Math.hypot(s.getX() - ring.getX(), s.getZ() - ring.getZ());
                h.assertTrue(Math.abs(r - Reigen.RADIUS) < 0.3, "dreht sich im Kreis: " + r);
                final float leben = s.getHealth();
                s.hurt(l.damageSources().generic(), 5f);
                h.assertTrue(s.getHealth() == leben, "unverwundbar beim Tanz");
                h.assertFalse(Reigen.tanzt(retter), "wer draussen steht, tanzt nicht");
                retter.interactOn(s, InteractionHand.MAIN_HAND);
                h.assertFalse(Reigen.tanzt(s), "herausgezogen");
                h.assertTrue(s.getFoodData().getFoodLevel() == 20, "ohne Verlust");
                h.assertTrue(Math.hypot(s.getX() - ring.getX(), s.getZ() - ring.getZ()) > Elfentanz.RING, "steht ausserhalb");
                h.assertTrue(ring.isRemoved(), "letzter Taenzer fort, der Ring vergeht");
                weg(h, s);
                weg(h, retter);
                abbauen(h, p, 6, 4);
            }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void elfentanzKostetZeitUndSchenkt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 106, Blocks.GRASS_BLOCK, 6, 4, true);
        sobaldGeladen(h, p, 10, () -> {
            final var l = h.getLevel();
            final BlockPos bett = p.west(5);
            l.setBlockAndUpdate(bett.below(), Blocks.FARMLAND.defaultBlockState());
            l.setBlockAndUpdate(bett, Blocks.WHEAT.defaultBlockState());
            final Elfentanz ring = Feenvolk.rufeElfentanz(l, p);
            ring.setPersistenceRequired();
            final ServerPlayer s = ueberlebender(h, p);
            s.setRespawnPosition(l.dimension(), bett, 0, true, false);
            s.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.MOVEMENT_SPEED, 2000));
            h.startSequence().thenWaitUntil(() -> h.assertTrue(Reigen.tanzt(s), "tanzt")).thenExecute(() -> {
                Reigen.ende(s, null);
                h.assertTrue(s.getFoodData().getFoodLevel() == 0 && s.getActiveEffects().isEmpty(), "Hunger leer, Effekte vorbei");
                h.assertTrue(((CropBlock) Blocks.WHEAT).isMaxAge(l.getBlockState(bett)), "Feld am Bett gereift");
                h.assertTrue(s.getInventory().hasAnyMatching(i -> i.is(FremdeItems.FEENSTAUB.get())), "Geschenk der Elfen");
                h.assertTrue(ring.isRemoved(), "Ring vergeht");
                weg(h, s);
                abbauen(h, p, 6, 4);
            }).thenSucceed();
        });
    }
}
