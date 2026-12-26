package fantasyserver.fremde.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Riffschlinger (Schlinger, feindlich, warme Meere, docs/fremde/02-wesen.md). Eine Muraene, die in einer Riffspalte lauert.
 * <ul>
 *     <li>Er hat einen festen Lauerplatz (der Ort, an dem er spawnt) und schwimmt nicht umher.</li>
 *     <li>Kommt Beute im Wasser naeher als {@link #LAUER_RADIUS} Bloecke, schnellt er vor und beisst. Entfernt sie sich weiter als
 *     {@link #JAGD_WEITE} Bloecke von seinem Platz, laesst er ab und kehrt zurueck.</li>
 * </ul>
 */
public class Riffschlinger extends Schwimmwesen implements Enemy
{
    public static final double LAUER_RADIUS = 4;
    public static final double JAGD_WEITE = 8;
    public static final int BISS_ABKLINGEN = 30;
    private BlockPos heim;
    /** So lange (Ticks) laesst er nach einer Mahlzeit Fische in Ruhe. Startwert. */
    public static final int SATT = 3600;
    private int bissAbklingen;
    private int sattBis;

    public Riffschlinger(final EntityType<? extends Riffschlinger> type, final Level level)
    {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 1.4)
                .add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.ARMOR, 2).add(Attributes.FOLLOW_RANGE, 12);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean shouldDespawnInPeaceful()
    {
        return true;
    }

    /** Lauerplatz, beim ersten Tick der aktuelle Ort. */
    public BlockPos heim()
    {
        if (heim == null)
        {
            heim = blockPosition();
        }
        return heim;
    }

    public void setzeHeim(final BlockPos pos)
    {
        heim = pos;
    }

    /** Beute in seiner Naehe und noch im Umkreis des Lauerplatzes? Dann wird sie das Ziel. */
    public LivingEntity lauern()
    {
        final var beute = level().getEntitiesOfClass(LivingEntity.class, new AABB(blockPosition()).inflate(LAUER_RADIUS),
                e -> istBeute(e) && (e instanceof Player || tickCount >= sattBis) && e.distanceToSqr(heim().getCenter()) <= JAGD_WEITE * JAGD_WEITE);
        final LivingEntity ziel = beute.stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (ziel != null && distanceToSqr(ziel) <= LAUER_RADIUS * LAUER_RADIUS)
        {
            setTarget(ziel);
            return ziel;
        }
        return null;
    }

    /** Was er jagt: Schwimmer, die keine Wesen der Fremde sind. */
    protected boolean istBeute(final LivingEntity e)
    {
        return beute(e);
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (bissAbklingen > 0)
        {
            bissAbklingen--;
        }
        final BlockPos h = heim();
        final LivingEntity ziel = getTarget();
        if (ziel != null && (!istBeute(ziel) || ziel.distanceToSqr(h.getCenter()) > JAGD_WEITE * JAGD_WEITE))
        {
            setTarget(null);
            getNavigation().stop();
        }
        if (getTarget() == null)
        {
            // Satt laesst er die Fische ziehen. Spieler reizen ihn immer
            if (tickCount % 5 == 0 && lauern() != null)
            {
                return;
            }
            if (distanceToSqr(h.getCenter()) > 2.25)
            {
                if (tickCount % (2 * WEG_TAKT) == 0)
                {
                    getNavigation().moveTo(h.getX() + 0.5, h.getY() + 0.5, h.getZ() + 0.5, 0, 1.0);
                }
            }
            else
            {
                getNavigation().stop();
            }
            return;
        }
        final LivingEntity opfer = getTarget();
        hinterher(opfer, 1.8);
        if (distanceToSqr(opfer) < 3.2 && bissAbklingen <= 0 && getSensing().hasLineOfSight(opfer))
        {
            bissAbklingen = BISS_ABKLINGEN;
            swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            doHurtTarget(opfer);
            if (!opfer.isAlive() && !(opfer instanceof Player))
            {
                sattBis = tickCount + SATT;
            }
        }
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.put("Heim", NbtUtils.writeBlockPos(heim()));
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "Heim").ifPresent(p -> heim = p);
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        super.registerControllers(c);
        c.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
    }
}
