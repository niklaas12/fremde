package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.selten.Selten;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Mondhirsch (legendaere Art, Ring 1 und 2, Wald und Altwald, nur nachts bei Vollmond, passiv).
 * <ul>
 *     <li>Sehr scheu: Kommt ein Spieler ohne zu schleichen auf {@link #SCHEU} Bloecke heran, verschwindet er in einem
 *     Lichtschimmer und taucht ein Stueck weiter wieder auf. Bei Treffern springt er mit 50 % Chance weg.</li>
 *     <li>Beruehren (Rechtsklick mit leerer Hand): Mondsegen fuer einen Spieltag (Glueck, Nachtsicht, Wesen der Fremde
 *     greifen nur an, wenn man sie zuerst angreift) und ein Mondsplitter. Pro Spieler einmal je Erscheinen.</li>
 *     <li>Erlegen: Mondgeweih. Die Region faellt auf "Erwacht", und der Mondhirsch kehrt fuer diesen Spieler nie wieder.</li>
 *     <li>Bei Tagesanbruch zieht er weiter, benannt bleibt er.</li>
 * </ul>
 */
public class Mondhirsch extends PathfinderMob implements GeoEntity, SeltenesWesen
{
    public static final double SCHEU = 12;
    private static final RawAnimation SEGNEN = RawAnimation.begin().thenPlay("attack.cast");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Verweilen verweilen = new Verweilen();
    private final Set<UUID> gesegnet = new HashSet<>();
    private int sprungAbklingen;

    public Mondhirsch(final EntityType<? extends Mondhirsch> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /**
     * Wer nicht schleicht, verscheucht ihn.
     */
    public static boolean verscheucht(final Player p)
    {
        return !p.isSpectator() && !p.isCreative() && !p.isShiftKeyDown();
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            // leuchtende Spuren, die nach kurzer Zeit verblassen
            if (tickCount % 3 == 0 && (Math.abs(getX() - xo) > 0.01 || Math.abs(getZ() - zo) > 0.01))
            {
                level().addParticle(ParticleTypes.END_ROD, getX() + (getRandom().nextDouble() - 0.5) * 0.4, getY() + 0.05,
                        getZ() + (getRandom().nextDouble() - 0.5) * 0.4, 0, 0.004, 0);
            }
            if (getRandom().nextInt(6) == 0)
            {
                level().addParticle(ParticleTypes.GLOW, getRandomX(0.6), getY() + getBbHeight() + 0.2, getRandomZ(0.6), 0, 0.01, 0);
            }
            return;
        }
        // Erlegt: Der Koerper springt nicht mehr davon
        if (!isAlive())
        {
            return;
        }
        final ServerLevel level = (ServerLevel) level();
        if (level.isDay() && !hasCustomName() || verweilen.tick(this))
        {
            schimmer(level, blockPosition());
            SeltenesWesen.weiterziehen(this);
            return;
        }
        if (sprungAbklingen > 0)
        {
            sprungAbklingen--;
        }
        else if (tickCount % 5 == 0 && level.getNearestPlayer(getX(), getY(), getZ(), SCHEU, e -> e instanceof Player p && verscheucht(p)) != null)
        {
            springe(level, 16, 28);
        }
    }

    /**
     * Verschwindet und taucht {@code min} bis {@code max} Bloecke weiter wieder auf.
     *
     * @return true, wenn ein Platz gefunden wurde
     */
    public boolean springe(final ServerLevel level, final int min, final int max)
    {
        final BlockPos alt = blockPosition();
        for (int i = 0; i < 16; i++)
        {
            final double winkel = getRandom().nextDouble() * Math.PI * 2;
            final double weite = min + getRandom().nextDouble() * (max - min);
            final BlockPos ziel = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    BlockPos.containing(getX() + Math.cos(winkel) * weite, getY(), getZ() + Math.sin(winkel) * weite));
            if (randomTeleport(ziel.getX() + 0.5, ziel.getY(), ziel.getZ() + 0.5, false))
            {
                schimmer(level, alt);
                schimmer(level, blockPosition());
                sprungAbklingen = 40;
                getNavigation().stop();
                return true;
            }
        }
        return false;
    }

    private void schimmer(final ServerLevel level, final BlockPos pos)
    {
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 25, 0.5, 0.8, 0.5, 0.03);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.2f, 0.7f);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (level() instanceof ServerLevel level && quelle.getEntity() instanceof Player && !quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && getRandom().nextBoolean() && springe(level, 8, 14))
        {
            return false;
        }
        return super.hurt(quelle, menge);
    }

    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        if (hand != InteractionHand.MAIN_HAND || !spieler.getItemInHand(hand).isEmpty())
        {
            return super.mobInteract(spieler, hand);
        }
        if (spieler instanceof ServerPlayer sp)
        {
            segne(sp);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /**
     * Mondsegen und Mondsplitter, pro Spieler einmal je Erscheinen.
     *
     * @return true, wenn der Spieler gesegnet wurde
     */
    public boolean segne(final ServerPlayer spieler)
    {
        if (!gesegnet.add(spieler.getUUID()))
        {
            spieler.displayClientMessage(Component.translatable("entity.fremde.mondhirsch.schon_gesegnet").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        spieler.addEffect(new MobEffectInstance(FremdeEffekte.MONDSEGEN, FremdeEffekte.MONDSEGEN_DAUER, 0), this);
        spieler.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, FremdeEffekte.MONDSEGEN_DAUER, 0), this);
        final ItemStack splitter = new ItemStack(FremdeItems.MONDSPLITTER.get());
        if (!spieler.getInventory().add(splitter))
        {
            spieler.drop(splitter, false);
        }
        // Beruehrt und gesegnet: erforscht (wie gezaehmt)
        Bestiarium.gezaehmt(this, spieler);
        spieler.displayClientMessage(Component.translatable("entity.fremde.mondhirsch.segen").withStyle(ChatFormatting.AQUA), true);
        final ServerLevel level = (ServerLevel) level();
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5, getZ(), 30, 0.6, 0.6, 0.6, 0.02);
        level.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 1.5f, 1.2f);
        triggerAnim("ausloeser", "segnen");
        return true;
    }

    public boolean gesegnet(final UUID spieler)
    {
        return gesegnet.contains(spieler);
    }

    @Override
    public void die(final DamageSource quelle)
    {
        if (!level().isClientSide() && !isRemoved() && !dead && quelle.getEntity() instanceof ServerPlayer spieler)
        {
            Selten.legendeErlegt(spieler.serverLevel(), this, spieler);
        }
        super.die(quelle);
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
        final ListTag liste = new ListTag();
        gesegnet.forEach(u -> liste.add(NbtUtils.createUUID(u)));
        tag.put("Gesegnet", liste);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
        gesegnet.clear();
        tag.getList("Gesegnet", Tag.TAG_INT_ARRAY).forEach(e -> gesegnet.add(NbtUtils.loadUUID(e)));
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return SoundEvents.GOAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return SoundEvents.AMETHYST_BLOCK_BREAK;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, null);
        controllers.add(Animationen.ausloeser(this, "segnen", SEGNEN));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
