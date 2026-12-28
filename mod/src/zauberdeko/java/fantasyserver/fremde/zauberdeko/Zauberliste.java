package fantasyserver.fremde.zauberdeko;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Zauber nach dem Vorbild der Fremden: Tauschwesen, Basilisk, Irrlichter, Wilde Jagd und Mondhirsch. Nur mit Iron's geladen. */
final class Zauberliste {
    private static final DeferredRegister<AbstractSpell> ZAUBER = DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY, ZauberDeko.MODID);

    private Zauberliste() {}

    static void register(IEventBus bus) {
        ZAUBER.register("tauschgriff", Tauschgriff::new);
        ZAUBER.register("basiliskenblick", Basiliskenblick::new);
        ZAUBER.register("irrlichtreigen", Irrlichtreigen::new);
        ZAUBER.register("wilde_jagd", WildeJagd::new);
        ZAUBER.register("mondlichtung", Mondlichtung::new);
        ZAUBER.register(bus);
    }

    /** Tauscht den Platz mit dem Ziel. Bosse stehen zu fest, sie nehmen nur Schaden. */
    static final class Tauschgriff extends EigenerZauber {
        Tauschgriff() {
            super("tauschgriff", SchoolRegistry.ENDER_RESOURCE, CastType.INSTANT, SpellRarity.UNCOMMON, 5, 18, 35, 5, 5, 2, 0);
            zielweite = 32;
        }

        @Override
        protected void wirke(ServerLevel l, int stufe, LivingEntity wer, MagicData daten) {
            LivingEntity z = ziel(l, daten);
            if (z == null || !z.isAlive()) return;
            Vec3 a = wer.position(), b = z.position();
            boolean tausch = !standhaft(z) && !z.isPassenger() && !z.isVehicle()
                    && l.noCollision(z, z.getBoundingBox().move(a.subtract(b)).deflate(0.05)) && l.noCollision(wer, wer.getBoundingBox().move(b.subtract(a)).deflate(0.05));
            if (tausch) {
                float yaw = wer.getYRot();
                wer.stopRiding();
                wer.teleportTo(b.x, b.y, b.z);
                z.teleportTo(a.x, a.y, a.z);
                // Der Zauberer schaut dorthin, wo er eben noch stand: So behaelt er das Ziel im Blick
                Vec3 r = a.subtract(b);
                wer.setYRot(r.horizontalDistanceSqr() < 0.01 ? yaw : (float) (Mth.atan2(r.z, r.x) * Mth.RAD_TO_DEG) - 90f);
                wer.setYHeadRot(wer.getYRot());
                if (wer instanceof net.minecraft.server.level.ServerPlayer p) p.connection.teleport(b.x, b.y, b.z, wer.getYRot(), wer.getXRot());
                wer.fallDistance = 0;
            }
            for (Vec3 o : new Vec3[]{a, b}) {
                Funken.wolke(l, ParticleTypes.REVERSE_PORTAL, o.add(0, 1, 0), 30, 0.3, 0.6, 0.05);
                klang(l, o, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.3f);
            }
            if (!gegner(wer, z)) return;
            schade(wer, z, kraft(stufe, wer));
            laehmen(z, 20);
        }

        @Override
        public List<MutableComponent> getUniqueInfo(int stufe, LivingEntity wer) {
            return List.of(zeile("schaden", kraft(stufe, wer)), zeile("weite", zielweite));
        }
    }

    /** Wer lange genug angesehen wird, versteinert fuer einen Moment. */
    static final class Basiliskenblick extends EigenerZauber {
        private static final int BIS_STEIN = 5;
        /** Je Zauberer: wen er ansieht und seit wie vielen Schlaegen. */
        private final Map<UUID, Map.Entry<UUID, Integer>> blick = new HashMap<>();

        Basiliskenblick() {
            super("basiliskenblick", SchoolRegistry.NATURE_RESOURCE, CastType.CONTINUOUS, SpellRarity.RARE, 5, 24, 6, 1, 2, 1, 100);
        }

        @Override
        protected void wirke(ServerLevel l, int stufe, LivingEntity wer, MagicData daten) {
            LivingEntity z = imBlick(l, wer, 18);
            if (z == null) {
                blick.remove(wer.getUUID());
                return;
            }
            Map.Entry<UUID, Integer> alt = blick.get(wer.getUUID());
            int n = alt != null && alt.getKey().equals(z.getUUID()) ? alt.getValue() + 1 : 1;
            blick.put(wer.getUUID(), Map.entry(z.getUUID(), n));
            schade(wer, z, kraft(stufe, wer));
            Vec3 m = z.getBoundingBox().getCenter();
            Funken.linie(l, Funken.staub(0xB4D65A, 0.8f), wer.getEyePosition().add(wer.getLookAngle().scale(0.8)).add(0, -0.15, 0), m, 0.7);
            Funken.wolke(l, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), m, 4 + n * 2, 0.3, 0.5, 0);
            z.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, Math.min(4, n - 1)));
            if (n % BIS_STEIN != 0) return;
            laehmen(z, 40 + stufe * 8);
            klang(l, z.position(), SoundEvents.STONE_PLACE, 1.4f, 0.5f);
            Funken.wolke(l, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), m, 40, 0.4, 0.7, 0.02);
        }

        @Override
        public void onServerCastComplete(net.minecraft.world.level.Level l, int stufe, LivingEntity wer, MagicData daten, boolean abbruch) {
            blick.remove(wer.getUUID());
            super.onServerCastComplete(l, stufe, wer, daten, abbruch);
        }

        @Override
        public List<MutableComponent> getUniqueInfo(int stufe, LivingEntity wer) {
            return List.of(zeile("schaden", kraft(stufe, wer)), zeile("dauer", 2 + stufe * 0.4));
        }

        @Override
        public Optional<SoundEvent> getCastStartSound() {
            return Optional.of(SoundEvents.GUARDIAN_ATTACK);
        }
    }

    /** Lichter kreisen um den Zauberer und stuerzen sich eines nach dem anderen auf den naechsten Feind. */
    static final class Irrlichtreigen extends EigenerZauber {
        private static final int DAUER = 300;

        Irrlichtreigen() {
            super("irrlichtreigen", SchoolRegistry.HOLY_RESOURCE, CastType.LONG, SpellRarity.UNCOMMON, 6, 25, 40, 8, 5, 1, 15);
        }

        private static int lichter(int stufe) {
            return 3 + stufe;
        }

        @Override
        protected void wirke(ServerLevel l, int stufe, LivingEntity wer, MagicData daten) {
            float k = kraft(stufe, wer);
            int n = lichter(stufe);
            var licht = new net.minecraft.world.level.block.state.BlockState[]{Blocks.OCHRE_FROGLIGHT.defaultBlockState(), Blocks.VERDANT_FROGLIGHT.defaultBlockState(), Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState()};
            for (int i = 0; i < n; i++) {
                int nr = i;
                LivingEntity[] ziel = {null};
                int[] jagt = {0};
                ZauberFeld.neu(l, wer.position().add(0, 1, 0), DAUER).block(licht[i % 3], 0.2f).lage(ZauberFeld.Lage.KREISEL).hell().takt(f -> {
                    int t = f.tickCount;
                    if (!f.da(wer)) {
                        f.discard();
                        return;
                    }
                    if (t % 3 == 0) Funken.wolke(l, ParticleTypes.END_ROD, f.position(), 1, 0.02, 0.02, 0.005);
                    if (ziel[0] == null) {
                        double a = t * 0.12 + nr * Math.PI * 2 / n;
                        f.setPos(wer.position().add(Math.cos(a) * 1.5, 1.1 + Math.sin(t * 0.1 + nr) * 0.4, Math.sin(a) * 1.5));
                        if (t < 15 + nr * 10 || t % 5 != 0) return;
                        ziel[0] = gegnerUm(l, wer, wer.position(), 12, 6).stream().filter(e -> e instanceof net.minecraft.world.entity.monster.Enemy || e == wer.getLastHurtMob() || e == wer.getLastHurtByMob())
                                .filter(wer::hasLineOfSight).min(java.util.Comparator.comparingDouble(f::distanceToSqr)).orElse(null);
                        if (ziel[0] != null) klang(l, f.position(), SoundEvents.ALLAY_THROW, 0.7f, 1.5f);
                        return;
                    }
                    if (!ziel[0].isAlive() || ziel[0].level() != l || ++jagt[0] > 60) {
                        ziel[0] = null;
                        jagt[0] = 0;
                        return;
                    }
                    Vec3 d = ziel[0].getBoundingBox().getCenter().subtract(f.position());
                    if (d.length() > 0.9) {
                        f.setPos(f.position().add(d.normalize().scale(Math.min(d.length(), 0.35 + jagt[0] * 0.05))));
                        return;
                    }
                    schade(wer, ziel[0], k);
                    Funken.wolke(l, ParticleTypes.END_ROD, f.position(), 14, 0.1, 0.1, 0.12);
                    klang(l, f.position(), SoundEvents.AMETHYST_BLOCK_BREAK, 1f, 1.4f);
                    f.discard();
                }).los();
            }
        }

        @Override
        public List<MutableComponent> getUniqueInfo(int stufe, LivingEntity wer) {
            return List.of(zeile("schaden", kraft(stufe, wer)), zeile("lichter", lichter(stufe)));
        }

        @Override
        public Optional<SoundEvent> getCastStartSound() {
            return Optional.of(SoundEvents.ALLAY_AMBIENT_WITH_ITEM);
        }
    }

    /** Geisterhunde hetzen nebeneinander voraus und reissen um, was im Weg steht. */
    static final class WildeJagd extends EigenerZauber {
        private static final ResourceLocation HUND = ZauberDeko.id("jagdhund");

        WildeJagd() {
            super("wilde_jagd", SchoolRegistry.EVOCATION_RESOURCE, CastType.LONG, SpellRarity.RARE, 5, 30, 55, 10, 9, 2, 20);
        }

        private static int hunde(int stufe) {
            return stufe < 3 ? 3 : 5;
        }

        @Override
        protected void wirke(ServerLevel l, int stufe, LivingEntity wer, MagicData daten) {
            float k = kraft(stufe, wer);
            Vec3 vor = Vec3.directionFromRotation(0, wer.getYRot()), seite = new Vec3(-vor.z, 0, vor.x);
            Set<UUID> getroffen = new HashSet<>();
            int n = hunde(stufe);
            for (int i = 0; i < n; i++) {
                int reihe = i - n / 2;
                Vec3 ab = wer.position().add(seite.scale(reihe * 1.4)).add(vor.scale(1 - Math.abs(reihe) * 0.6));
                ZauberFeld.neu(l, ab, 36).wesen(HUND, 1f).yaw(wer.getYRot()).fliegt(vor.scale(0.62)).takt(f -> {
                    Vec3 o = Utils.moveToRelativeGroundLevel(l, f.position().add(0, 0.6, 0), 2, 4);
                    if (l.getBlockState(BlockPos.containing(o.add(0, 0.5, 0))).isSuffocating(l, BlockPos.containing(o.add(0, 0.5, 0)))) {
                        Funken.wolke(l, ParticleTypes.SOUL, f.position().add(0, 0.5, 0), 8, 0.3, 0.3, 0.02);
                        f.discard();
                        return;
                    }
                    f.setPos(o);
                    if (f.tickCount % 2 == 0) Funken.wolke(l, ParticleTypes.SOUL, o.add(0, 0.4, 0), 1, 0.2, 0.2, 0.01);
                    if (f.tickCount % 12 == 1 + (reihe + n) % 3) klang(l, o, SoundEvents.WOLF_GROWL, 0.7f, 0.6f);
                    for (LivingEntity z : gegnerUm(l, wer, o, 1.1, 1.8)) {
                        if (!getroffen.add(z.getUUID()) || !schade(wer, z, k) || standhaft(z)) continue;
                        z.push(vor.x * 0.8, 0.35, vor.z * 0.8);
                        z.hurtMarked = true;
                    }
                }).los();
            }
        }

        @Override
        public List<MutableComponent> getUniqueInfo(int stufe, LivingEntity wer) {
            return List.of(zeile("schaden", kraft(stufe, wer)), zeile("laenge", 22));
        }

        @Override
        public Optional<SoundEvent> getCastStartSound() {
            return Optional.of(SoundEvents.WOLF_HOWL);
        }

        @Override
        public Optional<SoundEvent> getCastFinishSound() {
            return Optional.of(SoundEvents.RAID_HORN.value());
        }
    }

    /** Kreis aus Mondlicht: heilt Freunde, und Monster vergessen darin, wen sie jagen. Nachts staerker. */
    static final class Mondlichtung extends EigenerZauber {
        Mondlichtung() {
            super("mondlichtung", SchoolRegistry.HOLY_RESOURCE, CastType.LONG, SpellRarity.RARE, 5, 60, 70, 15, 2, 1, 30);
        }

        private static double radius(int stufe) {
            return 4 + stufe * 0.5;
        }

        private static int dauer(int stufe) {
            return (8 + stufe) * 20;
        }

        @Override
        protected void wirke(ServerLevel l, int stufe, LivingEntity wer, MagicData daten) {
            double r = radius(stufe);
            float k = kraft(stufe, wer) * 0.5f * (l.isNight() ? 1.5f : 1f);
            ZauberFeld.neu(l, wer.position(), dauer(stufe)).takt(f -> {
                Vec3 o = f.position();
                int t = f.tickCount;
                if (t % 4 == 0) Funken.ring(l, Funken.staub(0xCFE3FF, 1.1f), o.add(0, 0.1, 0), r, 14, t * 0.02);
                if (t % 3 == 0) Funken.wolke(l, ParticleTypes.END_ROD, o.add(0, 2.2, 0), 2, r * 0.45, 0.9, 0.002);
                if (t % 20 != 1) return;
                for (LivingEntity z : freundeUm(l, wer, o, r)) {
                    if (z.getHealth() >= z.getMaxHealth()) continue;
                    z.heal(k);
                    Funken.wolke(l, ParticleTypes.HEART, z.position().add(0, z.getBbHeight() + 0.2, 0), 1, 0.2, 0.1, 0);
                }
                for (LivingEntity z : gegnerUm(l, wer, o, r, 3)) {
                    if (standhaft(z)) continue;
                    z.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
                    if (z instanceof Mob m) {
                        m.setTarget(null);
                        m.setLastHurtByMob(null);
                        m.getNavigation().stop();
                    }
                }
            }).los();
        }

        @Override
        public List<MutableComponent> getUniqueInfo(int stufe, LivingEntity wer) {
            return List.of(zeile("heilung", kraft(stufe, wer) * 0.5), zeile("radius", radius(stufe)), zeile("dauer", dauer(stufe) / 20.0));
        }

        @Override
        public Optional<SoundEvent> getCastStartSound() {
            return Optional.of(SoundEvents.AMETHYST_BLOCK_RESONATE);
        }

        @Override
        public Optional<SoundEvent> getCastFinishSound() {
            return Optional.of(SoundEvents.BEACON_ACTIVATE);
        }
    }
}
