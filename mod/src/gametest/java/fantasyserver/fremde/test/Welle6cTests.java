package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Seehals;
import fantasyserver.fremde.entity.Tatzelwurm;
import fantasyserver.fremde.entity.Ziegensauger;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.kryptid.KadaverBlock;
import fantasyserver.fremde.kryptid.Kryptiden;
import fantasyserver.fremde.kryptid.SpurBlockEntity;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Welle 6c: Ungetueme (docs/fremde/10-kryptiden.md, Abschnitt 3.4). Einsam heisst: kein anderer Spieler im Umkreis von 32 Bloecken. Die
 * Tests liegen deshalb mindestens 40 Bloecke uebereinander.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle6cTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "welle6c";

    private static int stufe(final ServerPlayer s, final String art)
    {
        return Bestiarium.wissen(s).stufe(Fremde.id(art));
    }

    /** Klasse, Orte, und der Seehals kommt nur in der Daemmerung. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void ungetuemeGrundlagen(final GameTestHelper h)
    {
        for (final String n : List.of("tatzelwurm", "ziegensauger", "seehals"))
        {
            final WesenDefinition d = WesenRegister.get(Fremde.id(n));
            h.assertTrue(Kryptiden.kryptid(d), n + " ist ein Kryptid");
            h.assertTrue(d.pruefe().isEmpty(), n + ": " + d.pruefe());
        }
        h.assertTrue(Spawner.ortPasst(WesenRegister.get(Fremde.id("tatzelwurm")), Vorkommen.Grund.JA, Spawner.Lage.UNTERGRUND, "sommer"), "Tatzelwurm in Hoehlen");
        h.assertFalse(Spawner.ortPasst(WesenRegister.get(Fremde.id("tatzelwurm")), Vorkommen.Grund.FALSCHES_BIOM, Spawner.Lage.OBERFLAECHE, "sommer"),
                "oben nur in den Bergen");
        h.assertTrue(Spawner.ortPasst(WesenRegister.get(Fremde.id("seehals")), Vorkommen.Grund.JA, Spawner.Lage.WASSER, "sommer"), "Seehals im Wasser");
        h.assertFalse(Spawner.ortPasst(WesenRegister.get(Fremde.id("seehals")), Vorkommen.Grund.JA, Spawner.Lage.OBERFLAECHE, "sommer"), "nicht an Land");
        h.assertFalse(Spawner.uhrPasst(WesenRegister.get(Fremde.id("seehals")), 6000), "nicht mittags");
        h.assertTrue(Spawner.uhrPasst(WesenRegister.get(Fremde.id("seehals")), 12500), "abends");
        h.assertFalse(Spawner.uhrPasst(WesenRegister.get(Fremde.id("seehals")), 18000), "nicht nachts");
        h.assertTrue(Spawner.uhrPasst(WesenRegister.get(Fremde.id("seehals")), 23000), "morgens");
        h.assertTrue(Spawner.uhrPasst(WesenRegister.get(Fremde.id("tatzelwurm")), 6000), "andere Wesen unberuehrt");
        h.succeed();
    }

    /** Tatzelwurm: lauert, springt, holt Luft und haucht Gift. Wer nicht im Kegel steht, bleibt heil. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 800)
    public static void tatzelwurm(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.STONE, 18, 5, false);
        sobaldGeladen(h, p, 22, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.west(9));
            s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
            s.setHealth(400);
            final Tatzelwurm w = setze(h, FremdeEntities.TATZELWURM.get(), p.east(6));
            final Vec3 ruhe = w.position();
            final boolean[] gesprungen = new boolean[1];
            h.startSequence().thenIdle(70).thenExecute(() -> {
                h.assertTrue(w.getTarget() == null && w.position().distanceTo(ruhe) < 0.5, "lauert reglos");
                s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            }).thenWaitUntil(() -> {
                gesprungen[0] |= w.getY() > p.getY() + 0.3;
                h.assertTrue(gesprungen[0], "springt");
            }).thenWaitUntil(() -> h.assertTrue(w.haucht(), "holt Luft")).thenExecute(() -> h.assertFalse(s.hasEffect(MobEffects.POISON), "noch kein Gift"))
                    .thenWaitUntil(() -> h.assertTrue(s.hasEffect(MobEffects.POISON), "Gift")).thenExecute(() -> {
                        h.assertTrue(s.getEffect(MobEffects.POISON).getAmplifier() == 1, "Gift II");
                        h.assertTrue(s.getHealth() < 400, "gebissen");
                        s.removeAllEffects();
                        w.setNoAi(true);
                        w.setTarget(s);
                        w.moveTo(p.getX() + 2.5, p.getY(), p.getZ() + 0.5);
                        s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                        h.assertTrue(w.hauche(l, new Vec3(0, 0, 1)) == 0 && !s.hasEffect(MobEffects.POISON), "neben dem Kegel");
                        h.assertTrue(w.hauche(l, new Vec3(-1, 0, 0)) == 1 && s.hasEffect(MobEffects.POISON), "im Kegel");
                        weg(h, s);
                        abbauen(h, p, 18, 5);
                        h.succeed();
                    });
        });
    }

    /** Theriak: Braurezept, heilt Gift, haelt neues ab, andere Effekte wirken weiter. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void theriak(final GameTestHelper h)
    {
        final var brauen = h.getLevel().potionBrewing();
        final ItemStack schuppe = new ItemStack(FremdeItems.TATZELWURMSCHUPPE.get());
        final ItemStack seltsam = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
        h.assertTrue(brauen.hasMix(seltsam, schuppe), "Braurezept");
        final ItemStack trank = brauen.mix(schuppe, seltsam);
        h.assertTrue(trank.get(DataComponents.POTION_CONTENTS).is(FremdeEffekte.THERIAK), "ergibt Theriak");
        h.assertTrue(brauen.mix(new ItemStack(Items.REDSTONE), trank).get(DataComponents.POTION_CONTENTS).is(FremdeEffekte.THERIAK_LANG), "laenger");
        final BlockPos p = plattform(h, 60, Blocks.STONE, 2, 3, false);
        sobaldGeladen(h, p, 4, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            s.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
            h.assertTrue(s.hasEffect(MobEffects.POISON), "vergiftet");
            s.addEffect(new MobEffectInstance(FremdeEffekte.GIFTFEST, 200));
            h.assertFalse(s.hasEffect(MobEffects.POISON), "geheilt");
            s.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
            h.assertFalse(s.hasEffect(MobEffects.POISON), "kein neues Gift");
            s.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200));
            h.assertTrue(s.hasEffect(MobEffects.WEAKNESS), "Schwaeche wirkt weiter");
            weg(h, s);
            abbauen(h, p, 2, 3);
            h.succeed();
        });
    }

    /** Ziegensauger: wilde Tiere werden Kadaver ohne Drops, danach satt. Wer jemandem gehoert, ist sicher. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void ziegensaugerBeute(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 105, Blocks.GRASS_BLOCK, 8, 4, true);
        sobaldGeladen(h, p, 12, () -> {
            final ServerLevel l = h.getLevel();
            final Ziegensauger z = setze(h, FremdeEntities.ZIEGENSAUGER.get(), p);
            final Sheep schaf = starr(h, EntityType.SHEEP, p.east(4));
            schaf.setHealth(1f);
            final BlockPos ort = schaf.blockPosition();
            h.assertTrue(z.beute(schaf), "wildes Schaf ist Beute");
            schaf.setCustomName(Component.literal("Wolle"));
            h.assertFalse(z.beute(schaf), "mit Namen nicht");
            schaf.setCustomName(null);
            schaf.setBaby(true);
            h.assertFalse(z.beute(schaf), "Jungtiere nicht");
            schaf.setBaby(false);
            h.assertFalse(z.beute(starr(h, EntityType.CHICKEN, p.west(5))), "Huehner nicht");
            z.setHealth(10f);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(schaf.isRemoved(), "Schaf gerissen")).thenExecute(() -> {
                h.assertTrue(l.getBlockState(ort).is(FremdeItems.KADAVER.get()), "Kadaver liegt da");
                h.assertTrue(l.getBlockEntity(ort) instanceof SpurBlockEntity be && Fremde.id("ziegensauger").equals(be.art()), "verraet die Art");
                h.assertTrue(l.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(8)).isEmpty(), "keine Drops");
                h.assertTrue(z.satt() > 0 && z.getHealth() > 15f, "satt und geheilt");
                h.assertFalse(z.beute(starr(h, EntityType.SHEEP, p.west(3))), "reisst kein zweites");
                // Der Tick am Ende des Tages: mit Art vergeht er, selbst gesetzt bleibt er liegen
                final BlockPos eigener = p.north(5);
                l.setBlock(eigener, FremdeItems.KADAVER.get().defaultBlockState(), 3);
                l.getBlockState(eigener).tick(l, eigener, l.random);
                h.assertTrue(l.getBlockState(eigener).is(FremdeItems.KADAVER.get()), "selbst gesetzt bleibt");
                l.getBlockState(ort).tick(l, ort, l.random);
                h.assertTrue(l.getBlockState(ort).isAir(), "vergeht");
                h.assertFalse(KadaverBlock.lege(l, p.below(), z.getDirection(), z), "nicht in festen Bloecken");
                abbauen(h, p, 8, 4);
                h.succeed();
            });
        });
    }

    /** Ziegensauger: jagt nachts nur Einsame, Biss schwaecht, ein zweiter Spieler vertreibt ihn. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void ziegensaugerEinsam(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 150, Blocks.STONE, 12, 4, false);
        sobaldGeladen(h, p, 16, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p);
            final Ziegensauger z = starr(h, FremdeEntities.ZIEGENSAUGER.get(), p.east(8));
            final long zeit = l.getDayTime();
            l.setDayTime(6000);
            l.updateSkyBrightness();
            h.assertFalse(z.jagt(s), "tags nicht");
            l.setDayTime(18000);
            l.updateSkyBrightness();
            h.assertTrue(z.jagt(s), "nachts den Einsamen");
            final ServerPlayer zweiter = ueberlebender(h, p.north(3));
            h.assertFalse(Kryptiden.allein(s) || z.jagt(s), "zu zweit nicht");
            l.setDayTime(zeit);
            l.updateSkyBrightness();
            h.startSequence().thenIdle(65).thenExecute(() -> {
                h.assertTrue(z.doHurtTarget(s) && s.hasEffect(MobEffects.WEAKNESS), "Biss schwaecht");
                z.setNoAi(false);
                z.setTarget(s);
            }).thenWaitUntil(() -> h.assertTrue(z.getTarget() == null && z.flieht(), "laesst ab und flieht")).thenExecute(() -> {
                weg(h, s);
                weg(h, zweiter);
                abbauen(h, p, 12, 4);
                h.succeed();
            });
        });
    }

    /** Seehals: braucht viel Wasser, haelt die Wasserlinie, taucht vor Spielern ab, Fernrohr erforscht ihn. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 2400)
    public static void seehals(final GameTestHelper h)
    {
        final int r = 13;
        final BlockPos p = plattform(h, 195, Blocks.STONE, r, 4, false);
        sobaldGeladen(h, p, 48, () -> {
            final ServerLevel l = h.getLevel();
            for (int dx = -r; dx <= r; dx++)
            {
                for (int dz = -r; dz <= r; dz++)
                {
                    final boolean rand = Math.abs(dx) == r || Math.abs(dz) == r;
                    for (int dy = 0; dy <= 4; dy++)
                    {
                        l.setBlock(p.offset(dx, dy, dz), (rand ? Blocks.STONE : Blocks.WATER).defaultBlockState(), 2);
                    }
                }
            }
            final BlockPos see = p.above(4);
            final BlockPos ufer = p.offset(42, 5, 0);
            l.setBlock(ufer.below(), Blocks.STONE.defaultBlockState(), 2);
            final ServerPlayer s = ueberlebender(h, ufer);
            Bestiarium.wissen(s).leeren();
            h.assertTrue(Seehals.platz(l, see) && Seehals.spawnOrt(l, see), "genug Wasser: Platz " + Seehals.platz(l, see) + ", Spieler " + l.players().stream().map(x -> x.position().subtract(see.getCenter())).toList());
            h.assertFalse(Seehals.platz(l, see.east(6)), "zu nah am Ufer");
            h.assertFalse(Seehals.platz(l, ufer), "an Land");
            final Seehals t = setze(h, FremdeEntities.SEEHALS.get(), p.above(3));
            final Vec3 start = t.position();
            s.lookAt(EntityAnchorArgument.Anchor.EYES, t.position().add(0, 4, 0));
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPYGLASS));
            s.startUsingItem(InteractionHand.MAIN_HAND);
            Kryptiden.fernrohr(s, 1000);
            Kryptiden.fernrohr(s, 1000 + Kryptiden.FERNROHR_TICKS);
            h.assertTrue(stufe(s, "seehals") == BestiariumWissen.BEOBACHTET, "beobachtet");
            Kryptiden.fernrohr(s, 1000 + Seehals.FORSCHER_TICKS);
            h.assertTrue(stufe(s, "seehals") == BestiariumWissen.ERFORSCHT, "erforscht");
            s.stopUsingItem();
            final Seehals[] wild = new Seehals[1];
            h.startSequence().thenIdle(60).thenExecute(() -> {
                final double spiegel = Seehals.spiegel(l, t.getBlockX(), t.getY() + 1, t.getBlockZ());
                h.assertTrue(Math.abs(t.getY() + Seehals.TIEFGANG - spiegel) < 0.1, "haelt die Wasserlinie: " + t.getY() + " / " + spiegel);
                h.assertTrue(t.position().distanceTo(start) > 1 && !t.taucht(), "zieht seine Bahn");
                h.assertTrue(t.getHealth() == t.getMaxHealth() && t.getAirSupply() == t.getMaxAirSupply(), "ertrinkt nicht");
                l.setBlock(p.offset(22, 4, 0), Blocks.STONE.defaultBlockState(), 2);
                s.moveTo(p.getX() + 22.5, p.getY() + 5, p.getZ() + 0.5);
            }).thenWaitUntil(() -> h.assertTrue(t.taucht(), "taucht ab")).thenWaitUntil(() -> h.assertTrue(t.isInvisible() && t.getarnt(), "ist fort"))
                    .thenExecute(() -> {
                        s.moveTo(ufer.getX() + 0.5, ufer.getY(), ufer.getZ() + 0.5);
                        wild[0] = FremdeEntities.SEEHALS.get().create(l);
                        wild[0].moveTo(p.getX() + 0.5, p.getY() + 3, p.getZ() + 0.5);
                        l.addFreshEntity(wild[0]);
                        h.assertTrue(wild[0].hurt(l.damageSources().playerAttack(s), 1f) && wild[0].taucht(), "Treffer laesst ihn abtauchen");
                    }).thenWaitUntil(() -> h.assertTrue(wild[0].isRemoved(), "der wilde verschwindet"))
                    .thenWaitUntil(() -> h.assertTrue(!t.taucht() && !t.isInvisible(), "taucht wieder auf")).thenExecute(() -> {
                        weg(h, s);
                        l.setBlock(ufer.below(), Blocks.AIR.defaultBlockState(), 2);
                        l.setBlock(p.offset(22, 4, 0), Blocks.AIR.defaultBlockState(), 2);
                        abbauen(h, p, r, 6);
                        h.succeed();
                    });
        });
    }
}
