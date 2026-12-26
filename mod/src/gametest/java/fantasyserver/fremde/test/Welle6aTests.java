package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.Ast;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Holzweibel;
import fantasyserver.fremde.entity.Klagling;
import fantasyserver.fremde.entity.Schratzel;
import fantasyserver.fremde.entity.Waldschrat;
import fantasyserver.fremde.entity.Wolpertinger;
import fantasyserver.fremde.familie.FamilienRegister;
import fantasyserver.fremde.inhalt.Fangsack;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.Holzspaene;
import fantasyserver.fremde.inhalt.Klagtraenen;
import fantasyserver.fremde.inhalt.Verlegt;
import fantasyserver.fremde.kryptid.ErdstallFeature;
import fantasyserver.fremde.kryptid.KryptidDaten;
import fantasyserver.fremde.kryptid.Kryptiden;
import fantasyserver.fremde.kryptid.LichtnischeBlock;
import fantasyserver.fremde.kryptid.LichtnischeBlockEntity;
import fantasyserver.fremde.kryptid.SpurBlock;
import fantasyserver.fremde.kryptid.SpurBlockEntity;
import fantasyserver.fremde.welt.Spielzeit;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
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

/** Welle 6a: Kryptiden des Waldes (docs/fremde/10-kryptiden.md). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle6aTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "welle6a";

    private static int stufe(final ServerPlayer s, final String art)
    {
        return Bestiarium.wissen(s).stufe(Fremde.id(art));
    }

    /** Klasse, Familien, Varianten und der Spawnfilter fuer bewohnte Orte. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void kryptidenGrundlagen(final GameTestHelper h)
    {
        for (final String n : List.of("waldschrat", "schratzel", "holzweibel", "klagling", "wolpertinger"))
        {
            h.assertTrue(Kryptiden.kryptid(WesenRegister.get(Fremde.id(n))), n + " ist ein Kryptid");
            h.assertTrue(Kryptiden.KLASSE.equals(FamilienRegister.get(Art.get(Fremde.id(n)).familie()).klasse()), n + " Klasse");
        }
        h.assertTrue(Art.get(Fremde.id("schneeschrat")) != null && Art.get(Fremde.id("elwetritsch")) != null, "Varianten im Bestiarium");
        h.assertFalse(Kryptiden.kryptid(WesenRegister.get(Fremde.id("moosbock"))), "Moosbock ist keiner");
        h.succeed();
    }

    /** Scheu: Blick aus der Naehe scheucht, Fernrohr und Schleichen (Holzweibel) nicht. Danach verschwindet es. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void scheuUndVerschwinden(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 220, Blocks.STONE, 12, 5, false);
        sobaldGeladen(h, p, 30, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Holzweibel w = FremdeEntities.HOLZWEIBEL.get().create(h.getLevel());
            w.moveTo(p.getX() + 6.5, p.getY(), p.getZ() + 0.5, 0, 0);
            h.getLevel().addFreshEntity(w);
            s.lookAt(EntityAnchorArgument.Anchor.EYES, w.getEyePosition());
            h.assertTrue(w.angeschautVon() == s, "Blick wird bemerkt");
            s.setPose(Pose.CROUCHING);
            h.assertTrue(w.angeschautVon() == null, "wer schleicht, scheucht das Holzweibel nicht");
            s.setPose(Pose.STANDING);
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPYGLASS));
            s.startUsingItem(InteractionHand.MAIN_HAND);
            h.assertTrue(s.isScoping() && w.angeschautVon() == null, "durchs Fernrohr gesehen flieht es nicht");
            s.stopUsingItem();
            h.startSequence().thenWaitUntil(() -> h.assertTrue(w.flieht(), "flieht")).thenExecute(() -> {
                s.moveTo(p.getX() + 0.5, p.getY() + 60, p.getZ() + 0.5);
            }).thenWaitUntil(() -> h.assertTrue(!w.isAlive(), "verschwindet ungesehen")).thenExecute(() -> {
                weg(h, s);
                abbauen(h, p, 12, 5);
                h.succeed();
            });
        });
    }

    /** Fernrohr: drei Sekunden ansehen = beobachtet. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void fernrohr(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 12, 4, false);
        sobaldGeladen(h, p, 16, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            Bestiarium.wissen(s).leeren();
            final Klagling k = starr(h, FremdeEntities.KLAGLING.get(), p.east(10));
            s.lookAt(EntityAnchorArgument.Anchor.EYES, k.position().add(0, 0.4, 0));
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPYGLASS));
            s.startUsingItem(InteractionHand.MAIN_HAND);
            Kryptiden.fernrohr(s, 1000);
            h.assertTrue(stufe(s, "klagling") == BestiariumWissen.UNBEKANNT, "noch nicht");
            Kryptiden.fernrohr(s, 1000 + Kryptiden.FERNROHR_TICKS);
            h.assertTrue(stufe(s, "klagling") == BestiariumWissen.BEOBACHTET, "beobachtet");
            s.stopUsingItem();
            weg(h, s);
            abbauen(h, p, 12, 4);
            h.succeed();
        });
    }

    /** Spuren: nur auf weichem Boden, nicht dicht beieinander, Rechtsklick = gesichtet. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void spuren(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 34, Blocks.GRASS_BLOCK, 8, 4, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.west(4));
            Bestiarium.wissen(s).leeren();
            final Waldschrat w = starr(h, FremdeEntities.WALDSCHRAT.get(), p);
            h.assertTrue(Kryptiden.spur(l, w), "Spur gesetzt");
            h.assertTrue(l.getBlockState(p).is(FremdeItems.SPUR.get()) && l.getBlockState(p).getValue(SpurBlock.FORM) == SpurBlock.GROSS, "grosser Fuss");
            h.assertTrue(l.getBlockEntity(p) instanceof SpurBlockEntity be && Fremde.id("waldschrat").equals(be.art()), "Art gemerkt");
            w.moveTo(p.getX() + 2.5, p.getY(), p.getZ() + 0.5);
            h.assertFalse(Kryptiden.spur(l, w), "nicht dicht daneben");
            SpurBlock.erkenne(s, Fremde.id("waldschrat"));
            h.assertTrue(stufe(s, "waldschrat") == BestiariumWissen.GESICHTET, "gesichtet");
            l.setBlock(p.east(6).below(), Blocks.STONE.defaultBlockState(), 2);
            w.moveTo(p.getX() + 6.5, p.getY(), p.getZ() + 0.5);
            h.assertFalse(Kryptiden.spur(l, w), "nicht auf Stein");
            weg(h, s);
            abbauen(h, p, 8, 4);
            h.succeed();
        });
    }

    /** Lichtnische: Brot nur ohne Zuschauer, Gegengabe am naechsten Tag, Gunst loescht Feuer, Zorn verlegt. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void lichtnische(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 48, Blocks.NETHERRACK, 8, 4, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerLevel l = h.getLevel();
            final BlockPos n = p.above();
            l.setBlock(n, FremdeItems.LICHTNISCHE.get().defaultBlockState(), 3);
            final LichtnischeBlockEntity be = (LichtnischeBlockEntity) l.getBlockEntity(n);
            final long heute = Spielzeit.spieltag(l.getServer());
            final ServerPlayer s = ueberlebender(h, p.east(2));
            be.legeHinein(new ItemStack(Items.BREAD), s.getUUID());
            be.pruefe(l, heute);
            h.assertTrue(be.inhalt().is(Items.BREAD) && !be.genommen(), "mit Zuschauer bleibt das Brot");
            s.moveTo(p.getX() + 12.5, p.getY(), p.getZ() + 0.5);
            be.pruefe(l, heute);
            h.assertTrue(be.inhalt().isEmpty() && be.genommen(), "ohne Zuschauer genommen");
            be.pruefe(l, heute);
            h.assertTrue(be.inhalt().isEmpty(), "Gegengabe erst am naechsten Tag");
            be.pruefe(l, heute + 1);
            h.assertTrue(!be.inhalt().isEmpty() && !be.inhalt().is(Items.BREAD) && !be.genommen(), "Gegengabe: " + be.inhalt());
            final KryptidDaten d = KryptidDaten.get(l.getServer());
            h.assertFalse(Kryptiden.gunst(l, n, heute), "eine Gabe ist noch keine Gunst");
            d.gabe(l, n, heute, Kryptiden.GUNST_TAGE);
            d.gabe(l, n, heute, Kryptiden.GUNST_TAGE);
            h.assertTrue(Kryptiden.gunst(l, n, heute) && Kryptiden.feuerschutz(l, p.east(3)), "Gunst");
            l.setBlock(p.east(3), Blocks.FIRE.defaultBlockState(), 3);
            h.assertTrue(l.getBlockState(p.east(3)).is(Blocks.FIRE), "Feuer brennt");
            Kryptiden.zorn(s);
            s.getInventory().items.set(0, new ItemStack(Items.APPLE));
            h.assertTrue(s.hasEffect(FremdeEffekte.VERLEGT) && Verlegt.vertausche(s) && !s.getInventory().items.get(0).is(Items.APPLE)
                    && s.getInventory().contains(new ItemStack(Items.APPLE)), "Zorn vertauscht");
            h.startSequence().thenWaitUntil(() -> h.assertTrue(l.getBlockState(p.east(3)).isAir(), "Feuer geloescht")).thenExecute(() -> {
                d.nischeWeg(l, n);
                weg(h, s);
                abbauen(h, p, 8, 4);
                h.succeed();
            });
        });
    }

    /** Gunst im Erdstall: einmal je Spieler eine eigene Nische. Sie laesst sich ohne Zorn mitnehmen, die alte nicht. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void eigeneLichtnische(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 118, Blocks.STONE, 8, 4, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerLevel l = h.getLevel();
            final BlockPos n = p.above();
            final BlockState alt = FremdeItems.LICHTNISCHE.get().defaultBlockState();
            l.setBlock(n, alt, 3);
            final LichtnischeBlockEntity be = (LichtnischeBlockEntity) l.getBlockEntity(n);
            final ServerPlayer s = ueberlebender(h, p.east(2));
            s.moveTo(p.getX() + 12.5, p.getY(), p.getZ() + 0.5);
            final java.util.UUID geber = java.util.UUID.randomUUID();
            final long heute = Spielzeit.spieltag(l.getServer());
            for (int i = 0; i < Kryptiden.GUNST_GABEN + 1; i++)
            {
                be.legeHinein(new ItemStack(Items.BREAD), geber);
                be.pruefe(l, heute + i);
                be.pruefe(l, heute + i + 1);
                final boolean nische = be.inhalt().is(FremdeItems.LICHTNISCHE_ITEM.get());
                h.assertTrue(!be.inhalt().isEmpty() && nische == (i == Kryptiden.GUNST_GABEN - 1) && nische == be.geschenk(),
                        "Gabe " + (i + 1) + ": " + be.inhalt());
                be.nimmHeraus();
            }
            h.assertTrue(Block.getDrops(alt, l, n, be).isEmpty(), "Nische im Erdstall laesst nichts fallen");
            alt.getBlock().playerWillDestroy(l, n, alt, s);
            h.assertTrue(s.hasEffect(FremdeEffekte.VERLEGT), "Zorn");
            s.removeEffect(FremdeEffekte.VERLEGT);
            final BlockState eigen = alt.setValue(LichtnischeBlock.EIGEN, true);
            l.setBlock(n, eigen, 3);
            final List<ItemStack> drops = Block.getDrops(eigen, l, n, l.getBlockEntity(n));
            h.assertTrue(drops.size() == 1 && drops.get(0).is(FremdeItems.LICHTNISCHE_ITEM.get()), "eigene Nische: " + drops);
            eigen.getBlock().playerWillDestroy(l, n, eigen, s);
            h.assertFalse(s.hasEffect(FremdeEffekte.VERLEGT), "kein Zorn");
            KryptidDaten.get(l.getServer()).nischeWeg(l, n);
            weg(h, s);
            abbauen(h, p, 8, 4);
            h.succeed();
        });
    }

    /** Holzweibel: Spaene einmal je Tag, sie werden zu Gold. Kreuzstumpf mit der Axt. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void holzweibelUndKreuzstumpf(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 62, Blocks.DIRT, 8, 4, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.west(2));
            final KryptidDaten d = KryptidDaten.get(l.getServer());
            d.spaeneZuruecksetzen(s.getUUID());
            final Holzweibel w = starr(h, FremdeEntities.HOLZWEIBEL.get(), p);
            h.assertTrue(w.schenke(l, s), "Spaene geschenkt");
            h.assertFalse(w.schenke(l, s), "nur einmal am Tag");
            final List<ItemEntity> spaene = l.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(3), e -> e.getItem().is(FremdeItems.HOLZSPAENE.get()));
            h.assertTrue(spaene.size() == 1 && Holzspaene.spieltag(spaene.get(0).getItem()) == Spielzeit.spieltag(l.getServer()), "Spaene mit Tag");
            final ItemStack stapel = spaene.get(0).getItem().copy();
            s.getInventory().clearContent();
            Holzspaene.verwandle(s, stapel);
            final int gold = s.getInventory().countItem(Items.GOLD_NUGGET);
            h.assertTrue(stapel.isEmpty() && gold >= Holzweibel.SPAENE * Holzspaene.GOLD_MIN && gold <= Holzweibel.SPAENE * Holzspaene.GOLD_MAX, "Gold: " + gold);
            final BlockPos stamm = p.east(3);
            l.setBlock(stamm, Blocks.OAK_LOG.defaultBlockState(), 3);
            h.assertTrue(Kryptiden.kreuze(l, stamm) && l.getBlockState(stamm).is(FremdeItems.KREUZSTUMPF.get()), "drei Kreuze");
            h.assertTrue(Kryptiden.stumpfNahe(l, p) && !w.scheuJetzt(), "am Stumpf nicht scheu");
            l.setBlock(stamm.above(), Blocks.OAK_LOG.defaultBlockState(), 3);
            l.setBlock(stamm, Blocks.AIR.defaultBlockState(), 3);
            h.assertFalse(Kryptiden.stumpfNahe(l, p), "Stumpf fort");
            h.assertFalse(Kryptiden.kreuze(l, stamm.above()), "kein Stumpf: nicht auf Stein/Luft");
            d.spaeneZuruecksetzen(s.getUUID());
            weg(h, s);
            abbauen(h, p, 8, 4);
            h.succeed();
        });
    }

    /** Klagling mit der Glasflasche fangen, Klagtraenen trinken. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void klaglingFangen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 76, Blocks.STONE, 6, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            Bestiarium.wissen(s).leeren();
            final Klagling k = setze(h, FremdeEntities.KLAGLING.get(), p.east(1));
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
            s.interactOn(k, InteractionHand.MAIN_HAND);
            h.assertTrue(k.isRemoved() && s.getInventory().countItem(FremdeItems.KLAGTRAENEN.get()) == 1, "zerflossen, Traenen in der Flasche");
            h.assertTrue(stufe(s, "klagling") == BestiariumWissen.ERFORSCHT, "erforscht");
            s.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200));
            s.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200));
            Klagtraenen.klar(s);
            h.assertFalse(s.hasEffect(MobEffects.BLINDNESS) || s.hasEffect(MobEffects.CONFUSION), "sieht klar");
            weg(h, s);
            abbauen(h, p, 6, 4);
            h.succeed();
        });
    }

    /** Wolpertinger: Laterne macht ihn zutraulich, Fangsack faengt und laesst zahm frei. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void wolpertingerFangen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 90, Blocks.STONE, 6, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p);
            Bestiarium.wissen(s).leeren();
            final Wolpertinger w = setze(h, FremdeEntities.WOLPERTINGER.get(), p.east(2));
            h.assertTrue(w.scheuJetzt(), "scheu");
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.LANTERN));
            h.assertFalse(w.scheuJetzt(), "Laterne lockt");
            final ItemStack sack = Fangsack.fange(s, w, new ItemStack(FremdeItems.FANGSACK.get()));
            h.assertTrue(w.isRemoved() && sack.has(DataComponents.ENTITY_DATA), "gefangen");
            h.assertTrue(stufe(s, "wolpertinger") == BestiariumWissen.ERFORSCHT, "erforscht");
            final Entity frei = Fangsack.lasseFrei(l, sack, p.west(2));
            h.assertTrue(frei instanceof Wolpertinger f && f.zahm() && !f.scheuJetzt() && !f.wild(), "frei und zahm");
            final Wolpertinger z = (Wolpertinger) frei;
            final long heute = Spielzeit.spieltag(l.getServer());
            h.assertFalse(z.bringe(l, heute), "am ersten Tag nichts");
            h.assertTrue(z.bringe(l, heute + 1) && !z.bringe(l, heute + 1), "ein Fund je Spieltag");
            h.assertFalse(l.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(4)).isEmpty(), "Fund liegt da");
            weg(h, s);
            abbauen(h, p, 6, 4);
            h.succeed();
        });
    }

    /** Waldschrat wirft Aeste. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void waldschratWirft(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 104, Blocks.STONE, 8, 5, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(5));
            final Waldschrat w = starr(h, FremdeEntities.WALDSCHRAT.get(), p.east(3));
            w.holeAus(s);
            h.assertTrue(h.getLevel().getEntitiesOfClass(Ast.class, new AABB(p).inflate(8)).isEmpty(), "holt erst aus");
            final long los = h.getTick();
            h.startSequence().thenWaitUntil(() -> h.assertFalse(h.getLevel().getEntitiesOfClass(Ast.class, new AABB(p).inflate(8)).isEmpty(), "Ast fliegt"))
                    .thenExecute(() -> {
                        h.assertTrue(h.getTick() - los >= Waldschrat.AUSHOLEN - 1, "zu frueh: " + (h.getTick() - los));
                        weg(h, s);
                        abbauen(h, p, 8, 5);
                        h.succeed();
                    });
        });
    }

    /** Totenwache und Zorn der Schratzeln. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void schratzelTotenwache(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 120, Blocks.STONE, 6, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p);
            final int n = Kryptiden.halteWache(l, p);
            final List<Schratzel> wache = l.getEntitiesOfClass(Schratzel.class, new AABB(p).inflate(4));
            h.assertTrue(n >= 2 && wache.size() == n && wache.stream().allMatch(x -> x.totenwache() && !x.scheuJetzt()), "Totenwache: " + n);
            s.removeEffect(FremdeEffekte.VERLEGT);
            wache.get(0).hurt(l.damageSources().playerAttack(s), 100f);
            h.assertTrue(s.hasEffect(FremdeEffekte.VERLEGT), "Zorn");
            s.removeEffect(FremdeEffekte.VERLEGT);
            weg(h, s);
            abbauen(h, p, 6, 4);
            h.succeed();
        });
    }

    /** Erdstall in festem Stein: Gaenge, Treppe nach oben, Lichtnischen, Schratzeln mit Zuhause. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void erdstall(final GameTestHelper h)
    {
        // Ganz oben: Die Treppe sucht die Oberflaeche ueber die Hoehenkarte. Jede Plattform darueber (scheuUndVerschwinden auf 220) waere fuer sie die Oberflaeche.
        final BlockPos p = plattform(h, 240, Blocks.STONE, 15, 13, false);
        sobaldGeladen(h, p, 18, () -> {
            final ServerLevel l = h.getLevel();
            for (final BlockPos q : BlockPos.betweenClosed(p.offset(-15, -1, -15), p.offset(15, 11, 15)))
            {
                l.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
            }
            final List<BlockPos> gang = ErdstallFeature.baue(l, RandomSource.create(7), p.above(2), Heightmap.Types.OCEAN_FLOOR);
            h.assertTrue(gang != null && gang.size() >= 4, "Erdstall gebaut");
            h.assertTrue(gang.stream().allMatch(g -> l.getBlockState(g).isAir() && l.getBlockState(g.above()).isAir()), "Gang frei");
            int nischen = 0;
            for (final BlockPos q : BlockPos.betweenClosed(p.offset(-15, 0, -15), p.offset(15, 11, 15)))
            {
                if (l.getBlockState(q).is(FremdeItems.LICHTNISCHE.get()))
                {
                    nischen++;
                }
            }
            h.assertTrue(nischen >= 1, "Lichtnischen: " + nischen);
            ErdstallFeature.bevoelkere(l, RandomSource.create(7), gang);
            final List<Schratzel> drin = l.getEntitiesOfClass(Schratzel.class, new AABB(p).inflate(16));
            h.assertTrue(drin.size() >= 2 && drin.stream().allMatch(x -> x.zuhause() != null), "Schratzeln wohnen dort");
            abbauen(h, p, 15, 13);
            h.succeed();
        });
    }
}
