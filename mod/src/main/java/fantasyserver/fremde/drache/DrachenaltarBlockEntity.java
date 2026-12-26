package fantasyserver.fremde.drache;

import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Zutaten und Ritual des {@link DrachenaltarBlock}: die Herzen eines Alten, eines Uralten und eines Heiligen desselben Elements und Drachenblut. */
public class DrachenaltarBlockEntity extends BlockEntity
{
    public static final List<Drachenstufe> STUFEN = List.of(Drachenstufe.ALT, Drachenstufe.URALT, Drachenstufe.HEILIG);
    public static final int BLUT = 3;
    /** So viele Ticks vergehen vom Ruf, bis er erscheint. */
    public static final int RUFEN = 100;
    public static final int SICHER = 100;
    /** So viele Pruefungen in Folge (alle 100 Ticks) darf er fehlen, dann gilt der Kampf als verloren. */
    private static final int FEHLT_BIS = 3;

    public enum Grund
    {
        JA, WELT, FRIEDLICH, RING, BEWOHNT, HIMMEL, PLATZ, LEBT
    }

    private final ItemStack[] herzen = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
    private int blut;
    private int rufen;
    private int sicher;
    private int fehlt;
    private UUID drache;

    public DrachenaltarBlockEntity(final BlockPos pos, final BlockState state)
    {
        super(Erstgeborene.DRACHENALTAR_BE.get(), pos, state);
    }

    public boolean aktiv()
    {
        return getBlockState().getValue(DrachenaltarBlock.AKTIV);
    }

    public List<ItemStack> herzen()
    {
        return List.of(herzen);
    }

    public int blut()
    {
        return blut;
    }

    /** Element der Herzen, die schon liegen, sonst null. */
    public Drachenelement element()
    {
        for (final ItemStack h : herzen)
        {
            final Drachenherz.Herkunft von = h.get(Drachenherz.HERKUNFT);
            if (von != null)
            {
                return von.element();
            }
        }
        return null;
    }

    public boolean vollstaendig()
    {
        return blut >= BLUT && java.util.Arrays.stream(herzen).noneMatch(ItemStack::isEmpty);
    }

    // ---------------------------------------------------------------- Zutaten

    /** Legt eine Zutat auf den Altar. @return null, wenn er sie genommen hat, sonst der Schluessel der Meldung */
    public String lege(final ItemStack stack)
    {
        if (aktiv())
        {
            return "altar.fremde.aktiv";
        }
        if (stack.is(FremdeItems.DRACHENBLUT.get()))
        {
            if (blut >= BLUT)
            {
                return "altar.fremde.blut";
            }
            blut++;
        }
        else
        {
            final Drachenherz.Herkunft von = stack.get(Drachenherz.HERKUNFT);
            final int platz = von == null ? -1 : STUFEN.indexOf(von.stufe());
            if (platz < 0)
            {
                return "altar.fremde.stufe";
            }
            if (element() != null && element() != von.element())
            {
                return "altar.fremde.element";
            }
            if (!herzen[platz].isEmpty())
            {
                return "altar.fremde.doppelt";
            }
            herzen[platz] = stack.copyWithCount(1);
        }
        geaendert();
        return null;
    }

    void gib(final ServerPlayer spieler, final ItemStack stack)
    {
        final String grund = lege(stack);
        if (grund != null)
        {
            sage(spieler, Component.translatable(grund));
            return;
        }
        stack.consume(1, spieler);
        level.playSound(null, worldPosition, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1f, 0.7f);
        sage(spieler, vollstaendig() ? Component.translatable("altar.fremde.bereit") : fehlend());
    }

    /** Leere Hand: Im Schleichen nimmt man alles zurueck. Sonst ruft man ihn, beim zweiten Mal innerhalb von {@link #SICHER} Ticks. */
    void beruehrt(final ServerPlayer spieler)
    {
        if (aktiv())
        {
            sage(spieler, Component.translatable("altar.fremde.aktiv"));
        }
        else if (spieler.isShiftKeyDown())
        {
            nimmAlles().forEach(s -> spieler.getInventory().placeItemBackInInventory(s));
        }
        else if (!vollstaendig())
        {
            sage(spieler, fehlend());
        }
        else
        {
            final Grund grund = pruefe((ServerLevel) level, worldPosition, element());
            if (grund != Grund.JA)
            {
                sage(spieler, Component.translatable("altar.fremde.grund." + grund.name().toLowerCase(java.util.Locale.ROOT)));
            }
            else if (sicher > 0)
            {
                beginne();
            }
            else
            {
                sicher = SICHER;
                sage(spieler, Component.translatable("altar.fremde.sicher", name(element())).withStyle(ChatFormatting.RED));
            }
        }
    }

