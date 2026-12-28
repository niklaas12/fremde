package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.inhalt.Holzspaene;
import fantasyserver.fremde.kryptid.Kryptiden;
import fantasyserver.fremde.welt.Spielzeit;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Ruebezahl (docs/fremde/10-kryptiden.md, Abschnitt 3.7): legendaer, Berge in Ring 4. Startwerte.
 * <ul>
 *     <li>Zieht als Wanderer umher. Durchs Fernrohr sieht man den Riesen (Darstellung, client/FremdeClient).</li>
 *     <li>Brot: Er gibt {@link #LAUB} Blaetter, die am naechsten Spieltag zu Gold werden, jedem einmal je Erscheinen.</li>
 *     <li>Angegriffen waechst er ({@link #GROSS}-fach), schlaegt zu und ruft alle {@link #STURM_PAUSE} Ticks Hagel. Der trifft nur unter
 *     freiem Himmel und kuendigt sich {@link #HAGEL_WARNUNG} Ticks vorher an.</li>
 *     <li>Rote Bete: Wer eine fallen laesst, den beachtet er {@link #ZAEHL_TICKS} Ticks nicht, ausser er schlaegt ihn.</li>
 *     <li>Er stirbt nicht: Besiegt lacht er, laesst Laub da und geht. Hat er {@link #RUHE_TICKS} Ticks keinen Gegner, wird er wieder
 *     zum Wanderer.</li>
 * </ul>
 */
public class Ruebezahl extends NeutralesWesen implements Kryptid, SeltenesWesen, fantasyserver.fremde.fuerst.Bossregeln.Boss
{
    public static final float GROSS = 1.9f;
    public static final double KAMPF = 40.0;
    public static final int RUHE_TICKS = 300;
    public static final int LAUB = 8;
    public static final int BEUTE_LAUB = 24;
    public static final int BEUTE_XP = 150;
    public static final int STURM_PAUSE = 200;
    public static final int STURM_AUSHOLEN = 22;
    public static final int STURM_DAUER = 100;
    public static final int HAGEL_ALLE = 10;
    public static final int HAGEL_WARNUNG = 20;
    public static final double HAGEL_RADIUS = 1.6;
    public static final float HAGEL_ANTEIL = 0.4f;
    public static final double RUEBEN_WEITE = 16.0;
    public static final int ZAEHL_TICKS = 200;
    public static final int RUEBEN_PAUSE = 400;

    private static final EntityDataAccessor<Boolean> RIESE = SynchedEntityData.defineId(Ruebezahl.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ZAEHLT = SynchedEntityData.defineId(Ruebezahl.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation HIEB = RawAnimation.begin().thenPlay("attack.hieb");
    private static final RawAnimation STURM = RawAnimation.begin().thenPlay("attack.sturm");
    private static final RawAnimation GEBEN = RawAnimation.begin().thenPlay("misc.geben");
    private static final RawAnimation LACHEN = RawAnimation.begin().thenPlay("misc.lachen");
    private static final RawAnimation ZAEHLEN = RawAnimation.begin().thenLoop("misc.zaehlen");

    /** Ein angekuendigter Einschlag. */
    private static final class Korn
    {
        private final Vec3 ort;
        private int rest = HAGEL_WARNUNG;

        private Korn(final Vec3 ort)
        {
            this.ort = ort;
        }
    }

    private final Verweilen verweilen = new Verweilen();
    private final Set<UUID> beschenkt = new HashSet<>();
    private final Set<UUID> feinde = new HashSet<>();
    /** Regeln gegen sehr starke Ausruestung. */
    private final fantasyserver.fremde.fuerst.Bossregeln regeln = new fantasyserver.fremde.fuerst.Bossregeln(this);
    private final List<Korn> hagel = new ArrayList<>();
    private int ruhe;
    private int sturmUhr = STURM_PAUSE / 2;
    private int sturm;
    private Vec3 wind = Vec3.ZERO;
    private UUID unbeachtet;
    private int unbeachtetRest;
    private int ruebenPause;
    private ItemEntity ruebe;

    public Ruebezahl(final EntityType<? extends Ruebezahl> type, final Level level)
    {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 300)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 14)
                .add(Attributes.ATTACK_KNOCKBACK, 1.2)
                .add(Attributes.ARMOR, 6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.SAFE_FALL_DISTANCE, 24)
                .add(Attributes.FOLLOW_RANGE, KAMPF);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(RIESE, false);
        builder.define(ZAEHLT, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8)
        {
            @Override
            public boolean canUse()
            {
                return !riese() && super.canUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ---------------------------------------------------------------- Zustand

    public boolean riese()
    {
        return entityData.get(RIESE);
    }

    public boolean zaehlt()
    {
        return entityData.get(ZAEHLT);
    }

    @Override
    public int spurForm()
    {
        return -1;
    }

    @Override
    public boolean fuerstenProfil()
    {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(final double abstandQuadrat)
    {
        return false;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(final Pose pose)
    {
        final EntityDimensions d = super.getDefaultDimensions(pose);
        return riese() ? d.scale(GROSS) : d;
    }

    @Override
    public void onSyncedDataUpdated(final EntityDataAccessor<?> feld)
    {
        super.onSyncedDataUpdated(feld);
        if (RIESE.equals(feld))
        {
            refreshDimensions();
        }
    }

    @Override
    public float getVoicePitch()
    {
        return super.getVoicePitch() * (riese() ? 0.6f : 1f);
    }

    // ---------------------------------------------------------------- Brot und Laub

    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack s = spieler.getItemInHand(hand);
        if (riese() || !s.is(Items.BREAD))
        {
            return super.mobInteract(spieler, hand);
        }
        if (spieler instanceof ServerPlayer sp && beschenke(sp))
        {
            s.consume(1, spieler);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /** Laub gegen Brot, jedem einmal je Erscheinen. */
    public boolean beschenke(final ServerPlayer sp)
    {
        if (!beschenkt.add(sp.getUUID()))
        {
            sp.displayClientMessage(Component.translatable("entity.fremde.ruebezahl.satt").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        getNavigation().stop();
        lookAt(sp, 360f, 360f);
        triggerAnim("ausloeser", "geben");
        final ItemStack laub = laub(LAUB);
        if (!sp.getInventory().add(laub))
        {
            sp.drop(laub, false);
        }
        sp.displayClientMessage(Component.translatable("entity.fremde.ruebezahl.laub").withStyle(ChatFormatting.GOLD), true);
        Kryptiden.erfahren(sp, this, BestiariumWissen.ERFORSCHT);
        return true;
    }

    private ItemStack laub(final int anzahl)
    {
        return Holzspaene.neu(FremdeItems.RUEBEZAHLS_LAUB.get(), Spielzeit.spieltag(level().getServer()), anzahl);
    }

    // ---------------------------------------------------------------- Zorn

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (!(level() instanceof ServerLevel sl) || quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
        {
            return regeln.treffer(() -> super.hurt(quelle, menge));
        }
        final Player p = quelle.getEntity() instanceof Player q && !q.isCreative() ? q : null;
        if (p != null && sl.getDifficulty() == Difficulty.PEACEFUL)
        {
            lache(sl);
            SeltenesWesen.weiterziehen(this);
            return false;
        }
        if (p != null)
        {
            feinde.add(p.getUUID());
        }
        // Den Wanderer faellt niemand mit einem Schlag: Der erste weckt nur den Riesen
        final float zaehlt = p != null && !riese() ? Math.min(menge, 1f) : menge;
        final boolean getroffen = regeln.treffer(() -> super.hurt(quelle, zaehlt));
        if (getroffen && p != null && !isRemoved())
        {
            reize(p);
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- Bossregeln

    @Override
    public fantasyserver.fremde.fuerst.Bossregeln regeln()
    {
        return regeln;
    }

    @Override
    public double gewicht()
    {
        return 0.5;
    }

    @Override
    public boolean kaempftGegen(final Player p)
    {
        return feinde.contains(p.getUUID());
    }

    /** Auch vom Konstruktor der Basis gerufen, dann gibt es die Regeln noch nicht. */
    @Override
    public void setHealth(final float leben)
    {
        if (regeln == null || !regeln.wehrtAb(leben))
        {
            super.setHealth(leben);
        }
    }

    /** Sein Hagel treibt schon alle vor sich her, und wer Rueben wirft, darf stehen bleiben. */
    @Override
    public boolean stehenZaehlt()
    {
        return false;
    }

    /** Der erste Schlag macht ihn zum Riesen, jeder weitere merkt sich den Schlaeger. */
    public void reize(final Player p)
    {
        feinde.add(p.getUUID());
        ruhe = 0;
        if (p.getUUID().equals(unbeachtet))
        {
            ablenkungVorbei();
        }
        if (!riese())
        {
            entityData.set(RIESE, true);
            setHealth(getMaxHealth());
            sturmUhr = STURM_PAUSE / 2;
            final ServerLevel sl = (ServerLevel) level();
            sl.playSound(null, blockPosition(), FremdeSounds.RUEBEZAHL_WACHSEN.get(), SoundSource.HOSTILE, 3f, 1f);
            sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 2, getZ(), 50, 0.8, 1.4, 0.8, 0.05);
            p.displayClientMessage(Component.translatable("entity.fremde.ruebezahl.zorn").withStyle(ChatFormatting.DARK_RED), true);
        }
        if (getTarget() == null)
        {
            setTarget(p);
        }
    }

    /** Gegner in Reichweite, der naechste zuerst: wer ihn geschlagen hat, lebt und nicht gerade unbeachtet ist. */
    public List<Player> gegner()
    {
        final List<Player> r = new ArrayList<>();
        for (final Player p : level().players())
        {
            if (feinde.contains(p.getUUID()) && p.isAlive() && !p.isCreative() && !p.isSpectator() && !p.getUUID().equals(unbeachtet)
                    && p.distanceToSqr(this) <= KAMPF * KAMPF)
            {
                r.add(p);
            }
        }
        r.sort(Comparator.comparingDouble(this::distanceToSqr));
        return r;
    }

    @Override
    public boolean canAttack(final LivingEntity ziel)
    {
        return riese() && !ziel.getUUID().equals(unbeachtet) && super.canAttack(ziel);
    }

    /** Er stirbt nicht: Er lacht, laesst Laub da und geht. */
    @Override
    public void die(final DamageSource quelle)
    {
        if (regeln.wehrtTodAb())
        {
            return;
        }
        if (quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !(level() instanceof ServerLevel sl))
        {
            super.die(quelle);
            return;
        }
        setHealth(1f);
        if (isRemoved())
        {
            return;
        }
        lache(sl);
        // Ohne Gegner (Lava, Sturz) laesst er nichts da
        if (!feinde.isEmpty())
        {
            spawnAtLocation(laub(BEUTE_LAUB), 0.5f);
            ExperienceOrb.award(sl, position(), BEUTE_XP);
        }
        for (final ServerPlayer p : sl.players())
        {
            if (feinde.contains(p.getUUID()) && p.distanceToSqr(this) <= KAMPF * KAMPF)
            {
                p.displayClientMessage(Component.translatable("entity.fremde.ruebezahl.besiegt").withStyle(ChatFormatting.GOLD), true);
                Kryptiden.erfahren(p, this, BestiariumWissen.ERFORSCHT);
            }
        }
        sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 2, getZ(), 80, 1.0, 1.6, 1.0, 0.05);
        SeltenesWesen.weiterziehen(this);
    }

    private void lache(final ServerLevel sl)
    {
        sl.playSound(null, blockPosition(), FremdeSounds.RUEBEZAHL_LACHEN.get(), SoundSource.NEUTRAL, 3f, 1f);
    }

    /** Wieder ein Wanderer, heil und ohne Groll. */
    public void beruhige()
    {
        ablenkungVorbei();
        feinde.clear();
        hagel.clear();
        sturm = 0;
        setTarget(null);
        setHealth(getMaxHealth());
        entityData.set(RIESE, false);
        triggerAnim("ausloeser", "lachen");
        if (level() instanceof ServerLevel sl)
        {
            lache(sl);
        }
    }

    // ---------------------------------------------------------------- Ablauf

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || !isAlive())
        {
            return;
        }
        if (!riese())
        {
            if (verweilen.tick(this))
            {
                SeltenesWesen.weiterziehen(this);
            }
            return;
        }
        regeln.tick(sl);
        hagelTick(sl);
        if (isNoAi())
        {
            return;
        }
        // Mitten im Kampf auf "Friedlich" gestellt: Sonst schluege er weiter zu, ohne zu treffen
        if (sl.getDifficulty() == Difficulty.PEACEFUL)
        {
            beruhige();
            return;
        }
        ablenkung(sl);
        final List<Player> gegner = gegner();
        if (gegner.isEmpty())
        {
            setTarget(null);
            if (unbeachtet == null && ++ruhe >= RUHE_TICKS)
            {
                beruhige();
            }
            return;
        }
        ruhe = 0;
        if (!(getTarget() instanceof Player z) || !gegner.contains(z))
        {
            setTarget(gegner.getFirst());
        }
        sturmTick(sl, gegner);
    }

    private void sturmTick(final ServerLevel sl, final List<Player> gegner)
    {
        if (sturm <= 0)
        {
            if (--sturmUhr <= 0)
            {
                rufeSturm(sl);
            }
            return;
        }
        sturm--;
        if (sturm > STURM_DAUER)
        {
            return;
        }
        for (final Player p : gegner)
        {
            if (sturm % HAGEL_ALLE == 0)
            {
                hagelAuf(sl, p.position());
                hagelAuf(sl, p.position().add((random.nextDouble() - 0.5) * 9, 0, (random.nextDouble() - 0.5) * 9));
            }
            if (sturm % 4 == 0 && sl.canSeeSky(p.blockPosition()))
            {
                sl.sendParticles(ParticleTypes.CLOUD, p.getX() - wind.x * 30, p.getY() + 2, p.getZ() - wind.z * 30, 0, wind.x * 6, 0, wind.z * 6, 1);
                p.push(wind.x, 0, wind.z);
                p.hurtMarked = true;
            }
        }
    }

    /** Holt aus, danach {@link #STURM_DAUER} Ticks Hagel und Wind. */
    public void rufeSturm(final ServerLevel sl)
    {
        sturmUhr = STURM_PAUSE;
        sturm = STURM_AUSHOLEN + STURM_DAUER;
        final double w = random.nextDouble() * Math.PI * 2;
        wind = new Vec3(Math.cos(w) * 0.12, 0, Math.sin(w) * 0.12);
        triggerAnim("ausloeser", "sturm");
        sl.playSound(null, blockPosition(), FremdeSounds.RUEBEZAHL_STURM.get(), SoundSource.HOSTILE, 4f, 1f);
    }

    /** Kuendigt einen Einschlag an. Unter einem Dach geschieht nichts. */
    public boolean hagelAuf(final ServerLevel sl, final Vec3 ort)
    {
        if (!sl.canSeeSky(BlockPos.containing(ort.x, ort.y + 0.5, ort.z)))
        {
            return false;
        }
        hagel.add(new Korn(ort));
        for (int i = 0; i < 12; i++)
        {
            final double w = Math.PI * 2 * i / 12;
            sl.sendParticles(ParticleTypes.SNOWFLAKE, ort.x + Math.cos(w) * HAGEL_RADIUS, ort.y + 0.15, ort.z + Math.sin(w) * HAGEL_RADIUS, 1, 0, 0, 0, 0);
        }
        return true;
    }

    private void hagelTick(final ServerLevel sl)
    {
        final Iterator<Korn> it = hagel.iterator();
        while (it.hasNext())
        {
            final Korn k = it.next();
            k.rest--;
            final Vec3 o = k.ort;
            final BlockParticleOption eis = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());
            if (k.rest > 0)
            {
                sl.sendParticles(eis, o.x, o.y + k.rest * 0.6, o.z, 3, 0.25, 0.25, 0.25, 0);
                continue;
            }
            it.remove();
            sl.sendParticles(eis, o.x, o.y + 0.3, o.z, 30, 0.6, 0.2, 0.6, 0.1);
            sl.playSound(null, BlockPos.containing(o), FremdeSounds.RUEBEZAHL_HAGEL.get(), SoundSource.HOSTILE, 0.8f, 0.9f + random.nextFloat() * 0.2f);
            for (final Player p : gegner())
            {
                final Vec3 d = p.position().subtract(o);
                if (d.horizontalDistance() <= HAGEL_RADIUS && Math.abs(d.y) < 3)
                {
                    p.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * HAGEL_ANTEIL);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Rueben

    private void ablenkung(final ServerLevel sl)
    {
        if (ruebenPause > 0)
        {
            ruebenPause--;
        }
        if (unbeachtet != null)
        {
            if (--unbeachtetRest <= 0 || ruebe == null || !ruebe.isAlive())
            {
                ablenkungVorbei();
                return;
            }
            // Zaehlt nur, wenn ihn kein anderer Gegner beschaeftigt
            final boolean frei = gegner().isEmpty();
            final boolean da = frei && distanceToSqr(ruebe) < 6;
            entityData.set(ZAEHLT, da);
            if (da)
            {
                getNavigation().stop();
                getLookControl().setLookAt(ruebe);
            }
            else if (frei && tickCount % 10 == 0)
            {
                getNavigation().moveTo(ruebe, 1.1);
            }
            return;
        }
        if (ruebenPause > 0 || tickCount % 5 != 0)
        {
            return;
        }
        for (final ItemEntity e : sl.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(RUEBEN_WEITE), e -> e.isAlive() && e.getItem().is(Items.BEETROOT)))
        {
            if (e.getOwner() instanceof Player p && feinde.contains(p.getUUID()))
            {
                lenkeAb(e, p);
                return;
            }
        }
    }

    /** Diese Ruebe muss er zaehlen. Ihren Werfer beachtet er so lange nicht. */
    public void lenkeAb(final ItemEntity item, final Player werfer)
    {
        ruebe = item;
        item.setNeverPickUp();
        unbeachtet = werfer.getUUID();
        unbeachtetRest = ZAEHL_TICKS;
        if (getTarget() == werfer)
        {
            setTarget(null);
        }
        werfer.displayClientMessage(Component.translatable("entity.fremde.ruebezahl.rueben").withStyle(ChatFormatting.GRAY), true);
    }

    private void ablenkungVorbei()
    {
        if (unbeachtet == null)
        {
            return;
        }
        unbeachtet = null;
        ruebenPause = RUEBEN_PAUSE;
        entityData.set(ZAEHLT, false);
        if (ruebe != null)
        {
            ruebe.discard();
            ruebe = null;
        }
    }

    // ---------------------------------------------------------------- Speichern, Darstellung

    /** Geht er mitten im Zaehlen fort, laesst sich die Ruebe wieder aufheben. */
    @Override
    public void remove(final RemovalReason grund)
    {
        if (ruebe != null && ruebe.isAlive())
        {
            ruebe.setDefaultPickUpDelay();
        }
        super.remove(grund);
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        verweilen.speichern(tag);
        final ListTag liste = new ListTag();
        beschenkt.forEach(u -> liste.add(NbtUtils.createUUID(u)));
        tag.put("Beschenkt", liste);
        tag.putBoolean("Riese", riese());
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
        beschenkt.clear();
        tag.getList("Beschenkt", Tag.TAG_INT_ARRAY).forEach(e -> beschenkt.add(NbtUtils.loadUUID(e)));
        // Der Kampf ueberdauert das Entladen nicht: Er kommt als Wanderer zurueck, heil wie nach beruhige()
        if (tag.getBoolean("Riese"))
        {
            setHealth(getMaxHealth());
        }
    }

    @Override
    public void registerControllers(final software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, s -> s.setAndContinue(zaehlt() ? ZAEHLEN : s.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        controllers.add(Animationen.angriff(this, HIEB));
        controllers.add(Animationen.ausloeser(this, "sturm", STURM).triggerableAnim("geben", GEBEN).triggerableAnim("lachen", LACHEN));
    }
}
