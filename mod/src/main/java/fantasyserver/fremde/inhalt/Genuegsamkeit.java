package fantasyserver.fremde.inhalt;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;

/**
 * Genuegsamkeit (Trank aus Zehrfaser, docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 6.2): Hunger waechst nur zu
 * {@link #ANTEIL} so schnell. Jeden Tick wird der Zuwachs der Erschoepfung seit dem letzten Tick entsprechend gekuerzt.
 */
public class Genuegsamkeit extends MobEffect
{
    public static final float ANTEIL = 0.5f;
    private static final String MARKE = "fremde_genuegsam";

    public Genuegsamkeit()
    {
        super(MobEffectCategory.BENEFICIAL, 0xb0aca4);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(final int dauer, final int stufe)
    {
        return true;
    }

    @Override
    public boolean applyEffectTick(final LivingEntity wer, final int stufe)
    {
        if (wer instanceof Player p && !p.level().isClientSide())
        {
            daempfe(p);
        }
        return true;
    }

    public static void daempfe(final Player p)
    {
        final FoodData essen = p.getFoodData();
        final CompoundTag t = p.getPersistentData();
        float jetzt = essen.getExhaustionLevel();
        if (t.contains(MARKE))
        {
            final float vorher = t.getFloat(MARKE);
            if (jetzt > vorher)
            {
                jetzt = vorher + (jetzt - vorher) * ANTEIL;
                essen.setExhaustion(jetzt);
            }
        }
        t.putFloat(MARKE, jetzt);
    }
}
