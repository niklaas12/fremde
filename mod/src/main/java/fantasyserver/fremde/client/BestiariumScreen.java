package fantasyserver.fremde.client;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumDaten;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import com.mojang.blaze3d.systems.RenderSystem;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Das Bestiarium als Notizbuch: bräunliche Doppelseite, Tintenzeichnung links, Notizen rechts.
 * <ul>
 *     <li>Doppelseite 0: Titelseite und Inhaltsverzeichnis der Familien (anklickbar), bei vielen Familien mit Fortsetzung</li>
 *     <li>pro Familie eine Familienseite (Klasse, Fachname, Beschreibung, Liste der Arten, Siegel wenn vollstaendig)</li>
 *     <li>danach eine Doppelseite pro Art, unbekannte als Fragezeichen</li>
 *     <li>am Ende die Chronik</li>
 * </ul>
 * Belohnungen fuer vollstaendige Familien (docs/fremde/05-systematik.md, Abschnitt 4): Siegel und Faehrten auf der
 * Familienseite, Lesezeichen am Buchrand fuer jede vollstaendige Klasse, Goldschnitt und eigener Titel, wenn alles erfasst ist.
 * Randnotiz an der Zeichnung ab "beobachtet" (03, Abschnitt 1.3): Ziel und Textecke aus assets/fremde/bestiarium/notizen.json
 * (erzeugt von werkzeuge/bestiarium.py), Text unter bestiarium.&lt;namespace&gt;.&lt;wesen&gt;.notiz.
 * Texte stehen in den Sprachdateien unter bestiarium.&lt;namespace&gt;.&lt;wesen&gt;.{art,lore,lebensraum,nutzen} und
 * familie.&lt;namespace&gt;.&lt;familie&gt;[.lore].
 */
public class BestiariumScreen extends Screen
{
    private static final ResourceLocation BUCH = Fremde.id("textures/gui/bestiarium.png");
    private static final int BREITE = 330;
    private static final int HOEHE = 210;
    private static final int TEX_B = 512;
    private static final int TEX_H = 256;
    /** Innenraender der beiden Seiten (relativ zur Buchecke). */
    private static final int LINKS_X = 22;
    private static final int RECHTS_X = 176;
    private static final int SEITE_B = 132;
    private static final int OBEN = 16;
    private static final int UNTEN = 184;

    private static final int TINTE = 0xFF3E2814;
    private static final int BLASS = 0xFF8C7052;
    private static final int ROT = 0xFF7A2A18;
    private static final int GOLD = 0xFF8A6410;
    private static final float FAEHRTE = 0.7f;
    /** Schriftgroesse der Randnotizen und Anteil der Zeichnung, den ihr Text hoechstens breit ist. */
    private static final float NOTIZ = 0.7f;
    private static final float NOTIZ_BREITE = 0.55f;
    /** So weit darf eine Randnotiz links oder rechts ueber die Zeichnung hinaus in den Seitenrand ragen. */
    private static final int NOTIZ_AUSSEN = 12;
    private static final ResourceLocation NOTIZEN_DATEI = Fremde.id("bestiarium/notizen.json");
    /** Farben der Lesezeichen, je Klasse in Buchreihenfolge. */
    private static final int[] LESEZEICHEN = {0xFF7A2A18, 0xFF3F6B3A, 0xFF2F5478, 0xFFA07A22, 0xFF6A3F78, 0xFF2F6E6A, 0xFF8A4A26,
            0xFF4E5A2A, 0xFF5A2E3E, 0xFF3A3A6A, 0xFF6E6A5A, 0xFF2A2A2A, 0xFF9C5A3A};
    private static final float KLEIN = 0.8f;
    /** Kleinste Schrift, auf die lange Texte schrumpfen, bevor sie abgeschnitten werden. */
    private static final float WINZIG = 0.5f;
    /** Unterkante fuer Text: darunter liegen Pfeile und Seitenzahl. */
    private static final int GRENZE = UNTEN - 3;
    private static final int BILD = 104;
    private static final int BILD_MIN = 60;

    private final BestiariumDaten daten;
    private final List<Doppelseite> doppelseiten = new ArrayList<>();
    private final List<Klickflaeche> klickflaechen = new ArrayList<>();
    private final Map<ResourceLocation, Integer> familienZiel = new HashMap<>();
    private final Map<ResourceLocation, Integer> seitenZiel = new HashMap<>();
    private List<BestiariumDaten.Familie> inhaltTitel = List.of();
    private int chronikZiel = -1;
    private int aktuell;
    private int x0;
    private int y0;
    private PageButton vor;
    private PageButton zurueck;

    private sealed interface Doppelseite permits Titel, Inhalt, Familie, Wesen, Chronik
    {
    }

    private record Inhalt(List<BestiariumDaten.Familie> links, List<BestiariumDaten.Familie> rechts) implements Doppelseite
    {
    }

    private record Familie(BestiariumDaten.Familie familie) implements Doppelseite
    {
    }

    private record Titel() implements Doppelseite
    {
    }

    private record Wesen(BestiariumDaten.Seite seite) implements Doppelseite
    {
    }

    private record Chronik(List<FormattedCharSequence> links, List<FormattedCharSequence> rechts, boolean erste) implements Doppelseite
    {
    }

    private record Klickflaeche(int x, int y, int b, int h, int ziel)
    {
        boolean trifft(final double mx, final double my)
        {
            return mx >= x && mx < x + b && my >= y && my < y + h;
        }
    }

