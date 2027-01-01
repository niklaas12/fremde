package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Glutbalg (Vorhoelle, friedlich, Hoellenwerk): ein lebender Blasebalg.
 * <ul>
 *     <li>Wer auf ihn losrennt oder ihn schlaegt, den pustet er fort. Eine Sekunde holt er Luft und zieht dabei Loses an, dann kommt der Stoss.</li>
 *     <li>Brennt in seiner Naehe ein Ofen, stellt er sich davor und facht ihn an ({@link #facheAn}).</li>
 * </ul>
 */
public class Glutbalg extends NeutralesWesen
{
    /** Bis die Luft herauskommt (attack.pusten, 1,0 s). */
    public static final int AUSHOLEN = 20;
    public static final double WEIT = 7;
    public static final double NAH = 4.5;
    public static final int PAUSE = 80;
    /** So weit sucht er nach einem Ofen. */
    public static final int OFEN_WEIT = 8;
    public static final int OFEN_PAUSE = 200;
    /** So viele Ticks laeuft der Ofen je Stoss vor. */
    public static final int VORLAUF = 100;
    private static final RawAnimation PUSTEN = RawAnimation.begin().thenPlay("attack.pusten");

    private int holtLuft;
    private int pause = 40;
    private int ofenPause = 60;
    private Vec3 wohin = Vec3.ZERO;
    private BlockPos ofen;

    public Glutbalg(final EntityType<? extends Glutbalg> type, final Level level)
    {
        super(type, level);
        xpReward = 3;
        setPathfindingMalus(PathType.LAVA, -1);
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 22).add(Attributes.ARMOR, 4).add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.FOLLOW_RANGE, 16).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new Anfachen());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    public boolean holtLuft()
    {
        return holtLuft > 0;
    }

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || holtLuft > 0;
    }

    /** Holt Luft und pustet eine Sekunde spaeter dorthin. */
    public void holeLuft(final Vec3 wo)
    {
        if (holtLuft > 0)
        {
            return;
        }
        holtLuft = AUSHOLEN;
        wohin = wo;
        pause = PAUSE;
        getNavigation().stop();
        triggerAnim("ausloeser", "pusten");
        playSound(FremdeSounds.stimme(this, "einatmen"), 1f, 0.7f);
    }

    /** Wer ihm zu nahe kommt: rennend, oder nachdem er ihn geschlagen hat. */
    private LivingEntity stoerer()
    {
        final LivingEntity feind = getLastHurtByMob();
        if (feind != null && feind.isAlive() && tickCount - getLastHurtByMobTimestamp() < 100 && feind.distanceTo(this) < WEIT && canAttack(feind))
        {
            return feind;
        }
        final Player p = level().getNearestPlayer(this, NAH);
        return p != null && p.isSprinting() && !p.isCreative() && !p.isSpectator() ? p : null;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || isNoAi() || !isAlive())
        {
            return;
        }
        pause = Math.max(0, pause - 1);
        ofenPause = Math.max(0, ofenPause - 1);
        if (holtLuft > 0)
        {
            dreh();
            if (--holtLuft > 0)
            {
                sauge(sl);
                return;
            }
            if (ofen != null)
            {
                facheAn(sl, ofen, VORLAUF);
                ofen = null;
            }
            puste(sl);
            return;
        }
        final LivingEntity wer = pause == 0 && tickCount % 5 == 0 ? stoerer() : null;
        if (wer != null)
        {
            ofen = null;
            holeLuft(wer.position());
        }
    }

    private void dreh()
    {
        final Vec3 v = wohin.subtract(position());
        final float w = net.minecraft.util.Mth.approachDegrees(getYRot(), (float) (net.minecraft.util.Mth.atan2(v.z, v.x) * net.minecraft.util.Mth.RAD_TO_DEG) - 90f, 18);
        setYRot(w);
        yBodyRot = w;
        yHeadRot = w;
    }

    private Vec3 richtung()
    {
        return Vec3.directionFromRotation(0, getYRot());
    }

    /** Beim Einatmen fliegt Asche herbei, und was lose herumliegt, rutscht heran. */
    private void sauge(final ServerLevel sl)
    {
        final Vec3 maul = position().add(richtung().scale(0.9)).add(0, 0.6, 0);
        final Vec3 her = maul.add(richtung().scale(3)).add(random.nextGaussian(), random.nextGaussian() * 0.5, random.nextGaussian());
        final Vec3 zug = maul.subtract(her).scale(0.12);
        sl.sendParticles(ParticleTypes.WHITE_ASH, her.x, her.y, her.z, 0, zug.x, zug.y, zug.z, 1);
        sl.sendParticles(ParticleTypes.SMOKE, her.x, her.y, her.z, 0, zug.x, zug.y, zug.z, 1);
        for (final ItemEntity i : sl.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(4, 1, 4)))
        {
            i.setDeltaMovement(i.getDeltaMovement().add(maul.subtract(i.position()).normalize().scale(0.05)));
        }
    }

    private void puste(final ServerLevel sl)
    {
        playSound(FremdeSounds.stimme(this, "pusten"), 1.4f, 0.8f + random.nextFloat() * 0.2f);
        stoss(sl, this, position().add(0, 0.6, 0), richtung(), WEIT, 1.5);
    }

    /**
     * Ein Luftstoss: schiebt alles in einem Kegel davon und lenkt Geschosse um.
     *
     * @return wie viele Lebewesen er erwischt hat
     */
    public static int stoss(final ServerLevel sl, final LivingEntity wer, final Vec3 von, final Vec3 hin, final double weit, final double kraft)
    {
        for (int i = 0; i < 24; i++)
        {
            final Vec3 v = hin.add(sl.random.nextGaussian() * 0.22, sl.random.nextGaussian() * 0.12 + 0.05, sl.random.nextGaussian() * 0.22).scale(0.5 + sl.random.nextDouble() * 0.5);
            sl.sendParticles(i % 4 == 0 ? ParticleTypes.FLAME : ParticleTypes.CLOUD, von.x + hin.x, von.y, von.z + hin.z, 0, v.x, v.y, v.z, 1);
        }
        int n = 0;
        for (final Entity e : sl.getEntities(wer, wer.getBoundingBox().inflate(weit), e -> e.isAlive() && !e.isPassengerOfSameVehicle(wer)))
        {
            final Vec3 weg = e.getBoundingBox().getCenter().subtract(von);
            if (weg.length() > weit || weg.length() > 1.5 && weg.normalize().dot(hin) < 0.6 || !wer.hasLineOfSight(e))
            {
                continue;
            }
            if (e instanceof Projectile p)
            {
                p.setDeltaMovement(hin.scale(Math.max(0.6, p.getDeltaMovement().length())));
                p.hurtMarked = true;
                continue;
            }
            if (!(e instanceof LivingEntity || e instanceof ItemEntity) || e instanceof Player s && (s.isCreative() || s.isSpectator())
                    || e.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES) || !e.isPushable() && !(e instanceof ItemEntity))
            {
                continue;
            }
            final double fest = e instanceof LivingEntity l ? 1 - l.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) : 1;
            final double staerke = kraft * Math.max(0, fest) * (1 - 0.5 * weg.length() / weit);
            e.setDeltaMovement(e.getDeltaMovement().scale(0.3).add(hin.x * staerke, 0.35 * Math.max(0, fest), hin.z * staerke));
            e.hurtMarked = true;
            n += e instanceof LivingEntity ? 1 : 0;
        }
        return n;
    }

    /** Laesst einen brennenden Ofen vorlaufen. Er verbraucht dabei auch entsprechend mehr Brennstoff. @return ob dort einer brennt */
    public static boolean facheAn(final ServerLevel sl, final BlockPos pos, final int ticks)
    {
        if (!brennt(sl, pos) || !(sl.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity o))
        {
            return false;
        }
        for (int i = 0; i < ticks; i++)
        {
            AbstractFurnaceBlockEntity.serverTick(sl, pos, sl.getBlockState(pos), o);
        }
        sl.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 14, 0.4, 0.3, 0.4, 0.02);
        return true;
    }

    private static boolean brennt(final Level level, final BlockPos pos)
    {
        final BlockState b = level.getBlockState(pos);
        return b.getBlock() instanceof AbstractFurnaceBlock && b.getValue(AbstractFurnaceBlock.LIT);
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        controllers.add(Animationen.ausloeser(this, "pusten", PUSTEN));
    }

    /** Geht zum naechsten brennenden Ofen und facht ihn alle zehn Sekunden an. */
    private final class Anfachen extends Goal
    {
        private BlockPos ziel;
        private int zeit;

        Anfachen()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            if (ofenPause > 0 || holtLuft > 0 || isLeashed())
            {
                return false;
            }
            ofenPause = 60;
            ziel = BlockPos.findClosestMatch(blockPosition(), OFEN_WEIT, 2, p -> brennt(level(), p)).orElse(null);
            return ziel != null;
        }

        @Override
        public boolean canContinueToUse()
        {
            return ziel != null && zeit < 200 && brennt(level(), ziel);
        }

        @Override
        public void start()
        {
            zeit = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            zeit++;
            final Vec3 mitte = Vec3.atCenterOf(ziel);
            getLookControl().setLookAt(mitte);
            if (distanceToSqr(mitte) < 2.4 * 2.4)
            {
                getNavigation().stop();
                ofen = ziel;
                ofenPause = OFEN_PAUSE;
                ziel = null;
                holeLuft(mitte);
            }
            else if (zeit % 10 == 1)
            {
                getNavigation().moveTo(mitte.x, mitte.y, mitte.z, 1.0);
            }
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
            ofenPause = Math.max(ofenPause, 100);
        }
    }
}
