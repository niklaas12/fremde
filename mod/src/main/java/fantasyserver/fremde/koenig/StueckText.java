package fantasyserver.fremde.koenig;

import fantasyserver.fremde.Fremde;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.component.WrittenBookContent;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Text des Stuecks "Der Koenig in Gelb" aus der Buchdatei {@code data/fremde/fremde/stueck/koenig_in_gelb.txt}
 * (Format: docs/fremde/FORMATE.md, Abschnitt Stueck).
 * <ul>
 *     <li>{@code == Akt 1 ==} und {@code == Akt 2 ==} beginnen die Akte, {@code ---} beginnt eine neue Seite,
 *     Zeilen mit {@code #} sind Anmerkungen und erscheinen nicht.</li>
 *     <li>Zeilen in Klammern sind Regieanweisungen (kursiv, grau), Zeilen aus Grossbuchstaben mit Doppelpunkt sind Rollen (fett).</li>
 *     <li>Beide Akte stehen in einem Buch: Nach dem Ende des ersten Akts blaettert man direkt in den zweiten.</li>
 *     <li>Der zweite Akt ist nahezu unleserlich: Auf den ersten Seiten blitzt noch hier und da ein Wort durch, ab
 *     {@link #VOLL_AB} des Akts ist alles verschleiert (auch Rollen und Regieanweisungen).
 *     Welche Woerter es trifft, haengt fest an ihrer Stelle, das Buch sieht also jedes Mal gleich aus.
 *     Woerter in eckigen Klammern bleiben immer lesbar.</li>
 * </ul>
 */
public final class StueckText
{
    public static final ResourceLocation DATEI = Fremde.id("fremde/stueck/koenig_in_gelb.txt");
    public static final String TITEL = "Der K\u00f6nig in Gelb";
    public static final String AUTOR = "?";
    /** Hoechstzahl Seiten im ganzen Buch (Grenze von Minecraft fuer geschriebene Buecher). */
    public static final int SEITEN_MAX = 100;
    /** Startwert: Anteil verschleierter Woerter auf der ersten Seite des zweiten Akts. */
    public static final double WAHN_START = 0.97;
    /** Startwert: ab diesem Teil des zweiten Akts ist alles verschleiert. */
    public static final double VOLL_AB = 0.1;
    private static final Pattern ROLLE = Pattern.compile("^[\\p{Lu} ]+:$");
    private static final Pattern LESBAR = Pattern.compile("\\[([^\\]]*)\\]");
    private static final Pattern WORT = Pattern.compile("\\s+|\\S+");

    private StueckText()
    {
    }

    /** Die Seiten eines Akts als rohe Zeilen: Akt 1 und 2 (Index 0 und 1), jede Seite als Liste von Zeilen. */
    public static List<List<List<String>>> akte(final List<String> zeilen)
    {
        final List<List<List<String>>> akte = new ArrayList<>(List.of(new ArrayList<>(), new ArrayList<>()));
        int akt = 0;
        List<String> seite = null;
        for (final String roh : zeilen)
        {
            final String z = roh.stripTrailing();
            if (z.startsWith("#"))
            {
                continue;
            }
            if (z.startsWith("=="))
            {
                akt = z.contains("2") ? 1 : 0;
                seite = null;
                continue;
            }
            if (z.equals("---"))
            {
                seite = null;
                continue;
            }
            if (seite == null)
            {
                if (z.isBlank())
                {
                    continue;
                }
                seite = new ArrayList<>();
                akte.get(akt).add(seite);
            }
            seite.add(z);
        }
        // Leerzeilen am Seitenende fallen weg
        akte.forEach(a -> a.forEach(s -> {
            while (!s.isEmpty() && s.get(s.size() - 1).isBlank())
            {
                s.remove(s.size() - 1);
            }
        }));
        return akte;
    }

    /** Anteil verschleierter Woerter auf Seite {@code nr} (ab 0) von {@code seiten} im zweiten Akt. */
    public static double wahn(final int nr, final int seiten)
    {
        if (seiten <= 1)
        {
            return 1;
        }
        return Math.min(1, WAHN_START + (1 - WAHN_START) * nr / (VOLL_AB * (seiten - 1)));
    }

    /** Eine Seite ganz lesbar oder ganz verschleiert (bis auf Woerter in eckigen Klammern). */
    public static Component seite(final List<String> zeilen, final boolean verschleiert)
    {
        return seite(zeilen, verschleiert ? 1 : 0, 0);
    }

    /**
     * Eine Seite als Text mit Formatierung. Eine Regieanweisung reicht von "(" bis zur Zeile, die mit ")" endet.
     * {@code wahn} ist der Anteil verschleierter Woerter (0 lesbar, 1 alles), {@code nr} die Seite fuer die feste Auswahl.
     */
    public static Component seite(final List<String> zeilen, final double wahn, final int nr)
    {
        final MutableComponent c = Component.empty();
        boolean anweisung = false;
        for (int i = 0; i < zeilen.size(); i++)
        {
            if (i > 0)
            {
                c.append("\n");
            }
            final String t = zeilen.get(i).strip();
            anweisung = anweisung || t.startsWith("(");
            c.append(zeile(zeilen.get(i), wahn, nr * 1009L + i, anweisung));
            if (anweisung && t.endsWith(")"))
            {
                anweisung = false;
            }
        }
        return c;
    }

    private static Component zeile(final String z, final double wahn, final long ort, final boolean anweisung)
    {
        final String t = z.strip();
        final Style rolle = anweisung ? Style.EMPTY.withItalic(true).withColor(ChatFormatting.DARK_GRAY)
                : ROLLE.matcher(t).matches() ? Style.EMPTY.withBold(true) : Style.EMPTY;
        if (wahn <= 0)
        {
            return Component.literal(z.replace("[", "").replace("]", "")).withStyle(rolle);
        }
        // Zerlegen in Stuecke: 0 = Leerraum, 1 = Wort, 2 = Wort in Klammern
        final List<String> text = new ArrayList<>();
        final List<Integer> art = new ArrayList<>();
        final Matcher m = LESBAR.matcher(z);
        int ab = 0;
        while (m.find())
        {
            woerter(z.substring(ab, m.start()), text, art);
            text.add(m.group(1));
            art.add(2);
            ab = m.end();
        }
        woerter(z.substring(ab), text, art);
        // Zustand je Stueck: 0 lesbar, 1 verschleiert, 2 dunkelrot
        final int[] zustand = new int[text.size()];
        int wort = 0;
        for (int k = 0; k < text.size(); k++)
        {
            if (art.get(k) == 1)
            {
                zustand[k] = new SplittableRandom(ort * 1_000_003L + wort++).nextDouble() < wahn ? 1 : 0;
            }
            else if (art.get(k) == 2)
            {
                zustand[k] = 2;
            }
        }
        // Leerraum zwischen zwei verschleierten Woertern flimmert mit
        for (int k = 1; k + 1 < text.size(); k++)
        {
            if (art.get(k) == 0 && zustand[k - 1] == 1 && zustand[k + 1] == 1)
            {
                zustand[k] = 1;
            }
        }
        final MutableComponent c = Component.empty().withStyle(rolle);
        final StringBuilder lauf = new StringBuilder();
        for (int k = 0; k < text.size(); k++)
        {
            lauf.append(text.get(k));
            if (k + 1 == text.size() || zustand[k + 1] != zustand[k])
            {
                final MutableComponent teil = Component.literal(lauf.toString());
                c.append(zustand[k] == 1 ? teil.withStyle(ChatFormatting.OBFUSCATED)
                        : zustand[k] == 2 ? teil.withStyle(ChatFormatting.DARK_RED) : teil);
                lauf.setLength(0);
            }
        }
        return c;
    }

    private static void woerter(final String s, final List<String> text, final List<Integer> art)
    {
        final Matcher w = WORT.matcher(s);
        while (w.find())
        {
            text.add(w.group());
            art.add(w.group().isBlank() ? 0 : 1);
        }
    }

    public static List<String> lies(final MinecraftServer server)
    {
        final Optional<net.minecraft.server.packs.resources.Resource> r = server.getResourceManager().getResource(DATEI);
        if (r.isPresent())
        {
            try (BufferedReader leser = r.get().openAsReader())
            {
                return leser.lines().toList();
            }
            catch (final IOException e)
            {
                Fremde.LOGGER.warn("Stueck nicht lesbar: {}", e.toString());
            }
        }
        return List.of("== Akt 1 ==", "(Die Seiten sind leer.)", "== Akt 2 ==", "(Die Seiten sind leer.)");
    }

    /** Das gebundene Buch: alle Seiten beider Akte und die Seite (ab 0), mit der der zweite Akt beginnt. */
    public record Gebunden(List<Component> seiten, int akt2)
    {
    }

    /**
     * Bindet beide Akte zu einem Buch. Der zweite Akt folgt direkt auf den ersten, sein Wahnsinn zaehlt ab seiner ersten
     * Seite. Passt nicht alles in {@link #SEITEN_MAX} Seiten, wird der erste Akt gekuerzt, damit der zweite ganz bleibt.
     */
    public static Gebunden binde(final List<String> zeilen)
    {
        final List<List<List<String>>> akte = akte(zeilen);
        final List<List<String>> zwei = akte.get(1).subList(0, Math.min(akte.get(1).size(), SEITEN_MAX - 1));
        final List<List<String>> eins = akte.get(0).subList(0, Math.min(akte.get(0).size(), SEITEN_MAX - zwei.size()));
        if (eins.size() < akte.get(0).size())
        {
            Fremde.LOGGER.warn("Stueck zu lang: erster Akt auf {} Seiten gekuerzt", eins.size());
        }
        final List<Component> seiten = new ArrayList<>();
        for (int nr = 0; nr < eins.size(); nr++)
        {
            seiten.add(seite(eins.get(nr), 0, nr));
        }
        for (int nr = 0; nr < zwei.size(); nr++)
        {
            seiten.add(seite(zwei.get(nr), wahn(nr, zwei.size()), nr));
        }
        if (seiten.isEmpty())
        {
            seiten.add(Component.literal("(Die Seiten sind leer.)").withStyle(ChatFormatting.ITALIC));
        }
        return new Gebunden(seiten, zwei.isEmpty() ? seiten.size() : eins.size());
    }

    /** Das Buch mit beiden Akten, wie es der Leser aufschlaegt. */
    public static WrittenBookContent buch(final Gebunden gebunden)
    {
        final List<Filterable<Component>> inhalt = new ArrayList<>();
        for (final Component s : gebunden.seiten())
        {
            inhalt.add(Filterable.passThrough(s));
        }
        return new WrittenBookContent(Filterable.passThrough(TITEL), AUTOR, 0, inhalt, true);
    }
}
