package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.inhalt.Fuerstenschatz;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.ArrayList;
import java.util.List;

/**
 * Dornenkoenigin (Fremdfuerst des Fruehlings, Wandelgewaechse).
 * <ul>
 *     <li>Ranken: Unter ihrem Ziel (in Phase 3 unter allen) raschelt der Boden {@link #VORWARNUNG} Ticks lang. Wer dann noch
 *     dort steht, haengt in einer {@link Dornenranke}.</li>
 *     <li>Pflanzen in der Naehe (Tag {@code fremde:naehrt_dornenkoenigin}) heilen sie. Pflanzen abbauen oder sie anzuenden hilft:
 *     Nach Feuerschaden heilt sie {@link #FEUER_PAUSE} Ticks lang nicht.</li>
 *     <li>Gefolge: Dornlinge.</li>
 * </ul>
 */
public class Dornenkoenigin extends Fremdfuerst
{
    public static final TagKey<Block> NAEHRT = TagKey.create(Registries.BLOCK, Fremde.id("naehrt_dornenkoenigin"));
    public static final int RANKEN_PAUSE = 160;
    public static final int RANKEN_PAUSE_ZORN = 100;
    public static final int VORWARNUNG = 20;
    public static final double RANKEN_WEITE = 24;
    public static final double RANKEN_RADIUS = 1.5;
    public static final int HEIL_TAKT = 40;
    public static final int HEIL_RADIUS = 6;
    public static final float HEIL_MAX = 4f;
    public static final int FEUER_PAUSE = 100;
    public static final float FEUER_FAKTOR = 1.25f;
    private static final RawAnimation RANKEN = RawAnimation.begin().thenPlay("misc.ranken");
    private static final RawAnimation RUFEN = RawAnimation.begin().thenPlay("misc.rufen");

    private final List<Vec3> stellen = new ArrayList<>();
    private int rankenUhr = 60;
    private int vorwarnung;
    private int feuer;

    public Dornenkoenigin(final EntityType<? extends Dornenkoenigin> typ, final Level level)
    {
        super(typ, level, BossEvent.BossBarColor.GREEN);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 300).add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 10).add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected EntityType<? extends Mob> gefolgeTyp()
    {
        return FremdeEntities.DORNLING.get();
    }

    @Override
    protected int gefolgeJeRuf()
    {
        return 3;
    }

    @Override
    protected int gefolgeMax()
    {
        return 6;
    }

    @Override
    protected SoundEvent rufKlang()
    {
        return FremdeSounds.DORNENKOENIGIN_RUFEN.get();
    }

    // ---------------------------------------------------------------- Kampf

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (feuer > 0)
        {
            feuer--;
        }
        if (vorwarnung > 0 && level() instanceof ServerLevel sl)
        {
            if (vorwarnung % 4 == 0)
            {
                stellen.forEach(s -> sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROSE_BUSH.defaultBlockState()),
                        s.x, s.y + 0.1, s.z, 12, RANKEN_RADIUS / 2, 0.05, RANKEN_RADIUS / 2, 0.02));
            }
            if (--vorwarnung == 0)
            {
                zupacken(sl);
            }
        }
    }

    @Override
    protected void kampf(final ServerLevel level, final LivingEntity ziel)
    {
        if (--rankenUhr <= 0 && distanceTo(ziel) < RANKEN_WEITE)
        {
            ranken(level, ziel);
        }
        if (tickCount % HEIL_TAKT == 0 && feuer <= 0 && getHealth() < getMaxHealth())
        {
            final float menge = heilung(pflanzen());
            if (menge > 0)
            {
                heal(menge);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.5, getZ(), 12, 0.8, 1.2, 0.8, 0);
            }
        }
    }

    /** Kuendigt Ranken an: unter dem Ziel, in Phase 3 unter allen Gegnern in Reichweite. */
    public void ranken(final ServerLevel level, final LivingEntity ziel)
    {
        rankenUhr = phase() >= 3 ? RANKEN_PAUSE_ZORN : RANKEN_PAUSE;
        vorwarnung = VORWARNUNG;
        stellen.clear();
        stellen.add(ziel.position());
        if (phase() >= 3)
        {
            gegner(RANKEN_WEITE).stream().filter(p -> p != ziel).forEach(p -> stellen.add(p.position()));
        }
        triggerAnim("ausloeser", "ranken");
        stellen.forEach(s -> level.playSound(null, s.x, s.y, s.z, FremdeSounds.DORNENKOENIGIN_RANKEN.get(), SoundSource.HOSTILE, 1.5f, 1f));
    }

    private void zupacken(final ServerLevel level)
    {
        for (final Vec3 s : stellen)
        {
            level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(s, RANKEN_RADIUS * 2, 3, RANKEN_RADIUS * 2), this::fesselbar)
                    .forEach(l -> {
                        if (Eisnetz.fesseln(level, l, FremdeEntities.DORNENRANKE.get()) instanceof Dornenranke r)
                        {
                            r.stich(skaliert(Dornenranke.STICH));
                        }
                    });
        }
        stellen.clear();
    }

    private boolean fesselbar(final LivingEntity l)
    {
        if (l instanceof Player p)
        {
            return !p.isCreative() && !p.isSpectator() && erreichbar(p) && !Fuerstenschatz.traegt(p, FremdeItems.DORNENKRONE.get());
        }
        return l == getTarget();
    }

    /** Pflanzen im Umkreis, die sie naehren. */
    public int pflanzen()
    {
        int n = 0;
        for (final BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-HEIL_RADIUS, -2, -HEIL_RADIUS),
                blockPosition().offset(HEIL_RADIUS, 3, HEIL_RADIUS)))
        {
            if (level().getBlockState(p).is(NAEHRT))
            {
                n++;
            }
        }
        return n;
    }

    /** Ein halber Lebenspunkt je Pflanze, hoechstens {@link #HEIL_MAX}. */
    public static float heilung(final int pflanzen)
    {
        return Math.min(HEIL_MAX, pflanzen * 0.5f);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean brennt = quelle.is(DamageTypeTags.IS_FIRE);
        final boolean getroffen = super.hurt(quelle, brennt ? menge * FEUER_FAKTOR : menge);
        if (getroffen && brennt)
        {
            feuer = FEUER_PAUSE;
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- Klang und Bewegung

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.DORNENKOENIGIN_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.DORNENKOENIGIN_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.DORNENKOENIGIN_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_SWING);
        controllers.add(Animationen.ausloeser(this, "rufen", RUFEN).triggerableAnim("ranken", RANKEN));
    }
}
