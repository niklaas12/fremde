package fantasyserver.fremde.test;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.drache.Drachenbefehl;
import fantasyserver.fremde.drache.DracheneiBlock;
import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.drache.Drachengabe;
import fantasyserver.fremde.drache.Drachenherz;
import fantasyserver.fremde.drache.Drachenstufe;
import fantasyserver.fremde.drache.EigeneDrachen;
import fantasyserver.fremde.drache.Zureiten;
import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.entity.Erddrache;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Jungdrache;
import fantasyserver.fremde.entity.Schuppenaeltester;
import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.welt.FremdeDaten;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 8b: der eigene Drache. Ei, Bezwingen, Wachsen, Reiten, Fliegen, Rueckkehr (docs/fremde/13-echte-drachen.md, Abschnitte 5 und 6). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle8bTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 9;
    private static final int HOCH = 16;

    private static void mitSpieler(final GameTestHelper h, final BiConsumer<BlockPos, ServerPlayer> test)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, R, HOCH, true);
        sobaldGeladen(h, p, R + 2, () -> test.accept(p, ueberlebender(h, p.north(5))));
    }

    private static void fertig(final GameTestHelper h, final BlockPos p, final ServerPlayer s)
    {
        s.stopRiding();
        EigeneDrachen.get(h.getLevel().getServer()).vergiss(s.getUUID());
        weg(h, s);
        abbauen(h, p, R, HOCH);
        h.succeed();
    }

    private static Jungdrache eigener(final GameTestHelper h, final BlockPos p, final ServerPlayer s, final Drachenelement e, final Drachenstufe stufe, final boolean ei)
    {
        final Jungdrache d = starr(h, FremdeEntities.JUNGDRACHE.get(), p);
        d.praege(e, ei);
        if (!ei || stufe != Drachenstufe.JUNG)
        {
            d.setzeStufe(stufe, false);
        }
        d.setHealth(d.getMaxHealth());
        d.zaehmversuch(s, true);
        // Beim ersten Zaehmen kommt das Bestiarium in die Hand
        s.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return d;
    }

    private static ItemStack herz(final Drachenelement e, final Drachenstufe s)
    {
        final ItemStack i = new ItemStack(FremdeItems.DRACHENHERZ.get());
        i.set(Drachenherz.HERKUNFT, new Drachenherz.Herkunft(e, s));
        return i;
    }

    private static ItemStack gib(final Jungdrache d, final ServerPlayer s, final ItemStack stack)
    {
        s.setItemInHand(InteractionHand.MAIN_HAND, stack);
        d.mobInteract(s, InteractionHand.MAIN_HAND);
        return s.getMainHandItem();
    }

    /** Aus dem Ei bis heilig, mit Fleisch, Zeit und den richtigen Herzen. */
    @GameTest(template = TEMPLATE, batch = "welle8b_wachsen", timeoutTicks = 300)
    public static void ausDemEiBisHeilig(final GameTestHelper h)
    {
        mitSpieler(h, (p, s) -> {
            final Jungdrache d = eigener(h, p, s, Drachenelement.ERDE, Drachenstufe.JUNG, true);
            h.assertTrue(d.schluepfling() && d.getMaxHealth() == 20 && !d.reitbar(), "Schluepfling");
            d.wachse(Jungdrache.SATT);
            final int hungrig = d.wuchs();
            d.wachse(Jungdrache.TAG);
            h.assertTrue(hungrig == Jungdrache.SATT && d.wuchs() == hungrig, "hungrig waechst er nicht");
            h.assertTrue(gib(d, s, new ItemStack(Items.BEEF)).isEmpty(), "frisst Fleisch");
            d.setzeWuchs(Jungdrache.BIS_JUNG - 1);
            d.wachse(1);
            h.assertTrue(!d.schluepfling() && d.stufe() == Drachenstufe.JUNG && d.wuchs() == 0, "jung");
            d.wachse(Jungdrache.BIS_ERWACHSEN);
            h.assertTrue(d.stufe() == Drachenstufe.ERWACHSEN && d.reitbar() && d.getMaxHealth() == 100, "erwachsen");
            d.wachse(Jungdrache.BIS_URALT);
            h.assertTrue(d.stufe() == Drachenstufe.ERWACHSEN, "ohne Herz nicht weiter");
            h.assertFalse(gib(d, s, herz(Drachenelement.FEUER, Drachenstufe.ALT)).isEmpty(), "falsches Element");
            h.assertFalse(gib(d, s, herz(Drachenelement.ERDE, Drachenstufe.ERWACHSEN)).isEmpty(), "zu junges Herz");
            h.assertTrue(gib(d, s, herz(Drachenelement.ERDE, Drachenstufe.ALT)).isEmpty() && d.stufe() == Drachenstufe.ALT, "alt");
            h.assertFalse(gib(d, s, herz(Drachenelement.ERDE, Drachenstufe.URALT)).isEmpty(), "zu frueh fuer uralt");
            d.wachse(Jungdrache.BIS_URALT);
            h.assertTrue(gib(d, s, herz(Drachenelement.ERDE, Drachenstufe.URALT)).isEmpty() && d.stufe() == Drachenstufe.URALT, "uralt");
            h.assertFalse(gib(d, s, herz(Drachenelement.ERDE, Drachenstufe.HEILIG)).isEmpty(), "zu frueh fuer heilig");
            d.wachse(Jungdrache.BIS_HEILIG);
            h.assertFalse(gib(d, s, herz(Drachenelement.ERDE, Drachenstufe.URALT)).isEmpty(), "das Herz eines Uralten reicht nicht");
            h.assertTrue(gib(d, s, herz(Drachenelement.ERDE, Drachenstufe.HEILIG)).isEmpty() && d.stufe() == Drachenstufe.HEILIG && d.naechste() == null, "heilig");
            h.assertTrue(d.getMaxHealth() == 325 && d.tempo() > 1 && d.ausdauerMax() == 1500 && d.textur().equals("erddrache_heilig"), "Werte und Aussehen: " + d.getMaxHealth());
            d.gepaeck().setItem(3, new ItemStack(Items.DIAMOND, 5));
            h.assertTrue(gib(d, s, new ItemStack(Items.CHEST)).isEmpty() && d.hatTruhe(), "traegt eine Truhe");
            final CompoundTag tag = d.saveWithoutId(new CompoundTag());
            final Jungdrache neu = FremdeEntities.JUNGDRACHE.get().create(h.getLevel());
            neu.load(tag);
            h.assertTrue(neu.stufe() == Drachenstufe.HEILIG && neu.element() == Drachenelement.ERDE && neu.ausEi() && neu.getMaxHealth() == d.getMaxHealth()
                    && neu.gepaeck().getItem(3).getCount() == 5, "gespeichert");
            fertig(h, p, s);
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8b_grenze", timeoutTicks = 300)
    public static void bezwungenerHoechstensAlt(final GameTestHelper h)
    {
        mitSpieler(h, (p, s) -> {
            final Jungdrache d = eigener(h, p, s, Drachenelement.FEUER, Drachenstufe.ERWACHSEN, false);
            h.assertTrue(d.hoechstens() == Config.DRACHE_WILD.get().stufe && !d.ausEi(), "Grenze aus der Config");
            h.assertTrue(gib(d, s, herz(Drachenelement.FEUER, Drachenstufe.ALT)).isEmpty() && d.stufe() == Drachenstufe.ALT, "alt wird er");
            d.setzeWuchs(Jungdrache.BIS_URALT);
            h.assertFalse(gib(d, s, herz(Drachenelement.FEUER, Drachenstufe.URALT)).isEmpty(), "uralt nicht");
            h.assertTrue(d.stufe() == Drachenstufe.ALT && d.naechste() == null, "bleibt alt");
            fertig(h, p, s);
        });
    }

    /** Vier Mal festhalten. Wer nicht springt oder die Taste nur gedrueckt haelt, fliegt herunter. */
    @GameTest(template = TEMPLATE, batch = "welle8b_zureiten", timeoutTicks = 400)
    public static void jungenDrachenBezwingen(final GameTestHelper h)
    {
        mitSpieler(h, (p, s) -> {
            final ServerLevel l = h.getLevel();
            final Erddrache d = starr(h, FremdeEntities.ERDDRACHE.get(), p);
            d.setzeStufe(Drachenstufe.ERWACHSEN);
            h.assertTrue("drache.fremde.zaum.alt".equals(Zureiten.hindernis(d, s)), "nur junge");
            d.setzeStufe(Drachenstufe.JUNG);
            d.setHealth(d.getMaxHealth());
            h.assertTrue("drache.fremde.zaum.stark".equals(Zureiten.hindernis(d, s)), "nur geschwaechte");
            d.setHealth(d.getMaxHealth() * 0.2f);
            final Zureiten faul = Zureiten.beginne(d, s);
            h.assertTrue(faul != null && s.getVehicle() == d, "sitzt auf");
            s.setJumping(true);
            int n = 0;
            while (faul.tick(l))
            {
                n++;
            }
            h.assertTrue(n == Zureiten.BOCKT && s.getVehicle() == null, "Dauerdruecken hilft nicht: " + n);
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FremdeItems.DRACHENZAUMZEUG.get()));
            final Zureiten gut = Zureiten.beginne(d, s);
            n = 0;
            do
            {
                // Eine halbe Sekunde nach der Ansage springen
                s.setJumping(n % Zureiten.TAKT == Zureiten.ANSAGE + 10);
                n++;
            }
            while (gut.tick(l));
            h.assertTrue(d.isRemoved() && n == (Zureiten.RUNDEN - 1) * Zureiten.TAKT + Zureiten.BOCKT + 1, "bezwungen nach " + n);
            final Jungdrache mein = l.getEntitiesOfClass(Jungdrache.class, new AABB(p).inflate(R)).getFirst();
            h.assertTrue(mein.isOwnedBy(s) && mein.element() == Drachenelement.ERDE && !mein.ausEi() && !mein.schluepfling() && mein.stufe() == Drachenstufe.JUNG, "der eigene");
            h.assertFalse(s.getInventory().contains(new ItemStack(FremdeItems.DRACHENZAUMZEUG.get())), "Zaumzeug verbraucht");
            h.assertTrue(EigeneDrachen.platz(s), "ein zweiter ist moeglich");
            fertig(h, p, s);
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8b_ei", timeoutTicks = 300)
    public static void erddracheneiUndTausch(final GameTestHelper h)
    {
        mitSpieler(h, (p, s) -> {
            final ServerLevel l = h.getLevel();
            l.setBlock(p, FremdeItems.ERDDRACHENEI.get().defaultBlockState(), 2);
            h.assertTrue(DracheneiBlock.ortPasst(l, p, Drachenelement.ERDE) == (p.getY() < DracheneiBlock.TIEFE && !l.canSeeSky(p.above())), "tief unter der Erde");
            h.assertFalse(DracheneiBlock.ortPasst(l, p, Drachenelement.FEUER), "Feuer braucht Waerme");
            final Jungdrache d = DracheneiBlock.schluepfen(l, p, s, Drachenelement.ERDE);
            h.assertTrue(d.schluepfling() && d.element() == Drachenelement.ERDE && d.isOwnedBy(s), "Erdschluepfling");
            l.setBlock(p, FremdeItems.DRACHENEI.get().defaultBlockState(), 2);
            l.setBlock(p.east(), Blocks.CAMPFIRE.defaultBlockState(), 2);
            Config.DRACHE_JE_SPIELER.set(1);
            try
            {
                h.assertFalse(DracheneiBlock.brueten(l, p, l.getBlockState(p)), "mit Grenze 1 bruetet kein zweites");
            }
            finally
            {
                Config.DRACHE_JE_SPIELER.set(0);
            }
            h.assertTrue(DracheneiBlock.brueten(l, p, l.getBlockState(p)), "ohne Grenze bruetet auch das zweite");
            final Schuppenaeltester alt = starr(h, FremdeEntities.SCHUPPENAELTESTER.get(), p.south(4));
            final var angebot = alt.getOffers().stream().filter(o -> o.getResult().is(FremdeItems.ERDDRACHENEI_ITEM.get())).findFirst().orElseThrow();
            h.assertTrue(angebot.satisfiedBy(herz(Drachenelement.ERDE, Drachenstufe.ALT), ItemStack.EMPTY), "Herz eines alten Erddrachen");
            h.assertFalse(angebot.satisfiedBy(herz(Drachenelement.ERDE, Drachenstufe.ERWACHSEN), ItemStack.EMPTY)
                    || angebot.satisfiedBy(herz(Drachenelement.FEUER, Drachenstufe.ALT), ItemStack.EMPTY), "kein anderes");
            fertig(h, p, s);
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8b_flug", timeoutTicks = 300)
    public static void flugAusdauerUndBann(final GameTestHelper h)
    {
        Vec3 v = new Vec3(0, 0.5, 0);
        for (int i = 0; i < 60; i++)
        {
            v = Jungdrache.gleitflug(new Vec3(v.x, v.y - 0.08, v.z), new Vec3(1, 0, 0), true);
            h.assertTrue(v.y <= 0 && v.y >= -Jungdrache.SINKEN, "gleitend sinkt er immer");
        }
        for (int i = 0; i < 40; i++)
        {
            v = Jungdrache.kraftflug(v, new Vec3(1, 0, 0), 1, true, 0.8);
        }
        h.assertTrue(v.x > 0.75 && v.y > 0.4, "mit Kraft steigt er: " + v);
        mitSpieler(h, (p, s) -> {
            final Jungdrache d = eigener(h, p, s, Drachenelement.FEUER, Drachenstufe.ERWACHSEN, true);
            d.setNoAi(false);
            d.mobInteract(s, InteractionHand.MAIN_HAND);
            h.assertTrue(s.getVehicle() == d && d.getControllingPassenger() == s && d.hatKraft(s), "traegt seinen Besitzer");
            final Runnable schweben = () -> {
                d.setPos(p.getX() + 0.5, p.getY() + 9, p.getZ() + 0.5);
                d.setOnGround(false);
                d.aiStep();
            };
            for (int i = 0; i < 40; i++)
            {
                schweben.run();
            }
            h.assertTrue(d.inDerLuft() && d.isNoGravity() && d.ausdauerAnteil() < 1f, "schwebt und wird muede");
            h.assertTrue(Flugbann.fliegt(s, true) && Flugbann.fliegt(s, false), "zaehlt als Flug");
            h.assertFalse(Flugbann.gefuerchtet(s), "erwachsen noch keine Angst");
            Drachengabe.auffrischen(s);
            h.assertTrue(s.hasEffect(MobEffects.FIRE_RESISTANCE), "Gabe des Feuers");
            h.assertTrue(new Drachenbefehl(true).ausfuehren(s) && d.stuerzt() && !new Drachenbefehl(true).ausfuehren(s), "Sturz mit Pause");
            s.addEffect(new MobEffectInstance(FremdeEffekte.FLUGBANN, 200));
            h.assertFalse(d.hatKraft(s) || Flugbann.fliegt(s, true), "Flugbann nimmt die Kraft");
            s.removeEffect(FremdeEffekte.FLUGBANN);
            d.setzeStufe(Drachenstufe.ALT, false);
            h.assertTrue(Flugbann.gefuerchtet(s), "einen alten meiden die Himmelsjaeger");
            fertig(h, p, s);
        });
    }

    /** Linke Maustaste im Sattel: Der Drache beisst, worauf der Reiter zeigt, und verschont Zahmes. */
    @GameTest(template = TEMPLATE, batch = "welle8b_biss", timeoutTicks = 300)
    public static void bissAufBefehl(final GameTestHelper h)
    {
        mitSpieler(h, (p, s) -> {
            final Jungdrache d = eigener(h, p, s, Drachenelement.FEUER, Drachenstufe.ERWACHSEN, true);
            final Drachenbefehl biss = new Drachenbefehl(Drachenbefehl.Art.BISS);
            final boolean ohne = biss.ausfuehren(s);
            d.mobInteract(s, InteractionHand.MAIN_HAND);
            final Pig ziel = starr(h, EntityType.PIG, p.south(4));
            final Pig daneben = starr(h, EntityType.PIG, p.north(4));
            final Zombie feind = starr(h, EntityType.ZOMBIE, p.south(4).east(2));
            feind.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            s.setPos(d.getX(), d.getY() + 2, d.getZ());
            s.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, ziel.getBoundingBox().getCenter());
            final boolean erster = biss.ausfuehren(s);
            final boolean zweiter = biss.ausfuehren(s);
            final boolean trifft = !ziel.isAlive() || ziel.getHealth() < ziel.getMaxHealth();
            final boolean gegner = !feind.isAlive() || feind.getHealth() < feind.getMaxHealth();
            final boolean schont = daneben.getHealth() == daneben.getMaxHealth();
            java.util.stream.Stream.of(ziel, daneben, feind).forEach(net.minecraft.world.entity.Entity::discard);
            final var masse = d.getBbWidth();
            fertig(h, p, s);
            h.assertFalse(ohne, "nur im Sattel");
            h.assertTrue(erster && !zweiter, "beisst, dann kurze Pause");
            h.assertTrue(trifft && gegner && schont, "trifft das Ziel und den Gegner daneben, nicht das Vieh dahinter: " + trifft + gegner + schont);
            h.assertTrue(masse > 3, "erwachsen groesser als frueher: " + masse);
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8b_odem", timeoutTicks = 300)
    public static void odemSchontFreunde(final GameTestHelper h)
    {
        mitSpieler(h, (p, s) -> {
            final ServerLevel l = h.getLevel();
            final Jungdrache d = eigener(h, p, s, Drachenelement.FEUER, Drachenstufe.ERWACHSEN, true);
            d.setYRot(0);
            d.setYHeadRot(0);
            final Zombie feind = starr(h, EntityType.ZOMBIE, p.south(5));
            feind.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            final Pig vieh = starr(h, EntityType.PIG, p.south(4));
            d.setTarget(feind);
            final float vorher = feind.getHealth();
            h.assertTrue(d.speien(l, true) == 1 && feind.getHealth() < vorher && vieh.getHealth() == vieh.getMaxHealth() && !vieh.isOnFire(), "nur der Gegner brennt");
            h.assertFalse(d.trifft(s), "nie Spieler");
            h.assertTrue(l.getBlockStates(new AABB(p).inflate(7, 2, 7)).noneMatch(b -> b.is(net.minecraft.tags.BlockTags.FIRE) || b.is(FremdeItems.GLUTFEUER.get())), "kein Feuer am Boden");
            h.assertTrue(d.odemBeginnt() && !d.odemBeginnt(), "Pause danach");
            fertig(h, p, s);
        });
    }

    /** Beliebig viele, aus dem Ei und bezwungen. Sie tun einander nichts, und eine Grenze in der Config gilt fuer beide Wege. */
    @GameTest(template = TEMPLATE, batch = "welle8b_viele", timeoutTicks = 300)
    public static void beliebigVieleDrachen(final GameTestHelper h)
    {
        mitSpieler(h, (p, s) -> {
            final ServerLevel l = h.getLevel();
            final EigeneDrachen alle = EigeneDrachen.get(l.getServer());
            alle.vergiss(s.getUUID());
            h.assertTrue(Config.DRACHE_JE_SPIELER.getDefault() == 0, "ab Werk keine Grenze");
            final List<Jungdrache> meine = new ArrayList<>();
            for (int i = 0; i < 3; i++)
            {
                l.setBlock(p, FremdeItems.DRACHENEI.get().defaultBlockState(), 2);
                meine.add(DracheneiBlock.schluepfen(l, p, s, Drachenelement.FEUER));
            }
            for (int i = 0; i < 2; i++)
            {
                final EchterDrache wild = starr(h, FremdeEntities.ERDDRACHE.get(), p);
                wild.setzeStufe(Drachenstufe.JUNG);
                wild.setHealth(wild.getMaxHealth() * 0.2f);
                Config.DRACHE_JE_SPIELER.set(3 + i);
                try
                {
                    h.assertTrue("drache.fremde.voll".equals(Zureiten.hindernis(wild, s)), "Grenze " + (3 + i) + " erreicht");
                }
                finally
                {
                    Config.DRACHE_JE_SPIELER.set(0);
                }
                final Zureiten ritt = Zureiten.beginne(wild, s);
                h.assertTrue(ritt != null, "auch der naechste laesst sich zaehmen");
                meine.add(ritt.gewonnen(l));
            }
            h.assertTrue(alle.anzahl(s.getUUID()) == 5 && meine.stream().allMatch(d -> d.isAlive() && d.isOwnedBy(s)), "fuenf eigene: " + alle.anzahl(s.getUUID()));
            for (final Jungdrache a : meine)
            {
                h.assertTrue(meine.stream().noneMatch(b -> a.trifft(b) || a.wantsToAttack(b, s)), "sie tun einander nichts");
            }
            alle.streiche(meine.getFirst().getUUID());
            h.assertTrue(alle.anzahl(s.getUUID()) == 4, "einen freilassen laesst die anderen");
            meine.forEach(Jungdrache::discard);
            fertig(h, p, s);
        });
    }

    /** Er faellt, ruht und kehrt mit Stufe und Gepaeck zurueck. */
    @GameTest(template = TEMPLATE, batch = "welle8b_tod", timeoutTicks = 400)
    public static void kehrtZurueck(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 40, Blocks.STONE, R, 6, false);
        sobaldGeladen(h, p, R + 2, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p);
            final Jungdrache d = eigener(h, p.south(4), s, Drachenelement.ERDE, Drachenstufe.ALT, true);
            gib(d, s, new ItemStack(Items.CHEST));
            d.gepaeck().setItem(0, new ItemStack(Items.EMERALD, 7));
            final EigeneDrachen alle = EigeneDrachen.get(l.getServer());
            final long heute = FremdeDaten.get(l.getServer()).spieltag();
            d.kill();
            h.assertTrue(d.isDeadOrDying() && alle.ruht(d.getUUID()) && alle.anzahl(s.getUUID()) == 1, "ruht und zaehlt weiter");
            d.discard();
            s.setOnGround(true);
            h.startSequence().thenWaitUntil(() -> TestHilfe.lichtDa(h, l.canSeeSky(s.blockPosition()), "noch kein Himmel")).thenExecute(() -> {
                s.setOnGround(true);
                h.assertTrue(alle.zurueck(s, heute) == null, "nicht vor der Zeit");
                final EigeneDrachen geladen = EigeneDrachen.laden(alle.save(new CompoundTag(), l.registryAccess()), l.registryAccess());
                h.assertTrue(geladen.ruht(d.getUUID()), "gespeichert");
                final Jungdrache neu = (Jungdrache) alle.zurueck(s, heute + Config.DRACHE_RUHE.get());
                h.assertTrue(neu != null && neu.isAlive() && neu.stufe() == Drachenstufe.ALT && neu.isOwnedBy(s) && neu.getHealth() == neu.getMaxHealth()
                        && neu.gepaeck().getItem(0).getCount() == 7, "zurueck mit allem");
                h.assertTrue(alle.anzahl(s.getUUID()) == 1 && !alle.ruht(d.getUUID()), "zaehlt nur einmal");
                alle.vergiss(s.getUUID());
                weg(h, s);
                abbauen(h, p, R, 6);
                h.succeed();
            });
        });
    }
}
