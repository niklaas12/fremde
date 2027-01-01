package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.ausruestung.LetzterBauplan;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.LetzterErbauer;
import fantasyserver.fremde.entity.LetzterErbauer.Lage;
import fantasyserver.fremde.fuerst.Bauplan;
import fantasyserver.fremde.fuerst.BauplatteBlock;
import fantasyserver.fremde.fuerst.Bauplatz;
import fantasyserver.fremde.fuerst.Baustelle;
import fantasyserver.fremde.fuerst.GrundsteinBlock;
import fantasyserver.fremde.fuerst.GrundsteinBlockEntity;
import fantasyserver.fremde.fuerst.Suendenbruch;
import fantasyserver.fremde.fuerst.UnfertigeStadt;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.zivil.Zivilisation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.ohneKrit;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Der Letzte Erbauer, seine unfertige Stadt und der Letzte Bauplan (docs/fremde/20-letzter-erbauer.md). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LetzterErbauerTests
{
    private static final String TEMPLATE = "leer";
    /** Die Stadt ist gross: Jeder Test mit ihr hat einen eigenen Batch und raeumt sie wieder weg. */
    private static final int HOCH = 150;

    private LetzterErbauerTests()
    {
    }

    private static StructureTemplate vorlage(final GameTestHelper h)
    {
        return h.getLevel().getStructureManager().getOrCreate(UnfertigeStadt.VORLAGE);
    }

    private static BlockPos ecke(final BlockPos stein, final Rotation r)
    {
        return stein.subtract(StructureTemplate.transform(Bauplatz.STEIN.offset(Bauplatz.VERSATZ), Mirror.NONE, r, BlockPos.ZERO));
    }

    private static void mitStadt(final GameTestHelper h, final Rotation r, final BiConsumer<Bauplatz, GrundsteinBlockEntity> test)
    {
        final BlockPos stein = h.absolutePos(new BlockPos(2, HOCH, 2));
        sobaldGeladen(h, stein, 56, () -> {
            final BlockPos ort = ecke(stein, r);
            vorlage(h).placeInWorld(h.getLevel(), ort, ort, Suendenbruch.einstellungen(r), h.getLevel().getRandom(), 2 | 16);
            h.assertTrue(h.getLevel().getBlockEntity(stein) instanceof GrundsteinBlockEntity, "Grundstein steht am berechneten Ort");
            final GrundsteinBlockEntity be = (GrundsteinBlockEntity) h.getLevel().getBlockEntity(stein);
            test.accept(be.platz(), be);
        });
    }

    private static void raeume(final GameTestHelper h, final Bauplatz b)
    {
        h.getLevel().getEntitiesOfClass(Entity.class, b.raum().inflate(8, 14, 8), e -> !(e instanceof Player)).forEach(Entity::discard);
        // Die ganze Vorlage samt Fels darunter und Vorplatz
        final Set<BlockPos> ecken = new HashSet<>();
        BlockPos.betweenClosedStream(b.feld(BlockPos.ZERO.subtract(Bauplatz.VERSATZ)), b.feld(new BlockPos(vorlage(h).getSize()).subtract(Bauplatz.VERSATZ).above(6)))
                .filter(p -> !h.getLevel().getBlockState(p).isAir()).forEach(p -> {
                    h.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                    ecken.add(new BlockPos(p.getX() & ~15, p.getY(), p.getZ() & ~15));
                });
        ecken.forEach(p -> Zivilisation.geaendert(h.getLevel(), p));
    }

    private static BlockPos entwurf(final Bauplatz b, final int x, final int y, final int z)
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

    private static void stelle(final ServerPlayer s, final BlockPos p)
    {
        s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
        s.setDeltaMovement(Vec3.ZERO);
    }

    // ---------------------------------------------------------------- Die Stadt

    /** Die Vorlagen und die Stellen in {@link Bauplatz} passen in jeder Drehung zusammen. */
    @GameTest(template = TEMPLATE, batch = "bauplatz_vorlage", timeoutTicks = 200)
    public static void vorlagePasstZumEntwurf(final GameTestHelper h)
    {
        final StructureTemplate v = vorlage(h);
        final var ohne = Suendenbruch.einstellungen(Rotation.NONE);
        final var stein = v.filterBlocks(BlockPos.ZERO, ohne, FremdeItems.GRUNDSTEIN.get());
        h.assertTrue(stein.size() == 1 && stein.getFirst().pos().equals(Bauplatz.STEIN.offset(Bauplatz.VERSATZ)), "Ein Grundstein am Ort des Entwurfs: " + stein);
        final Set<BlockPos> luft = new HashSet<>();
        v.filterBlocks(BlockPos.ZERO, ohne, Blocks.AIR).forEach(i -> luft.add(i.pos()));
        final Set<BlockPos> platten = new HashSet<>();
        v.filterBlocks(BlockPos.ZERO, ohne, FremdeItems.BAUPLATTE.get()).forEach(i -> platten.add(i.pos()));
        final int n = Bauplatz.PARZELLEN * Bauplatz.PARZELLE;
        h.assertTrue(platten.size() == n * n, "Das Feld hat " + n * n + " Platten: " + platten.size());
        for (int x = 0; x < n; x++)
        {
            for (int z = 0; z < n; z++)
            {
                final BlockPos p = Bauplatz.FELD.offset(x, 0, z).offset(Bauplatz.VERSATZ);
                h.assertTrue(platten.contains(p), "Platte bei " + x + ", " + z);
                for (int y = Bauplatz.BODEN; y < 20; y++)
                {
                    h.assertTrue(luft.contains(p.atY(y + Bauplatz.VERSATZ.getY())), "Ueber dem Feld ist alles frei, " + x + " " + y + " " + z);
                }
                h.assertTrue(luft.contains(p.below()) && luft.contains(p.below(2)), "Unter dem Feld kommt man durch, " + x + " " + z);
            }
        }
        final BlockPos m = BlockPos.containing(Bauplatz.PLATZ).offset(Bauplatz.VERSATZ);
        h.assertTrue(BlockPos.betweenClosedStream(m.offset(-1, 0, -1), m.offset(1, 3, 1)).allMatch(luft::contains), "Platz fuer den Erbauer");
        h.assertTrue(BlockPos.betweenClosedStream(m.offset(-1, -1, -1), m.offset(1, -1, 1)).noneMatch(luft::contains), "Boden unter dem Erbauer");
        final var fertig = GrundsteinBlockEntity.teile(h.getLevel());
        final long frei = fertig.stream().filter(i -> luft.contains(i.pos().offset(Bauplatz.VERSATZ)) || !innen(i.pos())).count();
        h.assertTrue(fertig.size() > 3000 && frei > fertig.size() * 0.97, "Die fertige Stadt passt in die Luft der unfertigen: " + frei + " von " + fertig.size());
        for (final Rotation r : Rotation.values())
        {
            final BlockPos s = new BlockPos(100, 60, -40);
            final Bauplatz b = Bauplatz.von(s, r.rotate(Direction.NORTH));
            final BlockPos ecke = ecke(s, r);
            for (final BlockPos p : List.of(new BlockPos(0, 0, 0), new BlockPos(40, 12, 0), new BlockPos(3, 6, 48)))
            {
                h.assertTrue(b.feld(p).equals(ecke.offset(StructureTemplate.transform(p.offset(Bauplatz.VERSATZ), Mirror.NONE, r, BlockPos.ZERO))), "Drehung " + r + ", Feld " + p);
                h.assertTrue(b.feld(p).equals(BlockPos.containing(b.punkt(Vec3.atCenterOf(p)))), "Punkt und Feld stimmen ueberein: " + r + " " + p);
            }
        }
        h.succeed();
    }

    private static boolean innen(final BlockPos p)
    {
        return p.getX() >= 0 && p.getZ() >= 0 && p.getY() >= 0 && p.getX() < Bauplatz.GROESSE.getX() && p.getY() < Bauplatz.GROESSE.getY() && p.getZ() < Bauplatz.GROESSE.getZ();
    }

    /** Vom Tor kommt man zu Fuss auf jede Ebene, und aus dem Keller wieder heraus. */
    @GameTest(template = TEMPLATE, batch = "bauplatz_wege", timeoutTicks = 400)
    public static void jedeEbeneIstErreichbar(final GameTestHelper h)
    {
        mitStadt(h, Rotation.CLOCKWISE_90, (b, be) -> {
            final int[][] wege = {{23, 7, -3, 23, 7, 3}, {23, 7, 3, 23, 7, 30}, {23, 7, 20, 23, 10, 51}, {23, 7, 20, 2, 0, 22}, {2, 0, 22, 2, 7, 13}, {30, 0, 30, 44, 0, 37}, {44, 0, 37, 44, 7, 46},
                    {23, 7, 3, 43, 13, 14}, {43, 13, 14, 43, 13, 28}, {20, 7, 46, 2, 13, 44}, {2, 13, 44, 2, 13, 26}};
            final Zombie z = EntityType.ZOMBIE.create(h.getLevel());
            h.getLevel().addFreshEntity(z);
            z.setNoAi(true);
            z.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(90);
            for (final int[] w : wege)
            {
                final BlockPos von = entwurf(b, w[0], w[1], w[2]);
                z.moveTo(von.getX() + 0.5, von.getY(), von.getZ() + 0.5);
                z.setOnGround(true);
                z.getNavigation().stop();
                final Path weg = z.getNavigation().createPath(entwurf(b, w[3], w[4], w[5]), 1);
                h.assertTrue(weg != null && weg.canReach(), "Weg " + java.util.Arrays.toString(w) + (weg == null ? " fehlt" : " endet bei " + weg.getEndNode()));
            }
            raeume(h, b);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Ablauf

    /** Er wartet, bis jemand nachmisst. Gehen alle, rechnet er von vorn, und der Platz ist wieder ganz. Auch nach dem Laden. */
    @GameTest(template = TEMPLATE, batch = "erbauer_warten", timeoutTicks = 2400)
    public static void wartetAufDasLot(final GameTestHelper h)
    {
        mitStadt(h, Rotation.NONE, (b, be) -> {
            final ServerLevel sl = h.getLevel();
            final ServerPlayer s = kaempfer(h, entwurf(b, 23, 7, 10));
            final LetzterErbauer[] e = {null};
            final var bewohnt = Zivilisation.bewerte(sl, b.stein());
            h.assertTrue(bewohnt.grad() < 0.3, "Die Stadt selbst gilt nicht als bewohnt: " + bewohnt);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(be.erbauer() != null && be.zustand() == GrundsteinBlock.Zustand.WARTET, "Der Stein stellt ihn hin"))
                    .thenExecuteAfter(65, () -> {
                        e[0] = be.erbauer();
                        h.assertTrue(e[0].wartet() && e[0].getTarget() == null && e[0].position().distanceTo(b.punkt(Bauplatz.PLATZ)) < 1, "Er steht an seinem Tisch");
                        e[0].hurt(sl.damageSources().playerAttack(s), 50);
                        h.assertTrue(e[0].getHealth() == e[0].getMaxHealth() && e[0].wartet(), "Solange er rechnet, trifft ihn nichts");
                        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FremdeItems.ALTES_LOT.get(), 2));
                        sl.getBlockState(b.stein()).useItemOn(s.getMainHandItem(), sl, s, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(b.stein()), Direction.UP, b.stein(), false));
                        h.assertTrue(e[0].lage() == Lage.ERWACHEN && s.getMainHandItem().getCount() == 1 && be.zustand() == GrundsteinBlock.Zustand.WACH, "Ein Lot weckt ihn: " + e[0].lage());
                        sl.getBlockState(b.stein()).useItemOn(s.getMainHandItem(), sl, s, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(b.stein()), Direction.UP, b.stein(), false));
                        h.assertTrue(s.getMainHandItem().getCount() == 1, "Im Kampf nimmt der Stein kein zweites");
                    })
                    .thenWaitUntil(() -> h.assertTrue(e[0].baustelle().stand() == Baustelle.Stand.STEHT, "Er baut von selbst"))
                    .thenExecute(() -> {
                        h.assertTrue(e[0].baustelle().plan() == Bauplan.MAUERN, "Zuerst immer Mauern");
                        e[0].setHealth(e[0].getMaxHealth() * 0.5f);
                        s.moveTo(b.punkt(new Vec3(23, 8, -60)));
                    })
                    .thenWaitUntil(() -> h.assertTrue(e[0].wartet(), "Sind alle fort, hoert er auf"))
                    .thenExecuteAfter(2, () -> {
                        h.assertTrue(e[0].getHealth() == e[0].getMaxHealth() && e[0].gestalt() == 1 && be.zustand() == GrundsteinBlock.Zustand.WARTET, "Alles auf Anfang");
                        h.assertTrue(bauwerk(h, b) == 0 && feld(h, b).stream().allMatch(p -> zustand(h, p) == BauplatteBlock.Zustand.FEST), "Der Platz ist wieder leer und ganz");
                        e[0].wecke(s);
                        final CompoundTag tag = new CompoundTag();
                        e[0].saveWithoutId(tag);
                        final LetzterErbauer neu = FremdeEntities.LETZTER_ERBAUER.get().create(sl);
                        neu.load(tag);
                        h.assertTrue(neu.wartet() && b.equals(neu.platz()), "Nach dem Laden wartet er wieder, am selben Platz");
                        weg(h, s);
                        raeume(h, b);
                    }).thenSucceed();
        });
    }

    private static List<BlockPos> feld(final GameTestHelper h, final Bauplatz b)
    {
        final List<BlockPos> alle = new ArrayList<>();
        final int n = Bauplatz.PARZELLEN * Bauplatz.PARZELLE;
        for (int x = 0; x < n; x++)
        {
            for (int z = 0; z < n; z++)
            {
                alle.add(b.feld(Bauplatz.FELD.offset(x, 0, z)));
            }
        }
        return alle;
    }

    private static BauplatteBlock.Zustand zustand(final GameTestHelper h, final BlockPos p)
    {
        final BlockState z = h.getLevel().getBlockState(p);
        return z.getBlock() instanceof BauplatteBlock ? z.getValue(BauplatteBlock.ZUSTAND) : null;
    }

    private static long bauwerk(final GameTestHelper h, final Bauplatz b)
    {
        return BlockPos.betweenClosedStream(b.raum()).filter(p -> h.getLevel().getBlockState(p).is(FremdeItems.BAUWERK.get())).count();
    }

    // ---------------------------------------------------------------- Die vier Plaene

    /** Eine helle Platte mitten in einer hellen Flaeche. */
    private static BlockPos mitte(final GameTestHelper h, final Set<BlockPos> hell)
    {
        return hell.stream().max(Comparator.comparingLong(p -> BlockPos.betweenClosedStream(p.offset(-2, 0, -2), p.offset(2, 0, 2)).filter(hell::contains).count())).orElseThrow();
    }

    /** Eine rote Platte in der Reihe direkt vor dem Podest, dort verdeckt ihn nichts. */
    private static BlockPos vorn(final Bauplatz b, final Set<BlockPos> rot)
    {
        for (int x = 0; x < 35; x++)
        {
            final BlockPos p = b.feld(Bauplatz.FELD.offset((x + 15) % 35, 0, 34));
            if (rot.contains(p))
            {
                return p;
            }
        }
        throw new IllegalStateException("keine rote Platte vor dem Podest");
    }

    /**
     * Wer hell steht, dem geschieht nichts. Wer rot steht, den trifft es. Bloecke von Spielern bleiben, wo sie sind, und am Ende ist der Platz
     * wieder ganz.
     */
    private static void pruefe(final GameTestHelper h, final Rotation r, final Bauplan plan, final int phase)
    {
        mitStadt(h, r, (b, be) -> {
            final ServerLevel sl = h.getLevel();
            final ServerPlayer gut = kaempfer(h, entwurf(b, 22, 7, 10));
            final ServerPlayer schlecht = kaempfer(h, entwurf(b, 24, 7, 10));
            final LetzterErbauer[] e = {null};
            final BlockPos[] ort = {null, null, null, null};
            h.startSequence().thenWaitUntil(() -> h.assertTrue(be.erbauer() != null, "Erbauer da"))
                    .thenExecuteAfter(65, () -> {
                        e[0] = be.erbauer();
                        be.gib(gut);
                        e[0].setHealth(e[0].getMaxHealth() * (phase == 1 ? 1 : phase == 2 ? 0.5f : 0.15f));
                    })
                    .thenExecuteAfter(LetzterErbauer.WACH_AB + 2, () -> {
                        h.assertTrue(e[0].gestalt() == phase, "Gestalt " + phase + ": " + e[0].gestalt());
                        e[0].baue(sl, plan);
                        h.assertTrue(e[0].lage() == Lage.ZEICHNET && e[0].anteil() == 0.5f, "Er zeichnet, und haelt mehr aus");
                        ort[0] = mitte(h, e[0].baustelle().hell());
                        ort[1] = vorn(b, e[0].baustelle().rot());
                        h.assertTrue(zustand(h, ort[0]) == BauplatteBlock.Zustand.HELL && zustand(h, ort[1]) == BauplatteBlock.Zustand.ROT, "Der Grundriss leuchtet");
                        stelle(gut, ort[0].above());
                        stelle(schlecht, ort[1].above());
                        // Ein Block der Spieler, wo gleich gebaut wird oder etwas faellt
                        ort[2] = ort[0].offset(1, plan == Bauplan.DECKE ? 5 : 1, 1);
                        ort[3] = ort[1].offset(1, 1, 0);
                        sl.setBlock(ort[2], Blocks.COBBLESTONE.defaultBlockState(), 2);
                        sl.setBlock(ort[3], Blocks.TORCH.defaultBlockState(), 2);
                    })
                    .thenWaitUntil(() -> h.assertTrue(e[0].baustelle().stand() == Baustelle.Stand.STEHT, "Der Schlag"))
                    .thenExecute(() -> {
                        if (plan == Bauplan.BRUECKE)
                        {
                            h.assertTrue(e[0].baustelle().rot().stream().allMatch(p -> e[0].baustelle().offen(sl, p) && sl.getBlockState(p).getCollisionShape(sl, p).isEmpty()), "Alles Rote ist fort");
                            h.assertTrue(e[0].baustelle().hell().stream().noneMatch(p -> e[0].baustelle().offen(sl, p)), "Alles Helle traegt");
                        }
                        if (plan == Bauplan.TUERME)
                        {
                            h.assertTrue(b.hoehe(gut.getY()) >= Bauplatz.GERUEST - 1.01, "Der Turm hat ihn gehoben: " + b.hoehe(gut.getY()));
                        }
                        if (plan == Bauplan.MAUERN)
                        {
                            h.assertTrue(bauwerk(h, b) > 60, "Mauern stehen: " + bauwerk(h, b));
                        }
                    })
                    .thenExecuteAfter(17, () -> {
                        h.assertTrue(gut.getHealth() == 1000, plan + ": Hell ist sicher, es fehlen " + (1000 - gut.getHealth()));
                        final float weg = 1000 - schlecht.getHealth();
                        h.assertTrue(plan == Bauplan.BRUECKE ? weg == 0 : weg >= 10 && weg < 80, plan + ": Rot trifft: " + weg);
                        weg(h, gut);
                        weg(h, schlecht);
                    })
                    .thenExecuteAfter(4, () -> h.assertTrue(e[0].lage() == Lage.VERSETZT || e[0].lage() == Lage.ERSCHOEPFT, "Danach kommt er herunter: " + e[0].lage()))
                    .thenExecuteAfter(20, () -> h.assertTrue(e[0].lage() == Lage.ERSCHOEPFT && e[0].anteil() == 1.5f && Math.abs(b.hoehe(e[0].getY()) - 7) < 7, "und schnauft: " + e[0].lage() + " " + b.hoehe(e[0].getY())))
                    .thenWaitUntil(() -> h.assertTrue(e[0].baustelle().stand() == Baustelle.Stand.LEER, "Er raeumt wieder ab"))
                    .thenExecute(() -> {
                        h.assertTrue(bauwerk(h, b) == 0, "Nichts bleibt stehen: " + bauwerk(h, b));
                        h.assertTrue(feld(h, b).stream().allMatch(p -> zustand(h, p) == BauplatteBlock.Zustand.FEST), "Der Boden ist wieder ganz");
                        h.assertTrue(sl.getBlockState(ort[2]).is(Blocks.COBBLESTONE), "Der Block der Spieler steht noch: " + sl.getBlockState(ort[2]));
                        h.assertTrue(plan == Bauplan.BRUECKE || sl.getBlockState(ort[3]).is(Blocks.TORCH), "Die Fackel steht noch: " + sl.getBlockState(ort[3]));
                        h.assertTrue(sl.getEntitiesOfClass(ItemEntity.class, b.raum(), i -> !i.getItem().is(Items.TORCH)).isEmpty(), "Nichts faellt als Gegenstand herunter");
                        raeume(h, b);
                    }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "erbauer_mauern", timeoutTicks = 900)
    public static void mauernSchuetzen(final GameTestHelper h)
    {
        pruefe(h, Rotation.NONE, Bauplan.MAUERN, 1);
    }

    @GameTest(template = TEMPLATE, batch = "erbauer_tuerme", timeoutTicks = 900)
    public static void tuermeHeben(final GameTestHelper h)
    {
        pruefe(h, Rotation.CLOCKWISE_90, Bauplan.TUERME, 2);
    }

    @GameTest(template = TEMPLATE, batch = "erbauer_bruecke", timeoutTicks = 900)
    public static void nurDerWegBleibt(final GameTestHelper h)
    {
        pruefe(h, Rotation.CLOCKWISE_180, Bauplan.BRUECKE, 3);
    }

    @GameTest(template = TEMPLATE, batch = "erbauer_decke", timeoutTicks = 900)
    public static void dieDeckeFaellt(final GameTestHelper h)
    {
        pruefe(h, Rotation.COUNTERCLOCKWISE_90, Bauplan.DECKE, 1);
    }

    @GameTest(template = TEMPLATE, batch = "erbauer_schief", timeoutTicks = 900)
    public static void schiefeMauernSchuetzenAuch(final GameTestHelper h)
    {
        pruefe(h, Rotation.NONE, Bauplan.MAUERN, 3);
    }

    /** Ein ganzer Kampf ohne Eingriff: Er baut mehrmals, wechselt die Plaene, schlaegt zu und sitzt nirgends fest. */
    @GameTest(template = TEMPLATE, batch = "erbauer_kampf", timeoutTicks = 3600)
    public static void kaempftAbwechselnd(final GameTestHelper h)
    {
        mitStadt(h, Rotation.CLOCKWISE_90, (b, be) -> {
            final ServerPlayer s = kaempfer(h, entwurf(b, 23, 7, 20));
            final LetzterErbauer[] e = {null};
            final Map<Lage, Integer> lagen = new HashMap<>();
            final List<Bauplan> plaene = new ArrayList<>();
            final Baustelle.Stand[] vor = {Baustelle.Stand.LEER};
            final int[] uhr = {0};
            final float[] weg = {0};
            h.startSequence().thenWaitUntil(() -> h.assertTrue(be.erbauer() != null, "Erbauer da"))
                    .thenExecuteAfter(65, () -> {
                        e[0] = be.erbauer();
                        be.gib(s);
                    })
                    .thenWaitUntil(() -> {
                        final LetzterErbauer x = e[0];
                        lagen.merge(x.lage(), 1, Integer::sum);
                        if (x.baustelle().stand() == Baustelle.Stand.ANSAGE && vor[0] != Baustelle.Stand.ANSAGE)
                        {
                            plaene.add(x.baustelle().plan());
                        }
                        vor[0] = x.baustelle().stand();
                        h.assertTrue(b.raum().inflate(1).contains(x.position()), "Er bleibt in der Stadt: " + x.position());
                        uhr[0]++;
                        weg[0] += 1000 - s.getHealth();
                        s.setHealth(1000);
                        if (uhr[0] % 150 == 0)
                        {
                            // Der Spieler laeuft herum, auch aufs Geruest und in den Keller
                            final int[][] orte = {{23, 7, 30}, {2, 13, 40}, {12, 7, 20}, {38, 7, 40}, {43, 13, 20}, {26, 7, 15}, {20, 0, 25}};
                            final int[] o = orte[uhr[0] / 150 % orte.length];
                            stelle(s, entwurf(b, o[0], o[1], o[2]));
                        }
                        if (uhr[0] == 900)
                        {
                            x.setHealth(x.getMaxHealth() * 0.5f);
                        }
                        if (uhr[0] == 1700)
                        {
                            x.setHealth(x.getMaxHealth() * 0.15f);
                        }
                        h.assertTrue(uhr[0] >= 2800, "laeuft");
                    })
                    .thenExecute(() -> {
                        h.assertTrue(plaene.size() >= 5 && Set.copyOf(plaene).size() >= 3, "Er baut immer wieder etwas anderes: " + plaene + " " + lagen);
                        for (int i = 1; i < plaene.size(); i++)
                        {
                            h.assertTrue(plaene.get(i) != plaene.get(i - 1), "nie zweimal hintereinander dasselbe: " + plaene);
                        }
                        h.assertTrue(lagen.getOrDefault(Lage.HIEB, 0) > 80 && lagen.getOrDefault(Lage.WURF, 0) > 20 && lagen.getOrDefault(Lage.ERSCHOEPFT, 0) > 200, "Er nutzt alles, was er kann: " + lagen);
                        h.assertTrue(e[0].gestalt() == 3, "zuletzt ohne Mensch");
                        h.assertTrue(weg[0] > 200, "und er trifft jemanden, der nur herumsteht: " + weg[0]);
                        Fremde.LOGGER.info("Letzter Erbauer, 2800 Ticks: {} Schaden, {} {}", weg[0], plaene, lagen);
                        weg(h, s);
                        raeume(h, b);
                    }).thenSucceed();
        });
    }

    /** Sein Ende: Die Stadt steht einmal fertig da und vergeht wieder. Nach sieben Tagen holt ihn ein Lot zurueck. */
    @GameTest(template = TEMPLATE, batch = "erbauer_ende", timeoutTicks = 3000)
    public static void dieStadtStehtEinmalFertig(final GameTestHelper h)
    {
        mitStadt(h, Rotation.COUNTERCLOCKWISE_90, (b, be) -> {
            final ServerLevel sl = h.getLevel();
            final ServerPlayer s = kaempfer(h, entwurf(b, 23, 7, 9));
            final LetzterErbauer[] e = {null};
            final int teile = GrundsteinBlockEntity.teile(sl).size();
            h.startSequence().thenWaitUntil(() -> h.assertTrue(be.erbauer() != null, "Erbauer da"))
                    .thenExecuteAfter(65, () -> {
                        e[0] = be.erbauer();
                        be.gib(s);
                    })
                    .thenExecuteAfter(LetzterErbauer.WACH_AB + 2, () -> {
                        e[0].baue(sl, Bauplan.BRUECKE);
                        e[0].setHealth(1);
                        e[0].invulnerableTime = 0;
                        e[0].hurt(sl.damageSources().playerAttack(s), 400);
                        h.assertTrue(e[0].isDeadOrDying() && be.zustand() == GrundsteinBlock.Zustand.LEER && be.feiert(), "Er ist besiegt: " + e[0].getHealth());
                        h.assertTrue(feld(h, b).stream().allMatch(p -> zustand(h, p) == BauplatteBlock.Zustand.FEST), "Der Boden schliesst sich sofort");
                    })
                    .thenWaitUntil(() -> h.assertTrue(!be.feiert(), "Schicht um Schicht"))
                    .thenExecuteAfter(2, () -> {
                        h.assertTrue(bauwerk(h, b) > teile * 0.95, "Die Stadt steht: " + bauwerk(h, b) + " von " + teile);
                        h.assertTrue(sl.noCollision(s), "Niemand ist eingemauert");
                        h.assertTrue(sl.getEntitiesOfClass(ItemEntity.class, b.raum(), i -> i.getItem().is(Ausruestung.LETZTER_BAUPLAN.get())).size() == 1, "Ein Bauplan faellt");
                        h.assertTrue(be.nochTage(sl) == GrundsteinBlockEntity.WIEDERKEHR && !be.gib(s), "Vorher nimmt der Stein kein Lot");
                    })
                    .thenExecuteAfter(600, () -> h.assertTrue(bauwerk(h, b) > teile * 0.95, "Eine Weile bleibt sie"))
                    .thenWaitUntil(() -> {
                        if (sl.getGameTime() % 20 == 0)
                        {
                            h.assertTrue(bauwerk(h, b) == 0, "Dann vergeht sie");
                        }
                        else
                        {
                            h.fail("Dann vergeht sie");
                        }
                    })
                    .thenExecute(() -> {
                        be.setzeFort(sl, GrundsteinBlockEntity.WIEDERKEHR);
                        h.assertTrue(be.gib(s) && be.erbauer() != null && be.erbauer().lage() == Lage.ERWACHEN, "Nach sieben Tagen holt ihn ein Lot zurueck");
                        weg(h, s);
                        raeume(h, b);
                    }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Ort im End

    /** Sie entsteht nur im Vergessen, steht dort auf festem Boden vor dem Tor, und haeufig genug, dass man eine findet. */
    @GameTest(template = TEMPLATE, batch = "bauplatz_end", timeoutTicks = 400)
    public static void stehtImVergessen(final GameTestHelper h)
    {
        final ServerLevel e = h.getLevel().getServer().getLevel(Level.END);
        final Structure bau = e.registryAccess().registryOrThrow(Registries.STRUCTURE).get(UnfertigeStadt.SCHLUESSEL);
        h.assertTrue(bau instanceof UnfertigeStadt, "Bauwerk ist eingetragen");
        h.assertTrue(e.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).containsKey(Fremde.id("unfertige_stadt")), "und hat einen Satz");
        int gefunden = 0;
        int geprueft = 0;
        StructureStart start = null;
        for (int i = 0; i < 160; i++)
        {
            final double w = i * 2.399;
            final double weit = (i % 4 == 0 ? 6000 : 12000) + i * 20;
            final ChunkPos c = new ChunkPos(BlockPos.containing(Math.cos(w) * weit, 60, Math.sin(w) * weit));
            final StructureStart versuch = bau.generate(e.registryAccess(), e.getChunkSource().getGenerator(), e.getChunkSource().getGenerator().getBiomeSource(), e.getChunkSource().randomState(),
                    e.getStructureManager(), e.getSeed(), c, 0, e, bau.biomes()::contains);
            final boolean vergessen = Ringe.ring(Ringe.ringWert(e, c.getMiddleBlockPosition(0))) == 4;
            h.assertTrue(vergessen || !versuch.isValid(), "Nur im Vergessen, nicht bei " + c);
            geprueft += vergessen ? 1 : 0;
            if (versuch.isValid())
            {
                gefunden++;
                start = versuch;
            }
        }
        Fremde.LOGGER.info("Unfertige Stadt: {} von {} Stellen im Vergessen taugen", gefunden, geprueft);
        h.assertTrue(geprueft > 80 && gefunden >= geprueft * 0.04, "Genug Stellen taugen: " + gefunden + " von " + geprueft);
        final var teil = (UnfertigeStadt.Teil) start.getPieces().getFirst();
        final var kasten = start.getBoundingBox();
        h.assertTrue(kasten.minY() > e.getMinBuildHeight() && kasten.maxY() < e.getMaxBuildHeight(), "Sie passt in die Welt: " + kasten);
        h.assertTrue(teil.templatePosition() != null, "Ort bekannt");
        h.succeed();
    }

    // ---------------------------------------------------------------- Der Letzte Bauplan

    private static void klick(final GameTestHelper h, final ServerPlayer s, final ItemStack plan, final BlockPos p, final Direction blick)
    {
        s.moveTo(s.getX(), s.getY(), s.getZ(), blick.toYRot(), 0);
        s.setItemInHand(InteractionHand.MAIN_HAND, plan);
        s.getCooldowns().removeCooldown(plan.getItem());
        plan.useOn(new UseOnContext(s, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false)));
    }

    /** Zwei Ecken merken, woanders gedreht bauen: Jeder Block kostet sein Gegenstueck, nichts entsteht umsonst, nichts wird ersetzt. */
    @GameTest(template = TEMPLATE, batch = "letzter_bauplan", timeoutTicks = 300)
    public static void bauplanBautNoch(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 130, Blocks.STONE, 14, 10, false);
        sobaldGeladen(h, p, 16, () -> {
            final ServerLevel sl = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.offset(0, 0, 10));
            final BlockPos a = p.offset(-8, 0, 2);
            final BlockState treppe = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
            sl.setBlock(a, Blocks.OAK_PLANKS.defaultBlockState(), 3);
            sl.setBlock(a.above(), Blocks.OAK_PLANKS.defaultBlockState(), 3);
            sl.setBlock(a.offset(0, 0, -1), treppe, 3);
            sl.setBlock(a.offset(1, 0, 0), Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), 3);
            sl.setBlock(a.offset(2, 0, 0), Blocks.CHEST.defaultBlockState(), 3);
            sl.setBlock(a.offset(2, 0, -1), Blocks.LAVA_CAULDRON.defaultBlockState(), 3);
            // Die Fackel haengt an einem Block, der im Plan erst nach ihr kaeme
            sl.setBlock(a.offset(1, 1, 0), Blocks.WALL_TORCH.defaultBlockState().setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, Direction.EAST), 3);
            sl.setBlock(a.offset(0, 2, 0), Blocks.LANTERN.defaultBlockState(), 3);
            final ItemStack plan = new ItemStack(Ausruestung.LETZTER_BAUPLAN.get());
            klick(h, s, plan, a, Direction.NORTH);
            h.assertTrue(!LetzterBauplan.beschrieben(plan), "Eine Ecke reicht nicht");
            klick(h, s, plan, a.offset(LetzterBauplan.SEITE, 0, 0), Direction.NORTH);
            h.assertTrue(!LetzterBauplan.beschrieben(plan), "Zu gross wird nicht gemerkt");
            klick(h, s, plan, a.offset(2, 2, -1), Direction.NORTH);
            h.assertTrue(LetzterBauplan.beschrieben(plan) && LetzterBauplan.lies(sl, a, a.offset(2, 2, -1), Direction.NORTH).size() == 6, "Gemerkt ohne Truhe und Lava");

            final BlockPos b = p.offset(4, 0, 0);
            s.getInventory().add(new ItemStack(Items.OAK_PLANKS, 5));
            s.getInventory().add(new ItemStack(Items.STONE_SLAB, 1));
            s.getInventory().add(new ItemStack(Items.TORCH, 1));
            s.getInventory().add(new ItemStack(Items.LANTERN, 1));
            // Nach Osten gedreht: Was vor ihm lag, liegt jetzt im Osten
            klick(h, s, plan, b.below(), Direction.EAST);
            h.assertTrue(sl.getBlockState(b).is(Blocks.OAK_PLANKS) && sl.getBlockState(b.above()).is(Blocks.OAK_PLANKS) && sl.getBlockState(b.above(2)).is(Blocks.LANTERN), "Grundstock steht");
            h.assertTrue(sl.getBlockState(b.offset(1, 0, 0)).isAir() && sl.getBlockState(b.offset(0, 0, 1)).isAir(), "Ohne Treppe keine Treppe, mit einer Stufe keine doppelte");
            h.assertTrue(sl.getBlockState(b.offset(0, 1, 1)).is(Blocks.WALL_TORCH) && sl.getBlockState(b.offset(0, 1, 1)).getValue(net.minecraft.world.level.block.WallTorchBlock.FACING) == Direction.SOUTH, "Die Fackel haengt, gedreht: " + sl.getBlockState(b.offset(0, 1, 1)));
            h.assertTrue(zaehle(s, Items.OAK_PLANKS) == 3 && zaehle(s, Items.STONE_SLAB) == 1 && zaehle(s, Items.TORCH) == 0 && zaehle(s, Items.LANTERN) == 0, "Jeder Block kostet genau sein Gegenstueck");

            s.getInventory().add(new ItemStack(Items.OAK_STAIRS, 1));
            s.getInventory().add(new ItemStack(Items.STONE_SLAB, 2));
            LetzterBauplan.baue(sl, s, plan, b);
            final BlockState gedreht = sl.getBlockState(b.offset(1, 0, 0));
            h.assertTrue(gedreht.is(Blocks.OAK_STAIRS) && gedreht.getValue(StairBlock.FACING) == Direction.EAST, "Nachgereicht: die Treppe, gedreht: " + gedreht);
            h.assertTrue(sl.getBlockState(b.offset(0, 0, 1)).getValue(SlabBlock.TYPE) == SlabType.DOUBLE && zaehle(s, Items.STONE_SLAB) == 1 && zaehle(s, Items.OAK_PLANKS) == 3, "Die doppelte Stufe kostet zwei, was steht, kostet nichts");
            sl.setBlock(b, Blocks.DIAMOND_BLOCK.defaultBlockState(), 3);
            h.assertTrue(LetzterBauplan.baue(sl, s, plan, b) == 0 && sl.getBlockState(b).is(Blocks.DIAMOND_BLOCK), "Was im Weg steht, bleibt");

            s.setShiftKeyDown(true);
            plan.use(sl, s, InteractionHand.MAIN_HAND);
            h.assertTrue(!LetzterBauplan.beschrieben(plan), "Geduckt geleert");
            weg(h, s);
            abbauen(h, p, 14, 10);
            h.succeed();
        });
    }

    private static int zaehle(final ServerPlayer s, final Item was)
    {
        return s.getInventory().countItem(was);
    }
}
