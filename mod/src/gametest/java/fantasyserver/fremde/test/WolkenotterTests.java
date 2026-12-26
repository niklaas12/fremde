package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Wolkenotter;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.spawn.Wolkenmeer;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Wolkenotter: Freundschaft und Auffangen (docs/fremde/02-wesen.md, Abschnitt "Ueber den Wolken"). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class WolkenotterTests
{
    private static final String TEMPLATE = "leer";

    private static BlockPos oben(final GameTestHelper h)
    {
        return h.absolutePos(new BlockPos(2, 0, 2)).atY(170);
    }

    private static ServerPlayer mitFisch(final GameTestHelper h, final BlockPos p)
    {
        final ServerPlayer s = ueberlebender(h, p);
        s.setNoGravity(true);
        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COD, 2));
        return s;
    }

    @GameTest(template = TEMPLATE, batch = "wolkenotter_freund", timeoutTicks = 200)
    public static void wolkenotterFuetternUndSchlagen(final GameTestHelper h)
    {
        final BlockPos p = oben(h);
        sobaldGeladen(h, p, 8, () -> {
            final WesenDefinition def = WesenRegister.get(Fremde.id("wolkenotter"));
            h.assertTrue(def.pruefe().isEmpty() && Wolkenmeer.wolkenwesen(def) && def.heimatring() == 4, "Daten: " + def.pruefe());
            final ServerPlayer s = mitFisch(h, p);
            final Wolkenotter w = starr(h, FremdeEntities.WOLKENOTTER.get(), p.east(2));
            s.fallDistance = 20;
            h.assertFalse(w.rettet(s), "Fremden hilft er nicht");
            w.mobInteract(s, InteractionHand.MAIN_HAND);
            h.assertTrue(w.istFreund(s) && s.getMainHandItem().getCount() == 1, "Ein Fisch, eine Freundschaft");
            h.assertTrue(w.rettet(s), "Dem stuerzenden Freund hilft er");
            s.fallDistance = 3;
            h.assertFalse(w.rettet(s), "Ein kleiner Sprung ist kein Absturz");

            final CompoundTag tag = new CompoundTag();
            w.addAdditionalSaveData(tag);
            final Wolkenotter zweiter = starr(h, FremdeEntities.WOLKENOTTER.get(), p.west(2));
            zweiter.readAdditionalSaveData(tag);
            h.assertTrue(zweiter.istFreund(s), "Freundschaft wird gespeichert");

            w.hurt(h.getLevel().damageSources().playerAttack(s), 1);
            h.assertFalse(w.istFreund(s), "Schlagen beendet die Freundschaft");
            w.discard();
            zweiter.discard();
            weg(h, s);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "wolkenotter_rettung", timeoutTicks = 2000)
    public static void wolkenotterFaengtSeinenFreundAuf(final GameTestHelper h)
    {
        final BlockPos p = oben(h);
        sobaldGeladen(h, p, 40, () -> {
            final ServerPlayer s = mitFisch(h, p);
            final Wolkenotter w = setze(h, FremdeEntities.WOLKENOTTER.get(), p.offset(15, 20, 0));
            w.mobInteract(s, InteractionHand.MAIN_HAND);
            // Der Testspieler bewegt sich nicht selbst: 1 Block je Tick nach unten, hoechstens 60
            final int[] tiefe = {0};
            h.onEachTick(() -> {
                if (!s.isRemoved() && !s.hasEffect(MobEffects.SLOW_FALLING) && tiefe[0] < 60)
                {
                    tiefe[0]++;
                    s.setPos(s.getX(), s.getY() - 1, s.getZ());
                    s.setOnGround(false);
                    s.fallDistance = tiefe[0];
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(s.hasEffect(MobEffects.SLOW_FALLING), "noch nicht aufgefangen")).thenExecute(() -> {
                h.assertTrue(tiefe[0] < 60, "Unterwegs aufgefangen, nach " + tiefe[0] + " Bloecken");
                h.assertTrue(s.fallDistance < 2, "Kein Fallschaden mehr");
                s.removeEffect(MobEffects.SLOW_FALLING);
                s.fallDistance = 20;
                h.assertFalse(w.rettet(s), "Danach Pause");
                w.discard();
                weg(h, s);
            }).thenSucceed();
        });
    }
}
