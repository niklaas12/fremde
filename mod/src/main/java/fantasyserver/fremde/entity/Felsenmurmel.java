package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Felsenmurmel (verborgene Art, Ring 3, Berge und Bergwiesen, Sommer, tagsueber, passiv, Kleinpelze). Ein murmeltierartiges
 * Wesen, das auf Felsen Wache haelt.
 * <ul>
 *     <li>Scheu: Kommt ein Spieler auf {@link #SCHEU} Bloecke heran, ohne zu schleichen und ohne Suessbeeren in der Hand,
 *     pfeift es und verschwindet in seinem Bau: Es taucht {@link #BAU_MIN} bis {@link #BAU_MAX} Bloecke weiter wieder auf.</li>
 *     <li>Zaehmen mit Suessbeeren (1 zu 3). Zahm folgt es, zieht nie weiter und pfeift, wenn sich ein feindliches Wesen der
 *     Fremde auf {@link #WARN_RADIUS} Bloecke naehert (danach {@link #WARN_PAUSE} Ticks Ruhe). Vanilla-Monster meldet es nicht.</li>
 * </ul>
 */
public class Felsenmurmel extends Begleiter implements SeltenesWesen
{
    public static final double SCHEU = 10;
    public static final int BAU_MIN = 8;
    public static final int BAU_MAX = 16;
    public static final double WARN_RADIUS = 16;
    public static final int WARN_PAUSE = 200;
    private static final RawAnimation PFEIFEN = RawAnimation.begin().thenPlay("misc.pfeifen");

    private final Verweilen verweilen = new Verweilen();
    private int warnPause;
    private int bauAbklingen;

    public Felsenmurmel(final EntityType<? extends Felsenmurmel> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.28);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new PanicGoal(this, 1.8));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, this::zaehmfutter, false));
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.2, 6f, 2f));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    protected boolean zaehmfutter(final ItemStack stack)
    {
        return stack.is(Items.SWEET_BERRIES);
    }

    @Override
    public boolean isFood(final ItemStack stack)
    {
        return false;
    }

    @Override
    public boolean wild()
    {
        return false;
    }

    @Override
    public boolean zahm()
    {
        return isTame();
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner)
    {
        return null;
    }

    /** Wer nicht schleicht und keine Suessbeeren zeigt, verscheucht es. */
    public boolean verscheucht(final Player p)
    {
        return Mondhirsch.verscheucht(p) && !zaehmfutter(p.getMainHandItem()) && !zaehmfutter(p.getOffhandItem());
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final ServerLevel level = (ServerLevel) level();
        if (!isTame())
        {
            if (verweilen.tick(this))
            {
                SeltenesWesen.weiterziehen(this);
                return;
            }
            if (bauAbklingen > 0)
            {
                bauAbklingen--;
            }
            else if (tickCount % 5 == 0
                    && level.getNearestPlayer(getX(), getY(), getZ(), SCHEU, e -> e instanceof Player p && verscheucht(p)) != null)
            {
                inDenBau(level);
            }
            return;
        }
        if (warnPause > 0)
        {
            warnPause--;
        }
        if (tickCount % 20 == 0 && warnPause <= 0 && gefahr() > 0)
        {
            warnen();
        }
    }

    /**
     * Pfeift und verschwindet im Bau: taucht ein Stueck weiter auf festem Boden wieder auf.
     *
     * @return true, wenn ein Platz gefunden wurde
     */
    public boolean inDenBau(final ServerLevel level)
    {
        // Auch ohne freien Platz erst einmal Ruhe, sonst pfiffe es viermal je Sekunde
        bauAbklingen = 60;
        pfeifen();
        final BlockPos alt = blockPosition();
        for (int i = 0; i < 16; i++)
        {
            final double winkel = getRandom().nextDouble() * Math.PI * 2;
            final double weite = BAU_MIN + getRandom().nextDouble() * (BAU_MAX - BAU_MIN);
            final BlockPos ziel = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    BlockPos.containing(getX() + Math.cos(winkel) * weite, getY(), getZ() + Math.sin(winkel) * weite));
            if (randomTeleport(ziel.getX() + 0.5, ziel.getY(), ziel.getZ() + 0.5, false))
            {
                staub(level, alt);
                staub(level, blockPosition());
                getNavigation().stop();
                return true;
            }
        }
        return false;
    }

    private void staub(final ServerLevel level, final BlockPos pos)
    {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(pos.below())),
                pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 20, 0.3, 0.2, 0.3, 0.05);
    }

    private void pfeifen()
    {
        level().playSound(null, blockPosition(), FremdeSounds.FELSENMURMEL_PFIFF.get(), SoundSource.NEUTRAL, 2f, 1f);
        triggerAnim("ausloeser", "pfeifen");
    }

    /**
     * @return Anzahl feindlicher, wilder Wesen der Fremde in {@link #WARN_RADIUS} Bloecken
     */
    public int gefahr()
    {
        // Ist der Besitzer nicht da, ist getOwner() null, und jedes Wesen ohne Ziel gaelte als Angreifer
        final LivingEntity herr = getOwner();
        return level().getEntitiesOfClass(Mob.class, new AABB(blockPosition()).inflate(WARN_RADIUS),
                m -> m.isAlive() && m instanceof FremdWesen w && w.wild() && (Nebeleule.feindlich(m) || herr != null && m.getTarget() == herr)
                        && m.distanceToSqr(this) <= WARN_RADIUS * WARN_RADIUS).size();
    }

    /** Warnpfiff: laut, mit Hinweis an den Besitzer, dann eine Weile Ruhe. */
    public void warnen()
    {
        warnPause = WARN_PAUSE;
        pfeifen();
        final LivingEntity herr = getOwner();
        if (herr instanceof ServerPlayer sp && sp.distanceToSqr(this) < 64 * 64)
        {
            sp.displayClientMessage(Component.translatable("entity.fremde.felsenmurmel.warnung").withStyle(ChatFormatting.GOLD), true);
        }
        if (level() instanceof ServerLevel level)
        {
            level.sendParticles(ParticleTypes.NOTE, getX(), getY() + 1.0, getZ(), 3, 0.2, 0.2, 0.2, 0.5);
        }
    }

    public int warnPause()
    {
        return warnPause;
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
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.FELSENMURMEL_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.FELSENMURMEL_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.FELSENMURMEL_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(bewegung(false));
        controllers.add(Animationen.ausloeser(this, "pfeifen", PFEIFEN));
    }
}
