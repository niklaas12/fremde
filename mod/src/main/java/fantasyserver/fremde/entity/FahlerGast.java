package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.EnumSet;

/**
 * Fahler Gast (Jenseitiger, neutral, Hof von Karkosa), docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 5.2.
 * <ul>
 *     <li>Folgt dem naechsten Spieler in etwa {@link #ABSTAND} Bloecken und verbeugt sich alle {@link #VERBEUGUNG_ALLE} Ticks.</li>
 *     <li>Wer sich waehrend der Verbeugung ebenfalls verbeugt (Schleichen, Blick auf ihn), dem nickt er zu und verschwindet. Das
 *     zaehlt im Bestiarium als beobachtet, und er laesst eine {@link fantasyserver.fremde.inhalt.Einladung} da.</li>
 *     <li>Wer ihn angreift, den greift er an. Er ruft keine weiteren Gaeste.</li>
 *     <li>Entrueckung I in {@link #AURA} Bloecken. Ist er nachts eingebrochen, geht er bei Tagesanbruch.</li>
 * </ul>
 */
public class FahlerGast extends NeutralesWesen implements Enemy, Jenseitiges
{
    public static final double ABSTAND = 20;
    public static final double SUCHE = 48;
    public static final double AURA = 16;
    public static final int VERBEUGUNG_ALLE = 200;
    public static final int VERBEUGUNG_DAUER = 60;
    public static final int ABSCHIED_TICKS = 30;
    private static final RawAnimation VERBEUGEN = RawAnimation.begin().thenPlay("misc.verbeugen");
    private static final RawAnimation SCHLAG = RawAnimation.begin().thenPlay("attack.schlag");
    private int verbeugung;
    private int bisVerbeugung = VERBEUGUNG_ALLE;
    private int abschied = -1;
    private boolean nachtwesen;
    /** Gast am Hof des Koenigs: nur im Stueck, feindlich, ohne Beute. */
    private java.util.UUID koenig;
    private int ohneKoenig;

