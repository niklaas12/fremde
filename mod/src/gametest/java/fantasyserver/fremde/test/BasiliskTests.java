package fantasyserver.fremde.test;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.entity.Basilisk;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.inhalt.Basiliskenauge;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.function.BiConsumer;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Basilisk, Spiegelschild und Basiliskenauge (docs/fremde/12-drachen.md, Abschnitt 6). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class BasiliskTests
{
    private static final String TEMPLATE = "leer";

    /** Basilisk ohne eigenes Handeln, ein Spieler fuenf Bloecke suedlich, der ihm in die Augen sieht. */
    private static void gegenueber(final GameTestHelper h, final BiConsumer<Basilisk, ServerPlayer> test)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, 8, 5, true);
        sobaldGeladen(h, p, 10, () -> {
            final Basilisk b = starr(h, FremdeEntities.BASILISK.get(), p);
            final ServerPlayer s = ueberlebender(h, p.south(5));
            schau(s, b.getEyePosition());
            test.accept(b, s);
        });
    }

    private static void schau(final ServerPlayer s, final Vec3 ziel)
    {
        s.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, ziel);
    }

    /** Ein Schild blockt erst nach fuenf Ticks, und Testspieler ticken nicht von selbst. */
    private static void heben(final ServerPlayer s)
    {
        for (int i = 0; i < 6; i++)
        {
            s.doTick();
        }
    }

    private static void fertig(final GameTestHelper h, final ServerPlayer s)
    {
        weg(h, s);
        abbauen(h, h.absolutePos(new BlockPos(2, 0, 2)).above(12), 8, 5);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "basilisk_blick", timeoutTicks = 200)
    public static void blickLaesstErstarren(final GameTestHelper h)
    {
        gegenueber(h, (b, s) -> {
            schau(s, b.getEyePosition().add(6, 0, 0));
            h.assertTrue(b.blicke(h.getLevel()) == 0 && !s.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Wegsehen hilft");
            schau(s, b.getEyePosition());
            final double alt = Config.RUHE_SCHWELLE.get();
            Config.RUHE_SCHWELLE.set(0.0);
            try
            {
                h.assertTrue(b.blicke(h.getLevel()) == 0, "nicht an bewohnten Orten");
            }
            finally
            {
                Config.RUHE_SCHWELLE.set(alt);
            }
            h.assertTrue(b.blicke(h.getLevel()) == 1 && b.blickt(), "sein Blick trifft");
            h.assertTrue(s.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() == 3 && s.hasEffect(MobEffects.DIG_SLOWDOWN), "erstarrt");
            h.assertFalse(b.stein(), "ohne Spiegel kein Stein");
            h.getLevel().setBlock(b.blockPosition().south(2), Blocks.STONE.defaultBlockState(), 2);
            h.getLevel().setBlock(b.blockPosition().south(2).above(), Blocks.STONE.defaultBlockState(), 2);
            h.assertTrue(b.blicke(h.getLevel()) == 0, "nicht durch Waende");
            fertig(h, s);
        });
    }

    /** Ein gewoehnlicher Schild hilft nicht, der Spiegelschild macht ihn zu Stein. Er zerfaellt, und ein Auge bleibt. */
    @GameTest(template = TEMPLATE, batch = "basilisk_spiegel", timeoutTicks = 400)
    public static void spiegelVersteinert(final GameTestHelper h)
    {
        gegenueber(h, (b, s) -> {
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            s.startUsingItem(InteractionHand.OFF_HAND);
            h.startSequence().thenExecute(() -> {
                heben(s);
                h.assertTrue(s.isBlocking(), "Schild oben");
                h.assertTrue(!b.gespiegelt(s) && b.blicke(h.getLevel()) == 1, "gewoehnlicher Schild hilft nicht");
                s.removeAllEffects();
                s.stopUsingItem();
                s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Ausruestung.SPIEGELSCHILD.get()));
                s.startUsingItem(InteractionHand.OFF_HAND);
                heben(s);
                h.assertTrue(b.gespiegelt(s), "Spiegelschild oben");
                for (int i = 0; i < Basilisk.SPIEGEL_TICKS / Basilisk.BLICK_TAKT; i++)
                {
                    h.assertFalse(b.stein(), "noch nicht: " + i);
                    h.assertTrue(b.blicke(h.getLevel()) == 0, "der Traeger erstarrt nicht");
                }
                h.assertTrue(b.stein() && !s.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "zu Stein geworden");
                h.assertFalse(b.hurt(h.getLevel().damageSources().playerAttack(s), 5f), "Stein fuehlt nichts");
            }).thenWaitUntil(() -> h.assertTrue(b.isDeadOrDying() || b.isRemoved(), "zerfaellt")).thenExecute(() -> {
                h.assertFalse(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(b.blockPosition()).inflate(4),
                        e -> e.getItem().is(FremdeItems.BASILISKENAUGE.get())).isEmpty(), "ein Auge bleibt");
                fertig(h, s);
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "basilisk_auge", timeoutTicks = 200)
    public static void augeLaesstErstarren(final GameTestHelper h)
    {
        gegenueber(h, (b, s) -> {
            b.discard();
            final Pig schwein = starr(h, EntityType.PIG, s.blockPosition().north(4));
            schau(s, schwein.getBoundingBox().getCenter());
            final ItemStack auge = new ItemStack(FremdeItems.BASILISKENAUGE.get());
            s.setItemInHand(InteractionHand.MAIN_HAND, auge);
            auge.use(h.getLevel(), s, InteractionHand.MAIN_HAND);
            h.assertTrue(schwein.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && auge.getDamageValue() == 1, "Schwein erstarrt");
            h.assertTrue(s.getCooldowns().isOnCooldown(auge.getItem()), "Pause danach");
            h.assertFalse(Basiliskenauge.wirktAuf(starr(h, FremdeEntities.FEUERDRACHE.get(), s.blockPosition().north(8))), "Bosse nicht");
            h.assertFalse(Basiliskenauge.wirktAuf(s), "Spieler nicht");
            fertig(h, s);
        });
    }
}
