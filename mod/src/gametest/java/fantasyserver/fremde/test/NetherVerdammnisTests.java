package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Namenloser;
import fantasyserver.fremde.entity.Versunkener;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.Stimme;
import fantasyserver.fremde.inhalt.StimmenglasBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 10b, Schritt 2: Versunkener und Namenloser (docs/fremde/16-welle10b-nether.md, Abschnitt 2). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NetherVerdammnisTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 14;
    private static final int HOCH = 8;

    private NetherVerdammnisTests()
    {
    }

    private static int kugeln(final GameTestHelper h, final BlockPos p)
    {
        return TestHilfe.erfahrung(h, p, R);
    }

    private static boolean liegt(final GameTestHelper h, final BlockPos p, final net.minecraft.world.item.Item was)
    {
        return !h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(R), i -> i.getItem().is(was)).isEmpty();
    }

    /** Liegt still da, bis jemand nahe kommt, graebt sich dann hervor und trifft mit Ansage. */
    @GameTest(template = TEMPLATE, batch = "nether_tief_a", timeoutTicks = 1200)
    public static void versunkenerLauertUndTrifft(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final Versunkener v = setze(h, FremdeEntities.VERSUNKENER.get(), p.offset(-6, 0, 0));
            final float hoch = v.getBbHeight();
            v.lauere();
            h.assertTrue(v.getBbHeight() < hoch / 2, "eingesunken ist er niedrig: " + v.getBbHeight());
            final ServerPlayer s = ueberlebender(h, p.offset(6, 0, 0));
            h.startSequence().thenExecuteFor(80, () -> h.assertTrue(v.lauert() && v.getTarget() == null, "auf 12 Bloecke liegt er still"))
                    .thenExecute(() -> s.setPos(p.getX() + 1.5, p.getY(), p.getZ() + 0.5))
                    .thenWaitUntil(() -> h.assertTrue(!v.lauert() && v.getTarget() == s && v.getBbHeight() == hoch, "graebt sich hervor"))
                    .thenWaitUntil(() -> h.assertTrue(v.holtAus() && s.getHealth() == s.getMaxHealth(), "kommt heran und holt aus, ohne zu treffen"))
                    .thenWaitUntil(() -> h.assertTrue(s.getHealth() < s.getMaxHealth() && !v.fest(), "der Hieb trifft"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, R, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Trifft nur nach vorn. Ein Fehlschlag haelt ihn fest, und dann nimmt er doppelten Schaden. */
    @GameTest(template = TEMPLATE, batch = "nether_tief_b", timeoutTicks = 600)
    public static void versunkenerStecktFest(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final Versunkener v = starr(h, FremdeEntities.VERSUNKENER.get(), p);
            v.setYRot(0);   // Blick nach Sueden (+z)
            final LivingEntity vorn = starr(h, EntityType.COW, p.offset(0, 0, 3));
            final LivingEntity hinten = starr(h, EntityType.COW, p.offset(0, 0, -3));
            final LivingEntity fern = starr(h, EntityType.COW, p.offset(0, 0, 6));
            h.assertTrue(v.schlage() == 1 && vorn.getHealth() < vorn.getMaxHealth() && hinten.getHealth() == hinten.getMaxHealth() && fern.getHealth() == fern.getMaxHealth(), "nur nach vorn");
            h.assertFalse(v.fest(), "ein Treffer haelt ihn nicht fest");
            v.hurt(h.getLevel().damageSources().mobAttack(hinten), 6);
            final float sonst = v.getMaxHealth() - v.getHealth();
            vorn.discard();
            h.runAfterDelay(2, () -> {
                h.assertTrue(v.schlage() == 0 && v.fest(), "daneben: steckt fest");
                v.setHealth(v.getMaxHealth());
                v.invulnerableTime = 0;
                v.hurt(h.getLevel().damageSources().mobAttack(hinten), 6);
                final float fest = v.getMaxHealth() - v.getHealth();
                h.assertTrue(sonst > 0 && fest >= 2 * sonst - 0.01, "doppelter Schaden: " + fest + " statt " + sonst);
                v.setNoAi(false);
                h.startSequence().thenExecuteAfter(Versunkener.STECKEN - 5, () -> h.assertTrue(v.fest(), "zwei Sekunden lang"))
                        .thenWaitUntil(() -> h.assertFalse(v.fest(), "kommt wieder frei"))
                        .thenExecute(() -> {
                            abbauen(h, p, R, HOCH);
                            h.succeed();
                        });
            });
        });
    }

    /** Die Zusage an die Spieler: Auf gebauten Boden kommt er nicht, auch nicht geschoben, und er gibt auf. */
    @GameTest(template = TEMPLATE, batch = "nether_tief_c", timeoutTicks = 1600)
    public static void versunkenerBleibtAufNatuerlichemBoden(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, R, HOCH, true);
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(2, -1, 1 - R), p.offset(R - 1, -1, R - 1)))
        {
            h.getLevel().setBlock(q, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 2);
        }
        sobaldGeladen(h, p, R, () -> {
            final Versunkener v = setze(h, FremdeEntities.VERSUNKENER.get(), p.offset(-5, 0, 0));
            final ServerPlayer s = ueberlebender(h, p.offset(0, 0, 0));
            final boolean[] ende = {false};
            h.onEachTick(() -> h.assertTrue(ende[0] || v.getX() < p.getX() + 2, "verlaesst natuerlichen Boden: " + (v.getX() - p.getX())));
            h.startSequence().thenWaitUntil(() -> h.assertTrue(v.getTarget() == s, "greift auf natuerlichem Boden an"))
                    .thenExecute(() -> {
                        s.setPos(p.getX() + 8.5, p.getY(), p.getZ() + 0.5);
                        h.assertFalse(v.weckt(s), "auf Gebautem weckt ihn niemand");
                    })
                    .thenWaitUntil(() -> h.assertTrue(v.getTarget() == null, "gibt auf"))
                    .thenExecuteFor(60, () -> h.assertTrue(v.getTarget() == null, "und faengt nicht wieder an"))
                    .thenExecuteFor(60, () -> v.setDeltaMovement(0.6, v.getDeltaMovement().y, 0))
                    .thenExecute(() -> {
                        ende[0] = true;
                        weg(h, s);
                        abbauen(h, p, R, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Kommt nur, solange man nicht hinsieht. Nimmt Erfahrung und gibt sie im Tod zurueck. */
    @GameTest(template = TEMPLATE, batch = "nether_tief_d", timeoutTicks = 1600)
    public static void namenloserKommtVonHinten(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final ServerPlayer s = ueberlebender(h, p.offset(6, 0, 0));
            s.setYRot(90);   // Blick nach Westen, zu ihm hin
            s.giveExperiencePoints(300);
            final Namenloser n = setze(h, FremdeEntities.NAMENLOSER.get(), p.offset(-6, 0, 0));
            final Vec3[] ort = {null};
            h.startSequence().thenWaitUntil(() -> h.assertTrue(n.getTarget() == s && n.gebannt(), "der Blick haelt ihn auf"))
                    .thenExecuteAfter(15, () -> ort[0] = n.position())
                    .thenExecuteFor(60, () -> h.assertTrue(n.position().distanceTo(ort[0]) < 0.3, "steht still, solange man hinsieht"))
                    .thenExecute(() -> s.setYRot(-90))
                    .thenWaitUntil(() -> h.assertTrue(n.position().distanceTo(ort[0]) > 4, "kommt, wenn man wegsieht"))
                    .thenWaitUntil(() -> h.assertTrue(n.geliehen() > 0 && s.totalExperience == 300 - n.geliehen(), "nimmt Erfahrung: " + n.geliehen()))
                    .thenExecute(() -> {
                        final int genommen = n.geliehen();
                        weg(h, s);
                        n.kill();
                        h.assertTrue(n.geliehen() == 0 && kugeln(h, p) == genommen, "gibt alles zurueck: " + kugeln(h, p) + " statt " + genommen);
                        abbauen(h, p, R, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Ein beschriftetes Namensschild: verneigt sich, nimmt keinen Schaden mehr, laesst alles zurueck und geht. */
    @GameTest(template = TEMPLATE, batch = "nether_tief_e", timeoutTicks = 600)
    public static void namenloserErinnertSich(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final ServerPlayer s = ueberlebender(h, p.offset(2, 0, 0));
            s.giveExperiencePoints(300);
            final Namenloser n = setze(h, FremdeEntities.NAMENLOSER.get(), p);
            n.nimm(s);
            final int genommen = n.geliehen();
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NAME_TAG));
            s.interactOn(n, InteractionHand.MAIN_HAND);
            h.assertTrue(!n.erinnertSich() && s.getMainHandItem().getCount() == 1, "ein leeres Schild hilft nicht");
            final ItemStack schild = new ItemStack(Items.NAME_TAG, 2);
            schild.set(DataComponents.CUSTOM_NAME, Component.literal("Testname"));
            s.setItemInHand(InteractionHand.MAIN_HAND, schild);
            s.interactOn(n, InteractionHand.MAIN_HAND);
            h.assertTrue(n.erinnertSich() && n.getTarget() == null && s.getMainHandItem().getCount() == 1, "erinnert sich, ein Schild ist weg");
            h.assertFalse(n.hurt(h.getLevel().damageSources().playerAttack(s), 5), "wer sich verneigt, ist sicher");
            h.startSequence().thenExecuteFor(40, () -> h.assertTrue(n.isAlive() && n.getTarget() == null, "verneigt sich"))
                    .thenWaitUntil(() -> h.assertTrue(n.isRemoved(), "geht"))
                    .thenExecute(() -> {
                        h.assertTrue(genommen > 0 && s.totalExperience + kugeln(h, p) == 300, "Erfahrung zurueck: " + s.totalExperience + " + " + kugeln(h, p));
                        h.assertTrue(liegt(h, p, FremdeItems.GELIEHENE_STIMME.get()) || s.getInventory().countItem(FremdeItems.GELIEHENE_STIMME.get()) > 0, "die Stimme bleibt");
                        weg(h, s);
                        abbauen(h, p, R, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Zieht einmal aus der Lava zurueck an die letzte sichere Stelle, ohne Anker nicht, mit Feuerschutz nicht. */
    @GameTest(template = TEMPLATE, batch = "nether_tief_f", timeoutTicks = 600)
    public static void rettungsankerZiehtAusDerLava(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 8, 5, true);
        final BlockPos lava = p.offset(4, 0, 0);
        h.getLevel().setBlock(lava, Blocks.LAVA.defaultBlockState(), 2);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.offset(-4, 0, 0));
            final Vec3 fest = s.position();
            s.setOnGround(true);
            s.getInventory().add(new ItemStack(Ausruestung.RETTUNGSANKER.get()));
            h.startSequence().thenExecuteFor(70, () -> {
                s.setOnGround(true);
                s.doTick();
            }).thenExecute(() -> {
                s.setOnGround(false);
                s.setPos(Vec3.atBottomCenterOf(lava));
                s.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.FIRE_RESISTANCE, 5));
                s.doTick();
                h.assertTrue(s.isInLava() && s.getInventory().countItem(Ausruestung.RETTUNGSANKER.get()) == 1, "mit Feuerschutz haelt er still");
                s.removeAllEffects();
            }).thenExecuteAfter(1, () -> {
                s.doTick();
                h.assertTrue(s.position().distanceTo(fest) < 0.1, "zurueck auf festem Boden: " + s.position().subtract(fest));
                h.assertTrue(s.hasEffect(MobEffects.FIRE_RESISTANCE) && !s.isOnFire() && s.getInventory().countItem(Ausruestung.RETTUNGSANKER.get()) == 0, "geloescht, Anker verbraucht");
                s.removeAllEffects();
                s.setPos(Vec3.atBottomCenterOf(lava));
                s.doTick();
                h.assertTrue(s.position().distanceTo(fest) > 5, "nur einmal");
                weg(h, s);
                h.getLevel().setBlock(lava, Blocks.AIR.defaultBlockState(), 2);
                abbauen(h, p, 8, 5);
                h.succeed();
            });
        });
    }

    /** Merkt sich einen Ruf, behaelt ihn beim Setzen und Abbauen und gibt ihn auf Klick und Redstone wieder. */
    @GameTest(template = TEMPLATE, batch = "nether_tief_g", timeoutTicks = 400)
    public static void stimmenglasMerktSichDenRuf(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 5, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final var schaf = starr(h, EntityType.SHEEP, p.offset(2, 0, 0));
            final var creeper = starr(h, EntityType.CREEPER, p.offset(-2, 0, 0));
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FremdeItems.STIMMENGLAS_ITEM.get()));
            s.interactOn(creeper, InteractionHand.MAIN_HAND);
            h.assertFalse(s.getMainHandItem().has(Stimme.STIMME.get()), "ein Creeper hat keine Stimme");
            s.interactOn(schaf, InteractionHand.MAIN_HAND);
            final Stimme ruf = s.getMainHandItem().get(Stimme.STIMME.get());
            h.assertTrue(ruf != null && ruf.klang().getPath().equals("entity.sheep.ambient"), "das Schaf schon: " + ruf);
            final BlockPos g = p.offset(0, 0, 2);
            final ItemStack hand = s.getMainHandItem();
            hand.useOn(new net.minecraft.world.item.context.UseOnContext(s, InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(g.below()).add(0, 0.5, 0), net.minecraft.core.Direction.UP, g.below(), false)));
            h.assertTrue(h.getLevel().getBlockEntity(g) instanceof StimmenglasBlockEntity be && ruf.equals(be.stimme()), "gesetzt kennt es den Ruf noch");
            final StimmenglasBlockEntity be = (StimmenglasBlockEntity) h.getLevel().getBlockEntity(g);
            h.getLevel().setBlockAndUpdate(g.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            h.assertFalse(be.spiele(), "Redstone hat es gerade ausgeloest");
            h.runAfterDelay(StimmenglasBlockEntity.PAUSE + 2, () -> {
                h.assertTrue(be.spiele(), "und nach der Pause geht es wieder");
                schaf.discard();
                creeper.discard();
                s.getInventory().clearContent();
                s.gameMode.destroyBlock(g);
                final var liegt = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(g).inflate(2));
                h.assertTrue(liegt.size() == 1 && ruf.equals(liegt.getFirst().getItem().get(Stimme.STIMME.get())), "abgebaut behaelt es den Ruf: " + h.getLevel().getEntities(s, new AABB(g).inflate(8)) + ", Block " + h.getLevel().getBlockState(g));
                weg(h, s);
                abbauen(h, p, 5, 4);
                h.succeed();
            });
        });
    }
}
