package fantasyserver.fremde.entity;

import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.unruhe.Unruhe;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Brutsack (Aberration, neutral, Fehlformen). Sitzt fest und greift nie selbst an. Ist ein Spieler naeher als
 * {@link #RADIUS} Bloecke, schluepft alle {@link #BRUT_TICKS} Ticks ein {@link Brutling} (hoechstens {@link #MAX_BRUT} zugleich).
 * Je unruhiger die Region, desto schneller. Faellt der Sack, vergeht die Brut (docs/fremde/08-aberrationen-und-jenseitige.md,
 * Abschnitt 4).
 */
public class Brutsack extends NeutralesWesen
{
    public static final double RADIUS = 12;
    public static final int BRUT_TICKS = 120;
    public static final int MAX_BRUT = 6;
    private static final RawAnimation BRUT = RawAnimation.begin().thenPlay("misc.brut");
    private int brutZeit;

    public Brutsack(final EntityType<? extends Brutsack> type, final Level level)
    {
        super(type, level);
        xpReward = 20;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.ATTACK_DAMAGE, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    /** Ticks zwischen zwei Brutlingen: kuerzer bei Aufgewuehlt (75 %) und Erwacht (50 %). */
    public static int intervall(final Stufe stufe)
    {
        return switch (stufe)
        {
            case ERWACHT -> BRUT_TICKS / 2;
            case AUFGEWUEHLT -> BRUT_TICKS * 3 / 4;
            default -> BRUT_TICKS;
        };
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, (float) RADIUS));
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel s) || ++brutZeit < intervall(Unruhe.stufe(s.getServer(), blockPosition())))
        {
            return;
        }
        brutZeit = 0;
        final Player p = opfer(s);
        if (p != null && anzahlBrut() < MAX_BRUT)
        {
            schluepfen(p);
        }
    }

    /** Der naechste Spieler, fuer den ein Brutling schluepft: keiner an einem bewohnten Ort. */
    public Player opfer(final ServerLevel s)
    {
        return s.getNearestPlayer(TargetingConditions.forCombat().range(RADIUS).selector(e -> !(e instanceof Player p && Ziele.bewohnt(p))), this);
    }

    public int anzahlBrut()
    {
        return level().getEntitiesOfClass(Brutling.class, getBoundingBox().inflate(48), b -> getUUID().equals(b.mutter())).size();
    }

    /** Ein Brutling schluepft oben aus dem Sack und greift den Spieler an. */
    public Brutling schluepfen(final Player ziel)
    {
        if (!(level() instanceof ServerLevel s))
        {
            return null;
        }
        final Brutling b = FremdeEntities.BRUTLING.get().create(s);
        if (b == null)
        {
            return null;
        }
        b.moveTo(getX() + (random.nextDouble() - 0.5), getY() + getBbHeight(), getZ() + (random.nextDouble() - 0.5), random.nextFloat() * 360f, 0);
        b.finalizeSpawn(s, s.getCurrentDifficultyAt(blockPosition()), MobSpawnType.MOB_SUMMONED, null);
        b.binden(this, -1);
        b.setTarget(ziel);
        s.addFreshEntity(b);
        triggerAnim("ausloeser", "brut");
        return b;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    public void die(final DamageSource quelle)
    {
        super.die(quelle);
        if (!level().isClientSide)
        {
            Abkoemmling.allesVergeht(this);
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, null);
        controllers.add(Animationen.ausloeser(this, "brut", BRUT));
    }
}
