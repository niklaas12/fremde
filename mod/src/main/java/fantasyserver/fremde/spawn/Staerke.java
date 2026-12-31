package fantasyserver.fremde.spawn;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.wesen.WesenDefinition;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntityType;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.wesen.Zurueckdraengen;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.RandomSource;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import java.util.List;

/**
 * Staerke der Wesen (docs/fremde/01-grundlagen.md, Abschnitte 4 und 11).
 * <ul>
 *     <li>Ringbonus: Leben und Schaden steigen mit der Entfernung des Spawnorts, nach aussen immer schneller, als Attribut-Modifikator
 *         (Multiplikator auf den Grundwert). Je weiter draussen eine Art zuhause ist, desto weniger davon bekommt sie.</li>
 *     <li>Eliten: ab "Unruhig" und nur ausserhalb bewohnter Orte. Umgesetzt mit Apotheosis-Eliten aus dem Datapack
 *         (data/fremde/apothic_elites). Der Mod markiert das Wesen vor dem Hinzufuegen zur Welt mit den Schluesseln, die
 *         Apotheosis selbst nutzt; Apotheosis verwandelt es beim Betreten der Welt. Ohne Apotheosis gibt es keine Eliten.</li>
 * </ul>
 */
public final class Staerke
{
    public static final ResourceLocation RINGBONUS = Fremde.id("ringbonus");
    private static final String APOTH_ELITE = "apoth.miniboss";
    private static final String APOTH_SPIELER = "apoth.miniboss.player";

    private Staerke()
    {
    }

    /** Bonus an diesem Ringwert (Kommazahl), zwischen den Werten der Liste gleichmaessig steigend. Im Heimatland immer der erste. */
    public static double ringBonus(final double ringWert, final List<? extends Double> liste)
    {
        if (ringWert < 1)
        {
            return stufenWert(liste, 0, 0);
        }
        final int ring = (int) ringWert;
        final double von = stufenWert(liste, ring, 0);
        return von + (stufenWert(liste, ring + 1, 0) - von) * (ringWert - ring);
    }

    /**
     * Welchen Anteil des Ringbonus dieses Wesen bekommt. Seltene Arten sind in ihrem innersten Ring zuhause, echte Drachen in Ring 4: Dort liegen
     * ihre Horte. Wer keine Definition hat (Brut und Glieder anderer Wesen), bekommt ihn ganz.
     */
    public static double heimatAnteil(final Mob mob)
    {
        if (mob instanceof fantasyserver.fremde.entity.EchterDrache)
        {
            return stufenWert(Config.RINGE_HEIMAT.get(), 4, 1);
        }
        final WesenDefinition def = Zurueckdraengen.definition(mob.getType());
        if (def != null)
        {
            return stufenWert(Config.RINGE_HEIMAT.get(), def.heimatring(), 1);
        }
        final ResourceLocation art = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        return fantasyserver.fremde.selten.SeltenRegister.alle().stream().filter(s -> s.entity().equals(art)).flatMap(s -> s.daten().ringe().stream())
                .min(Integer::compare).map(r -> stufenWert(Config.RINGE_HEIMAT.get(), r, 1)).orElse(1.0);
    }

    /**
     * Setzt den Ringbonus auf Leben und Schaden (falls vorhanden) und fuellt das Leben auf.
     */
    public static void ringBonusAnwenden(final Mob mob, final double ringWert)
    {
        final double anteil = heimatAnteil(mob);
        modifikator(mob, Attributes.MAX_HEALTH, RINGBONUS, ringBonus(ringWert, Config.RINGE_LEBEN.get()) * anteil);
        modifikator(mob, Attributes.ATTACK_DAMAGE, RINGBONUS, ringBonus(ringWert, Config.RINGE_SCHADEN.get()) * anteil);
        mob.setHealth(mob.getMaxHealth());
    }

    // ------------------------------------------------------------ Apotheosis World Tiers

    public static final ResourceLocation STUFE_LEBEN = Fremde.id("stufe_leben");
    public static final ResourceLocation STUFE_SCHADEN = Fremde.id("stufe_schaden");
    public static final ResourceLocation STUFE_DURCHSCHLAG = Fremde.id("stufe_durchschlag");
    private static final String STUFE_MARKE = "fremde.weltstufe";
    private static final String ATTR_RUESTUNGSDURCHSCHLAG = "apothic_attributes:armor_pierce";
    private static final String ATTR_SCHUTZDURCHSCHLAG = "apothic_attributes:prot_pierce";

