package fantasyserver.fremde.bestiarium;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.Varianten;
import fantasyserver.fremde.familie.FamilienDefinition;
import fantasyserver.fremde.familie.FamilienRegister;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.welt.Chronik;
import fantasyserver.fremde.welt.ChronikEintrag;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.wesen.Zurueckdraengen;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Bestiarium (docs/fremde/03-bestiarium.md, Abschnitt 1).
 * <ul>
 *     <li>Gefunden: ein Wesen hoechstens {@code bestiarium.fundAbstand} Bloecke entfernt, in Sichtlinie, mindestens
 *     {@code bestiarium.fundDauerTicks} lang. Jedes einzelne Wesen zaehlt pro Spieler nur einmal.</li>
 *     <li>Stufen: gesichtet (gefunden), beobachtet (5 Funde oder Interaktion), erforscht (erlegt, gezaehmt oder einen
 *     seiner Gegenstaende aufgehoben).</li>
 *     <li>Wesen aus Spawn-Ei, Befehl oder Spender zaehlen fuer nichts.</li>
 *     <li>Seltene, verborgene und legendaere Arten haben eigene Eintraege ({@link Art}).</li>
 *     <li>Beim ersten Fund bekommt der Spieler das Buch einmalig geschenkt.</li>
 * </ul>
 */
public final class Bestiarium
{
    public static final int CHRONIK_SEITEN = 40;

