package fantasyserver.fremde.kryptid;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Kryptid;
import fantasyserver.fremde.entity.KryptidWesen;
import fantasyserver.fremde.entity.Schratzel;
import fantasyserver.fremde.entity.SchwarzerHund;
import fantasyserver.fremde.familie.FamilienDefinition;
import fantasyserver.fremde.familie.FamilienRegister;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Gemeinsame Mechanik der Kryptiden (docs/fremde/10-kryptiden.md, Abschnitte 2 und 3.2). Startwerte stehen als Konstanten.
 * <ul>
 *     <li>Fernrohr: Wer ein Kryptid {@link #FERNROHR_TICKS} Ticks lang durchs Fernrohr ansieht (bis {@link #FERNROHR_WEITE}
 *     Bloecke), hat es beobachtet.</li>
 *     <li>Spuren: {@link #spur} setzt einen Abdruck, hoechstens einen je {@link #SPUR_ABSTAND} Bloecke, nicht an bewohnten Orten.</li>
 *     <li>Gunst der Schratzeln: {@link #GUNST_GABEN} Gaben in {@link #GUNST_TAGE} Spieltagen. Feuer im Umkreis von
 *     {@link #FEUER_WEITE} Bloecken geht nach {@link #FEUER_TICKS} Ticks aus.</li>
 *     <li>Zorn: {@link #ZORN_TICKS} Ticks verlegt.</li>
 *     <li>Totenwache: Stirbt ein Spieler (Oberwelt, Ring 1 bis 4, nicht bewohnt), sitzen in der folgenden Nacht Schratzeln an der
 *     Stelle, sobald ein Spieler auf {@link #WACHE_WEITE} Bloecke herankommt. Verfaellt nach {@link #WACHE_DAUER} aktiven Ticks.</li>
 *     <li>Kreuzstumpf: Rechtsklick mit der Axt auf die Oberseite eines Stamms, ueber dem Luft ist und der auf Erde steht.</li>
 * </ul>
 */
public final class Kryptiden
{
    public static final String KLASSE = "kryptiden";
    public static final double FERNROHR_WEITE = 96.0;
    public static final int FERNROHR_TICKS = 60;
    public static final int SPUR_ABSTAND = 4;
    public static final int GUNST_TAGE = 7;
    public static final int GUNST_GABEN = 3;
    public static final double FEUER_WEITE = 24.0;
    public static final int FEUER_TICKS = 40;
    public static final int ZORN_TICKS = 24_000;
    public static final double WACHE_WEITE = 48.0;
    public static final long WACHE_DAUER = 2 * FremdeDaten.TICKS_PRO_TAG;
    public static final double STUMPF_WEITE = 16.0;
    public static final double ALLEIN_WEITE = 32.0;

    public static final TagKey<Block> SPURGRUND = TagKey.create(Registries.BLOCK, Fremde.id("spurgrund"));

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Fremde.MOD_ID);
    public static final DeferredHolder<Feature<?>, ErdstallFeature> ERDSTALL = FEATURES.register("erdstall",
            () -> new ErdstallFeature(NoneFeatureConfiguration.CODEC));

    private record Blick(UUID ziel, long seit)
    {
    }

    private record Loeschen(ResourceKey<net.minecraft.world.level.Level> dim, BlockPos pos, long tick)
    {
    }

    private static final Map<UUID, Blick> FERNROHR = new HashMap<>();
    private static final List<Loeschen> LOESCHEN = new ArrayList<>();

    private Kryptiden()
    {
    }

    public static void register(final IEventBus modBus)
    {
        FEATURES.register(modBus);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            onServerTick(event.getServer());
            Vorzeichen.onServerTick(event.getServer());
            Bergbrot.onServerTick(event.getServer());
            SchwarzerHund.onServerTick(event.getServer());
            Feenvolk.onServerTick(event.getServer());
            Reigen.onServerTick(event.getServer());
        });
        Reigen.register();
        NeoForge.EVENT_BUS.addListener(SchwarzerHund::onZiel);
        NeoForge.EVENT_BUS.addListener(SchwarzerHund::onBlitz);
        NeoForge.EVENT_BUS.addListener(Kryptiden::onTod);
        NeoForge.EVENT_BUS.addListener(Kryptiden::onNachbar);
        NeoForge.EVENT_BUS.addListener(Kryptiden::onRechtsklick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            FERNROHR.clear();
            LOESCHEN.clear();
            Vorzeichen.zuruecksetzen();
            SchwarzerHund.zuruecksetzen();
            Feenvolk.zuruecksetzen();
        });
    }

    /** Gehoert die Art zur Klasse der Kryptiden? */
    public static boolean kryptid(final WesenDefinition def)
    {
        final FamilienDefinition f = FamilienRegister.get(def.daten().familie());
        return f != null && KLASSE.equals(f.klasse());
    }

    // ---------------------------------------------------------------- Takt

    public static void onServerTick(final MinecraftServer server)
    {
        final long tick = server.getTickCount();
        if (tick % 10 == 0)
        {
            for (final ServerPlayer sp : server.getPlayerList().getPlayers())
            {
                fernrohr(sp, tick);
            }
        }
        final Iterator<Loeschen> it = LOESCHEN.iterator();
        while (it.hasNext())
        {
            final Loeschen l = it.next();
            if (tick < l.tick())
            {
                continue;
            }
            it.remove();
            final ServerLevel level = server.getLevel(l.dim());
            if (level != null && level.isLoaded(l.pos()) && level.getBlockState(l.pos()).getBlock() instanceof BaseFireBlock)
            {
                level.removeBlock(l.pos(), false);
                level.sendParticles(ParticleTypes.SMOKE, l.pos().getX() + 0.5, l.pos().getY() + 0.3, l.pos().getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.01);
                level.playSound(null, l.pos(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1.4f);
            }
        }
        if (tick % 100 == 0)
        {
            totenwachen(server);
        }
    }

    // ---------------------------------------------------------------- Fernrohr

    public static void fernrohr(final ServerPlayer sp, final long tick)
    {
        final Entity ziel = sp.isScoping() && !sp.isSpectator() ? Bestiarium.angeschaut(sp, FERNROHR_WEITE) : null;
        if (!(ziel instanceof Kryptid) || !ziel.isAlive() || ziel.isInvisible() || Bestiarium.kuenstlich(ziel))
        {
            FERNROHR.remove(sp.getUUID());
            return;
        }
        final Blick alt = FERNROHR.get(sp.getUUID());
        if (alt == null || !alt.ziel().equals(ziel.getUUID()))
        {
            FERNROHR.put(sp.getUUID(), new Blick(ziel.getUUID(), tick));
        }
        else if (tick - alt.seit() >= FERNROHR_TICKS)
        {
            beobachtet(sp, ziel);
            final int forscher = ((Kryptid) ziel).forscherTicks();
            if (forscher > 0 && tick - alt.seit() >= forscher)
            {
                erfahren(sp, ziel, BestiariumWissen.ERFORSCHT);
            }
        }
    }

    /** Einsam: kein anderer Spieler im Umkreis von {@link #ALLEIN_WEITE} Bloecken (Schwarzer Hund, Ziegensauger). */
    public static boolean allein(final Player p)
    {
        return p.level().players().stream().noneMatch(a -> a != p && !a.isSpectator() && a.isAlive() && a.distanceToSqr(p) <= ALLEIN_WEITE * ALLEIN_WEITE);
    }

    /** Hebt das Wissen ueber ein Wesen nach einer Begegnung. Nicht bei Wesen aus Ei oder Befehl. */
    public static void erfahren(final ServerPlayer sp, final Entity wesen, final int stufe)
    {
        final Art art = Art.von(wesen);
        if (art != null && !Bestiarium.kuenstlich(wesen))
        {
            Bestiarium.hebe(sp, art, stufe);
        }
    }

    /** Durchs Fernrohr lange genug angesehen: Die Art gilt als beobachtet. */
    public static void beobachtet(final ServerPlayer sp, final Entity ziel)
    {
        final Art art = Art.von(ziel);
        if (art != null)
        {
            Bestiarium.hebe(sp, art, BestiariumWissen.BEOBACHTET);
        }
    }

    // ---------------------------------------------------------------- Spuren

    /** Setzt einen Abdruck unter das Wesen, falls der Boden passt. Liefert true, wenn eine Spur gesetzt wurde. */
    public static boolean spur(final ServerLevel level, final KryptidWesen wesen)
    {
        final BlockPos pos = wesen.blockPosition();
        if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).is(SPURGRUND)
                || Ruhe.bewohnt(Zivilisation.grad(level, pos)))
        {
            return false;
        }
        for (final BlockPos p : BlockPos.betweenClosed(pos.offset(-SPUR_ABSTAND, -1, -SPUR_ABSTAND), pos.offset(SPUR_ABSTAND, 1, SPUR_ABSTAND)))
        {
            if (level.getBlockState(p).is(FremdeItems.SPUR.get()))
            {
                return false;
            }
        }
        final Art art = Art.von(wesen);
        level.setBlock(pos, FremdeItems.SPUR.get().defaultBlockState().setValue(SpurBlock.FACING, wesen.getDirection())
                .setValue(SpurBlock.FORM, wesen.spurForm()), 3);
        if (level.getBlockEntity(pos) instanceof SpurBlockEntity be && art != null)
        {
            be.setzeArt(art.id(), Bestiarium.kuenstlich(wesen));
        }
        return true;
    }

    // ---------------------------------------------------------------- Schratzeln

    /** Zorn der Schratzeln: einen Spieltag lang verlegt. */
    public static void zorn(final Player spieler)
    {
        spieler.addEffect(new MobEffectInstance(FremdeEffekte.VERLEGT, ZORN_TICKS, 0, false, true, true));
    }

    /** Hat die Nische Gunst (genug Gaben in den letzten Tagen)? */
    public static boolean gunst(final ServerLevel level, final BlockPos nische, final long heute)
    {
        return KryptidDaten.get(level.getServer()).gaben(level, nische, heute, GUNST_TAGE) >= GUNST_GABEN;
    }

    /** Liegt eine Nische mit Gunst nahe genug an pos, um ein Feuer dort zu loeschen? */
    public static boolean feuerschutz(final ServerLevel level, final BlockPos pos)
    {
        final long heute = fantasyserver.fremde.welt.Spielzeit.spieltag(level.getServer());
        for (final long l : KryptidDaten.get(level.getServer()).nischen(level))
        {
            final BlockPos n = BlockPos.of(l);
            if (n.distSqr(pos) <= FEUER_WEITE * FEUER_WEITE && gunst(level, n, heute))
            {
                return true;
            }
        }
        return false;
    }

    private static void onNachbar(final BlockEvent.NeighborNotifyEvent event)
    {
        if (event.getLevel() instanceof ServerLevel level && event.getState().getBlock() instanceof BaseFireBlock && feuerschutz(level, event.getPos()))
        {
            final long tick = level.getServer().getTickCount() + FEUER_TICKS;
            if (LOESCHEN.stream().noneMatch(l -> l.pos().equals(event.getPos()) && l.dim() == level.dimension()))
            {
                LOESCHEN.add(new Loeschen(level.dimension(), event.getPos().immutable(), tick));
            }
        }
    }

    private static void onTod(final LivingDeathEvent event)
    {
        if (!(event.getEntity() instanceof ServerPlayer sp) || !(sp.level() instanceof ServerLevel level) || level.dimension() != net.minecraft.world.level.Level.OVERWORLD)
        {
            return;
        }
        final BlockPos pos = sp.blockPosition();
        if (Ringe.ring(Ringe.ringWert(level, pos)) < 1 || Ruhe.bewohnt(Zivilisation.grad(level, pos)))
        {
            return;
        }
        KryptidDaten.get(level.getServer()).wache(level, pos, FremdeDaten.get(level.getServer()).aktiveTicks() + WACHE_DAUER);
    }

    private static void totenwachen(final MinecraftServer server)
    {
        final KryptidDaten daten = KryptidDaten.get(server);
        final long jetzt = FremdeDaten.get(server).aktiveTicks();
        for (final KryptidDaten.Totenwache w : daten.wachen())
        {
            if (jetzt > w.bis())
            {
                daten.wacheWeg(w);
                continue;
            }
            final ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(w.dim())));
            final BlockPos pos = BlockPos.of(w.pos());
            if (level != null && level.isNight() && level.isLoaded(pos)
                    && level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, WACHE_WEITE))
            {
                halteWache(level, pos);
                daten.wacheWeg(w);
            }
        }
    }

    /** Setzt 2 bis 3 Schratzeln als Totenwache um pos. Liefert die Anzahl. */
    public static int halteWache(final ServerLevel level, final BlockPos pos)
    {
        final int anzahl = 2 + level.getRandom().nextInt(2);
        int gesetzt = 0;
        for (int i = 0; i < anzahl; i++)
        {
            final double winkel = Math.PI * 2 * i / anzahl;
            final int x = pos.getX() + (int) Math.round(Math.cos(winkel) * 2);
            final int z = pos.getZ() + (int) Math.round(Math.sin(winkel) * 2);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y - pos.getY()) > 4)
            {
                y = pos.getY();
            }
            final Schratzel s = FremdeEntities.SCHRATZEL.get().create(level);
            if (s == null)
            {
                continue;
            }
            s.moveTo(x + 0.5, y, z + 0.5, (float) Math.toDegrees(Math.atan2(pos.getZ() - z, pos.getX() - x)) - 90f, 0f);
            if (!level.noCollision(s))
            {
                // In einer Hoehle ist zwei Bloecke weiter oft Fels: dann genau dort, wo der Spieler stand
                s.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, s.getYRot(), 0f);
                if (!level.noCollision(s))
                {
                    continue;
                }
            }
            s.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
            s.setzeTotenwache(true);
            level.addFreshEntity(s);
            gesetzt++;
        }
        return gesetzt;
    }

    // ---------------------------------------------------------------- Kreuzstumpf

    private static void onRechtsklick(final PlayerInteractEvent.RightClickBlock event)
    {
        final ItemStack axt = event.getItemStack();
        if (event.getLevel().isClientSide() || event.getFace() != Direction.UP || !axt.is(ItemTags.AXES) || !event.getEntity().mayBuild())
        {
            return;
        }
        if (kreuze((ServerLevel) event.getLevel(), event.getPos()))
        {
            axt.hurtAndBreak(1, event.getEntity(), event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    /** Haut drei Kreuze in einen Stumpf, falls dort einer ist. */
    public static boolean kreuze(final ServerLevel level, final BlockPos pos)
    {
        final BlockState s = level.getBlockState(pos);
        if (!s.is(BlockTags.LOGS) || !level.getBlockState(pos.above()).isAir() || !level.getBlockState(pos.below()).is(BlockTags.DIRT))
        {
            return false;
        }
        level.setBlock(pos, FremdeItems.KREUZSTUMPF.get().defaultBlockState(), 3);
        level.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1f, 0.8f);
        return true;
    }

    /** Liegt ein Kreuzstumpf nahe? */
    public static boolean stumpfNahe(final ServerLevel level, final BlockPos pos)
    {
        return KryptidDaten.get(level.getServer()).stumpfNahe(level, pos, STUMPF_WEITE);
    }

    static Block lichtnische()
    {
        return FremdeItems.LICHTNISCHE.get();
    }

    static BlockState luft()
    {
        return Blocks.AIR.defaultBlockState();
    }
}
