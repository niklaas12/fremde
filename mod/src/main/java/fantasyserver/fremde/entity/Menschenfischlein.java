package fantasyserver.fremde.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Menschenfischlein (Lurche, verborgen, Tropfstein- und ueppige Hoehlen, docs/fremde/03-bestiarium.md). Ein bleicher, blinder Grottenolm.
 * <ul>
 *     <li>Passiv. Lebt im Wasser wie an Land und erstickt nicht.</li>
 *     <li>Blind, aber seine Haut spuert Licht: Vor Spielern, die eine Lichtquelle in der Hand halten, flieht es, wenn sie naeher als
 *     {@link #LICHT_SCHEU} Bloecke kommen. Wer im Dunkeln kommt, wird nur beschnuppert.</li>
 *     <li>Zieht nach einer Weile ohne Spieler weiter (seltene Art).</li>
 * </ul>
 */
public class Menschenfischlein extends NeutralesWesen implements SeltenesWesen
{
    public static final float LICHT_SCHEU = 8f;
    private final Verweilen verweilen = new Verweilen();

    public Menschenfischlein(final EntityType<? extends Menschenfischlein> type, final Level level)
    {
        super(type, level);
        moveControl = new Tauchsteuerung(this);
        xpReward = 5;
    }

    /**
     * Steuerung fuer Wesen, die am Gewaessergrund laufen und schwimmen. Die normale kennt im Wasser kein Auf und Ab, nur einen Sprung bis
     * zur naechsten Bodenberuehrung: Das Wesen drehte sich dann ueber oder unter seinem Weg im Kreis. An Land wie gewohnt.
     */
    static final class Tauchsteuerung extends MoveControl
    {
        Tauchsteuerung(final Mob mob)
        {
            super(mob);
        }

        @Override
        public void tick()
        {
            if (!mob.isInWater())
            {
                super.tick();
                return;
            }
            final boolean unterwegs = operation != Operation.WAIT && !mob.getNavigation().isDone();
            operation = Operation.WAIT;
            if (!unterwegs)
            {
                mob.setZza(0);
                return;
            }
            final double dx = wantedX - mob.getX();
            final double dy = wantedY - mob.getY();
            final double dz = wantedZ - mob.getZ();
            if (dx * dx + dz * dz > 0.04)
            {
                mob.setYRot(rotlerp(mob.getYRot(), (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f, 30f));
                mob.setSpeed((float) (speedModifier * mob.getAttributeValue(Attributes.MOVEMENT_SPEED)));
            }
            else
            {
                mob.setZza(0);
            }
            double hoch = mob.getDeltaMovement().y + Mth.clamp(dy * 0.05, -0.015, 0.02);
            if (mob.horizontalCollision && dy > 0.1 && mob.isFree(0, 0.6, 0))
            {
                // am Ufer: hinaus an Land
                hoch = 0.3;
            }
            mob.setDeltaMovement(mob.getDeltaMovement().x, hoch, mob.getDeltaMovement().z);
        }
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.18)
                .add(Attributes.ATTACK_DAMAGE, 0).add(Attributes.FOLLOW_RANGE, 12);
    }

    /** Haelt der Spieler eine Lichtquelle (Fackel, Laterne ...) in einer Hand? */
    public static boolean leuchtet(final net.minecraft.world.entity.LivingEntity e)
    {
        return e instanceof Player p && !p.isSpectator() && (licht(p.getMainHandItem()) || licht(p.getOffhandItem()));
    }

    private static boolean licht(final ItemStack s)
    {
        return s.getItem() instanceof BlockItem b && b.getBlock().defaultBlockState().getLightEmission() > 0;
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, LICHT_SCHEU, 1.4, 1.7, Menschenfischlein::leuchtet));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 4f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new AmphibiousPathNavigation(this, level);
    }

    @Override
    public boolean canDrownInFluidType(final net.neoforged.neoforge.fluids.FluidType typ)
    {
        return false;
    }

    @Override
    public boolean isPushedByFluid()
    {
        return false;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (verweilen.tick(this))
        {
            SeltenesWesen.weiterziehen(this);
        }
    }

    @Override
    public void travel(final net.minecraft.world.phys.Vec3 eingabe)
    {
        if (isControlledByLocalInstance() && isInWater())
        {
            if (getNavigation().isDone())
            {
                // in Ruhe sinkt es sacht auf den Grund
                setDeltaMovement(getDeltaMovement().add(0, -0.005, 0));
            }
            moveRelative(0.04f, eingabe);
            move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.85));
            return;
        }
        super.travel(eingabe);
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return false;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        verweilen.speichern(tag);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.schwimmenLaufen(this));
    }
}
