package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.koenig.Koenig;
import fantasyserver.fremde.koenig.KoenigDaten;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

/**
 * Einladung des Fahlen Gastes (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 5.2): eine gelbe Karte, die zu einem
 * Knochenhort in Ring 4 fuehrt, in dem das Stueck fuer genau diesen Spieler sicher liegt.
 * <ul>
 *     <li>Ziel: der naechste freie Hort in Ring 4 (hoechstens {@link #SUCHE} Bloecke), {@link #STILL_ABSTAND} Bloecke um ihn ohne
 *     Zivilisation. Zwei Einladungen fuehren nie zum selben Hort.</li>
 *     <li>Kennt die Welt keinen solchen Hort, sagt die Karte eine stille Stelle in Ring 4 zu ({@link #stelle}). Der Hort entsteht dort erst,
 *     wenn der Eingeladene auf {@link #ENTSTEHT} Bloecke heran ist.</li>
 *     <li>Die Karte nennt Himmelsrichtung und grobe Entfernung, unter {@link #NAH} Bloecken schimmert sie.</li>
 *     <li>Beim ersten Oeffnen des Horts durch den Eingeladenen liegt das Stueck darin, dann verfaellt die Karte.</li>
 * </ul>
 */
public class Einladung extends Item
{
    public static final double SUCHE = 2000;
    public static final double NAH = 32;
    /** So nah muss der Eingeladene sein, damit ein zugesagter Hort entsteht. */
    public static final double ENTSTEHT = 80;
    /** Zugesagte Stellen liegen so weit entfernt (Bloecke), oder kurz hinter der Grenze von Ring 4. */
    public static final int STELLE_MIN = 250;
    public static final int STELLE_MAX = 700;
    public static final int STILL_ABSTAND = 64;
    private static final String[] ENTFERNUNG = {"nah", "fern", "weit"};

    public Einladung(final Properties eigenschaften)
    {
        super(eigenschaften.stacksTo(1));
    }

    // ---------------------------------------------------------------- Vergabe

    /**
     * Der Gast laesst eine Einladung da. Wer schon eine offene hat, bekommt eine neue Karte zum selben Hort.
     *
     * @return ob es eine Einladung gab (nicht, wenn das Stueck ruht oder ringsum alles bewohnt oder Meer ist)
     */
    public static boolean vergib(final ServerPlayer sp)
    {
        final ServerLevel level = sp.serverLevel();
        final KoenigDaten d = KoenigDaten.get(sp.server);
        if (fantasyserver.fremde.koenig.Koenig.ruht(sp))
        {
            return false;
        }
        BlockPos ziel = d.einladungVon(level, sp.getUUID());
        if (ziel == null)
        {
            ziel = suche(level, sp.blockPosition(), d);
            if (ziel != null)
            {
                d.lade(level, ziel, sp.getUUID());
            }
            else
            {
                ziel = stelle(level, sp.blockPosition(), sp.getRandom());
                if (ziel == null)
                {
                    return false;
                }
                d.sageZu(level, ziel, sp.getUUID());
            }
        }
        final ItemStack karte = karte(ziel, sp.getUUID());
        if (!sp.getInventory().add(karte))
        {
            sp.drop(karte, false);
        }
        return true;
    }

    /** Der naechste Hort, der passt, sonst null. Horte, die es nicht mehr gibt, fallen dabei aus der Liste. */
    public static BlockPos suche(final ServerLevel level, final BlockPos von, final KoenigDaten d)
    {
        BlockPos beste = null;
        double besteDist = SUCHE * SUCHE;
        for (final long l : d.horte(level))
        {
            final BlockPos p = BlockPos.of(l);
            final double dist = p.distSqr(von);
            if (dist > besteDist || d.eingeladen(level, p) != null)
            {
                continue;
            }
            if (level.isLoaded(p) && !(level.getBlockEntity(p) instanceof KnochenhortBlockEntity))
            {
                d.hortWeg(level, p);
                continue;
            }
            if (passt(level, p))
            {
                beste = p;
                besteDist = dist;
            }
        }
        return beste;
    }

