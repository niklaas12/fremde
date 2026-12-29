package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Schaefchenwolke;
import fantasyserver.fremde.entity.Wolkenbewohner;
import fantasyserver.fremde.entity.Wolkenwal;
import fantasyserver.fremde.familie.FamilienRegister;
import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.Himmelsambra;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.spawn.Wolkenmeer;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Ueber den Wolken: Wolkenwal, Schaefchenwolke und ihr Spawner (docs/fremde/02-wesen.md, Abschnitt "Ueber den Wolken").
 * Jeder Test hat seinen eigenen Batch: Wal und Schaefchen suchen einander ueber viele Bloecke.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class WolkenTests
{
    private static final String TEMPLATE = "leer";

    private static BlockPos oben(final GameTestHelper h, final int y)
    {
        return h.absolutePos(new BlockPos(2, 0, 2)).atY(y);
    }

    private static void raeumen(final GameTestHelper h, final BlockPos p)
    {
        h.getLevel().getEntitiesOfClass(Entity.class, new AABB(p).inflate(130), e -> e instanceof Wolkenbewohner).forEach(Entity::discard);
    }

    private static int zaehle(final ServerPlayer s, final Item item)
    {
        return s.getInventory().countItem(item);
    }

    @GameTest(template = TEMPLATE, batch = "wolken_regeln")
    public static void wolkenDatenUndRegeln(final GameTestHelper h)
    {
        final WesenDefinition wal = WesenRegister.get(Fremde.id("wolkenwal"));
        final WesenDefinition schaf = WesenRegister.get(Fremde.id("schaefchenwolke"));
        for (final WesenDefinition def : List.of(wal, schaf))
        {
            h.assertTrue(def.pruefe().isEmpty(), def.id() + ": " + def.pruefe());
            h.assertTrue(Wolkenmeer.wolkenwesen(def), def.id() + " lebt ueber den Wolken");
            h.assertTrue(def.daten().familie().equals(Fremde.id("wolkenzieher")), def.id() + " gehoert zu den Wolkenziehern");
            final LootTable t = h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                    Fremde.id("entities/" + def.id().getPath())));
            h.assertTrue(t != LootTable.EMPTY, "Loot-Tabelle fehlt: " + def.id());
            for (final Spawner.Lage lage : Spawner.Lage.values())
            {
                h.assertFalse(Spawner.lagePasst(def, fantasyserver.fremde.wesen.Vorkommen.Grund.JA, lage, "sommer"), def.id() + " nie im normalen Spawner");
            }
        }
        h.assertTrue(FamilienRegister.bekannt(Fremde.id("wolkenzieher")), "Familie geladen");
        h.assertTrue(wal.heimatring() == 3 && schaf.heimatring() == 2, "Heimatringe");
        h.assertTrue(Wolkenmeer.cap(wal) == 1 && Wolkenmeer.cap(schaf) == 6, "Obergrenzen");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "wolken_spawn", timeoutTicks = 200)
    public static void wolkenmeerSpawntUeberDenWolken(final GameTestHelper h)
    {
        final BlockPos p = oben(h, 150);
        sobaldGeladen(h, p, 80, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            s.setNoGravity(true);
            final var zufall = h.getLevel().getRandom();
            final WesenDefinition wal = WesenRegister.get(Fremde.id("wolkenwal"));
            final WesenDefinition schaf = WesenRegister.get(Fremde.id("schaefchenwolke"));
            h.assertTrue(Wolkenmeer.auswahl(h.getLevel(), s, 0, true, zufall) == null, "Im Heimatland zieht nichts");
            boolean schafGesehen = false;
            for (int i = 0; i < 200; i++)
            {
                h.assertTrue(Wolkenmeer.auswahl(h.getLevel(), s, 3, false, zufall) != schaf, "Schaefchenwolken nur am Tag");
                schafGesehen |= Wolkenmeer.auswahl(h.getLevel(), s, 2, true, zufall) == schaf;
            }
            h.assertTrue(schafGesehen, "Schaefchenwolken am Tag in Ring 2");
            final int vorher = Spawner.anzahlNahe(h.getLevel(), p);
            h.assertTrue(Wolkenmeer.rufe(h.getLevel(), s, wal, zufall) == 1, "ein Wal");
            h.assertTrue(Wolkenmeer.rufe(h.getLevel(), s, wal, zufall) == 0, "kein zweiter in der Naehe");
            final int herde = Wolkenmeer.rufe(h.getLevel(), s, schaf, zufall);
            h.assertTrue(herde >= 3 && herde <= 5, "Herde von 3 bis 5: " + herde);
            h.assertTrue(Spawner.anzahlNahe(h.getLevel(), p) == vorher, "zaehlen nicht fuer den normalen Spawner");
            for (final Entity e : h.getLevel().getEntitiesOfClass(Entity.class, new AABB(p).inflate(130), e -> e instanceof Wolkenbewohner))
            {
                h.assertTrue(e.getY() >= 196, e + " ueber der Wolkendecke, ist auf " + e.getY());
            }
            raeumen(h, p);
            weg(h, s);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "wolken_blas", timeoutTicks = 200)
    public static void walblasHebtGleitende(final GameTestHelper h)
    {
        final BlockPos p = oben(h, 210);
        sobaldGeladen(h, p, 12, () -> {
            final Wolkenwal wal = starr(h, FremdeEntities.WOLKENWAL.get(), p);
            final ServerPlayer oben = ueberlebender(h, p.above(12));
            final ServerPlayer daneben = ueberlebender(h, p.offset(9, 12, 0));
            for (final ServerPlayer s : List.of(oben, daneben))
            {
                s.setOnGround(false);
                s.setDeltaMovement(0.4, -0.8, 0);
            }
            h.assertTrue(wal.aufwind() == 1, "hebt genau den in der Saeule");
            h.assertTrue(oben.getDeltaMovement().y == Wolkenwal.BLAS_SCHUB, "steigt: " + oben.getDeltaMovement());
            h.assertTrue(oben.getDeltaMovement().x == 0.4, "Vortrieb bleibt");
            h.assertTrue(daneben.getDeltaMovement().y < 0, "daneben nicht");
            weg(h, oben);
            weg(h, daneben);
            raeumen(h, p);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "wolken_reise", timeoutTicks = 200)
    public static void walTraegtReisendeUndBeschenktSie(final GameTestHelper h)
    {
        final BlockPos p = oben(h, 210);
        sobaldGeladen(h, p, 12, () -> {
            final Wolkenwal wal = starr(h, FremdeEntities.WOLKENWAL.get(), p);
            final ServerPlayer a = ueberlebender(h, p.above(4));
            final ServerPlayer b = ueberlebender(h, p.above(4));
            final ServerPlayer c = ueberlebender(h, p.above(4));
            a.getAbilities().flying = true;
            h.assertTrue(Flugbann.fliegt(a), "vor dem Aufsteigen fliegt er");
            for (final ServerPlayer s : List.of(a, b, c))
            {
                wal.mobInteract(s, InteractionHand.MAIN_HAND);
            }
            h.assertTrue(a.getVehicle() == wal && b.getVehicle() == wal, "zwei reisen mit");
            h.assertFalse(Flugbann.fliegt(a), "Mitreisen ist kein Fliegen: Himmelsjaeger beachten ihn nicht");
            h.assertTrue(c.getVehicle() == null, "fuer den dritten ist kein Platz");
            wal.positionRider(a);
            wal.positionRider(b);
            h.assertTrue(a.getY() > wal.getY() + 3 && a.distanceTo(b) > 1, "sitzen hintereinander auf dem Ruecken");
            final int bisher = Wolkenwal.REISE_TICKS - 20;
            wal.reisen(bisher);
            h.assertTrue(zaehle(a, FremdeItems.HIMMELSAMBRA.get()) == 0, "noch kein Geschenk");
            wal.reisen(20);
            wal.reisen(Wolkenwal.REISE_TICKS);
            h.assertTrue(zaehle(a, FremdeItems.HIMMELSAMBRA.get()) == 1 && wal.beschenkt(a.getUUID()), "genau ein Geschenk");
            a.stopRiding();
            h.assertTrue(a.hasEffect(MobEffects.SLOW_FALLING), "Absteigen hoch oben: Langsamer Fall");
            wal.hurt(h.getLevel().damageSources().playerAttack(c), 1f);
            h.assertTrue(wal.flieht() && b.getVehicle() == null, "Treffer wirft Reisende ab, der Wal zieht davon");
            h.assertTrue(b.hasEffect(MobEffects.SLOW_FALLING), "Abgeworfene sinken sanft");
            List.of(a, b, c).forEach(s -> weg(h, s));
            raeumen(h, p);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "wolken_zug", timeoutTicks = 400)
    public static void walSteigtUeberDieWolken(final GameTestHelper h)
    {
        final BlockPos p = oben(h, 190);
        TestChunks.laden(h, p, 48);
        final Wolkenwal wal = setze(h, FremdeEntities.WOLKENWAL.get(), p);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(wal.getY() >= Wolkenwal.MIN_HOEHE - 1, "steigt noch: " + wal.getY()))
                .thenExecute(() -> {
                    h.assertTrue(wal.zugHoehe() >= Wolkenwal.MIN_HOEHE, "Zughoehe");
                    h.assertFalse(wal.removeWhenFarAway(100 * 100), "bleibt in Sichtweite");
                    h.assertTrue(wal.removeWhenFarAway(130 * 130), "verschwindet ausser Sicht");
                    raeumen(h, p);
                }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = "wolken_ambra", timeoutTicks = 600)
    public static void himmelsambraRuftDenWal(final GameTestHelper h)
    {
        final BlockPos p = oben(h, 140);
        sobaldGeladen(h, p, 80, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            s.setNoGravity(true);
            h.assertTrue(Himmelsambra.ortPasst(h.getLevel(), s, 1), "hoch oben in der Fremde");
            h.assertFalse(Himmelsambra.ortPasst(h.getLevel(), s, 0), "nicht im Heimatland");
            s.moveTo(p.getX(), 100, p.getZ());
            h.assertFalse(Himmelsambra.ortPasst(h.getLevel(), s, 1), "nicht zu tief");
            s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            final Wolkenwal wal = Wolkenmeer.rufeWal(h.getLevel(), s, h.getLevel().getRandom());
            h.assertTrue(wal != null && wal.gerufen(), "Wal gerufen");
            h.assertTrue(Wolkenmeer.rufeWal(h.getLevel(), s, h.getLevel().getRandom()) == wal, "derselbe Wal, kein zweiter");
            h.startSequence().thenWaitUntil(() -> {
                s.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                h.assertTrue(wal.getBoundingBox().distanceToSqr(s.getEyePosition()) < 9, "noch nicht in Reichweite: " + wal.position());
            }).thenExecute(() -> {
                // Den Wal zu sehen bringt das Bestiarium in die leere Hand, und mit etwas in der Hand steigt man nicht auf
                s.getInventory().clearContent();
                wal.mobInteract(s, InteractionHand.MAIN_HAND);
                h.assertTrue(s.getVehicle() == wal, "steigt auf");
                s.stopRiding();
                weg(h, s);
                raeumen(h, p);
            }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "wolken_schur", timeoutTicks = 200)
    public static void schaefchenwolkeScherenUndFlucht(final GameTestHelper h)
    {
        final BlockPos p = oben(h, 198);
        sobaldGeladen(h, p, 12, () -> {
            final Schaefchenwolke schaf = starr(h, FremdeEntities.SCHAEFCHENWOLKE.get(), p);
            final Schaefchenwolke zweites = starr(h, FremdeEntities.SCHAEFCHENWOLKE.get(), p.offset(3, 0, 0));
            final ServerPlayer s = ueberlebender(h, p.offset(0, 0, 2));
            final ItemStack schere = new ItemStack(Items.SHEARS);
            s.setItemInHand(InteractionHand.MAIN_HAND, schere);
            schere.interactLivingEntity(s, schaf, InteractionHand.MAIN_HAND);
            final int flaum = zaehle(s, FremdeItems.WOLKENFLAUM.get());
            h.assertTrue(schaf.geschoren() && flaum >= 1 && flaum <= 3, "1 bis 3 Wolkenflaum im Inventar: " + flaum);
            schere.interactLivingEntity(s, schaf, InteractionHand.MAIN_HAND);
            h.assertTrue(zaehle(s, FremdeItems.WOLKENFLAUM.get()) == flaum, "kein zweites Mal");
            // Flaum benutzen: Langsamer Fall, ein Stueck verbraucht
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(FremdeItems.WOLKENFLAUM.get(), 2));
            s.fallDistance = 20;
            s.getOffhandItem().use(h.getLevel(), s, InteractionHand.OFF_HAND);
            h.assertTrue(s.hasEffect(MobEffects.SLOW_FALLING) && s.fallDistance == 0, "Wolkenflaum faengt den Sturz ab");
            h.assertTrue(s.getOffhandItem().getCount() == 1, "ein Stueck verbraucht");
            schaf.hurt(h.getLevel().damageSources().playerAttack(s), 1f);
            h.assertTrue(schaf.flieht() && zweites.flieht(), "die ganze Herde flieht");
            weg(h, s);
            raeumen(h, p);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "wolken_begleiter", timeoutTicks = 400)
    public static void schaefchenBegleitenDenWal(final GameTestHelper h)
    {
        final BlockPos p = oben(h, 210);
        sobaldGeladen(h, p, 40, () -> {
            final Wolkenwal wal = starr(h, FremdeEntities.WOLKENWAL.get(), p);
            final ServerPlayer s = ueberlebender(h, p.above(4));
            wal.mobInteract(s, InteractionHand.MAIN_HAND);
            final Schaefchenwolke schaf = setze(h, FremdeEntities.SCHAEFCHENWOLKE.get(), p.offset(20, -10, 0));
            h.startSequence().thenWaitUntil(() -> {
                final Vec3 augen = s.getEyePosition();
                h.assertTrue(schaf.getBoundingBox().distanceToSqr(augen) < 9, "noch nicht auf Armlaenge: " + schaf.position() + " Spieler " + s.position());
            }).thenExecute(() -> {
                s.stopRiding();
                weg(h, s);
                raeumen(h, p);
            }).thenSucceed();
        });
    }
}
