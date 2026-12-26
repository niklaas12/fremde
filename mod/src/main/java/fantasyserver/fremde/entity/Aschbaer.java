package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.welt.Jahreszeit;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.EnumSet;

/**
 * Aschbaer (Tiefe Fremde, neutral, gross, Baeren). Ein grosser Baer mit aschgrauem Fell.
 * <ul>
 *     <li>Im Fruehling ist er hungrig und greift Spieler an, die ihm nahe kommen, aber nie an bewohnten Orten
 *     (Ruhe fuer Bauende). Sonst neutral.</li>
 *     <li>Winterschlaf: Im Winter spawnt er nur schlafend im Untergrund ({@code orte_saison} im Datapack), neben einem
 *     Honigvorrat. Wer den Vorrat pluendert, weckt ihn vielleicht ({@link #WECKCHANCE}, schleichend {@link #WECKCHANCE_LEISE}).
 *     Geweckt ist er wuetend: Staerke und Tempo fuer {@link #WUT_TICKS}. Ein Treffer weckt ihn immer.</li>
 *     <li>Endet der Winter, wacht er von selbst auf, ohne Wut.</li>
 *     <li>Drops: Baerenfell fuer warme Ruestung.</li>
 * </ul>
 */
public class Aschbaer extends NeutralesWesen
{
    public static final double WECK_RADIUS = 10;
    public static final float WECKCHANCE = 0.6f;
    public static final float WECKCHANCE_LEISE = 0.2f;
    public static final int WUT_TICKS = 600;
    private static final EntityDataAccessor<Boolean> SCHLAEFT = SynchedEntityData.defineId(Aschbaer.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation SCHLAF = RawAnimation.begin().thenLoop("misc.sleep");
    private static final RawAnimation BRUELLEN = RawAnimation.begin().thenPlay("misc.roar");
    private boolean bewohnt;
    private int ortGeprueft;
    /** Beim Laden keine Bloecke ringsum anfassen: Der Nachbarchunk fehlt vielleicht noch und wuerde erzwungen. */
    private boolean laedt;

    public Aschbaer(final EntityType<? extends Aschbaer> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 50).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(SCHLAEFT, false);
    }

    public boolean schlaeft()
    {
        return entityData.get(SCHLAEFT);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(1, new SchlafGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<Player>(this, Player.class, 10, true, false, p -> hungrig())
        {
            /** Satt oder an einem bewohnten Ort laesst er vom Opfer ab, nicht nur vor der Jagd. */
            @Override
            public boolean canContinueToUse()
            {
                return hungrig() && super.canContinueToUse();
            }
        });
    }

    /** Honigbaer (seltene Art): groesserer Honigvorrat, im Fruehling nicht hungrig. */
    public static final String HONIGBAER = "honigbaer";

    /** Fruehlingshunger: wach, Fruehling und kein bewohnter Ort. Der Honigbaer bleibt neutral. */
    public boolean hungrig()
    {
        return !schlaeft() && "fruehling".equals(Jahreszeit.aktuell(level())) && !bewohnt && !honigbaer();
    }

    public boolean honigbaer()
    {
        return HONIGBAER.equals(variante());
    }

    /** Wird er nach dem Spawn zum Honigbaeren, wird sein schon gelegter Vorrat gross. */
    @Override
    public void setzeVariante(final String variante)
    {
        super.setzeVariante(variante);
        if (honigbaer() && !laedt && !level().isClientSide())
        {
            BlockPos.betweenClosedStream(blockPosition().offset(-2, -1, -2), blockPosition().offset(2, 0, 2))
                    .filter(p -> level().getBlockState(p).is(FremdeItems.HONIGVORRAT.get()))
                    .forEach(p -> level().setBlock(p, level().getBlockState(p).setValue(fantasyserver.fremde.inhalt.HonigvorratBlock.GROSS, true), 3));
        }
    }

    public void einschlafen()
    {
        entityData.set(SCHLAEFT, true);
        getNavigation().stop();
        Ziele.vergessen(this);
    }

