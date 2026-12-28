package fantasyserver.fremde.entity;

import fantasyserver.fremde.welt.FremdeDaten;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.List;

/**
 * Traumschlaefer (Jenseitige, neutral, Himmelsfremde), docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 5.2.
 * <ul>
 *     <li>Liegt still und schlaeft. Er traeumt: In {@link #TRAUM} Bloecken kommen Aberrationen {@link #TRAUM_FAKTOR}-mal so oft,
 *     in {@link #FLUESTERN} Bloecken gilt Entrueckung I. Im Schlaf heilt er {@link #HEILUNG} seines Lebens je Sekunde.</li>
 *     <li>Getroffen wacht er auf: alle {@link #SCHLAG_ALLE} Ticks ein Traumschlag (Umkreis {@link #SCHLAG_RADIUS}, durchschlagend,
 *     Rueckstoss), alle {@link #STAMPF_ALLE} Ticks eine Folge aus {@link #STAMPF_SCHRITTE} Stampfern (Umkreis {@link #STAMPF_RADIUS}).
 *     Er bewegt sich nicht von der Stelle.</li>
 *     <li>Ist {@link #EINSCHLAFEN_TICKS} Ticks lang kein Spieler in {@link #WACHE} Bloecken, schlaeft er wieder ein und heilt ganz.</li>
 *     <li>Wer ihn erschlaegt, beendet den Traum: In {@link #TRAUM} Bloecken {@link #RUHE_TAGE} Spieltage keine Aberrationen.</li>
 * </ul>
 */
