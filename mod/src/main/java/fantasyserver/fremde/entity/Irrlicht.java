package fantasyserver.fremde.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

/**
 * Irrlicht (Grenzland, passiv, nachts). Schwebt vor dem Spieler her und verlischt bei Beruehrung. Unverwundbar.
 * <p>
 * Fuehren: Sobald ein Spieler in der Naehe ist, waehlt es ein Ziel 35 bis 60 Bloecke entfernt (nie in Zivilisation) und schwebt
 * vor dem Spieler dorthin. Kommt der Spieler auf 5 Bloecke heran, verlischt es:
 * <ul>
 *     <li>blau: Dort steht ein Versteck (Lootr-Kiste, sonst Vanilla-Kiste) mit der Loot-Tabelle fremde:versteck/ring_N.</li>
 *     <li>rot: Ein Hinterhalt aus feindlichen Wesen, die diesen Ring schon erreicht haben.</li>
 * </ul>
 * Wer es vorher beruehrt, loescht es aus (zaehlt als Kill), und das Ziel ist verloren.
 */
public class Irrlicht extends PathfinderMob implements GeoEntity, Variantentraeger
{
    public static final int BLAU = 0;
    public static final int ROT = 1;
    /** Seltene Variante: fuehrt immer zu einem Versteck mit besserer Beute (fremde:versteck/gruen). */
    public static final int GRUEN = 2;
    public static final String GRUENES_IRRLICHT = "gruenes_irrlicht";
    private static final DustParticleOptions STAUB_GRUEN = new DustParticleOptions(new Vector3f(0.5f, 1f, 0.45f), 0.8f);
    private static final EntityDataAccessor<Integer> VARIANTE = SynchedEntityData.defineId(Irrlicht.class, EntityDataSerializers.INT);
    private static final DustParticleOptions STAUB_BLAU = new DustParticleOptions(new Vector3f(0.45f, 0.8f, 1f), 0.8f);
    private static final DustParticleOptions STAUB_ROT = new DustParticleOptions(new Vector3f(1f, 0.45f, 0.3f), 0.8f);

    public static final int ZIEL_MIN = 35;
    public static final int ZIEL_ZUFALL = 25;
    public static final double ANKUNFT = 5;
    private static final net.minecraft.resources.ResourceLocation LOOTR_KISTE = net.minecraft.resources.ResourceLocation.parse("lootr:lootr_chest");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private BlockPos ziel;
    private boolean zielGesucht;

