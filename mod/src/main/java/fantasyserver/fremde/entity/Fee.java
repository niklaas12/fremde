package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.ArrayList;
import java.util.List;

/**
 * Fee (Feenvolk, 2026-12-22). Schwebt in Schwaermen ueber Blumenwiesen und laesst Feldfruechte, Ranken, Beeren und Setzlinge
 * wachsen. Schlaegt ein Spieler eine, zwickt ihn der ganze Schwarm, und die Getroffene stiehlt ihm einen Gegenstand, den sie erst
 * im Tod wieder hergibt. Mit einer leeren Flasche fangbar (Fee im Glas). Alle Zahlen sind Startwerte (10-kryptiden.md, Abschnitt Feenvolk).
 */
public class Fee extends SchwebeWesen implements Kryptid
{
    /** Ticks zwischen zwei Wachstumsschueben je Fee. */
    public static final int BLUETE_TAKT = 600;
    public static final int BLUETE_WEITE = 4;
    public static final double ZWICK_WEITE = 1.6;
    public static final int ZWICK_PAUSE = 20;
    public static final float ZWICK_SCHADEN = 1f;
    public static final double FLUCHT_WEITE = 16.0;
    private static final RawAnimation ZWICKEN = RawAnimation.begin().thenPlay("attack.zwicken");
    private ItemStack beute = ItemStack.EMPTY;
    private int zwickPause;

    public Fee(final EntityType<? extends Fee> type, final Level level)
    {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.5)
                .add(Attributes.FLYING_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 1)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public int spurForm()
    {
        return -1;
    }

    /** Der gestohlene Gegenstand (leer, wenn sie nichts traegt). */
    public ItemStack beute()
    {
        return beute;
    }

    /**
     * Laesst eine Pflanze in der Naehe wachsen wie mit Knochenmehl: Feldfrucht, Ranke, Beerenstrauch oder Setzling.
     *
     * @return ob etwas gewachsen ist
     */
    public boolean bluehe(final ServerLevel level)
    {
        final List<BlockPos> kandidaten = new ArrayList<>();
        for (final BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-BLUETE_WEITE, -4, -BLUETE_WEITE), blockPosition().offset(BLUETE_WEITE, 1, BLUETE_WEITE)))
        {
            final BlockState s = level.getBlockState(p);
            if ((s.getBlock() instanceof CropBlock || s.getBlock() instanceof StemBlock || s.getBlock() instanceof SaplingBlock
                    || s.getBlock() instanceof SweetBerryBushBlock) && s.getBlock() instanceof BonemealableBlock b && b.isValidBonemealTarget(level, p, s))
            {
                kandidaten.add(p.immutable());
            }
        }
        if (kandidaten.isEmpty())
        {
            return false;
        }
        final BlockPos p = kandidaten.get(getRandom().nextInt(kandidaten.size()));
        final BlockState s = level.getBlockState(p);
        ((BonemealableBlock) s.getBlock()).performBonemeal(level, getRandom(), p, s);
        level.levelEvent(1505, p, 0);
        return true;
    }

    /** Kneift das Ziel. */
    public void zwicke(final LivingEntity ziel)
    {
        ziel.hurt(damageSources().mobAttack(this), ZWICK_SCHADEN);
        zwickPause = ZWICK_PAUSE;
        triggerAnim("ausloeser", "zwicken");
        playSound(FremdeSounds.FEE_ZWICKEN.get(), 0.4f, 1f + getRandom().nextFloat() * 0.3f);
    }

    /**
     * Nimmt dem Spieler ein Stueck aus dem Inventar, nie aus der Hand, die er gerade fuehrt, und nie Ruestung.
     *
     * @return das Gestohlene (leer, wenn es nichts gab oder sie schon etwas traegt)
     */
    public ItemStack stehle(final Player spieler)
    {
        if (!beute.isEmpty())
        {
            return ItemStack.EMPTY;
        }
        final Inventory inv = spieler.getInventory();
        final List<Integer> plaetze = new ArrayList<>();
        for (int i = 0; i < inv.items.size(); i++)
        {
            if (i != inv.selected && !inv.items.get(i).isEmpty())
            {
                plaetze.add(i);
            }
        }
        if (plaetze.isEmpty())
        {
            return ItemStack.EMPTY;
        }
        beute = inv.items.get(plaetze.get(getRandom().nextInt(plaetze.size()))).split(1);
        setPersistenceRequired();
        level().playSound(null, blockPosition(), SoundEvents.ALLAY_ITEM_TAKEN, SoundSource.NEUTRAL, 0.6f, 1.6f);
        return beute.copy();
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean ok = super.hurt(quelle, menge);
        if (ok && isAlive() && !level().isClientSide() && quelle.getEntity() instanceof Player p && !p.isCreative())
        {
            stehle(p);
        }
        return ok;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl))
        {
            return;
        }
        if (zwickPause > 0)
        {
            zwickPause--;
        }
        final LivingEntity ziel = getTarget();
        if (!beute.isEmpty())
        {
            // Mit der Beute davon: weg vom naechsten Spieler
            final Player p = sl.getNearestPlayer(this, FLUCHT_WEITE);
            if (p != null)
            {
                final Vec3 weg = position().subtract(p.position()).normalize().scale(6);
                getMoveControl().setWantedPosition(getX() + weg.x, getY() + 1.5, getZ() + weg.z, 1.4);
            }
            return;
        }
        if (ziel != null && ziel.isAlive())
        {
            // Durch Waende zwickt sie nicht: Ohne freie Sicht sucht sie einen Weg aussen herum
            if (!getSensing().hasLineOfSight(ziel))
            {
                if (tickCount % 10 == 0)
                {
                    getNavigation().moveTo(ziel, 1.3);
                }
                return;
            }
            getMoveControl().setWantedPosition(ziel.getX(), ziel.getEyeY() - 0.3, ziel.getZ(), 1.3);
            if (zwickPause <= 0 && distanceToSqr(ziel.getX(), ziel.getEyeY() - 0.3, ziel.getZ()) < ZWICK_WEITE * ZWICK_WEITE)
            {
                zwicke(ziel);
            }
            return;
        }
        if ((tickCount + getId()) % BLUETE_TAKT == 0)
        {
            bluehe(sl);
        }
    }

    /** Leere Flasche: Die Fee kommt ins Glas. Nicht, solange sie zornig ist oder Beute traegt. */
    @Override
    protected InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (!stack.is(Items.GLASS_BOTTLE) || getTarget() != null || !beute.isEmpty())
        {
            return super.mobInteract(spieler, hand);
        }
        if (!level().isClientSide())
        {
            stack.consume(1, spieler);
            final ItemStack glas = new ItemStack(FremdeItems.FEE_IM_GLAS.get());
            if (!spieler.getInventory().add(glas))
            {
                spieler.drop(glas, false);
            }
            level().playSound(null, blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1f, 1.4f);
            discard();
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /** Das Diebesgut gehoert dem Spieler: Es faellt wie beim Allay auch dann, wenn die Spielregel doMobLoot aus ist. */
    @Override
    protected void dropEquipment()
    {
        super.dropEquipment();
        if (!beute.isEmpty())
        {
            spawnAtLocation(beute);
            beute = ItemStack.EMPTY;
        }
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        if (!beute.isEmpty())
        {
            tag.put("Beute", beute.save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        beute = tag.contains("Beute") ? ItemStack.parse(registryAccess(), tag.getCompound("Beute")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        super.registerControllers(controllers);
        controllers.add(Animationen.ausloeser(this, "zwicken", ZWICKEN));
    }
}