    public BestiariumScreen(final BestiariumDaten daten)
    {
        super(Component.translatable("item.fremde.bestiarium"));
        this.daten = daten;
    }

    /** Ziel des Strichs (Anteil der Zeichnung) und Platz des Texts: o, m oder u (oben, Mitte, unten), dazu l oder r. */
    private record Notiz(float x, float y, String ecke)
    {
    }

    private final Map<ResourceLocation, Notiz> notizen = new HashMap<>();

    @Override
    protected void init()
    {
        ladeNotizen();
        x0 = (width - BREITE) / 2;
        y0 = (height - HOEHE) / 2;
        doppelseiten.clear();
        familienZiel.clear();
        seitenZiel.clear();
        doppelseiten.add(new Titel());
        inhaltSeiten();
        for (final BestiariumDaten.Familie f : daten.gefundeneFamilien())
        {
            familienZiel.put(f.id(), doppelseiten.size());
            doppelseiten.add(new Familie(f));
            for (final BestiariumDaten.Seite s : daten.seiten(f.id()))
            {
                seitenZiel.put(s.wesen(), doppelseiten.size());
                doppelseiten.add(new Wesen(s));
            }
        }
        chronikZiel = doppelseiten.size();
        chronikSeiten();
        zurueck = addRenderableWidget(new PageButton(x0 + 24, y0 + HOEHE - 26, false, b -> blaettern(-1), true));
        vor = addRenderableWidget(new PageButton(x0 + BREITE - 47, y0 + HOEHE - 26, true, b -> blaettern(1), true));
        aktuell = Math.min(aktuell, doppelseiten.size() - 1);
        knoepfe();
    }

    private static final int INHALT_ZEILE = 11;
    private static final int INHALT_TITEL = (UNTEN - 10 - (OBEN + 20)) / INHALT_ZEILE;
    private static final int INHALT_SEITE = (UNTEN - 10 - (OBEN + 4)) / INHALT_ZEILE;

    /** Inhaltsverzeichnis: erst rechts neben der Titelseite, der Rest auf eigenen Doppelseiten. */
    private void inhaltSeiten()
    {
        final List<BestiariumDaten.Familie> alle = daten.gefundeneFamilien();
        inhaltTitel = alle.subList(0, Math.min(alle.size(), INHALT_TITEL));
        for (int i = INHALT_TITEL; i < alle.size(); i += 2 * INHALT_SEITE)
        {
            final List<BestiariumDaten.Familie> links = alle.subList(i, Math.min(alle.size(), i + INHALT_SEITE));
            final List<BestiariumDaten.Familie> rechts = i + INHALT_SEITE < alle.size()
                    ? alle.subList(i + INHALT_SEITE, Math.min(alle.size(), i + 2 * INHALT_SEITE)) : List.of();
            doppelseiten.add(new Inhalt(List.copyOf(links), List.copyOf(rechts)));
        }
    }

    private void chronikSeiten()
    {
        final int zeilenProSeite = (int) ((UNTEN - OBEN - 16) / (font.lineHeight * KLEIN));
        final List<FormattedCharSequence> zeilen = new ArrayList<>();
        if (daten.chronik().isEmpty())
        {
            zeilen.addAll(umbrechen(Component.translatable("bestiarium.fremde.chronik.leer")));
        }
        for (final Component c : daten.chronik())
        {
            zeilen.addAll(umbrechen(c));
            zeilen.add(FormattedCharSequence.EMPTY);
        }
        boolean erste = true;
        for (int i = 0; i < zeilen.size(); i += 2 * zeilenProSeite)
        {
            final List<FormattedCharSequence> links = zeilen.subList(i, Math.min(zeilen.size(), i + zeilenProSeite));
            final List<FormattedCharSequence> rechts = i + zeilenProSeite < zeilen.size()
                    ? zeilen.subList(i + zeilenProSeite, Math.min(zeilen.size(), i + 2 * zeilenProSeite)) : List.of();
            doppelseiten.add(new Chronik(List.copyOf(links), List.copyOf(rechts), erste));
            erste = false;
        }
    }

    private List<FormattedCharSequence> umbrechen(final FormattedText text)
    {
        return font.split(text, (int) (SEITE_B / KLEIN));
    }

    private void blaettern(final int richtung)
    {
        aktuell = Math.max(0, Math.min(doppelseiten.size() - 1, aktuell + richtung));
        knoepfe();
    }

    private void knoepfe()
    {
        zurueck.visible = aktuell > 0;
        vor.visible = aktuell < doppelseiten.size() - 1;
    }

    @Override
    public boolean keyPressed(final int taste, final int scan, final int mod)
    {
        if (taste == GLFW.GLFW_KEY_LEFT || taste == GLFW.GLFW_KEY_PAGE_UP)
        {
            zurueck.onPress();
            return true;
        }
        if (taste == GLFW.GLFW_KEY_RIGHT || taste == GLFW.GLFW_KEY_PAGE_DOWN)
        {
            vor.onPress();
            return true;
        }
        return super.keyPressed(taste, scan, mod);
    }

