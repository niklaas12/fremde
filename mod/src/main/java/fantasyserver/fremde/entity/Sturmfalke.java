package fantasyserver.fremde.entity;

import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.Comparator;
import java.util.UUID;

/**
 * Sturmfalke (Tiefe Fremde, neutral, Greifvoegel, docs/fremde/02-wesen.md und 06-flugbann.md). Ein grosser Greifvogel,
 * der an Berghaengen nistet. Er kommt als Paar und baut beim Spawn ein Falkennest mit einem Ei (nie an bewohnten Orten).
 * <ul>
 *     <li>Wild kreist er ueber seinem Nest. Wer dem Nest naeher als {@link #REVIER} Bloecke kommt, Fliegende schon ab
 *     {@link #REVIER_FLUG}, wird im Sturzflug angegriffen. Fliegende verlieren mit dem Treffer den Flug (Flugbann).</li>
 *     <li>Wer das Ei nimmt oder das Nest zerstoert, wird {@link #ZORN_TICKS} Ticks lang verfolgt, auch ausserhalb des Reviers.
 *     Sonst gibt er die Verfolgung auf, sobald der Eindringling {@link #LOSLASSEN} Bloecke vom Nest weg ist. Er greift nur an, wen er
 *     sieht: Wer sich unter Tage oder unter Dach verbirgt, ist vor ihm sicher.</li>
 *     <li>Zaehmen nur ueber das Falkenei ({@link fantasyserver.fremde.inhalt.FalkeneiBlock}): Das Kueken praegt sich auf den
 *     Spieler, der beim Schluepfen am naechsten ist. Zahm kreist er ueber dem Besitzer und markiert als Spaeher feindliche
 *     Wesen im Umkreis von {@link #MARKIER_WEITE} Bloecken mit Leuchten. Er kaempft nicht. Rohes Fleisch heilt ihn.</li>
 *     <li>Drops: Federn.</li>
 * </ul>
 */
public class Sturmfalke extends Begleiter
{
    public static final double REVIER = 12;
    public static final double REVIER_FLUG = 24;
    public static final double LOSLASSEN = 24;
    public static final int ZORN_TICKS = 600;
    public static final double MARKIER_WEITE = 24;
    /** Weissfalke (seltene Art): markiert weiter und auch verborgene Arten; sein Nest traegt ein Weissfalken-Ei. */
    public static final String WEISSFALKE = "weissfalke";
    public static final double MARKIER_WEITE_WEISS = 32;
    public static final int MARKIER_TICKS = 100;
    private static final int PAAR_WEITE = 12;
    private static final double TELEPORT_AB = 40;
    /** So hoch kreist er zahm ueber seinem Besitzer, unter einer Decke tiefer. */
    private static final double KREIS_ZAHM = 7;
    /** So lange (Ticks) greift er weiter an, wenn er sein Ziel nicht mehr sieht. Startwert. */
    private static final int AUSSER_SICHT = 40;

    private BlockPos nest;
    private Vec3 anker;
    private double winkel;
    private int stossPause = 20;
    private UUID zorn;
    private int zornZeit;
    private int ohneSicht;
    private double zahmHoehe = KREIS_ZAHM;

    public Sturmfalke(final EntityType<? extends Sturmfalke> type, final Level level)
    {
        super(type, level);
        moveControl = new Flugsteuerung(this);
        setNoGravity(true);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FLYING_SPEED, 0.9).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        final FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    /** Keine Goals: Flug, Revier und Spaeherdienst steuert {@link #customServerAiStep()}. */
    @Override
    protected void registerGoals()
    {
    }

    @Override
    protected boolean zaehmfutter(final ItemStack stack)
    {
        return false;
    }

    /** Nur aus dem Ei: Ein wilder Sturmfalke laesst sich nicht zaehmen. */
    @Override
    protected boolean zaehmbar()
    {
        return false;
    }

    @Override
    public boolean isFood(final ItemStack stack)
    {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner)
    {
        return null;
    }

    // ---------------------------------------------------------------- Nest

    public BlockPos nest()
    {
        return nest;
    }

    public void setzeNest(final BlockPos pos)
    {
        nest = pos;
        nestWeissMachen();
    }

    public boolean weissfalke()
    {
        return WEISSFALKE.equals(variante());
    }

    @Override
    public void setzeVariante(final String variante)
    {
        super.setzeVariante(variante);
        nestWeissMachen();
    }

