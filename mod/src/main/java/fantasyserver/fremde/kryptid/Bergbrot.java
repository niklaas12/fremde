package fantasyserver.fremde.kryptid;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.welt.Spielzeit;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Pfennigbrot (docs/fremde/10-kryptiden.md, Abschnitt 3.7): Wo ein Spieler den Bergmoench gesehen hat, nimmt der Berg Brot, das im Umkreis
 * von {@link #WEITE} Bloecken auf dem Boden liegt, hoechstens eines je Spieltag. Nach {@link #TAGE} Tagen hintereinander liegt Erz da, und
 * die Stelle ist vergessen. Ein ausgelassener Tag faengt von vorn an. Startwerte.
 */
public final class Bergbrot
{
    public static final double WEITE = 6.0;
    public static final int TAGE = 3;
    /** So viele Spieltage ohne Brot merkt sich der Berg eine Stelle. */
    public static final int VERGESSEN = 10;
    public static final int STELLEN_MAX = 32;
    public static final double DIAMANT_CHANCE = 0.25;

    private Bergbrot()
    {
    }

    /** Merkt sich eine Stelle, falls keine bekannte in der Naehe liegt. */
    public static void merke(final ServerLevel sl, final BlockPos pos)
    {
        KryptidDaten.get(sl.getServer()).brotstelle(sl, pos, Spielzeit.spieltag(sl.getServer()), WEITE, STELLEN_MAX);
    }

    public static void onServerTick(final MinecraftServer server)
    {
        if (server.getTickCount() % 100 != 50)
        {
            return;
        }
        final long heute = Spielzeit.spieltag(server);
        final KryptidDaten daten = KryptidDaten.get(server);
        for (final KryptidDaten.Brotstelle s : daten.brotstellen())
        {
            if (heute - s.tag() > VERGESSEN)
            {
                daten.ersetze(s, null);
                continue;
            }
            final ServerLevel sl = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(s.dim())));
            if (sl != null && sl.isPositionEntityTicking(BlockPos.of(s.pos())))
            {
                nimm(sl, s, heute);
            }
        }
    }

    /** Nimmt ein Brot, falls heute noch keines genommen ist. Liefert die Zahl der Tage in Folge, 0 ohne Brot. */
    public static int nimm(final ServerLevel sl, final KryptidDaten.Brotstelle s, final long heute)
    {
        if (s.folge() > 0 && s.tag() >= heute)
        {
            return 0;
        }
        final BlockPos pos = BlockPos.of(s.pos());
        final List<ItemEntity> brote = sl.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(WEITE), e -> e.isAlive() && e.onGround() && e.getItem().is(Items.BREAD));
        if (brote.isEmpty())
        {
            return 0;
        }
        final ItemEntity brot = brote.getFirst();
        final ItemStack rest = brot.getItem().copy();
        rest.shrink(1);
        if (rest.isEmpty())
        {
            brot.discard();
        }
        else
        {
            brot.setItem(rest);
        }
        final int folge = s.folge() > 0 && s.tag() == heute - 1 ? s.folge() + 1 : 1;
        final boolean fertig = folge >= TAGE;
        KryptidDaten.get(sl.getServer()).ersetze(s, fertig ? null : new KryptidDaten.Brotstelle(s.dim(), s.pos(), folge, heute));
        sl.sendParticles(ParticleTypes.SMOKE, brot.getX(), brot.getY() + 0.2, brot.getZ(), 10, 0.2, 0.1, 0.2, 0.01);
        sl.playSound(null, pos, FremdeSounds.BERGMOENCH_KLOPFEN.get(), SoundSource.NEUTRAL, 2f, 1f);
        if (fertig)
        {
            lohn(sl, brot);
        }
        for (final ServerPlayer p : sl.players())
        {
            if (p.distanceToSqr(brot) <= 16 * 16)
            {
                p.displayClientMessage(Component.translatable("entity.fremde.bergmoench.brot." + folge).withStyle(fertig ? ChatFormatting.GOLD : ChatFormatting.GRAY), true);
                final Art art = Art.get(Fremde.id("bergmoench"));
                if (fertig && art != null)
                {
                    Bestiarium.hebe(p, art, BestiariumWissen.ERFORSCHT);
                }
            }
        }
        return folge;
    }

    private static void lohn(final ServerLevel sl, final ItemEntity ort)
    {
        final RandomSource z = sl.getRandom();
        lege(sl, ort, Items.RAW_IRON, 12 + z.nextInt(9));
        lege(sl, ort, Items.RAW_GOLD, 6 + z.nextInt(5));
        if (z.nextDouble() < DIAMANT_CHANCE)
        {
            lege(sl, ort, Items.DIAMOND, 1 + z.nextInt(2));
        }
    }

    private static void lege(final ServerLevel sl, final ItemEntity ort, final Item was, final int anzahl)
    {
        final ItemEntity e = new ItemEntity(sl, ort.getX(), ort.getY() + 0.1, ort.getZ(), new ItemStack(was, anzahl));
        e.setDefaultPickUpDelay();
        sl.addFreshEntity(e);
    }
}