    public Irrlicht(final EntityType<? extends Irrlicht> type, final Level level)
    {
        super(type, level);
        moveControl = new Gleiten(this);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 1).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FLYING_SPEED, 0.35);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        final FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(VARIANTE, BLAU);
    }

    public int farbe()
    {
        return entityData.get(VARIANTE);
    }

    public void setzeVariante(final int v)
    {
        entityData.set(VARIANTE, v == ROT || v == GRUEN ? v : BLAU);
    }

    @Override
    public String variante()
    {
        return farbe() == GRUEN ? GRUENES_IRRLICHT : "";
    }

    @Override
    public void setzeVariante(final String variante)
    {
        if (GRUENES_IRRLICHT.equals(variante))
        {
            setzeVariante(GRUEN);
        }
        else if (farbe() == GRUEN)
        {
            setzeVariante(BLAU);
        }
    }

    private DustParticleOptions staub()
    {
        return farbe() == ROT ? STAUB_ROT : farbe() == GRUEN ? STAUB_GRUEN : STAUB_BLAU;
    }

    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance schwierigkeit, final MobSpawnType grund,
                                        final SpawnGroupData daten)
    {
        setzeVariante(getRandom().nextBoolean() ? ROT : BLAU);
        return super.finalizeSpawn(level, schwierigkeit, grund, daten);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(1, new VorausSchwebenGoal());
        goalSelector.addGoal(2, new UmherSchwebenGoal());
    }

    @Override
    public boolean isInvulnerableTo(final DamageSource quelle)
    {
        return !quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean causeFallDamage(final float distanz, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            if (getRandom().nextInt(3) == 0)
            {
                level().addParticle(staub(), getRandomX(0.4), getY() + 0.5 + getRandom().nextDouble() * 0.3,
                        getRandomZ(0.4), 0, 0.01, 0);
            }
            return;
        }
        // Der Abstand zaehlt bis zu den Fuessen des Spielers, das Licht schwebt aber auf Kopfhoehe: grob suchen, genau pruefen
        final Player beruehrt = level().getNearestPlayer(getX(), getY(), getZ(), 3,
                p -> !p.isSpectator() && p.getBoundingBox().inflate(0.2).intersects(getBoundingBox()));
        if (beruehrt != null)
        {
            verloeschen((ServerLevel) level(), beruehrt);
        }
    }

    /**
     * Verlischt mit einem Lichtblitz. Zaehlt als Kill fuers Zurueckdraengen, wenn ein Spieler es beruehrt hat.
     */
    public void verloeschen(final ServerLevel level, final net.minecraft.world.entity.Entity spieler)
    {
        fantasyserver.fremde.wesen.Zurueckdraengen.getoetet(this, spieler);
        fantasyserver.fremde.bestiarium.Bestiarium.getoetet(this, spieler);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.5, getZ(), 15, 0.2, 0.2, 0.2, 0.05);
        level.sendParticles(staub(), getX(), getY() + 0.5, getZ(), 20, 0.3, 0.3, 0.3, 0);
        level.playSound(null, blockPosition(), fantasyserver.fremde.inhalt.FremdeSounds.IRRLICHT_VERLOESCHEN.get(), SoundSource.NEUTRAL, 1f, 1f);
        discard();
    }

    /** Ein Licht hat keine Vorderseite: Es dreht sich nie. */
    @Override
    public void tick()
    {
        super.tick();
        setYRot(0);
        yRotO = 0;
        setXRot(0);
        xRotO = 0;
        yBodyRot = 0;
        yBodyRotO = 0;
        yHeadRot = 0;
        yHeadRotO = 0;
    }

    /** Gleitet gleichmaessig dahin, wie an einem Faden gezogen, und kommt ebenso sacht zum Stehen. Startwerte. */
    private static final class Gleiten extends net.minecraft.world.entity.ai.control.MoveControl
    {
        private static final double TEMPO = 0.6;

        Gleiten(final Irrlicht licht)
        {
            super(licht);
        }

        @Override
        public void tick()
        {
            mob.setNoGravity(true);
            Vec3 soll = Vec3.ZERO;
            if (operation == Operation.MOVE_TO)
            {
                operation = Operation.WAIT;
                final Vec3 hin = new Vec3(wantedX - mob.getX(), wantedY - mob.getY(), wantedZ - mob.getZ());
                final double weit = hin.length();
                if (weit > 0.05)
                {
                    soll = hin.scale(Math.min(weit * 0.3, speedModifier * mob.getAttributeValue(Attributes.FLYING_SPEED) * TEMPO) / weit);
                }
            }
            mob.setDeltaMovement(mob.getDeltaMovement().lerp(soll, 0.12));
        }
    }

    // ---------------------------------------------------------------- Fuehren

    public BlockPos ziel()
    {
        return ziel;
    }

    public void setzeZiel(final BlockPos pos)
    {
        ziel = pos;
        zielGesucht = true;
    }

    /**
     * Sucht ein Ziel an der Oberflaeche, ausserhalb jeder Zivilisation, nicht im Wasser.
     */
    public static java.util.Optional<BlockPos> zielSuchen(final ServerLevel level, final BlockPos mitte, final net.minecraft.util.RandomSource zufall)
    {
        for (int i = 0; i < 12; i++)
        {
            final double winkel = zufall.nextDouble() * Math.PI * 2;
            final double abstand = ZIEL_MIN + zufall.nextDouble() * ZIEL_ZUFALL;
            final BlockPos xz = BlockPos.containing(mitte.getX() + Math.cos(winkel) * abstand, mitte.getY(), mitte.getZ() + Math.sin(winkel) * abstand);
            if (!level.isLoaded(xz))
            {
                continue;
            }
            final BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, xz);
            if (level.getBlockState(p).canBeReplaced() && level.getFluidState(p).isEmpty() && level.getFluidState(p.below()).isEmpty()
                    && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)
                    && fantasyserver.fremde.zivil.Zivilisation.grad(level, p) <= 0)
            {
                return java.util.Optional.of(p);
            }
        }
        return java.util.Optional.empty();
    }

    /**
     * Der Spieler ist am Ziel: Versteck oder Hinterhalt, danach verlischt das Irrlicht (kein Kill).
     */
    public void ankommen(final ServerLevel level, final Player spieler)
    {
        if (farbe() == ROT)
        {
            hinterhalt(level, ziel, spieler);
        }
        else if (farbe() == GRUEN)
        {
            versteckAnlegen(level, ziel, getRandom(), VERSTECK_GRUEN);
        }
        else
        {
            versteckAnlegen(level, ziel, getRandom());
        }
        level.playSound(null, ziel, fantasyserver.fremde.inhalt.FremdeSounds.IRRLICHT_ZIEL.get(), SoundSource.NEUTRAL, 1f, farbe() == ROT ? 0.7f : 1.2f);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.5, getZ(), 15, 0.2, 0.2, 0.2, 0.05);
        level.sendParticles(staub(), getX(), getY() + 0.5, getZ(), 20, 0.3, 0.3, 0.3, 0);
        discard();
    }

    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> VERSTECK_GRUEN =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, fantasyserver.fremde.Fremde.id("versteck/gruen"));

    public static BlockPos versteckAnlegen(final ServerLevel level, final BlockPos pos, final net.minecraft.util.RandomSource zufall)
    {
        return versteckAnlegen(level, pos, zufall, null);
    }

    public static net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> versteckLoot(final int ring)
    {
        return net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                fantasyserver.fremde.Fremde.id("versteck/ring_" + Math.max(1, Math.min(4, ring))));
    }

    /**
     * Stellt eine Kiste mit der Loot-Tabelle des Rings auf. Mit Lootr eine Lootr-Kiste (eigene Beute je Spieler).
     *
     * @return Ort der Kiste oder null
     */
    /**
     * @param loot eigene Loot-Tabelle oder null (dann die des Rings)
     */
    public static BlockPos versteckAnlegen(final ServerLevel level, final BlockPos pos, final net.minecraft.util.RandomSource zufall,
                                           final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> loot)
    {
        BlockPos p = pos;
        if (!level.getBlockState(p).canBeReplaced())
        {
            p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
            if (!level.getBlockState(p).canBeReplaced())
            {
                return null;
            }
        }
        final net.minecraft.world.level.block.Block kiste = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(LOOTR_KISTE)
                .orElse(net.minecraft.world.level.block.Blocks.CHEST);
        net.minecraft.world.level.block.state.BlockState s = kiste.defaultBlockState();
        if (s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING))
        {
            s = s.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,
                    net.minecraft.core.Direction.Plane.HORIZONTAL.getRandomDirection(zufall));
        }
        level.setBlock(p, s, 3);
        final int ring = fantasyserver.fremde.welt.Ringe.ring(fantasyserver.fremde.welt.Ringe.ringWert(level, p));
        net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, zufall, p, loot != null ? loot : versteckLoot(ring));
        return p;
    }

    /**
     * Ruft feindliche Wesen, die diesen Ring schon erreicht haben, rund um das Ziel herbei. Sie haben den Spieler sofort im Visier.
     *
     * @return Anzahl der Angreifer
     */
    public static int hinterhalt(final ServerLevel level, final BlockPos pos, final Player spieler)
    {
        final java.util.List<fantasyserver.fremde.wesen.WesenDefinition> feinde =
                hinterhaltFeinde(level, fantasyserver.fremde.welt.Ringe.ring(fantasyserver.fremde.welt.Ringe.ringWert(level, pos)));
        if (feinde.isEmpty())
        {
            return 0;
        }
        final var zufall = level.getRandom();
        final var def = feinde.get(zufall.nextInt(feinde.size()));
        final var typ = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(def.entity());
        final var stufe = fantasyserver.fremde.unruhe.Unruhe.stufe(level, pos);
        final int anzahl = Math.max(2, fantasyserver.fremde.spawn.Spawner.gruppe(def, stufe, zufall));
        int n = 0;
        for (int i = 0; i < anzahl * 4 && n < anzahl; i++)
        {
            final double winkel = zufall.nextDouble() * Math.PI * 2;
            final double abstand = 4 + zufall.nextDouble() * 4;
            final BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    BlockPos.containing(pos.getX() + Math.cos(winkel) * abstand, pos.getY(), pos.getZ() + Math.sin(winkel) * abstand));
            if (fantasyserver.fremde.spawn.Spawner.spawne(level, typ, p, net.minecraft.world.entity.MobSpawnType.EVENT, mob -> {
                if (spieler != null && !spieler.isCreative() && !spieler.isSpectator())
                {
                    mob.setTarget(spieler);
                }
            }) != null)
            {
                n++;
            }
        }
        return n;
    }

    /** Die Arten, aus denen der Hinterhalt in diesem Ring waehlt. Nie ein Fremdfuerst. */
    public static java.util.List<fantasyserver.fremde.wesen.WesenDefinition> hinterhaltFeinde(final ServerLevel level, final int ring)
    {
        final java.util.List<fantasyserver.fremde.wesen.WesenDefinition> feinde = new java.util.ArrayList<>();
        for (final fantasyserver.fremde.wesen.WesenDefinition def : fantasyserver.fremde.wesen.WesenRegister.alle(fantasyserver.fremde.welt.Welt.OBERWELT))
        {
            // Wasserwesen (orte "wasser", "see", "hoehlensee") und Hoehlenwesen (orte "hoehle") nicht: Das Versteck liegt an Land, unter freiem Himmel. Himmelsjaeger (orte "himmel") jagen nur Fliegende.
            // Fremdfuersten haben eigene Regeln (Fuersten).
            // Wesen ausserhalb der Stufen nie (08, Abschnitt 7)
            if (fantasyserver.fremde.spawn.Ruhe.feindlich(def) && !fantasyserver.fremde.fuerst.Fuersten.istFuerst(def) && !def.ausserhalb()
                    && !def.daten().orte().contains("wasser") && !def.daten().orte().contains("see")
                    && !def.daten().orte().contains("hoehlensee") && !def.daten().orte().contains("hoehle") && !def.daten().orte().contains("himmel")
                    && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(def.entity())
                    && fantasyserver.fremde.wesen.Front.grundfront(level.getServer(), def) <= ring)
            {
                feinde.add(def);
            }
        }
        return feinde;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variante", farbe());
        if (ziel != null)
        {
            tag.put("Ziel", net.minecraft.nbt.NbtUtils.writeBlockPos(ziel));
        }
        tag.putBoolean("ZielGesucht", zielGesucht);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        setzeVariante(tag.getInt("Variante"));
        ziel = net.minecraft.nbt.NbtUtils.readBlockPos(tag, "Ziel").orElse(null);
        zielGesucht = tag.getBoolean("ZielGesucht");
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound()
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.IRRLICHT_RUF.get();
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 160;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        // Ob es steht oder gleitet, sieht man ihm nicht an: Es brennt immer gleich
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(software.bernie.geckolib.constant.DefaultAnimations.IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }

    /**
     * Ziel in Hoehe 1 bis 3 ueber dem Boden.
     */
    private Vec3 schwebeZiel(final double x, final double z)
    {
        final BlockPos boden = level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, getY(), z));
        final double y = Math.min(getY() + 3, boden.getY() + 1.0 + getRandom().nextDouble() * 2);
        return new Vec3(x, y, z);
    }

    /**
     * Haelt sich 5 bis 8 Bloecke vor dem naechsten Spieler auf, als wolle es ihn fuehren.
     */
    private class VorausSchwebenGoal extends Goal
    {
        private Player spieler;
        private int neu;
        private int suche;

        VorausSchwebenGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            spieler = level().getNearestPlayer(Irrlicht.this, 16);
            return spieler != null && !spieler.isSpectator();
        }

        @Override
        public void tick()
        {
            // Ohne Ziel (alles ringsum besiedelt, unter Wasser oder nicht geladen) nach 10 Sekunden erneut suchen
            if (!zielGesucht || ziel == null && --suche <= 0)
            {
                zielGesucht = true;
                suche = 100;
                ziel = zielSuchen((ServerLevel) level(), blockPosition(), getRandom()).orElse(null);
            }
            if (ziel != null && Math.hypot(spieler.getX() - (ziel.getX() + 0.5), spieler.getZ() - (ziel.getZ() + 0.5)) < ANKUNFT)
            {
                ankommen((ServerLevel) level(), spieler);
                return;
            }
            // Eigener Zaehler: Goals laufen nur jeden zweiten Tick, ein Takt nach tickCount traefe bei der Haelfte aller Lichter nie
            if (--neu > 0 && !getNavigation().isDone())
            {
                return;
            }
            neu = 10;
            final double abstand = distanceTo(spieler);
            if (abstand > 4.5 && abstand < 10 && (ziel == null || naeherAmZiel()))
            {
                getNavigation().stop();
                return;
            }
            final Vec3 weg = ziel != null
                    ? new Vec3(ziel.getX() + 0.5 - spieler.getX(), 0, ziel.getZ() + 0.5 - spieler.getZ())
                    : position().subtract(spieler.position()).multiply(1, 0, 1);
            final double laenge = weg.length();
            final Vec3 richtung = laenge < 0.1 ? new Vec3(1, 0, 0) : weg.scale(1 / laenge);
            final double vor = ziel != null ? Math.min(7, laenge) : 7;
            final Vec3 punkt = schwebeZiel(spieler.getX() + richtung.x * vor, spieler.getZ() + richtung.z * vor);
            getNavigation().moveTo(punkt.x, punkt.y, punkt.z, 1.0);
        }

        /**
         * Schwebt das Irrlicht zwischen Spieler und Ziel (es muss nicht weiter)?
         */
        private boolean naeherAmZiel()
        {
            final double eigen = Math.hypot(getX() - ziel.getX() - 0.5, getZ() - ziel.getZ() - 0.5);
            final double sp = Math.hypot(spieler.getX() - ziel.getX() - 0.5, spieler.getZ() - ziel.getZ() - 0.5);
            return eigen < sp - 3;
        }
    }

    private class UmherSchwebenGoal extends Goal
    {
        UmherSchwebenGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            return getNavigation().isDone() && getRandom().nextInt(20) == 0;
        }

        @Override
        public boolean canContinueToUse()
        {
            return getNavigation().isInProgress();
        }

        @Override
        public void start()
        {
            final Vec3 ziel = schwebeZiel(getX() + getRandom().nextInt(13) - 6, getZ() + getRandom().nextInt(13) - 6);
            getNavigation().moveTo(ziel.x, ziel.y, ziel.z, 0.7);
        }
    }
}