    /**
     * Eine stille Stelle an Land in Ring 4, ohne dass dort etwas geladen wird (nur Biom und Zivilisation). Wer Ring 4 noch nicht erreicht
     * hat, bekommt eine kurz hinter dessen Grenze, in seiner Richtung.
     *
     * @return die Stelle (Hoehe: Meeresspiegel) oder null
     */
    public static BlockPos stelle(final ServerLevel level, final BlockPos von, final net.minecraft.util.RandomSource zufall)
    {
        if (level.dimension() != Level.OVERWORLD)
        {
            return null;
        }
        final BlockPos spawn = level.getSharedSpawnPos();
        final double grenze = fantasyserver.fremde.Config.ringGrenzen()[3];
        final double hier = fantasyserver.fremde.welt.Ringe.distanz(level, von);
        final double winkel = Math.atan2(von.getZ() - spawn.getZ(), von.getX() - spawn.getX());
        for (int i = 0; i < 48; i++)
        {
            final double weite = STELLE_MIN + zufall.nextDouble() * (STELLE_MAX - STELLE_MIN);
            final double x;
            final double z;
            if (hier >= grenze)
            {
                final double w = zufall.nextDouble() * Math.PI * 2;
                x = von.getX() + Math.cos(w) * weite;
                z = von.getZ() + Math.sin(w) * weite;
            }
            else
            {
                final double w = winkel + (zufall.nextDouble() - 0.5) * 0.02 * i;
                x = spawn.getX() + Math.cos(w) * (grenze + weite);
                z = spawn.getZ() + Math.sin(w) * (grenze + weite);
            }
            final BlockPos p = BlockPos.containing(x, level.getSeaLevel(), z);
            final var biom = level.getUncachedNoiseBiome(p.getX() >> 2, p.getY() >> 2, p.getZ() >> 2);
            if (level.getWorldBorder().isWithinBounds(p) && !biom.is(BiomeTags.IS_OCEAN) && !biom.is(BiomeTags.IS_RIVER) && passt(level, p))
            {
                return p;
            }
        }
        return null;
    }

    /**
     * Der Eingeladene ist nah: Der zugesagte Hort entsteht auf festem Boden bei der Stelle. Ist dort keiner, zieht die Einladung um.
     *
     * @return wo der Hort steht oder wohin die Karte jetzt fuehrt, null, wenn sie verfaellt
     */
    public static BlockPos entstehe(final ServerLevel level, final BlockPos stelle, final ServerPlayer sp)
    {
        final KoenigDaten d = KoenigDaten.get(level.getServer());
        BlockPos hort = null;
        for (int i = 0; i < 6 && hort == null; i++)
        {
            hort = fantasyserver.fremde.entity.Knochensammler.nestAnlegen(level, stelle.offset(12 * (i % 3 - 1), 0, 12 * (i / 3)), level.getRandom()).orElse(null);
        }
        d.einladungWeg(level, stelle);
        if (hort != null)
        {
            d.lade(level, hort, sp.getUUID());
            return hort;
        }
        final BlockPos neu = stelle(level, sp.blockPosition(), level.getRandom());
        if (neu != null)
        {
            d.sageZu(level, neu, sp.getUUID());
        }
        return neu;
    }

    /** Ring 4 und still: der Hort und vier Punkte im Abstand {@link #STILL_ABSTAND} ohne Zivilisation. */
    public static boolean passt(final ServerLevel level, final BlockPos p)
    {
        if (!Koenig.stueckMoeglich(level, p))
        {
            return false;
        }
        for (final BlockPos q : new BlockPos[] {p, p.north(STILL_ABSTAND), p.south(STILL_ABSTAND), p.east(STILL_ABSTAND), p.west(STILL_ABSTAND)})
        {
            if (Zivilisation.grad(level, q) >= fantasyserver.fremde.koenig.Vorhang.STILLE)
            {
                return false;
            }
        }
        return true;
    }

    public static ItemStack karte(final BlockPos hort, final UUID spieler)
    {
        final ItemStack karte = new ItemStack(FremdeItems.EINLADUNG.get());
        final CompoundTag tag = new CompoundTag();
        tag.putLong("Hort", hort.asLong());
        tag.putUUID("Gast", spieler);
        karte.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return karte;
    }

    /** Ziel der Karte, sonst null. */
    public static BlockPos ziel(final ItemStack karte)
    {
        final CompoundTag tag = karte.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.contains("Hort") ? BlockPos.of(tag.getLong("Hort")) : null;
    }

