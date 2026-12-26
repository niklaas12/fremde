package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Firnbaer (Das Unbekannte, neutral, gross, Baeren). Das Winter-Gegenstueck zum Aschbaer: weiss, riesig und im Winter wach.
 * <ul>
 *     <li>Neutral: Er greift nur an, wenn man ihn angreift. Seine Prankenhiebe unterkuehlen ({@link #UNTERKUEHLUNG_TICKS}).
 *     Kaelte macht ihm nichts, er laeuft auf Pulverschnee (Tags in data/minecraft).</li>
 *     <li>Sommerschlaf: Im Sommer spawnt er nur schlafend im Untergrund ({@code orte_saison} im Datapack). Ohne Vorrat, dafuer
 *     mit leichtem Schlaf: Ein Spieler, der in {@link #LAUSCH_WEITE} Bloecken nicht schleicht, weckt ihn jede Sekunde mit
 *     {@link #WECKCHANCE_LAUT}. Geweckt ist er wuetend wie der Aschbaer. Ein Treffer weckt ihn immer.</li>
 *     <li>Endet der Sommer, wacht er von selbst auf, ohne Wut.</li>
 *     <li>Drops: Firnpelz, der staerkste Kaelteschutz.</li>
 * </ul>
 */
public class Firnbaer extends Aschbaer
{
    public static final double LAUSCH_WEITE = 6;
    public static final float WECKCHANCE_LAUT = 0.15f;
    public static final int UNTERKUEHLUNG_TICKS = 160;

    public Firnbaer(final EntityType<? extends Firnbaer> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 90).add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.ATTACK_DAMAGE, 12).add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1.1);
    }

    /** Kein Hunger: Der Firnbaer ist immer neutral. */
    @Override
    public boolean hungrig()
    {
        return false;
    }

    @Override
    protected String schlafSaison()
    {
        return "sommer";
    }

    @Override
    protected boolean legtVorrat()
    {
        return false;
    }

    /** Wer laut in der Naehe ist, weckt ihn vielleicht (Wurf je Sekunde). */
    public static boolean stoertSchlaf(final Player p)
    {
        return !p.isCreative() && !p.isSpectator() && !p.isShiftKeyDown() && p.isAlive();
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (schlaeft() && tickCount % 20 == 0 && level() instanceof ServerLevel sl)
        {
            lauschen(sl, getRandom().nextFloat());
        }
    }

    /**
     * Lauscht im Schlaf: Ist ein lauter Spieler in der Naehe und faellt der Wurf, wacht er wuetend auf.
     *
     * @param wurf Zufallswert 0..1 (fest im Test)
     * @return ob er aufgewacht ist
     */
    public boolean lauschen(final ServerLevel level, final float wurf)
    {
        if (!schlaeft() || wurf >= WECKCHANCE_LAUT)
        {
            return false;
        }
        final Player laut = level.getNearestPlayer(getX(), getY(), getZ(), LAUSCH_WEITE, e -> e instanceof Player p && stoertSchlaf(p));
        if (laut == null)
        {
            return false;
        }
        aufwachen(laut, true);
        return true;
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && ziel instanceof LivingEntity lebend)
        {
            lebend.addEffect(new MobEffectInstance(FremdeEffekte.UNTERKUEHLUNG, UNTERKUEHLUNG_TICKS, 0), this);
        }
        return getroffen;
    }

    @Override
    public boolean canFreeze()
    {
        return false;
    }

    @Override
    protected SoundEvent bruellSound()
    {
        return FremdeSounds.FIRNBAER_BRUELLEN.get();
    }

    @Override
    protected SoundEvent schnarchSound()
    {
        return FremdeSounds.FIRNBAER_SCHNARCHEN.get();
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return schlaeft() ? null : FremdeSounds.FIRNBAER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.FIRNBAER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.FIRNBAER_TOD.get();
    }
}
