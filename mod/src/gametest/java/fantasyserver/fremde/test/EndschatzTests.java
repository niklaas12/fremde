package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.AlteKelle;
import fantasyserver.fremde.ausruestung.Ankerfrucht;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.ausruestung.Blinkpfote;
import fantasyserver.fremde.ausruestung.Endschatz;
import fantasyserver.fremde.ausruestung.Sprunggallerte;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 10c: Gegenstaende aus Ring 1 und 2 des Ends (docs/fremde/19-welle10c-end.md, Abschnitt 5). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EndschatzTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 8;
    private static final int HOCH = 7;

    private EndschatzTests()
    {
    }

    private static void versuch(final GameTestHelper h, final java.util.function.BiConsumer<BlockPos, ServerPlayer> was)
    {
        final BlockPos p = plattform(h, 20, Blocks.END_STONE, R, HOCH, false);
        sobaldGeladen(h, p, R, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            s.setOnGround(true);
            was.accept(p, s);
            weg(h, s);
            abbauen(h, p, R, HOCH);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "end_schatz_a", timeoutTicks = 300)
    public static void ankerHoltAusDerLeere(final GameTestHelper h)
    {
        versuch(h, (p, s) -> {
            final int unten = h.getLevel().getMinBuildHeight();
            s.moveTo(s.getX() + 3, unten - 20, s.getZ());
            Endschatz.tick(s);
            h.assertTrue(s.getY() < unten, "ohne Anker faellt man");
            s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            final ItemStack frucht = new ItemStack(Ausruestung.ANKERFRUCHT.get(), 2);
            frucht.finishUsingItem(h.getLevel(), s);
            h.assertTrue(Ankerfrucht.verankert(s) && frucht.getCount() == 1, "verankert, eine Frucht gegessen");
            s.moveTo(s.getX() + 3, unten - 20, s.getZ());
            s.fallDistance = 90;
            Endschatz.tick(s);
            h.assertTrue(s.position().distanceTo(Vec3.atBottomCenterOf(p)) < 0.1 && s.fallDistance == 0 && !Ankerfrucht.verankert(s), "zurueck an die Stelle, einmal: " + s.position());
        });
    }

    @GameTest(template = TEMPLATE, batch = "end_schatz_b", timeoutTicks = 300)
    public static void pfoteHoltZumNachbild(final GameTestHelper h)
    {
        versuch(h, (p, s) -> {
            final ItemStack pfote = new ItemStack(Ausruestung.BLINKPFOTE.get());
            s.setItemInHand(InteractionHand.MAIN_HAND, pfote);
            pfote.use(h.getLevel(), s, InteractionHand.MAIN_HAND);
            h.assertTrue(Blinkpfote.marke(s) != null && pfote.getDamageValue() == 0, "erst bleibt nur das Nachbild");
            s.moveTo(p.getX() + 6.5, p.getY() + 3, p.getZ() + 0.5);
            pfote.use(h.getLevel(), s, InteractionHand.MAIN_HAND);
            h.assertTrue(s.position().distanceTo(Vec3.atBottomCenterOf(p)) < 0.1 && pfote.getDamageValue() == 1 && Blinkpfote.marke(s) == null, "dann zurueck");
            h.assertTrue(s.getCooldowns().isOnCooldown(pfote.getItem()), "und Pause");
            pfote.use(h.getLevel(), s, InteractionHand.MAIN_HAND);
            s.moveTo(p.getX() + 0.5 + Blinkpfote.WEIT + 5, p.getY(), p.getZ() + 0.5);
            h.assertTrue(Blinkpfote.marke(s) == null, "zu weit weg");

            final ItemStack gallerte = new ItemStack(Ausruestung.SPRUNGGALLERTE.get(), 3);
            s.setItemInHand(InteractionHand.MAIN_HAND, gallerte);
            s.fallDistance = 40;
            s.setDeltaMovement(0, -2, 0);
            gallerte.use(h.getLevel(), s, InteractionHand.MAIN_HAND);
            h.assertTrue(s.fallDistance == 0 && s.getDeltaMovement().y == Sprunggallerte.HOCH && gallerte.getCount() == 2, "Sprunggallerte macht aus dem Sturz einen Sprung");
        });
    }

    @GameTest(template = TEMPLATE, batch = "end_schatz_c", timeoutTicks = 300)
    public static void kelleSetztEineReihe(final GameTestHelper h)
    {
        versuch(h, (p, s) -> {
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ausruestung.ALTE_KELLE.get()));
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.END_STONE_BRICKS, 12));
            // Vom Rand der Insel hinaus in die Leere
            final BlockPos rand = p.offset(R, -1, 0);
            h.assertTrue(AlteKelle.setze(h.getLevel(), s, InteractionHand.OFF_HAND, rand, Direction.EAST) == 5 && s.getOffhandItem().getCount() == 7, "fuenf Bloecke verbraucht: " + s.getOffhandItem());
            for (int i = 1; i <= 6; i++)
            {
                h.assertTrue(h.getLevel().getBlockState(rand.east(i)).is(Blocks.END_STONE_BRICKS) == (i <= 5), "Stelle " + i);
            }
            h.getLevel().setBlock(p.offset(3, 2, 3), Blocks.STONE.defaultBlockState(), 2);
            h.assertTrue(AlteKelle.setze(h.getLevel(), s, InteractionHand.OFF_HAND, p.offset(3, -1, 3), Direction.UP) == 2, "vor einem Hindernis ist Schluss");
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.END_STONE_BRICKS, 3));
            h.assertTrue(AlteKelle.setze(h.getLevel(), s, InteractionHand.OFF_HAND, p.offset(-4, -1, 3), Direction.UP) == 3 && s.getOffhandItem().isEmpty(), "nur so viele, wie da sind");
            for (int i = 1; i <= 5; i++)
            {
                h.getLevel().setBlock(rand.east(i), Blocks.AIR.defaultBlockState(), 2);
            }
        });
    }

    /** Ein Geschoss, das vorbeigeht, fliegt ganz durch. Das naechste trifft. */
    @GameTest(template = TEMPLATE, batch = "end_schatz_d", timeoutTicks = 400)
    public static void ketteLaesstGeschosseVorbei(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.END_STONE, R, HOCH, false);
        sobaldGeladen(h, p, R, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Ausruestung.VERSATZKETTE.get()));
            final Arrow[] pfeil = new Arrow[1];
            h.startSequence().thenExecuteAfter(70, () -> pfeil[0] = schiesse(h, p, true)).thenExecuteAfter(12, () -> {
                h.assertTrue(pfeil[0].getX() > p.getX() + 2 && s.getHealth() == s.getMaxHealth(), "vorbei: " + (pfeil[0].getX() - p.getX()));
                pfeil[0].discard();
                pfeil[0] = schiesse(h, p, false);
            }).thenExecuteAfter(12, () -> {
                h.assertTrue(s.getHealth() < s.getMaxHealth(), "das naechste trifft");
                pfeil[0].discard();
                weg(h, s);
                abbauen(h, p, R, HOCH);
            }).thenSucceed();
        });
    }

    private static Arrow schiesse(final GameTestHelper h, final BlockPos p, final boolean vorbei)
    {
        final Arrow a = new Arrow(EntityType.ARROW, h.getLevel());
        do
        {
            a.setUUID(UUID.randomUUID());
        }
        while (Endschatz.vorbei(a) != vorbei);
        a.setPos(p.getX() - 5, p.getY() + 1.2, p.getZ() + 0.5);
        a.shoot(1, 0, 0, 1.6f, 0);
        h.getLevel().addFreshEntity(a);
        return a;
    }

    @GameTest(template = TEMPLATE, batch = "end_schatz_e", timeoutTicks = 300)
    public static void kantenbandTraegtEinStueck(final GameTestHelper h)
    {
        versuch(h, (p, s) -> {
            s.setSprinting(true);
            Endschatz.kante(s);
            s.setOnGround(false);
            s.setDeltaMovement(0.3, -0.08, 0);
            h.assertFalse(Endschatz.kante(s), "ohne Band faellt man");
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Ausruestung.KANTENBAND.get()));
            s.setOnGround(true);
            Endschatz.kante(s);
            s.setOnGround(false);
            int n = 0;
            s.fallDistance = 3;
            while (n < 100 && Endschatz.kante(s))
            {
                n++;
                h.assertTrue(s.getDeltaMovement().y == 0 && s.fallDistance == 0, "auf gleicher Hoehe");
                s.setDeltaMovement(0.3, -0.08, 0);
            }
            h.assertTrue(n == Endschatz.KANTE, "zwei Sekunden lang: " + n);
            s.setOnGround(true);
            Endschatz.kante(s);
            s.setOnGround(false);
            s.setDeltaMovement(0.3, 0.42, 0);
            h.assertFalse(Endschatz.kante(s), "wer springt, faellt wie immer");
            s.setDeltaMovement(0.3, -0.08, 0);
            h.assertFalse(Endschatz.kante(s), "auch auf dem Weg nach unten");
        });
    }

    @GameTest(template = TEMPLATE, batch = "end_schatz_f", timeoutTicks = 300)
    public static void schaleMaskeUndStaub(final GameTestHelper h)
    {
        versuch(h, (p, s) -> {
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Ausruestung.EINSIEDLERSCHALE.get()));
            s.setShiftKeyDown(true);
            s.setPose(net.minecraft.world.entity.Pose.CROUCHING);
            for (int i = 0; i <= Endschatz.STILL; i++)
            {
                h.assertFalse(Endschatz.verkrochen(s), "erst nach einer Sekunde");
                Endschatz.tick(s);
            }
            h.assertTrue(Endschatz.verkrochen(s), "still geduckt");
            final var treffer = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(s, new net.neoforged.neoforge.common.damagesource.DamageContainer(s.damageSources().generic(), 10));
            final var schlag = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(s, new net.neoforged.neoforge.common.damagesource.DamageContainer(s.damageSources().cactus(), 10));
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(schlag);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(treffer);
            h.assertTrue(Math.abs(schlag.getAmount() - 4) < 0.01 && treffer.getAmount() == 10, "60 % weniger, ausser was jede Ruestung durchdringt: " + schlag.getAmount() + ", " + treffer.getAmount());
            s.moveTo(s.getX() + 1, s.getY(), s.getZ());
            Endschatz.tick(s);
            h.assertFalse(Endschatz.verkrochen(s), "wer sich ruehrt, kommt heraus");

            s.setShiftKeyDown(false);
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Ausruestung.ABGEWANDTE_MASKE.get()));
            final var ender = net.minecraft.world.entity.EntityType.ENDERMAN.create(h.getLevel());
            h.assertTrue(net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.living.EnderManAngerEvent(ender, s)).isCanceled(), "Endermen bleiben ruhig");

            final ItemStack schwert = new ItemStack(Items.DIAMOND_SWORD);
            s.setItemInHand(InteractionHand.OFF_HAND, schwert);
            final ItemStack staub = new ItemStack(Ausruestung.VERGESSENSSTAUB.get(), 2);
            s.setItemInHand(InteractionHand.MAIN_HAND, staub);
            staub.use(h.getLevel(), s, InteractionHand.MAIN_HAND);
            h.assertTrue(staub.getCount() == 2, "ein neues Schwert hat nichts zu vergessen");
            schwert.set(net.minecraft.core.component.DataComponents.REPAIR_COST, 31);
            schwert.setDamageValue(40);
            staub.use(h.getLevel(), s, InteractionHand.MAIN_HAND);
            h.assertTrue(staub.getCount() == 1 && schwert.getOrDefault(net.minecraft.core.component.DataComponents.REPAIR_COST, 0) == 0 && schwert.getDamageValue() == 40, "nur der Amboss ist vergessen");
        });
    }
}