    private static final String KUENSTLICH = "fremde.kuenstlich";
    private static final Set<MobSpawnType> KUENSTLICHE_SPAWNS = EnumSet.of(MobSpawnType.SPAWN_EGG, MobSpawnType.COMMAND,
            MobSpawnType.DISPENSER, MobSpawnType.BUCKET);
    private static final int GEMERKT_MAX = 512;

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Fremde.MOD_ID);
    public static final Supplier<AttachmentType<BestiariumWissen>> WISSEN = ATTACHMENTS.register("bestiarium",
            () -> AttachmentType.builder(BestiariumWissen::new).serialize(BestiariumWissen.CODEC).copyOnDeath().build());

    /** Gegenstaende, deren Aufheben ein Wesen erforscht (Wert: ID des Eintrags). */
    private static final Map<Supplier<? extends Item>, String> GEGENSTAENDE = Map.ofEntries(
            Map.entry(FremdeItems.NAHTGARN, "stueckwerk"),
            Map.entry(FremdeItems.GLIEDERKNOCHEN, "gliederwurm"),
            Map.entry(FremdeItems.TAUSCHHAUT, "tauschling"),
            Map.entry(FremdeItems.BRUTDRUESE, "brutsack"),
            Map.entry(FremdeItems.SCHWEREKERN, "lotverderber"),
            Map.entry(FremdeItems.ZEHRFASER, "zehrling"),
            Map.entry(FremdeItems.GELBES_TUCH, "fahler_gast"),
            Map.entry(FremdeItems.CHORSTEIN, "tiefenchor"),
            Map.entry(FremdeItems.TRAUMKERN, "traumschlaefer"),
            Map.entry(FremdeItems.STUECK, "koenig_in_gelb"),
            Map.entry(FremdeItems.EINLADUNG, "koenig_in_gelb"),
            Map.entry(FremdeItems.MANTELFETZEN, "koenig_in_gelb"),
            Map.entry(FremdeItems.SCHRATHAAR, "waldschrat"),
            Map.entry(FremdeItems.HOLZSPAENE, "holzweibel"),
            Map.entry(FremdeItems.KLAGTRAENEN, "klagling"),
            Map.entry(FremdeItems.TATZELWURMSCHUPPE, "tatzelwurm"),
            Map.entry(FremdeItems.RUEBEZAHLS_LAUB, "ruebezahl"),
            Map.entry(FremdeItems.GRUBENLAMPE_ITEM, "bergmoench"),
            Map.entry(FremdeItems.GRUBENSEIDE, "grubenweberin"),
            Map.entry(FremdeItems.GLOCKENSEIDE, "glockenweberin"),
            Map.entry(FremdeItems.OLMHAUT, "menschenfischlein"),
            Map.entry(FremdeItems.UNKENKRONE, "unkenkoenig"),
            Map.entry(FremdeItems.RASSELBOCKGEWEIH, "rasselbock"),
            Map.entry(FremdeItems.FEENSTAUB, "fee"),
            Map.entry(FremdeItems.FEE_IM_GLAS, "fee"),
            Map.entry(FremdeItems.HUEHNERGOTT, "mahr"),
            Map.entry(FremdeItems.SEGELHAUT, "flugdrache"),
            Map.entry(FremdeItems.SALAMANDERHAUT, "glutsalamander"),
            Map.entry(FremdeItems.LINDWURMSCHUPPE, "lindwurm"),
            Map.entry(FremdeItems.WURMZAHN, "lindwurm"),
            Map.entry(FremdeItems.SCHWINGENLEDER, "schwingdrache"),
            Map.entry(FremdeItems.DRACHENSTACHEL, "schwingdrache"),
            Map.entry(FremdeItems.DRACHENHERZ, "feuerdrache"),
            Map.entry(FremdeItems.DRACHENSCHUPPE, "feuerdrache"),
            Map.entry(FremdeItems.DRACHENBLUT, "feuerdrache"),
            Map.entry(FremdeItems.DRACHENEI_ITEM, "jungdrache"),
            Map.entry(FremdeItems.ERDDRACHENEI_ITEM, "jungdrache"),
            Map.entry(FremdeItems.WASSERDRACHENEI_ITEM, "jungdrache"),
            Map.entry(FremdeItems.LUFTDRACHENEI_ITEM, "jungdrache"),
            Map.entry(FremdeItems.LICHTDRACHENEI_ITEM, "jungdrache"),
            Map.entry(FremdeItems.SCHATTENDRACHENEI_ITEM, "jungdrache"),
            Map.entry(FremdeItems.BASILISKENAUGE, "basilisk"),
            Map.entry(FremdeItems.ERDSCHUPPE, "erddrache"),
            Map.entry(FremdeItems.WASSERSCHUPPE, "wasserdrache"),
            Map.entry(FremdeItems.LUFTSCHUPPE, "luftdrache"),
            Map.entry(FremdeItems.LICHTSCHUPPE, "lichtdrache"),
            Map.entry(FremdeItems.SCHATTENSCHUPPE, "schattendrache"),
            Map.entry(FremdeItems.WYRMKRALLE, "wyrm"),
            Map.entry(FremdeItems.WYRMEI_ITEM, "wyrm"),
            // neu.py: Fundstuecke
            Map.entry(FremdeItems.MOOSFELL, "moosbock"),
            Map.entry(FremdeItems.DORNENFASER, "dornling"),
            Map.entry(FremdeItems.DISTELFELL, "distelhase"),
            Map.entry(FremdeItems.KRAEHENFEDER, "aschkraehen"),
            Map.entry(FremdeItems.SPORENBEUTEL, "pilzling"),
            Map.entry(FremdeItems.SILBERMOOS, "silberbock"),
            Map.entry(FremdeItems.DORNENBLUETE, "bluetendornling"),
            Map.entry(FremdeItems.GLIMMSPOREN_ITEM, "glimmpilzling"),
            Map.entry(FremdeItems.STROHWAECHTERKOPF_ITEM, "strohwaechter"),
            Map.entry(FremdeItems.NEBELDRUESE, "nebelkroete"),
            Map.entry(FremdeItems.FLUSSKIESEL, "flusskiesler"),
            Map.entry(FremdeItems.MONDSPLITTER, "mondhirsch"),
            Map.entry(FremdeItems.NORDLICHTFELL, "nordlichtwolf"),
            Map.entry(FremdeItems.GOLDHORNSPAENE, "goldhorn"),
            Map.entry(FremdeItems.PERLMUTT_ITEM, "perlmuttschlinge"),
            Map.entry(FremdeItems.WEISSFALKENEI_ITEM, "weissfalke"),
            Map.entry(FremdeItems.MORCHELSPOREN, "moosmorchel"),
            Map.entry(FremdeItems.TIEFENPERLE, "neumondqualle"),
            Map.entry(FremdeItems.QUALLENKRONE, "neumondqualle"),
            Map.entry(FremdeItems.GELEE_ROYALE, "koeniginhummel"),
            Map.entry(FremdeItems.STERNSTAUB, "sternfalter"),
            Map.entry(FremdeItems.REIFSTAUB, "frostmotte"),
            Map.entry(FremdeItems.REIFLATERNE_ITEM, "frostmotte"),
            Map.entry(FremdeItems.HAINBLUETE_ITEM, "haintraeger"),
            Map.entry(FremdeItems.URALTPANZER, "haintraeger"),
            Map.entry(FremdeItems.GLUTSTAUB, "glutfalter"),
            Map.entry(FremdeItems.GLUTGLAS_ITEM, "glutfalter"),
            Map.entry(FremdeItems.PANZERPLATTE, "sandlaeufer"),
            Map.entry(FremdeItems.STEINSCHUPPE, "steinschild"),
            Map.entry(FremdeItems.FOSSILSPLITTER_ITEM, "grabwuehler"),
            Map.entry(FremdeItems.STAUBLAEUFER_EI, "staublaeufer"),
            Map.entry(FremdeItems.BOVISTPULVER, "bovistling"),
            Map.entry(FremdeItems.SCHLINGERSCHUPPE, "uferschlinger"),
            Map.entry(FremdeItems.WINDFEDER, "windreisser"),
            Map.entry(FremdeItems.BAERENFELL, "aschbaer"),
            Map.entry(FremdeItems.RIESENKNOCHEN, "riese"),
            Map.entry(FremdeItems.RIESENKNOCHENBLOCK_ITEM, "riese"),
            Map.entry(FremdeItems.FIRNPELZ, "firnbaer"),
            Map.entry(FremdeItems.WANDLERHAUT, "wandler"),
            Map.entry(FremdeItems.FROSTSEIDE, "eisweber"),
            Map.entry(FremdeItems.SCHATTENESSENZ, "schattenlaeufer"),
            Map.entry(FremdeItems.KRISTALLSPLITTER, "kristallhaeuter"),
            Map.entry(FremdeItems.STURMSCHWINGENFEDER, "sturmschwinge"),
            Map.entry(FremdeItems.PRACHTFEDER, "prachtlaeufer"),
            Map.entry(FremdeItems.PRISMENKRISTALL_ITEM, "prismenhaeuter"),
            Map.entry(FremdeItems.STERNENSCHUPPE, "sternenrochen"),
            Map.entry(FremdeItems.STERNENHAUT, "sternenrochen"),
            Map.entry(FremdeItems.BERNSTEINSPLITTER, "bernsteinkaefer"),
            Map.entry(FremdeItems.GLUTFELL, "glutschakal"),
            Map.entry(FremdeItems.GLUTSCHLEIM, "glutmade"),
            Map.entry(FremdeItems.FLUESTERSTAUB, "fluesterer"),
            Map.entry(FremdeItems.FROSTESSENZ, "schneegeist"),
            Map.entry(FremdeItems.FLIMMERSTAUB, "flimmergeist"),
            Map.entry(FremdeItems.DORNENKRONE, "dornenkoenigin"),
            Map.entry(FremdeItems.GLUTKERN, "glutwurm"),
            Map.entry(FremdeItems.KRAEHENAUGE, "kraehenfuerst"),
            Map.entry(FremdeItems.LEITWOLFZAHN, "leitwolf"),
            Map.entry(FremdeItems.WEIDENHERZ, "weidenmutter"),
            Map.entry(FremdeItems.LEUCHTDRUESE, "tiefenschleicher"),
            Map.entry(FremdeItems.GEZEITENPERLE, "gezeitenschlinge"),
            Map.entry(FremdeItems.GLIMMHAUT, "glimmaal"),
            Map.entry(FremdeItems.FALKENEI_ITEM, "sturmfalke"),
            Map.entry(FremdeItems.WOLKENHAUT, "wolkenrochen"),
            Map.entry(FremdeItems.HIMMELSAMBRA, "wolkenwal"),
            Map.entry(FremdeItems.WOLKENFLAUM, "schaefchenwolke"),
            Map.entry(FremdeItems.MOORHERZ, "moorgaenger"),
            Map.entry(FremdeItems.LICHTGELEE_ITEM, "lichtqualle"),
            Map.entry(FremdeItems.LICHTQUALLEN_EIMER, "lichtqualle"),
            Map.entry(FremdeItems.MONDGEWEIH, "mondhirsch"),
            Map.entry(FremdeItems.GEWEIH, "sporenhirsch"),
            Map.entry(FremdeItems.HARZ, "rindenhueter"),
            Map.entry(FremdeItems.HORNSPAENE, "reifgams"),
            Map.entry(FremdeItems.EULENFEDER, "nebeleule"),
            Map.entry(FremdeItems.FREMDHONIG, "wabenhummel"));

    /** Spieler → Wesen in der Naehe → Tick, seit dem es ununterbrochen in Sicht ist. */
    private static final Map<UUID, Map<UUID, Long>> KANDIDATEN = new HashMap<>();
    /** Spieler → Wesen, die schon als Fund gezaehlt wurden. */
    private static final Map<UUID, LinkedHashSet<UUID>> GEZAEHLT = new HashMap<>();

    private Bestiarium()
    {
    }

    public static void register(final IEventBus modBus)
    {
        ATTACHMENTS.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(BestiariumDaten.TYP, BestiariumDaten.CODEC, (daten, ctx) -> ctx.enqueueWork(() -> {
                    if (FMLEnvironment.dist.isClient())
                    {
                        fantasyserver.fremde.client.BestiariumOeffner.oeffne(daten);
                    }
                })));
    }

    public static BestiariumWissen wissen(final ServerPlayer spieler)
    {
        return spieler.getData(WISSEN);
    }

    // ---------------------------------------------------------------- Kuenstliche Wesen

    public static void onFinalizeSpawn(final FinalizeSpawnEvent event)
    {
        if (event.getEntity() instanceof FremdWesen && KUENSTLICHE_SPAWNS.contains(event.getSpawnType()))
        {
            event.getEntity().getPersistentData().putBoolean(KUENSTLICH, true);
        }
    }

    public static boolean kuenstlich(final Entity wesen)
    {
        return wesen.getPersistentData().getBoolean(KUENSTLICH);
    }

    // ---------------------------------------------------------------- Finden

    public static void onServerTick(final MinecraftServer server)
    {
        if (server.getTickCount() % 10 != 0)
        {
            return;
        }
        for (final ServerPlayer spieler : server.getPlayerList().getPlayers())
        {
            pruefe(spieler, server.getTickCount());
            kennerblick(spieler, server.getTickCount());
        }
    }

    // ---------------------------------------------------------------- Kennerblick

    /** Reichweite des Kennerblicks in Bloecken (docs/fremde/05-systematik.md, Abschnitt 4). */
    public static final double KENNERBLICK_WEITE = 24.0;
    /** Solange der Blick auf demselben Wesen bleibt, wird die Anzeige nach so vielen Ticks erneuert. */
    private static final int KENNERBLICK_ERNEUERN = 50;
    private static final Map<UUID, Blick> BLICK = new HashMap<>();

    private record Blick(UUID ziel, long tick)
    {
    }

    /**
     * Kennerblick: Schaut der Spieler ein Wesen an, dessen Familie er vollstaendig kennt, steht ueber der Schnellleiste,
     * welche Art es ist. Getarnte Wesen bleiben verborgen, die Farbe des Irrlichts auch (sie ist keine eigene Art).
     *
     * @param jetzt aktueller Tick
     */
    public static void kennerblick(final ServerPlayer spieler, final long jetzt)
    {
        final Entity ziel = spieler.isSpectator() ? null : angeschaut(spieler, KENNERBLICK_WEITE);
        final Art art = ziel == null ? null : erkannt(spieler, ziel);
        if (art == null)
        {
            BLICK.remove(spieler.getUUID());
            return;
        }
        final Blick alt = BLICK.get(spieler.getUUID());
        if (alt != null && alt.ziel().equals(ziel.getUUID()) && jetzt - alt.tick() < KENNERBLICK_ERNEUERN)
        {
            return;
        }
        BLICK.put(spieler.getUUID(), new Blick(ziel.getUUID(), jetzt));
        final FamilienDefinition f = FamilienRegister.get(art.familie());
        spieler.displayClientMessage(Component.empty().append(art.anzeigename().copy().withStyle(ChatFormatting.WHITE))
                .append(Component.literal(" · ").append(Component.translatable(f.nameSchluessel())).withStyle(ChatFormatting.GRAY)), true);
    }

    /**
     * Art des Wesens, wenn der Spieler seine Familie vollstaendig kennt und es nicht getarnt ist, sonst {@code null}.
     */
    public static Art erkannt(final ServerPlayer spieler, final Entity ziel)
    {
        if (!ziel.isAlive() || ziel.isInvisible() || ziel instanceof FremdWesen fw && fw.getarnt())
        {
            return null;
        }
        final Art art = Art.von(ziel);
        return art != null && familieVollstaendig(spieler, art.familie()) ? art : null;
    }

    /**
     * Das Wesen, auf das der Spieler schaut (das naechste im Blick, nicht hinter Bloecken), oder {@code null}.
     */
    public static Entity angeschaut(final ServerPlayer spieler, final double weite)
    {
        final Vec3 auge = spieler.getEyePosition();
        final Vec3 blick = spieler.getViewVector(1f).scale(weite);
        final Vec3 ende = auge.add(blick);
        final AABB raum = spieler.getBoundingBox().expandTowards(blick).inflate(1.0);
        final EntityHitResult treffer = ProjectileUtil.getEntityHitResult(spieler, auge, ende, raum,
                e -> !e.isSpectator() && e.isPickable() && e != spieler.getVehicle(), weite * weite);
        if (treffer == null)
        {
            return null;
        }
        final BlockHitResult block = spieler.level().clip(new ClipContext(auge, ende, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, spieler));
        if (block.getType() != HitResult.Type.MISS && block.getLocation().distanceToSqr(auge) < treffer.getLocation().distanceToSqr(auge))
        {
            return null;
        }
        return treffer.getEntity();
    }

    /**
     * Sucht Wesen in der Naehe des Spielers und traegt sie nach der Mindestdauer ein.
     *
     * @param jetzt aktueller Tick
     */
    public static void pruefe(final ServerPlayer spieler, final long jetzt)
    {
        if (spieler.isSpectator())
        {
            return;
        }
        final double abstand = Config.BESTIARIUM_ABSTAND.get();
        final Map<UUID, Long> kandidaten = KANDIDATEN.computeIfAbsent(spieler.getUUID(), k -> new HashMap<>());
        final Set<UUID> gezaehlt = GEZAEHLT.computeIfAbsent(spieler.getUUID(), k -> new LinkedHashSet<>());
        final Set<UUID> gesehen = new java.util.HashSet<>();
        final List<Mob> nahe = spieler.level().getEntitiesOfClass(Mob.class, new AABB(spieler.blockPosition()).inflate(abstand),
                m -> m instanceof FremdWesen fw && !fw.getarnt() && m.isAlive() && !kuenstlich(m) && m.distanceToSqr(spieler) <= abstand * abstand);
        for (final Mob wesen : nahe)
        {
            if (gezaehlt.contains(wesen.getUUID()) || !spieler.hasLineOfSight(wesen))
            {
                continue;
            }
            gesehen.add(wesen.getUUID());
            final long seit = kandidaten.computeIfAbsent(wesen.getUUID(), k -> jetzt);
            if (jetzt - seit >= Config.BESTIARIUM_DAUER.get())
            {
                final Art art = Art.von(wesen);
                if (art != null)
                {
                    merke(gezaehlt, wesen.getUUID());
                    gefunden(spieler, art);
                    farbschlag(spieler, wesen);
                }
            }
        }
        kandidaten.keySet().retainAll(gesehen);
    }

    /** Farbschlag (Albino, Kohlgams ...): Vermerk bei der Grundform und einmalige Meldung, zaehlt fuer keine Familie. */
    private static void farbschlag(final ServerPlayer spieler, final Entity wesen)
    {
        final ResourceLocation id = Varianten.farbschlag(wesen);
        if (id != null && wissen(spieler).merkeFarbschlag(id))
        {
            spieler.sendSystemMessage(Component.translatable("bestiarium.fremde.farbschlag_neu",
                    Component.translatable(Varianten.nameSchluessel(id)), wesen.getType().getDescription()).withStyle(ChatFormatting.GOLD));
        }
    }

    private static void merke(final Set<UUID> gezaehlt, final UUID id)
    {
        gezaehlt.add(id);
        if (gezaehlt.size() > GEMERKT_MAX)
        {
            final Iterator<UUID> it = gezaehlt.iterator();
            it.next();
            it.remove();
        }
    }

    /**
     * Ein Wesen dieser Art wurde gefunden: Fund zaehlen, Stufe anheben, beim ersten Fund das Buch schenken.
     */
    public static void gefunden(final ServerPlayer spieler, final WesenDefinition def)
    {
        gefunden(spieler, Art.von(def));
    }

    public static void gefunden(final ServerPlayer spieler, final Art def)
    {
        final BestiariumWissen w = wissen(spieler);
        final BestiariumWissen.Eintrag alt = w.eintrag(def.id());
        final int funde = alt.funde() + 1;
        int stufe = Math.max(alt.stufe(), BestiariumWissen.GESICHTET);
        if (funde >= Config.BESTIARIUM_BEOBACHTET_AB.get())
        {
            stufe = Math.max(stufe, BestiariumWissen.BEOBACHTET);
        }
        w.setze(def.id(), new BestiariumWissen.Eintrag(funde, stufe));
        melden(spieler, def, alt.stufe(), stufe);
        if (alt.stufe() == BestiariumWissen.UNBEKANNT && familieVollstaendig(spieler, def.familie()))
        {
            final FamilienDefinition f = FamilienRegister.get(def.familie());
            spieler.sendSystemMessage(Component.translatable("bestiarium.fremde.familie_vollstaendig",
                    Component.translatable(f.nameSchluessel())).withStyle(ChatFormatting.GOLD));
            spieler.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6f, 1.2f);
            if (klasseVollstaendig(spieler, f.klasse()))
            {
                spieler.sendSystemMessage(Component.translatable("bestiarium.fremde.klasse_vollstaendig",
                        Component.translatable("klasse.fremde." + f.klasse())).withStyle(ChatFormatting.GOLD));
            }
            if (alleVollstaendig(spieler))
            {
                spieler.sendSystemMessage(Component.translatable("bestiarium.fremde.alle_vollstaendig").withStyle(ChatFormatting.GOLD));
                spieler.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 0.8f);
            }
        }
        if (!w.buchErhalten())
        {
            w.setzeBuchErhalten(true);
            final ItemStack buch = new ItemStack(FremdeItems.BESTIARIUM.get());
            if (!spieler.getInventory().add(buch))
            {
                spieler.drop(buch, false);
            }
            spieler.sendSystemMessage(Component.translatable("bestiarium.fremde.geschenkt").withStyle(ChatFormatting.GOLD));
        }
    }

    /**
     * Hebt die Wissensstufe auf mindestens {@code stufe}. Zaehlt als Fund, falls das Wesen noch unbekannt war.
     */
    public static void hebe(final ServerPlayer spieler, final WesenDefinition def, final int stufe)
    {
        hebe(spieler, Art.von(def), stufe);
    }

    public static void hebe(final ServerPlayer spieler, final Art def, final int stufe)
    {
        final BestiariumWissen w = wissen(spieler);
        final BestiariumWissen.Eintrag alt = w.eintrag(def.id());
        if (alt.stufe() >= stufe)
        {
            return;
        }
        if (alt.stufe() == BestiariumWissen.UNBEKANNT)
        {
            gefunden(spieler, def);
        }
        final BestiariumWissen.Eintrag jetzt = w.eintrag(def.id());
        if (jetzt.stufe() < stufe)
        {
            w.setze(def.id(), new BestiariumWissen.Eintrag(jetzt.funde(), stufe));
            melden(spieler, def, jetzt.stufe(), stufe);
        }
    }

    private static void melden(final ServerPlayer spieler, final Art def, final int alt, final int neu)
    {
        if (neu <= alt)
        {
            return;
        }
        final Component name = def.anzeigename();
        final Component text = alt == BestiariumWissen.UNBEKANNT
                ? Component.translatable("bestiarium.fremde.neu", name)
                : Component.translatable("bestiarium.fremde.ergaenzt." + neu, name);
        spieler.displayClientMessage(text.copy().withStyle(ChatFormatting.YELLOW), true);
        spieler.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, alt == BestiariumWissen.UNBEKANNT ? 0.9f : 1.2f);
    }

    // ---------------------------------------------------------------- Beobachten und Erforschen

    private static Art echteDefinition(final Entity wesen)
    {
        return wesen instanceof FremdWesen && !kuenstlich(wesen) ? Art.von(wesen) : null;
    }

    /** Scheren, Fuettern und jede andere Interaktion: beobachtet. */
    public static void onInteract(final PlayerInteractEvent.EntityInteract event)
    {
        if (event.getEntity() instanceof ServerPlayer spieler)
        {
            final Art def = echteDefinition(event.getTarget());
            if (def != null)
            {
                hebe(spieler, def, BestiariumWissen.BEOBACHTET);
                farbschlag(spieler, event.getTarget());
            }
        }
    }

    /** Erlegt (auch ein Irrlicht durch Beruehren ausgeloescht): erforscht. */
    public static void getoetet(final Entity wesen, final Entity verursacher)
    {
        if (verursacher instanceof ServerPlayer spieler)
        {
            final Art def = echteDefinition(wesen);
            if (def != null)
            {
                hebe(spieler, def, BestiariumWissen.ERFORSCHT);
                farbschlag(spieler, wesen);
            }
        }
    }

    public static void onDeath(final LivingDeathEvent event)
    {
        if (!event.isCanceled())
        {
            getoetet(event.getEntity(), event.getSource().getEntity());
        }
    }

    /** Gezaehmt: erforscht. */
    public static void gezaehmt(final Entity wesen, final Entity spieler)
    {
        getoetet(wesen, spieler);
    }

    /** Einen Gegenstand des Wesens aufgehoben: erforscht, aber nur, wenn das Wesen schon gesichtet wurde. */
    public static void onPickup(final ItemEntityPickupEvent.Post event)
    {
        if (event.getPlayer() instanceof ServerPlayer spieler)
        {
            aufgehoben(spieler, event.getOriginalStack().getItem());
        }
    }

    public static void aufgehoben(final ServerPlayer spieler, final Item item)
    {
        for (final Map.Entry<Supplier<? extends Item>, String> e : GEGENSTAENDE.entrySet())
        {
            if (e.getKey().get() == item)
            {
                final Art def = Art.get(Fremde.id(e.getValue()));
                if (def != null && wissen(spieler).stufe(def.id()) >= BestiariumWissen.GESICHTET)
                {
                    hebe(spieler, def, BestiariumWissen.ERFORSCHT);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Buch

    /**
     * Alle Arten der Familie (ohne seltene Formen) mindestens gesichtet (docs/fremde/05-systematik.md, Abschnitt 4).
     */
    public static boolean familieVollstaendig(final ServerPlayer spieler, final ResourceLocation familie)
    {
        final BestiariumWissen w = wissen(spieler);
        final List<Art> arten = Art.derFamilie(familie);
        return !arten.isEmpty() && arten.stream().allMatch(a -> w.stufe(a.id()) > BestiariumWissen.UNBEKANNT);
    }

    /** Alle Arten aller Familien der Klasse mindestens gesichtet: Lesezeichen im Buch. */
    public static boolean klasseVollstaendig(final ServerPlayer spieler, final String klasse)
    {
        final BestiariumWissen w = wissen(spieler);
        final List<Art> arten = Art.alle().stream().filter(a -> FamilienRegister.get(a.familie()).klasse().equals(klasse)).toList();
        return !arten.isEmpty() && arten.stream().allMatch(a -> w.stufe(a.id()) > BestiariumWissen.UNBEKANNT);
    }

    /** Alle Arten mindestens gesichtet: Goldschnitt. */
    public static boolean alleVollstaendig(final ServerPlayer spieler)
    {
        final BestiariumWissen w = wissen(spieler);
        final List<Art> arten = Art.alle();
        return !arten.isEmpty() && arten.stream().allMatch(a -> w.stufe(a.id()) > BestiariumWissen.UNBEKANNT);
    }

    /**
     * Inhalt des Buchs fuer diesen Spieler: alle Eintraege nach Familie, Ring und Name sortiert, dazu die Chronik.
     * Arten vollstaendiger Familien bekommen ihre Faehrte.
     */
    public static BestiariumDaten daten(final ServerPlayer spieler)
    {
        final BestiariumWissen w = wissen(spieler);
        final List<BestiariumDaten.Seite> seiten = new ArrayList<>();
        final List<BestiariumDaten.Familie> familien = new ArrayList<>();
        final Map<ResourceLocation, Boolean> vollstaendig = new HashMap<>();
        for (final Art a : Art.alle())
        {
            final FamilienDefinition f = FamilienRegister.get(a.familie());
            if (familien.isEmpty() || !familien.get(familien.size() - 1).id().equals(f.id()))
            {
                familien.add(new BestiariumDaten.Familie(f.id(), f.klasse(), f.fachname()));
            }
            final BestiariumWissen.Eintrag e = w.eintrag(a.id());
            final Faehrte faehrte = vollstaendig.computeIfAbsent(f.id(), k -> familieVollstaendig(spieler, k))
                    ? Faehrte.von(spieler.getServer(), a) : Faehrte.KEINE;
            final WesenDefinition def = WesenRegister.get(a.id());
            final List<String> farben = def == null ? List.of() : def.daten().varianten().stream().filter(WesenDefinition.Variante::farbschlag)
                    .map(v -> a.id().withPath(v.id())).filter(w::kenntFarbschlag).map(Varianten::nameSchluessel).toList();
            seiten.add(new BestiariumDaten.Seite(a.id(), a.name(), f.id(), a.ring(), a.seltenheit(), e.stufe(), e.funde(), faehrte, farben));
        }
        final FremdeDaten fd = FremdeDaten.get(spieler.getServer());
        final List<ChronikEintrag> liste = fd.chronik();
        final List<Component> chronik = new ArrayList<>();
        for (int i = liste.size() - 1; i >= Math.max(0, liste.size() - CHRONIK_SEITEN); i--)
        {
            chronik.add(Chronik.text(liste.get(i)));
        }
        return new BestiariumDaten(spieler.getGameProfile().getName(), fd.spieltag(), familien, seiten, chronik, List.copyOf(w.erstgeborene()));
    }

    public static void oeffnen(final ServerPlayer spieler)
    {
        PacketDistributor.sendToPlayer(spieler, daten(spieler));
    }

    // ---------------------------------------------------------------- Verwaltung

    public static void abgemeldet(final UUID spieler)
    {
        KANDIDATEN.remove(spieler);
        GEZAEHLT.remove(spieler);
        BLICK.remove(spieler);
    }

    public static void zuruecksetzen()
    {
        KANDIDATEN.clear();
        GEZAEHLT.clear();
        BLICK.clear();
    }

    public static ResourceLocation zeichnung(final ResourceLocation wesen)
    {
        return ResourceLocation.fromNamespaceAndPath(wesen.getNamespace(), "textures/gui/bestiarium/" + wesen.getPath() + ".png");
    }
}
