package fantasyserver.fremde.drache;

import net.minecraft.world.entity.player.Player;

/** Was auf einem Drachen oder Drachenverwandten im Sattel gilt: Tasten, Balken und Flugbann (docs/fremde/13-echte-drachen.md, Abschnitte 6 und 17). */
public interface Reitdrache
{
    /** Wer ihn lenkt, oder null. */
    Player reiter();

    /** Die Tasten: Sturz oder die Faehigkeit (Odem, Stich, Boot, Tauchen). @return ob er gehorcht */
    boolean befehl(boolean sturz);

    /** Linke Maustaste: Biss nach vorn ({@link Reiterbiss}). @return ob er gehorcht */
    boolean beissen();

    /** Welche Tasten er kennt: Schluessel eines Textes mit drei Platzhaltern (Angriff, Faehigkeit, Sturz). */
    String tastenhinweis();

    /** 0 bis 1, negativ ohne Balken. */
    float ausdauerAnteil();

    boolean bereit();

    /** Zaehlt der Ritt gerade als Flug? */
    boolean zaehltAlsFlug(boolean gleitflug);

    /** Meiden ihn die Himmelsjaeger? */
    boolean gefuerchtet();
}
