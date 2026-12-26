package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Tiefenschleicher (Tiefe Fremde, feindlich, Tiefenwesen). Ein blinder Hoehlenjaeger.
 * <ul>
 *     <li>Er sieht nichts, spuert aber Licht in der Hand: Wer eine Fackel, Laterne, Glutglas oder anderes Licht haelt
 *     (Blockitems mit Leuchtkraft und Tag {@code #fremde:lockendes_licht}), lockt ihn auf {@link #LICHT_RADIUS} Bloecke an.</li>
 *     <li>Ohne Licht hoert er nur, wer ihm auf {@link #HOER_RADIUS} Bloecke nahe kommt und nicht schleicht.</li>
 *     <li>Platzierte Lichter sind ihm gleich. Die Leuchtdruese lockt ihn nicht.</li>
 *     <li>Verliert er die Spur ({@link #VERGESSEN_TICKS} Ticks lang nichts wahrgenommen), gibt er auf.</li>
 *     <li>Drops: Leuchtdruese, ein tragbares Licht, das ihn nicht anlockt.</li>
 * </ul>
 */
public class Tiefenschleicher extends Monster implements GeoEntity, FremdWesen
{
    public static final TagKey<Item> LOCKENDES_LICHT = TagKey.create(Registries.ITEM, Fremde.id("lockendes_licht"));
    public static final double LICHT_RADIUS = 24;
    public static final double HOER_RADIUS = 4;
    public static final int VERGESSEN_TICKS = 60;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int vergessen;

    public Tiefenschleicher(final EntityType<? extends Tiefenschleicher> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.ARMOR, 2).add(Attributes.FOLLOW_RANGE, LICHT_RADIUS);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // blind: kein Sichtkontakt noetig, aber nur wer wahrnehmbar ist
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 5, false, false, p -> wahrnehmbar((Player) p))
        {
            {
                // Licht spuert er auch um die Ecke
                targetConditions = targetConditions.ignoreLineOfSight();
            }
        });
    }

    /** Ob dieser Gegenstand Licht ist, das ihn anlockt. */
    public static boolean lockt(final ItemStack stack)
    {
        if (stack.isEmpty() || stack.is(FremdeItems.LEUCHTDRUESE.get()))
        {
            return false;
        }
        if (stack.is(LOCKENDES_LICHT))
        {
            return true;
        }
        return stack.getItem() instanceof BlockItem b && b.getBlock().defaultBlockState().getLightEmission() > 0;
    }

    /** Ob der Spieler Licht in der Hand haelt. */
    public static boolean traegtLicht(final Player spieler)
    {
        return lockt(spieler.getMainHandItem()) || lockt(spieler.getOffhandItem());
    }

    /** Ob er den Spieler wahrnimmt: Licht in der Hand, oder nah und nicht schleichend. */
    public boolean wahrnehmbar(final Player p)
    {
        if (p.isCreative() || p.isSpectator() || !p.isAlive())
        {
            return false;
        }
        final double abstand = distanceTo(p);
        return traegtLicht(p) && abstand <= LICHT_RADIUS || abstand <= HOER_RADIUS && !p.isShiftKeyDown() || abstand <= 1.5;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final LivingEntity ziel = getTarget();
        if (ziel instanceof Player p)
        {
            if (wahrnehmbar(p) || getLastHurtByMob() == p && tickCount - getLastHurtByMobTimestamp() < VERGESSEN_TICKS)
            {
                vergessen = 0;
            }
            else if (++vergessen >= VERGESSEN_TICKS)
            {
                vergessen = 0;
                Ziele.vergessen(this);
                getNavigation().stop();
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.TIEFENSCHLEICHER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.TIEFENSCHLEICHER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.TIEFENSCHLEICHER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_BITE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
