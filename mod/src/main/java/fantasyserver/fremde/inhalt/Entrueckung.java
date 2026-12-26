package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.entity.Jenseitiges;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.EffectCure;

import java.util.List;
import java.util.Set;

/**
 * Entrueckung, der Effekt der Jenseitigen (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 3). Kein Schaden: Er macht
 * unsicher, schwaecht aber nie bis zum Tod. Die Stufe ist der Verstaerker plus 1.
 * <ul>
 *     <li>I Fluestern: falsche Geraeusche, die nur der Spieler hoert.</li>
 *     <li>II Verzerrung: alle 30 Sekunden kurz Uebelkeit, Nebel mit Farbstich (Client).</li>
 *     <li>III Leere: dauerhaft Schwaeche I, alle 60 Sekunden 5 Sekunden Dunkelheit.</li>
 *     <li>Abbau: eine Stufe je Minute im Licht (Tageslicht oder Blocklicht ab {@link #LICHT}), sofort an bewohnten Orten,
 *     ausser wer sie selbst verschuldet hat ({@link #selbstVerschuldet}). Milch hilft nicht.</li>
 *     <li>Schutz: Der Fahle Schleier begrenzt auf Stufe II, der Chorstein nimmt eine Stufe, mit dem Traumfaenger haelt sie
 *     halb so lange und baut sich doppelt so schnell ab.</li>
 * </ul>
 */
public class Entrueckung extends MobEffect
{
    public static final int ABBAU_TICKS = 1200;
    /** So lange haelt die Naehe eines Jenseitigen nach. */
    public static final int AURA_TICKS = 200;
    public static final int LICHT = 12;
    public static final int UEBELKEIT_ALLE = 30;
    public static final int DUNKEL_ALLE = 60;
    /** Groesste Reichweite eines Jenseitigen, fuer die Suche. */
    public static final double REICHWEITE_MAX = 48;
    private static final String ABBAU = "fremde_entrueckung_abbau";
    private static final String SELBST = "fremde_entrueckung_selbst";
    private static final List<Holder<SoundEvent>> FLUESTERN = List.of(
            holder(SoundEvents.GRAVEL_STEP), holder(SoundEvents.STONE_STEP), holder(SoundEvents.WOODEN_DOOR_OPEN),
            holder(SoundEvents.WOODEN_DOOR_CLOSE), holder(SoundEvents.VILLAGER_AMBIENT), SoundEvents.AMBIENT_CAVE,
            holder(SoundEvents.CHEST_OPEN), holder(SoundEvents.CHEST_CLOSE), holder(SoundEvents.BARREL_OPEN),
            holder(SoundEvents.WOODEN_TRAPDOOR_OPEN), holder(SoundEvents.GRASS_STEP), holder(SoundEvents.WOOD_STEP),
            holder(SoundEvents.SAND_STEP), holder(SoundEvents.GENERIC_SPLASH), holder(SoundEvents.BUCKET_FILL),
            holder(SoundEvents.STONE_BREAK), holder(SoundEvents.ITEM_PICKUP), holder(SoundEvents.FURNACE_FIRE_CRACKLE),
            holder(SoundEvents.BELL_BLOCK));

    public Entrueckung()
    {
        super(MobEffectCategory.HARMFUL, 0xc9b037);
    }

    private static Holder<SoundEvent> holder(final SoundEvent s)
    {
        return BuiltInRegistries.SOUND_EVENT.wrapAsHolder(s);
    }