    /** Ein Weissfalke macht sein Nest zum Weissfalken-Nest: Das Ei darin schluepft als Weissfalke. */
    private void nestWeissMachen()
    {
        if (!weissfalke() || nest == null || level().isClientSide() || isTame())
        {
            return;
        }
        final BlockState hier = level().getBlockState(nest);
        if (hier.is(FremdeItems.FALKENNEST.get()) && !hier.getValue(fantasyserver.fremde.inhalt.FalkennestBlock.WEISS))
        {
            level().setBlock(nest, hier.setValue(fantasyserver.fremde.inhalt.FalkennestBlock.WEISS, true), 3);
        }
    }

    /**
     * Bezieht das Nest des Partners in der Naehe oder baut ein neues auf festem Boden unter sich (hoechstens 3 Bloecke tiefer).
     * Nie an bewohnten Orten.
     *
     * @return Position des Nests oder null
     */
    public BlockPos nestBeziehen(final ServerLevel level)
    {
        final Sturmfalke partner = level.getEntitiesOfClass(Sturmfalke.class, getBoundingBox().inflate(PAAR_WEITE),
                f -> f != this && !f.isTame() && f.nest != null).stream().findFirst().orElse(null);
        if (partner != null)
        {
            nest = partner.nest;
            nestWeissMachen();
            return nest;
        }
        if (Ruhe.bewohnt(Zivilisation.grad(level, blockPosition())))
        {
            return null;
        }
        for (int dy = 0; dy <= 3; dy++)
        {
            final BlockPos p = blockPosition().below(dy);
            final BlockState hier = level.getBlockState(p);
            if (hier.canBeReplaced() && hier.getFluidState().isEmpty() && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP))
            {
                level.setBlock(p, FremdeItems.FALKENNEST.get().defaultBlockState(), 3);
                nest = p;
                nestWeissMachen();
                return p;
            }
        }
        return null;
    }

    /**
     * Ein Nest wurde gepluendert oder zerstoert: Die wilden Falken dieses Nests verfolgen den Spieler.
     *
     * @return Anzahl wuetender Falken
     */
    public static int nestGestoert(final Level level, final BlockPos pos, final Player spieler)
    {
        if (spieler.isCreative() || spieler.isSpectator())
        {
            return 0;
        }
        int n = 0;
        for (final Sturmfalke f : level.getEntitiesOfClass(Sturmfalke.class, spieler.getBoundingBox().inflate(48),
                f -> !f.isTame() && pos.equals(f.nest)))
        {
            f.zuernen(spieler);
            n++;
        }
        return n;
    }

    private void zuernen(final LivingEntity wer)
    {
        zorn = wer.getUUID();
        zornZeit = ZORN_TICKS;
        setTarget(wer);
    }

    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance schwierigkeit, final MobSpawnType grund,
                                        final SpawnGroupData daten)
    {
        final SpawnGroupData d = super.finalizeSpawn(level, schwierigkeit, grund, daten);
        // Auch per /fremde spawn (zum Testen), nur nicht aus dem Spawn-Ei
        if (grund != MobSpawnType.SPAWN_EGG && grund != MobSpawnType.BREEDING)
        {
            nestBeziehen(level.getLevel());
        }
        return d;
    }

    // ---------------------------------------------------------------- Verhalten

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (stossPause > 0)
        {
            stossPause--;
        }
        if (isTame())
        {
            zahmTick();
            return;
        }
        wildTick();
    }

    private void wildTick()
    {
        setNoGravity(true);
        if (zornZeit > 0 && --zornZeit == 0)
        {
            zorn = null;
        }
        if (nest != null && tickCount % 20 == 0 && level().isLoaded(nest) && !level().getBlockState(nest).is(FremdeItems.FALKENNEST.get()))
        {
            nest = null;
        }
        if (anker == null)
        {
            anker = position();
        }
        final Vec3 mitte = nest != null ? Vec3.atBottomCenterOf(nest) : anker;
        LivingEntity ziel = getTarget();
        if (ziel != null && !behaeltZiel(ziel))
        {
            setTarget(null);
            ziel = null;
        }
        if (ziel == null && tickCount % 10 == 0)
        {
            final Player eindringling = eindringling();
            if (eindringling != null)
            {
                setTarget(eindringling);
                ziel = getTarget();
            }
        }
        if (ziel == null)
        {
            ohneSicht = 0;
            kreisen(mitte, 8, 10, 0.7);
            return;
        }
        // Verborgen (Hoehle, Haus): nicht gegen Boden oder Dach fliegen, sondern ueber dem Nest warten. Im Zorn vergisst er dabei nicht
        ohneSicht = getSensing().hasLineOfSight(ziel) ? 0 : ohneSicht + 1;
        if (ohneSicht > AUSSER_SICHT)
        {
            if (zorn == null)
            {
                setTarget(null);
            }
            kreisen(mitte, 8, 10, 0.7);
            return;
        }
        if (stossPause > 0)
        {
            kreisen(ziel.position(), 6, 6, 1.2);
            return;
        }
        getMoveControl().setWantedPosition(ziel.getX(), ziel.getY(0.6), ziel.getZ(), 1.8);
        if (ohneSicht == 0 && inReichweite(ziel))
        {
            stossen(ziel);
        }
    }

    /** Naechster sichtbarer Spieler im Revier um das Nest (ohne Nest verteidigt er sich nur). */
    private Player eindringling()
    {
        if (nest == null)
        {
            return null;
        }
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(REVIER_FLUG + 16),
                        p -> imRevier(p) && canAttack(p) && getSensing().hasLineOfSight(p)).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /**
     * @return ob der Spieler im Revier ist: naeher als {@link #REVIER} am Nest (hoechstens 16 Bloecke darueber oder
     * darunter), Fliegende naeher als {@link #REVIER_FLUG}
     */
    public boolean imRevier(final Player p)
    {
        if (nest == null || !p.isAlive() || p.isCreative() || p.isSpectator())
        {
            return false;
        }
        final double dx = p.getX() - (nest.getX() + 0.5);
        final double dz = p.getZ() - (nest.getZ() + 0.5);
        final double waagerecht = Math.sqrt(dx * dx + dz * dz);
        if (Flugbann.fliegt(p))
        {
            return waagerecht <= REVIER_FLUG;
        }
        return waagerecht <= REVIER && Math.abs(p.getY() - nest.getY()) <= 16;
    }

    private boolean behaeltZiel(final LivingEntity ziel)
    {
        // canAttack: nicht tot, kreativ oder Zuschauer, keine Spieler auf Friedlich
        if (!canAttack(ziel) || ziel instanceof Player p && p.isCreative())
        {
            return false;
        }
        if (zorn != null && zorn.equals(ziel.getUUID()))
        {
            return distanceToSqr(ziel) < 64 * 64;
        }
        if (nest == null)
        {
            // Ohne Nest gibt es nichts zu verteidigen: Mit dem Zorn endet die Verfolgung
            return false;
        }
        final double dx = ziel.getX() - (nest.getX() + 0.5);
        final double dz = ziel.getZ() - (nest.getZ() + 0.5);
        return dx * dx + dz * dz <= LOSLASSEN * LOSLASSEN;
    }

    private void kreisen(final Vec3 mitte, final double radius, final double hoehe, final double tempo)
    {
        winkel += 0.06;
        getMoveControl().setWantedPosition(mitte.x + Math.cos(winkel) * radius, mitte.y + hoehe, mitte.z + Math.sin(winkel) * radius, tempo);
    }

    public boolean inReichweite(final LivingEntity ziel)
    {
        final double r = getBbWidth() + ziel.getBbWidth() + 0.8;
        return getBoundingBox().inflate(0.4).intersects(ziel.getBoundingBox()) || distanceToSqr(ziel.getX(), ziel.getY(0.5), ziel.getZ()) < r * r;
    }

    /**
     * Ein Stoss aus dem Sturzflug: Schaden, und Fliegende verlieren mit dem Flugbann den Flug. Danach steigt er wieder auf.
     *
     * @return ob getroffen
     */
    public boolean stossen(final LivingEntity ziel)
    {
        stossPause = 40 + getRandom().nextInt(40);
        swing(InteractionHand.MAIN_HAND);
        level().playSound(null, blockPosition(), FremdeSounds.STURMFALKE_STOSS.get(), SoundSource.HOSTILE, 1.2f, 0.9f + getRandom().nextFloat() * 0.2f);
        final boolean fliegt = bannt(ziel);
        final boolean getroffen = doHurtTarget(ziel);
        if (getroffen)
        {
            if (fliegt)
            {
                Flugbann.bannen(ziel);
            }
            setDeltaMovement(getDeltaMovement().scale(-0.4).add(0, 0.6, 0));
        }
        return getroffen;
    }

    /** Ob sein Stoss dieses Ziel mit dem Flugbann trifft: nur Fliegende (06-flugbann.md). */
    public static boolean bannt(final LivingEntity ziel)
    {
        return ziel instanceof Player p && Flugbann.fliegt(p);
    }

    /** Wer ihn angreift, wird verfolgt (gezaehmt wehrt er sich nicht). */
    @Override
    public void setLastHurtByMob(final LivingEntity angreifer)
    {
        super.setLastHurtByMob(angreifer);
        if (!isTame() && angreifer != null && !(angreifer instanceof Player p && (p.isCreative() || p.isSpectator())))
        {
            zuernen(angreifer);
        }
    }

    // ---------------------------------------------------------------- Zahm: Spaeher

    private void zahmTick()
    {
        if (getTarget() != null)
        {
            setTarget(null);
        }
        setInSittingPose(isOrderedToSit());
        if (isOrderedToSit())
        {
            // sitzt: landet und bleibt am Platz
            setNoGravity(false);
            getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
            return;
        }
        setNoGravity(true);
        final LivingEntity herr = getOwner();
        if (herr == null || herr.level() != level() || herr.isSpectator())
        {
            if (anker == null)
            {
                anker = position();
            }
            kreisen(anker, 6, 4, 0.6);
            return;
        }
        if (tickCount % 10 == 0)
        {
            zahmHoehe = freieHoehe(herr);
        }
        if (distanceToSqr(herr) > TELEPORT_AB * TELEPORT_AB && !unableToMoveToOwner())
        {
            nachholen(herr);
        }
        anker = herr.position();
        kreisen(anker, 5, zahmHoehe, 1.0);
        if (!isBaby() && tickCount % 40 == 0)
        {
            markieren(herr);
        }
    }

    /** Freie Hoehe ueber dem Besitzer: In Hoehlen und Haeusern kreist er tiefer, statt gegen die Decke zu druecken. */
    private double freieHoehe(final LivingEntity herr)
    {
        final BlockPos unten = herr.blockPosition();
        for (int dy = 2; dy <= KREIS_ZAHM; dy++)
        {
            final BlockPos p = unten.above(dy);
            if (!level().getBlockState(p).getCollisionShape(level(), p).isEmpty())
            {
                return dy - 1;
            }
        }
        return KREIS_ZAHM;
    }

    /** Holt ihn zum Besitzer: so hoch ueber ihn, wie Platz ist (nie in eine Decke), sonst auf einen freien Platz daneben. */
    private void nachholen(final LivingEntity herr)
    {
        int hoch = 0;
        while (hoch < 6 && level().noCollision(this, getBoundingBox().move(herr.getX() - getX(), herr.getY() + hoch + 1 - getY(), herr.getZ() - getZ())))
        {
            hoch++;
        }
        if (hoch > 0)
        {
            moveTo(herr.getX(), herr.getY() + hoch, herr.getZ(), getYRot(), getXRot());
        }
        else
        {
            tryToTeleportToOwner();
        }
    }

    /**
     * Spaeherdienst: Feindliche Wesen in der Naehe des Besitzers leuchten {@link #MARKIER_TICKS} Ticks lang auf.
     * Kueken markieren noch nicht.
     *
     * @return Anzahl markierter Wesen
     */
    public int markieren(final LivingEntity herr)
    {
        int n = 0;
        final boolean weiss = weissfalke();
        for (final Mob m : level().getEntitiesOfClass(Mob.class, herr.getBoundingBox().inflate(weiss ? MARKIER_WEITE_WEISS : MARKIER_WEITE),
                m -> m.isAlive() && (m instanceof Enemy && !(m instanceof TamableAnimal t && t.isTame()) || weiss && verborgen(m))))
        {
            m.addEffect(new MobEffectInstance(MobEffects.GLOWING, MARKIER_TICKS, 0, false, false), this);
            n++;
        }
        return n;
    }

    /** Eine wilde verborgene Art (keine Legende, nicht zahm). */
    private static boolean verborgen(final Mob m)
    {
        if (!(m instanceof SeltenesWesen s) || s.zahm())
        {
            return false;
        }
        final var def = fantasyserver.fremde.selten.SeltenRegister.vonEntity(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()));
        return def != null && !def.legendaer();
    }

    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (isTame() && isOwnedBy(spieler) && stack.is(ItemTags.MEAT) && getHealth() < getMaxHealth())
        {
            if (!level().isClientSide())
            {
                usePlayerItem(spieler, hand, stack);
                heal(4f);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(spieler, hand);
    }

    // ---------------------------------------------------------------- Speichern, Sounds, Animation

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        if (nest != null)
        {
            tag.putLong("Nest", nest.asLong());
        }
        if (anker != null)
        {
            tag.putLong("Anker", BlockPos.containing(anker).asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        nest = tag.contains("Nest") ? BlockPos.of(tag.getLong("Nest")) : null;
        // Ohne gespeicherten Mittelpunkt kreiste er nach jedem Laden ein Stueck hoeher
        anker = tag.contains("Anker") ? Vec3.atBottomCenterOf(BlockPos.of(tag.getLong("Anker"))) : null;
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
        return FremdeSounds.STURMFALKE_RUF.get();
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.STURMFALKE_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.STURMFALKE_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(bewegung(true));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_STRIKE));
    }

    /** Fuer den Test: verbleibende Zornzeit. */
    public int zornZeit()
    {
        return zornZeit;
    }
}
