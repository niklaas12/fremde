package fantasyserver.fremde.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Gliederwurm;
import fantasyserver.fremde.entity.Stueckwerk;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

/**
 * Renderer der Aberrationen mit Zustand (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 4).
 */
public final class AberrationRenderer
{
    private AberrationRenderer()
    {
    }

    /** Stueckwerk: die Form faerbt den ganzen Koerper ein, waehrend der Ankuendigung flackert er hell. */
    public static final class StueckwerkRenderer extends GeoEntityRenderer<Stueckwerk>
    {
        public StueckwerkRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<>(Fremde.id("stueckwerk"), true));
            shadowRadius = 0.5f;
        }

        @Override
        public Color getRenderColor(final Stueckwerk wesen, final float teil, final int licht)
        {
            if (wesen.wechseltGerade() && wesen.tickCount % 4 < 2)
            {
                return Color.WHITE;
            }
            return Color.ofOpaque(switch (wesen.form())
            {
                case FROST -> 0xC8E4FF;
                case GLUT -> 0xFFC090;
                case DORN -> 0xC8E8A8;
                case KRAEHE -> 0x9A9AAE;
            });
        }
    }

    /** Gliederwurm: abgeloeste Glieder werden vom Schwanz her ausgeblendet. */
    public static final class GliederwurmRenderer extends GeoEntityRenderer<Gliederwurm>
    {
        public GliederwurmRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<>(Fremde.id("gliederwurm"), true));
            shadowRadius = 0.5f;
        }

        @Override
        public void preRender(final PoseStack pose, final Gliederwurm wesen, final BakedGeoModel modell, final MultiBufferSource puffer,
                              final VertexConsumer vc, final boolean erneut, final float teil, final int licht, final int overlay, final int farbe)
        {
            final int weg = wesen.verloren();
            for (int i = 1; i <= 6; i++)
            {
                final boolean versteckt = i > 6 - weg;
                modell.getBone("glied" + i).ifPresent(b -> b.setHidden(versteckt));
            }
            super.preRender(pose, wesen, modell, puffer, vc, erneut, teil, licht, overlay, farbe);
        }
    }
}
