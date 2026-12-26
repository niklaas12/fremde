package fantasyserver.fremde.kryptid;

import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Merkt sich, welche Art die Spur hinterlassen hat (Art-ID, auch Varianten) und ob das Wesen aus Ei oder Befehl kam. */
public class SpurBlockEntity extends BlockEntity
{
    private ResourceLocation art;
    private boolean kuenstlich;

    public SpurBlockEntity(final BlockPos pos, final BlockState state)
    {
        super(FremdeItems.SPUR_BE.get(), pos, state);
    }

    public ResourceLocation art()
    {
        return art;
    }

    /** Spur eines Wesens aus Ei oder Befehl: Sie nennt die Art, zaehlt aber nicht fuers Bestiarium. */
    public boolean kuenstlich()
    {
        return kuenstlich;
    }

    public void setzeArt(final ResourceLocation id, final boolean ausEiOderBefehl)
    {
        art = id;
        kuenstlich = ausEiOderBefehl;
        setChanged();
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        if (art != null)
        {
            tag.putString("Art", art.toString());
            tag.putBoolean("Kuenstlich", kuenstlich);
        }
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        art = tag.contains("Art") ? ResourceLocation.tryParse(tag.getString("Art")) : null;
        kuenstlich = tag.getBoolean("Kuenstlich");
    }
}
