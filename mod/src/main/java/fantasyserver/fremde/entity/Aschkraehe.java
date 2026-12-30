package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.inhalt.VogelscheucheBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Aschkraehe (Grenzland, neutral, Schwarm). Greift man eine an, greift der ganze Schwarm an.
 * <ul>
 *     <li>Wild: pluendert reife Felder, auch in Zivilisation, aber nicht bei einer Vogelscheuche (die Pflanze faellt um einige Stufen zurueck, kein Drop) und
 *     sammelt liegende Gegenstaende ein, die sie beim Tod fallen laesst.</li>
 *     <li>Zaehmen: mit Samen fuettern (1 zu 4). Zahm folgt sie ihrem Besitzer, greift ihn nie an, sammelt Gegenstaende und
 *     bringt ab und zu Kleinkram mit (Loot-Tabelle fremde:gameplay/kraehen_mitbringsel).</li>
 * </ul>
 */
public class Aschkraehe extends NeutralesWesen
{
    public static final ResourceKey<LootTable> MITBRINGSEL = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("gameplay/kraehen_mitbringsel"));
    /** Weisse Kraehe (seltene Variante): bringt doppelt so oft etwas mit, und oefter Wertvolles. */
    public static final ResourceKey<LootTable> MITBRINGSEL_WEISS = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("gameplay/kraehen_mitbringsel_weiss"));
    public static final String WEISSE_KRAEHE = "weisse_kraehe";
    public static final int ZURUECKSETZEN = 3;
    public static final double SCHEU = 5.0;
    private static final double AUFGESCHEUCHT_WEITE = 10.0;
    private static final int MITBRINGSEL_MIN = 6000;
    private static final int MITBRINGSEL_ZUFALL = 6000;
    /** So lange versucht sie, einen Gegenstand oder eine Feldfrucht zu erreichen. */
    private static final int GEDULD = 200;
    private static final byte EREIGNIS_ZAHM = 7;
    private static final byte EREIGNIS_SCHEU = 6;

    private UUID besitzer;
    private ItemStack schnabel = ItemStack.EMPTY;
    private int mitbringsel = MITBRINGSEL_MIN;

    public Aschkraehe(final EntityType<? extends Aschkraehe> type, final Level level)
    {
        super(type, level);
        moveControl = new Vogelflug.Steuerung(this);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FLYING_SPEED, 0.5).add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        final FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        targetSelector.removeAllGoals(g -> g instanceof HurtByTargetGoal);
        targetSelector.addGoal(1, new HurtByTargetGoal(this)
        {
            /** Der wilde Schwarm ruft nur Wilde, eine Zahme nur die desselben Besitzers: Zahme ziehen nicht mit gegen andere Spieler. */
            @Override
            protected void alertOther(final Mob andere, final LivingEntity angreifer)
            {
                if (andere instanceof Aschkraehe k && Objects.equals(k.besitzer, besitzer))
                {
                    super.alertOther(andere, angreifer);
                }
            }
        }.setAlertOthers());
        goalSelector.addGoal(3, new FolgenGoal());
        goalSelector.addGoal(4, new SammelnGoal());
        goalSelector.addGoal(4, new PluendernGoal());
        goalSelector.addGoal(3, new Vogelflug.Davonfliegen(this, AUFGESCHEUCHT_WEITE, this::scheucher));
        goalSelector.addGoal(5, new Vogelflug.Umherfliegen(this, 0.35, () -> !level().isDay()));
    }

    /** Wer die wilde Kraehe aufscheucht: Spieler, die in {@link #SCHEU} Bloecken an ihr vorbeirennen, ausser mit Samen in der Hand. */
    public Player scheucher()
    {
        return zahm() ? null : level().getNearestPlayer(getX(), getY(), getZ(), SCHEU, e -> e instanceof Player p && !p.isSpectator() && p.isSprinting()
                && !istSamen(p.getMainHandItem()) && !istSamen(p.getOffhandItem()));
    }

    // ---------------------------------------------------------------- Zaehmen

    public UUID besitzer()
    {
        return besitzer;
    }

    public boolean zahm()
    {
        return besitzer != null;
    }

    @Override
    public boolean wild()
    {
        return !zahm();
    }

    public Player besitzerSpieler()
    {
        return besitzer == null ? null : level().getPlayerByUUID(besitzer);
    }

    public static boolean istSamen(final ItemStack stack)
    {
        return stack.is(Items.WHEAT_SEEDS) || stack.is(Items.BEETROOT_SEEDS) || stack.is(Items.MELON_SEEDS) || stack.is(Items.PUMPKIN_SEEDS)
                || stack.is(Items.TORCHFLOWER_SEEDS) || stack.is(ItemTags.VILLAGER_PLANTABLE_SEEDS);
    }

    @Override
    protected InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (!zahm() && istSamen(stack) && getTarget() == null)
        {
            if (!level().isClientSide())
            {
                if (!spieler.getAbilities().instabuild)
                {
                    stack.shrink(1);
                }
                zaehmversuch(spieler, getRandom().nextInt(4) == 0);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (zahm() && spieler.getUUID().equals(besitzer) && stack.isEmpty() && !schnabel.isEmpty())
        {
            if (!level().isClientSide())
            {
                spieler.getInventory().placeItemBackInInventory(schnabel);
                schnabel = ItemStack.EMPTY;
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(spieler, hand);
    }

    /** Erloest: gehoert dem Retter, auch wenn er gerade nicht da ist. */
    public void gehoere(final UUID wem)
    {
        besitzer = wem;
        setPersistenceRequired();
    }

    public void zaehmversuch(final Player spieler, final boolean erfolg)
    {
        if (erfolg)
        {
            besitzer = spieler.getUUID();
            Ziele.vergessen(this);
            setPersistenceRequired();
            fantasyserver.fremde.bestiarium.Bestiarium.gezaehmt(this, spieler);
        }
        level().broadcastEntityEvent(this, erfolg ? EREIGNIS_ZAHM : EREIGNIS_SCHEU);
    }

    @Override
    public void handleEntityEvent(final byte ereignis)
    {
        if (ereignis == EREIGNIS_ZAHM || ereignis == EREIGNIS_SCHEU)
        {
            final ParticleOptions art = ereignis == EREIGNIS_ZAHM ? ParticleTypes.HEART : ParticleTypes.SMOKE;
            for (int i = 0; i < 7; i++)
            {
                level().addParticle(art, getRandomX(1.0), getRandomY() + 0.3, getRandomZ(1.0), 0, 0.02, 0);
            }
            return;
        }
        super.handleEntityEvent(ereignis);
    }

    @Override
    public boolean isAlliedTo(final Entity anderes)
    {
        return zahm() && anderes.getUUID().equals(besitzer) || super.isAlliedTo(anderes);
    }

    @Override
    public boolean canAttack(final LivingEntity ziel)
    {
        return !(zahm() && ziel.getUUID().equals(besitzer)) && super.canAttack(ziel);
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return !zahm() && schnabel.isEmpty();
    }

    // ---------------------------------------------------------------- Schnabel

    public ItemStack schnabel()
    {
        return schnabel;
    }

    public boolean nimm(final ItemEntity item)
    {
        if (!schnabel.isEmpty() || item.isRemoved() || !sammelt(item.getItem()))
        {
            return false;
        }
        schnabel = item.getItem().copy();
        item.discard();
        level().playSound(null, blockPosition(), FremdeSounds.KRAEHE_PICKEN.get(), SoundSource.NEUTRAL, 0.6f, 1.2f);
        return true;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (!zahm())
        {
            return;
        }
        final Player herr = besitzerSpieler();
        if (herr == null || !herr.isAlive() || herr.isSpectator())
        {
            return;
        }
        if (schnabel.isEmpty() && --mitbringsel <= 0)
        {
            mitbringsel = (MITBRINGSEL_MIN + getRandom().nextInt(MITBRINGSEL_ZUFALL)) / (WEISSE_KRAEHE.equals(variante()) ? 2 : 1);
            if (distanceToSqr(herr) < 24 * 24)
            {
                schnabel = mitbringselWuerfeln((ServerLevel) level());
            }
        }
        if (!schnabel.isEmpty() && distanceToSqr(herr) < 3 * 3)
        {
            abgeben(herr);
        }
    }

    public ItemStack mitbringselWuerfeln(final ServerLevel level)
    {
        final LootTable tabelle = level.getServer().reloadableRegistries().getLootTable(mitbringselTabelle());
        final LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, position())
                .withParameter(LootContextParams.THIS_ENTITY, this).create(LootContextParamSets.GIFT);
        final List<ItemStack> beute = tabelle.getRandomItems(params);
        return beute.isEmpty() ? ItemStack.EMPTY : beute.get(0);
    }

    /** Loot-Tabelle der Mitbringsel (Glanzelster: Glaenzendes). */
    protected ResourceKey<LootTable> mitbringselTabelle()
    {
        return WEISSE_KRAEHE.equals(variante()) ? MITBRINGSEL_WEISS : MITBRINGSEL;
    }

    /** Pluendert wild reife Felder (Glanzelster nicht). */
    protected boolean pluendert()
    {
        return true;
    }

    /** Pluendert sie, und erlaubt es die Spielregel mobGriefing? */
    public boolean darfPluendern()
    {
        return pluendert() && net.neoforged.neoforge.event.EventHooks.canEntityGrief(level(), this);
    }

    /** Hebt diesen Gegenstand vom Boden auf (Glanzelster: nur Glaenzendes). */
    public boolean sammelt(final ItemStack stack)
    {
        return true;
    }

    /**
     * Legt den Inhalt des Schnabels vor dem Besitzer ab.
     */
    public void abgeben(final Player herr)
    {
        final ItemEntity item = new ItemEntity(level(), herr.getX(), herr.getY() + 0.5, herr.getZ(), schnabel);
        item.setNoPickUpDelay();
        // Ist sein Inventar voll, bleibt es liegen: Sonst hoebe sie es gleich wieder auf und braechte es endlos
        item.setThrower(this);
        level().addFreshEntity(item);
        schnabel = ItemStack.EMPTY;
        level().playSound(null, blockPosition(), FremdeSounds.KRAEHE_RUF.get(), SoundSource.NEUTRAL, 0.8f, 1.3f);
    }

    @Override
    protected void dropCustomDeathLoot(final ServerLevel level, final DamageSource quelle, final boolean vonSpieler)
    {
        super.dropCustomDeathLoot(level, quelle, vonSpieler);
        if (!schnabel.isEmpty())
        {
            spawnAtLocation(schnabel);
            schnabel = ItemStack.EMPTY;
        }
    }

    // ---------------------------------------------------------------- Pluendern

    /**
     * Darf die Kraehe an dieser Stelle pluendern? Nur reife Feldfruechte, auch in Zivilisation, aber nicht im Umkreis einer Vogelscheuche.
     */
    public static boolean pluenderbar(final ServerLevel level, final BlockPos pos)
    {
        final BlockState s = level.getBlockState(pos);
        return s.getBlock() instanceof CropBlock crop && crop.isMaxAge(s) && !VogelscheucheBlock.schuetzt(level, pos);
    }

    /**
     * Frisst an der Pflanze: Sie faellt um {@link #ZURUECKSETZEN} Stufen zurueck. Nichts wird zerstoert, nichts faellt heraus.
     */
    public static void pluendere(final ServerLevel level, final BlockPos pos)
    {
        final BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof CropBlock crop)
        {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12,
                    0.3, 0.2, 0.3, 0.05);
            level.setBlock(pos, crop.getStateForAge(Math.max(0, crop.getAge(s) - ZURUECKSETZEN)), 2);
        }
    }

    // ---------------------------------------------------------------- Sounds, Speichern, Animation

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
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.KRAEHE_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.KRAEHE_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.KRAEHE_TOD.get();
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        if (besitzer != null)
        {
            tag.putUUID("Besitzer", besitzer);
        }
        if (!schnabel.isEmpty())
        {
            tag.put("Schnabel", schnabel.save(registryAccess()));
        }
        tag.putInt("Mitbringsel", mitbringsel);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        besitzer = tag.hasUUID("Besitzer") ? tag.getUUID("Besitzer") : null;
        schnabel = tag.contains("Schnabel") ? ItemStack.parse(registryAccess(), tag.getCompound("Schnabel")).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY;
        mitbringsel = tag.contains("Mitbringsel") ? tag.getInt("Mitbringsel") : MITBRINGSEL_MIN;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.fliegenLaufen(this));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
    }

    // ---------------------------------------------------------------- Ziele

    /**
     * Zahm: bleibt beim Besitzer. Ab 6 Bloecken fliegt sie hinterher, ab 24 springt sie zu ihm. Angeleint oder im Boot bleibt sie dort.
     */
    private class FolgenGoal extends Goal
    {
        private Player herr;
        private int neuerWeg;

        FolgenGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        /** Auch waehrend des Folgens pruefen: Nach einem Dimensionswechsel laegen seine Koordinaten sonst irgendwo in dieser Welt. */
        private boolean kannFolgen()
        {
            return herr != null && herr.isAlive() && !herr.isSpectator() && herr.level() == level() && getTarget() == null
                    && !isPassenger() && !mayBeLeashed();
        }

        @Override
        public boolean canUse()
        {
            herr = besitzerSpieler();
            return kannFolgen() && (distanceToSqr(herr) > 6 * 6 || !schnabel.isEmpty() && distanceToSqr(herr) > 2 * 2);
        }

        @Override
        public boolean canContinueToUse()
        {
            return kannFolgen() && distanceToSqr(herr) > (schnabel.isEmpty() ? 3 * 3 : 2 * 2);
        }

        @Override
        public void start()
        {
            neuerWeg = 0;
        }

        @Override
        public void tick()
        {
            if (distanceToSqr(herr) > 24 * 24)
            {
                // Auf Kopfhoehe, im niedrigen Gang (kriechend, schwimmend) zu seinen Fuessen statt in die Decke
                final boolean frei = level().noCollision(Aschkraehe.this,
                        getBoundingBox().move(herr.getX() - getX(), herr.getY() + 1.5 - getY(), herr.getZ() - getZ()));
                moveTo(herr.getX(), herr.getY() + (frei ? 1.5 : 0), herr.getZ(), getYRot(), getXRot());
                getNavigation().stop();
            }
            else if (--neuerWeg <= 0)
            {
                neuerWeg = adjustedTickDelay(10);
                getNavigation().moveTo(herr.getX(), herr.getY() + 1.5, herr.getZ(), 1.2);
            }
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
        }
    }

    /**
     * Fliegt zu einem liegenden Gegenstand in 8 Bloecken und nimmt ihn in den Schnabel. Kommt sie nicht heran (hinter Glas), laesst sie ihn
     * nach {@link #GEDULD} Ticks liegen.
     */
    private class SammelnGoal extends Goal
    {
        private final Set<Integer> unerreichbar = new HashSet<>();
        private ItemEntity ziel;
        private int suche;
        private int neuerWeg;
        private int geduld;

        SammelnGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            if (!schnabel.isEmpty() || getTarget() != null || --suche > 0)
            {
                return false;
            }
            suche = reducedTickDelay(20);
            final List<ItemEntity> items = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(8),
                    i -> i.isAlive() && !i.getItem().isEmpty() && !i.hasPickUpDelay() && sammelt(i.getItem()) && !unerreichbar.contains(i.getId())
                            && !(i.getOwner() instanceof Aschkraehe));
            ziel = items.stream().min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b))).orElse(null);
            return ziel != null;
        }

        @Override
        public boolean canContinueToUse()
        {
            return ziel != null && ziel.isAlive() && schnabel.isEmpty() && getTarget() == null && geduld > 0;
        }

        @Override
        public void start()
        {
            neuerWeg = 0;
            geduld = adjustedTickDelay(GEDULD);
        }

        @Override
        public void tick()
        {
            geduld--;
            if (distanceToSqr(ziel) < 2.0 && getSensing().hasLineOfSight(ziel))
            {
                nimm(ziel);
                ziel = null;
            }
            else if (--neuerWeg <= 0)
            {
                neuerWeg = adjustedTickDelay(10);
                getNavigation().moveTo(ziel.getX(), ziel.getY() + 0.3, ziel.getZ(), 1.1);
            }
        }

        @Override
        public void stop()
        {
            if (ziel != null && ziel.isAlive() && geduld <= 0)
            {
                if (unerreichbar.size() >= 64)
                {
                    unerreichbar.clear();
                }
                unerreichbar.add(ziel.getId());
            }
            ziel = null;
            getNavigation().stop();
        }
    }

    /**
     * Wild und tagsueber: sucht alle paar Sekunden eine reife Feldfrucht in 10 Bloecken, pickt 2 Sekunden daran und zieht weiter. Kommt sie
     * nicht heran (Gewaechshaus), laesst sie nach {@link #GEDULD} Ticks davon ab.
     */
    private class PluendernGoal extends Goal
    {
        private BlockPos ziel;
        private int picken;
        private int neuerWeg;
        private int geduld;

        PluendernGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            if (zahm() || getTarget() != null || !level().isDay() || getRandom().nextInt(100) != 0 || !darfPluendern())
            {
                return false;
            }
            final ServerLevel level = (ServerLevel) level();
            final BlockPos mitte = blockPosition();
            for (int i = 0; i < 40; i++)
            {
                final BlockPos p = mitte.offset(getRandom().nextInt(21) - 10, getRandom().nextInt(9) - 6, getRandom().nextInt(21) - 10);
                if (pluenderbar(level, p))
                {
                    ziel = p;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse()
        {
            return ziel != null && picken > 0 && geduld > 0 && getTarget() == null && darfPluendern() && pluenderbar((ServerLevel) level(), ziel);
        }

        @Override
        public void start()
        {
            picken = 40;
            neuerWeg = 0;
            geduld = GEDULD;
        }

        /** Sonst dauerte das Picken doppelt so lange. */
        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            getLookControl().setLookAt(ziel.getX() + 0.5, ziel.getY() + 0.3, ziel.getZ() + 0.5);
            if (distanceToSqr(ziel.getX() + 0.5, ziel.getY() + 0.5, ziel.getZ() + 0.5) > 2.0)
            {
                geduld--;
                if (--neuerWeg <= 0)
                {
                    neuerWeg = 10;
                    getNavigation().moveTo(ziel.getX() + 0.5, ziel.getY() + 0.6, ziel.getZ() + 0.5, 0, 1.0);
                }
                return;
            }
            getNavigation().stop();
            if (picken % 10 == 0)
            {
                level().playSound(null, ziel, FremdeSounds.KRAEHE_PICKEN.get(), SoundSource.NEUTRAL, 0.5f, 1f);
            }
            if (--picken == 0)
            {
                pluendere((ServerLevel) level(), ziel);
            }
        }

        @Override
        public void stop()
        {
            ziel = null;
            getNavigation().stop();
        }
    }
}