    public FahlerGast(final EntityType<? extends FahlerGast> type, final Level level)
    {
        super(type, level);
        xpReward = 20;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 60)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.FOLLOW_RANGE, SUCHE);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(3, new FolgenGoal());
        // Er wehrt sich allein: Die Vergeltung der Basis riefe andere Gaeste herbei
        targetSelector.removeAllGoals(g -> g instanceof HurtByTargetGoal);
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance schwierigkeit, final MobSpawnType grund,
                                        final SpawnGroupData daten)
    {
        nachtwesen = grund == MobSpawnType.EVENT;
        return super.finalizeSpawn(level, schwierigkeit, grund, daten);
    }

    @Override
    public int entrueckung()
    {
        return 1;
    }

    @Override
    public double entrueckungReichweite()
    {
        return AURA;
    }

    public boolean verbeugtSich()
    {
        return verbeugung > 0;
    }

    public boolean hof()
    {
        return koenig != null;
    }

    /** Gehoert ab jetzt zum Hof dieses Koenigs. */
    public void zumHof(final KoenigInGelb k)
    {
        koenig = k.getUUID();
        xpReward = 0;
    }

    /** Das Stueck ist zu Ende: Er verneigt sich und geht, ohne etwas dazulassen. */
    void entlassen()
    {
        koenig = null;
        abschied = ABSCHIED_TICKS;
        setTarget(null);
        getNavigation().stop();
        triggerAnim("ausloeser", "verbeugen");
    }

    @Override
    protected boolean shouldDropLoot()
    {
        return koenig == null && super.shouldDropLoot();
    }

    public boolean gehtGerade()
    {
        return abschied >= 0;
    }

    @Override
    public boolean removeWhenFarAway(final double abstandQuadrat)
    {
        return abstandQuadrat > 96 * 96;
    }

    /** Naechster Spieler, dem er folgt. Am Hof nur, wen er angreifen darf, sonst gilt seine Hoeflichkeit auch Kreativen. */
    public Player gastgeber()
    {
        return level().getNearestPlayer(getX(), getY(), getZ(), SUCHE, p -> p instanceof Player s && !s.isSpectator() && (koenig == null || !s.isCreative()));
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel)) 
        {
            return;
        }
        if (koenig != null)
        {
            // Am Hof: ohne Koenig vergeht der Gast, sonst greift er Spieler an
            if (!(((ServerLevel) level()).getEntity(koenig) instanceof KoenigInGelb k) || !k.isAlive())
            {
                if (++ohneKoenig > 40)
                {
                    verschwinde();
                }
                return;
            }
            ohneKoenig = 0;
            k.aufnehmen(this);
            if (getTarget() == null && tickCount % 20 == 0 && gastgeber() != null)
            {
                setTarget(gastgeber());
            }
            return;
        }
        if (abschied >= 0)
        {
            if (abschied-- == 0)
            {
                verschwinde();
            }
            return;
        }
        if (getTarget() != null)
        {
            verbeugung = 0;
            return;
        }
        if (nachtwesen && level().isDay())
        {
            abschied = ABSCHIED_TICKS;
            return;
        }
        if (verbeugung > 0)
        {
            verbeugung--;
            pruefeErwiderung();
        }
        else if (--bisVerbeugung <= 0 && gastgeber() != null)
        {
            verbeuge();
            if (gastgeber() instanceof ServerPlayer s && s.hasLineOfSight(this))
            {
                s.displayClientMessage(Component.translatable("entity.fremde.fahler_gast.verbeugt"), true);
            }
        }
    }

    /** Beginnt eine Verbeugung. Oeffentlich fuer Tests. */
    public void verbeuge()
    {
        verbeugung = VERBEUGUNG_DAUER;
        bisVerbeugung = VERBEUGUNG_ALLE;
        getNavigation().stop();
        triggerAnim("ausloeser", "verbeugen");
    }

    /**
     * Erwidert ein Spieler die Verbeugung (schleicht und sieht ihn an)? Dann nickt der Gast und geht.
     *
     * @return der Spieler oder null
     */
    public ServerPlayer pruefeErwiderung()
    {
        if (verbeugung <= 0 || abschied >= 0)
        {
            return null;
        }
        for (final Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(ABSTAND + 8)))
        {
            if (p instanceof ServerPlayer s && !s.isSpectator() && s.isShiftKeyDown() && blickt(s))
            {
                erwidert(s);
                return s;
            }
        }
        return null;
    }

    /** Sieht der Spieler ihn an? */
    public boolean blickt(final Player p)
    {
        final Vec3 zu = getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize();
        return p.getViewVector(1f).dot(zu) > 0.95 && p.hasLineOfSight(this);
    }

    private void erwidert(final ServerPlayer s)
    {
        abschied = ABSCHIED_TICKS;
        verbeugung = 0;
        getNavigation().stop();
        triggerAnim("ausloeser", "verbeugen");
        level().playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1f, 0.6f);
        final boolean eingeladen = fantasyserver.fremde.inhalt.Einladung.vergib(s);
        s.displayClientMessage(Component.translatable(eingeladen ? "entity.fremde.fahler_gast.einladung" : "entity.fremde.fahler_gast.abschied"), true);
        final Art art = Art.von(this);
        if (art != null && !Bestiarium.kuenstlich(this))
        {
            Bestiarium.hebe(s, art, BestiariumWissen.BEOBACHTET);
        }
    }

    private void verschwinde()
    {
        if (level() instanceof ServerLevel s)
        {
            s.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 1, getZ(), 40, 0.4, 0.8, 0.4, 0.02);
            s.playSound(null, blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 0.8f, 0.6f);
        }
        discard();
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (koenig != null && level() instanceof ServerLevel s && s.getEntity(koenig) instanceof KoenigInGelb k)
        {
            k.beteilige(quelle);
            if (k.istTraeger(this))
            {
                return k.trefferAlsGast(quelle, menge);
            }
        }
        if (abschied >= 0 && !quelle.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
        {
            return false;
        }
        verbeugung = 0;
        return super.hurt(quelle, menge);
    }

    @Override
    public boolean doHurtTarget(final net.minecraft.world.entity.Entity ziel)
    {
        triggerAnim("ausloeser", "schlag");
        return super.doHurtTarget(ziel);
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Nachtwesen", nachtwesen);
        if (koenig != null)
        {
            tag.putUUID("Koenig", koenig);
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        nachtwesen = tag.getBoolean("Nachtwesen");
        koenig = tag.hasUUID("Koenig") ? tag.getUUID("Koenig") : null;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(Animationen.laufen(this));
        c.add(Animationen.ausloeser(this, "verbeugen", VERBEUGEN).triggerableAnim("schlag", SCHLAG));
    }

    /** Haelt Abstand zum Spieler: naeher heran, wenn er zu weit ist, zurueck, wenn er zu nahe kommt. */
    private final class FolgenGoal extends Goal
    {
        private static final int PFAD_ALLE = 10;
        private Player ziel;
        private int pfad;
        private boolean heran;

        FolgenGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            ziel = getTarget() == null && abschied < 0 && koenig == null ? gastgeber() : null;
            return ziel != null;
        }

        @Override
        public boolean canContinueToUse()
        {
            return getTarget() == null && abschied < 0 && ziel != null && ziel.isAlive() && !ziel.isSpectator()
                    && distanceTo(ziel) < SUCHE + 8;
        }

        @Override
        public void stop()
        {
            ziel = null;
            getNavigation().stop();
        }

        @Override
        public void tick()
        {
            getLookControl().setLookAt(ziel, 30f, 30f);
            if (verbeugung > 0)
            {
                getNavigation().stop();
                return;
            }
            pfad--;
            final double d = distanceTo(ziel);
            if (d > ABSTAND + 3)
            {
                if (pfad > 0)
                {
                    return;
                }
                pfad = adjustedTickDelay(PFAD_ALLE);
                heran = true;
                if (bewohnt(ziel))
                {
                    getNavigation().stop();
                    return;
                }
                getNavigation().moveTo(ziel, 0.9);
            }
            else if (d < ABSTAND - 4)
            {
                if (pfad > 0)
                {
                    return;
                }
                pfad = adjustedTickDelay(PFAD_ALLE);
                heran = false;
                final Vec3 weg = position().subtract(ziel.position()).multiply(1, 0, 1).normalize().scale(6).add(position());
                getNavigation().moveTo(weg.x, weg.y, weg.z, 1.0);
            }
            else if (heran && d <= ABSTAND)
            {
                getNavigation().stop();
            }
        }

        /** An bewohnte Orte folgt er niemandem (Ruhe fuer Bauende). */
        private boolean bewohnt(final Player p)
        {
            return level() instanceof ServerLevel s && Ruhe.bewohnt(Zivilisation.grad(s, p.blockPosition()));
        }
    }
}
