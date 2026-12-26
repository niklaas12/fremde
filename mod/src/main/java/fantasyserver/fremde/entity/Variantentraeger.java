package fantasyserver.fremde.entity;

/**
 * Wesen mit seltenen Varianten (docs/fremde/03-bestiarium.md, Abschnitt 2). Die Variante ist eine synchronisierte
 * Eigenschaft: Der Client waehlt damit die Textur ({@code textures/entity/<variante>.png}), der Server die Loot-Tabelle
 * ({@code fremde:entities/<variante>}). Leerer Text = Grundform.
 */
public interface Variantentraeger extends FremdWesen
{
    String variante();

    void setzeVariante(String variante);

    default boolean selten()
    {
        return !variante().isEmpty();
    }
}
