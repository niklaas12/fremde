package fantasyserver.fremde.test;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.drache.Drachenbefehl;
import fantasyserver.fremde.drache.DracheneiBlock;
import fantasyserver.fremde.drache.Graben;
import fantasyserver.fremde.drache.SchwingennestBlock;
import fantasyserver.fremde.drache.WyrmeiBlock;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Lindwurm;
import fantasyserver.fremde.entity.Schwingdrache;
import fantasyserver.fremde.entity.Verwandter;
import fantasyserver.fremde.entity.Wyrm;
import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.function.BiConsumer;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.lichtDa;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.unbewohnt;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 8e: Wyrm und die zahmen Drachenverwandten (docs/fremde/13-echte-drachen.md, Abschnitt 17). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle8eTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 11;
    private static final int HOCH = 18;
    /** So dick liegt die Erde ueber dem Boden der Plattform. */
    private static final int ERDE = 7;

    /** Offene Plattform mit dicker Erdschicht. Der Test bekommt den Platz auf der Oberflaeche. */
    private static void aufErde(final GameTestHelper h, final BiConsumer<BlockPos, ServerPlayer> test)
    {
        final BlockPos p = plattform(h, 30, Blocks.STONE, R, HOCH, false);
        final BlockPos oben = p.above(ERDE);
        BlockPos.betweenClosed(p.offset(-R, 0, -R), p.offset(R, ERDE - 1, R)).forEach(b -> h.getLevel().setBlock(b, Blocks.DIRT.defaultBlockState(), 2));
        sobaldGeladen(h, p, R + 2, () -> {
            unbewohnt(h, p);
            test.accept(oben, ueberlebender(h, oben.south(7)));
        });
    }

    private static void fertig(final GameTestHelper h, final BlockPos oben, final ServerPlayer s)
    {
        s.stopRiding();
        weg(h, s);
        abbauen(h, oben.below(ERDE), R, HOCH);
        h.succeed();
    }

    private static long erde(final GameTestHelper h, final BlockPos oben)
    {
        return BlockPos.betweenClosedStream(oben.offset(-R, -ERDE, -R), oben.offset(R, 3, R)).filter(b -> h.getLevel().getBlockState(b).is(Blocks.DIRT)).count();
    }

    private static Verwandter zahm(final GameTestHelper h, final BlockPos p, final ServerPlayer s, final Verwandter.Art art, final boolean klein)
    {
        final Verwandter v = Verwandter.bringe(h.getLevel(), art, klein, Vec3.atBottomCenterOf(p), 0, s);
        v.setNoAi(true);
        // Beim ersten Zaehmen kommt das Bestiarium in die Hand
        s.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return v;
    }

    @GameTest(template = TEMPLATE, batch = "welle8e_wyrm", timeoutTicks = 300)
    public static void wyrmSpuertSchritteUndBrichtAus(final GameTestHelper h)
    {
        aufErde(h, (p, s) -> {
            final ServerLevel l = h.getLevel();
            final Wyrm w = starr(h, FremdeEntities.WYRM.get(), p);
            final long vorher = erde(h, p);
            s.setOnGround(true);
            h.assertTrue(w.spuert(s), "spuert Schritte");
            s.setShiftKeyDown(true);
            h.assertFalse(w.spuert(s), "Schleichen nicht");
            s.setShiftKeyDown(false);
            l.setBlock(s.blockPosition().below(), Blocks.STONE.defaultBlockState(), 2);
            h.assertFalse(w.spuert(s), "auf Stein auch nicht");
            l.setBlock(s.blockPosition().below(), Blocks.DIRT.defaultBlockState(), 2);
            h.assertTrue(w.abtauchen() && w.unten() && w.isInvisible() && Math.abs(w.getY() - p.getY() + Graben.TIEFE) < 0.01, "taucht ab");
            h.assertFalse(w.hurt(l.damageSources().playerAttack(s), 50), "unter der Erde unverwundbar");
            final Wyrm geladen = FremdeEntities.WYRM.get().create(l);
            geladen.load(w.saveWithoutId(new CompoundTag()));
            h.assertTrue(geladen.unten(), "gespeichert");
            w.setTarget(s);
            final Pig opfer = starr(h, EntityType.PIG, s.blockPosition());
            // Ein Ausbruch toetet ein Schwein sonst sofort
            opfer.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
            opfer.setHealth(200);
            int n = 0;
            while (w.unten() && n < 300)
            {
                w.unterDerErde(l);
                n++;
            }
            h.assertTrue(!w.unten() && n > Wyrm.ANSAGE + 15 && w.distanceTo(opfer) < 2, "kommt mit Ansage herauf nach " + n);
            h.assertTrue(opfer.getHealth() < opfer.getMaxHealth() && opfer.getDeltaMovement().y > 0.5, "wirft hoch, wer stehen bleibt");
            // Kurz nach einem Treffer ist jedes Wesen unverwundbar
            opfer.invulnerableTime = 0;
            h.assertTrue(w.abtauchen() && w.ausbrechen(l) >= 1, "noch steht jemand da");
            opfer.setPos(p.getX() - 6, p.getY(), p.getZ());
            s.setPos(p.getX() - 6, p.getY(), p.getZ());
            h.assertTrue(w.abtauchen() && w.ausbrechen(l) == 0, "wer weggeht, wird nicht getroffen");
            h.assertTrue(erde(h, p) == vorher, "kein Block geaendert");
            fertig(h, p, s);
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8e_ritt", timeoutTicks = 300)
    public static void wyrmTraegtDurchDieErde(final GameTestHelper h)
    {
        aufErde(h, (p, s) -> {
            final ServerLevel l = h.getLevel();
            final Verwandter v = zahm(h, p.north(6), s, Verwandter.Art.WYRM, false);
            final long vorher = erde(h, p);
            v.mobInteract(s, InteractionHand.MAIN_HAND);
            h.assertTrue(s.getVehicle() == v && v.getControllingPassenger() == s && v.reiter() == s, "traegt seinen Besitzer");
            v.setOnGround(true);
            h.assertTrue(new Drachenbefehl(false).ausfuehren(s) && v.unten() && v.getControllingPassenger() == null && v.reiter() == s, "taucht mit ihm ab");
            h.assertTrue(Verwandter.geborgen(s) && !s.hurt(l.damageSources().inWall(), 4) && s.getHealth() == s.getMaxHealth(), "unten erstickt er nicht");
            s.setYRot(0);
            s.setXRot(0);
            s.zza = 1;
            final double z = v.getZ();
            for (int i = 0; i < 20; i++)
            {
                v.tickCount++;
                v.graben(l);
            }
            h.assertTrue(v.unten() && Math.abs(v.getZ() - z - 20 * Verwandter.GRAB_TEMPO) < 0.1 && Math.abs(v.getY() - p.getY() + Graben.TIEFE) < 0.01, "folgt dem Blick, haelt die Tiefe");
            h.assertTrue(s.hasEffect(MobEffects.BLINDNESS), "sieht unten nichts");
            BlockPos.betweenClosed(v.blockPosition().offset(-3, -3, 2), v.blockPosition().offset(3, 2, 2)).forEach(b -> l.setBlock(b, Blocks.STONE.defaultBlockState(), 2));
            h.assertFalse(v.schieben(l, new Vec3(0, 0, 0.45)) && v.schieben(l, new Vec3(0, 0, 0.45)) && v.schieben(l, new Vec3(0, 0, 0.45)), "nicht durch Stein");
            BlockPos.betweenClosed(v.blockPosition().offset(-3, -3, 2), v.blockPosition().offset(3, 2, 2)).forEach(b -> l.setBlock(b, Blocks.DIRT.defaultBlockState(), 2));
            s.stopRiding();
            h.assertTrue(Math.abs(s.getY() - p.getY()) < 0.6 && l.noCollision(s), "wer absteigt, steht oben: " + s.getY());
            for (int i = 0; i < 10 && v.unten(); i++)
            {
                v.graben(l);
            }
            h.assertTrue(!v.unten() && Math.abs(v.getY() - p.getY()) < 0.01, "er kommt hinterher");
            h.assertTrue(erde(h, p) == vorher, "kein Block geaendert");

            // Unter einem Haus kommt er nicht durch den Fussboden, sondern dort, wo es zuletzt ging
            v.praege(Verwandter.Art.WYRM, false);
            v.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            v.setOnGround(true);
            s.startRiding(v, true);
            for (int i = 0; i < 40 && !v.tauchen(l); i++)
            {
                v.setNoAi(false);
                v.aiStep();
                v.setOnGround(true);
            }
            h.assertTrue(v.unten(), "taucht wieder");
            BlockPos.betweenClosed(p.offset(-R, 0, 3), p.offset(R, 0, R)).forEach(b -> l.setBlock(b, Blocks.STONE.defaultBlockState(), 2));
            // Ohne diese Wand kaeme er am Rand der Plattform heraus
            BlockPos.betweenClosed(p.offset(-R, -ERDE, R - 2), p.offset(R, -1, R - 2)).forEach(b -> l.setBlock(b, Blocks.STONE.defaultBlockState(), 2));
            s.zza = 1;
            int n = 0;
            while (v.unten() && n < Verwandter.GRAB_AUSDAUER + 20)
            {
                v.tickCount++;
                v.graben(l);
                n++;
            }
            h.assertTrue(!v.unten() && v.getZ() < p.getZ() + 3 && Math.abs(v.getY() - p.getY()) < 0.01 && n > 100, "erschoepft taucht er vor dem Haus auf: " + v.position() + " nach " + n);
            v.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            BlockPos.betweenClosed(p.offset(-2, -1, -2), p.offset(2, -1, 2)).forEach(b -> l.setBlock(b, Blocks.STONE.defaultBlockState(), 2));
            v.praege(Verwandter.Art.WYRM, false);
            v.setOnGround(true);
            h.assertFalse(v.tauchen(l), "nicht durch festen Boden");
            fertig(h, p, s);
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8e_flug", timeoutTicks = 300)
    public static void schwingdracheFliegtUndSticht(final GameTestHelper h)
    {
        aufErde(h, (p, s) -> {
            final Verwandter v = zahm(h, p, s, Verwandter.Art.SCHWINGDRACHE, false);
            final Vindicator feind = starr(h, EntityType.VINDICATOR, p.south(3));
            final Pig vieh = starr(h, EntityType.PIG, p.east(2));
            v.mobInteract(s, InteractionHand.MAIN_HAND);
            h.assertTrue(new Drachenbefehl(false).ausfuehren(s) && feind.hasEffect(MobEffects.POISON) && feind.getHealth() < feind.getMaxHealth()
                    && vieh.getHealth() == vieh.getMaxHealth(), "sticht nur den Gegner");
            h.assertFalse(new Drachenbefehl(false).ausfuehren(s) || new Drachenbefehl(true).ausfuehren(s), "Pause, und keinen Sturz");
            v.setNoAi(false);
            for (int i = 0; i < 40; i++)
            {
                v.setPos(p.getX() + 0.5, p.getY() + 8, p.getZ() + 0.5);
                v.setOnGround(false);
                v.aiStep();
            }
            h.assertTrue(v.inDerLuft() && v.isNoGravity() && v.ausdauerAnteil() < 1f && v.hatKraft(s), "fliegt und wird muede");
            h.assertTrue(Flugbann.fliegt(s, true) && !Flugbann.gefuerchtet(s), "zaehlt als Flug, niemand fuerchtet ihn");
            s.addEffect(new MobEffectInstance(FremdeEffekte.FLUGBANN, 200));
            h.assertFalse(v.hatKraft(s) || Flugbann.fliegt(s, true), "Flugbann nimmt die Kraft");
            fertig(h, p, s);
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8e_lindwurm", timeoutTicks = 300)
    public static void satterLindwurmWirdZahm(final GameTestHelper h)
    {
        aufErde(h, (p, s) -> {
            final ServerLevel l = h.getLevel();
            final Lindwurm w = starr(h, FremdeEntities.LINDWURM.get(), p);
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEEF, 32));
            s.interactOn(w, InteractionHand.MAIN_HAND);
            h.assertTrue(!w.zutraulich(s) && s.getMainHandItem().getCount() == 32, "hungrig nimmt er nichts an");
            final CompoundTag tag = w.saveWithoutId(new CompoundTag());
            tag.putInt("Satt", Lindwurm.SATT);
            w.load(tag);
            w.setTarget(s);
            h.assertTrue(w.zutraulich(s) && w.getTarget() == null, "satt laesst er Fuetternde in Ruhe");
            for (int i = 1; i < Lindwurm.HAPPEN; i++)
            {
                s.interactOn(w, InteractionHand.MAIN_HAND);
            }
            h.assertTrue(w.isAlive() && s.getMainHandItem().getCount() == 33 - Lindwurm.HAPPEN, "frisst aus der Hand");
            w.hurt(l.damageSources().playerAttack(s), 1);
            h.assertFalse(w.zutraulich(s), "ein Schlag, und das Vertrauen ist weg");
            w.setLastHurtByMob(null);
            s.interactOn(w, InteractionHand.MAIN_HAND);
            h.assertFalse(w.isRemoved(), "zaehlt von vorn");
            for (int i = 1; i < Lindwurm.HAPPEN; i++)
            {
                s.interactOn(w, InteractionHand.MAIN_HAND);
            }
            h.assertTrue(w.isRemoved(), "zahm");
            final Verwandter v = l.getEntitiesOfClass(Verwandter.class, new AABB(p).inflate(5)).getFirst();
            v.setNoAi(true);
            h.assertTrue(v.art() == Verwandter.Art.LINDWURM && !v.klein() && v.isOwnedBy(s) && v.ausdauerAnteil() < 0, "er gehoert ihm und wird nicht muede");
            h.assertFalse(v.canDrownInFluidType(NeoForgeMod.WATER_TYPE.value()), "ertrinkt nicht");
            s.getInventory().clearContent();
            v.mobInteract(s, InteractionHand.MAIN_HAND);
            h.assertFalse(new Drachenbefehl(false).ausfuehren(s), "kein Boot da");
            final Boat b = setze(h, EntityType.BOAT, p.south(7));
            h.assertTrue(new Drachenbefehl(false).ausfuehren(s) && v.schleppt(), "nimmt das Boot");
            v.schleppen();
            h.assertTrue(b.getDeltaMovement().z < -0.1, "zieht es zu sich");
            h.assertTrue(new Drachenbefehl(false).ausfuehren(s) && !v.schleppt(), "laesst es los");
            fertig(h, p, s);
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8e_nest", timeoutTicks = 400)
    public static void nestraubMachtDieAltenWuetend(final GameTestHelper h)
    {
        aufErde(h, (p, s) -> h.startSequence().thenWaitUntil(() -> lichtDa(h, h.getLevel().canSeeSky(p) && h.getLevel().canSeeSky(p.offset(8, 0, 8)), "noch kein Himmel")).thenExecute(() -> {
            final ServerLevel l = h.getLevel();
            final Schwingdrache d = starr(h, FremdeEntities.SCHWINGDRACHE.get(), p.above(6));
            final BlockPos nest = d.baueNest(l);
            h.assertTrue(nest != null && l.getBlockState(nest).getValue(SchwingennestBlock.JUNGES), "Nest mit Jungem");
            h.assertFalse(SchwingennestBlock.verlassen(l, nest), "nicht verlassen");
            final Verwandter v = SchwingennestBlock.nimm(l, nest, s);
            h.assertTrue(v.klein() && v.art() == Verwandter.Art.SCHWINGDRACHE && v.isOwnedBy(s) && !l.getBlockState(nest).getValue(SchwingennestBlock.JUNGES), "das Junge folgt ihm");
            h.assertTrue(d.getTarget() == s, "der Alte jagt ihn");
            final ServerPlayer nachbar = ueberlebender(h, p.north(2));
            final double schwelle = Config.RUHE_SCHWELLE.get();
            Config.RUHE_SCHWELLE.set(0.0);
            try
            {
                h.assertTrue(d.jagdbar(s), "auch an bewohnten Orten");
                h.assertFalse(d.jagdbar(nachbar) || d.greifen(nachbar), "aber nicht den Nachbarn");
            }
            finally
            {
                Config.RUHE_SCHWELLE.set(schwelle);
            }
            weg(h, nachbar);
            d.discard();
            h.assertTrue(l.getBlockState(nest).isAir(), "ohne ihn verschwindet das Nest");
            fertig(h, p, s);
        }));
    }

    @GameTest(template = TEMPLATE, batch = "welle8e_ei", timeoutTicks = 400)
    public static void wyrmeiReiftAufSandAmTag(final GameTestHelper h)
    {
        aufErde(h, (p, s) -> {
            final ServerLevel l = h.getLevel();
            final long zeit = l.getDayTime();
            l.setDayTime(6000);
            l.setBlock(p.below(), Blocks.SAND.defaultBlockState(), 2);
            l.setBlock(p, FremdeItems.WYRMEI.get().defaultBlockState(), 2);
            h.startSequence().thenWaitUntil(() -> lichtDa(h, l.isDay() && l.canSeeSky(p.above()),
                    "Tag: " + l.isDay() + ", Himmel: " + l.canSeeSky(p.above()) + ", Dunkel: " + l.getSkyDarken() + ", Zeit: " + l.getDayTime() + ", Donner: " + l.isThundering())).thenExecute(() -> {
                h.assertTrue(WyrmeiBlock.ortPasst(l, p), "Sand, Tag und Himmel");
                l.setBlock(p.below(), Blocks.DIRT.defaultBlockState(), 2);
                h.assertFalse(WyrmeiBlock.brueten(l, p, l.getBlockState(p)), "nicht auf Erde");
                l.setBlock(p.below(), Blocks.SAND.defaultBlockState(), 2);
                for (int i = 0; i < 2; i++)
                {
                    h.assertTrue(WyrmeiBlock.brueten(l, p, l.getBlockState(p)) && l.getBlockState(p).getValue(DracheneiBlock.SCHLUPF) == i + 1, "bekommt Risse");
                }
                h.assertTrue(WyrmeiBlock.brueten(l, p, l.getBlockState(p)) && l.getBlockState(p).isAir(), "schluepft");
                final Verwandter v = l.getEntitiesOfClass(Verwandter.class, new AABB(p).inflate(3)).getFirst();
                h.assertTrue(v.klein() && v.art() == Verwandter.Art.WYRM && v.isOwnedBy(s), "kleiner Wyrm");
                l.setDayTime(zeit);
                fertig(h, p, s);
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8e_wachsen", timeoutTicks = 300)
    public static void jungtierWaechstUndBleibtGespeichert(final GameTestHelper h)
    {
        aufErde(h, (p, s) -> {
            final Verwandter v = zahm(h, p, s, Verwandter.Art.WYRM, true);
            v.mobInteract(s, InteractionHand.MAIN_HAND);
            h.assertTrue(s.getVehicle() == null && v.getMaxHealth() == 16 && !v.befehl(false), "zu klein zum Reiten");
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MUTTON));
            v.mobInteract(s, InteractionHand.MAIN_HAND);
            h.assertTrue(s.getMainHandItem().isEmpty() && v.wuchs() == Verwandter.MAHLZEIT, "Fleisch laesst es wachsen");
            final Verwandter kopie = FremdeEntities.VERWANDTER.get().create(h.getLevel());
            kopie.load(v.saveWithoutId(new CompoundTag()));
            h.assertTrue(kopie.klein() && kopie.art() == Verwandter.Art.WYRM && kopie.wuchs() == v.wuchs() && kopie.isOwnedBy(s), "Jungtier gespeichert");
            v.wachse(Verwandter.BIS_GROSS);
            h.assertTrue(!v.klein() && v.getMaxHealth() == 80 && v.getHealth() == 80, "ausgewachsen");
            v.setHealth(33);
            v.setOnGround(true);
            s.startRiding(v, true);
            h.assertTrue(v.tauchen(h.getLevel()), "taucht");
            final Verwandter unten = FremdeEntities.VERWANDTER.get().create(h.getLevel());
            unten.load(v.saveWithoutId(new CompoundTag()));
            h.assertTrue(!unten.klein() && unten.unten() && unten.getHealth() == 33, "unter der Erde gespeichert");
            unten.graben(h.getLevel());
            for (int i = 0; i < 10; i++)
            {
                unten.graben(h.getLevel());
            }
            h.assertTrue(Math.abs(unten.getY() - p.getY()) < 0.01, "taucht nach dem Laden wieder auf: " + unten.getY());
            fertig(h, p, s);
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8e_truhe", timeoutTicks = 200)
    public static void eierNurInWuestentempeln(final GameTestHelper h)
    {
        h.assertTrue(eier(h, "chests/desert_pyramid") > 0, "in Wuestentempeln");
        h.assertTrue(eier(h, "chests/jungle_temple") == 0, "sonst nirgends");
        h.succeed();
    }

    private static int eier(final GameTestHelper h, final String tabelle)
    {
        final LootTable t = h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace(tabelle)));
        final LootParams wo = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO))).create(LootContextParamSets.CHEST);
        int n = 0;
        for (int i = 0; i < 400; i++)
        {
            n += (int) t.getRandomItems(wo).stream().filter(x -> x.is(FremdeItems.WYRMEI_ITEM.get())).count();
        }
        return n;
    }

    /** Ein gefallener Verwandter ruht und kehrt wieder. Er zaehlt nicht fuer die Grenze der echten Drachen. */
    @GameTest(template = TEMPLATE, batch = "welle8e_tod", timeoutTicks = 400)
    public static void verwandterKehrtZurueck(final GameTestHelper h)
    {
        aufErde(h, (p, s) -> {
            final ServerLevel l = h.getLevel();
            final var alle = fantasyserver.fremde.drache.EigeneDrachen.get(l.getServer());
            alle.vergiss(s.getUUID());
            final long bis = fantasyserver.fremde.welt.FremdeDaten.get(l.getServer()).spieltag() + fantasyserver.fremde.Config.DRACHE_RUHE.get();
            final Verwandter gross = zahm(h, p, s, Verwandter.Art.LINDWURM, false);
            gross.kill();
            final Verwandter klein = zahm(h, p, s, Verwandter.Art.WYRM, true);
            klein.kill();
            h.assertTrue(alle.ruht(gross.getUUID()) && alle.ruht(klein.getUUID()) && alle.anzahl(s.getUUID()) == 0
                    && fantasyserver.fremde.drache.EigeneDrachen.platz(s), "beide ruhen, ein echter Drache ist weiter moeglich");
            gross.discard();
            klein.discard();
            h.startSequence().thenWaitUntil(() -> TestHilfe.lichtDa(h, l.canSeeSky(s.blockPosition()), "noch kein Himmel")).thenExecute(() -> {
                s.setOnGround(true);
                h.assertTrue(alle.zurueck(s, bis - 1) == null, "nicht vor der Zeit");
                final var geladen = fantasyserver.fremde.drache.EigeneDrachen.laden(alle.save(new net.minecraft.nbt.CompoundTag(), l.registryAccess()), l.registryAccess());
                h.assertTrue(geladen.ruht(gross.getUUID()) && geladen.anzahl(s.getUUID()) == 0, "gespeichert, auch die Art");
                final var arten = new java.util.TreeMap<Verwandter.Art, Boolean>();
                for (int i = 0; i < 2; i++)
                {
                    final var neu = alle.zurueck(s, bis);
                    h.assertTrue(neu instanceof Verwandter v && v.isAlive() && v.isOwnedBy(s) && v.getHealth() == v.getMaxHealth(), "kehrt heil zurueck: " + neu);
                    arten.put(((Verwandter) neu).art(), ((Verwandter) neu).klein());
                }
                h.assertTrue(arten.equals(java.util.Map.of(Verwandter.Art.LINDWURM, false, Verwandter.Art.WYRM, true)), "dieselben, das Junge bleibt jung: " + arten);
                h.assertTrue(alle.zurueck(s, bis) == null && alle.anzahl(s.getUUID()) == 0, "nur einmal");
                fertig(h, p, s);
            });
        });
    }
}