    /**
     * Wacht auf. Mit {@code wuetend} bruellt er, wird staerker und schneller und greift den Stoerenfried an.
     */
    public void aufwachen(final LivingEntity stoerenfried, final boolean wuetend)
    {
        if (!schlaeft())
        {
            return;
        }
        entityData.set(SCHLAEFT, false);
        if (!wuetend)
        {
            return;
        }
        level().playSound(null, blockPosition(), bruellSound(), SoundSource.HOSTILE, 2f, 1f);
        triggerAnim("ausloeser", "bruellen");
        addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, WUT_TICKS, 0));
        addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, WUT_TICKS, 0));
        if (stoerenfried != null && !(stoerenfried instanceof Player p && (p.isCreative() || p.isSpectator())))
        {
            setTarget(stoerenfried);
        }
    }

    /** Chance, dass dieser Spieler den Baeren beim Pluendern weckt. */
    public static float weckchance(final Player spieler)
    {
        if (spieler == null || spieler.isCreative() || spieler.isSpectator())
        {
            return 0f;
        }
        return spieler.isShiftKeyDown() ? WECKCHANCE_LEISE : WECKCHANCE;
    }

    /** Ein Honigvorrat wurde gepluendert: schlafende Baeren in der Naehe wachen vielleicht auf. */
    public static void vorratGepluendert(final Level level, final BlockPos pos, final Player spieler)
    {
        final float chance = weckchance(spieler);
        for (final Aschbaer baer : level.getEntitiesOfClass(Aschbaer.class, new AABB(pos).inflate(WECK_RADIUS), Aschbaer::schlaeft))
        {
            if (baer.getRandom().nextFloat() < chance)
            {
                baer.aufwachen(spieler, true);
            }
        }
    }

    /**
     * Legt einen Honigvorrat neben den Baeren: auf festen Boden in bis zu 2 Bloecken Abstand, nie an bewohnten Orten.
     *
     * @return Position des Vorrats oder null
     */
    public BlockPos honigvorratLegen(final ServerLevel level)
    {
        if (Ruhe.bewohnt(Zivilisation.grad(level, blockPosition())))
        {
            return null;
        }
        final BlockPos mitte = blockPosition();
        for (int r = 1; r <= 2; r++)
        {
            for (int dy = 0; dy >= -1; dy--)
            {
                for (final Direction d : Direction.Plane.HORIZONTAL)
                {
                    final BlockPos p = mitte.relative(d, r).above(dy);
                    if (level.getBlockState(p).isAir() && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP))
                    {
                        level.setBlock(p, FremdeItems.HONIGVORRAT.get().defaultBlockState()
                                .setValue(fantasyserver.fremde.inhalt.HonigvorratBlock.GROSS, honigbaer()), 3);
                        return p;
                    }
                }
            }
        }
        return null;
    }

    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance schwierigkeit, final MobSpawnType grund,
                                        final SpawnGroupData daten)
    {
        final SpawnGroupData d = super.finalizeSpawn(level, schwierigkeit, grund, daten);
        // Auch per /fremde spawn (zum Testen), nur nicht aus dem Spawn-Ei
        if (grund != MobSpawnType.SPAWN_EGG && schlafSaison().equals(Jahreszeit.aktuell(level.getLevel()))
                && unterDach(level))
        {
            einschlafen();
            if (legtVorrat())
            {
                honigvorratLegen(level.getLevel());
            }
        }
        return d;
    }

    /** Fester Block ueber ihm (Hoehle, nicht Baumkrone): Hoehenkarte, nicht Himmelslicht, das erst verzoegert nachzieht. */
    private boolean unterDach(final ServerLevelAccessor level)
    {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, getBlockX(), getBlockZ()) > getBlockY() + 1;
    }

    @Override
    public void setTarget(final LivingEntity ziel)
    {
        super.setTarget(schlaeft() ? null : ziel);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && schlaeft())
        {
            aufwachen(quelle.getEntity() instanceof LivingEntity l ? l : null, true);
        }
        return getroffen;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (--ortGeprueft <= 0 && level() instanceof ServerLevel sl)
        {
            ortGeprueft = 100;
            bewohnt = Ruhe.bewohnt(Zivilisation.grad(sl, blockPosition()));
        }
        if (!schlaeft())
        {
            return;
        }
        if (tickCount % 100 == 0 && winterendePruefen())
        {
            return;
        }
        if (getRandom().nextInt(140) == 0)
        {
            level().playSound(null, blockPosition(), schnarchSound(), SoundSource.NEUTRAL, 0.8f, 1f);
            if (level() instanceof ServerLevel sl)
            {
                sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 1.0, getZ(), 2, 0.3, 0.1, 0.3, 0.0);
            }
        }
    }

    /**
     * Winter vorbei: Er wacht von selbst auf, ohne Wut. Ohne Jahreszeiten schlaeft er, bis man ihn stoert.
     *
     * @return ob er aufgewacht ist
     */
    public boolean winterendePruefen()
    {
        final String saison = Jahreszeit.aktuell(level());
        if (schlaeft() && saison != null && !schlafSaison().equals(saison))
        {
            aufwachen(null, false);
            return true;
        }
        return false;
    }

    /** Jahreszeit, in der er schlafend im Untergrund spawnt (Aschbaer: Winter). */
    protected String schlafSaison()
    {
        return "winter";
    }

    /** Ob er beim Einschlafen einen Honigvorrat neben sich legt. */
    protected boolean legtVorrat()
    {
        return true;
    }

    protected SoundEvent bruellSound()
    {
        return FremdeSounds.ASCHBAER_BRUELLEN.get();
    }

    protected SoundEvent schnarchSound()
    {
        return FremdeSounds.ASCHBAER_SCHNARCHEN.get();
    }

    /** Ob ein Ort bewohnt ist (zuletzt geprueft, alle 5 Sekunden). */
    protected boolean bewohnt()
    {
        return bewohnt;
    }

    /** Bewohnter Ort sofort neu pruefen (Test). */
    public void ortPruefen()
    {
        ortGeprueft = 0;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Schlaeft", schlaeft());
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        laedt = true;
        super.readAdditionalSaveData(tag);
        laedt = false;
        entityData.set(SCHLAEFT, tag.getBoolean("Schlaeft"));
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return schlaeft() ? null : FremdeSounds.ASCHBAER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.ASCHBAER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.ASCHBAER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (schlaeft())
            {
                return state.setAndContinue(SCHLAF);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_SWING));
        controllers.add(Animationen.ausloeser(this, "bruellen", BRUELLEN));
    }

    /**
     * Haelt ihn im Schlaf still.
     */
    private class SchlafGoal extends Goal
    {
        SchlafGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse()
        {
            return schlaeft();
        }

        @Override
        public void start()
        {
            getNavigation().stop();
        }
    }
}
