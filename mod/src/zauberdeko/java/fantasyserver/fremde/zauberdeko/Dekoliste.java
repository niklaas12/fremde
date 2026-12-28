package fantasyserver.fremde.zauberdeko;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import static fantasyserver.fremde.zauberdeko.Deko.bausatz;
import static fantasyserver.fremde.zauberdeko.Deko.block;
import static fantasyserver.fremde.zauberdeko.Deko.form;
import static fantasyserver.fremde.zauberdeko.DekoBlock.Halt;
import static fantasyserver.fremde.zauberdeko.DekoBlock.licht;

/** Deko aus dem, was die Fremden zuruecklassen: Schuppen, Geweihe, Bernstein, Mondsplitter, Wolken. */
final class Dekoliste {
    private Dekoliste() {}

    static void laden() {}

    private static Properties klein(MapColor c, SoundType s) {
        return Properties.of().mapColor(c).strength(0.8f).sound(s).noOcclusion().pushReaction(PushReaction.DESTROY);
    }

    private static Properties laterne(int hell) {
        return Properties.of().mapColor(MapColor.METAL).forceSolidOn().strength(2f).sound(SoundType.LANTERN).lightLevel(s -> hell).noOcclusion().pushReaction(PushReaction.DESTROY);
    }

    static {
        MapColor[] farben = {MapColor.COLOR_RED, MapColor.WATER, MapColor.QUARTZ, MapColor.COLOR_BROWN, MapColor.GOLD, MapColor.COLOR_PURPLE};
        String[] namen = {"feuerschuppen", "wasserschuppen", "luftschuppen", "erdschuppen", "lichtschuppen", "schattenschuppen"};
        for (int i = 0; i < namen.length; i++) {
            MapColor c = farben[i];
            bausatz(namen[i], () -> Properties.of().mapColor(c).requiresCorrectToolForDrops().strength(3f, 9f).sound(SoundType.NETHERITE_BLOCK), false);
        }
        bausatz("perlmuttziegel", () -> Properties.of().mapColor(MapColor.QUARTZ).requiresCorrectToolForDrops().strength(1.5f, 6f).sound(SoundType.CALCITE), true);
        block("mondlaterne", () -> new LanternBlock(laterne(14)));
        block("glimmpilzlaterne", () -> new LanternBlock(laterne(11)));
        block("bernsteinlampe", () -> new DekoBlock(klein(MapColor.COLOR_ORANGE, SoundType.AMETHYST).lightLevel(licht(14)), Halt.FREI, form(3, 0, 3, 13, 14, 13)).lampe());
        block("geweihleuchter", () -> new DekoBlock(klein(MapColor.WOOD, SoundType.WOOD).lightLevel(licht(15)), Halt.DECKE, form(1, 2, 1, 15, 9, 15, 7, 9, 7, 9, 16, 9)).lampe()
                .leben((s, l, p, r) -> {
                    for (int[] k : new int[][]{{2, 8}, {14, 8}, {8, 2}, {8, 14}})
                        if (r.nextInt(3) == 0) l.addParticle(ParticleTypes.SMALL_FLAME, p.getX() + k[0] / 16.0, p.getY() + 0.76, p.getZ() + k[1] / 16.0, 0, 0, 0);
                }));
        block("baerenteppich", () -> new DekoBlock(klein(MapColor.COLOR_BROWN, SoundType.WOOL), Halt.BODEN, form(0, 0, 0, 16, 1, 16)));
        block("knochenspiel", () -> new DekoBlock(klein(MapColor.SAND, SoundType.BONE_BLOCK), Halt.DECKE, form(3, 2, 3, 13, 16, 13)).durchgang().klang(() -> SoundEvents.NOTE_BLOCK_XYLOPHONE.value())
                .leben((s, l, p, r) -> {
                    if (r.nextInt(l.isRaining() ? 18 : 90) == 0) l.playLocalSound(p, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), net.minecraft.sounds.SoundSource.BLOCKS, 0.3f, 0.7f + r.nextInt(5) * 0.15f, false);
                }));
        block("wolkenkissen", () -> new Wolkenkissen(klein(MapColor.SNOW, SoundType.WOOL)));
        block("drachenschild", () -> new DekoBlock(klein(MapColor.COLOR_RED, SoundType.METAL), Halt.WAND, form(1, 1, 13, 15, 15, 16)));
    }

    /** Weich wie eine Wolke: Wer darauf faellt, nimmt keinen Schaden und federt ein wenig. */
    static final class Wolkenkissen extends DekoBlock {
        Wolkenkissen(Properties p) {
            super(p, Halt.FREI, form(1, 0, 1, 15, 7, 15));
        }

        @Override
        public void fallOn(Level l, BlockState s, BlockPos p, Entity e, float h) {
            e.causeFallDamage(h, 0f, l.damageSources().fall());
        }

        @Override
        public void updateEntityAfterFallOn(BlockGetter l, Entity e) {
            if (e.isSuppressingBounce() || e.getDeltaMovement().y > -0.35) super.updateEntityAfterFallOn(l, e);
            else e.setDeltaMovement(e.getDeltaMovement().multiply(1, -0.55, 1));
        }
    }
}
