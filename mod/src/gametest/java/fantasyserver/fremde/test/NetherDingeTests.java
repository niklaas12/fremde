package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.ausruestung.Wurzelpfeife;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumDaten;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Kettenhund;
import fantasyserver.fremde.inhalt.FalterlaterneBlock;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.kreativer;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 10a, Schritt 6: Gegenstaende aus dem Nether und die Buchseite (docs/fremde/15-welle10a-nether.md, Abschnitte 6 und 7). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NetherDingeTests
{
    private static final String TEMPLATE = "leer";
    private static final int HOCH = 6;
    /** So lange (Ticks) ist ein frisch gespawnter Spieler unverwundbar. */
    private static final int FRISCH = 65;

    private NetherDingeTests()
    {
    }

    private static long liegen(final GameTestHelper h, final BlockPos p, final Item was)
    {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(10), i -> i.getItem().is(was)).size();
    }

    /** Aschentreter: Magma und Lagerfeuer nicht, gewoehnliches Feuer schon. */
    @GameTest(template = TEMPLATE, batch = "nether_dinge_a", timeoutTicks = 600)
    public static void aschentreterGehenUeberMagma(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 4, HOCH, true);
        sobaldGeladen(h, p, 4, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final var quellen = h.getLevel().damageSources();
            h.startSequence().thenIdle(FRISCH).thenExecute(() -> {
                s.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ausruestung.ASCHENTRETER.get()));
                h.assertFalse(s.hurt(quellen.hotFloor(), 1), "Magma");
                h.assertFalse(s.hurt(quellen.campfire(), 1), "Lagerfeuer");
                h.assertTrue(s.hurt(quellen.inFire(), 1), "Feuer brennt weiter");
                s.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
                s.invulnerableTime = 0;
                h.assertTrue(s.hurt(quellen.hotFloor(), 2), "ohne Stiefel");
                weg(h, s);
                abbauen(h, p, 4, HOCH);
                h.succeed();
            });
        });
    }

    /** Krustenschild: Wer in den erhobenen Schild schlaegt, brennt. Gesenkt nicht. */
    @GameTest(template = TEMPLATE, batch = "nether_dinge_b", timeoutTicks = 600)
    public static void krustenschildVerbrenntAngreifer(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 4, HOCH, true);
        sobaldGeladen(h, p, 4, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            s.setYRot(0);
            s.setXRot(0);
            s.yHeadRot = 0;
            final Husk husk = starr(h, EntityType.HUSK, p.south(2));
            final var schlag = h.getLevel().damageSources().mobAttack(husk);
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Ausruestung.KRUSTENSCHILD.get()));
            h.startSequence().thenIdle(FRISCH).thenExecute(() -> {
                h.assertTrue(s.hurt(schlag, 2) && !husk.isOnFire(), "gesenkt schuetzt er nicht");
                s.invulnerableTime = 0;
                s.startUsingItem(InteractionHand.OFF_HAND);
            }).thenExecuteFor(10, s::doTick).thenExecute(() -> {
                h.assertTrue(s.isBlocking(), "blockt");
                final float vorher = s.getHealth();
                s.invulnerableTime = 0;
                s.hurt(schlag, 2);
                h.assertTrue(s.getHealth() == vorher && husk.isOnFire(), "geblockt, Angreifer brennt");
                weg(h, s);
                abbauen(h, p, 4, HOCH);
                h.succeed();
            });
        });
    }

    /** Pechpfeil: Der Getroffene kommt kaum voran. Mehr Schaden macht er nicht. */
    @GameTest(template = TEMPLATE, batch = "nether_dinge_c", timeoutTicks = 600)
    public static void pechpfeilKlebtFest(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 5, HOCH, true);
        sobaldGeladen(h, p, 5, () -> {
            final Husk husk = starr(h, EntityType.HUSK, p.south(3));
            final var pfeil = Ausruestung.PECHPFEIL.get().asProjectile(h.getLevel(), p.getCenter().add(0, 0.7, 0), new ItemStack(Ausruestung.PECHPFEIL.get()), net.minecraft.core.Direction.SOUTH);
            pfeil.setDeltaMovement(0, 0, 1);
            h.getLevel().addFreshEntity(pfeil);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "getroffen")).thenExecute(() -> {
                final var e = husk.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
                h.assertTrue(e.getDuration() <= 60 && e.getDuration() > 40 && husk.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) < 0.05, "3 Sekunden, fast fest");
                abbauen(h, p, 5, HOCH);
                h.succeed();
            });
        });
    }

    /** Kettenleine: reisst auch weit weg nicht, und beim Abnehmen faellt sie selbst, keine gewoehnliche Leine. Die gewoehnliche bleibt, wie sie ist. */
    @GameTest(template = TEMPLATE, batch = "nether_dinge_d", timeoutTicks = 800)
    public static void kettenleineReisstNicht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 16, HOCH, true);
        sobaldGeladen(h, p, 16, () -> {
            final Pig tier = setze(h, EntityType.PIG, p.west(14));
            tier.setPersistenceRequired();
            final ServerPlayer s = ueberlebender(h, p.west(13));
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ausruestung.KETTENLEINE.get()));
            s.interactOn(tier, InteractionHand.MAIN_HAND);
            h.assertTrue(tier.getLeashHolder() == s && s.getMainHandItem().isEmpty(), "angeleint");
            s.setPos(p.east(13).getBottomCenter());
            h.startSequence().thenIdle(20).thenExecute(() -> {
                h.assertTrue(tier.getLeashHolder() == s, "haelt nach 26 Bloecken");
                h.assertTrue(tier.distanceTo(s) < 10, "herangeholt: " + tier.distanceTo(s));
                tier.setPos(s.position().add(-2, 0, 0));
                s.interactOn(tier, InteractionHand.MAIN_HAND);
                h.assertFalse(tier.isLeashed(), "abgenommen");
                h.assertTrue(liegen(h, tier.blockPosition(), Ausruestung.KETTENLEINE.get()) == 1 && liegen(h, tier.blockPosition(), Items.LEAD) == 0, "die Kettenleine faellt");
                s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEAD));
                s.interactOn(tier, InteractionHand.MAIN_HAND);
                h.assertTrue(tier.getLeashHolder() == s, "gewoehnliche Leine");
                s.interactOn(tier, InteractionHand.MAIN_HAND);
                h.assertTrue(liegen(h, tier.blockPosition(), Ausruestung.KETTENLEINE.get()) == 1 && liegen(h, tier.blockPosition(), Items.LEAD) == 1, "wird keine Kettenleine");
                s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ausruestung.KETTENLEINE.get()));
                s.interactOn(tier, InteractionHand.MAIN_HAND);
                tier.kill();
            }).thenWaitUntil(() -> h.assertTrue(liegen(h, tier.blockPosition(), Ausruestung.KETTENLEINE.get()) == 2, "auch beim Tod")).thenExecute(() -> {
                weg(h, s);
                abbauen(h, p, 16, HOCH);
                h.succeed();
            });
        });
    }

    /** Wurzelpfeife: Der Feind laesst von seinem Ziel ab und geht zur Stelle. Danach ist er wieder er selbst, und wer ihn schlaegt, den beachtet er. */
    @GameTest(template = TEMPLATE, batch = "nether_dinge_e", timeoutTicks = 1200)
    public static void wurzelpfeifeLockt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 9, HOCH, true);
        sobaldGeladen(h, p, 9, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(7));
            final Husk husk = setze(h, EntityType.HUSK, p);
            husk.setPersistenceRequired();
            husk.setTarget(s);
            final Pig schwein = starr(h, EntityType.PIG, p.south(2));
            final Vec3 ort = p.east(7).getBottomCenter();
            h.assertTrue(Wurzelpfeife.rufen(h.getLevel(), ort).equals(List.of(husk)) && !Wurzelpfeife.gelockt(schwein), "nur Feindliche hoeren hin");
            h.assertTrue(husk.getTarget() == null, "laesst ab");
            h.startSequence().thenWaitUntil(() -> h.assertTrue(husk.position().distanceTo(ort) < 3 && husk.getTarget() == null, "geht hin"))
                    .thenWaitUntil(() -> h.assertFalse(Wurzelpfeife.gelockt(husk), "nach 6 Sekunden vorbei"))
                    .thenExecute(() -> {
                        Wurzelpfeife.rufen(h.getLevel(), ort);
                        husk.setTarget(s);
                        h.assertTrue(husk.getTarget() == null, "gelockt greift er nicht an");
                    }).thenIdle(5).thenExecute(() -> husk.hurt(h.getLevel().damageSources().playerAttack(s), 1))
                    .thenWaitUntil(() -> h.assertTrue(husk.getTarget() == s && !Wurzelpfeife.gelockt(husk), "geschlagen wehrt er sich")).thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 9, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Falterlaterne: voll hell, flackert bei Gefahr, danach wieder hell. Nie so dunkel, dass im Zimmer etwas spawnt. */
    @GameTest(template = TEMPLATE, batch = "nether_dinge_f", timeoutTicks = 1200)
    public static void falterlaterneWarnt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.STONE, 6, HOCH, true);
        sobaldGeladen(h, p, 6, () -> {
            final BlockPos ort = p.above();
            h.getLevel().setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
            h.getLevel().setBlockAndUpdate(ort, FremdeItems.FALTERLATERNE.get().defaultBlockState());
            h.assertTrue(h.getLevel().getBlockState(ort).getLightEmission() == 15, "ruhig: 15");
            FremdeItems.FALTERLATERNE.get().getStateDefinition().getPossibleStates().forEach(z -> h.assertTrue(z.getLightEmission() >= 10, "zu dunkel: " + z));
            setze(h, EntityType.PIG, p.east(3)).setPersistenceRequired();
            final Husk[] husk = new Husk[1];
            h.startSequence().thenExecuteFor(50, () -> h.assertTrue(unruhe(h, ort) == 0, "ein Schwein ist keine Gefahr"))
                    .thenExecute(() -> {
                        husk[0] = starr(h, EntityType.HUSK, p.east(4));
                        husk[0].setPersistenceRequired();
                    }).thenWaitUntil(() -> h.assertTrue(unruhe(h, ort) == 1, "flackert"))
                    .thenWaitUntil(() -> h.assertTrue(unruhe(h, ort) == 2, "flackert"))
                    .thenExecute(() -> husk[0].discard())
                    .thenWaitUntil(() -> h.assertTrue(unruhe(h, ort) == 0, "wieder ruhig")).thenExecute(() -> {
                        abbauen(h, p, 6, HOCH);
                        h.succeed();
                    });
        });
    }

    private static int unruhe(final GameTestHelper h, final BlockPos ort)
    {
        return h.getLevel().getBlockState(ort).getValue(FalterlaterneBlock.UNRUHE);
    }

    /** Bussstein: Wer ihn traegt und rennt, wird nicht gejagt. Wer zuschlaegt, schon. */
    @GameTest(template = TEMPLATE, batch = "nether_dinge_g", timeoutTicks = 1200)
    public static void busssteinSchuetztVorKettenhunden(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 8, HOCH, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(5));
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(FremdeItems.BUSSSTEIN.get()));
            final Kettenhund hund = setze(h, FremdeEntities.KETTENHUND.get(), p.east(2));
            hund.setPersistenceRequired();
            h.startSequence().thenExecuteFor(160, () -> {
                s.setSprinting(true);
                h.assertTrue(s.getHealth() == s.getMaxHealth(), "der Traeger wird gejagt");
            }).thenExecute(() -> hund.hurt(h.getLevel().damageSources().playerAttack(s), 1))
                    .thenWaitUntil(() -> h.assertTrue(s.getHealth() < s.getMaxHealth(), "wer zuschlaegt, wird angegriffen")).thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 8, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Im Buch: Ringname des Nethers statt einer Zahl, und die Herkunft, sobald beide Arten beobachtet sind. */
    @GameTest(template = TEMPLATE, batch = "nether_dinge_h")
    public static void buchNenntRingUndHerkunft(final GameTestHelper h)
    {
        final ServerPlayer s = kreativer(h);
        final BestiariumDaten.Seite fremd = seite(s, "russbock");
        h.assertTrue(fremd.ringName().equals("ring.fremde.nether.1") && fremd.herkunft().isEmpty(), "unbekannt: " + fremd.ringName() + " " + fremd.herkunft());
        h.assertTrue(seite(s, "moosbock").ringName().isEmpty(), "Oberwelt behaelt die Zahl");
        Bestiarium.hebe(s, fantasyserver.fremde.wesen.WesenRegister.get(Fremde.id("russbock")), BestiariumWissen.BEOBACHTET);
        h.assertTrue(seite(s, "russbock").herkunft().isEmpty(), "der Moosbock fehlt noch");
        Bestiarium.hebe(s, fantasyserver.fremde.wesen.WesenRegister.get(Fremde.id("moosbock")), BestiariumWissen.BEOBACHTET);
        h.assertTrue(seite(s, "russbock").herkunft().equals("entity.fremde.moosbock"), "beide beobachtet: " + seite(s, "russbock").herkunft());
        final var buf = io.netty.buffer.Unpooled.buffer();
        BestiariumDaten.Seite.CODEC.encode(buf, seite(s, "russbock"));
        h.assertTrue(BestiariumDaten.Seite.CODEC.decode(buf).equals(seite(s, "russbock")), "kommt beim Client so an");
        weg(h, s);
        h.succeed();
    }

    private static BestiariumDaten.Seite seite(final ServerPlayer s, final String name)
    {
        final ResourceLocation id = Fremde.id(name);
        return Bestiarium.daten(s).seiten().stream().filter(x -> x.wesen().equals(id)).findFirst().orElseThrow();
    }
}
