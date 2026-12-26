package fantasyserver.fremde.entity;

import fantasyserver.fremde.drache.Lager;
import fantasyserver.fremde.drache.LagerDaten;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.welt.FremdeDaten;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Schuppling (Wildnis, neutral; docs/fremde/12-drachen.md, Abschnitt 4): aufrechte Echsen in Lagern um ein Schuppentotem ({@link Lager}).
 * <ul>
 *     <li>Tauscht Gold, Fisch und Eier ueber das Handelsfenster von Minecraft. Jeder hat drei eigene Angebote, je Spieltag neu gefuellt.</li>
 *     <li>Wer einen angreift oder das Totem abbaut, dem grollt das ganze Lager drei Spieltage lang. Andere Spieler betrifft das nicht.</li>
 *     <li>Der Schild faengt Geschosse von vorn ab.</li>
 * </ul>
 */
public class Schuppling extends NeutralesWesen implements Merchant
{
    public static final double TAUSCH_WEITE = 8.0;
    public static final int VORRAT = 4;
    public static final int ANGEBOTE = 3;

    private static final RawAnimation STICH = RawAnimation.begin().thenPlay("attack.stich");
    private static final RawAnimation NICKEN = RawAnimation.begin().thenPlay("misc.nicken");

    private BlockPos lager;
    private boolean gruender;
    private Player partner;
    private MerchantOffers angebote;
    private long gefuelltAm = -1;
    /** Der Hort, zu dem er gerade eine Karte anbietet. */
    private Long karteZu;
    private final Map<UUID, Long> groll = new HashMap<>();

