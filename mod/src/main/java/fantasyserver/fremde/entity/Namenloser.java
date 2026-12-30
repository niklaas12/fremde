package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Namenloser (Die Verdammnis, feindlich, Schuldtraeger). Hat alles vergessen und leiht sich Stimmen (docs/fremde/16-welle10b-nether.md, Abschnitt 2.4).
 * <ul>
 *     <li>Kommt nur naeher, solange sein Opfer nicht hinsieht. Unter {@link #NAH} Bloecken oder nach {@link #GEDULD} Ticks Anstarren haelt ihn das nicht mehr.</li>
 *     <li>Jeder Griff nimmt Erfahrung. Faellt er, oder geht er, liegt alles wieder da.</li>
 *     <li>Ein beschriftetes Namensschild erloest ihn ({@link #onInteract}): Er verneigt sich und geht.</li>
 * </ul>
 */
public class Namenloser extends Monster implements GeoEntity, FremdWesen
{
    public static final double NAH = 5;
    public static final int GEDULD = 200;
    /** Bis er nach der Verneigung verschwindet (misc.verneigen dauert 3 s). */
    public static final int ABSCHIED = 62;
    public static final int GRIFF = 8;
    public static final double RUFT_WEIT = 36;
    public static final double RUFT_NAH = 9;
    private static final RawAnimation RUFT = RawAnimation.begin().thenPlay("misc.ruf");
    private static final RawAnimation VERNEIGT = RawAnimation.begin().thenPlayAndHold("misc.verneigen");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int angestarrt;
    private int abschied;
    private int geliehen;
    private int ruft = 100;

    public Namenloser(final EntityType<? extends Namenloser> type, final Level level)
    {
        super(type, level);
        xpReward = 12;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 34).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.FOLLOW_RANGE, 28);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new Erstarren(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> !Ziele.bewohnt(p)));
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    // ---------------------------------------------------------------- Angesehen

    /** Blickt dieses Opfer ungefaehr in seine Richtung und sieht ihn? */
    public boolean gesehenVon(final LivingEntity p)
    {
        final Vec3 hin = getEyePosition().subtract(p.getEyePosition());
        return hin.normalize().dot(p.getLookAngle()) > 0.6 && p.hasLineOfSight(this);
    }

    /** Haelt ihn der Blick seines Opfers auf? */
    public boolean gebannt()
    {
        final LivingEntity ziel = getTarget();
        return ziel instanceof Player && getLastHurtByMob() != ziel && angestarrt < GEDULD && distanceToSqr(ziel) > NAH * NAH && gesehenVon(ziel);
    }

    /** Steht still: solange man ihn ansieht, und beim Abschied. */
    private static final class Erstarren extends Goal
    {
        private final Namenloser wer;

        Erstarren(final Namenloser wer)
        {
            this.wer = wer;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return wer.abschied > 0 || wer.gebannt();
        }

        @Override
        public void start()
        {
            wer.getNavigation().stop();
        }
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (abschied > 0)
        {
            getNavigation().stop();
            if (level() instanceof ServerLevel sl && abschied % 6 == 0)
            {
                sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1, getZ(), 2, 0.3, 0.6, 0.3, 0.02);
            }
            if (--abschied == 0)
            {
                gehe();
            }
            return;
        }
        angestarrt = gebannt() ? angestarrt + 1 : getTarget() == null ? 0 : angestarrt;
        if (--ruft <= 0)
        {
            ruft = 160 + random.nextInt(200);
            rufe();
        }
    }

    // ---------------------------------------------------------------- Stimmen

    /** Alle Stimmen, die er gerade benutzen kann. Die eines Mitspielers nur, wenn es wirklich einen gibt, sonst waere sie gleich durchschaut. */
    public List<SoundEvent> stimmen()
    {
        final List<SoundEvent> aus = new ArrayList<>(List.of(SoundEvents.SHEEP_AMBIENT, SoundEvents.VILLAGER_AMBIENT));
        if (level().getServer() != null && level().getServer().getPlayerCount() > 1)
        {
            aus.add(SoundEvents.PLAYER_HURT);
        }
        return aus;
    }

    private void rufe()
    {
        final Player p = level().getNearestPlayer(getX(), getY(), getZ(), RUFT_WEIT, false);
        if (p == null || p.distanceToSqr(this) < RUFT_NAH * RUFT_NAH || gesehenVon(p))
        {
            return;
        }
        final List<SoundEvent> s = stimmen();
        triggerAnim("ausloeser", "ruf");
        // Ein wenig zu tief: Wer genau hinhoert, merkt es
        level().playSound(null, blockPosition(), s.get(random.nextInt(s.size())), SoundSource.NEUTRAL, 1.8f, 0.86f + random.nextFloat() * 0.08f);
    }

    // ---------------------------------------------------------------- Erfahrung

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean ok = abschied <= 0 && super.doHurtTarget(ziel);
        if (ok && ziel instanceof Player p)
        {
            nimm(p);
        }
        return ok;
    }

    /** Nimmt etwas Erfahrung und merkt sie sich. */
    public void nimm(final Player p)
    {
        final int n = Math.min(GRIFF + random.nextInt(5), p.totalExperience);
        if (n > 0)
        {
            p.giveExperiencePoints(-n);
            geliehen += n;
            playSound(FremdeSounds.NAMENLOSER_GRIFF.get(), 1f, 0.8f);
        }
    }

    public int geliehen()
    {
        return geliehen;
    }

    /** Beim Erloesen: ohne eigenes Handeln, das Verschwinden uebernimmt {@link fantasyserver.fremde.fluch.Erloesung}. */
    public void verneige()
    {
        triggerAnim("ausloeser", "verneigen");
        playSound(FremdeSounds.NAMENLOSER_ERINNERN.get(), 1.2f, 1f);
    }

    public void gibZurueck()
    {
        if (geliehen > 0 && level() instanceof ServerLevel sl)
        {
            ExperienceOrb.award(sl, position().add(0, 0.5, 0), geliehen);
            geliehen = 0;
        }
    }

    /** Mit fremder Erfahrung verschwindet er nicht einfach. */
    @Override
    public boolean requiresCustomPersistence()
    {
        return geliehen > 0 || abschied > 0 || super.requiresCustomPersistence();
    }

    @Override
    public void die(final DamageSource quelle)
    {
        super.die(quelle);
        if (dead)
        {
            gibZurueck();
        }
    }

    // ---------------------------------------------------------------- Der Name

    public boolean erinnertSich()
    {
        return abschied > 0;
    }

    /** Bekommt einen Namen: laesst von allen ab, verneigt sich und geht. */
    public void erinnere(final Component name)
    {
        if (abschied > 0 || !isAlive())
        {
            return;
        }
        abschied = ABSCHIED;
        Ziele.vergessen(this);
        getNavigation().stop();
        setCustomName(name);
        setCustomNameVisible(true);
        triggerAnim("ausloeser", "verneigen");
        playSound(FremdeSounds.NAMENLOSER_ERINNERN.get(), 1.2f, 1f);
    }

    private void gehe()
    {
        gibZurueck();
        spawnAtLocation(new ItemStack(FremdeItems.GELIEHENE_STIMME.get()));
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1, getZ(), 24, 0.3, 0.7, 0.3, 0.04);
            sl.playSound(null, blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.NEUTRAL, 1.4f, 0.8f);
        }
        discard();
    }

    /** Vor dem Namensschild von Minecraft: Das wuerde ihn nur umbenennen. */
    public static void onInteract(final PlayerInteractEvent.EntityInteract e)
    {
        final ItemStack stack = e.getItemStack();
        final Component name = stack.get(DataComponents.CUSTOM_NAME);
        if (!(e.getTarget() instanceof Namenloser wer) || !stack.is(Items.NAME_TAG) || name == null || !wer.isAlive())
        {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide()));
        if (!e.getLevel().isClientSide() && !wer.erinnertSich())
        {
            wer.erinnere(name);
            stack.consume(1, e.getEntity());
        }
    }

    @Override
    public boolean isInvulnerableTo(final DamageSource quelle)
    {
        return abschied > 0 && !quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(quelle);
    }

    @Override
    public boolean canAttack(final LivingEntity ziel)
    {
        return abschied <= 0 && super.canAttack(ziel);
    }

    // ---------------------------------------------------------------- Speichern, Klang, Animation

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Geliehen", geliehen);
        tag.putInt("Abschied", abschied);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        geliehen = tag.getInt("Geliehen");
        abschied = tag.getInt("Abschied");
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.stimme(this, "ambient");
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 220;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.stimme(this, "hurt");
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.stimme(this, "death");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_SWING);
        controllers.add(Animationen.ausloeser(this, "ruf", RUFT).triggerableAnim("verneigen", VERNEIGT));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
