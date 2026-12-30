package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.inhalt.GlutfeuerBlock;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.EventHooks;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Glutfalter (Wildnis, neutral, Schwarm). Gluehende Falter in Savanne, Wueste und Badlands.
 * <ul>
 *     <li>Gereizt setzen sie <b>Glutfeuer</b> auf den Boden: kurzlebig, ohne Ausbreitung, nie an Orten mit Zivilisation
 *     (docs/fremde/02-wesen.md, Abschnitt 1.2). Ihre Beruehrung setzt kurz in Brand.</li>
 *     <li>Mit einer leeren Flasche fangbar: ergibt <b>Glutglas</b>, eine Lichtquelle.</li>
 *     <li>Feuerfest. Leuchten im Dunkeln (Renderer).</li>
 * </ul>
 */
public class Glutfalter extends NeutralesWesen
{
    /** Ab diesem Zivilisationsgrad setzt ein Glutfalter kein Glutfeuer mehr. */
    public static final double ZIVIL_GRENZE = 0.05;
    /** Sternfalter (seltene Art): setzt kein Glutfeuer und entzuendet nicht, Funken statt Flammen. */
    public static final String STERNFALTER = "sternfalter";
    private int glutPause;

    public Glutfalter(final EntityType<? extends Glutfalter> type, final Level level)
    {
        super(type, level);
        moveControl = new Vogelflug.Flattern(this);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 3).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FLYING_SPEED, 0.55).add(Attributes.ATTACK_DAMAGE, 1).add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        final FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(6, new Vogelflug.Umherflattern(this, 30));
    }

    /** Wen man erloest hat, der zaehlt nicht mehr als wild ({@link fantasyserver.fremde.fluch.Erloesung}). */
    @Override
    public boolean wild()
    {
        return !fantasyserver.fremde.fluch.Erloesung.erloest(this);
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    @Override
    protected InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (stack.is(Items.GLASS_BOTTLE) && getTarget() == null)
        {
            if (!level().isClientSide())
            {
                spieler.setItemInHand(hand, ItemUtils.createFilledResult(stack, spieler, new ItemStack(FremdeItems.GLUTGLAS_ITEM.get())));
                level().playSound(null, blockPosition(), SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.NEUTRAL, 1f, 1.4f);
                fantasyserver.fremde.bestiarium.Bestiarium.gezaehmt(this, spieler);
                discard();
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(spieler, hand);
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (glutPause > 0)
        {
            glutPause--;
        }
        else if (getTarget() != null && level() instanceof ServerLevel sl && getRandom().nextInt(40) == 0)
        {
            glutSetzen(sl);
        }
    }

    /**
     * Setzt Glutfeuer auf den Boden unter dem Falter (hoechstens 4 Bloecke tiefer), nicht an Orten mit Zivilisation und nur mit mobGriefing.
     *
     * @return die Stelle oder null
     */
    public BlockPos glutSetzen(final ServerLevel level)
    {
        BlockPos p = blockPosition();
        for (int i = 0; i < 5 && level.getBlockState(p.below()).canBeReplaced(); i++)
        {
            p = p.below();
        }
        if (STERNFALTER.equals(variante()) || !EventHooks.canEntityGrief(level, this) || Zivilisation.grad(level, p) > ZIVIL_GRENZE
                || !GlutfeuerBlock.setze(level, p))
        {
            return null;
        }
        glutPause = 60;
        level.sendParticles(ParticleTypes.FLAME, p.getX() + 0.5, p.getY() + 0.2, p.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0.01);
        return p;
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && !STERNFALTER.equals(variante()))
        {
            ziel.igniteForSeconds(2f);
        }
        return getroffen;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide() && getRandom().nextInt(6) == 0)
        {
            level().addParticle(STERNFALTER.equals(variante()) ? ParticleTypes.END_ROD : ParticleTypes.SMALL_FLAME,
                    getRandomX(0.4), getY() + 0.3, getRandomZ(0.4), 0, 0.01, 0);
        }
    }

    @Override
    public boolean causeFallDamage(final float distanz, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    @Override
    protected void checkFallDamage(final double y, final boolean amBoden, final BlockState zustand, final BlockPos pos)
    {
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.GLUTFALTER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.GLUTFALTER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.GLUTFALTER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.fliegenLaufen(this));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
    }
}
