package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Warzling (Aschenland, passiv, Gruppen, Wurzelwerk der Tiefe). Ein Pilzling, der im Nether geblieben ist
 * (docs/fremde/17-nether-nachschub.md, Abschnitt 2.2).
 * <ul>
 *     <li>Sieht jemand hin, hockt er still und ist ein Pilz wie jeder andere ({@link Getarnt}). Sonst laeuft er herum. An der Leine laesst er das.</li>
 *     <li>Ab und zu streut er Sporen: Netherwarze in {@link #UMKREIS} Bloecken waechst eine Stufe. Andere Bloecke veraendert er nicht.</li>
 *     <li>Mit Knochenmehl gekitzelt laesst er eine Glutspore fallen, hoechstens alle {@link #SPORE_PAUSE} Ticks.</li>
 * </ul>
 */
public class Warzling extends NeutralesWesen implements Getarnt
{
    public static final int SPORE_PAUSE = 12000;
    public static final int UMKREIS = 4;
    /** So lange bleibt er hocken, nachdem der letzte Blick fort ist. */
    public static final int NACHHOCKEN = 50;
    private static final double SICHT = 20;
    private static final double GANZ_NAH = 2.5;
    /** Kosinus des halben Blickwinkels: etwas enger als das Bild, damit man ihn aus dem Augenwinkel noch huschen sieht. */
    private static final double BLICK = 0.8;
    private static final double JAEGER = 6;
    private static final int VERSTECKT = 200;
    private static final int STREUEN_MIN = 2400;
    private static final int FLUCHT = 80;
    private static final int BLIND = 60;
    /** Bis der Hut hochschnellt (misc.streuen, 0,38 s). */
    private static final int STREUT = 8;
    private static final RawAnimation GETARNT_ANIM = RawAnimation.begin().thenLoop("misc.getarnt");
    private static final RawAnimation STREUEN = RawAnimation.begin().thenPlay("misc.streuen");
    private static final EntityDataAccessor<Boolean> GETARNT = SynchedEntityData.defineId(Warzling.class, EntityDataSerializers.BOOLEAN);

    private int hockt;
    private int flucht;
    private int uebersieht;
    private int streut;
    private int naechstes;
    private long naechsteSpore;

    public Warzling(final EntityType<? extends Warzling> type, final Level level)
    {
        super(type, level);
        xpReward = 2;
        naechstes = STREUEN_MIN / 2 + getRandom().nextInt(STREUEN_MIN);
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.22);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(GETARNT, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.6)
        {
            @Override
            protected boolean shouldPanic()
            {
                return flucht > 0;
            }
        });
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9, 0.01f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    // ---------------------------------------------------------------- Tarnung

    @Override
    public boolean getarnt()
    {
        return entityData.get(GETARNT);
    }

    /** Ein Pilz steht fest. Auf der Flucht hockt er sich nicht hin. */
    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || getarnt();
    }

    /** Sieht dieser Spieler zu ihm hin, oder steht er direkt daneben? */
    public boolean gesehen(final Player p)
    {
        if (p.isSpectator() || p.distanceToSqr(this) > SICHT * SICHT)
        {
            return false;
        }
        final Vec3 hin = getBoundingBox().getCenter().subtract(p.getEyePosition());
        return (hin.lengthSqr() < GANZ_NAH * GANZ_NAH || hin.normalize().dot(p.getViewVector(1f)) > BLICK) && hasLineOfSight(p);
    }

    private boolean versteckNoetig()
    {
        if (level().players().stream().anyMatch(this::gesehen))
        {
            return true;
        }
        if (uebersieht > 0 || level().getEntitiesOfClass(PathfinderMob.class, getBoundingBox().inflate(JAEGER), j -> j != this && Beziehungen.jagt(j, this)).isEmpty())
        {
            return false;
        }
        // Die Haelfte der Jagden bemerkt er zu spaet, sonst wuerde der Schwammbaer nie satt
        uebersieht = VERSTECKT;
        if (getRandom().nextBoolean())
        {
            hockt = VERSTECKT;
            return true;
        }
        return false;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide() || isNoAi() || !isAlive())
        {
            return;
        }
        flucht = Math.max(0, flucht - 1);
        uebersieht = Math.max(0, uebersieht - 1);
        hockt = Math.max(0, hockt - 1);
        if (isLeashed() && !isPersistenceRequired())
        {
            setPersistenceRequired();
        }
        if ((tickCount + getId()) % 4 == 0)
        {
            if (flucht == 0 && !isLeashed() && onGround() && versteckNoetig())
            {
                hockt = Math.max(hockt, NACHHOCKEN);
            }
            final boolean soll = hockt > 0 && flucht == 0 && !isLeashed();
            if (soll != getarnt())
            {
                getNavigation().stop();
                entityData.set(GETARNT, soll);
            }
        }
        if (streut > 0 && --streut == 0 && level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.CRIMSON_SPORE, getX(), getY() + 1.1, getZ(), 40, 1.2, 0.5, 1.2, 0.02);
            playSound(FremdeSounds.stimme(this, "streuen"), 0.8f, 0.9f + getRandom().nextFloat() * 0.3f);
        }
        if (--naechstes <= 0 && !getarnt() && flucht == 0)
        {
            naechstes = STREUEN_MIN + getRandom().nextInt(STREUEN_MIN);
            streue();
            duenge();
        }
    }

    // ---------------------------------------------------------------- Sporen

    public void streue()
    {
        streut = STREUT;
        triggerAnim("ausloeser", "streuen");
    }

    /** Netherwarze ringsum waechst eine Stufe. @return wie viele */
    public int duenge()
    {
        int n = 0;
        for (final BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-UMKREIS, -1, -UMKREIS), blockPosition().offset(UMKREIS, 1, UMKREIS)))
        {
            final BlockState b = level().getBlockState(p);
            if (b.getBlock() instanceof NetherWartBlock && b.getValue(NetherWartBlock.AGE) < NetherWartBlock.MAX_AGE)
            {
                level().setBlock(p.immutable(), b.setValue(NetherWartBlock.AGE, b.getValue(NetherWartBlock.AGE) + 1), 2);
                n++;
            }
        }
        return n;
    }

    @Override
    protected InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (!stack.is(Items.BONE_MEAL))
        {
            return super.mobInteract(spieler, hand);
        }
        if (level() instanceof ServerLevel sl)
        {
            if (sl.getGameTime() < naechsteSpore || streut > 0)
            {
                return InteractionResult.FAIL;
            }
            naechsteSpore = sl.getGameTime() + SPORE_PAUSE;
            stack.consume(1, spieler);
            streue();
            spawnAtLocation(FremdeItems.GLUTSPORE.get());
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide() && quelle.getEntity() instanceof LivingEntity l)
        {
            if (isAlive())
            {
                flucht = FLUCHT;
                hockt = 0;
                entityData.set(GETARNT, false);
                streue();
            }
            if (quelle.getDirectEntity() == l && !(l instanceof FremdWesen))
            {
                l.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND), this);
            }
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- Speichern, Klang, Animation

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putLong("NaechsteSpore", naechsteSpore);
        tag.putInt("Naechstes", naechstes);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        naechsteSpore = tag.getLong("NaechsteSpore");
        naechstes = tag.contains("Naechstes") ? tag.getInt("Naechstes") : naechstes;
    }

    /** Ein Pilz macht kein Geraeusch. */
    @Override
    protected SoundEvent getAmbientSound()
    {
        return getarnt() ? null : super.getAmbientSound();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(getarnt() ? GETARNT_ANIM : state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        controllers.add(Animationen.ausloeser(this, "streuen", STREUEN));
    }
}
