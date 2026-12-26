package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.kryptid.SpurBlock;
import fantasyserver.fremde.welt.Spielzeit;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Wolpertinger (docs/fremde/10-kryptiden.md, Abschnitt 3.3): passiv und scheu, flieht mit Gleitspruengen. Eine Laterne in der
 * Hand lockt ihn an; solange ein Spieler im Umkreis von {@link #SCHEU_WEITE} Bloecken eine traegt, flieht er nicht. Gefangen wird
 * er mit dem Fangsack ({@link fantasyserver.fremde.inhalt.Fangsack}). Variante: Elwetritsch.
 * Ein freigelassener bringt einem Spieler in {@link #FUND_WEITE} Bloecken einmal je Spieltag eine Kleinigkeit ({@link #FUND}).
 */
public class Wolpertinger extends KryptidWesen
{
    private static final Ingredient LATERNE = Ingredient.of(Items.LANTERN, Items.SOUL_LANTERN);
    public static final ResourceKey<LootTable> FUND = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("gameplay/wolpertinger_fund"));
    public static final double FUND_WEITE = 16.0;

    /** Spieltag des letzten Funds, -1 = noch keiner gezaehlt. */
    private long letzterFund = -1;

    public Wolpertinger(final EntityType<? extends Wolpertinger> type, final Level level)
    {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8)
                .add(Attributes.MOVEMENT_SPEED, 0.4)
                .add(Attributes.ATTACK_DAMAGE, 1)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals()
    {
        ziele(1.8);
        goalSelector.addGoal(3, new TemptGoal(this, 1.0, LATERNE, false));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0));
    }

    /** Ein freigelassener bleibt in der Naehe: Zuhause ist, wo er freigelassen wurde. */
    @Override
    public void setzeZahm(final boolean wert)
    {
        super.setzeZahm(wert);
        if (wert)
        {
            setzeZuhause(blockPosition());
        }
    }

    public static boolean laterne(final Player p)
    {
        return LATERNE.test(p.getMainHandItem()) || LATERNE.test(p.getOffhandItem());
    }

    @Override
    public boolean scheuJetzt()
    {
        return super.scheuJetzt() && level().getNearestPlayer(getX(), getY(), getZ(), SCHEU_WEITE, p -> !p.isSpectator() && laterne((Player) p)) == null;
    }

    /** Bringt einen Fund, wenn er zahm ist, ein neuer Spieltag begonnen hat und ein Spieler nahe ist (oeffentlich fuer Tests). */
    public boolean bringe(final ServerLevel sl, final long heute)
    {
        if (!zahm())
        {
            return false;
        }
        if (letzterFund < 0)
        {
            // Der erste Fund kommt am Tag nach dem Freilassen
            letzterFund = heute;
            return false;
        }
        if (heute <= letzterFund || !sl.hasNearbyAlivePlayer(getX(), getY(), getZ(), FUND_WEITE))
        {
            return false;
        }
        letzterFund = heute;
        sl.getServer().reloadableRegistries().getLootTable(FUND)
                .getRandomItems(new LootParams.Builder(sl).create(LootContextParamSets.EMPTY)).forEach(this::spawnAtLocation);
        playAmbientSound();
        return true;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putLong("LetzterFund", letzterFund);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        letzterFund = tag.contains("LetzterFund") ? tag.getLong("LetzterFund") : -1;
        if (zahm() && zuhause() == null)
        {
            // Freigelassen, bevor er sich die Stelle merkte
            setzeZuhause(blockPosition());
        }
    }

    @Override
    public int spurForm()
    {
        return SpurBlock.PFOTE;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        final Vec3 v = getDeltaMovement();
        if (gleitet() && !onGround() && v.y < -0.1)
        {
            // Gleiten mit den Fluegeln
            setDeltaMovement(v.x, -0.1, v.z);
            resetFallDistance();
        }
        if (tickCount % 100 == 0 && level() instanceof ServerLevel sl)
        {
            bringe(sl, Spielzeit.spieltag(sl.getServer()));
        }
        if (!level().isClientSide() && flieht() && onGround() && getRandom().nextInt(15) == 0)
        {
            setDeltaMovement(v.x * 1.6, 0.45, v.z * 1.6);
        }
    }

    /** Ob er mit Fluegeln gleitet. */
    protected boolean gleitet()
    {
        return true;
    }

    @Override
    public boolean causeFallDamage(final float weite, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.fliegenLaufen(this));
    }

}
