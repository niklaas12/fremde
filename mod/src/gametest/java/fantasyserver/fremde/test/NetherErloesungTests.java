package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.Aschkraehe;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Frostwolf;
import fantasyserver.fremde.entity.Moosbock;
import fantasyserver.fremde.entity.Namenloser;
import fantasyserver.fremde.entity.Nebelkroete;
import fantasyserver.fremde.fluch.Erloesung;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 10b, Schritt 3: Erloesen mit Seelenbalsam (docs/fremde/16-welle10b-nether.md, Abschnitt 4). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NetherErloesungTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 14;
    private static final int HOCH = 8;

    private NetherErloesungTests()
    {
    }

    /** Gibt den Balsam: erst zu frueh, dann zur rechten Zeit. */
    private static void erloese(final GameTestHelper h, final ServerPlayer s, final Mob m)
    {
        final String wer = m.getType().toShortString();
        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ausruestung.SEELENBALSAM.get(), 2));
        m.setHealth(m.getMaxHealth());
        s.interactOn(m, InteractionHand.MAIN_HAND);
        h.assertTrue(!Erloesung.laeuft(m) && s.getMainHandItem().getCount() == 2, wer + ": zu stark, nichts verbraucht");
        m.setHealth(m.getMaxHealth() * Erloesung.SCHWACH);
        s.interactOn(m, InteractionHand.MAIN_HAND);
        h.assertTrue(Erloesung.laeuft(m) && s.getMainHandItem().getCount() == 1, wer + ": beginnt, ein Balsam verbraucht");
        s.interactOn(m, InteractionHand.MAIN_HAND);
        h.assertTrue(s.getMainHandItem().getCount() == 1, wer + ": ein zweiter wird nicht verschwendet");
        final float vor = m.getHealth();
        m.hurt(h.getLevel().damageSources().playerAttack(s), 5);
        h.assertTrue(m.getHealth() == vor && m.getTarget() == null, wer + ": nimmt keinen Schaden und wehrt sich nicht");
    }

    /** Aus fuenf Verfluchten werden wieder Tiere: zahm, mit Russspur, und sie verschwinden nie. */
    @GameTest(template = TEMPLATE, batch = "nether_erloesen_a", timeoutTicks = 600)
    public static void verfluchteWerdenWiederTiere(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Map<EntityType<? extends Mob>, EntityType<? extends Mob>> soll = new LinkedHashMap<>();
            soll.put(FremdeEntities.RUSSBOCK.get(), FremdeEntities.MOOSBOCK.get());
            soll.put(FremdeEntities.SCHLACKENKROETE.get(), FremdeEntities.NEBELKROETE.get());
            soll.put(FremdeEntities.PECHKRAEHE.get(), FremdeEntities.ASCHKRAEHEN.get());
            soll.put(FremdeEntities.RAUCHFALTER.get(), FremdeEntities.GLUTFALTER.get());
            soll.put(FremdeEntities.KETTENHUND.get(), FremdeEntities.FROSTWOLF.get());
            final List<Mob> da = new ArrayList<>();
            for (final EntityType<? extends Mob> art : soll.keySet())
            {
                final Mob m = setze(h, art, p.offset(da.size() * 4 - 8, 0, 3));
                if (art == FremdeEntities.RUSSBOCK.get())
                {
                    m.setCustomName(Component.literal("Testname"));
                }
                erloese(h, s, m);
                da.add(m);
            }
            h.startSequence().thenExecuteFor(100, () -> da.forEach(m -> h.assertTrue(m.isAlive() && m.isNoAi() && (m.tickCount < 2 || m.isFullyFrozen()), "steht zitternd da")))
                    .thenExecute(() -> da.forEach(m -> Erloesung.verkuerze(m, 3)))
                    .thenExecuteAfter(6, () -> {
                        int i = 0;
                        for (final Map.Entry<EntityType<? extends Mob>, EntityType<? extends Mob>> e : soll.entrySet())
                        {
                            final String wer = e.getKey().toShortString();
                            h.assertTrue(da.get(i++).isRemoved(), wer + " ist fort");
                            final List<Entry> neu = finde(h, p, e.getValue());
                            h.assertTrue(neu.size() == 1, "aus " + wer + " wurde ein Tier: " + neu.size());
                            final Mob t = neu.getFirst().mob;
                            h.assertTrue(Erloesung.erloest(t) && t.isPersistenceRequired() && !((FremdWesen) t).wild() && !t.isNoAi(), wer + ": zahm und bleibt");
                            final Mob kopie = e.getValue().create(h.getLevel());
                            kopie.load(t.saveWithoutId(new CompoundTag()));
                            h.assertTrue(Erloesung.erloest(kopie), wer + ": die Spur bleibt nach dem Laden");
                            t.setTarget(s);
                            h.assertTrue(t instanceof Frostwolf || t.getTarget() == null, wer + " wehrt sich nicht gegen Spieler");
                            h.assertTrue(Bestiarium.wissen(s).eintrag(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getKey())).stufe() == BestiariumWissen.ERFORSCHT,
                                    wer + ": zaehlt im Bestiarium wie Zaehmen");
                            if (t instanceof Moosbock b)
                            {
                                h.assertTrue(b.zahm() && b.getCustomName() != null && b.getCustomName().getString().equals("Testname"), "Moosbock zahm, behaelt seinen Namen");
                            }
                            if (t instanceof Frostwolf w)
                            {
                                h.assertTrue(w.isTame() && w.isOwnedBy(s), "der Frostwolf gehoert dem Retter");
                            }
                            if (t instanceof Aschkraehe k)
                            {
                                h.assertTrue(k.zahm() && s.getUUID().equals(k.besitzer()), "die Aschkraehe auch");
                            }
                            if (t instanceof Nebelkroete n)
                            {
                                h.assertTrue(n.quake(h.getLevel()).isEmpty(), "die Kroete nebelt niemanden ein");
                            }
                        }
                        weg(h, s);
                        abbauen(h, p, R, HOCH);
                        h.succeed();
                    });
        });
    }

    private record Entry(Mob mob)
    {
    }

    private static List<Entry> finde(final GameTestHelper h, final BlockPos p, final EntityType<? extends Mob> art)
    {
        return h.getLevel().getEntities(art, new AABB(p).inflate(R), m -> true).stream().map(m -> new Entry(m)).toList();
    }

    /** Die anderen sechs gehen und lassen ihr Material zurueck, der Namenlose auch die Erfahrung. */
    @GameTest(template = TEMPLATE, batch = "nether_erloesen_b", timeoutTicks = 600)
    public static void verfluchteGehenInFrieden(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            s.giveExperiencePoints(300);
            final Map<EntityType<? extends Mob>, ItemLike> soll = new LinkedHashMap<>();
            soll.put(FremdeEntities.GLUTROCHEN.get(), FremdeItems.GLUTHAUT);
            soll.put(FremdeEntities.SAEULENGAENGER.get(), FremdeItems.BASALTKERN);
            soll.put(FremdeEntities.KLAGEWURZ.get(), FremdeItems.KLAGEWURZEL);
            soll.put(FremdeEntities.VERSUNKENER.get(), FremdeItems.SCHWARZGLUT);
            soll.put(FremdeEntities.BUESSER.get(), FremdeItems.BUSSSTEIN);
            soll.put(FremdeEntities.NAMENLOSER.get(), FremdeItems.GELIEHENE_STIMME);
            final List<Mob> da = new ArrayList<>();
            final int[] genommen = {0};
            for (final EntityType<? extends Mob> art : soll.keySet())
            {
                final Mob m = setze(h, art, p.offset(da.size() * 4 - 10, 0, 4));
                if (m instanceof Namenloser n)
                {
                    n.nimm(s);
                    genommen[0] = n.geliehen();
                }
                erloese(h, s, m);
                da.add(m);
            }
            s.getInventory().clearContent();
            h.startSequence().thenExecuteAfter(20, () -> da.forEach(m -> Erloesung.verkuerze(m, 65)))
                    .thenExecuteAfter(55, () -> da.forEach(m -> h.assertTrue(m.isAlive() && !m.isFullyFrozen(), "zuletzt stehen sie ruhig")))
                    .thenExecuteAfter(15, () -> {
                        da.forEach(m -> h.assertTrue(m.isRemoved(), m.getType().toShortString() + " ist gegangen"));
                        soll.forEach((art, was) -> h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(R), i -> i.getItem().is(was.asItem())).isEmpty(),
                                art.toShortString() + " laesst sein Material zurueck"));
                        final int kugeln = TestHilfe.erfahrung(h, p, R);
                        h.assertTrue(genommen[0] > 0 && s.totalExperience + kugeln == 300, "die Erfahrung auch: " + s.totalExperience + " + " + kugeln);
                        weg(h, s);
                        abbauen(h, p, R, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Wird der Ort zwischendurch entladen, geht es danach weiter. Auch ohne den Retter gehoert der Frostwolf ihm. */
    @GameTest(template = TEMPLATE, batch = "nether_erloesen_c", timeoutTicks = 400)
    public static void erloesungUeberstehtDasLaden(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Mob hund = setze(h, FremdeEntities.KETTENHUND.get(), p.offset(3, 0, 0));
            erloese(h, s, hund);
            final CompoundTag tag = new CompoundTag();
            hund.saveAsPassenger(tag);
            hund.discard();
            final java.util.UUID wer = s.getUUID();
            weg(h, s);
            h.runAfterDelay(3, () -> {
                h.assertFalse(Erloesung.laeuft(hund), "der entladene ist vergessen");
                final Mob neu = (Mob) EntityType.loadEntityRecursive(tag, h.getLevel(), e -> e);
                h.getLevel().addFreshEntity(neu);
                h.assertTrue(Erloesung.laeuft(neu), "nach dem Laden geht es weiter");
                Erloesung.verkuerze(neu, 3);
                h.runAfterDelay(6, () -> {
                    final List<Entry> wolf = finde(h, p, FremdeEntities.FROSTWOLF.get());
                    h.assertTrue(wolf.size() == 1 && wer.equals(((Frostwolf) wolf.getFirst().mob).getOwnerUUID()), "der Wolf gehoert dem abwesenden Retter");
                    abbauen(h, p, R, HOCH);
                    h.succeed();
                });
            });
        });
    }
}