    public List<ItemStack> nimmAlles()
    {
        final List<ItemStack> raus = new ArrayList<>();
        for (int i = 0; i < herzen.length; i++)
        {
            if (!herzen[i].isEmpty())
            {
                raus.add(herzen[i]);
                herzen[i] = ItemStack.EMPTY;
            }
        }
        if (blut > 0)
        {
            raus.add(new ItemStack(FremdeItems.DRACHENBLUT.get(), blut));
            blut = 0;
        }
        geaendert();
        return raus;
    }

    /** Fuellt ihn ganz (Testbefehl). */
    public void fuelle(final Drachenelement element)
    {
        for (int i = 0; i < herzen.length; i++)
        {
            herzen[i] = herz(element, STUFEN.get(i));
        }
        blut = BLUT;
        geaendert();
    }

    public static ItemStack herz(final Drachenelement element, final Drachenstufe stufe)
    {
        final ItemStack h = new ItemStack(FremdeItems.DRACHENHERZ.get());
        h.set(Drachenherz.HERKUNFT, new Drachenherz.Herkunft(element, stufe));
        return h;
    }

    private Component fehlend()
    {
        final List<Component> liste = new ArrayList<>();
        for (int i = 0; i < herzen.length; i++)
        {
            if (herzen[i].isEmpty())
            {
                liste.add(Component.translatable("altar.fremde.herz." + STUFEN.get(i).getSerializedName()));
            }
        }
        if (blut < BLUT)
        {
            liste.add(Component.translatable("altar.fremde.herz.blut", BLUT - blut));
        }
        final MutableComponent alle = Component.empty();
        for (int i = 0; i < liste.size(); i++)
        {
            alle.append(i == 0 ? "" : ", ").append(liste.get(i));
        }
        return Component.translatable("altar.fremde.fehlt", alle);
    }

    private static Component name(final Drachenelement element)
    {
        return new Drachenherz.Herkunft(element, Drachenstufe.ERSTGEBOREN).name();
    }

    private static void sage(final ServerPlayer spieler, final Component text)
    {
        spieler.displayClientMessage(text.getStyle().getColor() == null ? text.copy().withStyle(ChatFormatting.GOLD) : text, true);
    }

    // ---------------------------------------------------------------- Ritual

    public static Grund pruefe(final ServerLevel level, final BlockPos pos, final Drachenelement element)
    {
        if (level.dimension() != Level.OVERWORLD)
        {
            return Grund.WELT;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL)
        {
            return Grund.FRIEDLICH;
        }
        if (Ringe.ring(Ringe.ringWert(level, pos)) < 4)
        {
            return Grund.RING;
        }
        if (Ruhe.bewohnt(Zivilisation.grad(level, pos)))
        {
            return Grund.BEWOHNT;
        }
        if (!level.canSeeSky(pos.above()))
        {
            return Grund.HIMMEL;
        }
        if (UrDaten.get(level).lebt(level, element))
        {
            return Grund.LEBT;
        }
        return Drachenhort.platzFuer(level, pos, Drachenhort.typ(element), Drachenstufe.ERSTGEBOREN, 5, 14) == null ? Grund.PLATZ : Grund.JA;
    }

    /** Der Ruf beginnt. Nach {@link #RUFEN} Ticks erscheint er. */
    public void beginne()
    {
        rufen = 1;
        sicher = 0;
        fehlt = 0;
        level.setBlock(worldPosition, getBlockState().setValue(DrachenaltarBlock.AKTIV, true), Block.UPDATE_ALL);
        level.playSound(null, worldPosition, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 3f, 0.6f);
        geaendert();
    }

