package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Wanderer der Weite (Das Unbekannte, passiv, gross, Kolosse). Ein riesiges, friedliches Wesen mit einem Rueckenpanzer,
 * auf dem Pflanzen wachsen. Es zieht langsam ueber Ebene und Savanne.
 * <ul>
 *     <li>Sein Koerper ist fest wie ein Boot: Man kann auf ihm stehen. Rechtsklick mit leerer Hand von unten: Man klettert
 *     auf seinen Ruecken. Solange jemand oben steht, bleibt er stehen.</li>
 *     <li>Ernten: Rechtsklick mit leerer Hand auf seinem Ruecken gibt seltene Saaten aus dem Pack
 *     (Loot-Tabelle {@code fremde:gameplay/wanderer_ernte}, Tag {@code #fremde:seltene_saaten}), pro Spieler alle
 *     {@link #ERNTE_PAUSE} Ticks.</li>
 *     <li>Praktisch nicht zu toeten: sehr viel Leben und Ruestung, er heilt sich jede Sekunde um {@link #HEILUNG}.
 *     Getoetet gibt er nichts Besonderes.</li>
 * </ul>
 */
public class Wanderer extends PathfinderMob implements GeoEntity, Variantentraeger
{
    public static final ResourceKey<LootTable> ERNTE = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("gameplay/wanderer_ernte"));
    /** Bluetenwanderer (seltene Art, docs/fremde/03-bestiarium.md, Abschnitt 5d): Blumen und Setzlinge statt Saaten. */
    public static final String BLUETENWANDERER = "bluetenwanderer";
    public static final ResourceKey<LootTable> BLUETEN_ERNTE = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("gameplay/bluetenwanderer_ernte"));
    private static final net.minecraft.network.syncher.EntityDataAccessor<String> VARIANTE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(Wanderer.class, net.minecraft.network.syncher.EntityDataSerializers.STRING);
    public static final int ERNTE_PAUSE = 6000;
    public static final float HEILUNG = 2f;
    /** Bis zu dieser Entfernung (zur Koerperkante) kann man hinaufklettern. */
    public static final double KLETTER_WEITE = 2.5;
    private static final RawAnimation ERNTEN = RawAnimation.begin().thenPlay("misc.ernte");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** Spieler und Spielzeit der letzten Ernte. */
    private final Map<UUID, Long> geerntet = new HashMap<>();

    public Wanderer(final EntityType<? extends Wanderer> type, final Level level)
    {
        super(type, level);
        xpReward = 0;
    }

    @Override
    protected void defineSynchedData(final net.minecraft.network.syncher.SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(VARIANTE, "");
    }

    @Override
    public String variante()
    {
        return entityData.get(VARIANTE);
    }

    @Override
    public void setzeVariante(final String variante)
    {
        entityData.set(VARIANTE, variante == null ? "" : variante);
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable()
    {
        return Varianten.loot(this, super.getDefaultLootTable());
    }

    /** Loot-Tabelle der Ernte: beim Bluetenwanderer Blumen und Setzlinge. */
    public ResourceKey<LootTable> ernteTabelle()
    {
        return BLUETENWANDERER.equals(variante()) ? BLUETEN_ERNTE : ERNTE;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 1000).add(Attributes.ARMOR, 20).add(Attributes.ARMOR_TOUGHNESS, 12)
                .add(Attributes.MOVEMENT_SPEED, 0.1).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.STEP_HEIGHT, 2.1);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0, 0.002f)
        {
            @Override
            public boolean canUse()
            {
                return !traegtSpieler() && super.canUse();
            }

            @Override
            public boolean canContinueToUse()
            {
                return !traegtSpieler() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ---------------------------------------------------------------- Fester Koerper und Ruecken

    @Override
    public boolean canBeCollidedWith()
    {
        return isAlive();
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    protected void pushEntities()
    {
    }

    /** Steht der Spieler auf seinem Ruecken? */
    public boolean aufDemRuecken(final Player spieler)
    {
        final AABB box = getBoundingBox();
        return spieler.getY() >= box.maxY - 0.3 && spieler.getY() <= box.maxY + 1.0
                && spieler.getX() > box.minX - 0.3 && spieler.getX() < box.maxX + 0.3
                && spieler.getZ() > box.minZ - 0.3 && spieler.getZ() < box.maxZ + 0.3;
    }

    /** Ob gerade ein Spieler auf seinem Ruecken steht (dann bleibt er stehen). */
    public boolean traegtSpieler()
    {
        final AABB oben = getBoundingBox().inflate(0.3, 0, 0.3).setMinY(getBoundingBox().maxY - 0.3).setMaxY(getBoundingBox().maxY + 1.0);
        return !level().getEntitiesOfClass(Player.class, oben, p -> !p.isSpectator() && aufDemRuecken(p)).isEmpty();
    }

    /**
     * Klettert auf seinen Ruecken: von unten, hoechstens {@link #KLETTER_WEITE} Bloecke von seiner Flanke entfernt, und nur, wenn oben
     * Platz ist (nicht in eine Baumkrone oder Decke hinein).
     *
     * @return ob der Spieler oben ist
     */
    public boolean hinaufklettern(final Player spieler)
    {
        if (aufDemRuecken(spieler) || getBoundingBox().inflate(KLETTER_WEITE).distanceToSqr(spieler.position()) > 0)
        {
            return false;
        }
        final double oben = getBoundingBox().maxY + 0.05;
        if (!level().noCollision(spieler, spieler.getDimensions(spieler.getPose()).makeBoundingBox(getX(), oben, getZ())))
        {
            return false;
        }
        getNavigation().stop();
        spieler.teleportTo(getX(), oben, getZ());
        spieler.resetFallDistance();
        level().playSound(null, blockPosition(), SoundEvents.LADDER_STEP, SoundSource.PLAYERS, 1f, 0.8f);
        return true;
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
            if (aufDemRuecken(sp))
            {
                ernten(sp);
            }
            else
            {
                hinaufklettern(sp);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    // ---------------------------------------------------------------- Ernte

    /**
     * Erntet auf seinem Ruecken seltene Saaten, pro Spieler alle {@link #ERNTE_PAUSE} Ticks. Zaehlt im Bestiarium als erforscht.
     *
     * @return die Gegenstaende, leer bei Wartezeit
     */
    public List<ItemStack> ernten(final ServerPlayer spieler)
    {
        final long jetzt = level().getGameTime();
        final Long zuletzt = geerntet.get(spieler.getUUID());
        if (zuletzt != null && jetzt - zuletzt < ERNTE_PAUSE)
        {
            spieler.displayClientMessage(Component.translatable("entity.fremde.wanderer.abgeerntet").withStyle(ChatFormatting.GRAY), true);
            return List.of();
        }
        geerntet.put(spieler.getUUID(), jetzt);
        final ServerLevel level = (ServerLevel) level();
        final LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, position())
                .withParameter(LootContextParams.THIS_ENTITY, this).create(LootContextParamSets.GIFT);
        final List<ItemStack> ernte = level.getServer().reloadableRegistries().getLootTable(ernteTabelle()).getRandomItems(params);
        for (final ItemStack stack : ernte)
        {
            if (!spieler.getInventory().add(stack.copy()))
            {
                spieler.drop(stack.copy(), false);
            }
        }
        Bestiarium.gezaehmt(this, spieler);
        spieler.displayClientMessage(Component.translatable("entity.fremde.wanderer.geerntet").withStyle(ChatFormatting.GREEN), true);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spieler.getX(), spieler.getY() + 0.3, spieler.getZ(), 12, 0.6, 0.2, 0.6, 0.02);
        level.playSound(null, spieler.blockPosition(), FremdeSounds.WANDERER_ERNTE.get(), SoundSource.NEUTRAL, 1f, 1f);
        triggerAnim("ausloeser", "ernte");
        return ernte;
    }

    // ---------------------------------------------------------------- Leben

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            if (getRandom().nextInt(12) == 0)
            {
                level().addParticle(ParticleTypes.FALLING_SPORE_BLOSSOM, getRandomX(0.9), getY() + getBbHeight(), getRandomZ(0.9), 0, 0, 0);
            }
            return;
        }
        if (tickCount % 20 == 0 && getHealth() < getMaxHealth())
        {
            heal(HEILUNG);
        }
        if (traegtSpieler())
        {
            getNavigation().stop();
        }
    }

    @Override
    protected void playStepSound(final net.minecraft.core.BlockPos pos, final BlockState block)
    {
        playSound(FremdeSounds.WANDERER_SCHRITT.get(), 0.8f, 0.6f);
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putString("Variante", variante());
        final ListTag liste = new ListTag();
        geerntet.forEach((u, t) -> {
            final CompoundTag e = new CompoundTag();
            e.putUUID("Spieler", u);
            e.putLong("Zeit", t);
            liste.add(e);
        });
        tag.put("Geerntet", liste);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        setzeVariante(tag.getString("Variante"));
        geerntet.clear();
        for (final Tag e : tag.getList("Geerntet", Tag.TAG_COMPOUND))
        {
            final CompoundTag c = (CompoundTag) e;
            geerntet.put(c.getUUID("Spieler"), c.getLong("Zeit"));
        }
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.WANDERER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.WANDERER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.WANDERER_TOD.get();
    }

    @Override
    protected float getSoundVolume()
    {
        return 2f;
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 240;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, null);
        controllers.add(Animationen.ausloeser(this, "ernte", ERNTEN));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