    /** Milch und Totem helfen nicht. */
    @Override
    public void fillEffectCures(final Set<EffectCure> heilungen, final MobEffectInstance instanz)
    {
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(final int dauer, final int verstaerker)
    {
        return dauer % 20 == 0;
    }

    @Override
    public boolean applyEffectTick(final LivingEntity wer, final int verstaerker)
    {
        if (wer instanceof ServerPlayer p)
        {
            wirke(p, verstaerker + 1, p.tickCount / 20);
        }
        return true;
    }

    /** Eine Sekunde Entrueckung der Stufe {@code stufe}; {@code sekunde} zaehlt fuer die Abstaende. */
    public static void wirke(final ServerPlayer p, final int stufe, final int sekunde)
    {
        final RandomSource zufall = p.getRandom();
        if (zufall.nextInt(8) == 0)
        {
            fluestern(p, zufall);
        }
        if (stufe >= 2 && sekunde % UEBELKEIT_ALLE == 0)
        {
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, true, false, false));
        }
        if (stufe >= 3)
        {
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, true, false, false));
            if (sekunde % DUNKEL_ALLE == 0)
            {
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, true, false, false));
            }
        }
    }

    /** Ein falsches Geraeusch hinter dem Spieler, das nur er hoert. */
    public static void fluestern(final ServerPlayer p, final RandomSource zufall)
    {
        final Vec3 blick = p.getLookAngle().multiply(1, 0, 1).normalize();
        final double weit = 3 + zufall.nextDouble() * 6;
        final Vec3 ort = p.position().subtract(blick.scale(weit)).add(zufall.nextGaussian() * 2, 0.5, zufall.nextGaussian() * 2);
        final Holder<SoundEvent> klang = FLUESTERN.get(zufall.nextInt(FLUESTERN.size()));
        p.connection.send(new ClientboundSoundPacket(klang, SoundSource.AMBIENT, ort.x, ort.y, ort.z, 0.6f, 0.7f + zufall.nextFloat() * 0.2f,
                zufall.nextLong()));
    }

    // ---------------------------------------------------------------- Stufen

    /** Aktuelle Stufe, 0 = keine Entrueckung. */
    public static int stufe(final LivingEntity p)
    {
        final MobEffectInstance e = p.getEffect(FremdeEffekte.ENTRUECKUNG);
        return e == null ? 0 : e.getAmplifier() + 1;
    }

    /** Hoechste Stufe, die dieser Spieler bekommen kann (Schutz). */
    public static int grenze(final LivingEntity p)
    {
        if (p instanceof net.minecraft.world.entity.player.Player s && Fuerstenschatz.traegt(s, FremdeItems.BLASSE_MASKE.get()))
        {
            return 0;
        }
        return p.getItemBySlot(EquipmentSlot.HEAD).is(Ausruestung.FAHLER_SCHLEIER.get()) ? 2 : 3;
    }

    /** Traumfaenger in der Nebenhand oder im Talisman-Slot. */
    public static boolean traumfaenger(final net.minecraft.world.entity.player.Player p)
    {
        return Fuerstenschatz.traegt(p, Ausruestung.TRAUMFAENGER.get());
    }

    public static boolean betroffen(final ServerPlayer p)
    {
        return !p.isCreative() && !p.isSpectator() && !bewohnt(p);
    }

    public static boolean bewohnt(final ServerPlayer p)
    {
        return Ruhe.bewohnt(Zivilisation.grad(p.serverLevel(), p.blockPosition()));
    }

    /**
     * Hebt die Entrueckung auf mindestens {@code stufe} (begrenzt durch den Schutz) und haelt sie mindestens {@code ticks} lang.
     *
     * @return die Stufe danach
     */
    public static int steigere(final ServerPlayer p, final int stufe, final int ticks)
    {
        return steigere(p, stufe, ticks, false);
    }

    /**
     * @param selbst Folge einer bewussten Tat (zweiter Akt, Kampf gegen den Koenig): wirkt auch an bewohnten Orten und klingt dort normal ab
     */
    public static int steigere(final ServerPlayer p, final int stufe, final int ticks, final boolean selbst)
    {
        final int ziel = Math.min(stufe, grenze(p));
        if (ziel <= 0 || p.isCreative() || p.isSpectator() || !selbst && bewohnt(p))
        {
            return stufe(p);
        }
        final MobEffectInstance alt = p.getEffect(FremdeEffekte.ENTRUECKUNG);
        if (selbst || alt == null)
        {
            p.getPersistentData().putBoolean(SELBST, selbst);
        }
        final int jetzt = alt == null ? 0 : alt.getAmplifier() + 1;
        final int neu = Math.max(Math.min(jetzt, grenze(p)), ziel);
        final int dauer = Math.max(traumfaenger(p) ? ticks / 2 : ticks, alt == null ? 0 : alt.getDuration());
        if (neu != jetzt || alt == null || alt.getDuration() < dauer)
        {
            setze(p, neu, dauer);
        }
        return neu;
    }

    /** Senkt die Entrueckung um {@code stufen}. @return die Stufe danach */
    public static int senke(final LivingEntity p, final int stufen)
    {
        final MobEffectInstance alt = p.getEffect(FremdeEffekte.ENTRUECKUNG);
        if (alt == null)
        {
            return 0;
        }
        final int neu = Math.max(0, alt.getAmplifier() + 1 - stufen);
        setze(p, neu, alt.getDuration());
        return neu;
    }

    private static void setze(final LivingEntity p, final int stufe, final int dauer)
    {
        p.removeEffect(FremdeEffekte.ENTRUECKUNG);
        if (stufe > 0)
        {
            p.addEffect(new MobEffectInstance(FremdeEffekte.ENTRUECKUNG, dauer, stufe - 1, false, true, true));
        }
        else
        {
            p.getPersistentData().remove(ABBAU);
            p.getPersistentData().remove(SELBST);
        }
    }

    // ---------------------------------------------------------------- Takt

    /** Einmal je Sekunde: Abbau und Naehe der Jenseitigen fuer alle Spieler. */
    public static void onServerTick(final MinecraftServer server)
    {
        if (server.getTickCount() % 20 != 0)
        {
            return;
        }
        for (final ServerPlayer p : server.getPlayerList().getPlayers())
        {
            if (fantasyserver.fremde.koenig.Koenig.zeichen(p))
            {
                // Der Preis des Gelben Zeichens
                steigere(p, 1, AURA_TICKS);
            }
            if (stufe(p) > 0)
            {
                abbau(p, 20);
            }
            aura(p);
            final MobEffectInstance e = p.getEffect(FremdeEffekte.ENTRUECKUNG);
            if (e != null && stufe(p) > grenze(p))
            {
                // Schutz angelegt: hoechstens bis zur Grenze
                setze(p, grenze(p), e.getDuration());
            }
        }
    }

    /**
     * Abbau nach {@code ticks}: sofort an bewohnten Orten (nicht bei {@link #selbstVerschuldet}), im Licht eine Stufe je {@link #ABBAU_TICKS}.
     *
     * @return die Stufe danach
     */
    public static int abbau(final ServerPlayer p, final int ticks)
    {
        if (stufe(p) == 0)
        {
            return 0;
        }
        if (!selbstVerschuldet(p) && bewohnt(p))
        {
            return senke(p, 3);
        }
        if (!hell(p))
        {
            return stufe(p);
        }
        final int zeit = p.getPersistentData().getInt(ABBAU) + (traumfaenger(p) ? ticks * 2 : ticks);
        if (zeit < ABBAU_TICKS)
        {
            p.getPersistentData().putInt(ABBAU, zeit);
            return stufe(p);
        }
        p.getPersistentData().putInt(ABBAU, 0);
        return senke(p, 1);
    }

    /** Stammt die Entrueckung aus einer eigenen Tat? Dann hilft es nicht, nach Hause zu laufen. */
    public static boolean selbstVerschuldet(final ServerPlayer p)
    {
        return p.getPersistentData().getBoolean(SELBST);
    }

    /** Tageslicht oder Blocklicht ab {@link #LICHT} am Kopf. */
    public static boolean hell(final ServerPlayer p)
    {
        return p.level().getMaxLocalRawBrightness(p.blockPosition().above()) >= LICHT;
    }

    /**
     * Naehe der Jenseitigen: die hoechste Stufe aller Jenseitigen, in deren Reichweite der Spieler steht.
     *
     * @return die bewirkte Stufe (0 = keine)
     */
    public static int aura(final ServerPlayer p)
    {
        if (!betroffen(p))
        {
            return 0;
        }
        final ServerLevel level = p.serverLevel();
        int stufe = 0;
        for (final Mob m : level.getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(REICHWEITE_MAX),
                // Das Lied des Tiefenchors verschont den Traeger des Gelben Zeichens
                m -> m instanceof Jenseitiges && m.isAlive()
                        && !(m instanceof fantasyserver.fremde.entity.Tiefenchor && fantasyserver.fremde.koenig.Koenig.verschont(m, p))))
        {
            final Jenseitiges j = (Jenseitiges) m;
            final double r = j.entrueckungReichweite();
            if (j.entrueckung() > stufe && m.distanceToSqr(p) <= r * r)
            {
                stufe = j.entrueckung();
            }
        }
        if (stufe > 0)
        {
            steigere(p, stufe, AURA_TICKS);
        }
        return stufe;
    }
}
