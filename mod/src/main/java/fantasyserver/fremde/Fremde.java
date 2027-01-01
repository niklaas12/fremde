package fantasyserver.fremde;

import com.mojang.logging.LogUtils;
import fantasyserver.fremde.befehl.FremdeBefehl;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.welt.Jahreszeit;
import fantasyserver.fremde.welt.Kataklysmus;
import fantasyserver.fremde.welt.Spielzeit;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.wesen.Zurueckdraengen;
import fantasyserver.fremde.zivil.ZivilRegister;
import fantasyserver.fremde.zivil.Zivilisation;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.bus.api.EventPriority;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

/**
 * Wesen der Fremde.
 * <ul>
 *     <li>Ringe: Distanzzonen um den Weltspawn (Ring 0 bis 4).</li>
 *     <li>Spieltage: gezaehlt werden nur Ticks, in denen Spieler online sind. Tag 0 ist die Installation.</li>
 *     <li>Wanderung: Jedes Wesen (Datapack) rueckt nach seiner Wanderzeit Ring fuer Ring Richtung Spawn.</li>
 *     <li>Vorstoss: Jahreszeit (Ecliptic Seasons) und Biom verschieben die Front je Ort.</li>
 *     <li>Unruhe: steigt pro Region durch Taten (Wesen toeten, Abbauen in der Wildnis) und klingt danach wieder ab.</li>
 *     <li>Zivilisation: Bloecke und MineColonies-Kolonien bremsen die Front, an bewohnten Orten steigt die Unruhe nie.</li>
 *     <li>Spawner: eigener Spawner mit Caps, Rudeln und Unruhe-Stufen. Wesen mit GeckoLib-Modellen.</li>
 *     <li>Zurueckdraengen: Kills im vordersten Ring schieben die Front nach aussen. Die Chronik haelt Vorruecken und Rueckzug fest.</li>
 *     <li>Bestiarium: Notizbuch mit allen gefundenen Wesen, Wissen pro Spieler in drei Stufen.</li>
 *     <li>Seltene Arten: Varianten (beim Spawn gewuerfelt), verborgene Arten (feste Orte) und Legenden (mit Abklingzeit).</li>
 *     <li>Flugbann: Wer ausserhalb des Heimatlands fliegt, ruft Himmelsjaeger, deren Treffer den Flug beenden.</li>
 *     <li>Ausruestung: Ruestungen, Werkzeuge, Talismane und Traenke aus den Materialien der Wesen.</li>
 *     <li>Fremdfuersten: vier Minibosse, einer je Jahreszeit, in erwachten Regionen des aeussersten Rings.</li>
 *     <li>Anbindungen: Getraenke, Tees, Waffen, Listen der Wesen fuer andere Mods im Pack (Paket kompat).</li>
 * </ul>
 * Konzept: docs/fremde/01-grundlagen.md und 02-wesen.md im Modpack-Ordner.
 */