    @Override
    public boolean mouseClicked(final double mx, final double my, final int knopf)
    {
        for (final Klickflaeche k : klickflaechen)
        {
            if (knopf == 0 && k.trifft(mx, my))
            {
                aktuell = k.ziel();
                knoepfe();
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 1f));
                return true;
            }
        }
        return super.mouseClicked(mx, my, knopf);
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    public void render(final GuiGraphics g, final int mx, final int my, final float delta)
    {
        super.render(g, mx, my, delta);
        klickflaechen.clear();
        switch (doppelseiten.get(aktuell))
        {
            case Titel t -> titel(g, mx, my);
            case Inhalt i -> {
                inhaltListe(g, mx, my, i.links(), x0 + LINKS_X, y0 + OBEN + 4);
                inhaltListe(g, mx, my, i.rechts(), x0 + RECHTS_X, y0 + OBEN + 4);
            }
            case Familie f -> familie(g, mx, my, f.familie());
            case Wesen w -> wesen(g, mx, my, w.seite());
            case Chronik c -> chronik(g, c);
        }
        if (aktuell > 0)
        {
            link(g, mx, my, Component.translatable("bestiarium.fremde.inhalt"), x0 + LINKS_X, y0 + 8, 0);
        }
        final String nummer = (aktuell + 1) + " / " + doppelseiten.size();
        klein(g, Component.literal(nummer), x0 + RECHTS_X + SEITE_B / 2 - (int) (font.width(nummer) * KLEIN / 2), y0 + HOEHE - 22, BLASS);
        final Component tipp = lesezeichen(g, mx, my);
        if (tipp != null)
        {
            g.renderTooltip(font, tipp, mx, my);
        }
    }

    @Override
    public void renderBackground(final GuiGraphics g, final int mx, final int my, final float delta)
    {
        super.renderBackground(g, mx, my, delta);
        g.blit(BUCH, x0, y0, 0, 0, BREITE, HOEHE, TEX_B, TEX_H);
        if (daten.alleVollstaendig())
        {
            goldschnitt(g);
        }
    }

    /** Goldschnitt: Seitenschnitt unten und die aeusseren Raender der Seiten vergoldet. */
    private void goldschnitt(final GuiGraphics g)
    {
        final int[] gold = {0xFFB8902C, 0xFFE6C25A, 0xFFC9A040};
        for (int i = 0; i < gold.length; i++)
        {
            final int y = y0 + 198 + i;
            g.fill(x0 + 10, y, x0 + 311, y + 1, gold[i]);
            g.fill(x0 + 316, y, x0 + 320, y + 1, gold[i]);
        }
        g.fill(x0 + 8, y0 + 7, x0 + 9, y0 + 201, gold[0]);
        g.fill(x0 + 9, y0 + 7, x0 + 10, y0 + 201, gold[1]);
        g.fill(x0 + 320, y0 + 7, x0 + 321, y0 + 201, gold[1]);
        g.fill(x0 + 321, y0 + 7, x0 + 322, y0 + 201, gold[0]);
    }

    /**
     * Lesezeichen am rechten Buchrand, eines je vollstaendiger Klasse, an festem Platz. Ein Klick springt zur ersten Familie
     * der Klasse. Das Zeichen der aufgeschlagenen Klasse ragt weiter heraus.
     *
     * @return Name der Klasse unter der Maus (Tooltip) oder {@code null}
     */
    private Component lesezeichen(final GuiGraphics g, final int mx, final int my)
    {
        final List<String> klassen = daten.klassen();
        if (klassen.isEmpty())
        {
            return null;
        }
        final int fach = Math.min(16, (HOEHE - 24) / klassen.size());
        final String offen = aufgeschlageneKlasse();
        Component tipp = null;
        for (int i = 0; i < klassen.size(); i++)
        {
            final String klasse = klassen.get(i);
            final BestiariumDaten.Familie erste = daten.ersteFamilie(klasse);
            final Integer ziel = erste == null ? null : familienZiel.get(erste.id());
            if (ziel == null || !daten.klasseVollstaendig(klasse))
            {
                continue;
            }
            final int x = x0 + BREITE - 4;
            final int y = y0 + 12 + i * fach;
            final int h = fach - 3;
            final Klickflaeche k = new Klickflaeche(x, y, 15, h, ziel);
            klickflaechen.add(k);
            final boolean ueber = k.trifft(mx, my);
            final int b = ueber || klasse.equals(offen) ? 14 : 10;
            final int farbe = LESEZEICHEN[i % LESEZEICHEN.length];
            final int dunkel = 0xFF000000 | (farbe & 0xFEFEFE) >> 1;
            g.fill(x, y, x + b, y + h, farbe);
            g.fill(x, y + h - 1, x + b, y + h, dunkel);
            g.fill(x + b - 1, y, x + b, y + h, dunkel);
            if (ueber)
            {
                tipp = Component.translatable("klasse.fremde." + klasse);
            }
        }
        return tipp;
    }

    /** Klasse der aufgeschlagenen Familien- oder Artseite, sonst {@code null}. */
    private String aufgeschlageneKlasse()
    {
        final ResourceLocation familie = switch (doppelseiten.get(aktuell))
        {
            case Familie f -> f.familie().id();
            case Wesen w -> w.seite().familie();
            default -> null;
        };
        if (familie == null)
        {
            return null;
        }
        return daten.familien().stream().filter(f -> f.id().equals(familie)).map(BestiariumDaten.Familie::klasse).findFirst().orElse(null);
    }

    private void titel(final GuiGraphics g, final int mx, final int my)
    {
        final int mitteL = x0 + LINKS_X + SEITE_B / 2;
        final boolean gold = daten.alleVollstaendig();
        final String titel = gold ? "bestiarium.fremde.titel_gold" : "bestiarium.fremde.titel";
        zentriert(g, Component.translatable(titel + "1"), mitteL, y0 + 46, 1.3f, gold ? GOLD : TINTE);
        zentriert(g, Component.translatable(titel + "2"), mitteL, y0 + 62, 1.3f, gold ? GOLD : TINTE);
        g.fill(mitteL - 40, y0 + 80, mitteL + 40, y0 + 81, gold ? 0xFFC9A040 : BLASS);
        zentriert(g, Component.literal(daten.spieler()), mitteL, y0 + 92, 1f, ROT);
        if (gold)
        {
            zentriert(g, Component.translatable("bestiarium.fremde.goldschnitt"), mitteL, y0 + 106, KLEIN, GOLD);
        }
        final long gefunden = daten.seiten().stream().filter(s -> s.stufe() > BestiariumWissen.UNBEKANNT).count();
        zentriert(g, Component.translatable("bestiarium.fremde.anzahl", gefunden, daten.seiten().size()), mitteL, y0 + 130, KLEIN, BLASS);
        zentriert(g, Component.translatable("bestiarium.fremde.spieltag", daten.spieltag()), mitteL, y0 + 142, KLEIN, BLASS);
        if (!daten.erstgeborene().isEmpty())
        {
            final boolean alle = daten.erstgeborene().size() == fantasyserver.fremde.drache.Drachenelement.values().length;
            zentriert(g, Component.translatable(alle ? "bestiarium.fremde.erstgeborene.alle" : "bestiarium.fremde.erstgeborene"), mitteL, y0 + 156, KLEIN, GOLD);
            if (!alle)
            {
                zentriert(g, net.minecraft.network.chat.ComponentUtils.formatList(daten.erstgeborene(), fantasyserver.fremde.drache.Erstgeborene::name), mitteL, y0 + 166, KLEIN, ROT);
            }
        }

        int y = y0 + OBEN + 4;
        g.drawString(font, Component.translatable("bestiarium.fremde.inhalt"), x0 + RECHTS_X, y, TINTE, false);
        y = inhaltTitel.isEmpty() ? absatz(g, Component.translatable("bestiarium.fremde.inhalt.leer"), x0 + RECHTS_X, y + 16, BLASS)
                : inhaltListe(g, mx, my, inhaltTitel, x0 + RECHTS_X, y + 16);
        if (chronikZiel < doppelseiten.size())
        {
            link(g, mx, my, Component.translatable("bestiarium.fremde.chronik"), x0 + RECHTS_X, y + 4, chronikZiel);
        }
    }

    /** Familien mit Anzahl gefundener Arten, vollstaendige Familien rot. @return y unter der Liste */
    private int inhaltListe(final GuiGraphics g, final int mx, final int my, final List<BestiariumDaten.Familie> liste, final int x, final int y)
    {
        int yy = y;
        for (final BestiariumDaten.Familie f : liste)
        {
            final List<BestiariumDaten.Seite> arten = daten.seiten(f.id());
            final long n = arten.stream().filter(s -> s.stufe() > BestiariumWissen.UNBEKANNT).count();
            link(g, mx, my, Component.translatable("familie." + f.id().getNamespace() + "." + f.id().getPath()), x, yy, familienZiel.get(f.id()));
            final String zahl = n + "/" + arten.size();
            klein(g, Component.literal(zahl), x + SEITE_B - (int) (font.width(zahl) * KLEIN), yy + 1, daten.vollstaendig(f.id()) ? ROT : BLASS);
            yy += INHALT_ZEILE;
        }
        return yy;
    }

    private void familie(final GuiGraphics g, final int mx, final int my, final BestiariumDaten.Familie f)
    {
        final String basis = "familie." + f.id().getNamespace() + "." + f.id().getPath();
        final int lx = x0 + LINKS_X;
        final int rx = x0 + RECHTS_X;
        final int mitteL = lx + SEITE_B / 2;
        zentriert(g, Component.translatable("klasse.fremde." + f.klasse()), mitteL, y0 + OBEN + 6, KLEIN, BLASS);
        zentriert(g, Component.translatable(basis), mitteL, y0 + OBEN + 18, 1.3f, TINTE);
        if (!f.fachname().isEmpty())
        {
            zentriert(g, Component.literal(f.fachname()).withStyle(Style.EMPTY.withItalic(true)), mitteL, y0 + OBEN + 34, KLEIN, ROT);
        }
        g.fill(mitteL - 40, y0 + OBEN + 45, mitteL + 40, y0 + OBEN + 46, BLASS);
        final List<Stueck> lore = List.of(new Stueck(Component.translatable(basis + ".lore").withStyle(Style.EMPTY.withItalic(true)), TINTE, 0));
        final int loreY = y0 + OBEN + 52;
        final int loreUnten = daten.vollstaendig(f.id()) ? y0 + UNTEN - 44 : y0 + GRENZE;
        setze(g, lore, lx, loreY, SEITE_B, skala(lore, SEITE_B, loreUnten - loreY));
        if (daten.vollstaendig(f.id()))
        {
            siegel(g, lx + SEITE_B - 22, y0 + UNTEN - 24);
        }

        final List<BestiariumDaten.Seite> eintraege = daten.seiten(f.id());
        final long arten = eintraege.size();
        final long gefunden = eintraege.stream().filter(s -> s.stufe() > BestiariumWissen.UNBEKANNT).count();
        g.drawString(font, Component.translatable("bestiarium.fremde.arten"), rx, y0 + OBEN + 4, TINTE, false);
        final String zahl = gefunden + "/" + arten;
        klein(g, Component.literal(zahl), rx + SEITE_B - (int) (font.width(zahl) * KLEIN), y0 + OBEN + 5, BLASS);
        int y = y0 + OBEN + 20;
        for (final BestiariumDaten.Seite s : eintraege)
        {
            if (y > y0 + UNTEN - 8)
            {
                break;
            }
            final int x = rx;
            final boolean bekannt = s.stufe() > BestiariumWissen.UNBEKANNT;
            final Component name = bekannt ? Component.translatable(s.name()) : Component.literal("? ? ?");
            kleinerLink(g, mx, my, name, x, y, seitenZiel.get(s.wesen()), bekannt ? TINTE : BLASS);
            if (bekannt && s.seltenheit() != 0)
            {
                final Component zusatz = Component.translatable("bestiarium.fremde.seltenheit." + s.seltenheit());
                klein(g, zusatz, rx + SEITE_B - (int) (font.width(zusatz) * KLEIN), y, BLASS);
            }
            if (s.faehrte().bekannt())
            {
                passend(g, s.faehrte().text(), x + 4, y + 9, FAEHRTE, BLASS);
                y += 18;
            }
            else
            {
                y += 10;
            }
        }
    }

    /** Rotes Wachssiegel fuer eine vollstaendige Familie. */
    private void siegel(final GuiGraphics g, final int mx, final int my)
    {
        final int r = 17;
        for (int dy = -r; dy <= r; dy++)
        {
            final int dx = (int) Math.round(Math.sqrt(r * r - dy * dy));
            g.fill(mx - dx, my + dy, mx + dx, my + dy + 1, dy % 5 == 0 ? 0xFF6A2214 : ROT);
        }
        // Der Schriftzug muss ganz im Wachs liegen: helle Schrift auf dem Papier waere unsichtbar
        final Component text = Component.translatable("bestiarium.fremde.siegel");
        final float s = Math.min(0.6f, (2 * r - 6) / (float) Math.max(1, font.width(text)));
        zentriert(g, text, mx, my - Math.round(font.lineHeight * s / 2f), s, 0xFFE8C9A0);
    }

    private void wesen(final GuiGraphics g, final int mx, final int my, final BestiariumDaten.Seite s)
    {
        final String basis = "bestiarium." + s.wesen().getNamespace() + "." + s.wesen().getPath();
        final int lx = x0 + LINKS_X;
        final int rx = x0 + RECHTS_X;
        final int by = y0 + OBEN + 4;
        final int unten = y0 + GRENZE;
        final Component ort = s.ring() == fantasyserver.fremde.bestiarium.Art.RING_AUSSERHALB
                ? Component.translatable("bestiarium.fremde.ausserhalb")
                : s.ring() >= 5 ? Component.translatable("bestiarium.fremde.fuerst")
                : !s.ringName().isEmpty() ? Component.translatable(s.ringName())
                : Component.translatable("bestiarium.fremde.ring", s.ring());
        final Component familie = Component.translatable("familie." + s.familie().getNamespace() + "." + s.familie().getPath());
        // Kopfzeile: lange Familien- und Ortsnamen werden kleiner statt ueber den Rand zu laufen
        // Beim blossen Ansehen steht noch nicht da, wo es zuhause ist
        final boolean ortBekannt = s.stufe() >= BestiariumWissen.BEOBACHTET || s.ring() >= 5;
        final Component rest = ortBekannt ? Component.literal(" \u00b7 ").append(ort) : Component.empty();
        final float ks = Math.min(KLEIN, SEITE_B / (float) Math.max(1, font.width(familie) + font.width(rest)));
        kleinerLink(g, mx, my, familie, rx, y0 + 9, familienZiel.get(s.familie()), BLASS, ks);
        klein(g, rest, rx + (int) (font.width(familie) * ks), y0 + 9, BLASS, ks);
        if (s.stufe() == BestiariumWissen.UNBEKANNT)
        {
            zentriert(g, Component.literal("?"), lx + SEITE_B / 2, by + BILD / 2 - 20, 5f, BLASS);
            g.drawString(font, Component.translatable("bestiarium.fremde.unbekannt"), rx, y0 + OBEN + 4, TINTE, false);
            absatz(g, Component.translatable("bestiarium.fremde.unbekannt.text"), rx, y0 + OBEN + 22, BLASS);
            return;
        }
        // Linke Seite: Zeichnung, darunter Art und Lebensraum. Bei langem Text wird die Zeichnung kleiner, dann die Schrift.
        final Component stufe = Component.translatable("bestiarium.fremde.stufe." + (s.vertraut() >= 100 ? 4 : s.stufe()));
        final List<Stueck> links = new ArrayList<>();
        links.add(new Stueck(Component.translatable(basis + ".art").append(" \u00b7 ").append(stufe), ROT, 3));
        if (s.stufe() >= BestiariumWissen.BEOBACHTET)
        {
            links.add(new Stueck(Component.translatable("bestiarium.fremde.lebensraum"), TINTE, 1));
            links.add(new Stueck(Component.translatable(basis + ".lebensraum"), TINTE, 3));
            if (!s.heimat().isEmpty())
            {
                final MutableComponent orte = Component.empty();
                for (final String o : s.heimat())
                {
                    orte.append(orte.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable(o));
                }
                links.add(new Stueck(Component.translatable("bestiarium.fremde.heimat", orte), GOLD, 3));
            }
            if (!s.herkunft().isEmpty())
            {
                links.add(new Stueck(Component.translatable("bestiarium.fremde.herkunft", Component.translatable(s.herkunft())), GOLD, 3));
            }
        }
        else
        {
            links.add(new Stueck(Component.translatable("bestiarium.fremde.lebensraum.fehlt", s.beobachtet()), BLASS, 3));
        }
        anatomie(links, s, basis);
        if (!s.farbschlaege().isEmpty())
        {
            final MutableComponent farben = Component.empty();
            for (final String f : s.farbschlaege())
            {
                farben.append(farben.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable(f));
            }
            links.add(new Stueck(Component.translatable("bestiarium.fremde.farbschlag", farben), GOLD, 0));
        }
        final int bild = Math.max(BILD_MIN, Math.min(BILD, (int) Math.floor(unten - by - 6 - hoehe(links, KLEIN, SEITE_B))));
        final int bx = lx + (SEITE_B - bild) / 2;
        // Die Zeichnungen sind halbtransparente Tinte: ohne Blending wird jede Schraffur zum Klecks
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(Bestiarium.zeichnung(s.wesen()), bx, by, 0, 0, bild, bild, bild, bild);
        RenderSystem.disableBlend();
        if (s.stufe() >= BestiariumWissen.BEOBACHTET)
        {
            randnotiz(g, s.wesen(), basis, bx, by, bild);
        }
        final int textY = by + bild + 6;
        setze(g, links, lx, textY, SEITE_B, skala(links, SEITE_B, unten - textY));

        // Rechte Seite: Name, Beschreibung, Nutzen
        final Component name = Component.translatable(s.name());
        final float ns = Math.min(1f, SEITE_B / (float) Math.max(1, font.width(name)));
        g.pose().pushPose();
        g.pose().translate(rx, y0 + OBEN + 4, 0);
        g.pose().scale(ns, ns, 1f);
        g.drawString(font, name, 0, 0, TINTE, false);
        g.pose().popPose();
        g.fill(rx, y0 + OBEN + 14, rx + (int) (font.width(name) * ns), y0 + OBEN + 15, BLASS);
        final List<Stueck> rechts = new ArrayList<>();
        // Beim Ansehen nur der erste Eindruck, die ganze Notiz erst nach dem Beobachten
        final String lore = I18n.get(basis + ".lore");
        rechts.add(new Stueck(Component.literal(s.stufe() >= BestiariumWissen.BEOBACHTET ? lore : ersterSatz(lore)).withStyle(Style.EMPTY.withItalic(true)), TINTE, 6));
        if (s.stufe() >= BestiariumWissen.ERFORSCHT)
        {
            rechts.add(new Stueck(Component.translatable("bestiarium.fremde.umgang"), TINTE, 1));
            rechts.add(new Stueck(Component.literal(ohneBeute(I18n.get(basis + ".nutzen"))), TINTE, 4));
        }
        else
        {
            rechts.add(new Stueck(s.stufe() >= BestiariumWissen.BEOBACHTET ? Component.translatable("bestiarium.fremde.umgang.fehlt", s.beobachtet())
                    : Component.translatable("bestiarium.fremde.umgang.fern"), BLASS, 4));
        }
        if (s.vertraut() >= 100)
        {
            rechts.add(new Stueck(Component.translatable("bestiarium.fremde.vertraut"), GOLD, 1));
            rechts.add(new Stueck(s.faehrte().text(), TINTE, 0));
        }
        else if (s.vertraut() > 0)
        {
            rechts.add(new Stueck(Component.translatable("bestiarium.fremde.vertrautheit", s.vertraut()), BLASS, 0));
        }
        final int rechtsY = y0 + OBEN + 22;
        setze(g, rechts, rx, rechtsY, SEITE_B, skala(rechts, SEITE_B, unten - 8 - rechtsY));
        if (!I18n.exists(basis + ".lore"))
        {
            klein(g, Component.literal(basis), rx, y0 + UNTEN - 8, ROT);
        }
    }

    /** Beute und Koerperbau: was man vom Erlegen weiss. */
    private static void anatomie(final List<Stueck> links, final BestiariumDaten.Seite s, final String basis)
    {
        if (s.anatomie() >= BestiariumWissen.BEUTE)
        {
            links.add(new Stueck(Component.translatable("bestiarium.fremde.anatomie"), TINTE, 1));
            final String notiert = beute(I18n.get(basis + ".nutzen"));
            final Component beute = !notiert.isEmpty() ? Component.literal(notiert) : s.beute().isEmpty() ? null
                    : net.minecraft.network.chat.ComponentUtils.formatList(s.beute(), k -> Component.translatable(k));
            if (beute != null)
            {
                links.add(new Stueck(Component.translatable("bestiarium.fremde.beute", beute), TINTE, 0));
            }
        }
        if (s.koerper().size() == 4)
        {
            final MutableComponent k = Component.translatable("bestiarium.fremde.koerper.leben", s.koerper().get(0));
            if (s.koerper().get(1) > 0)
            {
                k.append(", ").append(Component.translatable("bestiarium.fremde.koerper.ruestung", s.koerper().get(1)));
            }
            if (s.koerper().get(2) > 0)
            {
                k.append(", ").append(Component.translatable("bestiarium.fremde.koerper.angriff", s.koerper().get(2)));
            }
            if (s.koerper().get(3) > 0)
            {
                k.append(", ").append(Component.translatable("bestiarium.fremde.koerper.feuerfest"));
            }
            links.add(new Stueck(k, TINTE, 3));
        }
        else if (s.erlegt() > 0 && s.anatomie() < BestiariumWissen.KOERPERBAU)
        {
            links.add(new Stueck(Component.translatable("bestiarium.fremde.erlegt", s.erlegt(), s.noetig()), BLASS, 3));
        }
    }

    private static final java.util.regex.Pattern SATZ = java.util.regex.Pattern.compile("^(.+?[.!?])\\s.+", java.util.regex.Pattern.DOTALL);
    private static final java.util.regex.Pattern DROPS = java.util.regex.Pattern.compile("^(.*?)\\s*\\bDrops: (.+)$", java.util.regex.Pattern.DOTALL);

    private static String ersterSatz(final String text)
    {
        final java.util.regex.Matcher m = SATZ.matcher(text);
        return m.matches() ? m.group(1) + " \u2026" : text;
    }

    /** Viele Notizen enden mit "Drops: ...". Das gehoert zur Anatomie. */
    private static String ohneBeute(final String nutzen)
    {
        final java.util.regex.Matcher m = DROPS.matcher(nutzen);
        return m.matches() && !m.group(1).isBlank() ? m.group(1) : nutzen;
    }

    private static String beute(final String nutzen)
    {
        final java.util.regex.Matcher m = DROPS.matcher(nutzen);
        return m.matches() ? m.group(2) : "";
    }

    private void ladeNotizen()
    {
        notizen.clear();
        final Optional<Resource> r = Minecraft.getInstance().getResourceManager().getResource(NOTIZEN_DATEI);
        if (r.isEmpty())
        {
            return;
        }
        try (Reader leser = r.get().openAsReader())
        {
            for (final Map.Entry<String, JsonElement> e : JsonParser.parseReader(leser).getAsJsonObject().entrySet())
            {
                final JsonObject n = e.getValue().getAsJsonObject();
                notizen.put(Fremde.id(e.getKey()), new Notiz(n.get("x").getAsFloat(), n.get("y").getAsFloat(), n.get("ecke").getAsString()));
            }
        }
        catch (final IOException | RuntimeException e)
        {
            Fremde.LOGGER.warn("Randnotizen des Bestiariums nicht lesbar", e);
        }
    }

    /**
     * Kleiner Text in einer leeren Ecke der Zeichnung, dazu ein gepunkteter Strich zum Koerperteil.
     */
    private void randnotiz(final GuiGraphics g, final ResourceLocation wesen, final String basis, final int bx, final int by, final int bild)
    {
        final Notiz n = notizen.get(wesen);
        if (n == null || !I18n.exists(basis + ".notiz"))
        {
            return;
        }
        final List<FormattedCharSequence> zeilen = font.split(Component.translatable(basis + ".notiz"), (int) (bild * NOTIZ_BREITE / NOTIZ));
        final float zeile = font.lineHeight * NOTIZ;
        int breite = 0;
        for (final FormattedCharSequence z : zeilen)
        {
            breite = Math.max(breite, (int) Math.ceil(font.width(z) * NOTIZ));
        }
        final int hoehe = (int) Math.ceil(zeilen.size() * zeile);
        final boolean rechts = n.ecke().endsWith("r");
        final char lage = n.ecke().charAt(0);
        final int tx = rechts ? bx + bild + NOTIZ_AUSSEN - breite : bx - NOTIZ_AUSSEN;
        final int ty = lage == 'u' ? by + bild - hoehe : lage == 'm' ? by + (bild - hoehe) / 2 : by;
        for (int i = 0; i < zeilen.size(); i++)
        {
            final float lx = rechts ? bx + bild + NOTIZ_AUSSEN - font.width(zeilen.get(i)) * NOTIZ : bx - NOTIZ_AUSSEN;
            g.pose().pushPose();
            g.pose().translate(lx, ty + i * zeile, 0);
            g.pose().scale(NOTIZ, NOTIZ, 1);
            g.drawString(font, zeilen.get(i), 0, 0, BLASS, false);
            g.pose().popPose();
        }
        // Strich vom Rand des Texts zum Ziel, gepunktet, mit kleinem Punkt am Ziel
        final int zx = bx + Math.round(n.x() * bild);
        final int zy = by + Math.round(n.y() * bild);
        final int sx = lage == 'm' ? (rechts ? tx - 2 : tx + breite + 1) : Math.max(tx, Math.min(tx + breite, zx));
        final int sy = lage == 'm' ? ty + hoehe / 2 : lage == 'u' ? ty - 2 : ty + hoehe + 1;
        final int dx = zx - sx;
        final int dy = zy - sy;
        final int schritte = Math.max(Math.abs(dx), Math.abs(dy));
        for (int i = 0; i < schritte - 2; i += 2)
        {
            final int px = sx + Math.round((float) dx * i / schritte);
            final int py = sy + Math.round((float) dy * i / schritte);
            g.fill(px, py, px + 1, py + 1, BLASS);
        }
        g.fill(zx - 1, zy - 1, zx + 1, zy + 1, TINTE);
    }

    private void chronik(final GuiGraphics g, final Chronik c)
    {
        int y = y0 + OBEN + 4;
        if (c.erste())
        {
            g.drawString(font, Component.translatable("bestiarium.fremde.chronik"), x0 + LINKS_X, y, TINTE, false);
            y += 14;
        }
        zeilen(g, c.links(), x0 + LINKS_X, y);
        zeilen(g, c.rechts(), x0 + RECHTS_X, y0 + OBEN + 4);
    }

    // ---------------------------------------------------------------- Hilfen

    private void zeilen(final GuiGraphics g, final List<FormattedCharSequence> zeilen, final int x, final int y)
    {
        float yy = y;
        for (final FormattedCharSequence z : zeilen)
        {
            g.pose().pushPose();
            g.pose().translate(x, yy, 0);
            g.pose().scale(KLEIN, KLEIN, 1f);
            g.drawString(font, z, 0, 0, TINTE, false);
            g.pose().popPose();
            yy += font.lineHeight * KLEIN;
        }
    }

    /** Text in kleiner Schrift umbrechen und zeichnen. @return y unter dem Absatz */
    private int absatz(final GuiGraphics g, final Component text, final int x, final int y, final int farbe)
    {
        float yy = y;
        for (final FormattedCharSequence z : umbrechen(text))
        {
            if (yy > y0 + UNTEN)
            {
                break;
            }
            g.pose().pushPose();
            g.pose().translate(x, yy, 0);
            g.pose().scale(KLEIN, KLEIN, 1f);
            g.drawString(font, z, 0, 0, farbe, false);
            g.pose().popPose();
            yy += font.lineHeight * KLEIN;
        }
        return (int) Math.ceil(yy);
    }

    /** Ein Absatz in einem Textblock, mit Abstand danach in Pixeln. */
    private record Stueck(Component text, int farbe, int abstand)
    {
    }

    /** Hoehe eines Textblocks bei dieser Schriftgroesse. */
    private float hoehe(final List<Stueck> teile, final float s, final int breite)
    {
        float h = 0;
        for (final Stueck t : teile)
        {
            h += font.split(t.text(), (int) (breite / s)).size() * font.lineHeight * s + t.abstand();
        }
        return h;
    }

    /** Groesste Schrift bis {@link #KLEIN}, in der der Block in die Hoehe passt. */
    private float skala(final List<Stueck> teile, final int breite, final int hoehe)
    {
        for (float s = KLEIN; s > WINZIG; s -= 0.05f)
        {
            if (hoehe(teile, s, breite) <= hoehe)
            {
                return s;
            }
        }
        return WINZIG;
    }

    /** Textblock umbrechen und in dieser Schriftgroesse zeichnen. @return y unter dem Block */
    private int setze(final GuiGraphics g, final List<Stueck> teile, final int x, final int y, final int breite, final float s)
    {
        float yy = y;
        for (final Stueck t : teile)
        {
            for (final FormattedCharSequence z : font.split(t.text(), (int) (breite / s)))
            {
                g.pose().pushPose();
                g.pose().translate(x, yy, 0);
                g.pose().scale(s, s, 1f);
                g.drawString(font, z, 0, 0, t.farbe(), false);
                g.pose().popPose();
                yy += font.lineHeight * s;
            }
            yy += t.abstand();
        }
        return (int) Math.ceil(yy);
    }

    private void klein(final GuiGraphics g, final Component text, final int x, final int y, final int farbe)
    {
        klein(g, text, x, y, farbe, KLEIN);
    }

    private void klein(final GuiGraphics g, final Component text, final int x, final int y, final int farbe, final float skala)
    {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(skala, skala, 1f);
        g.drawString(font, text, 0, 0, farbe, false);
        g.pose().popPose();
    }

    /** Text in hoechstens dieser Groesse, kleiner, falls er sonst ueber den Seitenrand ragt. */
    private void passend(final GuiGraphics g, final Component text, final int x, final int y, final float skala, final int farbe)
    {
        final float s = Math.min(skala, (x0 + RECHTS_X + SEITE_B - x) / (float) Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(s, s, 1f);
        g.drawString(font, text, 0, 0, farbe, false);
        g.pose().popPose();
    }

    private void zentriert(final GuiGraphics g, final Component text, final int mitte, final int y, final float skala, final int farbe)
    {
        g.pose().pushPose();
        g.pose().translate(mitte - font.width(text) * skala / 2f, y, 0);
        g.pose().scale(skala, skala, 1f);
        g.drawString(font, text, 0, 0, farbe, false);
        g.pose().popPose();
    }

    /** Link in kleiner Schrift. */
    private void kleinerLink(final GuiGraphics g, final int mx, final int my, final Component text, final int x, final int y, final Integer ziel,
                             final int farbe)
    {
        kleinerLink(g, mx, my, text, x, y, ziel, farbe, KLEIN);
    }

    private void kleinerLink(final GuiGraphics g, final int mx, final int my, final Component text, final int x, final int y, final Integer ziel,
                             final int farbe, final float skala)
    {
        if (ziel == null)
        {
            klein(g, text, x, y, farbe, skala);
            return;
        }
        final int b = (int) (font.width(text) * skala);
        final Klickflaeche k = new Klickflaeche(x, y - 1, b, (int) (font.lineHeight * skala) + 1, ziel);
        klickflaechen.add(k);
        final boolean ueber = k.trifft(mx, my);
        klein(g, ueber ? text.copy().withStyle(Style.EMPTY.withUnderlined(true)) : text, x, y, ueber ? ROT : farbe, skala);
    }

    private void link(final GuiGraphics g, final int mx, final int my, final Component text, final int x, final int y, final int ziel)
    {
        final int b = font.width(text);
        final Klickflaeche k = new Klickflaeche(x, y - 1, b, font.lineHeight + 1, ziel);
        klickflaechen.add(k);
        final boolean ueber = k.trifft(mx, my);
        g.drawString(font, ueber ? text.copy().withStyle(Style.EMPTY.withUnderlined(true)) : text, x, y, ueber ? ROT : TINTE, false);
    }
}
