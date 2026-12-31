package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.ausruestung.Suehneglocke;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Suendenbock;
import fantasyserver.fremde.entity.Suendenbock.Lage;
import fantasyserver.fremde.fuerst.Bruch;
import fantasyserver.fremde.fuerst.BussschaleBlock;
import fantasyserver.fremde.fuerst.BussschaleBlockEntity;
import fantasyserver.fremde.fuerst.Last;
import fantasyserver.fremde.fuerst.Suendenbruch;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.Consumer;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.ohneKrit;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 10b, Schritt 4: der Suendenbock und sein Bruch (docs/fremde/16-welle10b-nether.md, Abschnitt 5). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SuendenbockTests
{
    private static final String TEMPLATE = "leer";
    /** Der Bruch ist gross: Jeder Test mit ihm hat einen eigenen Batch und raeumt ihn wieder weg. */
    private static final int HOCH = 150;
    private static final int R = 14;

    private SuendenbockTests()
    {
    }

    // ---------------------------------------------------------------- Bruch

    private static StructureTemplate vorlage(final GameTestHelper h)
    {
        return h.getLevel().getStructureManager().getOrCreate(Suendenbruch.VORLAGE);
    }

    private static BlockPos ecke(final BlockPos schale, final Rotation r)
    {
        return schale.subtract(StructureTemplate.transform(Bruch.SCHALE.offset(Bruch.VERSATZ), Mirror.NONE, r, BlockPos.ZERO));
    }

    private static void mitBruch(final GameTestHelper h, final Rotation r, final Consumer<Bruch> test)
    {
        final BlockPos schale = h.absolutePos(new BlockPos(2, HOCH, 2));
        sobaldGeladen(h, schale, 48, () -> {
            final BlockPos ort = ecke(schale, r);
            vorlage(h).placeInWorld(h.getLevel(), ort, ort, Suendenbruch.einstellungen(r), h.getLevel().getRandom(), 2 | 16);
            h.assertTrue(h.getLevel().getBlockEntity(schale) instanceof BussschaleBlockEntity, "Schale steht am berechneten Ort");
            test.accept(((BussschaleBlockEntity) h.getLevel().getBlockEntity(schale)).bruch());
        });
    }

    private static void raeume(final GameTestHelper h, final Bruch b)
    {
        final AABB raum = b.raum().inflate(8, 4, 8);
        h.getLevel().getEntitiesOfClass(Entity.class, raum, e -> !(e instanceof Player)).forEach(Entity::discard);
        BlockPos.betweenClosedStream(raum).forEach(p -> h.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16));
    }

    private static BlockPos entwurf(final Bruch b, final int x, final int y, final int z)
    {
        return b.feld(new BlockPos(x, y, z));
    }

    private static ServerPlayer kaempfer(final GameTestHelper h, final BlockPos p)
    {
        final ServerPlayer s = ueberlebender(h, p);
        s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        s.setHealth(1000);
        ohneKrit(s);
        return s;
    }

    /** Die Vorlage und die Stellen in {@link Bruch} passen in jeder Drehung zusammen. */
    @GameTest(template = TEMPLATE, batch = "suendenbruch_vorlage", timeoutTicks = 200)
    public static void vorlagePasstZumEntwurf(final GameTestHelper h)
    {
        final StructureTemplate v = vorlage(h);
        final var schale = v.filterBlocks(BlockPos.ZERO, Suendenbruch.einstellungen(Rotation.NONE), FremdeItems.BUSSSCHALE.get());
        h.assertTrue(schale.size() == 1 && schale.getFirst().pos().equals(Bruch.SCHALE.offset(Bruch.VERSATZ)), "Eine Schale am Ort des Entwurfs: " + schale);
        final java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> alle = new java.util.HashMap<>();
        for (final var block : List.of(Blocks.AIR, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS))
        {
            v.filterBlocks(BlockPos.ZERO, Suendenbruch.einstellungen(Rotation.NONE), block).forEach(i -> alle.put(i.pos(), i.state()));
        }
        for (final Bruch.Sperre s : Bruch.SPERREN)
        {
            for (int i = 0; i < s.laenge(); i++)
            {
                final BlockPos p = s.von().relative(s.achse(), i).offset(Bruch.VERSATZ);
                h.assertTrue(alle.containsKey(p) && alle.get(p).isAir() && alle.containsKey(p.above(2)) && !alle.containsKey(p.below()), "Sperre " + s + " liegt auf begehbarem Boden, Feld " + i);
            }
        }
        for (final Vec3 ort : List.of(Bruch.PLATZ, Bruch.KANZEL))
        {
            final BlockPos m = BlockPos.containing(ort).offset(Bruch.VERSATZ);
            h.assertTrue(BlockPos.betweenClosedStream(m.offset(-1, 0, -1), m.offset(1, 3, 1)).allMatch(p -> alle.containsKey(p) && alle.get(p).isAir()), "Platz fuer den Bock bei " + ort);
            h.assertTrue(BlockPos.betweenClosedStream(m.offset(-1, -1, -1), m.offset(1, -1, 1)).noneMatch(alle::containsKey), "Boden bei " + ort);
        }
        // Eine Treppe fuehrt dorthin hinauf, wo der Fels hoeher steht
        alle.forEach((p, z) -> {
            if (z.getBlock() instanceof StairBlock)
            {
                final BlockPos hinauf = p.relative(z.getValue(StairBlock.FACING)).above();
                h.assertTrue(!alle.containsKey(hinauf) || alle.get(hinauf).getBlock() instanceof StairBlock || alle.get(p.relative(z.getValue(StairBlock.FACING))) == null, "Treppe bei " + p + " schaut falsch");
            }
        });
        for (final Rotation r : Rotation.values())
        {
            final BlockPos s = new BlockPos(100, 60, -40);
            final Bruch b = Bruch.von(s, r.rotate(Direction.NORTH));
            final BlockPos ecke = ecke(s, r);
            for (final BlockPos p : List.of(new BlockPos(0, 0, 0), new BlockPos(40, 12, 0), new BlockPos(3, 6, 48)))
            {
                h.assertTrue(b.feld(p).equals(ecke.offset(StructureTemplate.transform(p.offset(Bruch.VERSATZ), Mirror.NONE, r, BlockPos.ZERO))), "Drehung " + r + ", Feld " + p);
                h.assertTrue(b.feld(p).equals(BlockPos.containing(b.punkt(Vec3.atCenterOf(p)))), "Punkt und Feld stimmen ueberein: " + r + " " + p);
            }
        }
        h.succeed();
    }

    /** Der Bock kommt auf eigenen Beinen auf jede Ebene. */
    @GameTest(template = TEMPLATE, batch = "suendenbruch_wege", timeoutTicks = 400)
    public static void jedeEbeneIstErreichbar(final GameTestHelper h)
    {
        mitBruch(h, Rotation.CLOCKWISE_90, b -> {
            final Suendenbock bock = FremdeEntities.SUENDENBOCK.get().create(h.getLevel());
            bock.anSchale(b);
            h.getLevel().addFreshEntity(bock);
            bock.setOnGround(true);
            final int[][] orte = {{18, 0, 14}, {30, 0, 30}, {36, 6, 18}, {4, 6, 42}, {5, 6, 19}, {20, 6, 18}, {4, 12, 25}, {20, 12, 5}, {20, 12, 26}, {36, 12, 27}};
            for (final int[] o : orte)
            {
                final BlockPos ziel = entwurf(b, o[0], o[1], o[2]);
                // Weite Wege geht er in Teilstuecken, wie im Kampf: bis zum Ende des Wegs, dann von dort neu suchen
                bock.anSchale(b);
                bock.setOnGround(true);
                Path weg = null;
                int teile = 0;
                do
                {
                    bock.getNavigation().stop();
                    weg = bock.getNavigation().createPath(ziel, 1);
                    h.assertTrue(weg != null, "Vom Platz nach " + java.util.Arrays.toString(o) + " gibt es einen Weg");
                    final Vec3 ende = weg.getEntityPosAtNode(bock, weg.getNodeCount() - 1);
                    bock.setPos(ende.x, ende.y, ende.z);
                }
                while (!weg.canReach() && ++teile < 4);
                h.assertTrue(weg.canReach(), "Weg vom Platz nach " + java.util.Arrays.toString(o) + " endet bei " + weg.getEndNode());
            }
            // Freie Sicht vom Eingang auf den Schlafenden
            final Vec3 auge = b.punkt(new Vec3(20.5, 13.6, 7.5));
            final var sicht = h.getLevel().clip(new net.minecraft.world.level.ClipContext(auge, b.punkt(new Vec3(20.5, 1.5, 39)), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, bock));
            h.assertTrue(sicht.getType() == net.minecraft.world.phys.HitResult.Type.MISS, "Sicht vom Eingang auf den Bock, versperrt bei " + sicht.getBlockPos());
            raeume(h, b);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Kampf im Bruch

    private static void gibStein(final GameTestHelper h, final ServerPlayer s, final BlockPos schale)
    {
        h.getLevel().getBlockState(schale).useItemOn(s.getMainHandItem(), h.getLevel(), s, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(schale), Direction.UP, schale, false));
    }

    /** Schlafen, wecken, verlassen, wieder schlafen: Der Bock liegt da, ist kein Ziel, und alle Lasten kehren zurueck. */
    @GameTest(template = TEMPLATE, batch = "suendenbruch_schlaf", timeoutTicks = 1600)
    public static void schlaeftBisZumStein(final GameTestHelper h)
    {
        mitBruch(h, Rotation.NONE, b -> {
            final BussschaleBlockEntity be = (BussschaleBlockEntity) h.getLevel().getBlockEntity(b.schale());
            final ServerPlayer s = kaempfer(h, entwurf(b, 20, 0, 31));
            h.startSequence().thenWaitUntil(() -> h.assertTrue(be.bock() != null && be.zustand() == BussschaleBlock.Zustand.SCHLAF, "Die Schale legt den Bock hin"))
                    .thenExecuteAfter(65, () -> {
                        final Suendenbock bock = be.bock();
                        h.assertTrue(bock.schlaeft() && bock.getTarget() == null, "Er schlaeft");
                        h.assertTrue(bock.position().distanceTo(b.punkt(Bruch.PLATZ)) < 1, "Er liegt an seinem Platz");
                        bock.hurt(h.getLevel().damageSources().playerAttack(s), 50);
                        h.assertTrue(bock.getHealth() == bock.getMaxHealth() && bock.schlaeft(), "Im Schlaf nimmt er keinen Schaden und wacht nicht auf");
                        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FremdeItems.BUSSSTEIN.get(), 3));
                        gibStein(h, s, b.schale());
                        h.assertTrue(bock.lage() == Lage.ERWACHEN && s.getMainHandItem().getCount() == 2 && be.zustand() == BussschaleBlock.Zustand.WACH, "Ein Stein weckt ihn");
                        gibStein(h, s, b.schale());
                        h.assertTrue(s.getMainHandItem().getCount() == 2, "Ein zweiter wird nicht verschwendet");
                    })
                    .thenExecuteAfter(Suendenbock.WACH_AB + 5, () -> {
                        final Suendenbock bock = be.bock();
                        h.assertTrue(bock.getTarget() == s, "Er greift an: " + bock.lage());
                        s.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                        bock.zeige(Last.GIER);
                        s.moveTo(bock.position().add(0, 0, -2.5));
                        s.interactOn(bock, InteractionHand.MAIN_HAND);
                        h.assertTrue(!bock.traegt(Last.GIER) && s.hasEffect(Last.GIER.effekt()), "Last abgenommen");
                        // Weit weg, aber nicht so weit, dass der Bruch nicht mehr geladen ist
                        s.moveTo(b.punkt(new Vec3(20.5, 40, 20)));
                        s.setNoGravity(true);
                    })
                    .thenExecuteAfter(110, () -> h.assertTrue(!s.hasEffect(Last.GIER.effekt()) && be.bock().traegt(Last.GIER), "Wer den Bruch verlaesst, verliert die Last"))
                    .thenExecuteAfter(Suendenbock.VERLASSEN, () -> {
                        final Suendenbock bock = be.bock();
                        h.assertTrue(bock.schlaeft() && be.zustand() == BussschaleBlock.Zustand.SCHLAF && bock.getHealth() == bock.getMaxHealth()
                                && bock.position().distanceTo(b.punkt(Bruch.PLATZ)) < 1, "Verlassen legt er sich wieder hin: " + bock.lage());
                        weg(h, s);
                        raeume(h, b);
                    }).thenSucceed();
        });
    }

    /** Hochmut: Er springt auf die Kanzel, wirft Glut, und dort oben haengt die Last. Traegheit: Ketten versperren drei Wege und zerfallen wieder. */
    @GameTest(template = TEMPLATE, batch = "suendenbruch_ebenen", timeoutTicks = 1200)
    public static void nutztDieEbenen(final GameTestHelper h)
    {
        mitBruch(h, Rotation.CLOCKWISE_180, b -> {
            final ServerLevel sl = h.getLevel();
            final BussschaleBlockEntity be = (BussschaleBlockEntity) sl.getBlockEntity(b.schale());
            final ServerPlayer s = kaempfer(h, entwurf(b, 20, 0, 24));
            final Suendenbock[] bock = {null};
            final float[] leben = {0};
            h.startSequence().thenWaitUntil(() -> h.assertTrue(be.bock() != null, "Bock da"))
                    .thenExecuteAfter(65, () -> {
                        bock[0] = be.bock();
                        be.gib(s);
                    })
                    .thenExecuteAfter(Suendenbock.WACH_AB + 2, () -> {
                        h.assertTrue(bock[0].nutze(Last.TRAEGHEIT), "Traegheit geht immer");
                        leben[0] = s.getHealth();
                    })
                    .thenExecuteAfter(24, () -> h.assertTrue(ketten(sl, b) >= 24, "Drei Wege sind versperrt: " + ketten(sl, b)))
                    .thenWaitUntil(() -> h.assertTrue(bock[0].haengt(Last.TRAEGHEIT), "Danach haengt die Last herab"))
                    .thenExecute(() -> {
                        h.assertTrue(s.getHealth() < leben[0], "Unter dem Stehenden bricht eine Kette hervor");
                        h.assertTrue(bock[0].nutze(Last.HOCHMUT), "Hochmut geht im Bruch");
                    })
                    .thenWaitUntil(() -> h.assertTrue(bock[0].lage() == Lage.GLUT, "Er springt: " + bock[0].lage()))
                    .thenExecute(() -> {
                        h.assertTrue(bock[0].position().distanceTo(b.punkt(Bruch.KANZEL)) < 1.5, "Er steht auf der Kanzel: " + bock[0].position() + " statt " + b.punkt(Bruch.KANZEL));
                        leben[0] = s.getHealth();
                    })
                    .thenWaitUntil(() -> h.assertTrue(bock[0].haengt(Last.HOCHMUT), "Danach haengt der Hochmut herab"))
                    .thenExecute(() -> {
                        h.assertTrue(s.getHealth() < leben[0], "Die Glut trifft, wer stehen bleibt");
                        h.assertTrue(bock[0].getY() > b.schale().getY() + 11, "Die Last holt man oben");
                    })
                    .thenWaitUntil(() -> h.assertTrue(ketten(sl, b) == 0, "Die Ketten zerfallen"))
                    .thenExecute(() -> {
                        weg(h, s);
                        raeume(h, b);
                    }).thenSucceed();
        });
    }

    private static int ketten(final ServerLevel sl, final Bruch b)
    {
        return (int) Bruch.SPERREN.stream().flatMap(s -> b.felder(s).stream()).filter(p -> sl.getBlockState(p).is(FremdeItems.BUSSKETTE.get())).count();
    }

    /** Lasten weitergeben, in die Knie zwingen, erloesen: Beute, leere Schale, Rueckkehr nach sieben Tagen. */
    @GameTest(template = TEMPLATE, batch = "suendenbruch_erloesen", timeoutTicks = 1200)
    public static void erloesenUndWiederkehr(final GameTestHelper h)
    {
        mitBruch(h, Rotation.COUNTERCLOCKWISE_90, b -> {
            final ServerLevel sl = h.getLevel();
            final BussschaleBlockEntity be = (BussschaleBlockEntity) sl.getBlockEntity(b.schale());
            final ServerPlayer s = kaempfer(h, entwurf(b, 20, 0, 24));
            final ServerPlayer z = kaempfer(h, entwurf(b, 22, 0, 24));
            final Suendenbock[] bock = {null};
            h.startSequence().thenWaitUntil(() -> h.assertTrue(be.bock() != null, "Bock da"))
                    .thenExecuteAfter(65, () -> {
                        bock[0] = be.bock();
                        be.gib(s);
                    })
                    .thenExecuteAfter(Suendenbock.WACH_AB + 2, () -> {
                        bock[0].setNoAi(true);
                        bock[0].zeige(Last.NEID);
                        h.assertTrue(bock[0].nimm(s) && s.hasEffect(Last.NEID.effekt()), "Der Erste traegt den Neid");
                        be.reiche(s);
                        h.assertTrue(!s.hasEffect(Last.NEID.effekt()) && !bock[0].traegt(Last.NEID), "In der Schale abgelegt");
                        be.reiche(z);
                        h.assertTrue(z.hasEffect(Last.NEID.effekt()) && z.getUUID().equals(bock[0].traeger(Last.NEID)), "Der Zweite nimmt ihn auf");
                        bock[0].hurt(sl.damageSources().playerAttack(s), 1_000_000);
                        h.assertTrue(bock[0].isAlive() && bock[0].getHealth() >= bock[0].getMaxHealth() * Suendenbock.KNIET_AB * 0.99, "Kein Treffer toetet ihn, bevor er kniet: " + bock[0].getHealth());
                        bock[0].setHealth(1);
                        bock[0].setNoAi(false);
                    })
                    .thenExecuteAfter(3, () -> {
                        h.assertTrue(bock[0].lage() == Lage.KNIEN, "Er kniet: " + bock[0].lage());
                        final float vor = bock[0].getHealth();
                        bock[0].invulnerableTime = 0;
                        bock[0].hurt(sl.damageSources().playerAttack(s), 1000);
                        h.assertTrue(bock[0].getHealth() == vor, "Die ersten zwei Sekunden trifft ihn nichts");
                        s.moveTo(bock[0].position().add(2.5, 0, 0));
                        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ausruestung.SEELENBALSAM.get(), 2));
                        s.interactOn(bock[0], InteractionHand.MAIN_HAND);
                        h.assertTrue(bock[0].lage() == Lage.ERLOEST && s.getMainHandItem().getCount() == 1, "Ein Balsam erloest ihn");
                        h.assertTrue(!z.hasEffect(Last.NEID.effekt()), "Alle Lasten sind sofort fort");
                    })
                    .thenExecuteAfter(Suendenbock.ERLOEST_DAUER + 5, () -> {
                        h.assertTrue(bock[0].isRemoved() && be.zustand() == BussschaleBlock.Zustand.LEER, "Er ist fort");
                        h.assertTrue(liegt(h, b, Ausruestung.SUEHNEGLOCKE.get()) == 1 && liegt(h, b, Ausruestung.HORNHELM.get()) == 0, "Erloest gibt es die Glocke, nicht den Helm");
                        h.assertTrue(be.nochTage(sl) == BussschaleBlockEntity.WIEDERKEHR && !be.gib(s), "Vorher nimmt die Schale keinen Stein");
                        be.setzeFort(sl, BussschaleBlockEntity.WIEDERKEHR);
                        h.assertTrue(be.gib(s) && be.bock() != null && be.bock().lage() == Lage.ERWACHEN && be.bock().abgenommen() == 0, "Nach sieben Tagen holt ihn ein Stein zurueck");
                        weg(h, s);
                        weg(h, z);
                        raeume(h, b);
                    }).thenSucceed();
        });
    }

    private static int liegt(final GameTestHelper h, final Bruch b, final ItemLike was)
    {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, b.raum(), i -> i.getItem().is(was.asItem())).stream().mapToInt(i -> i.getItem().getCount()).sum();
    }

    // ---------------------------------------------------------------- Kampf ohne Bruch

    /** Jede Last nimmt ihrem Traeger etwas, und ohne sie dringt mehr durch. */
    @GameTest(template = TEMPLATE, batch = "suendenbock_lasten", timeoutTicks = 400)
    public static void lastenWirken(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 40, Blocks.BLACKSTONE, R, 8, true);
        sobaldGeladen(h, p, R, () -> {
            final ServerPlayer s = kaempfer(h, p.offset(6, 0, 0));
            final Suendenbock bock = setze(h, FremdeEntities.SUENDENBOCK.get(), p);
            bock.setNoAi(true);
            h.startSequence().thenExecuteAfter(65, () -> {
                final float[] erwartet = {0.1f, 0.3f, 0.6f, 1f, 1.15f, 1.3f};
                h.assertTrue(bock.anteil() == erwartet[0], "Mit allen Lasten dringt ein Zehntel durch");
                s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
                bock.zeige(Last.ZORN);
                s.interactOn(bock, InteractionHand.MAIN_HAND);
                h.assertTrue(bock.traegt(Last.ZORN), "Nur mit leerer Hand");
                s.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                int n = 0;
                for (final Last l : Last.values())
                {
                    bock.zeige(l);
                    h.assertTrue(bock.nimm(s) && !bock.traegt(l) && !bock.haengt(l) && s.hasEffect(l.effekt()), l + " abgenommen");
                    h.assertTrue(bock.anteil() == erwartet[++n], n + " Lasten weniger: " + bock.anteil());
                }
                h.assertTrue(!bock.nimm(s), "Mehr hat er nicht");
                // Zorn, gemessen ohne die anderen
                s.removeAllEffects();
                final float ohne = schaden(h, s);
                s.addEffect(new MobEffectInstance(Last.ZORN.effekt(), 200));
                final float mit = schaden(h, s);
                h.assertTrue(Math.abs(mit - ohne * 1.25f) < 0.05f, "Zorn: ein Viertel mehr Schaden, " + ohne + " -> " + mit);
                s.removeAllEffects();
                final Zombie zombie = setze(h, EntityType.ZOMBIE, p.offset(-6, 0, 0));
                zombie.setNoAi(true);
                zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
                zombie.setHealth(500);
                zombie.hurt(h.getLevel().damageSources().playerAttack(s), 20);
                final float voll = 500 - zombie.getHealth();
                zombie.setHealth(500);
                zombie.invulnerableTime = 0;
                s.addEffect(new MobEffectInstance(Last.NEID.effekt(), 200));
                zombie.hurt(h.getLevel().damageSources().playerAttack(s), 20);
                h.assertTrue(Math.abs(500 - zombie.getHealth() - voll * 0.75f) < 0.8f, "Neid: ein Viertel weniger, " + voll + " -> " + (500 - zombie.getHealth()));
                s.addEffect(new MobEffectInstance(Last.GIER.effekt(), 200));
                s.getFoodData().setFoodLevel(5);
                s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
                s.gameMode.useItem(s, h.getLevel(), s.getMainHandItem(), InteractionHand.MAIN_HAND);
                h.assertTrue(!s.isUsingItem(), "Gier: kein Essen");
                s.removeEffect(Last.GIER.effekt());
                s.gameMode.useItem(s, h.getLevel(), s.getMainHandItem(), InteractionHand.MAIN_HAND);
                h.assertTrue(s.isUsingItem(), "Ohne Gier schon");
                s.stopUsingItem();
                s.addEffect(new MobEffectInstance(Last.HOCHMUT.effekt(), 200));
                h.assertTrue(s.getAttributeValue(Attributes.JUMP_STRENGTH) < 1.0E-5, "Hochmut: kein Springen, " + s.getAttributeValue(Attributes.JUMP_STRENGTH));
                s.addEffect(new MobEffectInstance(Last.TRAEGHEIT.effekt(), 200));
                s.setSprinting(true);
                s.doTick();
                h.assertTrue(!s.isSprinting(), "Traegheit: kein Rennen");
                weg(h, s);
                abbauen(h, p, R, 8);
            }).thenSucceed();
        });
    }

    private static float schaden(final GameTestHelper h, final ServerPlayer s)
    {
        s.setHealth(1000);
        s.invulnerableTime = 0;
        s.hurt(h.getLevel().damageSources().magic(), 40);
        return 1000 - s.getHealth();
    }

    /** Zorn: Er rammt geradeaus. An der Wand bleibt er betaeubt stehen, nimmt mehr Schaden, und die Last haengt sofort herab. */
    @GameTest(template = TEMPLATE, batch = "suendenbock_ramme", timeoutTicks = 500)
    public static void rammtGegenDieWand(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 70, Blocks.BLACKSTONE, R, 8, true);
        sobaldGeladen(h, p, R, () -> {
            final ServerPlayer s = kaempfer(h, p.offset(6, 0, 0));
            final Suendenbock bock = setze(h, FremdeEntities.SUENDENBOCK.get(), p.offset(-8, 0, 0));
            h.startSequence().thenExecuteAfter(65, () -> {
                bock.moveTo(p.getX() - 7.5, p.getY(), p.getZ() + 0.5);
                s.moveTo(p.getX() + 6.5, p.getY(), p.getZ() + 0.5);
                s.setHealth(1000);
                h.assertTrue(bock.nutze(Last.ZORN), "Zorn auf gleicher Ebene");
            }).thenWaitUntil(() -> h.assertTrue(bock.lage() == Lage.BETAEUBT, "Er prallt an die Wand: " + bock.lage() + " bei " + bock.position()))
                    .thenExecute(() -> {
                        h.assertTrue(s.getHealth() < 1000, "Wer im Weg steht, wird getroffen");
                        h.assertTrue(bock.haengt(Last.ZORN) && bock.anteil() > 0.14f, "Betaeubt haengt die Last, und mehr dringt durch");
                        weg(h, s);
                        abbauen(h, p, R, 8);
                    }).thenSucceed();
        });
    }

    /** Gier zieht alle heran, Neid wiederholt den letzten Angriff. Ohne Bruch gibt es keinen Hochmut. */
    @GameTest(template = TEMPLATE, batch = "suendenbock_gier", timeoutTicks = 800)
    public static void giertUndNeidet(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 100, Blocks.BLACKSTONE, R, 8, true);
        sobaldGeladen(h, p, R, () -> {
            final ServerPlayer s = kaempfer(h, p.offset(9, 0, 0));
            final Suendenbock bock = setze(h, FremdeEntities.SUENDENBOCK.get(), p.offset(-7, 0, 0));
            final Vec3[] zug = {null};
            h.startSequence().thenExecuteAfter(65, () -> {
                bock.moveTo(p.getX() - 6.5, p.getY(), p.getZ() + 0.5);
                s.moveTo(p.getX() + 9.5, p.getY(), p.getZ() + 0.5);
                h.assertTrue(!bock.nutze(Last.HOCHMUT) && !bock.nutze(Last.NEID), "Kein Hochmut ohne Bruch, kein Neid ohne Angriff");
                h.assertTrue(bock.nutze(Last.GIER), "Gier auf Abstand");
            }).thenExecuteAfter(46, () -> {
                // Den Zug fuehrt der Klient aus, der Mock-Spieler hat keinen: Es zaehlt, was er geschickt bekaeme
                zug[0] = s.getDeltaMovement();
                h.assertTrue(zug[0].x < -0.3, "Er zieht ihn zu sich: " + zug[0]);
            }).thenWaitUntil(() -> h.assertTrue(bock.haengt(Last.GIER), "Danach haengt die Gier herab: " + bock.lage()))
                    .thenExecute(() -> {
                        final var pfeil = new net.minecraft.world.entity.projectile.Arrow(h.getLevel(), s, new ItemStack(Items.ARROW), null);
                        bock.invulnerableTime = 0;
                        bock.hurt(h.getLevel().damageSources().arrow(pfeil, s), 10);
                        h.assertTrue(bock.nutze(Last.NEID), "Neid nach einem Angriff");
                    })
                    .thenWaitUntil(() -> h.assertTrue(!h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.projectile.Arrow.class, new AABB(p).inflate(R), a -> a.getOwner() == bock).isEmpty(),
                            "Auf einen Pfeil antwortet er mit Pfeilen"))
                    .thenWaitUntil(() -> h.assertTrue(bock.haengt(Last.NEID), "Danach haengt der Neid herab"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, R, 8);
                    }).thenSucceed();
        });
    }

    /** Erschlagen im Knien gibt den Hornhelm. Steht er wieder auf, geht es mit mehr Leben weiter. */
    @GameTest(template = TEMPLATE, batch = "suendenbock_ende", timeoutTicks = 900)
    public static void erschlagenOderAufstehen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 130, Blocks.BLACKSTONE, R, 8, true);
        sobaldGeladen(h, p, R, () -> {
            final ServerPlayer s = kaempfer(h, p.offset(8, 0, 0));
            final Suendenbock bock = setze(h, FremdeEntities.SUENDENBOCK.get(), p.offset(-6, 0, 0));
            h.startSequence().thenExecuteAfter(65, () -> bock.setHealth(1))
                    .thenExecuteAfter(3, () -> h.assertTrue(bock.lage() == Lage.KNIEN, "Er kniet: " + bock.lage()))
                    .thenExecuteAfter(Suendenbock.KNIEN_DAUER + 3, () -> {
                        h.assertTrue(bock.lage() != Lage.KNIEN && Math.abs(bock.getHealth() / bock.getMaxHealth() - Suendenbock.STEHT_AUF_MIT) < 0.02, "Er steht wieder auf: " + bock.lage() + " " + bock.getHealth());
                        bock.setHealth(1);
                    })
                    .thenWaitUntil(() -> h.assertTrue(bock.lage() == Lage.KNIEN, "Und kniet ein zweites Mal"))
                    .thenExecuteAfter(Suendenbock.KNIEN_SCHONUNG + 2, () -> {
                        bock.setHealth(1);
                        bock.invulnerableTime = 0;
                        bock.hurt(h.getLevel().damageSources().playerAttack(s), 400);
                        h.assertTrue(bock.isDeadOrDying(), "Im Knien kann man ihn erschlagen: " + bock.getHealth());
                    })
                    .thenExecuteAfter(2, () -> {
                        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(R), i -> i.getItem().is(Ausruestung.HORNHELM.get())).size() == 1, "Der Hornhelm faellt");
                        weg(h, s);
                        abbauen(h, p, R, 8);
                    }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Beute

    /** Hornhelm: Ein Ansturm von vorn prallt ab, ein ruhiger Schlag nicht. Suehneglocke: Verfluchte lassen ab, bis man sie schlaegt. */
    @GameTest(template = TEMPLATE, batch = "suendenbock_beute", timeoutTicks = 400)
    public static void helmUndGlocke(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 40, Blocks.BLACKSTONE, 10, 6, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerPlayer s = kaempfer(h, p);
            h.startSequence().thenExecuteAfter(65, () -> {
                final Zombie z = setze(h, EntityType.ZOMBIE, p.offset(0, 0, 3));
                z.setNoAi(true);
                ohneKrit(z);
                s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
                s.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Ausruestung.HORNHELM.get()));
                final float ruhig = schlag(h, s, z, 0);
                final float ansturm = schlag(h, s, z, 0.6);
                h.assertTrue(ansturm < ruhig * 0.5f, "Der Ansturm prallt ab: " + ruhig + " -> " + ansturm);
                s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 180, 0);
                h.assertTrue(Math.abs(schlag(h, s, z, 0.6) - ruhig) < 0.1f, "Nur von vorn");
                z.discard();

                final Mob hund = setze(h, FremdeEntities.KETTENHUND.get(), p.offset(5, 0, 0));
                hund.setTarget(s);
                h.assertTrue(hund.getTarget() == s, "Der Kettenhund greift an");
                h.assertTrue(Suehneglocke.laeute(h.getLevel(), s).contains(hund) && hund.getTarget() == null, "Die Glocke beruhigt ihn");
                hund.setTarget(s);
                h.assertTrue(hund.getTarget() == null, "Er bleibt ruhig");
                hund.hurt(h.getLevel().damageSources().playerAttack(s), 1);
                hund.setTarget(s);
                h.assertTrue(hund.getTarget() == s, "Geschlagen wehrt er sich");
                weg(h, s);
                abbauen(h, p, 10, 6);
            }).thenSucceed();
        });
    }

    private static float schlag(final GameTestHelper h, final ServerPlayer s, final Zombie z, final double tempo)
    {
        s.setHealth(1000);
        s.invulnerableTime = 0;
        z.xo = z.getX();
        z.zo = z.getZ();
        z.setDeltaMovement(0, 0, -tempo);
        s.hurt(h.getLevel().damageSources().mobAttack(z), 20);
        return 1000 - s.getHealth();
    }
}
