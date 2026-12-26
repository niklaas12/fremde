package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.drache.Drachenstufe;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.KoenigInGelb;
import fantasyserver.fremde.koenig.KoenigDaten;
import fantasyserver.fremde.koenig.Vorhang;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.kreativer;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Der Koenig in Gelb nach der zweiten Rueckmeldung (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 5.6). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class KoenigTests
{
    private static final String TEMPLATE = "leer";

    /** Er ist das maechtigste Wesen des Mods. */
    @GameTest(template = TEMPLATE, batch = "koenig_werte")
    public static void maechtigstesWesen(final GameTestHelper h)
    {
        final var werte = KoenigInGelb.attribute().build();
        final double leben = werte.getBaseValue(Attributes.MAX_HEALTH);
        final double schaden = werte.getBaseValue(Attributes.ATTACK_DAMAGE);
        for (final Drachenstufe s : Drachenstufe.values())
        {
            h.assertTrue(leben > s.leben && schaden > s.schaden, "staerker als ein Drache der Stufe " + s);
        }
        for (final var typ : FremdeEntities.TYPEN.getEntries())
        {
            final var a = net.minecraft.world.entity.ai.attributes.DefaultAttributes.hasSupplier(typ.get())
                    ? net.minecraft.world.entity.ai.attributes.DefaultAttributes.getSupplier((net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.LivingEntity>) typ.get()) : null;
            if (a != null && typ.get() != FremdeEntities.KOENIG_IN_GELB.get())
            {
                h.assertTrue(a.getBaseValue(Attributes.MAX_HEALTH) < leben, "mehr Leben als " + typ.getId());
            }
        }
        h.succeed();
    }

    /** Vor einem kreativen Leser bleibt er stehen und spielt, statt nach fuenf Sekunden zu verschwinden. */
    @GameTest(template = TEMPLATE, batch = "koenig_kreativ", timeoutTicks = 300)
    public static void bleibtVorKreativen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 40, Blocks.STONE, 7, 6, false);
        sobaldGeladen(h, p, 26, () -> {
            final ServerPlayer s = kreativer(h);
            s.teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            final KoenigInGelb k = Vorhang.erscheine(s);
            final double weit = k.distanceTo(s);
            final double hoch = Math.abs(k.getY() - s.getY());
            for (int i = 0; i < KoenigInGelb.RUHE_TICKS + 20; i++)
            {
                k.aiStep();
            }
            final boolean da = !k.isRemoved() && k.isAlive();
            final float leben = s.getHealth();
            k.kill();
            KoenigDaten.get(h.getLevel().getServer()).setzeKoenigRest(1f);
            weg(h, s);
            abbauen(h, p, 7, 6);
            h.assertTrue(da && k.isRemoved(), "bleibt vor Kreativen, /kill nimmt ihn fort");
            h.assertTrue(leben == s.getMaxHealth(), "schadet Kreativen nicht");
            h.assertTrue(weit <= Vorhang.ABSTAND + 2 && hoch <= 7, "erscheint in Sicht: " + weit + " weit, " + hoch + " hoeher oder tiefer");
            h.succeed();
        });
    }

    /** Regieanweisung: Wer gehorcht, bringt ihn aus dem Text. Wer nicht, den trifft es. */
    @GameTest(template = TEMPLATE, batch = "koenig_regie", timeoutTicks = 300)
    public static void regieanweisung(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 8, 6, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.west(4));
            final KoenigInGelb k = starr(h, FremdeEntities.KOENIG_IN_GELB.get(), p.east(3));
            k.auftritt(s, 1f);
            k.setNoAi(false);
            for (int i = 0; i <= 60; i++)
            {
                // Frisch angemeldete Spieler sind 60 Ticks unverwundbar
                s.tick();
            }
            final boolean brav = regie(k, l, s, true);
            final boolean stockt = k.stockt();
            final float mehr = k.begrenzt(10);
            final float leben = s.getHealth();
            regie(k, l, s, false);
            final boolean getroffen = s.getHealth() < leben || !s.isAlive();
            k.kill();
            weg(h, s);
            abbauen(h, p, 8, 6);
            h.assertTrue(brav && stockt && mehr == 10 * KoenigInGelb.STOCKT_MEHR, "alle knien: Er verliert die Zeile und ist verwundbar");
            h.assertTrue(getroffen, "wer nicht kniet, den trifft es");
            h.succeed();
        });
    }

    private static boolean regie(final KoenigInGelb k, final ServerLevel l, final ServerPlayer s, final boolean kniet)
    {
        s.setHealth(s.getMaxHealth());
        s.invulnerableTime = 0;
        s.setShiftKeyDown(kniet);
        k.regieBeginnt(l, KoenigInGelb.Regie.KNIEN);
        for (int i = 0; i <= KoenigInGelb.REGIE_ANSAGE + KoenigInGelb.REGIE_DAUER && k.regie() != null; i++)
        {
            if (i == KoenigInGelb.REGIE_ANSAGE + KoenigInGelb.REGIE_DAUER - 1)
            {
                // Nur der Treffer am Ende der Anweisung soll zaehlen
                s.invulnerableTime = 0;
                s.setHealth(s.getMaxHealth());
            }
            k.aiStep();
        }
        s.setShiftKeyDown(false);
        return k.regie() == null;
    }

    /** Er steht hinter dem, der ihn nicht ansieht, tauscht die Plaetze, und der Vorhang faellt erst nur zum Schein. */
    @GameTest(template = TEMPLATE, batch = "koenig_orte", timeoutTicks = 300)
    public static void stehtHinterDir(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 8, 6, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.west(3));
            s.setYRot(90);
            s.setYHeadRot(90);
            s.setXRot(0);
            final KoenigInGelb k = starr(h, FremdeEntities.KOENIG_IN_GELB.get(), p.east(5));
            k.auftritt(s, 0.3f);
            final boolean hinter = k.hinter(l, s);
            final Vec3 zu = k.position().subtract(s.position());
            final boolean ungesehen = !k.blicktAn(s, 0.3) && zu.length() < KoenigInGelb.SCHLAG_WEITE;
            final Vec3 seiner = s.position();
            final Vec3 meiner = k.position();
            final boolean tausch = k.tausche(l, s) && k.position().distanceTo(seiner) < 0.1 && s.position().distanceTo(meiner) < 0.1;
            k.falscherVorhang(l);
            final boolean fort = k.verborgen() && !k.hurt(l.damageSources().playerAttack(s), 20);
            for (int i = 0; i < KoenigInGelb.VORHANG_DAUER; i++)
            {
                s.setHealth(s.getMaxHealth());
                k.aiStep();
            }
            final boolean zurueck = !k.verborgen() && !k.geht() && k.distanceTo(s) < KoenigInGelb.SCHLAG_WEITE;
            k.kill();
            weg(h, s);
            abbauen(h, p, 8, 6);
            h.assertTrue(hinter && ungesehen, "steht hinter ihm: " + zu);
            h.assertTrue(tausch, "Platztausch");
            h.assertTrue(fort && zurueck, "falscher Vorhang: erst fort, dann hinter dem Leser");
            h.succeed();
        });
    }
}
