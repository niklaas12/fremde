package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Riesenlaeufer (Das Unbekannte, passiv, Herde, Laufvoegel). Ein grosser, laufstarker Vogel, der grosse Verwandte des
 * Staublaeufers.
 * <ul>
 *     <li>Wild sehr scheu: Er flieht vor Spielern, die nicht schleichen und keine Melone in der Hand haben.</li>
 *     <li>Zaehmen mit Melonenscheiben (1 zu {@link #ZAEHM_CHANCE}), dann mit Sattel das schnellste Reittier des Mods
 *     (Tempo {@link #TEMPO}, ein Pferd hat hoechstens 0,3375). Keine Zucht, keine Truhe.</li>
 *     <li>Drops: Federn und rohes Huhn.</li>
 *     <li>Seltene Art Prachtlaeufer: Tempo {@link #PRACHT_TEMPO}, Sprungkraft {@link #PRACHT_SPRUNG}, Prachtfedern.</li>
 * </ul>
 */
public class Riesenlaeufer extends Reittier
{
    public static final double TEMPO = 0.36;
    public static final int ZAEHM_CHANCE = 4;
    /** Prachtlaeufer (seltene Art, docs/fremde/03-bestiarium.md, Abschnitt 5d): noch schneller und sprungkraeftiger. */
    public static final String PRACHTLAEUFER = "prachtlaeufer";
    public static final double PRACHT_TEMPO = 0.40;
    public static final double PRACHT_SPRUNG = 0.9;

    public Riesenlaeufer(final EntityType<? extends Riesenlaeufer> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return createBaseHorseAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, TEMPO)
                .add(Attributes.JUMP_STRENGTH, 0.75).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.SAFE_FALL_DISTANCE, 6);
    }

    @Override
    public void setzeVariante(final String variante)
    {
        super.setzeVariante(variante);
        if (PRACHTLAEUFER.equals(variante) && !level().isClientSide())
        {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(PRACHT_TEMPO);
            getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(PRACHT_SPRUNG);
        }
    }

    @Override
    protected boolean zaehmfutter(final ItemStack stack)
    {
        return stack.is(Items.MELON_SLICE);
    }

    @Override
    protected int zaehmChance()
    {
        return ZAEHM_CHANCE;
    }

    @Override
    protected void fluchtZiele()
    {
        // Weiter weg und schneller als die anderen Reittiere: Er ist kaum einzuholen
        goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.AvoidEntityGoal<>(this, net.minecraft.world.entity.player.Player.class,
                16f, 1.3, 1.7, this::scheutVor));
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.RIESENLAEUFER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.RIESENLAEUFER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.RIESENLAEUFER_TOD.get();
    }
}
