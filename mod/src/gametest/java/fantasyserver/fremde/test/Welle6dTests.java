package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.Bergmoench;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Ruebezahl;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.Holzspaene;
import fantasyserver.fremde.kryptid.Bergbrot;
import fantasyserver.fremde.kryptid.KryptidDaten;
import fantasyserver.fremde.selten.Selten;
import fantasyserver.fremde.selten.SeltenRegister;
import fantasyserver.fremde.spawn.Spawner;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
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

/**
 * Welle 6d: Berggeister (docs/fremde/10-kryptiden.md, Abschnitt 3.7). Der Bergmoench sieht Spieler auf 48 Bloecke: Seine Tests mit eigenem
 * Verhalten liegen in Batches fuer sich.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle6dTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "welle6d";

    private static int stufe(final ServerPlayer s, final String art)
    {
        return Bestiarium.wissen(s).stufe(Fremde.id(art));
    }

    private static int liegt(final ServerLevel l, final BlockPos p, final Item was)
    {
        return l.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(8), e -> e.getItem().is(was)).stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    /** Beide sind legendaer, der Bergmoench nur in der Tiefe. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void berggeisterGrundlagen(final GameTestHelper h)
    {
        final var biom = h.getLevel().getBiome(h.absolutePos(BlockPos.ZERO));
        final var moench = SeltenRegister.get(Fremde.id("bergmoench"));
        final var ruebe = SeltenRegister.get(Fremde.id("ruebezahl"));
        h.assertTrue(moench != null && ruebe != null, "beide im Register");
        h.assertTrue(Selten.amOrt(moench, biom, Spawner.Lage.TIEFER_UNTERGRUND) == Selten.Grund.JA, "tief unten");
        h.assertTrue(Selten.amOrt(moench, biom, Spawner.Lage.UNTERGRUND) == Selten.Grund.LAGE, "nicht in flachen Hoehlen");
        h.assertTrue(Selten.amOrt(moench, biom, Spawner.Lage.OBERFLAECHE) == Selten.Grund.LAGE, "nicht oben");
        h.assertTrue(Selten.amOrt(ruebe, biom, Spawner.Lage.TIEFER_UNTERGRUND) == Selten.Grund.LAGE, "Ruebezahl nicht unter Tage");
        h.succeed();
    }

    /** Niemand verletzt ihn. Wer es versucht, den haucht er an, nach der Pause wieder. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void bergmoenchHauch(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.STONE, 6, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(3));
            final Bergmoench m = starr(h, FremdeEntities.BERGMOENCH.get(), p.east(2));
            h.assertFalse(m.hurt(h.getLevel().damageSources().playerAttack(s), 50f), "kein Schaden");
            h.assertTrue(m.getHealth() == m.getMaxHealth(), "unversehrt");
            h.assertFalse(s.hasEffect(MobEffects.WITHER), "holt erst Luft");
            final long los = h.getTick();
            h.startSequence().thenWaitUntil(() -> h.assertTrue(s.hasEffect(MobEffects.DARKNESS) && s.hasEffect(MobEffects.WITHER), "angehaucht")).thenExecute(() -> {
                h.assertTrue(h.getTick() - los >= Bergmoench.HOLEN_TICKS - 1, "zu frueh: " + (h.getTick() - los));
                h.assertTrue(stufe(s, "bergmoench") >= BestiariumWissen.BEOBACHTET, "beobachtet");
                s.removeAllEffects();
                m.hurt(h.getLevel().damageSources().playerAttack(s), 50f);
            }).thenIdle(Bergmoench.HOLEN_TICKS + 4).thenExecute(() -> h.assertFalse(s.hasEffect(MobEffects.WITHER), "Atempause")).thenWaitUntil(() -> {
                m.hurt(h.getLevel().damageSources().playerAttack(s), 50f);
                h.assertTrue(s.hasEffect(MobEffects.WITHER), "haucht wieder");
            }).thenExecute(() -> {
                weg(h, s);
                abbauen(h, p, 6, 5);
                h.succeed();
            });
        });
    }

    /** Grubenlampe: nur im Finstern, nur ohne eigenes Licht, jedem einmal, auch nach dem Laden. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void grubenlampe(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 30, Blocks.STONE, 9, 5, true);
        sobaldGeladen(h, p, 12, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p);
            final Bergmoench m = starr(h, FremdeEntities.BERGMOENCH.get(), p.east(6));
            h.startSequence().thenWaitUntil(() -> TestHilfe.lichtDa(h, m.imFinstern(s), "finster")).thenExecute(() -> {
                s.getInventory().add(new ItemStack(Items.TORCH));
                h.assertFalse(m.imFinstern(s), "hat eine Fackel");
                s.getInventory().clearContent();
                s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.LANTERN));
                h.assertFalse(m.imFinstern(s), "Laterne in der Nebenhand");
                s.getInventory().clearContent();
                h.assertTrue(m.imFinstern(s) && m.stelleLampe(s), "stellt die Lampe hin");
                h.assertTrue(BlockPos.betweenClosedStream(p.offset(-2, -1, -2), p.offset(2, 1, 2)).filter(q -> l.getBlockState(q).is(FremdeItems.GRUBENLAMPE.get())).count() == 1,
                        "eine Lampe neben ihm");
                h.assertTrue(stufe(s, "bergmoench") == BestiariumWissen.ERFORSCHT, "erforscht");
                h.assertTrue(m.distanceTo(s) < 10, "steht bei ihm");
                h.assertFalse(m.imFinstern(s), "jedem nur einmal");
                final CompoundTag tag = new CompoundTag();
                m.addAdditionalSaveData(tag);
                final Bergmoench neu = starr(h, FremdeEntities.BERGMOENCH.get(), p.east(6));
                neu.readAdditionalSaveData(tag);
                h.assertFalse(neu.imFinstern(s), "auch nach dem Laden");
                weg(h, s);
                abbauen(h, p, 9, 5);
                h.succeed();
            });
        });
    }

    /** Pfennigbrot: ein Brot je Spieltag, am dritten Tag Erz. Ein Tag Pause faengt von vorn an. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void pfennigbrot(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 55, Blocks.STONE, 6, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.west(3));
            s.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            final KryptidDaten d = KryptidDaten.get(l.getServer());
            final int vorher = d.brotstellen().size();
            Bergbrot.merke(l, p);
            Bergbrot.merke(l, p.east(3));
            h.assertTrue(d.brotstellen().size() == vorher + 1, "eine Stelle");
            h.assertTrue(Bergbrot.nimm(l, hier(d, p), 100) == 0, "ohne Brot nichts");
            final ItemEntity brot = new ItemEntity(l, p.getX() + 2.5, p.getY(), p.getZ() + 0.5, new ItemStack(Items.BREAD, 8));
            brot.setOnGround(true);
            l.addFreshEntity(brot);
            h.assertTrue(Bergbrot.nimm(l, hier(d, p), 100) == 1 && brot.getItem().getCount() == 7, "erster Tag");
            h.assertTrue(Bergbrot.nimm(l, hier(d, p), 100) == 0 && brot.getItem().getCount() == 7, "nur eines am Tag");
            h.assertTrue(Bergbrot.nimm(l, hier(d, p), 101) == 2, "zweiter Tag");
            h.assertTrue(Bergbrot.nimm(l, hier(d, p), 103) == 1, "Tag ausgelassen: von vorn");
            h.assertTrue(Bergbrot.nimm(l, hier(d, p), 104) == 2 && liegt(l, p, Items.RAW_IRON) == 0, "noch kein Lohn");
            h.assertTrue(Bergbrot.nimm(l, hier(d, p), 105) == 3, "dritter Tag");
            final int eisen = liegt(l, p, Items.RAW_IRON);
            final int gold = liegt(l, p, Items.RAW_GOLD);
            h.assertTrue(eisen >= 12 && eisen <= 20 && gold >= 6 && gold <= 10, "Erz: " + eisen + ", " + gold);
            h.assertTrue(hier(d, p) == null, "Stelle vergessen");
            h.assertTrue(stufe(s, "bergmoench") == BestiariumWissen.ERFORSCHT, "erforscht");
            weg(h, s);
            abbauen(h, p, 6, 5);
            h.succeed();
        });
    }

    private static KryptidDaten.Brotstelle hier(final KryptidDaten d, final BlockPos p)
    {
        return d.brotstellen().stream().filter(b -> b.pos() == p.asLong()).findFirst().orElse(null);
    }

    /** Kommt ihm einer nahe, steht sein Licht danach weit hinten. Wer ihn sieht, dessen Stelle merkt sich der Berg. */
    @GameTest(template = TEMPLATE, batch = "welle6d_licht", timeoutTicks = 400)
    public static void bergmoenchWeicht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 20, 6, true);
        sobaldGeladen(h, p, 24, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.west(12));
            s.getInventory().add(new ItemStack(Items.TORCH));
            final Bergmoench m = setze(h, FremdeEntities.BERGMOENCH.get(), p.west(6));
            h.startSequence().thenWaitUntil(() -> {
                h.assertTrue(m.distanceTo(s) > Bergmoench.FERN_MIN - 3, "weicht zurueck: " + m.distanceTo(s));
                h.assertTrue(s.hasLineOfSight(m), "bleibt zu sehen");
            }).thenExecute(() -> {
                final KryptidDaten d = KryptidDaten.get(l.getServer());
                final int vorher = d.brotstellen().size();
                m.setOnGround(true);
                m.gesichtet(l, s);
                h.assertTrue(stufe(s, "bergmoench") >= BestiariumWissen.GESICHTET && !d.brotstellen().isEmpty() && d.brotstellen().size() >= vorher, "Stelle gemerkt");
                // Fuer die anderen Tests aufraeumen
                d.brotstellen().stream().filter(b -> BlockPos.of(b.pos()).closerThan(p, 40)).forEach(b -> d.ersetze(b, null));
                weg(h, s);
                abbauen(h, p, 20, 6);
                h.succeed();
            });
        });
    }

    /** Brot gegen Laub, jedem einmal. Das Laub wird Gold, je Blatt ein Barren. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void ruebezahlLaub(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 80, Blocks.STONE, 6, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(2));
            final Ruebezahl r = starr(h, FremdeEntities.RUEBEZAHL.get(), p);
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 3));
            s.interactOn(r, InteractionHand.MAIN_HAND);
            final Item laub = FremdeItems.RUEBEZAHLS_LAUB.get();
            h.assertTrue(s.getInventory().countItem(laub) == Ruebezahl.LAUB && s.getInventory().countItem(Items.BREAD) == 2, "Laub gegen ein Brot");
            h.assertTrue(stufe(s, "ruebezahl") == BestiariumWissen.ERFORSCHT, "erforscht");
            s.interactOn(r, InteractionHand.MAIN_HAND);
            h.assertTrue(s.getInventory().countItem(laub) == Ruebezahl.LAUB && s.getInventory().countItem(Items.BREAD) == 2, "jedem einmal");
            final ItemStack stapel = s.getInventory().items.stream().filter(i -> i.is(laub)).findFirst().orElseThrow();
            Holzspaene.verwandle(s, stapel);
            h.assertTrue(s.getInventory().countItem(Items.GOLD_INGOT) == Ruebezahl.LAUB && s.getInventory().countItem(Items.GOLD_NUGGET) == 0, "Gold");
            weg(h, s);
            abbauen(h, p, 6, 5);
            h.succeed();
        });
    }

    /** Ein Schlag, und sei er noch so stark, weckt nur den Riesen. Hagel trifft unter freiem Himmel. Besiegt geht er lachend. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void ruebezahlRiese(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 110, Blocks.STONE, 10, 8, false);
        sobaldGeladen(h, p, 12, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.west(6));
            s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
            s.setHealth(400);
            final Ruebezahl r = starr(h, FremdeEntities.RUEBEZAHL.get(), p);
            final float klein = r.getBbHeight();
            h.assertTrue(r.gegner().isEmpty() && !r.canAttack(s), "friedlich");
            r.hurt(l.damageSources().playerAttack(s), 10_000f);
            h.assertTrue(r.isAlive() && r.riese() && r.getHealth() == r.getMaxHealth(), "Riese mit vollem Leben");
            h.assertTrue(r.getBbHeight() > klein * 1.8f, "gewachsen: " + r.getBbHeight());
            h.assertTrue(r.gegner().contains(s), "kennt den Schlaeger");
            final BlockPos dach = p.east(6);
            l.setBlock(dach.above(4), Blocks.STONE.defaultBlockState(), 3);
            h.startSequence().thenIdle(65).thenWaitUntil(() -> {
                h.assertTrue(l.canSeeSky(s.blockPosition()), "freier Himmel");
                TestHilfe.lichtDa(h, !l.canSeeSky(dach), "Dach");
            }).thenExecute(() -> {
                h.assertFalse(r.hagelAuf(l, Vec3.atBottomCenterOf(dach)), "unter dem Dach kein Hagel");
                s.setHealth(400);
                h.assertTrue(r.hagelAuf(l, s.position()), "angekuendigt");
            }).thenIdle(Ruebezahl.HAGEL_WARNUNG / 2).thenExecute(() -> h.assertTrue(s.getHealth() == 400, "erst die Warnung"))
                    .thenWaitUntil(() -> h.assertTrue(s.getHealth() < 400, "getroffen")).thenExecute(() -> {
                        r.invulnerableTime = 0;
                        // Der letzte Schlag nach einem langen Kampf
                        r.setHealth(1);
                        r.hurt(l.damageSources().playerAttack(s), 100_000f);
                        h.assertTrue(r.isRemoved(), "geht");
                        h.assertTrue(liegt(l, p, FremdeItems.RUEBEZAHLS_LAUB.get()) == Ruebezahl.BEUTE_LAUB, "laesst Laub da");
                        h.assertTrue(stufe(s, "ruebezahl") == BestiariumWissen.ERFORSCHT, "erforscht");
                        weg(h, s);
                        abbauen(h, p, 10, 8);
                        h.succeed();
                    });
        });
    }

    /** Kaempft, zaehlt die Ruebe, wird durch einen Schlag gestoert und beruhigt sich ohne Gegner. */
    @GameTest(template = TEMPLATE, batch = "welle6d_rueben", timeoutTicks = 1200)
    public static void ruebezahlRueben(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 12, 6, true);
        sobaldGeladen(h, p, 16, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.west(6));
            s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(800);
            s.setHealth(800);
            final Ruebezahl r = setze(h, FremdeEntities.RUEBEZAHL.get(), p);
            r.hurt(l.damageSources().playerAttack(s), 5f);
            h.assertTrue(r.getTarget() == s, "geht auf ihn los");
            h.startSequence().thenWaitUntil(() -> h.assertTrue(s.getHealth() < 800, "schlaegt zu")).thenExecute(() -> {
                final ItemEntity ruebe = new ItemEntity(l, p.getX() + 6.5, p.getY(), p.getZ() + 0.5, new ItemStack(Items.BEETROOT));
                ruebe.setThrower(s);
                l.addFreshEntity(ruebe);
            }).thenWaitUntil(() -> h.assertTrue(r.zaehlt(), "zaehlt")).thenExecute(() -> {
                h.assertTrue(r.getTarget() == null && !r.canAttack(s), "beachtet ihn nicht");
                r.invulnerableTime = 0;
                r.hurt(l.damageSources().playerAttack(s), 5f);
                h.assertTrue(!r.zaehlt() && r.getTarget() == s, "ein Schlag stoert ihn");
                h.assertTrue(liegt(l, p, Items.BEETROOT) == 0, "die Ruebe ist fort");
                weg(h, s);
            }).thenWaitUntil(() -> h.assertFalse(r.riese(), "beruhigt sich")).thenExecute(() -> {
                h.assertTrue(r.getHealth() == r.getMaxHealth() && r.getBbHeight() < 2.5f, "heil und klein");
                abbauen(h, p, 12, 6);
                h.succeed();
            });
        });
    }
}