    /** Wert zur Stufe (0 bis 4) aus einer Liste mit fuenf Eintraegen; zu kurze Listen liefern den letzten, leere {@code standard}. */
    public static double stufenWert(final List<? extends Double> liste, final int stufe, final double standard)
    {
        if (liste.isEmpty())
        {
            return standard;
        }
        return liste.get(Math.max(0, Math.min(stufe, liste.size() - 1)));
    }

    /**
     * Skaliert ein Wesen nach der Welt-Stufe des naechsten Spielers (einmalig, markiert im Wesen).
     * Passive Wesen und Wesen ohne Definition (ausser Feindliche) bleiben unveraendert. Fuersten nutzen ein eigenes Profil.
     */
    public static void onJoin(final EntityJoinLevelEvent event)
    {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Mob mob) || !(mob instanceof FremdWesen)
                || mob.getPersistentData().contains(STUFE_MARKE) || !Config.STUFEN_AKTIV.get() || !apotheosisDa())
        {
            return;
        }
        final WesenDefinition def = Zurueckdraengen.definition(mob.getType());
        final boolean fuerst = def != null && "fuerst".equals(def.daten().typ())
                || mob instanceof fantasyserver.fremde.entity.Fremdfuerst
                || mob instanceof fantasyserver.fremde.entity.Jenseitiges j && j.fuerstenProfil()
                || mob instanceof fantasyserver.fremde.entity.Kryptid k && k.fuerstenProfil();
        final boolean kaempfer = def != null ? !"passiv".equals(def.daten().verhalten()) : mob instanceof net.minecraft.world.entity.monster.Enemy;
        if (!fuerst && !kaempfer)
        {
            return;
        }
        final Player spieler = level.getNearestPlayer(mob, -1);
        if (spieler == null)
        {
            return;
        }
        final int stufe = ApotheosisStufe.stufe(spieler);
        merkeStufe(mob, stufe);
        final float anteil = mob.getMaxHealth() > 0 ? mob.getHealth() / mob.getMaxHealth() : 1f;
        if (fuerst)
        {
            fuerstProfil(mob, stufe);
        }
        else
        {
            stufeAnwenden(mob, stufe);
        }
        mob.setHealth(Math.max(1f, mob.getMaxHealth() * anteil));
    }

    /** Feindliche und neutrale Wesen: Zuschlag auf Leben und Schaden. */
    public static void stufeAnwenden(final Mob mob, final int stufe)
    {
        modifikator(mob, Attributes.MAX_HEALTH, STUFE_LEBEN, stufenWert(Config.STUFEN_LEBEN.get(), stufe, 0));
        modifikator(mob, Attributes.ATTACK_DAMAGE, STUFE_SCHADEN, stufenWert(Config.STUFEN_SCHADEN.get(), stufe, 0));
    }

    /**
     * Fremdfuersten: Vielfaches von Leben und Schaden (auf Pinnacle fuer voll ausgeruestete Spieler gedacht), dazu
     * zusaetzlicher Ruestungs- und Schutzdurchschlag. Der Durchschlag kommt aus Apothic Attributes und fehlt ohne diesen Mod.
     */
    public static void fuerstProfil(final Mob mob, final int stufe)
    {
        final boolean erst = mob instanceof fantasyserver.fremde.entity.EchterDrache d && d.erstgeboren();
        modifikator(mob, Attributes.MAX_HEALTH, STUFE_LEBEN, stufenWert((erst ? Config.ERST_LEBEN : Config.FUERST_LEBEN).get(), stufe, 1) - 1);
        modifikator(mob, Attributes.ATTACK_DAMAGE, STUFE_SCHADEN, stufenWert((erst ? Config.ERST_SCHADEN : Config.FUERST_SCHADEN).get(), stufe, 1) - 1);
        durchschlag(mob, ATTR_RUESTUNGSDURCHSCHLAG, stufenWert(Config.FUERST_RUESTUNGSDURCHSCHLAG.get(), stufe, 0));
        durchschlag(mob, ATTR_SCHUTZDURCHSCHLAG, stufenWert(Config.FUERST_SCHUTZDURCHSCHLAG.get(), stufe, 0));
    }

    /** Der Suendenbock liegt oft schon lange da: Seine Werte richten sich nach dem, der ihn weckt. */
    public static void fuerstNeu(final Mob mob, final Player spieler)
    {
        if (Config.STUFEN_AKTIV.get() && apotheosisDa())
        {
            final int stufe = ApotheosisStufe.stufe(spieler);
            merkeStufe(mob, stufe);
            fuerstProfil(mob, stufe);
        }
    }

    /** Ein Drache wird erst nach dem Erscheinen zum Erstgeborenen: Dann gelten dessen Werte statt der eines Fuersten. */
    public static void profilErneuern(final Mob mob)
    {
        if (mob.getAttribute(Attributes.MAX_HEALTH).hasModifier(STUFE_LEBEN))
        {
            fuerstProfil(mob, stufe(mob));
        }
    }

    private static void durchschlag(final Mob mob, final String attribut, final double wert)
    {
        if (wert <= 0)
        {
            return;
        }
        BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse(attribut)).ifPresent(holder -> {
            final AttributeInstance a = mob.getAttribute(holder);
            if (a != null)
            {
                a.addOrReplacePermanentModifier(new AttributeModifier(STUFE_DURCHSCHLAG, wert, AttributeModifier.Operation.ADD_VALUE));
            }
        });
    }

    private static void modifikator(final Mob mob, final Holder<Attribute> attribut, final ResourceLocation id, final double wert)
    {
        final AttributeInstance a = mob.getAttribute(attribut);
        if (a != null && wert > 0)
        {
            a.addOrReplacePermanentModifier(new AttributeModifier(id, wert, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    /**
     * Elite-Chance je Spawn. 0 fuer passive Wesen, Wesen ohne Elite im Datapack, unter "Unruhig" und an bewohnten Orten.
     */
    public static double eliteChance(final WesenDefinition def, final Stufe stufe, final int ring, final double zivilGrad,
                                     final List<? extends Double> chancen, final double faktorRing0, final double bewohntAb)
    {
        if (def.daten().elite().isEmpty() || "passiv".equals(def.daten().verhalten()) || zivilGrad >= bewohntAb)
        {
            return 0;
        }
        if (stufe.ordinal() < Stufe.UNRUHIG.ordinal() || chancen.size() != Stufe.values().length)
        {
            return 0;
        }
        return chancen.get(stufe.ordinal()) * (ring == 0 ? faktorRing0 : 1.0);
    }

    public static double eliteChance(final WesenDefinition def, final Stufe stufe, final int ring, final double zivilGrad)
    {
        return eliteChance(def, stufe, ring, zivilGrad, Config.ELITE_CHANCEN.get(), Config.ELITE_FAKTOR_RING0.get(), Config.RUHE_SCHWELLE.get());
    }

    /** Welt-Stufe, nach der dieses Wesen skaliert wurde (0 Haven bis 4 Pinnacle), ohne Skalierung 0. */
    public static int stufe(final Mob mob)
    {
        return Math.max(0, mob.getPersistentData().getInt(STUFE_MARKE) - 1);
    }

    /** Merkt sich die Welt-Stufe, ohne etwas zu skalieren (Tests). */
    public static void merkeStufe(final Mob mob, final int stufe)
    {
        mob.getPersistentData().putInt(STUFE_MARKE, stufe + 1);
    }

    /** Welt-Stufe des Spielers (0 Haven bis 4 Pinnacle), -1 ohne Apotheosis. */
    public static int weltStufe(final Player spieler)
    {
        return apotheosisDa() ? ApotheosisStufe.stufe(spieler) : -1;
    }

    public static boolean apotheosisDa()
    {
        return ModList.get() != null && ModList.get().isLoaded("apotheosis");
    }

    /**
     * Wuerfelt die Elite und markiert das Wesen fuer Apotheosis. Muss vor dem Hinzufuegen zur Welt aufgerufen werden.
     *
     * @return true, wenn das Wesen als Elite markiert wurde
     */
    public static boolean eliteWuerfeln(final ServerLevel level, final Mob mob, final WesenDefinition def, final Stufe stufe, final int ring,
                                        final double zivilGrad, final RandomSource zufall)
    {
        final double chance = eliteChance(def, stufe, ring, zivilGrad);
        if (chance <= 0 || !apotheosisDa() || zufall.nextDouble() >= chance)
        {
            return false;
        }
        final Player spieler = level.getNearestPlayer(mob, -1);
        if (spieler == null)
        {
            return false;
        }
        markieren(mob, def.daten().elite().get(), spieler);
        return true;
    }

    public static void markieren(final Mob mob, final ResourceLocation elite, final Player spieler)
    {
        mob.getPersistentData().putString(APOTH_ELITE, elite.toString());
        mob.getPersistentData().putString(APOTH_SPIELER, spieler.getUUID().toString());
    }

    public static boolean istMarkiert(final Mob mob)
    {
        return mob.getPersistentData().contains(APOTH_ELITE);
    }
}
