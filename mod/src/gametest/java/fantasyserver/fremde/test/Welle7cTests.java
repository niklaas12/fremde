package fantasyserver.fremde.test;

import net.minecraft.world.entity.animal.Cow;
import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.ausruestung.AusruestungEreignisse;
import fantasyserver.fremde.ausruestung.Satz;
import fantasyserver.fremde.drache.Drachenblut;
import fantasyserver.fremde.drache.DracheneiBlock;
import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.drache.Drachenhort;
import fantasyserver.fremde.drache.DrachenhortBlock;
import fantasyserver.fremde.drache.DrachenhortBlockEntity;
import fantasyserver.fremde.drache.Drachenstufe;
import fantasyserver.fremde.drache.HortDaten;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.entity.Feuerdrache;
import fantasyserver.fremde.entity.Hortwaechter;
import fantasyserver.fremde.entity.Jungdrache;
import fantasyserver.fremde.entity.Schuppenaeltester;
import fantasyserver.fremde.entity.Schuppling;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.unruhe.UnruheDaten;
import fantasyserver.fremde.welt.FremdeDaten;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.BiConsumer;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.ohneKrit;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Welle 7c: Drachenhort, Feuerdrache, Hortwaechter, Jungdrache und was der Hort hergibt (docs/fremde/12-drachen.md, Abschnitt 12).
 * Der EchterDrache wirkt weit: Jeder Test mit einem Hort liegt in einem Batch fuer sich.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle7cTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "welle7c";
    private static final int HALLE = 13;
    private static final int HOCH = 9;
    private static final long REGION = 7_770_777L;

    /** Halle mit Hort, schlafendem Drachen und Waechtern. Der Hort liegt in der Mitte. */
    private static void mitHort(final GameTestHelper h, final BiConsumer<BlockPos, EchterDrache> test)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, HALLE, HOCH, true);
        sobaldGeladen(h, p, HALLE + 2, () -> {
            final EchterDrache d = Drachenhort.errichte(h.getLevel(), p, REGION, Drachenelement.FEUER, Drachenstufe.ERWACHSEN);
            h.assertTrue(d != null, "Hort laesst sich errichten");
            // Der Hort ist im naechsten Tick ueber die Wesenliste auffindbar
            h.startSequence().thenIdle(2).thenExecute(() -> test.accept(p, d));
        });
    }

    private static void aufraeumen(final GameTestHelper h, final BlockPos p, final ServerPlayer... spieler)
    {
        HortDaten.get(h.getLevel()).entferne(p);
        HortDaten.get(h.getLevel()).setzeRuhe(REGION, 0);
        for (final ServerPlayer s : spieler)
        {
            weg(h, s);
        }
        abbauen(h, p, HALLE, HOCH);
    }

    private static List<Hortwaechter> waechter(final GameTestHelper h, final BlockPos p)
    {
        return h.getLevel().getEntitiesOfClass(Hortwaechter.class, new AABB(p).inflate(HALLE), w -> p.equals(w.hort()));
    }

    /** Fuehrt etwas aus, waehrend jeder Ort als bewohnt gilt. Nur innerhalb eines Ticks. */
    private static void bewohnt(final Runnable was)
    {
        final double alt = Config.RUHE_SCHWELLE.get();
        Config.RUHE_SCHWELLE.set(0.0);
        try
        {
            was.run();
        }
        finally
        {
            Config.RUHE_SCHWELLE.set(alt);
        }
    }

    /** Frisch angemeldete Spieler sind 60 Ticks lang unverwundbar. */
    private static void sobaldVerwundbar(final GameTestHelper h, final Runnable test)
    {
        h.startSequence().thenIdle(65).thenExecute(test);
    }

    // ---------------------------------------------------------------- Hort

    @GameTest(template = TEMPLATE, batch = "welle7c_hort", timeoutTicks = 200)
    public static void hortEntsteht(final GameTestHelper h)
    {
        mitHort(h, (p, d) -> {
            final ServerLevel l = h.getLevel();
            final BlockState hort = l.getBlockState(p);
            h.assertTrue(hort.is(FremdeItems.DRACHENHORT.get()) && hort.getValue(DrachenhortBlock.BEWACHT), "bewachter Hort");
            h.assertTrue(d.schlaeft() && Drachenhort.drache(l, p) == d, "Drache schlaeft an seinem Hort");
            final List<Hortwaechter> w = waechter(h, p);
            h.assertTrue(w.size() >= 2 && w.size() <= 3 && w.stream().allMatch(Hortwaechter::schlaeft), "zwei bis drei schlafende Waechter: " + w.size());
            final ServerPlayer s = ueberlebender(h, p.offset(-11, 0, -11));
            h.assertTrue(hort.getDestroyProgress(s, l, p) == 0f, "bewacht nicht abbaubar");
            l.explode(null, p.getX() + 0.5, p.getY() + 1.5, p.getZ() + 0.5, 4f, net.minecraft.world.level.Level.ExplosionInteraction.BLOCK);
            h.assertTrue(l.getBlockState(p).is(FremdeItems.DRACHENHORT.get()), "bewacht nicht sprengbar");
            h.assertTrue(HortDaten.get(l).naechster(p.offset(100, 0, 0), Drachenhort.ABSTAND) != null, "Abstand gilt");
            final HortDaten kopie = HortDaten.laden(HortDaten.get(l).save(new CompoundTag(), l.registryAccess()), l.registryAccess());
            h.assertTrue(kopie.hort(p) != null && kopie.hort(p).drache().equals(d.getUUID()) && kopie.hort(p).region() == REGION, "gespeichert");
            aufraeumen(h, p, s);
            h.succeed();
        });
    }

    /** Ansehen ist erlaubt, Hineinlegen auch. Wer etwas nimmt, weckt den Drachen, und der merkt sich den Dieb. */
    @GameTest(template = TEMPLATE, batch = "welle7c_frevel", timeoutTicks = 200)
    public static void frevelWeckt(final GameTestHelper h)
    {
        mitHort(h, (p, d) -> {
            final ServerLevel l = h.getLevel();
            waechter(h, p).forEach(w -> w.setNoAi(true));
            final ServerPlayer s = ueberlebender(h, p.north(3));
            final DrachenhortBlockEntity truhe = (DrachenhortBlockEntity) l.getBlockEntity(p);
            truhe.unpackLootTable(null);
            truhe.clearContent();
            truhe.setItem(0, new ItemStack(Items.GOLD_INGOT, 8));
            s.openMenu(truhe);
            h.assertTrue(d.schlaeft(), "Ansehen weckt nicht");
            truhe.setItem(1, new ItemStack(Items.DIRT));
            h.assertTrue(d.schlaeft(), "Hineinlegen weckt nicht");
            h.assertFalse(truhe.canTakeItem(new HopperBlockEntity(p, Blocks.HOPPER.defaultBlockState()), 0, truhe.getItem(0)), "Trichter bleiben draussen");
            s.containerMenu.clicked(0, 0, ClickType.QUICK_MOVE, s);
            final long heute = FremdeDaten.get(l.getServer()).spieltag();
            h.assertTrue(s.getInventory().countItem(Items.GOLD_INGOT) == 8, "Gold genommen");
            h.assertTrue(!d.schlaeft() && d.verfolgt(s) && d.getTarget() == s, "Drache wach und hinter dem Dieb her");
            h.assertTrue(HortDaten.get(l).hort(p).dieb(s.getUUID(), heute + Drachenhort.DIEB_TAGE - 1), "Dieb gemerkt");
            h.assertFalse(HortDaten.get(l).hort(p).dieb(s.getUUID(), heute + Drachenhort.DIEB_TAGE + 1), "aber nicht ewig");
            aufraeumen(h, p, s);
            h.succeed();
        });
    }

    /** Zuhause ist kein Freifahrtschein: Der Drache greift den Dieb auch dort an, aber nur ihn, und die Unruhe steigt. */
    @GameTest(template = TEMPLATE, batch = "welle7c_kreisen", timeoutTicks = 200)
    public static void diebBringtUnruheNachHause(final GameTestHelper h)
    {
        mitHort(h, (p, d) -> {
            final ServerLevel l = h.getLevel();
            d.setNoAi(true);
            waechter(h, p).forEach(w -> w.setNoAi(true));
            final ServerPlayer s = ueberlebender(h, p.north(3));
            final ServerPlayer nachbar = ueberlebender(h, p.south(3));
            final Cow kuh = starr(h, EntityType.COW, p.east(3));
            final long region = Unruhe.region(s.blockPosition());
            final long jetzt = FremdeDaten.get(l.getServer()).aktiveTicks();
            final double vorher = Unruhe.wert(l.getServer(), s.blockPosition());
            final double schwelle = Config.RUHE_SCHWELLE.get();
            final double minute;
            final boolean greiftAn;
            final boolean andere;
            UnruheDaten.get(l.getServer()).setze(region, 0, jetzt);
            Config.RUHE_SCHWELLE.set(0.0);
            try
            {
                d.verfolge(s);
                greiftAn = d.getTarget() == s && d.schadet(s);
                andere = d.canAttack(nachbar) || d.schadet(nachbar) || d.schadet(kuh);
                for (int i = 0; i < EchterDrache.HEIMSUCHEN_TAKT; i++)
                {
                    d.jagen(l);
                }
                minute = Unruhe.wert(l.getServer(), s.blockPosition());
            }
            finally
            {
                Config.RUHE_SCHWELLE.set(schwelle);
                UnruheDaten.get(l.getServer()).setze(region, vorher, jetzt);
            }
            kuh.discard();
            aufraeumen(h, p, s, nachbar);
            h.assertTrue(greiftAn, "den Dieb greift er auch zuhause an");
            h.assertFalse(andere, "Nachbarn und Vieh laesst er in Ruhe");
            h.assertTrue(Math.abs(minute - EchterDrache.HEIMSUCHEN_UNRUHE) < 1e-6, "eine Minute Jagd: " + minute);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle7c_laerm", timeoutTicks = 200)
    public static void laermWecktUndHeimkehr(final GameTestHelper h)
    {
        mitHort(h, (p, d) -> {
            final ServerLevel l = h.getLevel();
            d.setNoAi(true);
            waechter(h, p).forEach(w -> w.setNoAi(true));
            final ServerPlayer s = ueberlebender(h, p.north(6));
            for (int i = 0; i < EchterDrache.LAERM_SCHWELLE; i++)
            {
                h.assertTrue(d.schlaeft(), "schlaeft noch bei " + i);
                final BlockPos q = p.offset(-6 + i, 0, 6);
                l.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
                CommonHooks.fireBlockBreak(l, s.gameMode.getGameModeForPlayer(), s, q, l.getBlockState(q));
            }
            h.assertTrue(!d.schlaeft() && d.getTarget() == s, "Laerm weckt ihn");
            h.assertTrue(waechter(h, p).stream().noneMatch(Hortwaechter::schlaeft), "Waechter wachen mit auf");
            d.moveTo(p.getX() + 9.5, p.getY(), p.getZ() + 9.5);
            d.heimkehren(l);
            h.assertTrue(d.schlaeft() && d.getTarget() == null && d.distanceToSqr(Vec3.atCenterOf(p)) < 36, "wieder am Hort und schlaeft");
            h.assertTrue(d.hurt(l.damageSources().playerAttack(s), 1f) && !d.schlaeft() && d.getTarget() == s, "ein Schlag weckt ihn");
            aufraeumen(h, p, s);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle7c_tod", timeoutTicks = 200)
    public static void todGibtHortFrei(final GameTestHelper h)
    {
        mitHort(h, (p, d) -> {
            final ServerLevel l = h.getLevel();
            d.kill();
            h.assertFalse(l.getBlockState(p).getValue(DrachenhortBlock.BEWACHT), "Hort frei");
            h.assertTrue(HortDaten.get(l).hort(p) == null, "Hort ausgetragen");
            h.assertTrue(HortDaten.get(l).ruhtBis(REGION) == FremdeDaten.get(l.getServer()).spieltag() + Config.HORT_ABKLING.get(), "Region ruht");
            final ServerPlayer s = ueberlebender(h, p.north(4));
            h.assertTrue(l.getBlockState(p).getDestroyProgress(s, l, p) > 0f, "jetzt abbaubar");
            aufraeumen(h, p, s);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle7c_kampf", timeoutTicks = 400)
    public static void kampfDesDrachen(final GameTestHelper h)
    {
        mitHort(h, (p, d) -> {
            final ServerLevel l = h.getLevel();
            waechter(h, p).forEach(net.minecraft.world.entity.Entity::discard);
            d.setNoAi(true);
            ohneKrit(d);
            d.moveTo(p.getX() - 5.5, p.getY(), p.getZ() + 0.5, -90, 0);
            d.setYHeadRot(-90);
            l.removeBlock(p, false);
            final ServerPlayer s = ueberlebender(h, p.offset(-1, 0, 0));
            sobaldVerwundbar(h, () -> {
                h.assertFalse(d.canAttack(s), "schlafend greift er nicht an");
                d.wecke(s);
                h.assertTrue(d.getTarget() == s, "waches Ziel");
                bewohnt(() -> {
                    h.assertFalse(d.erreichbar(s), "an bewohnten Orten kein Ziel");
                    h.assertTrue(d.speien(l, true) == 0 && d.schwanzhieb() == 0 && s.getHealth() == s.getMaxHealth(), "an bewohnten Orten kein Schaden");
                });
                h.assertTrue(d.speien(l, false) == 0, "nur Flammen");
                h.assertTrue(d.speien(l, true) == 1 && s.getHealth() < s.getMaxHealth() && s.getRemainingFireTicks() > 0, "Feuerodem trifft und zuendet an");
                s.setHealth(s.getMaxHealth());
                s.invulnerableTime = 0;
                h.assertTrue(d.schwanzhieb() == 1, "Schwanzhieb trifft");
                s.setHealth(s.getMaxHealth());
                s.invulnerableTime = 0;
                h.assertTrue(d.stossen(s) && s.getHealth() < s.getMaxHealth(), "Sturz trifft");
                final BlockPos holz = p.offset(5, 0, 5);
                l.setBlock(holz.below(), Blocks.OAK_PLANKS.defaultBlockState(), 2);
                h.assertFalse(Feuerdrache.entzuende(l, holz), "Holz brennt nicht");
                h.assertFalse(d.hurt(l.damageSources().lava(), 4f), "Feuer tut ihm nichts");
                aufraeumen(h, p, s);
                h.succeed();
            });
        });
    }

    /** Aufrecht hoeren sie ihn, schleichend nicht. */
    @GameTest(template = TEMPLATE, batch = "welle7c_waechter", timeoutTicks = 300)
    public static void waechterHoeren(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, HALLE, 5, true);
        sobaldGeladen(h, p, HALLE + 2, () -> {
            final Hortwaechter w = setze(h, FremdeEntities.HORTWAECHTER.get(), p);
            w.setzeHort(p);
            final ServerPlayer s = ueberlebender(h, p.east(5));
            s.setShiftKeyDown(true);
            h.startSequence().thenExecuteFor(30, () -> h.assertTrue(w.schlaeft(), "Schleichen weckt nicht"))
                    .thenExecute(() -> s.setShiftKeyDown(false))
                    .thenWaitUntil(() -> h.assertTrue(!w.schlaeft() && w.getTarget() == s, "Schritte wecken ihn")).thenExecute(() -> {
                        aufraeumen(h, p, s);
                        h.succeed();
                    });
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void hoehleGrossGenug(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, 7, 7, true);
        sobaldGeladen(h, p, 9, () -> {
            final ServerLevel l = h.getLevel();
            // canSeeSky haengt am Himmelslicht, das ein eigener Thread berechnet
            h.startSequence().thenWaitUntil(() -> TestHilfe.lichtDa(h, !l.canSeeSky(p), "noch hell")).thenExecute(() -> {
                h.assertTrue(Drachenhort.hoehle(l, p) && Drachenhort.bett(l, p, Drachenelement.FEUER, Drachenstufe.ERWACHSEN) != null, "grosse Hoehle passt");
                for (final BlockPos q : BlockPos.betweenClosed(p.offset(-6, 3, -6), p.offset(6, 3, 6)))
                {
                    l.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
                }
                h.assertFalse(Drachenhort.hoehle(l, p), "zu niedrig");
                abbauen(h, p, 7, 7);
                h.succeed();
            });
        });
    }

    /** Alle Gruende, aus denen kein Hort entsteht, der Reihe nach. Dazu die Karte: Ab Ring 3 kennt ein Schuppling den Weg. */
    @GameTest(template = TEMPLATE, batch = "welle7c_regeln", timeoutTicks = 200)
    public static void regelnFuerDenOrt(final GameTestHelper h)
    {
        final ServerLevel l = h.getLevel();
        final BlockPos spawn = l.getSharedSpawnPos();
        h.assertTrue(Drachenhort.pruefe(l, spawn) == Drachenhort.Grund.RING && Drachenhort.fuerKarte(l, spawn) == null, "nahe am Spawn nie");
        final BlockPos fern = spawn.offset(60_000, 0, 60_000);
        final long region = Unruhe.region(fern);
        final UnruheDaten unruhe = UnruheDaten.get(l.getServer());
        final HortDaten horte = HortDaten.get(l);
        final long jetzt = FremdeDaten.get(l.getServer()).aktiveTicks();
        final long heute = FremdeDaten.get(l.getServer()).spieltag();
        unruhe.setze(region, 0, jetzt);
        h.assertTrue(Drachenhort.pruefe(l, fern) == Drachenhort.Grund.UNRUHE, "nur in erwachten Regionen");
        unruhe.setze(region, 100, jetzt);
        h.assertTrue(Drachenhort.pruefe(l, fern) == Drachenhort.Grund.JA, "hier darf er: " + Drachenhort.pruefe(l, fern));
        bewohnt(() -> h.assertTrue(Drachenhort.pruefe(l, fern) == Drachenhort.Grund.BEWOHNT, "nie an bewohnten Orten"));
        horte.setzeRuhe(region, heute + 1);
        h.assertTrue(Drachenhort.pruefe(l, fern) == Drachenhort.Grund.RUHE, "die Region ruht");
        horte.setzeRuhe(region, 0);
        final BlockPos hort = fern.offset(300, 0, 0);
        horte.neu(hort, region, java.util.UUID.randomUUID(), Drachenelement.FEUER, Drachenstufe.ERWACHSEN);
        h.assertTrue(Drachenhort.pruefe(l, fern) == Drachenhort.Grund.NAH, "zu nah am naechsten Hort");
        h.assertTrue(hort.equals(Drachenhort.fuerKarte(l, fern)), "die Karte fuehrt hin");
        horte.entferne(hort);
        unruhe.setze(region, 0, jetzt);
        h.succeed();
    }

    // ---------------------------------------------------------------- Ei und Jungdrache

    @GameTest(template = TEMPLATE, batch = "welle7c_ei", timeoutTicks = 200)
    public static void eiReiftNurWarm(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, 6, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.north(3));
            l.setBlock(p, FremdeItems.DRACHENEI.get().defaultBlockState(), 2);
            h.assertFalse(DracheneiBlock.brueten(l, p, l.getBlockState(p)), "kalt reift nichts");
            l.setBlock(p.east(), Blocks.CAMPFIRE.defaultBlockState(), 2);
            h.assertTrue(DracheneiBlock.brueten(l, p, l.getBlockState(p)) && l.getBlockState(p).getValue(DracheneiBlock.SCHLUPF) == 1, "Stufe 1");
            h.assertTrue(DracheneiBlock.brueten(l, p, l.getBlockState(p)) && l.getBlockState(p).getValue(DracheneiBlock.SCHLUPF) == 2, "Stufe 2");
            h.assertTrue(DracheneiBlock.brueten(l, p, l.getBlockState(p)) && l.getBlockState(p).isAir(), "geschluepft");
            final List<Jungdrache> junge = l.getEntitiesOfClass(Jungdrache.class, new AABB(p).inflate(3));
            h.assertTrue(junge.size() == 1 && junge.getFirst().isOwnedBy(s) && junge.getFirst().schluepfling() && junge.getFirst().ausEi(), "ein zahmer Schluepfling");
            weg(h, s);
            abbauen(h, p, 6, 5);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Beute

    @GameTest(template = TEMPLATE, batch = "welle7c_blut", timeoutTicks = 400)
    public static void drachenblutUndLindenblatt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, 8, 5, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p);
            sobaldVerwundbar(h, () -> {
                final ItemStack rest = new ItemStack(FremdeItems.DRACHENBLUT.get()).finishUsingItem(l, s);
                h.assertTrue(rest.is(Items.GLASS_BOTTLE), "leere Flasche bleibt");
                h.assertTrue(s.hasEffect(FremdeEffekte.DRACHENBLUT) && s.hasEffect(MobEffects.FIRE_RESISTANCE)
                        && s.getEffect(MobEffects.DAMAGE_RESISTANCE).getAmplifier() == 1, "Wirkung");
                // Blick nach Sueden: Norden liegt hinten
                final Pig hinten = starr(h, EntityType.PIG, p.north(2));
                final Pig vorn = starr(h, EntityType.PIG, p.south(2));
                h.assertTrue(Drachenblut.vonHinten(s, l.damageSources().mobAttack(hinten)) && !Drachenblut.vonHinten(s, l.damageSources().mobAttack(vorn)), "Lindenblatt");
                s.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                ohneKrit(hinten);
                ohneKrit(vorn);
                final float a = schaden(s, l.damageSources().mobAttack(vorn));
                final float b = schaden(s, l.damageSources().mobAttack(hinten));
                h.assertTrue(Math.abs(b - a * Drachenblut.LINDENBLATT) < 0.05f, "von hinten mehr: " + a + " / " + b);
                h.assertTrue(Drachenblut.voegel(s) == null, "ohne Vogel kein Hinweis");
                starr(h, EntityType.PARROT, p.east(2));
                final BlockPos truhe = p.offset(4, 0, 4);
                l.setBlock(truhe, Blocks.CHEST.defaultBlockState(), 2);
                final var kiste = (net.minecraft.world.level.block.entity.ChestBlockEntity) l.getBlockEntity(truhe);
                h.assertTrue(Drachenblut.voegel(s) == null, "geoeffnete Truhen sind kein Versteck");
                kiste.setLootTable(DrachenhortBlockEntity.beute(Drachenelement.FEUER, Drachenstufe.ERWACHSEN), 1L);
                h.assertTrue(truhe.equals(Drachenblut.voegel(s)), "der Vogel zeigt auf das Versteck");
                weg(h, s);
                abbauen(h, p, 8, 5);
                h.succeed();
            });
        });
    }

    private static float schaden(final ServerPlayer s, final net.minecraft.world.damagesource.DamageSource quelle)
    {
        s.setHealth(s.getMaxHealth());
        s.invulnerableTime = 0;
        s.hurt(quelle, 6f);
        return s.getMaxHealth() - s.getHealth();
    }

    @GameTest(template = TEMPLATE, batch = "welle7c_herz", timeoutTicks = 400)
    public static void drachenherzRuhtTagelang(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, 5, 5, true);
        sobaldGeladen(h, p, 7, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            sobaldVerwundbar(h, () -> {
                s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(FremdeItems.DRACHENHERZ.get()));
                s.hurt(h.getLevel().damageSources().magic(), 1000f);
                h.assertTrue(s.isAlive() && s.getHealth() == Drachenblut.HERZ_LEBEN, "gerettet");
                h.assertTrue(s.hasEffect(MobEffects.WEAKNESS) && !s.hasEffect(MobEffects.REGENERATION), "geschwaecht statt geheilt");
                h.assertFalse(Drachenblut.herzSchlaegt(s), "danach ruht das Herz");
                final var bleibt = s.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
                final long heute = bleibt.getLong("fremde.drachenherz");
                bleibt.putLong("fremde.drachenherz", heute - Drachenblut.HERZ_RUHE + 1);
                h.assertFalse(Drachenblut.herzSchlaegt(s), "auch am letzten Tag der Ruhe noch nicht");
                bleibt.putLong("fremde.drachenherz", heute - Drachenblut.HERZ_RUHE);
                h.assertTrue(Drachenblut.herzSchlaegt(s), "danach wieder");
                s.invulnerableTime = 0;
                s.hurt(h.getLevel().damageSources().magic(), 1000f);
                h.assertTrue(s.isDeadOrDying(), "beim zweiten Mal nicht");
                weg(h, s);
                abbauen(h, p, 5, 5);
                h.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void tauschUndKarte(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 30, Blocks.STONE, 5, 5, true);
        sobaldGeladen(h, p, 7, () -> {
            final Schuppenaeltester alt = starr(h, FremdeEntities.SCHUPPENAELTESTER.get(), p);
            h.assertTrue(alt.getOffers().stream().anyMatch(o -> o.getResult().is(FremdeItems.DRACHENEI_ITEM.get()) && o.getCostA().is(FremdeItems.DRACHENHERZ.get())),
                    "Drachenherz gegen Drachenei");
            final Schuppling a = starr(h, FremdeEntities.SCHUPPLING.get(), p.east(2));
            a.getOffers();
            a.karteAnbieten(h.getLevel());
            h.assertTrue(a.getOffers().stream().noneMatch(o -> o.getResult().is(Items.FILLED_MAP)), "ohne Hort keine Karte");
            final var karte = Drachenhort.karte(h.getLevel(), p);
            h.assertTrue(karte.getResult().is(Items.FILLED_MAP) && karte.getCostA().is(Items.GOLD_INGOT) && karte.getCostB().is(Items.COMPASS), "Karte kostet Gold und Kompass");
            abbauen(h, p, 5, 5);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle7c_ruestung", timeoutTicks = 400)
    public static void drachenruestungGegenFeuer(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, 5, 5, true);
        sobaldGeladen(h, p, 7, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            sobaldVerwundbar(h, () -> {
                final float ohne = schaden(s, h.getLevel().damageSources().onFire());
                s.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Ausruestung.RUESTUNGEN.get(Satz.DRACHEN).get(ArmorItem.Type.HELMET).get()));
                s.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ausruestung.RUESTUNGEN.get(Satz.DRACHEN).get(ArmorItem.Type.BOOTS).get()));
                final float mit = schaden(s, h.getLevel().damageSources().onFire());
                h.assertTrue(Math.abs(mit - ohne * (1 - 2 * AusruestungEreignisse.DRACHEN_FEUER)) < 0.05f, "zwei Teile gegen Feuer: " + ohne + " / " + mit);
                weg(h, s);
                abbauen(h, p, 5, 5);
                h.succeed();
            });
        });
    }
}