@Mod(Fremde.MOD_ID)
public class Fremde
{
    public static final String MOD_ID = "fremde";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Fremde(final IEventBus modBus, final ModContainer container)
    {
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        FremdeEntities.register(modBus);
        fantasyserver.fremde.ausruestung.Ausruestung.register(modBus);
        fantasyserver.fremde.drache.Erstgeborene.register(modBus);
        fantasyserver.fremde.drache.Odem.register(modBus);
        fantasyserver.fremde.inhalt.FremdeItems.register(modBus);
        fantasyserver.fremde.inhalt.FremdeTab.register(modBus);
        fantasyserver.fremde.inhalt.FremdeSounds.register(modBus);
        fantasyserver.fremde.drache.Drachenbefehl.register(modBus);
        Bestiarium.register(modBus);
        fantasyserver.fremde.entity.Lebensweise.register(modBus);
        fantasyserver.fremde.inhalt.FremdeEffekte.register(modBus);
        fantasyserver.fremde.koenig.Koenig.register(modBus);
        fantasyserver.fremde.koenig.StueckLeser.register(modBus);
        fantasyserver.fremde.kryptid.Kryptiden.register(modBus);
        fantasyserver.fremde.fuerst.Suendenbruch.register(modBus);
        fantasyserver.fremde.fuerst.UnfertigeStadt.register(modBus);
        // Getraenke und Tees gibt es nur mit den passenden Mods (docs/fremde/11-kompatibilitaet.md)
        if (net.neoforged.fml.ModList.get().isLoaded("brewery"))
        {
            fantasyserver.fremde.kompat.Brauerei.register(modBus);
        }
        if (net.neoforged.fml.ModList.get().isLoaded("herbalbrews"))
        {
            fantasyserver.fremde.kompat.Teekueche.register(modBus);
        }

        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            Spielzeit.onServerTick(event.getServer());
            Kataklysmus.onServerTick(event.getServer());
            Unruhe.onServerTick(event.getServer());
            Spawner.onServerTick(event.getServer());
            fantasyserver.fremde.spawn.Belebung.onServerTick(event.getServer());
            fantasyserver.fremde.selten.Selten.onServerTick(event.getServer());
            fantasyserver.fremde.fuerst.Fuersten.onServerTick(event.getServer());
            fantasyserver.fremde.drache.Drachenhort.onServerTick(event.getServer());
            fantasyserver.fremde.drache.EigeneDrachen.onServerTick(event.getServer());
            Bestiarium.onServerTick(event.getServer());
            fantasyserver.fremde.flug.Flugbann.onServerTick(event.getServer());
            fantasyserver.fremde.spawn.Wolkenmeer.onServerTick(event.getServer());
            fantasyserver.fremde.inhalt.Entrueckung.onServerTick(event.getServer());
            fantasyserver.fremde.koenig.Vorhang.onServerTick(event.getServer());
            fantasyserver.fremde.fuerst.Bossregeln.onServerTick(event.getServer());
            fantasyserver.fremde.entity.Russwolke.onServerTick(event.getServer());
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, fantasyserver.fremde.spawn.Staerke::onJoin);
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.entity.Russwolke::onZiel);
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.inhalt.Busslast::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.entity.Glutrochen::onSchaden);
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.entity.Namenloser::onInteract);
        fantasyserver.fremde.fluch.Erloesung.register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, fantasyserver.fremde.entity.Saeulengaenger::onBlockAbbau);
        fantasyserver.fremde.drache.Drachenhort.register(NeoForge.EVENT_BUS);
        fantasyserver.fremde.drache.Drachenblut.register(NeoForge.EVENT_BUS);
        fantasyserver.fremde.drache.Drachengabe.register(NeoForge.EVENT_BUS);
        fantasyserver.fremde.drache.Elementkreis.register(NeoForge.EVENT_BUS);
        fantasyserver.fremde.drache.Urkampf.register(NeoForge.EVENT_BUS);
        fantasyserver.fremde.fuerst.Lasten.register(NeoForge.EVENT_BUS);
        // Nach Koenig und Urkampf: Deren Grenze je Treffer gilt zuerst, dann der Vorrat
        fantasyserver.fremde.fuerst.Bossregeln.register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event) -> fantasyserver.fremde.fuerst.Bossregeln.vergessen());
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.kompat.Zauberschutz::onJoin);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, fantasyserver.fremde.kompat.Riesentoeter::onSchaden);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Bestiarium::onFinalizeSpawn);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Bestiarium::onDeath);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, fantasyserver.fremde.flug.Horste::onDeath);
        NeoForge.EVENT_BUS.addListener(Bestiarium::onInteract);
        NeoForge.EVENT_BUS.addListener(Bestiarium::onPickup);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            Bestiarium.abgemeldet(event.getEntity().getUUID());
            fantasyserver.fremde.flug.Flugbann.abgemeldet(event.getEntity().getUUID());
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (BlockEvent.BreakEvent event) -> {
            if (!event.isCanceled())
            {
                final net.minecraft.world.level.Level level = (net.minecraft.world.level.Level) event.getLevel();
                // Ruhe fuer Bauende: Abbauen zaehlt nur ausserhalb bewohnter Orte, Bauen zaehlt nie
                if (level instanceof net.minecraft.server.level.ServerLevel server
                        && !fantasyserver.fremde.spawn.Ruhe.bewohnt(Zivilisation.grad(server, event.getPos())))
                {
                    Unruhe.abgebaut(event.getPlayer(), event.getPos());
                }
                Zivilisation.geaendert(level, event.getPos());
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (BlockEvent.EntityPlaceEvent event) -> {
            if (event.isCanceled())
            {
                return;
            }
            if (event.getLevel() instanceof net.minecraft.world.level.Level level)
            {
                Zivilisation.geaendert(level, event.getPos());
            }
        });
        NeoForge.EVENT_BUS.addListener((ExplosionEvent.Detonate event) ->
                event.getAffectedBlocks().forEach(pos -> Zivilisation.geaendert(event.getLevel(), pos)));
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.spawn.Belebung::onLaden);
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.spawn.Belebung::onVerschwinden);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event) -> fantasyserver.fremde.spawn.Belebung.zuruecksetzen());
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Unload event) -> {
            if (event.getLevel() instanceof net.minecraft.world.level.Level level)
            {
                Zivilisation.entladen(level, event.getChunk().getPos());
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) -> {
            if (event.getEntity() instanceof net.minecraft.world.entity.Mob m && m instanceof fantasyserver.fremde.entity.FremdWesen
                    && !m.level().isClientSide() && m.tickCount % fantasyserver.fremde.entity.Ziele.TAKT == 0)
            {
                fantasyserver.fremde.entity.Ziele.pruefen(m);
                fantasyserver.fremde.entity.Beziehungen.schlichten(m);
                fantasyserver.fremde.entity.Aufruhr.takt(m);
            }
        });
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.entity.Ziele::onZiel);
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.entity.Beziehungen::onJoin);
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.entity.Lebensweise::onJoin);
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.entity.Lebensweise::onZiel);
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.entity.Ziele::onJoin);
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.entity.Beziehungen::onDrops);
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.entity.Leerenqualle::onSturz);
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.entity.Vergessener::onGeraeusch);
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.entity.Aufruhr::onJoin);
        NeoForge.EVENT_BUS.addListener(fantasyserver.fremde.entity.Aufruhr::onTreffer);
        fantasyserver.fremde.drache.Schulter.register(NeoForge.EVENT_BUS);
        fantasyserver.fremde.drache.Lager.register(NeoForge.EVENT_BUS);
        fantasyserver.fremde.drache.Griff.register(NeoForge.EVENT_BUS);
        fantasyserver.fremde.flug.Landung.register(NeoForge.EVENT_BUS);
        fantasyserver.fremde.welt.Ringwechsel.register(modBus, NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Zurueckdraengen::onDeath);
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> {
            event.addListener(new WesenRegister());
            event.addListener(new ZivilRegister());
            event.addListener(new fantasyserver.fremde.selten.SeltenRegister());
            event.addListener(new fantasyserver.fremde.familie.FamilienRegister());
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> FremdeBefehl.register(event.getDispatcher()));
        // Ein neues Portal zaehlt im Nether als bewohnt. Portale, die bei der Ankunft entstehen, melden sich nicht: dann zaehlt der Ort neu
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (BlockEvent.PortalSpawnEvent event) -> {
            if (!event.isCanceled() && event.getLevel() instanceof net.minecraft.world.level.Level level)
            {
                Zivilisation.umgebungGeaendert(level, event.getPos());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) ->
                Zivilisation.umgebungGeaendert(event.getEntity().level(), event.getEntity().blockPosition()));
        // Wesen des Nethers und des Endes bleiben dort
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent event) -> {
            final fantasyserver.fremde.wesen.WesenDefinition def = event.getEntity() instanceof fantasyserver.fremde.entity.FremdWesen w && w.wild()
                    ? Zurueckdraengen.definition(event.getEntity().getType()) : null;
            if (def != null && def.welt() != fantasyserver.fremde.welt.Welt.OBERWELT)
            {
                event.setCanceled(true);
            }
        });
        // Fuersten, Jenseitige und Abkoemmlinge leben nur in der Oberwelt: kein Portal, kein Riss (Liste c:teleporting_not_supported)
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent event) -> {
            final net.minecraft.world.entity.EntityType<?> typ = event.getEntity().getType();
            if (typ.is(net.neoforged.neoforge.common.Tags.EntityTypes.TELEPORTING_NOT_SUPPORTED)
                    && net.minecraft.world.entity.EntityType.getKey(typ).getNamespace().equals(MOD_ID))
            {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            Jahreszeit.erzwinge(null);
            Kataklysmus.zuruecksetzen();
            Unruhe.onServerStopped();
            Zivilisation.allesNeuZaehlen();
            Bestiarium.zuruecksetzen();
            fantasyserver.fremde.selten.Selten.zuruecksetzen();
            fantasyserver.fremde.fuerst.Fuersten.zuruecksetzen();
            fantasyserver.fremde.flug.Flugbann.zuruecksetzen();
            fantasyserver.fremde.flug.Landung.zuruecksetzen();
            fantasyserver.fremde.spawn.Wolkenmeer.zuruecksetzen();
            fantasyserver.fremde.entity.Russwolke.zuruecksetzen();
        });
    }

    public static ResourceLocation id(final String path)
    {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
