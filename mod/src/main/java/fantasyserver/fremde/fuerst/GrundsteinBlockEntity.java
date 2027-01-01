package fantasyserver.fremde.fuerst;

import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.LetzterErbauer;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.welt.FremdeDaten;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Merkt sich, wer auf dem Podest wartet. Fehlt der Erbauer (frisch erzeugte Stadt, entfernt durch einen Befehl), stellt der Stein ihn wieder hin.
 * Nach seinem Ende baut der Stein die Stadt ein einziges Mal fertig ({@link #feiere}), und der Platz bleibt {@link #WIEDERKEHR} Spieltage leer.
 */
public class GrundsteinBlockEntity extends BlockEntity
{
    public static final int WIEDERKEHR = 7;
    /** So lange steht die fertige Stadt, die oberste Schicht am kuerzesten. */
    public static final int STEHT = 1200;
    public static final int SCHICHT_TAKT = 3;
    private static final int TAKT = 20;
    /** So viele Pruefungen in Folge muss er fehlen: Wesen laden spaeter als Bloecke. */
    private static final int FEHLT_BIS = 4;

    private UUID erbauer;
    private long seit = -1;
    private int fehlt;
    /** Naechste Schicht der fertigen Stadt (Hoehe im Entwurf), -1 = es wird nicht gefeiert. */
    private int schicht = -1;
    private int spitze;

    public GrundsteinBlockEntity(final BlockPos pos, final BlockState zustand)
    {
        super(FremdeItems.GRUNDSTEIN_BE.get(), pos, zustand);
    }

    public GrundsteinBlock.Zustand zustand()
    {
        return getBlockState().getValue(GrundsteinBlock.ZUSTAND);
    }

    public Bauplatz platz()
    {
        return Bauplatz.von(worldPosition, getBlockState().getValue(GrundsteinBlock.FACING));
    }

    public LetzterErbauer erbauer()
    {
        return erbauer != null && level instanceof ServerLevel sl && sl.getEntity(erbauer) instanceof LetzterErbauer e && e.isAlive() ? e : null;
    }

    private void setze(final GrundsteinBlock.Zustand z)
    {
        level.setBlock(worldPosition, getBlockState().setValue(GrundsteinBlock.ZUSTAND, z), 3);
        setChanged();
    }

    public void tick(final ServerLevel sl)
    {
        if (schicht >= 0 && sl.getGameTime() % SCHICHT_TAKT == 0)
        {
            baueSchicht(sl);
        }
        if (sl.getGameTime() % TAKT != 0 || zustand() == GrundsteinBlock.Zustand.LEER || sl.getDifficulty() == Difficulty.PEACEFUL)
        {
            return;
        }
        final Vec3 ort = platz().punkt(Bauplatz.PLATZ);
        if (erbauer() != null || !sl.isPositionEntityTicking(BlockPos.containing(ort)) || !sl.hasNearbyAlivePlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 96))
        {
            fehlt = 0;
            return;
        }
        if (++fehlt >= FEHLT_BIS)
        {
            fehlt = 0;
            stelleHin(sl);
        }
    }

    private LetzterErbauer stelleHin(final ServerLevel sl)
    {
        final LetzterErbauer e = FremdeEntities.LETZTER_ERBAUER.get().create(sl);
        if (e == null)
        {
            return null;
        }
        e.anPlatz(platz());
        e.finalizeSpawn(sl, sl.getCurrentDifficultyAt(e.blockPosition()), MobSpawnType.STRUCTURE, null);
        if (!sl.addFreshEntity(e))
        {
            return null;
        }
        erbauer = e.getUUID();
        setze(GrundsteinBlock.Zustand.WARTET);
        return e;
    }

    /** Spieltage, bis er wiederkommt, 0 = das naechste Lot holt ihn. */
    public long nochTage(final ServerLevel sl)
    {
        return seit < 0 ? 0 : Math.max(0, seit + WIEDERKEHR - FremdeDaten.get(sl.getServer()).spieltag());
    }

    /** Jemand haelt ein Altes Lot an den Stein. @return ob er es nimmt */
    public boolean gib(final Player p)
    {
        if (!(level instanceof ServerLevel sl) || zustand() == GrundsteinBlock.Zustand.WACH)
        {
            return false;
        }
        if (sl.getDifficulty() == Difficulty.PEACEFUL)
        {
            p.displayClientMessage(Component.translatable("block.fremde.grundstein.friedlich"), true);
            return false;
        }
        if (zustand() == GrundsteinBlock.Zustand.LEER && nochTage(sl) > 0)
        {
            p.displayClientMessage(Component.translatable("block.fremde.grundstein.leer", nochTage(sl)), true);
            return false;
        }
        final LetzterErbauer da = erbauer();
        final LetzterErbauer e = da != null ? da : stelleHin(sl);
        if (e == null)
        {
            return false;
        }
        schicht = -1;
        e.wecke(p);
        setze(GrundsteinBlock.Zustand.WACH);
        return true;
    }

    /** Ohne Lot gibt es nur einen Hinweis. */
    public void reiche(final Player p)
    {
        if (level instanceof ServerLevel sl)
        {
            p.displayClientMessage(switch (zustand())
            {
                case WACH -> Component.translatable("block.fremde.grundstein.wach");
                case LEER -> nochTage(sl) > 0 ? Component.translatable("block.fremde.grundstein.leer", nochTage(sl)) : Component.translatable("block.fremde.grundstein.wartet");
                case WARTET -> Component.translatable("block.fremde.grundstein.wartet");
            }, true);
        }
    }

    /** Er steht wieder an seinem Tisch. */
    public void wartet()
    {
        setze(GrundsteinBlock.Zustand.WARTET);
    }

    /** Er ist besiegt. Die Stadt wird fertig, ein einziges Mal. */
    public void fort(final ServerLevel sl)
    {
        erbauer = null;
        seit = FremdeDaten.get(sl.getServer()).spieltag();
        setze(GrundsteinBlock.Zustand.LEER);
        feiere(sl);
    }

    /** Fuer Tests: Er ist seit so vielen Spieltagen fort. */
    public void setzeFort(final ServerLevel sl, final long tage)
    {
        seit = FremdeDaten.get(sl.getServer()).spieltag() - tage;
    }

    // ---------------------------------------------------------------- Die fertige Stadt

    private static StructureTemplate vorlage(final ServerLevel sl)
    {
        return sl.getStructureManager().getOrCreate(UnfertigeStadt.FERTIG);
    }

    /** Alle Bauteile der fertigen Stadt. Ihre Orte sind die des Entwurfs. */
    public static List<StructureTemplate.StructureBlockInfo> teile(final ServerLevel sl)
    {
        return vorlage(sl).filterBlocks(BlockPos.ZERO, Suendenbruch.einstellungen(net.minecraft.world.level.block.Rotation.NONE).setMirror(Mirror.NONE), FremdeItems.BAUWERK.get());
    }

    public void feiere(final ServerLevel sl)
    {
        spitze = vorlage(sl).getSize().getY() - 1;
        schicht = Bauplatz.BODEN;
        setChanged();
    }

    public boolean feiert()
    {
        return schicht >= 0;
    }

    private void baueSchicht(final ServerLevel sl)
    {
        final Bauplatz platz = platz();
        int n = 0;
        for (final StructureTemplate.StructureBlockInfo i : teile(sl))
        {
            if (i.pos().getY() != schicht)
            {
                continue;
            }
            final BlockPos p = platz.feld(i.pos());
            // Niemand wird eingemauert
            if (sl.getEntitiesOfClass(LivingEntity.class, new AABB(p), e -> !e.isSpectator()).isEmpty()
                    && BauwerkBlock.setze(sl, p, i.state(), STEHT + (spitze - schicht) * 5 + sl.getRandom().nextInt(20)))
            {
                n++;
            }
        }
        if (n > 0)
        {
            sl.playSound(null, worldPosition.above(4), FremdeSounds.ERBAUER_BAUEN.get(), SoundSource.BLOCKS, 3f, 0.8f + 0.5f * schicht / Math.max(1, spitze));
        }
        schicht = schicht >= spitze ? -1 : schicht + 1;
        setChanged();
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider register)
    {
        super.saveAdditional(tag, register);
        tag.putLong("Seit", seit);
        tag.putInt("Schicht", schicht);
        tag.putInt("Spitze", spitze);
        if (erbauer != null)
        {
            tag.putUUID("Erbauer", erbauer);
        }
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider register)
    {
        super.loadAdditional(tag, register);
        seit = tag.contains("Seit") ? tag.getLong("Seit") : -1;
        schicht = tag.contains("Schicht") ? tag.getInt("Schicht") : -1;
        spitze = tag.getInt("Spitze");
        erbauer = tag.hasUUID("Erbauer") ? tag.getUUID("Erbauer") : null;
    }
}
