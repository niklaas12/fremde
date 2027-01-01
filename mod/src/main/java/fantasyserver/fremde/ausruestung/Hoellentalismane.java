package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.Fuerstenschatz;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Vier Talismane aus dem Hoellenwerk (Nebenhand oder Curios): Radsporn (schneller, je laenger man rennt), Steingriff (laengerer Arm),
 * Launenmaske (weint, wenn es knapp wird) und Scherbenkranz (faengt ab und zu einen Schlag).
 */
public final class Hoellentalismane
{
    /** So viele Zehntelschritte (je 10 Ticks) rennt man, bis der Radsporn voll wirkt. */
    public static final int ANLAUF = 6;
    public static final double RADSPORN_TEMPO = 0.3;
    public static final double STEINGRIFF_WEIT = 1.5;
    public static final float MASKE_AB = 0.3f;
    public static final int MASKE_ABKLING = 1800;
    public static final int KRANZ_ABKLING = 400;
    public static final float KRANZ_ANTEIL = 0.5f;
    private static final ResourceLocation TEMPO = Fremde.id("radsporn");
    private static final ResourceLocation ARM = Fremde.id("steingriff");
    private static final String RENNT = "fremde.radsporn";

    private Hoellentalismane()
    {
    }

    static void register(final net.neoforged.bus.api.IEventBus bus)
    {
        // Spaet, damit abgewehrte Treffer den Kranz nicht verbrauchen
        bus.addListener(EventPriority.LOW, Hoellentalismane::onSchaden);
    }

    /** Alle 10 Ticks, nur auf dem Server. */
    public static void wirke(final Player p)
    {
        final int rennt = p.isSprinting() && Fuerstenschatz.traegt(p, Ausruestung.RADSPORN.get()) ? Math.min(ANLAUF, p.getPersistentData().getInt(RENNT) + 1) : 0;
        if (rennt != p.getPersistentData().getInt(RENNT))
        {
            p.getPersistentData().putInt(RENNT, rennt);
        }
        setze(p, Attributes.MOVEMENT_SPEED, TEMPO, RADSPORN_TEMPO * rennt / ANLAUF, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (rennt == ANLAUF && p.onGround() && p.level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.SMALL_FLAME, p.getX(), p.getY() + 0.1, p.getZ(), 4, 0.15, 0.05, 0.15, 0.01);
        }
        setze(p, Attributes.BLOCK_INTERACTION_RANGE, ARM, Fuerstenschatz.traegt(p, Ausruestung.STEINGRIFF.get()) ? STEINGRIFF_WEIT : 0, AttributeModifier.Operation.ADD_VALUE);
        if (p.isAlive() && p.getHealth() < p.getMaxHealth() * MASKE_AB && Fuerstenschatz.traegt(p, Ausruestung.LAUNENMASKE.get())
                && !p.getCooldowns().isOnCooldown(Ausruestung.LAUNENMASKE.get()))
        {
            p.getCooldowns().addCooldown(Ausruestung.LAUNENMASKE.get(), MASKE_ABKLING);
            p.clearFire();
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
            if (p.level() instanceof ServerLevel sl)
            {
                sl.sendParticles(ParticleTypes.FALLING_WATER, p.getX(), p.getY() + 1.8, p.getZ(), 20, 0.3, 0.2, 0.3, 0);
                sl.playSound(null, p.blockPosition(), SoundEvents.GHAST_AMBIENT, SoundSource.PLAYERS, 0.4f, 1.4f);
            }
        }
    }

    private static void setze(final Player p, final Holder<Attribute> was, final ResourceLocation id, final double wert, final AttributeModifier.Operation wie)
    {
        final AttributeInstance a = p.getAttribute(was);
        if (a == null)
        {
            return;
        }
        final AttributeModifier da = a.getModifier(id);
        if (wert == 0 ? da != null : da == null || da.amount() != wert)
        {
            a.removeModifier(id);
            if (wert != 0)
            {
                a.addTransientModifier(new AttributeModifier(id, wert, wie));
            }
        }
    }

    private static void onSchaden(final LivingIncomingDamageEvent e)
    {
        if (!(e.getEntity() instanceof Player p) || e.isCanceled() || e.getAmount() < 1 || e.getSource().getEntity() == null || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || !(p.level() instanceof ServerLevel sl) || p.getCooldowns().isOnCooldown(Ausruestung.SCHERBENKRANZ.get()) || !Fuerstenschatz.traegt(p, Ausruestung.SCHERBENKRANZ.get()))
        {
            return;
        }
        e.setAmount(e.getAmount() * KRANZ_ANTEIL);
        p.getCooldowns().addCooldown(Ausruestung.SCHERBENKRANZ.get(), KRANZ_ABKLING);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState()), p.getX(), p.getY() + 1, p.getZ(), 20, 0.5, 0.5, 0.5, 0.1);
        sl.playSound(null, p.blockPosition(), SoundEvents.BASALT_BREAK, SoundSource.PLAYERS, 1f, 0.8f);
    }
}
