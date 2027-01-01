package fantasyserver.fremde.fuerst;

import java.util.Locale;

/**
 * Was der Letzte Erbauer bauen kann. Jeder Plan ist eine Karte aus 7 mal 7 Parzellen, oben der Eingang, unten sein Podest. Ein {@code #} leuchtet
 * hell: Dort ist man sicher. Alles andere leuchtet rot.
 */
public enum Bauplan
{
    /** Mauern wachsen. Dann geht ein Schlag ueber den Platz, und wer hinter einer Mauer steht, dem tut er nichts. */
    MAUERN(new String[] {
            ".......",
            ".##....",
            ".....#.",
            "..#....",
            "....##.",
            "#......",
            "...#..."}, new String[] {
            ".......",
            "....##.",
            ".#.....",
            ".....#.",
            "..##...",
            "......#",
            ".#....."}),
    /** Tuerme heben jeden hoch, der auf ihrem Grundriss steht. Unten steigt die Leere. */
    TUERME(new String[] {
            ".......",
            ".#...#.",
            ".......",
            "...#...",
            ".......",
            ".#...#.",
            "......."}, new String[] {
            "#.....#",
            "...#...",
            ".......",
            ".#...#.",
            ".......",
            "...#...",
            "#.....#"}),
    /** Nur der Weg bleibt stehen, alles andere faellt weg. */
    BRUECKE(new String[] {
            "...#...",
            "...#...",
            ".###...",
            ".#.....",
            ".####..",
            "....#..",
            "...##.."}, new String[] {
            ".#.....",
            ".##....",
            "..#....",
            "..###..",
            "....#..",
            ".####..",
            ".#.#..."}),
    /** Ueber dem Platz entsteht eine Decke und stuerzt herab. Hell sind ihre Luecken. */
    DECKE(new String[] {
            "#..#..#",
            ".......",
            ".#...#.",
            ".......",
            "...#...",
            ".#...#.",
            "#.....#"}, new String[] {
            "..#.#..",
            "#.....#",
            "...#...",
            ".#...#.",
            ".......",
            "#..#..#",
            "......."});

    private final String[][] karten;

    Bauplan(final String[]... karten)
    {
        this.karten = karten;
    }

    public int karten()
    {
        return karten.length;
    }

    public boolean hell(final int karte, final int spalte, final int reihe, final boolean gespiegelt)
    {
        return karten[karte][reihe].charAt(gespiegelt ? Bauplatz.PARZELLEN - 1 - spalte : spalte) == '#';
    }

    public String schluessel()
    {
        return name().toLowerCase(Locale.ROOT);
    }
}