public class Traumschlaefer extends NeutralesWesen implements Jenseitiges, fantasyserver.fremde.fuerst.Bossregeln.Boss
{
    public static final double TRAUM = 96;
    public static final int TRAUM_FAKTOR = 5;
    public static final double FLUESTERN = 48;
    public static final float HEILUNG = 0.05f;
    public static final double WACHE = 32;
    public static final int EINSCHLAFEN_TICKS = 1200;
    public static final int SCHLAG_ALLE = 120;
    public static final int SCHLAG_WARNUNG = 20;
    public static final double SCHLAG_RADIUS = 14;
    public static final float SCHLAG_ANTEIL = 0.4f;
    public static final int STAMPF_ALLE = 200;
    public static final int STAMPF_SCHRITTE = 3;
    public static final int STAMPF_ABSTAND = 15;
    /** So viele Ticks holt er sichtbar aus, bevor ein Stampfer trifft (Aufschlag in attack.stampf bei 0,45 s). */
    public static final int STAMPF_WARNUNG = 9;
    public static final double STAMPF_RADIUS = 7;
    public static final float STAMPF_ANTEIL = 0.5f;
    public static final long RUHE_TAGE = 10;
    private static final EntityDataAccessor<Boolean> WACH = SynchedEntityData.defineId(Traumschlaefer.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation SCHLAFEN = RawAnimation.begin().thenLoop("misc.idle");
    private static final RawAnimation SITZEN = RawAnimation.begin().thenLoop("misc.wach");
    private static final RawAnimation TRAUMSCHLAG = RawAnimation.begin().thenPlay("attack.traumschlag");
    private static final RawAnimation STAMPF = RawAnimation.begin().thenPlay("attack.stampf");
    private final ServerBossEvent leiste;
    /** Regeln gegen sehr starke Ausruestung. */
    private final fantasyserver.fremde.fuerst.Bossregeln regeln = new fantasyserver.fremde.fuerst.Bossregeln(this);
    private int schlag = SCHLAG_ALLE;
    private int stampf = STAMPF_ALLE;
    private int stampfSchritt;
    private int einsam;

    public Traumschlaefer(final EntityType<? extends Traumschlaefer> type, final Level level)
    {
        super(type, level);
        leiste = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
        leiste.setVisible(false);
        xpReward = 200;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 500)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.ATTACK_DAMAGE, 30)
                .add(Attributes.ARMOR, 10)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, WACHE);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(WACH, false);
    }

    @Override
    protected void registerGoals()
    {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    public boolean wach()
    {
        return entityData.get(WACH);
    }

    @Override
    public int entrueckung()
    {
        return wach() ? 0 : 1;
    }

    @Override
    public double entrueckungReichweite()
    {
        return FLUESTERN;
    }

    @Override
    public boolean fuerstenProfil()
    {
        return true;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(final double abstandQuadrat)
    {
        return abstandQuadrat > 96 * 96;
    }

    /** Ob ein schlafender Traumschlaefer in {@link #TRAUM} Bloecken traeumt. */
    public static boolean traeumtNahe(final Level level, final Vec3 ort)
    {
        return !level.getEntitiesOfClass(Traumschlaefer.class, new AABB(ort, ort).inflate(TRAUM),
                t -> t.isAlive() && !t.wach() && t.distanceToSqr(ort) <= TRAUM * TRAUM).isEmpty();
    }

    // ---------------------------------------------------------------- Schlaf und Wachen

    /** Weckt ihn auf. */
    public void wecken()
    {
        if (wach())
        {
            return;
        }
        entityData.set(WACH, true);
        einsam = 0;
        schlag = SCHLAG_ALLE / 2;
        stampf = STAMPF_ALLE;
        stampfSchritt = 0;
        leiste.setVisible(true);
        level().playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3f, 0.4f);
    }

    /** Schlaeft wieder ein und heilt ganz. */
    public void einschlafen()
    {
        entityData.set(WACH, false);
        setHealth(getMaxHealth());
        Ziele.vergessen(this);
        leiste.setVisible(false);
        level().playSound(null, blockPosition(), SoundEvents.SNIFFER_IDLE, SoundSource.HOSTILE, 2f, 0.4f);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean ok = regeln.treffer(() -> super.hurt(quelle, menge));
        if (ok && !level().isClientSide() && isAlive())
        {
            wecken();
        }
        return ok;
    }

    private List<Player> spielerNahe(final double r)
    {
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(r),
                p -> !p.isSpectator() && !p.isCreative() && p.isAlive() && p.distanceToSqr(this) <= r * r && !Ziele.bewohnt(p));
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
        if (!(level() instanceof ServerLevel s) || !isAlive())
        {
            return;
        }
        leiste.setProgress(getHealth() / getMaxHealth());
        if (!wach())
        {
            if (tickCount % 20 == 0 && getHealth() < getMaxHealth())
            {
                heal(getMaxHealth() * HEILUNG);
            }
            if (tickCount % 40 == 0)
            {
                s.sendParticles(ParticleTypes.WITCH, getX(), getY() + 2.2, getZ() - 2.6, 2, 0.4, 0.3, 0.4, 0);
            }
            return;
        }
        regeln.tick(s);
        final List<Player> nahe = spielerNahe(WACHE);
        einsam = nahe.isEmpty() ? einsam + 1 : 0;
        if (einsam >= EINSCHLAFEN_TICKS)
        {
            einschlafen();
            return;
        }
        if ((getTarget() == null || !getTarget().isAlive()) && !nahe.isEmpty())
        {
            setTarget(nahe.get(0));
        }
        if (getTarget() != null)
        {
            getLookControl().setLookAt(getTarget(), 10f, 10f);
        }
        if (--schlag == SCHLAG_WARNUNG)
        {
            triggerAnim("ausloeser", "traumschlag");
            s.playSound(null, blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 2f, 0.5f);
        }
        if (schlag <= 0)
        {
            schlag = SCHLAG_ALLE;
            traumschlag(s);
        }
        // Holt nicht zum Stampfer aus, solange der Traumschlag sein Ausholen abschneiden wuerde
        if (stampf == STAMPF_WARNUNG + 1 && schlag <= SCHLAG_WARNUNG + STAMPF_WARNUNG)
        {
            return;
        }
        if (--stampf == STAMPF_WARNUNG)
        {
            triggerAnim("ausloeser", "stampf");
        }
        if (stampf <= 0)
        {
            stampfe(s);
            stampfSchritt = stampfSchritt > 0 ? stampfSchritt - 1 : STAMPF_SCHRITTE - 1;
            stampf = stampfSchritt > 0 ? STAMPF_ABSTAND : STAMPF_ALLE;
        }
    }

    /** Traumschlag: durchschlagender Schaden und Rueckstoss fuer alle Spieler im Umkreis. @return Anzahl getroffener */
    public int traumschlag(final ServerLevel s)
    {
        s.sendParticles(ParticleTypes.SONIC_BOOM, getX(), getY() + 1.5, getZ(), 1, 0, 0, 0, 0);
        s.sendParticles(ParticleTypes.WITCH, getX(), getY() + 1, getZ(), 60, SCHLAG_RADIUS / 2, 0.5, SCHLAG_RADIUS / 2, 0);
        final float schaden = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * SCHLAG_ANTEIL;
        final List<Player> opfer = spielerNahe(SCHLAG_RADIUS).stream().filter(p -> !fantasyserver.fremde.koenig.Koenig.verschont(this, p)).toList();
        for (final Player p : opfer)
        {
            p.hurt(damageSources().indirectMagic(this, this), schaden);
            final Vec3 weg = p.position().subtract(position()).multiply(1, 0, 1).normalize();
            p.push(weg.x * 1.8, 0.6, weg.z * 1.8);
            p.hurtMarked = true;
        }
        return opfer.size();
    }

    /** Ein Stampfer: Schaden (Ruestung zaehlt) und ein Stoss nach oben fuer alle Spieler am Boden im Umkreis. @return Anzahl */
    public int stampfe(final ServerLevel s)
    {
        s.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1f, 0.5f);
        s.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.3, getZ(), 6, STAMPF_RADIUS / 2, 0.1, STAMPF_RADIUS / 2, 0);
        final float schaden = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * STAMPF_ANTEIL;
        int n = 0;
        for (final Player p : spielerNahe(STAMPF_RADIUS))
        {
            if (p.onGround() && !fantasyserver.fremde.koenig.Koenig.verschont(this, p))
            {
                p.hurt(damageSources().mobAttack(this), schaden);
                p.push(0, 0.5, 0);
                p.hurtMarked = true;
                n++;
            }
        }
        return n;
    }

    @Override
    public void die(final DamageSource quelle)
    {
        if (regeln.wehrtTodAb())
        {
            return;
        }
        super.die(quelle);
        if (level() instanceof ServerLevel s)
        {
            final FremdeDaten daten = FremdeDaten.get(s.getServer());
            daten.setzeTraumRuhe(blockPosition(), daten.aktiveTicks() + RUHE_TAGE * FremdeDaten.TICKS_PRO_TAG);
            leiste.setVisible(false);
        }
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
        return 0.6;
    }

    @Override
    public boolean kaempftGegen(final Player p)
    {
        return !Ziele.bewohnt(p) && !fantasyserver.fremde.koenig.Koenig.verschont(this, p);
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

    // ---------------------------------------------------------------- Bossleiste und Speichern

    @Override
    public void startSeenByPlayer(final ServerPlayer spieler)
    {
        super.startSeenByPlayer(spieler);
        leiste.addPlayer(spieler);
    }

    @Override
    public void stopSeenByPlayer(final ServerPlayer spieler)
    {
        super.stopSeenByPlayer(spieler);
        leiste.removePlayer(spieler);
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Wach", wach());
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(WACH, tag.getBoolean("Wach"));
        leiste.setVisible(wach());
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(new AnimationController<>(this, "haltung", 10, state -> state.setAndContinue(wach() ? SITZEN : SCHLAFEN)));
        c.add(Animationen.ausloeser(this, "traumschlag", TRAUMSCHLAG).triggerableAnim("stampf", STAMPF));
    }
}
