package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Wolkenotter (Ring 4, passiv, Gruppe, Wolkenzieher). Schwimmt in Wellen durch die Wolkendecke und umkreist neugierig, wer hier oben ist.
 * <ul>
 *     <li>Mit Fisch gefuettert bleibt er {@link #FREUND_TICKS} Ticks lang ein Freund und in der Naehe.</li>
 *     <li>Stuerzt der Freund ab, taucht er hinterher und faengt ihn auf (Langsamer Fall). Danach {@link #PAUSE_TICKS} Ticks Pause.</li>
 *     <li>Getroffen flieht er, die Freundschaft endet.</li>
 * </ul>
 */
public class Wolkenotter extends Wolkenwesen
{
    public static final int FREUND_TICKS = 12_000;
    public static final int FALL_TICKS = 400;
    public static final int PAUSE_TICKS = 600;
    public static final int FLUCHT_TICKS = 160;
    /** So tief muss jemand schon gefallen sein: Ein Sprung von Wolke zu Wolke ist kein Absturz. */
    public static final float STURZ = 6f;
    public static final double RETTUNG_UMKREIS = 64;
    public static final double SPIEL_UMKREIS = 24;

    private UUID freund;
    private int freundTicks;
    private int pause;
    private int flucht;
    private float fluchtKurs;
    private Vec3 ziel;
    private int unterwegs;

    public Wolkenotter(final EntityType<? extends Wolkenotter> type, final Level level)
    {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FLYING_SPEED, 0.35).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (Double.isNaN(hoehe))
        {
            hoehe = Math.max(getY(), WOLKENDECKE);
        }
        pause = Math.max(0, pause - 1);
        if (freundTicks > 0 && --freundTicks == 0)
        {
            freund = null;
        }
        if (flucht > 0)
        {
            flucht--;
            getMoveControl().setWantedPosition(getX() - Mth.sin(fluchtKurs * Mth.DEG_TO_RAD) * 10, Math.min(level().getMaxBuildHeight() - 4, hoehe + 14),
                    getZ() + Mth.cos(fluchtKurs * Mth.DEG_TO_RAD) * 10, 2.0);
            return;
        }
        final Player f = freund == null ? null : level().getPlayerByUUID(freund);
        if (f != null && rettet(f))
        {
            hinterher(f);
            return;
        }
        final Player gast = f != null && obenUndNahe(f, RETTUNG_UMKREIS) ? f : neugier();
        if (gast != null)
        {
            final double winkel = tickCount * 0.05 + getId();
            getMoveControl().setWantedPosition(gast.getX() + Math.cos(winkel) * 4.5, gast.getY() + 1 + Math.sin(winkel * 1.7) * 2,
                    gast.getZ() + Math.sin(winkel) * 4.5, gast.distanceToSqr(this) > 100 ? 2.5 : 1.2);
            return;
        }
        schwimmen();
    }

    /** In Wellen durch die Wolkendecke: mal darueber, mal hindurch. */
    private void schwimmen()
    {
        if (ziel == null || position().distanceToSqr(ziel) < 4 || --unterwegs <= 0)
        {
            final double tiefe = ziel != null && ziel.y > hoehe ? -4 : 5;
            ziel = new Vec3(getX() + (getRandom().nextDouble() - 0.5) * 28, hoehe + tiefe, getZ() + (getRandom().nextDouble() - 0.5) * 28);
            unterwegs = 160;
        }
        getMoveControl().setWantedPosition(ziel.x, ziel.y, ziel.z, 0.8);
    }

    private boolean obenUndNahe(final Player p, final double umkreis)
    {
        return p.isAlive() && !p.isSpectator() && p.getY() > fantasyserver.fremde.spawn.Wolkenmeer.SPIELER_HOEHE && p.distanceToSqr(this) < umkreis * umkreis;
    }

    /** Fremde umkreist er nur zeitweise, dann schwimmt er wieder seiner Wege. */
    private Player neugier()
    {
        if ((tickCount / 300 + getId()) % 2 == 0)
        {
            return null;
        }
        final Player p = level().getNearestPlayer(this, SPIEL_UMKREIS);
        return p != null && obenUndNahe(p, SPIEL_UMKREIS) ? p : null;
    }

    // ---------------------------------------------------------------- Auffangen

    /** Ob jemand ungebremst faellt. */
    public static boolean stuerzt(final Player p)
    {
        return p.isAlive() && !p.isSpectator() && !p.onGround() && !p.isFallFlying() && !p.getAbilities().flying && !p.isPassenger()
                && p.fallDistance > STURZ && !p.hasEffect(MobEffects.SLOW_FALLING);
    }

    /** Ob er diesem Spieler jetzt hinterhertaucht. */
    public boolean rettet(final Player p)
    {
        return istFreund(p) && pause <= 0 && flucht <= 0 && stuerzt(p) && p.distanceToSqr(this) < RETTUNG_UMKREIS * RETTUNG_UMKREIS;
    }

    private void hinterher(final Player p)
    {
        if (p.distanceToSqr(this) < 9)
        {
            auffangen(p);
            return;
        }
        // Immer schneller als der Stuerzende, auf den Punkt zu, an dem er gleich ist
        final Vec3 sturz = p.getKnownMovement();
        final Vec3 punkt = p.position().add(sturz.scale(2));
        getMoveControl().setWantedPosition(punkt.x, punkt.y, punkt.z, (sturz.length() + 2.5) / getAttributeValue(Attributes.FLYING_SPEED));
    }

    private void auffangen(final Player p)
    {
        pause = PAUSE_TICKS;
        p.resetFallDistance();
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, FALL_TICKS), this);
        level().playSound(null, p.blockPosition(), FremdeSounds.WOLKENOTTER_RETTUNG.get(), getSoundSource(), 1f, 1f);
        ((ServerLevel) level()).sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 20, 0.6, 0.2, 0.6, 0.05);
    }

    // ---------------------------------------------------------------- Freundschaft

    public boolean istFreund(final Player p)
    {
        return freundTicks > 0 && p.getUUID().equals(freund);
    }

    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (!stack.is(ItemTags.FISHES) || flucht > 0)
        {
            return super.mobInteract(spieler, hand);
        }
        if (level() instanceof ServerLevel level)
        {
            stack.consume(1, spieler);
            freund = spieler.getUUID();
            freundTicks = FREUND_TICKS;
            heal(4);
            playSound(SoundEvents.FOX_EAT, 1f, 1.2f);
            level.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.8, getZ(), 5, 0.4, 0.3, 0.4, 0);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide())
        {
            flucht = FLUCHT_TICKS;
            fluchtKurs = kursWegVon(quelle.getEntity());
            ziel = null;
            if (quelle.getEntity() instanceof Player p && istFreund(p))
            {
                freund = null;
                freundTicks = 0;
            }
        }
        return getroffen;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Pause", pause);
        if (freund != null)
        {
            tag.putUUID("Freund", freund);
            tag.putInt("FreundTicks", freundTicks);
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        pause = tag.getInt("Pause");
        freund = tag.hasUUID("Freund") ? tag.getUUID("Freund") : null;
        freundTicks = freund == null ? 0 : tag.getInt("FreundTicks");
    }
}
