package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.drache.DracheneiBlock;
import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.drache.Drachengabe;
import fantasyserver.fremde.drache.Drachenherz;
import fantasyserver.fremde.drache.Drachenhort;
import fantasyserver.fremde.drache.Drachenstufe;
import fantasyserver.fremde.drache.EigeneDrachen;
import fantasyserver.fremde.drache.Elementkreis;
import fantasyserver.fremde.drache.HortDaten;
import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.entity.Feuerdrache;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Jungdrache;
import fantasyserver.fremde.entity.Lichtdrache;
import fantasyserver.fremde.entity.Schattendrache;
import fantasyserver.fremde.entity.Schuppenaeltester;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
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

/** Welle 8d: Lichtdrache, Schattendrache und der Kreis der Elemente (docs/fremde/13-echte-drachen.md, Abschnitt 15). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle8dTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 10;
    private static final int HOCH = 12;
    private static final long REGION = 8_880_890L;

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

    private static float verlust(final LivingEntity e, final Runnable was)
    {
        e.invulnerableTime = 0;
        e.setHealth(e.getMaxHealth());
        was.run();
        return e.getMaxHealth() - e.getHealth();
    }

    /** Jedes Element schlaegt genau eines und wird von genau einem geschlagen. */
    @GameTest(template = TEMPLATE, batch = "welle8d_kreis", timeoutTicks = 300)
    public static void kreisDerElemente(final GameTestHelper h)
    {
        for (final Drachenelement a : Drachenelement.values())
        {
            h.assertTrue(List.of(Drachenelement.values()).stream().filter(a::schlaegt).count() == 1, a + " schlaegt eines");
            h.assertTrue(List.of(Drachenelement.values()).stream().filter(b -> b.schlaegt(a)).count() == 1, a + " wird von einem geschlagen");
        }
        inHalle(h, p -> {
            final ServerLevel l = h.getLevel();
            final var arten = l.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
            final ItemStack bann = new ItemStack(Items.IRON_SWORD);
            bann.enchant(arten.getHolderOrThrow(Enchantments.SMITE), 1);
            final ItemStack glut = new ItemStack(Items.IRON_SWORD);
            glut.enchant(arten.getHolderOrThrow(Enchantments.FIRE_ASPECT), 1);
            h.assertTrue(Elementkreis.von(bann) == Drachenelement.LICHT && Elementkreis.von(glut) == Drachenelement.FEUER
                    && Elementkreis.von(new ItemStack(Ausruestung.FROSTKLINGE.get())) == Drachenelement.WASSER
                    && Elementkreis.von(new ItemStack(Items.IRON_SWORD)) == null, "Element der Waffe");
            h.assertTrue(Elementkreis.von(l.damageSources().lava()) == Drachenelement.FEUER && Elementkreis.von(l.damageSources().drown()) == Drachenelement.WASSER
                    && Elementkreis.von(l.damageSources().generic()) == null, "Element der Schadensart");
            final Feuerdrache d = drache(h, FremdeEntities.FEUERDRACHE.get(), p.west(4), Drachenstufe.ERWACHSEN);
            final var wasser = drache(h, FremdeEntities.WASSERDRACHE.get(), p.east(5), Drachenstufe.ERWACHSEN);
            final var luft = drache(h, FremdeEntities.LUFTDRACHE.get(), p.north(6), Drachenstufe.ERWACHSEN);
            final DamageSource vonWasser = l.damageSources().indirectMagic(wasser, wasser);
            final DamageSource vonLuft = l.damageSources().indirectMagic(luft, luft);
            final float stark = verlust(d, () -> d.hurt(vonWasser, 10));
            d.regeln().erhole();
            final float normal = verlust(d, () -> d.hurt(vonLuft, 10));
            h.assertTrue(normal > 0 && Math.abs(stark / normal - Elementkreis.FAKTOR) < 0.02, "Wasser gegen Feuer: " + stark + " statt " + normal);
            fertig(h, p);
        });
    }

    /** Der Strahl blendet, Lichtinseln verschwinden, wenn jemand darin steht oder ein Block darauf liegt. */
    @GameTest(template = TEMPLATE, batch = "welle8d_licht", timeoutTicks = 300)
    public static void lichtdracheStrahlUndInseln(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final ServerLevel l = h.getLevel();
            final Lichtdrache d = drache(h, FremdeEntities.LICHTDRACHE.get(), p.west(4), Drachenstufe.ALT);
            final Pig s = schwein(h, p.east(1));
            d.setYRot(-90);
            d.yHeadRot = -90;
            d.setTarget(s);
            frisch(s);
            h.assertTrue(d.speien(l, true) == 1 && s.hasEffect(MobEffects.BLINDNESS), "geblendet");
            h.assertTrue(d.inselnLegen(l, Vec3.atBottomCenterOf(p)) == Lichtdrache.INSELN, "drei Inseln");
            s.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            h.assertTrue(d.verdecken(l) == 0, "in der Mitte verdeckt man keine");
            final Vec3 eine = d.inseln().getFirst();
            s.setPos(eine.x, eine.y, eine.z);
            h.assertTrue(d.verdecken(l) == 1 && !d.inseln().contains(eine), "hineingestellt");
            s.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            l.setBlock(BlockPos.containing(d.inseln().getFirst()), Blocks.STONE.defaultBlockState(), 2);
            h.assertTrue(d.verdecken(l) == 1 && d.inseln().size() == 1, "Block daraufgesetzt");
            fertig(h, p);
        });
    }

    /** Nachts macht der Lichtdrache weniger Schaden, und sein Ei bruetet nicht. */
    @GameTest(template = TEMPLATE, batch = "welle8d_nacht", timeoutTicks = 600)
    public static void lichtdracheNachts(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final ServerLevel l = h.getLevel();
            final long zeit = l.getDayTime();
            final Lichtdrache d = drache(h, FremdeEntities.LICHTDRACHE.get(), p, Drachenstufe.ERWACHSEN);
            final BlockPos oben = new BlockPos(p.getX(), l.getMaxBuildHeight() - 4, p.getZ());
            final float[] tags = new float[1];
            l.setDayTime(6000);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(l.isDay() && !d.getAttribute(Attributes.ATTACK_DAMAGE).hasModifier(Fremde.id("lichtdrache_nacht")), "Tag"))
                    .thenExecute(() -> {
                        tags[0] = d.skaliert(10);
                        h.assertTrue(DracheneiBlock.ortPasst(l, oben, Drachenelement.LICHT), "bei Tag unter freiem Himmel");
                        l.setDayTime(18000);
                    }).thenWaitUntil(() -> h.assertTrue(d.muede() && d.skaliert(10) < tags[0], "Nacht")).thenExecute(() -> {
                        final boolean schwach = Math.abs(d.skaliert(10) / tags[0] - 0.75f) < 0.01f;
                        final boolean brueten = DracheneiBlock.ortPasst(l, oben, Drachenelement.LICHT);
                        l.setDayTime(zeit);
                        h.assertTrue(schwach, "ein Viertel weniger");
                        h.assertFalse(brueten, "nachts bruetet das Ei nicht");
                        fertig(h, p);
                    });
        });
    }

    /** Im Dunkeln zehren die Schatten, und er springt heran. Licht schuetzt und macht ihn verwundbar. */
    @GameTest(template = TEMPLATE, batch = "welle8d_schatten", timeoutTicks = 600)
    public static void schattendracheUndLicht(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final ServerLevel l = h.getLevel();
            final Schattendrache d = drache(h, FremdeEntities.SCHATTENDRACHE.get(), p.west(6), Drachenstufe.ERWACHSEN);
            final Pig s = schwein(h, p.east(6));
            final float[] dunkel = new float[1];
            h.startSequence().thenWaitUntil(() -> TestHilfe.lichtDa(h, Schattendrache.imDunkeln(s) && !d.geblendet(), "dunkel"))
                    .thenWaitUntil(() -> TestHilfe.lichtDa(h, DracheneiBlock.ortPasst(l, p, Drachenelement.DUNKELHEIT), "Finsternis zum Brueten")).thenExecute(() -> {
                d.setHealth(d.getMaxHealth() / 2);
                final float leben = d.getHealth();
                frisch(s);
                h.assertTrue(d.schatten(l, List.of(s)) == 1 && s.hasEffect(MobEffects.DARKNESS) && d.getHealth() > leben, "zehrt und heilt sich");
                final double weit = d.distanceTo(s);
                h.assertTrue(d.schattensprung(l, s) && d.distanceTo(s) < weit - 3, "springt heran");
                dunkel[0] = verlust(d, () -> d.hurt(l.damageSources().mobAttack(s), 20));
                d.setPos(p.getX() - 5.5, p.getY(), p.getZ() + 0.5);
                for (final BlockPos q : List.of(p.offset(-8, 2, 0), p.offset(-6, 2, 3), p.offset(8, 1, 0)))
                {
                    l.setBlock(q, Blocks.GLOWSTONE.defaultBlockState(), Block.UPDATE_ALL);
                }
            }).thenWaitUntil(() -> h.assertTrue(!Schattendrache.imDunkeln(s) && d.geblendet(), "hell")).thenExecute(() -> {
                frisch(s);
                h.assertTrue(d.schatten(l, List.of(s)) == 0 && !d.schattensprung(l, s), "Licht schuetzt");
                h.assertFalse(DracheneiBlock.ortPasst(l, p.west(6), Drachenelement.DUNKELHEIT), "im Licht bruetet nichts");
                d.regeln().erhole();
                final float hell = verlust(d, () -> d.hurt(l.damageSources().mobAttack(s), 20));
                h.assertTrue(dunkel[0] > 0 && hell > dunkel[0] * 1.2f, "Licht schmerzt: " + hell + " statt " + dunkel[0]);
                fertig(h, p);
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8d_hort", timeoutTicks = 400)
    public static void horteUndHandel(final GameTestHelper h)
    {
        h.assertTrue(Drachenhort.waehleElement(false, true, 40, 0) == Drachenelement.DUNKELHEIT && Drachenhort.waehleElement(false, false, -40, 0.7) == Drachenelement.DUNKELHEIT
                && Drachenhort.waehleElement(false, false, -40, 0.3) == Drachenelement.ERDE && Drachenhort.waehleElement(false, false, -40, 0.95) == Drachenelement.FEUER, "wer wo wohnt");
        final BlockPos p = plattform(h, 12, Blocks.STONE, 15, 11, true);
        sobaldGeladen(h, p, 17, () -> {
            final ServerLevel l = h.getLevel();
            final HortDaten daten = HortDaten.get(l);
            final Schuppenaeltester alt = starr(h, FremdeEntities.SCHUPPENAELTESTER.get(), p.offset(12, 0, 12));
            for (final var e : Map.of(Drachenelement.LICHT, FremdeItems.LICHTDRACHENEI_ITEM, Drachenelement.DUNKELHEIT, FremdeItems.SCHATTENDRACHENEI_ITEM).entrySet())
            {
                final var angebot = alt.getOffers().stream().filter(o -> o.getResult().is(e.getValue().get())).findFirst().orElseThrow();
                final ItemStack herz = new ItemStack(FremdeItems.DRACHENHERZ.get());
                herz.set(Drachenherz.HERKUNFT, new Drachenherz.Herkunft(e.getKey(), Drachenstufe.ALT));
                h.assertTrue(angebot.satisfiedBy(herz, ItemStack.EMPTY), "Ei gegen das Herz: " + e.getKey());
                final EchterDrache d = Drachenhort.errichte(l, p, REGION, e.getKey(), Drachenstufe.ALT);
                h.assertTrue(d != null && d.element() == e.getKey() && d.schlaeft() && daten.hort(p).element() == e.getKey(), "Hort " + e.getKey());
                h.assertTrue(Drachenhort.klang(e.getKey(), "odem") != null, "Klang " + e.getKey());
                daten.entferne(p);
                l.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(p).inflate(10)).forEach(net.minecraft.world.entity.Entity::discard);
                l.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
            alt.discard();
            daten.setzeRuhe(REGION, 0);
            abbauen(h, p, 15, 11);
            h.succeed();
        });
    }

    /** Gaben der eigenen Drachen: Licht verkuerzt Schaedliches, Dunkelheit verbirgt. */
    @GameTest(template = TEMPLATE, batch = "welle8d_eigen", timeoutTicks = 400)
    public static void eigeneDrachenLichtUndDunkelheit(final GameTestHelper h)
    {
        inHalle(h, p -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.north(5));
            final EigeneDrachen liste = EigeneDrachen.get(l.getServer());
            final Jungdrache licht = eigener(h, p, s, Drachenelement.LICHT);
            h.assertTrue(licht.gestalt().equals("lichtdrache") && s.startRiding(licht, true), "Lichtdrache");
            s.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
            s.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 15));
            s.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200));
            s.addEffect(new MobEffectInstance(FremdeEffekte.FLUGBANN, 200));
            Drachengabe.auffrischen(s);
            h.assertTrue(s.hasEffect(MobEffects.NIGHT_VISION) && s.getEffect(MobEffects.POISON).getDuration() == 180 && !s.hasEffect(MobEffects.WEAKNESS), "Schaedliches kuerzer");
            h.assertTrue(s.getEffect(MobEffects.MOVEMENT_SPEED).getDuration() == 200 && s.getEffect(FremdeEffekte.FLUGBANN).getDuration() == 200, "Nuetzliches und Flugbann bleiben");
            s.removeAllEffects();
            s.stopRiding();
            licht.discard();
            liste.vergiss(s.getUUID());
            final Zombie z = starr(h, EntityType.ZOMBIE, p.east(5));
            final double offen = s.getVisibilityPercent(z);
            final Jungdrache dunkel = eigener(h, p, s, Drachenelement.DUNKELHEIT);
            h.assertTrue(dunkel.gestalt().equals("schattendrache") && s.startRiding(dunkel, true), "Schattendrache");
            h.assertTrue(Math.abs(s.getVisibilityPercent(z) - offen * 0.5) < 0.01, "halb so weit zu sehen");
            dunkel.setYRot(-90);
            dunkel.setHealth(50);
            s.setYRot(-90);
            s.setXRot(0);
            frisch(z);
            s.stopRiding();
            dunkel.yHeadRot = -90;
            dunkel.setTarget(z);
            h.assertTrue(dunkel.speien(l, true) == 1 && dunkel.getHealth() > 50, "Odem heilt ihn");
            liste.vergiss(s.getUUID());
            weg(h, s);
            fertig(h, p);
        });
    }
}
