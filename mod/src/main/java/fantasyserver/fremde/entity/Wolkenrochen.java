package fantasyserver.fremde.entity;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Wolkenrochen (Tiefe Fremde, Himmelsjaeger, passiv, Himmelsrochen, docs/fremde/06-flugbann.md). Ein grosser, flacher
 * Rochen, der wie eine Wolke ueber das Land segelt, nur in grosser Hoehe (ab Y {@link #MIN_HOEHE}).
 * <ul>
 *     <li>Er greift nie an. In seinem Bannfeld ({@code flugbann.bannfeldRadius}, Start 24 Bloecke) erlischt der Flug:
 *     Wer darin fliegt, bekommt Flugbann und sinkt mit Langsamem Fall. Der Bann im Feld wird nur aufgefrischt, nicht
 *     verlaengert, und endet kurz nachdem man das Feld verlassen hat.</li>
 *     <li>Vertreiben: Wer ihn trifft, verscheucht ihn. Er steigt auf und zieht ab.</li>
 *     <li>Er erscheint nur ueber den Flugbann, vor einem hoch Fliegenden. Ohne Flieger in der Naehe zieht er nach
 *     {@link #OHNE_FLIEGER} Ticks weiter.</li>
 *     <li>Drops: Wolkenhaut (Zutat fuer den Trank des Langsamen Falls).</li>
 * </ul>
 */
public class Wolkenrochen extends PathfinderMob implements GeoEntity, Himmelsjaeger
{
    public static final int MIN_HOEHE = 140;
    public static final int FLUCHT_TICKS = 160;
    public static final int OHNE_FLIEGER = 1200;
    private static final double FLIEGER_SUCHE = 96;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private double hoehe = Double.NaN;
    private float kurs;
    private int flucht;
    private int ohneFlieger;

    public Wolkenrochen(final EntityType<? extends Wolkenrochen> type, final Level level)
    {
        super(type, level);
        moveControl = new Flugsteuerung(this);
        setNoGravity(true);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FLYING_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        final FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals()
    {
    }

    // ---------------------------------------------------------------- Gleiten

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (Double.isNaN(hoehe))
        {
            hoehe = Math.max(getY(), MIN_HOEHE);
            kurs = getYRot();
        }
        if (flucht > 0)
        {
            // vertrieben: steil hinauf und fort
            getMoveControl().setWantedPosition(getX() - Mth.sin(kurs * Mth.DEG_TO_RAD) * 10, getY() + 4, getZ() + Mth.cos(kurs * Mth.DEG_TO_RAD) * 10, 3.0);
            if (--flucht == 0 && !isPersistenceRequired() && !hasCustomName())
            {
                discard();
            }
            return;
        }
        if (tickCount % 10 == 0)
        {
            bannfeld();
            final boolean flieger = !level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(FLIEGER_SUCHE), Flugbann::fliegt).isEmpty();
            ohneFlieger = flieger ? 0 : ohneFlieger + 10;
            if (ohneFlieger >= OHNE_FLIEGER && !isPersistenceRequired() && !hasCustomName())
            {
                discard();
                return;
            }
        }
        // gemaechlich geradeaus, mit sanften Kurven, immer in seiner Hoehe
        kurs += (getRandom().nextFloat() - 0.5f) * 3f;
        getMoveControl().setWantedPosition(getX() - Mth.sin(kurs * Mth.DEG_TO_RAD) * 10, hoehe, getZ() + Mth.cos(kurs * Mth.DEG_TO_RAD) * 10, 1.0);
    }

    /**
     * Bannfeld: Wer im Radius fliegt (und nicht ueber einem freien Ort), verliert den Flug und sinkt sanft.
     *
     * @return Anzahl gebannter Spieler
     */
    public int bannfeld()
    {
        final double r = Config.FLUGBANN_BANNFELD.get();
        int n = 0;
        for (final Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(r)))
        {
            if (p.distanceToSqr(this) <= r * r && Flugbann.imBannfeld(p))
            {
                Flugbann.bannfeld(p);
                n++;
            }
        }
        return n;
    }

    /** Verscheucht ihn: Er steigt auf und zieht vom Angreifer weg ab. */
    public void vertreiben(final Entity von)
    {
        if (flucht > 0)
        {
            return;
        }
        flucht = FLUCHT_TICKS;
        if (von != null)
        {
            kurs = (float) (Mth.atan2(getZ() - von.getZ(), getX() - von.getX()) * Mth.RAD_TO_DEG) - 90f;
        }
    }

    public boolean vertrieben()
    {
        return flucht > 0;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide() && isAlive())
        {
            vertreiben(quelle.getEntity());
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- Speichern, Sounds, Animation

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        if (!Double.isNaN(hoehe))
        {
            tag.putDouble("Hoehe", hoehe);
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Hoehe"))
        {
            hoehe = tag.getDouble("Hoehe");
            kurs = getYRot();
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
    public boolean isPushedByFluid()
    {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.WOLKENROCHEN_RUF.get();
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.WOLKENROCHEN_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.WOLKENROCHEN_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.fliegenLaufen(this));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
