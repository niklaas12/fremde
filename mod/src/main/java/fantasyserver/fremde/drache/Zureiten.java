package fantasyserver.fremde.drache;

import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Fremdfuerst;
import fantasyserver.fremde.entity.Jungdrache;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Bezwingen eines wilden jungen Drachen (docs/fremde/13-echte-drachen.md, Abschnitt 5): Wer ihm auf der Flucht das Drachenzaumzeug anlegt,
 * sitzt auf und muss sich halten. {@link #RUNDEN} Mal baeumt er sich auf. Er kuendigt es an, und wer dann nicht springt, faellt herunter.
 */
public final class Zureiten
{
    public static final int RUNDEN = 4;
    public static final int TAKT = 40;
    /** Tick einer Runde, an dem er sich ankuendigt, und der, an dem er bockt. */
    public static final int ANSAGE = 10;
    public static final int BOCKT = 32;

    private final EchterDrache drache;
    private final Player reiter;
    private int t;
    private boolean losgelassen;
    private boolean gehalten;

    private Zureiten(final EchterDrache drache, final Player reiter)
    {
        this.drache = drache;
        this.reiter = reiter;
    }

    /** Warum er sich nicht zaehmen laesst, als Textschluessel, oder null. */
    public static String hindernis(final EchterDrache d, final Player p)
    {
        if (d.stufe() != Drachenstufe.JUNG)
        {
            return "drache.fremde.zaum.alt";
        }
        if (Fremdfuerst.istGefolge(d))
        {
            return "drache.fremde.zaum.gefolge";
        }
        if (d.getHealth() >= d.getMaxHealth() * EchterDrache.FLUCHT_AB)
        {
            return "drache.fremde.zaum.stark";
        }
        return d.isVehicle() ? "drache.fremde.zaum.besetzt" : EigeneDrachen.platz(p) ? null : "drache.fremde.voll";
    }

    /** @return der Ritt, oder null, wenn er nicht beginnen konnte (der Spieler erfaehrt den Grund) */
    public static Zureiten beginne(final EchterDrache d, final Player p)
    {
        final String grund = hindernis(d, p);
        if (grund != null)
        {
            melde(p, grund);
            return null;
        }
        return p.startRiding(d, true) ? new Zureiten(d, p) : null;
    }

    private static void melde(final Player p, final String text)
    {
        p.displayClientMessage(Component.translatable(text).withStyle(ChatFormatting.GOLD), true);
    }

    /** @return ob der Ritt weitergeht */
    public boolean tick(final ServerLevel level)
    {
        if (reiter.getVehicle() != drache || !reiter.isAlive())
        {
            return false;
        }
        drache.getNavigation().stop();
        final int r = t++ % TAKT;
        final boolean springt = Springen.gedrueckt(reiter);
        if (r == ANSAGE)
        {
            losgelassen = false;
            gehalten = false;
            melde(reiter, "drache.fremde.zaum.festhalten");
            level.playSound(null, drache.blockPosition(), drache.stimme("hurt"), SoundSource.HOSTILE, 2f, 1.4f);
        }
        if (r >= ANSAGE && r < BOCKT)
        {
            // Dauerhaft gedrueckt halten hilft nicht
            losgelassen |= !springt;
            gehalten |= losgelassen && springt;
        }
        if (r != BOCKT)
        {
            return true;
        }
        drache.setDeltaMovement(drache.getRandom().nextGaussian() * 0.3, 0.55, drache.getRandom().nextGaussian() * 0.3);
        drache.setYRot(drache.getYRot() + drache.getRandom().nextInt(120) - 60);
        level.sendParticles(ParticleTypes.POOF, drache.getX(), drache.getY(), drache.getZ(), 10, 0.6, 0.1, 0.6, 0.02);
        if (!gehalten)
        {
            reiter.stopRiding();
            reiter.setDeltaMovement(drache.getRandom().nextGaussian() * 0.3, 0.6, drache.getRandom().nextGaussian() * 0.3);
            reiter.hurtMarked = true;
            melde(reiter, "drache.fremde.zaum.abgeworfen");
            return false;
        }
        if (t < RUNDEN * TAKT - TAKT + BOCKT)
        {
            return true;
        }
        gewonnen(level);
        return false;
    }

    /** Aus dem wilden Drachen wird der eigene. Das Zaumzeug traegt er fortan. */
    public Jungdrache gewonnen(final ServerLevel level)
    {
        final Jungdrache neu = FremdeEntities.JUNGDRACHE.get().create(level);
        if (neu == null)
        {
            return null;
        }
        reiter.stopRiding();
        neu.praege(drache.element(), false);
        neu.moveTo(drache.getX(), drache.getY(), drache.getZ(), drache.getYRot(), 0);
        neu.setCustomName(drache.getCustomName());
        drache.discard();
        level.addFreshEntity(neu);
        neu.zaehmversuch(reiter, true);
        neu.setHealth(neu.getMaxHealth() * 0.5f);
        for (final ItemStack s : reiter.getHandSlots())
        {
            if (s.is(FremdeItems.DRACHENZAUMZEUG.get()))
            {
                s.consume(1, reiter);
                break;
            }
        }
        reiter.displayClientMessage(Component.translatable("drache.fremde.zaum.gewonnen", neu.getDisplayName()).withStyle(ChatFormatting.GOLD), false);
        return neu;
    }
}