    public void tick(final ServerLevel sl)
    {
        sicher = Math.max(0, sicher - 1);
        if (rufen > 0)
        {
            final double h = rufen * 0.12;
            for (int i = 0; i < 6; i++)
            {
                final double w = rufen * 0.2 + Math.PI * i / 3;
                sl.sendParticles(i % 2 == 0 ? ParticleTypes.END_ROD : element().teilchen(), worldPosition.getX() + 0.5 + Math.cos(w) * 2.5, worldPosition.getY() + h,
                        worldPosition.getZ() + 0.5 + Math.sin(w) * 2.5, 1, 0.02, 0.02, 0.02, 0.01);
            }
            if (++rufen > RUFEN)
            {
                rufen = 0;
                erscheine(sl);
            }
        }
        else if (aktiv() && sl.getGameTime() % 100 == 0)
        {
            fehlt = drache != null && sl.getEntity(drache) instanceof EchterDrache d && d.isAlive() ? 0 : fehlt + 1;
            if (fehlt >= FEHLT_BIS)
            {
                gescheitert();
            }
        }
    }

    /** Der Erstgeborene kommt. Ohne Platz bleibt alles auf dem Altar liegen. */
    public EchterDrache erscheine(final ServerLevel sl)
    {
        final Drachenelement element = element();
        final BlockPos p = element == null ? null : Drachenhort.platzFuer(sl, worldPosition, Drachenhort.typ(element), Drachenstufe.ERSTGEBOREN, 5, 14);
        if (p == null || !(Spawner.spawne(sl, Drachenhort.typ(element), p, MobSpawnType.EVENT) instanceof EchterDrache d))
        {
            beruhigen();
            return null;
        }
        d.setzeStufe(Drachenstufe.ERSTGEBOREN);
        d.setHealth(d.getMaxHealth());
        d.urkampf().setzeAltar(worldPosition);
        drache = d.getUUID();
        UrDaten.get(sl).setze(element, drache, worldPosition);
        sl.playSound(null, p, d.stimme("ambient"), SoundSource.HOSTILE, 8f, 0.5f);
        sl.playSound(null, p, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 8f, 0.6f);
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, d.getX(), d.getY() + 3, d.getZ(), 3, 2, 1, 2, 0);
        sl.sendParticles(element.teilchen(), d.getX(), d.getY() + 3, d.getZ(), 200, 4, 3, 4, 0.2);
        sl.players().stream().filter(s -> s.distanceToSqr(d) < Urkampf.GEGNER_WEITE * Urkampf.GEGNER_WEITE)
                .forEach(s -> s.sendSystemMessage(Component.translatable("drache.fremde.erst.kommt", d.getDisplayName()).withStyle(ChatFormatting.GOLD)));
        setChanged();
        return d;
    }

    /** Sieg: Alles ist verbraucht. */
    void gesiegt()
    {
        java.util.Arrays.fill(herzen, ItemStack.EMPTY);
        blut = 0;
        beruhigen();
    }

    /** Niederlage: Das Herz des Heiligen und ein Drachenblut bleiben. */
    void gescheitert()
    {
        herzen[0] = ItemStack.EMPTY;
        herzen[1] = ItemStack.EMPTY;
        blut = Math.min(blut, BLUT / 3);
        beruhigen();
    }

    private void beruhigen()
    {
        rufen = 0;
        fehlt = 0;
        drache = null;
        level.setBlock(worldPosition, getBlockState().setValue(DrachenaltarBlock.AKTIV, false), Block.UPDATE_ALL);
        geaendert();
    }

    // ---------------------------------------------------------------- Speichern

    private void geaendert()
    {
        setChanged();
        if (level != null)
        {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        for (int i = 0; i < herzen.length; i++)
        {
            if (!herzen[i].isEmpty())
            {
                tag.put("Herz" + i, herzen[i].save(registries));
            }
        }
        tag.putInt("Blut", blut);
        tag.putInt("Rufen", rufen);
        if (drache != null)
        {
            tag.putUUID("Drache", drache);
        }
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        for (int i = 0; i < herzen.length; i++)
        {
            herzen[i] = tag.contains("Herz" + i) ? ItemStack.parseOptional(registries, tag.getCompound("Herz" + i)) : ItemStack.EMPTY;
        }
        blut = tag.getInt("Blut");
        rufen = tag.getInt("Rufen");
        drache = tag.hasUUID("Drache") ? tag.getUUID("Drache") : null;
    }

    @Override
    public CompoundTag getUpdateTag(final HolderLookup.Provider registries)
    {
        final CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket()
    {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
