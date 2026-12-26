package fantasyserver.fremde.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fantasyserver.fremde.kryptid.LichtnischeBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/** Zeigt den Inhalt einer Lichtnische flach in der Mulde. */
public class LichtnischeRenderer implements BlockEntityRenderer<LichtnischeBlockEntity>
{
    private final ItemRenderer items;

    public LichtnischeRenderer(final BlockEntityRendererProvider.Context ctx)
    {
        items = ctx.getItemRenderer();
    }

    @Override
    public void render(final LichtnischeBlockEntity be, final float teil, final PoseStack pose, final MultiBufferSource puffer, final int licht,
                       final int overlay)
    {
        final ItemStack inhalt = be.inhalt();
        if (inhalt.isEmpty())
        {
            return;
        }
        final Direction vorne = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-vorne.toYRot()));
        pose.translate(0, -0.12, 0.12);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.scale(0.35f, 0.35f, 0.35f);
        items.renderStatic(inhalt, ItemDisplayContext.FIXED, licht, overlay, pose, puffer, be.getLevel(), 0);
        pose.popPose();
    }
}
