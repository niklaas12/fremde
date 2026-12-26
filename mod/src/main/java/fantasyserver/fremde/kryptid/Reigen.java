package fantasyserver.fremde.kryptid;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.Elfentanz;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Der Tanz im Elfenring ({@link Elfentanz}). Ein Taenzer dreht sich {@link #DAUER} Ticks im Kreis, kann nichts tun und nimmt keinen
 * Schaden. Ein Mitspieler kann ihn per Rechtsklick herausziehen, dann geht ihm nichts verloren. Wer zu Ende tanzt, hat Zeit verloren:
 * Hunger leer, alle Effekte vorbei, und die Felder um sein Bett sind gewachsen. Dazu gibt es ein Geschenk der Elfen. Die Weltzeit
 * bleibt unberuehrt, damit der Tanz auf einem Server niemand anderen trifft. Alle Zahlen sind Startwerte (10-kryptiden.md, Feenvolk).
 */
public final class Reigen
{
    public static final int DAUER = 600;
    /** Abstand der Taenzer von der Mitte. */
    public static final double RADIUS = 1.9;
    /** Eine Runde dauert 8 Sekunden, wie die Animation. */
    public static final double WINKEL_JE_TICK = 2 * Math.PI / 160;
    public static final int FELD_WEITE = 8;
    public static final int FELD_HOEHE = 3;
    public static final ResourceKey<LootTable> GESCHENK = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("gameplay/elfengeschenk"));

    /** Hoehen, auf denen ein Taenzer nach dem Tanz neben dem Ring stehen darf, die liebste zuerst. */
    private static final int[] STUFEN = {0, 1, -1, 2, -2, 3, -3};

    private record Tanz(UUID ring, ResourceKey<Level> dim, Vec3 mitte, double winkel, long start)
    {
    }

    private static final Map<UUID, Tanz> TAENZER = new HashMap<>();

    private Reigen()
    {
    }

    public static void register()
    {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Reigen::onSchaden);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Reigen::onPacken);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock e) -> sperre(e.getEntity(), e));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickItem e) -> sperre(e.getEntity(), e));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteractSpecific e) -> sperre(e.getEntity(), e));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickBlock e) -> sperre(e.getEntity(), e));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((AttackEntityEvent e) -> sperre(e.getEntity(), e));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((BlockEvent.BreakEvent e) -> sperre(e.getPlayer(), e));
    }

    public static boolean tanzt(final Player p)
    {
        return TAENZER.containsKey(p.getUUID());
    }

    public static boolean hatTaenzer(final Elfentanz ring)
    {
        return TAENZER.values().stream().anyMatch(t -> t.ring().equals(ring.getUUID()));
    }

    /** Wie viele Ticks dieser Spieler schon tanzt, -1 wenn er nicht tanzt. */
    public static long getanzt(final ServerPlayer p)
    {
        final Tanz t = TAENZER.get(p.getUUID());
        return t == null ? -1 : p.getServer().getTickCount() - t.start();
    }

    /** Der Spieler wird in den Reigen gezogen. */
    public static void beginne(final ServerLevel level, final Elfentanz ring, final ServerPlayer p)
    {
        ring.merke(p.getUUID());
        p.stopRiding();
        p.closeContainer();
        final double winkel = Math.atan2(p.getX() - ring.getX(), -(p.getZ() - ring.getZ()));
        TAENZER.put(p.getUUID(), new Tanz(ring.getUUID(), level.dimension(), ring.position(), winkel, level.getServer().getTickCount()));
        p.displayClientMessage(Component.translatable("elfentanz.fremde.tanzt"), true);
        level.playSound(null, ring.blockPosition(), FremdeSounds.ELFENTANZ_RUF.get(), SoundSource.NEUTRAL, 1.2f, 1f);
        Kryptiden.erfahren(p, ring, BestiariumWissen.GESICHTET);
    }

    public static void onServerTick(final MinecraftServer server)
    {
        if (TAENZER.isEmpty())
        {
            return;
        }
        final long tick = server.getTickCount();
        for (final Map.Entry<UUID, Tanz> e : List.copyOf(TAENZER.entrySet()))
        {
            final Tanz t = e.getValue();
            final ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null || !p.isAlive() || p.isSpectator() || p.level().dimension() != t.dim())
            {
                TAENZER.remove(e.getKey());
                leer(server.getLevel(t.dim()), t.ring());
                continue;
            }
            final long dauer = tick - t.start();
            if (dauer >= DAUER)
            {
                ende(p, null);
                continue;
            }
            final double w = t.winkel() + dauer * WINKEL_JE_TICK;
            final Vec3 ort = t.mitte().add(Math.sin(w) * RADIUS, 0, -Math.cos(w) * RADIUS);
            p.connection.teleport(ort.x, ort.y, ort.z, (float) Math.toDegrees(w), 0f);
            p.resetFallDistance();
            if (dauer % 10 == 0)
            {
                p.serverLevel().sendParticles(ParticleTypes.NOTE, ort.x, ort.y + 2.2, ort.z, 1, 0, 0, 0, p.getRandom().nextDouble());
            }
        }
    }

    /**
     * Der Tanz endet: zu Ende getanzt ({@code retter == null}) oder herausgezogen. Der Taenzer steht danach ausserhalb des Rings.
     * Ist er der letzte Taenzer, vergeht der Ring.
     */
    public static void ende(final ServerPlayer p, final ServerPlayer retter)
    {
        final Tanz t = TAENZER.remove(p.getUUID());
        if (t == null)
        {
            return;
        }
        final ServerLevel level = p.serverLevel();
        final Vec3 weg = new Vec3(p.getX() - t.mitte().x, 0, p.getZ() - t.mitte().z);
        final Vec3 richtung = weg.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : weg.normalize();
        final Vec3 draussen = draussen(level, p, t.mitte(), richtung);
        p.connection.teleport(draussen.x, draussen.y, draussen.z, p.getYRot(), 0f);
        if (retter == null)
        {
            verloreneZeit(p);
            geschenk(level, p);
            p.displayClientMessage(Component.translatable("elfentanz.fremde.erwacht"), false);
        }
        else
        {
            p.displayClientMessage(Component.translatable("elfentanz.fremde.herausgezogen", retter.getDisplayName()), true);
            retter.displayClientMessage(Component.translatable("elfentanz.fremde.gerettet", p.getDisplayName()), true);
        }
        leer(level, t.ring());
    }

    /** Ist der letzte Taenzer fort (auch abgemeldet oder in einer anderen Dimension), vergeht der Ring. */
    private static void leer(final ServerLevel level, final UUID ring)
    {
        if (level != null && level.getEntity(ring) instanceof Elfentanz e && !hatTaenzer(e))
        {
            e.vergehe();
        }
    }

    /** Freier Stand neben dem Ring, am Hang etwas hoeher oder tiefer. Ist dort kein Platz, bleibt der Taenzer in der Mitte stehen. */
    private static Vec3 draussen(final ServerLevel level, final ServerPlayer p, final Vec3 mitte, final Vec3 richtung)
    {
        final EntityDimensions masse = p.getDimensions(Pose.STANDING);
        final Vec3 eben = mitte.add(richtung.scale(Elfentanz.RING + 1.5));
        for (final int dy : STUFEN)
        {
            final Vec3 v = eben.add(0, dy, 0);
            if (level.noCollision(p, masse.makeBoundingBox(v)) && !level.noCollision(p, masse.makeBoundingBox(v.add(0, -1, 0))))
            {
                return v;
            }
        }
        return level.noCollision(p, masse.makeBoundingBox(eben)) ? eben : mitte;
    }

    /** Ein Spieler schlaegt in den Ring: Die Elfen fliehen, alle Taenzer kommen frei wie herausgezogen. */
    public static void zerreisse(final ServerLevel level, final Elfentanz ring)
    {
        for (final Map.Entry<UUID, Tanz> e : List.copyOf(TAENZER.entrySet()))
        {
            final ServerPlayer p = level.getServer().getPlayerList().getPlayer(e.getKey());
            if (e.getValue().ring().equals(ring.getUUID()))
            {
                TAENZER.remove(e.getKey());
                if (p != null)
                {
                    p.displayClientMessage(Component.translatable("elfentanz.fremde.zerrissen"), true);
                }
            }
        }
        ring.vergehe();
    }

    /** Hunger und Saettigung leer, alle Effekte vorbei, die Felder ums Bett gewachsen. */
    public static int verloreneZeit(final ServerPlayer p)
    {
        p.getFoodData().setFoodLevel(0);
        p.getFoodData().setSaturation(0);
        p.removeAllEffects();
        final BlockPos bett = p.getRespawnPosition();
        final ServerLevel level = p.getServer().getLevel(p.getRespawnDimension());
        return bett == null || level == null ? 0 : felder(level, bett);
    }

    /** Laesst alle Feldfruechte um diesen Ort ausreifen. */
    public static int felder(final ServerLevel level, final BlockPos mitte)
    {
        int gewachsen = 0;
        for (final BlockPos pos : BlockPos.betweenClosed(mitte.offset(-FELD_WEITE, -FELD_HOEHE, -FELD_WEITE), mitte.offset(FELD_WEITE, FELD_HOEHE, FELD_WEITE)))
        {
            final BlockState alt = level.getBlockState(pos);
            final BlockState neu = gereift(alt);
            if (neu != null && neu != alt)
            {
                level.setBlock(pos, neu, 2);
                gewachsen++;
            }
        }
        return gewachsen;
    }

    private static BlockState gereift(final BlockState s)
    {
        if (s.getBlock() instanceof CropBlock c)
        {
            return c.getStateForAge(c.getMaxAge());
        }
        if (s.getBlock() instanceof StemBlock)
        {
            return s.setValue(StemBlock.AGE, StemBlock.MAX_AGE);
        }
        if (s.getBlock() instanceof SweetBerryBushBlock)
        {
            return s.setValue(SweetBerryBushBlock.AGE, SweetBerryBushBlock.MAX_AGE);
        }
        if (s.getBlock() instanceof CocoaBlock)
        {
            return s.setValue(CocoaBlock.AGE, CocoaBlock.MAX_AGE);
        }
        if (s.getBlock() instanceof NetherWartBlock)
        {
            return s.setValue(NetherWartBlock.AGE, NetherWartBlock.MAX_AGE);
        }
        return null;
    }

    private static void geschenk(final ServerLevel level, final ServerPlayer p)
    {
        final LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, p.position())
                .withParameter(LootContextParams.THIS_ENTITY, p).create(LootContextParamSets.GIFT);
        for (final ItemStack s : level.getServer().reloadableRegistries().getLootTable(GESCHENK).getRandomItems(params))
        {
            if (!p.getInventory().add(s))
            {
                p.drop(s, false);
            }
        }
    }

    private static void onSchaden(final LivingIncomingDamageEvent e)
    {
        if (e.getEntity() instanceof ServerPlayer p && tanzt(p))
        {
            e.setCanceled(true);
        }
    }

    /** Rechtsklick auf einen Taenzer zieht ihn heraus, wenn der Packende selbst nicht tanzt. */
    private static void onPacken(final PlayerInteractEvent.EntityInteract e)
    {
        if (e.getLevel().isClientSide() || !(e.getEntity() instanceof ServerPlayer retter))
        {
            return;
        }
        if (tanzt(retter))
        {
            e.setCanceled(true);
            return;
        }
        if (e.getTarget() instanceof ServerPlayer taenzer && tanzt(taenzer))
        {
            ende(taenzer, retter);
            e.setCanceled(true);
        }
    }

    private static void sperre(final Player p, final net.neoforged.bus.api.ICancellableEvent e)
    {
        if (p != null && !p.level().isClientSide() && tanzt(p))
        {
            e.setCanceled(true);
        }
    }

    public static void zuruecksetzen()
    {
        TAENZER.clear();
    }
}
