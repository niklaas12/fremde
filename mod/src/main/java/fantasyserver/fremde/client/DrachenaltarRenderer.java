package fantasyserver.fremde.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fantasyserver.fremde.drache.DrachenaltarBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Die Drachenherzen schweben im Dreieck ueber dem Altar. Waehrend des Kampfs sind sie nicht zu sehen. */
public class DrachenaltarRenderer implements BlockEntityRenderer<DrachenaltarBlockEntity>
{
    private final ItemRenderer items;

    public DrachenaltarRenderer(final BlockEntityRendererProvider.Context ctx)
    {
        items = ctx.getItemRenderer();
    }

    @Override
    public void render(final DrachenaltarBlockEntity be, final float teil, final PoseStack pose, final MultiBufferSource puffer, final int licht, final int overlay)
    {
        if (be.aktiv() || be.getLevel() == null)
        {
            return;
        }
        final float zeit = be.getLevel().getGameTime() % 7200 + teil;
        final List<ItemStack> herzen = be.herzen();
        for (int i = 0; i < herzen.size(); i++)
        {
            if (herzen.get(i).isEmpty())
            {
                continue;
            }
            final double w = Math.PI * 2 * i / herzen.size() + zeit * 0.02;
            pose.pushPose();
            pose.translate(0.5 + Math.cos(w) * 0.32, 1.25 + Math.sin(zeit * 0.06 + i * 2) * 0.05, 0.5 + Math.sin(w) * 0.32);
            pose.mulPose(Axis.YP.rotationDegrees(zeit * 2 + i * 120));
            pose.scale(0.45f, 0.45f, 0.45f);
            items.renderStatic(herzen.get(i), ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, overlay, pose, puffer, be.getLevel(), i);
            pose.popPose();
        }
    }
}
