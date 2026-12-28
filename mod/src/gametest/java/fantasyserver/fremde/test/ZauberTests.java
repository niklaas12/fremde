package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;

/** Die fuenf Zauber aus src/zauberdeko. Laeuft nur mit Iron's Spellbooks (test.sh kompat), sonst sind die Tests sofort fertig. */
@GameTestHolder(Fremde.MOD_ID + "_kompat")
@PrefixGameTestTemplate(false)
public final class ZauberTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "kompat_zauber";

    private ZauberTests()
    {
    }

    /** Baut eine Kammer und fuehrt den Test darin aus, nur mit Iron's. */
    private static void kammer(final GameTestHelper h, final int hoehe, final java.util.function.Consumer<BlockPos> test)
    {
        if (!ModList.get().isLoaded("irons_spellbooks"))
        {
            h.succeed();
            return;
        }
        final BlockPos p = plattform(h, hoehe, Blocks.STONE, 8, 5, true);
        sobaldGeladen(h, p, 10, () -> test.accept(p));
    }

    /** Alles, was Iron's-Klassen anfasst. Eigene Klasse: Sonst laedt sie schon die Pruefung der Testklasse, und ohne den Mod stuerzt der Lauf ab. */
    private static final class Irons
    {
        static void wirke(final GameTestHelper h, final String name, final LivingEntity wer, final LivingEntity ziel)
        {
            final AbstractSpell z = SpellRegistry.getSpell(Fremde.id(name));
            final MagicData daten = new MagicData(true);
            if (ziel != null)
            {
                daten.setAdditionalCastData(new TargetEntityCastData(ziel));
            }
            z.onCast(h.getLevel(), 1, wer, CastSource.COMMAND, daten);
        }

        static boolean da(final String name)
        {
            final AbstractSpell z = SpellRegistry.getSpell(Fremde.id(name));
            return z != null && z != SpellRegistry.none() && z.isEnabled() && z.getSchoolType() != null;
        }
    }

    private static Mob feind(final GameTestHelper h, final BlockPos p)
    {
        final Mob m = starr(h, EntityType.HUSK, p);
        m.setSilent(true);
        return m;
    }

    /** Eine Zauber-ID, die verschwindet, macht Schriftrollen und Buecher alter Welten kaputt. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void alleZauberDa(final GameTestHelper h)
    {
        if (ModList.get().isLoaded("irons_spellbooks"))
        {
            for (final String n : List.of("tauschgriff", "basiliskenblick", "irrlichtreigen", "wilde_jagd", "mondlichtung"))
            {
                h.assertTrue(Irons.da(n), n + " fehlt");
            }
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void tauschgriff(final GameTestHelper h)
    {
        kammer(h, 60, p -> {
            final Mob wer = starr(h, EntityType.IRON_GOLEM, p.west(3));
            final Mob z = feind(h, p.east(3));
            // Ein Boss steht zu fest
            final Mob boss = feind(h, p.north(5));
            boss.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(300);
            boss.setHealth(300);
            final Vec3 a = wer.position(), b = z.position(), c = boss.position();
            Irons.wirke(h, "tauschgriff", wer, z);
            h.assertTrue(wer.position().distanceTo(b) < 0.1 && z.position().distanceTo(a) < 0.1, "Plaetze getauscht: " + wer.position() + ", " + z.position());
            h.assertTrue(z.getHealth() < z.getMaxHealth() && z.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "verletzt und gelaehmt");
            Irons.wirke(h, "tauschgriff", wer, boss);
            h.assertTrue(boss.position().distanceTo(c) < 0.1 && !boss.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "der Boss bleibt stehen");
            abbauen(h, p, 8, 5);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void basiliskenblick(final GameTestHelper h)
    {
        kammer(h, 80, p -> {
            final Mob wer = starr(h, EntityType.VILLAGER, p.west(4));
            final Mob z = feind(h, p.east(2));
            wer.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, z.getBoundingBox().getCenter());
            for (int i = 0; i < 4; i++)
            {
                Irons.wirke(h, "basiliskenblick", wer, null);
            }
            h.assertTrue(z.getHealth() < z.getMaxHealth(), "verletzt");
            h.assertTrue(z.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !z.hasEffect(MobEffects.WEAKNESS), "schwer, noch nicht versteinert");
            Irons.wirke(h, "basiliskenblick", wer, null);
            h.assertTrue(z.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() == 9 && z.hasEffect(MobEffects.WEAKNESS), "beim fuenften Mal versteinert");
            abbauen(h, p, 8, 5);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void irrlichtreigen(final GameTestHelper h)
    {
        kammer(h, 100, p -> {
            final Mob wer = starr(h, EntityType.VILLAGER, p.west(3));
            final Mob kuh = starr(h, EntityType.COW, p.west(3).north(3));
            final Mob z = feind(h, p.east(3));
            Irons.wirke(h, "irrlichtreigen", wer, null);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(z.getHealth() < z.getMaxHealth(), "noch kein Licht getroffen"))
                    .thenExecute(() -> {
                        h.assertTrue(kuh.getHealth() == kuh.getMaxHealth(), "friedliche Tiere bleiben verschont");
                        abbauen(h, p, 8, 5);
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void wildeJagd(final GameTestHelper h)
    {
        kammer(h, 120, p -> {
            final Mob wer = starr(h, EntityType.VILLAGER, p.west(5));
            final Mob z = feind(h, p.east(2));
            wer.setYRot(-90);
            Irons.wirke(h, "wilde_jagd", wer, null);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(z.getHealth() < z.getMaxHealth(), "die Hunde treffen nicht"))
                    .thenExecute(() -> {
                        h.assertTrue(wer.getHealth() == wer.getMaxHealth(), "der Zauberer bleibt heil");
                        abbauen(h, p, 8, 5);
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void mondlichtung(final GameTestHelper h)
    {
        kammer(h, 140, p -> {
            final Mob wer = starr(h, EntityType.IRON_GOLEM, p);
            wer.setHealth(20);
            final Mob z = feind(h, p.east(2));
            z.setTarget(wer);
            Irons.wirke(h, "mondlichtung", wer, null);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(wer.getHealth() > 20, "heilt nicht"))
                    .thenExecute(() -> {
                        h.assertTrue(z.getTarget() == null && z.getHealth() == z.getMaxHealth(), "vergisst sein Ziel, bleibt aber heil");
                        abbauen(h, p, 8, 5);
                    })
                    .thenSucceed();
        });
    }
}
