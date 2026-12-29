package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.drache.DracheneiBlock;
import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.drache.Drachengabe;
import fantasyserver.fremde.drache.Drachenherz;
import fantasyserver.fremde.drache.Drachenhort;
import fantasyserver.fremde.drache.Drachenstufe;
import fantasyserver.fremde.drache.EigeneDrachen;
import fantasyserver.fremde.drache.HortDaten;
import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Jungdrache;
import fantasyserver.fremde.entity.Luftdrache;
import fantasyserver.fremde.entity.Schuppenaeltester;
import fantasyserver.fremde.entity.Wasserdrache;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 8c: Wasserdrache und Luftdrache, ihre Horte im Freien und als eigene Drachen (docs/fremde/13-echte-drachen.md, Abschnitt 14). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle8cTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 10;
    private static final int HOCH = 12;
    private static final long REGION = 8_880_889L;

    private static void inHalle(final GameTestHelper h, final java.util.function.Consumer<BlockPos> test)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, R, HOCH, true);
        sobaldGeladen(h, p, R + 2, () -> test.accept(p));
    }

    private static void fertig(final GameTestHelper h, final BlockPos p)
    {
        abbauen(h, p, R, HOCH);
        h.succeed();
    }

    private static <T extends EchterDrache> T drache(final GameTestHelper h, final EntityType<T> typ, final BlockPos p, final Drachenstufe stufe)
    {
        final T d = starr(h, typ, p);
        d.setzeStufe(stufe);
        d.setHealth(d.getMaxHealth());
        return d;
    }

    private static Pig schwein(final GameTestHelper h, final BlockPos p)
    {
        final Pig s = starr(h, EntityType.PIG, p);
        s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        s.setHealth(500);
        s.setOnGround(true);
        return s;
    }

    private static Jungdrache eigener(final GameTestHelper h, final BlockPos p, final ServerPlayer s, final Drachenelement e)
    {
        final Jungdrache d = starr(h, FremdeEntities.JUNGDRACHE.get(), p);
        d.praege(e, true);
        d.setzeStufe(Drachenstufe.ERWACHSEN, false);
        d.setHealth(d.getMaxHealth());
        d.zaehmversuch(s, true);
        s.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return d;
    }

    private static void frisch(final LivingEntity e)
    {
        e.invulnerableTime = 0;
        e.setDeltaMovement(0, 0, 0);
    }

    /** Der Druckstrahl stoesst fort, loescht Feuer und spuelt den kuerzesten Trank ab. Dauerhaftes und Schaedliches bleibt. */
    @GameTest(template = TEMPLATE, batch = "welle8c_strahl", timeoutTicks = 300)
    public static void wasserdracheStrahl(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final Wasserdrache d = drache(h, FremdeEntities.WASSERDRACHE.get(), p.west(4), Drachenstufe.ERWACHSEN);
            final Pig s = schwein(h, p.east(1));
            s.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400));
            s.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 4000));
            s.addEffect(new MobEffectInstance(MobEffects.JUMP, MobEffectInstance.INFINITE_DURATION));
            s.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100));
            s.igniteForSeconds(10);
            d.setYRot(-90);
            d.yHeadRot = -90;
            frisch(s);
            h.assertTrue(d.speien(h.getLevel(), true) == 1, "getroffen");
            h.assertTrue(!s.isOnFire() && s.getDeltaMovement().x > 0.5, "geloescht und fortgestossen");
            h.assertTrue(!s.hasEffect(MobEffects.MOVEMENT_SPEED) && s.hasEffect(MobEffects.DAMAGE_RESISTANCE) && s.hasEffect(MobEffects.JUMP)
                    && s.hasEffect(MobEffects.WEAKNESS), "nur der kuerzeste nuetzliche Effekt ist fort");
            h.assertTrue(Wasserdrache.spuele(s) && !Wasserdrache.spuele(s) && s.hasEffect(MobEffects.JUMP), "Dauerhaftes bleibt");
            fertig(h, p);
        });
    }

    /** Im Nebel geht die Luft aus, Wasseratmung schuetzt. Trocken ist er langsam, sucht Wasser und wird darin wieder schnell. */
    @GameTest(template = TEMPLATE, batch = "welle8c_nebel", timeoutTicks = 400)
    public static void wasserdracheNebelUndTrocken(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final ServerLevel l = h.getLevel();
            final Wasserdrache d = drache(h, FremdeEntities.WASSERDRACHE.get(), p.west(4), Drachenstufe.ALT);
            final Pig s = schwein(h, p.east(4));
            int ticks = 0;
            while (ticks < 200 && d.nebel(l, List.of(s)) == 0)
            {
                ticks++;
            }
            h.assertTrue(ticks > 20 && ticks < 100 && s.getHealth() < s.getMaxHealth(), "erst geht die Luft aus, dann schadet es: " + ticks);
            final int luft = s.getAirSupply();
            s.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 200));
            h.assertTrue(d.nebel(l, List.of(s)) == 0 && s.getAirSupply() == luft, "Wasseratmung schuetzt");
            final double nass = d.getAttributeValue(Attributes.MOVEMENT_SPEED);
            d.trockne();
            final double trocken = d.getAttributeValue(Attributes.MOVEMENT_SPEED);
            h.assertTrue(!d.feucht() && Math.abs(trocken - nass * 0.7) < 0.001, "trocken langsamer");
            // Reste frueherer Tests in der Naehe
            for (BlockPos rest = d.wasserNahe(l); rest != null; rest = d.wasserNahe(l))
            {
                l.setBlock(rest, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            final BlockPos w = p.west(4).north(5);
            l.setBlock(w, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
            h.assertTrue(d.wasserNahe(l) != null, "findet Wasser");
            l.setBlock(d.blockPosition(), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(d.feucht() && d.getAttributeValue(Attributes.MOVEMENT_SPEED) > trocken + 0.01, "im Wasser wieder schnell"))
                    .thenExecute(() -> fertig(h, p));
        });
    }

    /** Sturmstoss in die Hoehe, Boeen gegen Aufrechte, Flugverlust durch Feuer. */
    @GameTest(template = TEMPLATE, batch = "welle8c_sturm", timeoutTicks = 400)
    public static void luftdracheSturmBoeFeuer(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final ServerLevel l = h.getLevel();
            final Luftdrache d = drache(h, FremdeEntities.LUFTDRACHE.get(), p.west(4), Drachenstufe.ERWACHSEN);
            final Pig s = schwein(h, p.east(1));
            d.setYRot(-90);
            d.yHeadRot = -90;
            frisch(s);
            h.assertTrue(d.speien(l, true) == 1 && s.getDeltaMovement().y > 0.7, "in die Hoehe geworfen");
            frisch(s);
            s.setOnGround(true);
            h.assertTrue(d.boe(l, List.of(s)) == 1, "wer aufrecht steht, wird getroffen");
            frisch(s);
            s.setPose(Pose.CROUCHING);
            h.assertTrue(d.boe(l, List.of(s)) == 0, "ducken hilft");
            h.assertTrue(d.flugBereit(), "fliegt");
            d.igniteForSeconds(5);
            h.startSequence().thenWaitUntil(() -> h.assertFalse(d.flugBereit(), "brennend nicht")).thenExecute(() -> {
                d.abheben();
                h.assertFalse(d.fliegt(), "hebt nicht ab");
                fertig(h, p);
            });
        });
    }

    /** Fallwinde bannen Fliegende, wer steht, bleibt unberuehrt. */
    @GameTest(template = TEMPLATE, batch = "welle8c_fallwind", timeoutTicks = 300)
    public static void fallwindeBannenFlug(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final ServerPlayer s = ueberlebender(h, p);
            h.assertTrue(!Luftdrache.niederdruecken(s) && !s.hasEffect(FremdeEffekte.FLUGBANN), "am Boden kein Bann");
            s.startFallFlying();
            h.assertTrue(Luftdrache.niederdruecken(s) && s.hasEffect(FremdeEffekte.FLUGBANN) && !s.isFallFlying(), "im Gleitflug gebannt");
            weg(h, s);
            fertig(h, p);
        });
    }

    /** Offener Platz und Ufer: Gestein reicht fuer den Gipfel, fuer das Ufer braucht es tiefes Wasser. */
    @GameTest(template = TEMPLATE, batch = "welle8c_ort", timeoutTicks = 400)
    public static void hortplatzImFreien(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.STONE, 14, 6, false);
        sobaldGeladen(h, p, 16, () -> {
            final ServerLevel l = h.getLevel();
            l.setBlock(p, Blocks.SNOW.defaultBlockState(), 2);
            h.assertTrue(Drachenhort.offen(l, p), "Gipfel mit Schnee");
            h.assertFalse(Drachenhort.ufer(l, p), "ohne Wasser kein Ufer");
            for (int x = 6; x <= 12; x++)
            {
                for (int z = -12; z <= 12; z++)
                {
                    l.setBlock(p.offset(x, -1, z), Blocks.WATER.defaultBlockState(), 2);
                }
            }
            h.assertFalse(Drachenhort.ufer(l, p), "eine Pfuetze reicht nicht");
            for (int x = 6; x <= 12; x++)
            {
                for (int z = -12; z <= 12; z++)
                {
                    l.setBlock(p.offset(x, -2, z), Blocks.WATER.defaultBlockState(), 2);
                }
            }
            h.assertTrue(Drachenhort.offen(l, p) && Drachenhort.ufer(l, p), "tiefes Wasser daneben");
            for (int x = 6; x <= 12; x++)
            {
                for (int z = -12; z <= 12; z++)
                {
                    l.setBlock(p.offset(x, -1, z), Blocks.AIR.defaultBlockState(), 2);
                    l.setBlock(p.offset(x, -2, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
            abbauen(h, p, 14, 6);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8c_hort", timeoutTicks = 400)
    public static void horteVonWasserUndLuft(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, 15, 11, true);
        sobaldGeladen(h, p, 17, () -> {
            final ServerLevel l = h.getLevel();
            final HortDaten daten = HortDaten.get(l);
            for (final Map.Entry<Drachenelement, Class<? extends EchterDrache>> e : Map.of(Drachenelement.WASSER, Wasserdrache.class, Drachenelement.LUFT, Luftdrache.class).entrySet())
            {
                final EchterDrache d = Drachenhort.errichte(l, p, REGION, e.getKey(), Drachenstufe.ALT);
                h.assertTrue(e.getValue().isInstance(d) && d.schlaeft() && daten.hort(p).element() == e.getKey(), "Hort " + e.getKey());
                h.assertTrue(Drachenhort.klang(e.getKey(), "odem") != null && Drachenhort.klang(e.getKey(), "ambient") != null, "Klaenge " + e.getKey());
                daten.entferne(p);
                l.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(p).inflate(14)).forEach(net.minecraft.world.entity.Entity::discard);
                l.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
            daten.setzeRuhe(REGION, 0);
            abbauen(h, p, 15, 11);
            h.succeed();
        });
    }

    /** Eier brueten dort, wo ihr Element wohnt, und der Schuppenaelteste kennt beide. */
    @GameTest(template = TEMPLATE, batch = "welle8c_ei", timeoutTicks = 300)
    public static void eierUndHandel(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final ServerLevel l = h.getLevel();
            h.assertFalse(DracheneiBlock.ortPasst(l, p, Drachenelement.WASSER), "im Trockenen nicht");
            l.setBlock(p.above(), Blocks.WATER.defaultBlockState(), 2);
            h.assertTrue(DracheneiBlock.ortPasst(l, p, Drachenelement.WASSER), "unter Wasser");
            l.setBlock(p.above(), Blocks.AIR.defaultBlockState(), 2);
            h.assertFalse(DracheneiBlock.ortPasst(l, p, Drachenelement.LUFT), "unter Dach nicht");
            final BlockPos oben = new BlockPos(p.getX(), l.getMaxBuildHeight() - 4, p.getZ());
            h.assertTrue(DracheneiBlock.ortPasst(l, oben, Drachenelement.LUFT), "hoch oben");
            final Schuppenaeltester alt = starr(h, FremdeEntities.SCHUPPENAELTESTER.get(), p.west(4));
            for (final var paar : Map.of(Drachenelement.WASSER, FremdeItems.WASSERDRACHENEI_ITEM, Drachenelement.LUFT, FremdeItems.LUFTDRACHENEI_ITEM).entrySet())
            {
                final var angebot = alt.getOffers().stream().filter(o -> o.getResult().is(paar.getValue().get())).findFirst().orElseThrow();
                final ItemStack herz = new ItemStack(FremdeItems.DRACHENHERZ.get());
                herz.set(Drachenherz.HERKUNFT, new Drachenherz.Herkunft(paar.getKey(), Drachenstufe.ALT));
                h.assertTrue(angebot.satisfiedBy(herz, ItemStack.EMPTY), "Ei gegen das Herz: " + paar.getKey());
            }
            fertig(h, p);
        });
    }

    /** Eigene Drachen: Der Luftdrache fliegt doppelt so lange, der Wasserdrache schwimmt und laesst seinen Reiter atmen. */
    @GameTest(template = TEMPLATE, batch = "welle8c_eigen", timeoutTicks = 400)
    public static void eigeneDrachenWasserUndLuft(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.north(5));
            final EigeneDrachen liste = EigeneDrachen.get(l.getServer());
            final Jungdrache luft = eigener(h, p, s, Drachenelement.LUFT);
            h.assertTrue(luft.gestalt().equals("luftdrache") && luft.ausdauerMax() == 2400 && luft.getMaxHealth() == 100, "doppelte Ausdauer");
            final Zombie z = starr(h, EntityType.ZOMBIE, p.east(4));
            luft.setYRot(-90);
            luft.yHeadRot = -90;
            luft.setTarget(z);
            frisch(z);
            h.assertTrue(luft.speien(l, true) == 1 && z.getDeltaMovement().y > 0.4, "wirft Gegner hoch");
            z.discard();
            luft.discard();
            liste.vergiss(s.getUUID());
            final Jungdrache nass = eigener(h, p, s, Drachenelement.WASSER);
            h.assertTrue(nass.gestalt().equals("wasserdrache") && nass.ausdauerMax() == 1200, "Wasserdrache");
            h.assertTrue(!nass.canDrownInFluidType(net.neoforged.neoforge.common.NeoForgeMod.WATER_TYPE.value()), "ertrinkt nicht");
            h.assertTrue(s.startRiding(nass, true) && Drachengabe.reitet(s, Drachenelement.WASSER), "im Sattel");
            Drachengabe.auffrischen(s);
            h.assertTrue(s.hasEffect(MobEffects.WATER_BREATHING) && !s.hasEffect(MobEffects.NIGHT_VISION), "Atmen, Sicht erst unter Wasser");
            h.assertFalse(nass.schwimmt(), "an Land");
            l.setBlock(nass.blockPosition(), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(nass.schwimmt(), "schwimmt")).thenExecute(() -> {
                s.stopRiding();
                liste.vergiss(s.getUUID());
                weg(h, s);
                fertig(h, p);
            });
        });
    }
}
