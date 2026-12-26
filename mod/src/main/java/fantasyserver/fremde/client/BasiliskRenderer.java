package fantasyserver.fremde.client;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Basilisk;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Basilisk: versteinert bekommt er eine graue Haut und haelt den Kopf still. */
public class BasiliskRenderer extends GeoEntityRenderer<Basilisk>
{
    public BasiliskRenderer(final EntityRendererProvider.Context ctx)
    {
        super(ctx, new DefaultedEntityGeoModel<>(Fremde.id("basilisk"), true)
        {
            @Override
            public ResourceLocation getTextureResource(final Basilisk b)
            {
                return Fremde.id("textures/entity/" + (b.stein() ? "basilisk_stein" : "basilisk") + ".png");
            }

            @Override
            public void setCustomAnimations(final Basilisk b, final long id, final software.bernie.geckolib.animation.AnimationState<Basilisk> zustand)
            {
                if (!b.stein())
                {
                    super.setCustomAnimations(b, id, zustand);
                }
            }
        });
        shadowRadius = 0.4f;
    }
}
