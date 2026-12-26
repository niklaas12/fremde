package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.level.BlockEvent;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Steinschild (Wildnis, neutral, gross, Kolosse). Ein schildkroetenartiger Koloss, der an Erzadern ruht.
 * <ul>
 *     <li>Kaum verwundbar: starke Ruestung, Geschosse prallen fast ab (20 % Schaden).</li>
 *     <li>Solange er ruht, laesst sich Erz in seiner Naehe (4 Bloecke) nicht abbauen.</li>
 *     <li>Mit Erz-Nuggets gefuettert, zieht er weiter und gibt die Ader frei. Erlegt droppt er Steinschuppen.</li>
 * </ul>
 */
public class Steinschild extends NeutralesWesen
{
    public static final double SPERR_RADIUS = 4.0;
    public static final float GESCHOSS_FAKTOR = 0.2f;
    private boolean weitergezogen;

    public Steinschild(final EntityType<? extends Steinschild> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 80).add(Attributes.MOVEMENT_SPEED, 0.14)
                .add(Attributes.ATTACK_DAMAGE, 11).add(Attributes.ARMOR, 20).add(Attributes.ARMOR_TOUGHNESS, 10)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 16).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        // Wandert nur, wenn er weitergezogen ist; vorher ruht er an seiner Ader
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8)
        {
            @Override
            public boolean canUse()
            {
                return weitergezogen && super.canUse();
            }
        });
    }

    public boolean ruht()
    {
        return !weitergezogen && getTarget() == null;
    }

    public boolean weitergezogen()
    {
        return weitergezogen;
    }

    @Override
    protected InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (stack.is(Tags.Items.NUGGETS) && ruht())
        {
            if (!level().isClientSide())
            {
                if (!spieler.getAbilities().instabuild)
                {
                    stack.shrink(1);
                }
                fuettern();
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(spieler, hand);
    }

    /**
     * Zieht weiter und gibt die Ader frei.
     *
     * @return ob er weiterzieht (nicht, wenn er es schon tut oder kaempft)
     */
    public boolean fuettern()
    {
        if (!ruht())
        {
            return false;
        }
        weitergezogen = true;
        level().playSound(null, blockPosition(), FremdeSounds.STEINSCHILD_ZUFRIEDEN.get(), SoundSource.NEUTRAL, 1f, 1f);
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.2, getZ(), 8, 0.6, 0.4, 0.6, 0.02);
        }
        final Vec3 ziel = DefaultRandomPos.getPos(this, 20, 4);
        if (ziel != null)
        {
            getNavigation().moveTo(ziel.x, ziel.y, ziel.z, 1.0);
        }
        return true;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        return super.hurt(quelle, quelle.isDirect() || quelle.getDirectEntity() == null ? menge : menge * GESCHOSS_FAKTOR);
    }

    /** Ob ein ruhender Steinschild in der Naehe die Stelle sperrt. */
    public static boolean gesperrt(final Level level, final BlockPos pos)
    {
        return !level.getEntitiesOfClass(Steinschild.class, new AABB(pos).inflate(SPERR_RADIUS), s -> s.isAlive() && s.ruht()).isEmpty();
    }

    /** Erz neben einem ruhenden Steinschild laesst sich nicht abbauen (Kreativmodus ausgenommen). */
    public static void onBlockAbbau(final BlockEvent.BreakEvent event)
    {
        if (event.getState().is(Tags.Blocks.ORES) && event.getLevel() instanceof Level level && !level.isClientSide()
                && !event.getPlayer().isCreative() && gesperrt(level, event.getPos()))
        {
            event.setCanceled(true);
            event.getPlayer().displayClientMessage(Component.translatable("meldung.fremde.steinschild_ader"), true);
        }
    }

    /** Spawnort: nur mit Erz in 6 Bloecken Umkreis (docs/fremde/02-wesen.md: ruht an Erzadern). */
    public static boolean erzInDerNaehe(final LevelReader level, final BlockPos pos, final int radius)
    {
        for (final BlockPos p : BlockPos.betweenClosed(pos.offset(-radius, -radius, -radius), pos.offset(radius, radius, radius)))
        {
            if (level.getBlockState(p).is(Tags.Blocks.ORES))
            {
                return true;
            }
        }
        return false;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Weitergezogen", weitergezogen);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        weitergezogen = tag.getBoolean("Weitergezogen");
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.STEINSCHILD_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.STEINSCHILD_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.STEINSCHILD_TOD.get();
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 400;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_BITE);
    }
}
