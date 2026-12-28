package fantasyserver.fremde.drache;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.spawn.Spawner;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Der Kampf eines Erstgeborenen (docs/fremde/13-echte-drachen.md, Abschnitte 7 und 19). Fuenf Phasen, je ein Fuenftel seines Lebens:
 * <ol>
 *     <li>Boden: Biss, Schwanz, Odem und Elementarfeld, kein Flug.</li>
 *     <li>Luft: Er landet nur kurz.</li>
 *     <li>Sein Element beherrscht den Platz: grosses Elementarfeld fast ohne Pause.</li>
 *     <li>Zwei erwachsene Drachen anderer Elemente kommen ihm zu Hilfe.</li>
 *     <li>Der letzte Atem: Wer nach {@link #ATEM_LADEN} Ticks nicht in Deckung ist, stirbt.</li>
 * </ol>
 * Er ist so stark wie 90 % eines Bosses aus Kataklysmen: Er setzt nach ({@link Nachsetzen}) und waechst mit der Zahl der Gegner.
 * Ein Treffer nimmt ihm hoechstens {@link #TREFFER} seines Lebens. Ist {@link #VERLASSEN} Ticks lang kein Gegner mehr da, verschwindet er,
 * und am Altar bleibt ein Drittel der Zutaten.
 */
public final class Urkampf
{
    /** So weit entfernt er sich vom Altar. */
    public static final double ARENA = 48;
    /** Wer weiter vom Altar weg ist, gilt als geflohen. */
    public static final double GEGNER_WEITE = 64;
    public static final int VERLASSEN = 600;
    public static final float TREFFER = 0.02f;
    public static final int GESCHWISTER = 2;
    public static final int ATEM_LADEN = 120;
    public static final int ATEM_PAUSE = 900;
    public static final double ATEM_WEITE = 48;
    private static final double MELDUNG = 128;

    private final EchterDrache drache;
    private final Set<Drachenelement> geschwister = EnumSet.noneOf(Drachenelement.class);
    private BlockPos altar;
    private int verlassen;
    private int atem;
    private int atemPause;
    private final Nachsetzen nachsetzen;
    private final Set<UUID> dabei = new HashSet<>();
    private int gruppe = 1;

    public Urkampf(final EchterDrache drache)
    {
        this.drache = drache;
        nachsetzen = new Nachsetzen(drache);
    }

    public static void register(final IEventBus bus)
    {
        // Nach allen anderen: Was auch immer den Schaden vergroessert, mehr als zwei Hundertstel gehen nicht durch
        bus.addListener(EventPriority.LOWEST, (LivingDamageEvent.Pre e) -> {
            if (e.getEntity() instanceof EchterDrache d && d.erstgeboren() && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY))
            {
                e.setNewDamage(Math.min(e.getNewDamage(), d.getMaxHealth() * TREFFER));
            }
        });
    }

    public static int phaseFuer(final float anteil)
    {
        return anteil > 0.8f ? 1 : anteil > 0.6f ? 2 : anteil > 0.4f ? 3 : anteil > 0.2f ? 4 : 5;
    }

    public void setzeAltar(final BlockPos pos)
    {
        altar = pos.immutable();
    }

    public BlockPos altar()
    {
        return altar;
    }

    /** Holt er gerade zum letzten Atem aus? */
    public boolean laedt()
    {
        return atem > 0;
    }

    private Vec3 mitte()
    {
        return altar == null ? drache.position() : Vec3.atBottomCenterOf(altar);
    }

    /** Alle, die noch gegen ihn kaempfen koennen. */
    public List<ServerPlayer> gegner(final ServerLevel level)
    {
        return level.players().stream().filter(p -> p.isAlive() && !p.isCreative() && !p.isSpectator()
                && p.position().subtract(mitte()).horizontalDistance() <= GEGNER_WEITE && drache.erreichbar(p)).toList();
    }

    // ---------------------------------------------------------------- Ablauf

    /** @return ob er in diesem Tick noch frei handelt */
    public boolean tick(final ServerLevel level)
    {
        if (drache.tickCount % 20 == 0 && !nachsehen(level))
        {
            return false;
        }
        final LivingEntity gegner = drache.getTarget();
        nachsetzen.tick(level, gegner(level), gegner == null || !gegner.isAlive() || laedt() || drache.ruft() || drache.feldFordert());
        if (atem > 0)
        {
            laden(level);
            return false;
        }
        atemPause = Math.max(0, atemPause - 1);
        final LivingEntity ziel = gegner;
        if (ziel == null || !ziel.isAlive())
        {
            return true;
        }
        if (drache.phase() >= 4 && geschwister.size() < GESCHWISTER && drache.tickCount % 40 == 0)
        {
            rufeGeschwister(level, ziel);
        }
        if (drache.phase() >= 5 && atemPause <= 0)
        {
            atemBeginnt(level);
            return false;
        }
        return true;
    }

    /** Einmal je Sekunde. @return false, wenn er verschwunden ist */
    private boolean nachsehen(final ServerLevel level)
    {
        if (altar != null && !UrDaten.get(level).istEr(drache.element(), drache.getUUID()))
        {
            // Waehrend er in ungeladenem Gelaende stand, wurde ein anderer gerufen. Sein Altar merkt selbst, dass er fehlt
            drache.weiterziehen();
            return false;
        }
        gegner(level).forEach(p -> dabei.add(p.getUUID()));
        if (dabei.size() > gruppe)
        {
            setzeGruppe(dabei.size());
        }
        verlassen = gegner(level).isEmpty() ? verlassen + 20 : 0;
        if (verlassen >= VERLASSEN || level.getDifficulty() == Difficulty.PEACEFUL)
        {
            scheitern(level);
            return false;
        }
        if (altar != null && drache.position().subtract(mitte()).horizontalDistance() > ARENA)
        {
            final BlockPos p = Drachenhort.platzFuer(level, altar, drache.getType(), Drachenstufe.ERSTGEBOREN, 5, 14);
            if (p != null)
            {
                drache.halte();
                drache.versetze(level, p);
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- Zahl der Gegner

    /** Je weiterem Mitkaempfer mehr Leben und Schaden. Wer geht, macht ihn nicht wieder schwaecher. */
    public void setzeGruppe(final int n)
    {
        gruppe = Math.max(1, n);
        final double je = Config.ERST_GRUPPE_LEBEN.get();
        final float anteil = drache.getHealth() / drache.getMaxHealth();
        zuschlag(Attributes.MAX_HEALTH, je * (Math.min(gruppe, 5) - 1) + je * 2 / 3 * Math.max(0, gruppe - 5));
        zuschlag(Attributes.ATTACK_DAMAGE, Math.min(1, Config.ERST_GRUPPE_SCHADEN.get() * (gruppe - 1)));
        drache.setHealth(drache.getMaxHealth() * anteil);
    }

    private void zuschlag(final Holder<Attribute> attribut, final double wert)
    {
        drache.getAttribute(attribut).addOrReplacePermanentModifier(new AttributeModifier(Fremde.id("erst_gruppe"), wert, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    // ---------------------------------------------------------------- Phase 4: Geschwister

    /** Ein erwachsener Drache eines anderen Elements kommt. Er gehoert zum Gefolge, hinterlaesst nichts und verschwindet mit ihm. */
    public EchterDrache rufeGeschwister(final ServerLevel level, final LivingEntity ziel)
    {
        final List<Drachenelement> frei = new ArrayList<>(List.of(Drachenelement.values()));
        frei.remove(drache.element());
        frei.removeAll(geschwister);
        final Drachenelement element = frei.get(drache.getRandom().nextInt(frei.size()));
        final BlockPos p = Drachenhort.platzFuer(level, drache.blockPosition(), Drachenhort.typ(element), Drachenstufe.ERWACHSEN, 6, 16);
        if (p == null || !(Spawner.spawne(level, Drachenhort.typ(element), p, MobSpawnType.EVENT) instanceof EchterDrache d))
        {
            return null;
        }
        geschwister.add(element);
        d.setzeStufe(Drachenstufe.ERWACHSEN);
        drache.nimm(d);
        d.setTarget(ziel);
        level.sendParticles(element.teilchen(), d.getX(), d.getY() + 1.5, d.getZ(), 80, 1.5, 1.2, 1.5, 0.1);
        level.playSound(null, p, d.stimme("ambient"), SoundSource.HOSTILE, 5f, 1.1f);
        melde(level, Component.translatable("drache.fremde.erst.geschwister", d.getDisplayName()));
        return d;
    }

    // ---------------------------------------------------------------- Phase 5: der letzte Atem

    public void atemBeginnt(final ServerLevel level)
    {
        drache.halte();
        atem = 1;
        level.playSound(null, drache.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 6f, 0.5f);
        gegner(level).forEach(p -> Deckung.ansage(p, "drache.fremde.erst.atem", ATEM_LADEN));
    }

    private void laden(final ServerLevel level)
    {
        drache.getNavigation().stop();
        drache.setDeltaMovement(drache.getDeltaMovement().multiply(0.2, 1, 0.2));
        gegner(level).forEach(p -> Deckung.zeige(drache, p, ATEM_WEITE, ATEM_LADEN - atem));
        if (atem % 20 == 1)
        {
            final int rest = (ATEM_LADEN - atem + 1) / 20;
            level.playSound(null, drache.blockPosition(), drache.stimme("ambient"), SoundSource.HOSTILE, 5f, 0.4f + 0.1f * (6 - rest));
        }
        if (atem % 60 == 1)
        {
            drache.triggerAnim("ausloeser", "rufen");
        }
        if (atem % 2 == 0)
        {
            // Ein Ring, der sich um ihn zusammenzieht: So sieht man, wie viel Zeit bleibt
            final double r = 3 + 11.0 * (ATEM_LADEN - atem) / ATEM_LADEN;
            for (int i = 0; i < 24; i++)
            {
                final double w = Math.PI * 2 * i / 24 + atem * 0.03;
                level.sendParticles(i % 2 == 0 ? ParticleTypes.END_ROD : drache.element().teilchen(), drache.getX() + Math.cos(w) * r, drache.getY() + 0.4,
                        drache.getZ() + Math.sin(w) * r, 1, 0.05, 0.05, 0.05, 0.01);
            }
        }
        if (++atem > ATEM_LADEN)
        {
            atem = 0;
            atemPause = ATEM_PAUSE;
            entlade(level);
        }
    }

    /** Wen er sehen kann, der stirbt. Zahme Tiere und andere Wesen verlieren die Haelfte ihres Lebens. @return Anzahl der Getroffenen */
    public int entlade(final ServerLevel level)
    {
        level.playSound(null, drache.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 8f, 0.5f);
        level.playSound(null, drache.blockPosition(), drache.stimme("ambient"), SoundSource.HOSTILE, 8f, 0.5f);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, drache.getX(), drache.getY() + 3, drache.getZ(), 6, 5, 1, 5, 0);
        level.sendParticles(drache.element().teilchen(), drache.getX(), drache.getY() + 2, drache.getZ(), 300, 12, 2, 12, 0.2);
        int n = 0;
        for (final LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, drache.getBoundingBox().inflate(ATEM_WEITE), drache::schadet))
        {
            if (drache.distanceTo(e) <= ATEM_WEITE && drache.hasLineOfSight(e))
            {
                e.invulnerableTime = 0;
                if (e.hurt(level.damageSources().source(EchterDrache.SCHREI, drache), e.getMaxHealth() * (e instanceof Player ? 20 : 0.5f)))
                {
                    n++;
                }
            }
        }
        return n;
    }

    // ---------------------------------------------------------------- Ende

    /** Niemand kaempft mehr: Er verschwindet, und ein Drittel der Zutaten bleibt am Altar. */
    public void scheitern(final ServerLevel level)
    {
        melde(level, Component.translatable("drache.fremde.erst.fort", drache.getDisplayName()));
        if (altar != null && level.getBlockEntity(altar) instanceof DrachenaltarBlockEntity be)
        {
            be.gescheitert();
        }
        UrDaten.get(level).loese(drache.element(), drache.getUUID());
        drache.weiterziehen();
    }

    /** Er ist gefallen. Alle, die dabei waren, stehen als Bezwinger in ihrem Bestiarium. */
    public void gefallen(final ServerLevel level)
    {
        if (altar != null && level.getBlockEntity(altar) instanceof DrachenaltarBlockEntity be)
        {
            be.gesiegt();
        }
        UrDaten.get(level).loese(drache.element(), drache.getUUID());
        final List<ServerPlayer> dabei = level.players().stream().filter(p -> !p.isSpectator()
                && p.position().subtract(mitte()).horizontalDistance() <= GEGNER_WEITE).toList();
        if (dabei.isEmpty())
        {
            return;
        }
        for (final ServerPlayer p : dabei)
        {
            if (Bestiarium.wissen(p).merkeErstgeborenen(drache.element()) && Bestiarium.wissen(p).alleErstgeborenen())
            {
                p.sendSystemMessage(Component.translatable("drache.fremde.erst.alle").withStyle(ChatFormatting.GOLD));
            }
        }
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("drache.fremde.erst.bezwungen",
                ComponentUtils.formatList(dabei, Player::getDisplayName), drache.getDisplayName()).withStyle(ChatFormatting.GOLD), false);
    }

    private void melde(final ServerLevel level, final Component text)
    {
        level.getEntitiesOfClass(ServerPlayer.class, AABB.ofSize(mitte(), 2 * MELDUNG, 2 * MELDUNG, 2 * MELDUNG))
                .forEach(p -> p.sendSystemMessage(text.copy().withStyle(ChatFormatting.GOLD)));
    }

    // ---------------------------------------------------------------- Speichern

    public void speichern(final CompoundTag tag)
    {
        if (altar != null)
        {
            tag.putLong("Altar", altar.asLong());
        }
        tag.putIntArray("Geschwister", geschwister.stream().map(Enum::ordinal).toList());
        tag.putInt("AtemPause", atemPause);
        tag.putInt("Gruppe", gruppe);
    }

    public void laden(final CompoundTag tag)
    {
        altar = tag.contains("Altar") ? BlockPos.of(tag.getLong("Altar")) : null;
        geschwister.clear();
        for (final int i : tag.getIntArray("Geschwister"))
        {
            geschwister.add(Drachenelement.values()[i]);
        }
        atemPause = tag.getInt("AtemPause");
        gruppe = Math.max(1, tag.getInt("Gruppe"));
    }
}
