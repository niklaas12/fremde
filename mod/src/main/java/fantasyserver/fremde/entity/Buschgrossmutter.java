package fantasyserver.fremde.entity;

import fantasyserver.fremde.kryptid.Kryptiden;
import fantasyserver.fremde.kryptid.SpurBlock;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.level.BlockEvent;
import software.bernie.geckolib.animation.AnimatableManager;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Buschgrossmutter (Waldspuk, Koenigin der Holzweibel, docs/fremde/10-kryptiden.md, Abschnitt 3.6). Startwerte.
 * <ul>
 *     <li>Scheu wie alle Kryptiden.</li>
 *     <li>Wer im Umkreis von {@link #WACHT} Bloecken {@link #FAELLEN} Stammbloecke abbaut, den verwirrt sie: Uebelkeit, kurz Blindheit,
 *     und er steht ploetzlich andersherum. Ein Kreuzstumpf in der Naehe des Stamms schuetzt (wie vor dem Wilden Jaeger). Nicht an
 *     bewohnten Orten, nicht im Kreativmodus.</li>
 * </ul>
 */
public class Buschgrossmutter extends KryptidWesen
{
    public static final double WACHT = 32.0;
    public static final int FAELLEN = 8;
    /** Beim wievielten Stamm sie warnt. */
    public static final int WARNUNG = 5;
    /** So viele Staemme macht ein gepflanzter Setzling wett. */
    public static final int SETZLING = 4;
    public static final int VERWIRRT_TICKS = 200;
    public static final int VERGESSEN_TICKS = 2400;
    private final Map<UUID, Integer> gefaellt = new HashMap<>();
    /** Ab diesem Tick ist alles vergessen: {@link #VERGESSEN_TICKS} nach dem letzten gefaellten Stamm. */
    private int vergisstAb;

    public Buschgrossmutter(final EntityType<? extends Buschgrossmutter> type, final Level level)
    {
        super(type, level);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals()
    {
        ziele(1.4);
    }

    @Override
    public int spurForm()
    {
        return SpurBlock.KLEIN;
    }

    public static void onBlockAbbau(final BlockEvent.BreakEvent event)
    {
        final Player p = event.getPlayer();
        if (!(event.getLevel() instanceof ServerLevel sl) || p == null || p.isCreative() || p.isSpectator() || !event.getState().is(BlockTags.LOGS))
        {
            return;
        }
        if (Kryptiden.stumpfNahe(sl, event.getPos()) || Ruhe.bewohnt(Zivilisation.grad(sl, event.getPos())))
        {
            return;
        }
        for (final Buschgrossmutter b : sl.getEntitiesOfClass(Buschgrossmutter.class, new AABB(event.getPos()).inflate(WACHT)))
        {
            b.gefaellt(p);
        }
    }

    /** Wer nachpflanzt, dem verzeiht sie. */
    public static void onPflanzen(final BlockEvent.EntityPlaceEvent event)
    {
        if (event.getEntity() instanceof Player p && event.getLevel() instanceof ServerLevel sl && event.getPlacedBlock().is(BlockTags.SAPLINGS))
        {
            sl.getEntitiesOfClass(Buschgrossmutter.class, new AABB(event.getPos()).inflate(WACHT)).forEach(b -> b.gepflanzt(p));
        }
    }

    /** @return ob sie dem Spieler Staemme nachgelassen hat */
    public boolean gepflanzt(final Player p)
    {
        if (!gefaellt.containsKey(p.getUUID()))
        {
            return false;
        }
        gefaellt.computeIfPresent(p.getUUID(), (u, n) -> n > SETZLING ? n - SETZLING : null);
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 6, 0.4, 0.4, 0.4, 0);
        }
        return true;
    }

    /**
     * Zaehlt einen gefaellten Stammblock.
     *
     * @return ob sie den Spieler jetzt verwirrt hat
     */
    public boolean gefaellt(final Player p)
    {
        vergisstAb = tickCount + VERGESSEN_TICKS;
        final int n = gefaellt.merge(p.getUUID(), 1, Integer::sum);
        if (n < FAELLEN)
        {
            if (n == WARNUNG && p instanceof ServerPlayer sp)
            {
                sp.displayClientMessage(Component.translatable("entity.fremde.buschgrossmutter.warnt"), true);
                level().playSound(null, blockPosition(), SoundEvents.WITCH_AMBIENT, SoundSource.NEUTRAL, 1.6f, 1.3f);
                getLookControl().setLookAt(p);
            }
            return false;
        }
        gefaellt.remove(p.getUUID());
        verwirre(p);
        return true;
    }

    public void verwirre(final Player p)
    {
        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, VERWIRRT_TICKS, 0), this);
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0), this);
        if (p instanceof ServerPlayer sp)
        {
            sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot() + 150 + getRandom().nextInt(60), sp.getXRot());
        }
        level().playSound(null, p.blockPosition(), SoundEvents.WITCH_CELEBRATE, SoundSource.HOSTILE, 0.8f, 1.3f);
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!gefaellt.isEmpty() && tickCount >= vergisstAb)
        {
            gefaellt.clear();
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.laufen(this));
    }
}