    private static UUID gast(final ItemStack karte)
    {
        final CompoundTag tag = karte.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.hasUUID("Gast") ? tag.getUUID("Gast") : null;
    }

    // ---------------------------------------------------------------- Ankunft

    /**
     * Der Eingeladene oeffnet seinen Hort: Das Stueck liegt darin, die Einladung ist erfuellt.
     *
     * @return ob das Stueck hineingelegt wurde
     */
    public static boolean liefere(final ServerLevel level, final BlockPos pos, final KnochenhortBlockEntity hort, final Player p)
    {
        final KoenigDaten d = KoenigDaten.get(level.getServer());
        if (!p.getUUID().equals(d.eingeladen(level, pos)))
        {
            return false;
        }
        d.einladungWeg(level, pos);
        final ItemStack rest = hort.einlagern(new ItemStack(FremdeItems.STUECK.get()));
        if (!rest.isEmpty())
        {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, rest);
        }
        level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1f, 0.6f);
        return true;
    }

    // ---------------------------------------------------------------- Karte

    @Override
    public void inventoryTick(final ItemStack karte, final Level level, final Entity wer, final int platz, final boolean gewaehlt)
    {
        if (level instanceof ServerLevel sl && wer instanceof ServerPlayer sp && sp.tickCount % 20 == 0)
        {
            pruefe(karte, sl, sp);
        }
    }

    /** Verfaellt die Karte, wenn ihre Einladung erfuellt oder der Hort fort ist, sonst zeigt sie den Weg. @return ob sie noch gilt */
    public static boolean pruefe(final ItemStack karte, final ServerLevel sl, final ServerPlayer sp)
    {
        BlockPos ziel = ziel(karte);
        final UUID gast = gast(karte);
        if (ziel != null && sp.getUUID().equals(gast) && KoenigDaten.get(sl.getServer()).zugesagt(sl, ziel) && gast.equals(KoenigDaten.get(sl.getServer()).eingeladen(sl, ziel))
                && Math.hypot(ziel.getX() - sp.getX(), ziel.getZ() - sp.getZ()) <= ENTSTEHT && sl.isLoaded(ziel))
        {
            ziel = entstehe(sl, ziel, sp);
            if (ziel != null)
            {
                karte.set(DataComponents.CUSTOM_DATA, karte(ziel, gast).get(DataComponents.CUSTOM_DATA));
            }
        }
        if (ziel == null || gast == null || !gast.equals(KoenigDaten.get(sl.getServer()).eingeladen(sl, ziel)))
        {
            // Die Einladung ist erfuellt oder der Hort ist fort
            karte.setCount(0);
            sp.displayClientMessage(Component.translatable("item.fremde.einladung.zerfaellt"), true);
            sl.playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.6f, 0.5f);
            return false;
        }
        final double dx = ziel.getX() + 0.5 - sp.getX();
        final double dz = ziel.getZ() + 0.5 - sp.getZ();
        final double dist = Math.sqrt(dx * dx + dz * dz);
        final ItemLore lore = new ItemLore(List.of(
                Component.translatable("item.fremde.einladung.richtung." + richtung(dx, dz)).withStyle(ChatFormatting.GOLD),
                Component.translatable("item.fremde.einladung." + entfernung(dist)).withStyle(ChatFormatting.GOLD)));
        if (!lore.equals(karte.get(DataComponents.LORE)))
        {
            karte.set(DataComponents.LORE, lore);
        }
        final boolean nah = dist < NAH;
        if (nah != karte.has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE))
        {
            if (nah)
            {
                karte.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            }
            else
            {
                karte.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
            }
        }
        return true;
    }

    /** Himmelsrichtung 0 (Norden, Mitternacht) bis 7 im Uhrzeigersinn. */
    public static int richtung(final double dx, final double dz)
    {
        final double grad = Mth.atan2(dx, -dz) * Mth.RAD_TO_DEG;
        return Math.floorMod((int) Math.round(grad / 45.0), 8);
    }

    public static String entfernung(final double dist)
    {
        return ENTFERNUNG[dist < 160 ? 0 : dist < 640 ? 1 : 2];
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable("item.fremde.einladung.text").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC));
    }
}