    public Schuppling(final EntityType<? extends Schuppling> type, final Level level)
    {
        super(type, level);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> p instanceof Player s && grollt(s)));
    }

    // ---------------------------------------------------------------- Lager

    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance lage, final MobSpawnType grund, final SpawnGroupData gruppe)
    {
        gruender = grund == MobSpawnType.EVENT;
        return super.finalizeSpawn(level, lage, grund, gruppe);
    }

    /** Darf er ein Lager errichten? Nur, wer von selbst aufgetaucht ist, nicht aus dem Spawn-Ei. */
    public boolean gruender()
    {
        return gruender;
    }

    public BlockPos lager()
    {
        return lager;
    }

    public void setzeLager(final BlockPos totem)
    {
        lager = totem;
        if (totem == null)
        {
            clearRestriction();
        }
        else
        {
            restrictTo(totem, Lager.REVIER);
        }
    }

    /** Bewohner eines Lagers zaehlen nicht zu den wilden Wesen: Sie nehmen anderen keinen Platz im Spawner weg. */
    @Override
    public boolean wild()
    {
        return lager == null;
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return lager == null;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final ServerLevel sl = (ServerLevel) level();
        if (partner != null)
        {
            if (!partner.isAlive() || distanceToSqr(partner) > TAUSCH_WEITE * TAUSCH_WEITE || getTarget() != null)
            {
                brichTauschAb();
            }
            else
            {
                getNavigation().stop();
                getLookControl().setLookAt(partner, 30f, 30f);
            }
        }
        if (tickCount % 40 != 0)
        {
            return;
        }
        if (lager != null && sl.isLoaded(lager) && !sl.getBlockState(lager).is(FremdeItems.SCHUPPENTOTEM.get()))
        {
            setzeLager(null);
        }
        if (lager == null)
        {
            Lager.einrichten(sl, this);
        }
    }

    // ---------------------------------------------------------------- Groll und Kampf

    private long heute()
    {
        return level() instanceof ServerLevel sl ? FremdeDaten.get(sl.getServer()).spieltag() : 0;
    }

    public void grolle(final UUID wer, final long bis)
    {
        groll.merge(wer, bis, Math::max);
    }

    public boolean grollt(final Player p)
    {
        if (!(level() instanceof ServerLevel sl))
        {
            return false;
        }
        final long heute = heute();
        groll.values().removeIf(bis -> bis <= heute);
        return groll.containsKey(p.getUUID()) || lager != null && LagerDaten.get(sl).grollt(lager, p.getUUID(), heute);
    }

    protected boolean hatSchild()
    {
        return true;
    }

    /** Kommt dieses Geschoss von vorn auf den Schild? */
    public boolean faengtAb(final DamageSource quelle)
    {
        final Vec3 woher = quelle.getSourcePosition();
        return hatSchild() && woher != null && quelle.is(DamageTypeTags.IS_PROJECTILE) && !quelle.is(DamageTypeTags.BYPASSES_SHIELD)
                && woher.subtract(position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, yBodyRot)) > 0.3;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean abgefangen = !level().isClientSide() && faengtAb(quelle);
        if (abgefangen)
        {
            level().playSound(null, blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.NEUTRAL, 0.8f, 0.9f + random.nextFloat() * 0.2f);
        }
        final boolean getroffen = !abgefangen && super.hurt(quelle, menge);
        if ((getroffen || abgefangen) && level() instanceof ServerLevel sl && quelle.getEntity() instanceof Player p)
        {
            Lager.erzuerne(sl, blockPosition(), p);
        }
        return getroffen;
    }

    @Override
    public void die(final DamageSource quelle)
    {
        brichTauschAb();
        super.die(quelle);
    }

    // ---------------------------------------------------------------- Tausch

    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        if (hand != InteractionHand.MAIN_HAND || !isAlive())
        {
            return super.mobInteract(spieler, hand);
        }
        if (!level().isClientSide())
        {
            if (getTarget() != null || grollt(spieler))
            {
                playSound(FremdeSounds.SCHUPPLING_WARNT.get(), 1f, getVoicePitch());
            }
            else if (partner == null)
            {
                setTradingPlayer(spieler);
                fuelleAuf();
                karteAnbieten((ServerLevel) level());
                openTradingScreen(spieler, getDisplayName(), 1);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /** Ein neuer Spieltag fuellt den Vorrat auf. */
    public void fuelleAuf()
    {
        final long heute = heute();
        if (heute != gefuelltAm)
        {
            gefuelltAm = heute;
            getOffers().forEach(MerchantOffer::resetUses);
        }
    }

    /** In Ring 3 und 4 kennt er den Weg zum naechsten bewachten Drachenhort und verkauft eine Karte dorthin. */
    public void karteAnbieten(final ServerLevel sl)
    {
        final BlockPos ziel = fantasyserver.fremde.drache.Drachenhort.fuerKarte(sl, blockPosition());
        final Long neu = ziel == null ? null : ziel.asLong();
        if (java.util.Objects.equals(neu, karteZu))
        {
            return;
        }
        karteZu = neu;
        getOffers().removeIf(o -> o.getResult().is(Items.FILLED_MAP));
        if (ziel != null)
        {
            getOffers().add(fantasyserver.fremde.drache.Drachenhort.karte(sl, ziel));
        }
    }

    public void brichTauschAb()
    {
        final Player p = partner;
        partner = null;
        if (p != null && p.containerMenu instanceof net.minecraft.world.inventory.MerchantMenu)
        {
            p.closeContainer();
        }
    }

    protected static MerchantOffer tausch(final ItemLike gibt, final int anzahl, final ItemLike bekommt, final int menge)
    {
        return new MerchantOffer(new ItemCost(gibt, anzahl), Optional.empty(), new ItemStack(bekommt, menge), VORRAT, 2, 0f);
    }

    /** Woraus jeder seine {@link #ANGEBOTE} Angebote zieht. */
    protected List<MerchantOffer> auswahl()
    {
        return new ArrayList<>(List.of(
                tausch(Items.GOLD_INGOT, 3, FremdeItems.SEGELHAUT, 1),
                tausch(Items.COD, 8, FremdeItems.SEGELHAUT, 1),
                tausch(Items.SALMON, 6, FremdeItems.PANZERPLATTE, 1),
                tausch(Items.GOLD_INGOT, 2, FremdeItems.SCHLINGERSCHUPPE, 1),
                tausch(Items.EGG, 12, Items.SLIME_BALL, 4),
                tausch(Items.EGG, 16, FremdeItems.PANZERPLATTE, 1),
                tausch(Items.TROPICAL_FISH, 3, Items.GOLD_INGOT, 1),
                tausch(Items.GOLD_INGOT, 8, FremdeItems.SALAMANDERHAUT, 1),
                tausch(Items.GOLD_INGOT, 9, FremdeItems.LINDWURMSCHUPPE, 1)));
    }

    protected int anzahlAngebote()
    {
        return ANGEBOTE;
    }

    @Override
    public MerchantOffers getOffers()
    {
        if (angebote == null)
        {
            final List<MerchantOffer> alle = auswahl();
            angebote = new MerchantOffers();
            while (angebote.size() < anzahlAngebote() && !alle.isEmpty())
            {
                // Aeltester: alle Angebote in fester Reihenfolge
                angebote.add(alle.remove(anzahlAngebote() > ANGEBOTE ? 0 : random.nextInt(alle.size())));
            }
        }
        return angebote;
    }

    @Override
    public void overrideOffers(final MerchantOffers neu)
    {
        angebote = neu;
    }

    @Override
    public void setTradingPlayer(final Player spieler)
    {
        partner = spieler;
    }

    @Override
    public Player getTradingPlayer()
    {
        return partner;
    }

    @Override
    public void notifyTrade(final MerchantOffer angebot)
    {
        angebot.increaseUses();
        triggerAnim("ausloeser", "nicken");
        level().addFreshEntity(new ExperienceOrb(level(), getX(), getY() + 0.5, getZ(), angebot.getXp()));
    }

    @Override
    public void notifyTradeUpdated(final ItemStack stapel)
    {
    }

    @Override
    public int getVillagerXp()
    {
        return 0;
    }

    @Override
    public void overrideXp(final int xp)
    {
    }

    @Override
    public boolean showProgressBar()
    {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound()
    {
        return FremdeSounds.SCHUPPLING_JA.get();
    }

    @Override
    public boolean isClientSide()
    {
        return level().isClientSide();
    }

    // ---------------------------------------------------------------- Speichern, Bewegung

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        if (karteZu != null)
        {
            tag.putLong("KarteZu", karteZu);
        }
        tag.putBoolean("Gruender", gruender);
        tag.putLong("GefuelltAm", gefuelltAm);
        if (lager != null)
        {
            tag.put("Lager", NbtUtils.writeBlockPos(lager));
        }
        if (angebote != null)
        {
            MerchantOffers.CODEC.encodeStart(registryAccess().createSerializationContext(NbtOps.INSTANCE), angebote).ifSuccess(t -> tag.put("Angebote", t));
        }
        final ListTag g = new ListTag();
        groll.forEach((wer, bis) -> {
            final CompoundTag e = new CompoundTag();
            e.putUUID("wer", wer);
            e.putLong("bis", bis);
            g.add(e);
        });
        tag.put("Groll", g);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        karteZu = tag.contains("KarteZu") ? tag.getLong("KarteZu") : null;
        gruender = tag.getBoolean("Gruender");
        gefuelltAm = tag.contains("GefuelltAm") ? tag.getLong("GefuelltAm") : -1;
        setzeLager(NbtUtils.readBlockPos(tag, "Lager").orElse(null));
        if (tag.contains("Angebote"))
        {
            MerchantOffers.CODEC.parse(registryAccess().createSerializationContext(NbtOps.INSTANCE), tag.get("Angebote")).ifSuccess(a -> angebote = a);
        }
        groll.clear();
        for (final Tag t : tag.getList("Groll", Tag.TAG_COMPOUND))
        {
            groll.put(((CompoundTag) t).getUUID("wer"), ((CompoundTag) t).getLong("bis"));
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, STICH);
        controllers.add(Animationen.ausloeser(this, "nicken", NICKEN));
    }
}
