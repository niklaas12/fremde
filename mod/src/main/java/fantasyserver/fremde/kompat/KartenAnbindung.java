package fantasyserver.fremde.kompat;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdWesen;
import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.IClientPlugin;
import journeymap.api.v2.common.JourneyMapPlugin;
import journeymap.api.v2.common.event.ClientEventRegistry;

/**
 * JourneyMap zeigt keine getarnten Wesen auf dem Radar (docs/fremde/11-kompatibilitaet.md, Abschnitt 5). JourneyMap findet und laedt
 * die Klasse selbst.
 */
@JourneyMapPlugin(apiVersion = IClientAPI.API_VERSION)
public class KartenAnbindung implements IClientPlugin
{
    @Override
    public void initialize(final IClientAPI api)
    {
        ClientEventRegistry.ENTITY_RADAR_UPDATE_EVENT.subscribe(Fremde.MOD_ID, event -> {
            if (event.getWrappedEntity().getEntityRef().get() instanceof FremdWesen wesen && wesen.getarnt())
            {
                event.getWrappedEntity().setDisable(true);
            }
        });
    }

    @Override
    public String getModId()
    {
        return Fremde.MOD_ID;
    }
}
