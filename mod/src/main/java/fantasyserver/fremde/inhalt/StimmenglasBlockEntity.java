package fantasyserver.fremde.inhalt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Haelt die {@link Stimme} eines gesetzten Stimmenglases. */
public class StimmenglasBlockEntity extends BlockEntity
{
    /** Nicht oefter als alle so viele Ticks. */
    public static final int PAUSE = 10;
    private Stimme stimme;
    private long zuletzt = Long.MIN_VALUE / 2;

    public StimmenglasBlockEntity(final BlockPos pos, final BlockState state)
    {
        super(FremdeItems.STIMMENGLAS_BE.get(), pos, state);
    }

    public Stimme stimme()
    {
        return stimme;
    }

    /** @return ob etwas zu hoeren war */
    public boolean spiele()
    {
        if (stimme == null || !(level instanceof ServerLevel sl) || sl.getGameTime() - zuletzt < PAUSE)
        {
            return false;
        }
        final var klang = BuiltInRegistries.SOUND_EVENT.get(stimme.klang());
        if (klang == null)
        {
            return false;
        }
        zuletzt = sl.getGameTime();
        sl.playSound(null, worldPosition, klang, SoundSource.RECORDS, 1f, stimme.hoehe());
        sl.sendParticles(ParticleTypes.NOTE, worldPosition.getX() + 0.5, worldPosition.getY() + 0.95, worldPosition.getZ() + 0.5, 1, 0, 0, 0, 0);
        return true;
    }

    @Override
    protected void applyImplicitComponents(final DataComponentInput werte)
    {
        super.applyImplicitComponents(werte);
        stimme = werte.get(Stimme.STIMME.get());
    }

    @Override
    protected void collectImplicitComponents(final DataComponentMap.Builder werte)
    {
        super.collectImplicitComponents(werte);
        werte.set(Stimme.STIMME.get(), stimme);
    }

    @Override
    @Deprecated
    public void removeComponentsFromTag(final CompoundTag tag)
    {
        tag.remove("stimme");
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider register)
    {
        super.saveAdditional(tag, register);
        if (stimme != null)
        {
            Stimme.CODEC.encodeStart(NbtOps.INSTANCE, stimme).ifSuccess(t -> tag.put("stimme", t));
        }
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider register)
    {
        super.loadAdditional(tag, register);
        stimme = tag.contains("stimme") ? Stimme.CODEC.parse(NbtOps.INSTANCE, tag.get("stimme")).result().orElse(null) : null;
    }
}
