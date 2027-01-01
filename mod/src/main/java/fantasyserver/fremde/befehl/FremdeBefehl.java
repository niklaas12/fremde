package fantasyserver.fremde.befehl;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.fuerst.Fuersten;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.unruhe.UnruheDaten;
import fantasyserver.fremde.welt.Chronik;
import fantasyserver.fremde.welt.ChronikEintrag;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.welt.Jahreszeit;
import fantasyserver.fremde.welt.Kataklysmus;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.welt.Welt;
import fantasyserver.fremde.wesen.Front;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.wesen.Zurueckdraengen;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.spawn.Staerke;
import fantasyserver.fremde.Config;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Locale;

/**
 * Befehle, siehe docs/fremde/01-grundlagen.md, Abschnitt 15. Alle ausser /fremde chronik brauchen Berechtigungsstufe 2.
 * Die Unruhe ist fuer Spieler unsichtbar, deshalb zeigt die Chronik nur Vorruecken und Rueckzug der Wesen.
 */
public final class FremdeBefehl
{
    private static final DynamicCommandExceptionType UNBEKANNT =
            new DynamicCommandExceptionType(id -> Component.literal("Unbekanntes Wesen: " + id));
    private static final SuggestionProvider<CommandSourceStack> WESEN_VORSCHLAEGE =
            (ctx, builder) -> SharedSuggestionProvider.suggestResource(WesenRegister.alle().stream().map(WesenDefinition::id), builder);
    private static final SuggestionProvider<CommandSourceStack> ART_VORSCHLAEGE =
            (ctx, builder) -> SharedSuggestionProvider.suggestResource(fantasyserver.fremde.bestiarium.Art.alle().stream()
                    .map(fantasyserver.fremde.bestiarium.Art::id), builder);
    private static final SuggestionProvider<CommandSourceStack> SELTEN_VORSCHLAEGE =
            (ctx, builder) -> SharedSuggestionProvider.suggestResource(java.util.stream.Stream.concat(fantasyserver.fremde.bestiarium.Art.alle().stream()
                    .filter(a -> a.seltenheit() != fantasyserver.fremde.bestiarium.Art.NORMAL).map(fantasyserver.fremde.bestiarium.Art::id),
                    WesenRegister.alle().stream().flatMap(d -> d.daten().varianten().stream().filter(WesenDefinition.Variante::farbschlag)
                            .map(v -> d.id().withPath(v.id())))), builder);
    private static final SuggestionProvider<CommandSourceStack> LEGENDEN_VORSCHLAEGE =
            (ctx, builder) -> SharedSuggestionProvider.suggestResource(fantasyserver.fremde.selten.SeltenRegister.alle().stream()
                    .filter(fantasyserver.fremde.selten.SeltenDefinition::legendaer).map(fantasyserver.fremde.selten.SeltenDefinition::id), builder);

    private FremdeBefehl()
    {
    }

    public static void register(final CommandDispatcher<CommandSourceStack> dispatcher)
    {
        dispatcher.register(Commands.literal("fremde")
                .then(Commands.literal("status").requires(FremdeBefehl::admin).executes(FremdeBefehl::status))
                .then(Commands.literal("tag").requires(FremdeBefehl::admin)
                        .executes(FremdeBefehl::tag)
                        .then(Commands.literal("set")
                                .then(Commands.argument("tag", IntegerArgumentType.integer(0))
                                        .executes(ctx -> tagSetzen(ctx, IntegerArgumentType.getInteger(ctx, "tag"))))))
                .then(Commands.literal("wesen").requires(FremdeBefehl::admin).executes(FremdeBefehl::wesenListe))
                .then(Commands.literal("unruhe").requires(FremdeBefehl::admin)
                        .executes(FremdeBefehl::unruhe)
                        .then(Commands.literal("set")
                                .then(Commands.argument("wert", DoubleArgumentType.doubleArg(0, 100))
                                        .executes(ctx -> unruheSetzen(ctx, DoubleArgumentType.getDouble(ctx, "wert"))))))
                .then(Commands.literal("zivilisation").requires(FremdeBefehl::admin).executes(FremdeBefehl::zivilisation))
                .then(Commands.literal("flug").requires(FremdeBefehl::admin).executes(FremdeBefehl::flug))
                .then(Commands.literal("spawn").requires(FremdeBefehl::admin)
                        .then(Commands.argument("wesen", ResourceLocationArgument.id()).suggests(WESEN_VORSCHLAEGE)
                                .executes(ctx -> spawn(ctx, false))
                                .then(Commands.literal("elite").executes(ctx -> spawn(ctx, true)))))
                .then(Commands.literal("saison").requires(FremdeBefehl::admin)
                        .executes(FremdeBefehl::saison)
                        .then(Commands.literal("set")
                                .then(Commands.literal("auto").executes(ctx -> saisonSetzen(ctx, null)))
                                .then(Commands.literal("fruehling").executes(ctx -> saisonSetzen(ctx, "fruehling")))
                                .then(Commands.literal("sommer").executes(ctx -> saisonSetzen(ctx, "sommer")))
                                .then(Commands.literal("herbst").executes(ctx -> saisonSetzen(ctx, "herbst")))
                                .then(Commands.literal("winter").executes(ctx -> saisonSetzen(ctx, "winter")))))
                .then(kataklysmusBefehl())
                .then(Commands.literal("chronik").executes(FremdeBefehl::chronik))
                .then(Commands.literal("bestiarium").executes(FremdeBefehl::bestiarium)
                        .then(Commands.literal("freischalten").requires(FremdeBefehl::admin)
                                .then(Commands.argument("spieler", EntityArgument.player())
                                        .then(Commands.literal("alle").executes(ctx -> freischalten(ctx, null)))
                                        .then(Commands.argument("wesen", ResourceLocationArgument.id()).suggests(ART_VORSCHLAEGE)
                                                .executes(ctx -> freischalten(ctx, ResourceLocationArgument.getId(ctx, "wesen"))))))
                        .then(Commands.literal("zuruecksetzen").requires(FremdeBefehl::admin)
                                .then(Commands.argument("spieler", EntityArgument.player()).executes(FremdeBefehl::bestiariumLeeren))))
                .then(Commands.literal("selten").requires(FremdeBefehl::admin)
                        .then(Commands.argument("art", ResourceLocationArgument.id()).suggests(SELTEN_VORSCHLAEGE).executes(FremdeBefehl::seltenSpawnen)))
                .then(Commands.literal("legende").requires(FremdeBefehl::admin)
                        .executes(FremdeBefehl::legenden)
                        .then(Commands.argument("art", ResourceLocationArgument.id()).suggests(LEGENDEN_VORSCHLAEGE)
                                .executes(FremdeBefehl::seltenSpawnen)
                                .then(Commands.literal("unterwegs").executes(FremdeBefehl::legendeUnterwegs))))
                .then(Commands.literal("feenvolk").requires(FremdeBefehl::admin)
                        .then(Commands.literal("gnom").executes(FremdeBefehl::feenvolkGnom))
                        .then(Commands.literal("mahr").executes(FremdeBefehl::feenvolkMahr))
                        .then(Commands.literal("klabautermann").executes(FremdeBefehl::feenvolkKlabautermann))
                        .then(Commands.literal("elfentanz").executes(FremdeBefehl::feenvolkElfentanz)))
                .then(Commands.literal("hort").requires(FremdeBefehl::admin)
                        .executes(ctx -> hort(ctx, fantasyserver.fremde.drache.Drachenelement.FEUER, fantasyserver.fremde.drache.Drachenstufe.ERWACHSEN))
                        .then(Commands.argument("element", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.Arrays.stream(
                                        fantasyserver.fremde.drache.Drachenelement.values()).map(e -> e.getSerializedName()), b))
                                .then(Commands.argument("stufe", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(List.of("erwachsen", "alt", "uralt", "heilig"), b))
                                        .executes(ctx -> hort(ctx,
                                                fantasyserver.fremde.drache.Drachenelement.von(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "element")),
                                                fantasyserver.fremde.drache.Drachenstufe.von(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "stufe")))))))
                .then(Commands.literal("erstgeboren").requires(FremdeBefehl::admin)
                        .then(Commands.argument("element", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.Arrays.stream(
                                        fantasyserver.fremde.drache.Drachenelement.values()).map(e -> e.getSerializedName()), b))
                                .executes(ctx -> erstgeboren(ctx, true))
                                .then(Commands.literal("altar").executes(ctx -> erstgeboren(ctx, false)))))
                .then(Commands.literal("koenig").requires(FremdeBefehl::admin).executes(ctx -> koenig(ctx, false))
                        .then(Commands.literal("ruf").executes(ctx -> koenig(ctx, true))))
                .then(Commands.literal("drache").requires(FremdeBefehl::admin)
                        .then(Commands.literal("vergessen").executes(FremdeBefehl::dracheVergessen))
                        .then(Commands.argument("element", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.Arrays.stream(
                                        fantasyserver.fremde.drache.Drachenelement.values()).map(e -> e.getSerializedName()), b))
                                .then(Commands.argument("stufe", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(List.of("schluepfling", "jung", "erwachsen", "alt", "uralt", "heilig"), b))
                                        .executes(ctx -> drache(ctx, true))
                                        .then(Commands.literal("wild").executes(ctx -> drache(ctx, false))))))
                .then(Commands.literal("verwandter").requires(FremdeBefehl::admin)
                        .then(Commands.argument("art", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(List.of("schwingdrache", "lindwurm", "wyrm"), b))
                                .executes(ctx -> verwandter(ctx, false))
                                .then(Commands.literal("jung").executes(ctx -> verwandter(ctx, true)))))
                .then(Commands.literal("nest").requires(FremdeBefehl::admin).executes(FremdeBefehl::nest))
                .then(Commands.literal("greifenhorst").requires(FremdeBefehl::admin)
                        .then(Commands.literal("windreisser").executes(ctx -> greifenhorst(ctx, "windreisser")))
                        .then(Commands.literal("sturmschwinge").executes(ctx -> greifenhorst(ctx, "sturmschwinge"))))
                .then(Commands.literal("schriftzug").requires(FremdeBefehl::admin)
                        .then(Commands.argument("ring", IntegerArgumentType.integer(0, 4)).executes(ctx -> {
                            final Welt hier = Welt.von(ctx.getSource().getLevel());
                            fantasyserver.fremde.welt.Ringwechsel.zeige(ctx.getSource().getPlayerOrException(), hier == null ? Welt.OBERWELT : hier,
                                    IntegerArgumentType.getInteger(ctx, "ring"));
                            return 1;
                        })))
                .then(Commands.literal("lager").requires(FremdeBefehl::admin).executes(FremdeBefehl::lager))
                .then(Commands.literal("fuersten").requires(FremdeBefehl::admin).executes(FremdeBefehl::fuersten)
                        .then(Commands.literal("bereit").executes(FremdeBefehl::fuerstenBereit)))
                .then(Commands.literal("kills").requires(FremdeBefehl::admin)
                        .then(Commands.argument("wesen", ResourceLocationArgument.id()).suggests(WESEN_VORSCHLAEGE)
                                .then(Commands.literal("add")
                                        .then(Commands.argument("anzahl", IntegerArgumentType.integer(1, 10_000))
                                                .executes(FremdeBefehl::killsHinzufuegen)))))
                .then(Commands.literal("front").requires(FremdeBefehl::admin)
                        .then(Commands.argument("wesen", ResourceLocationArgument.id()).suggests(WESEN_VORSCHLAEGE)
                                .then(Commands.literal("set")
                                        .then(Commands.argument("ring", IntegerArgumentType.integer(0, 4))
                                                .executes(FremdeBefehl::frontSetzen))))));
    }

    private static boolean admin(final CommandSourceStack src)
    {
        return src.hasPermission(2);
    }

    private static int chronik(final CommandContext<CommandSourceStack> ctx)
    {
        final CommandSourceStack src = ctx.getSource();
        final List<ChronikEintrag> liste = FremdeDaten.get(src.getServer()).chronik();
        zeile(src, "Chronik der Fremde (Spieltag " + FremdeDaten.get(src.getServer()).spieltag() + ")", ChatFormatting.GOLD);
        if (liste.isEmpty())
        {
            zeile(src, "  Noch keine Einträge.", ChatFormatting.GRAY);
            return 0;
        }
        for (int i = liste.size() - 1; i >= Math.max(0, liste.size() - 10); i--)
        {
            final ChronikEintrag e = liste.get(i);
            src.sendSystemMessage(Component.literal("  ").append(Chronik.text(e))
                    .withStyle(e.art() == ChronikEintrag.Art.VORGERUECKT ? ChatFormatting.RED : ChatFormatting.GREEN));
        }
        return liste.size();
    }

    private static int killsHinzufuegen(final CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException
    {
        final ResourceLocation id = ResourceLocationArgument.getId(ctx, "wesen");
        final WesenDefinition def = WesenRegister.get(id);
        if (def == null)
        {
            throw UNBEKANNT.create(id);
        }
        final MinecraftServer server = ctx.getSource().getServer();
        final int anzahl = IntegerArgumentType.getInteger(ctx, "anzahl");
        int gezaehlt = 0;
        int rueckzuege = 0;
        for (int i = 0; i < anzahl; i++)
        {
            final Zurueckdraengen.Ergebnis e = Zurueckdraengen.kill(server, def, Front.grundfront(server, def));
            if (e == Zurueckdraengen.Ergebnis.ZAEHLT_NICHT)
            {
                break;
            }
            gezaehlt++;
            if (e == Zurueckdraengen.Ergebnis.ZURUECKGEDRAENGT)
            {
                rueckzuege++;
            }
        }
        final int g = gezaehlt;
        final int r = rueckzuege;
        ctx.getSource().sendSuccess(() -> Component.literal(String.format(Locale.GERMAN,
                "%d von %d Kills gezählt, %d-mal zurückgedrängt. Front Ring %d, Zähler %.1f / %d",
                g, anzahl, r, Front.grundfront(server, def), Zurueckdraengen.wert(server, def), Zurueckdraengen.schwelle(def))), true);
        return g;
    }

    private static int status(final CommandContext<CommandSourceStack> ctx)
    {
        final CommandSourceStack src = ctx.getSource();
        final MinecraftServer server = src.getServer();
        final FremdeDaten daten = FremdeDaten.get(server);
        final ServerLevel level = src.getLevel();
        final BlockPos pos = BlockPos.containing(src.getPosition());

        zeile(src, "Spieltag " + daten.spieltag() + " (" + daten.aktiveTicks() + " aktive Ticks)", ChatFormatting.GOLD);
        final Welt welt = Welt.von(level);
        if (welt == null)
        {
            zeile(src, "Die Fremde gibt es nur in der Oberwelt, im Nether und im End.", ChatFormatting.GRAY);
            return 1;
        }
        final double distanz = Ringe.distanz(level, pos);
        final double ringWert = Ringe.ringWert(level, pos);
        final int ring = Ringe.ring(ringWert);
        zeile(src, String.format(Locale.GERMAN, "%s, Ring %d – %s (Ringwert %.2f, %.0f Blöcke vom %s)",
                welt.anzeige(), ring, welt.ringName(ring), ringWert, distanz, switch (welt)
                {
                    case OBERWELT -> "Weltspawn";
                    case NETHER -> "Punkt unter dem Weltspawn";
                    case END -> "Mittelpunkt der Dracheninsel";
                }), ChatFormatting.YELLOW);

        zeile(src, unruheText(level, pos), ChatFormatting.YELLOW);
        final String saison = Jahreszeit.aktuell(level);
        final Holder<Biome> biom = level.getBiome(pos);
        zeile(src, "Jahreszeit: " + saisonText(saison) + ", Biom: "
                + biom.unwrapKey().map(k -> k.location().toString()).orElse("?"), ChatFormatting.YELLOW);
        if (welt == Welt.OBERWELT && Kataklysmus.aktuell() != null)
        {
            zeile(src, "Kataklysmus: " + Kataklysmus.name(Kataklysmus.aktuell()) + " (Ausbruch)", ChatFormatting.YELLOW);
        }

        final double zivilGrad = Zivilisation.grad(level, pos);
        final double bremse = Zivilisation.frontBremse(zivilGrad);
        zeile(src, String.format(Locale.GERMAN, "Zivilisation %.0f %% → Front +%.2f Ringe, Unruhe-Anstieg %.0f %%",
                zivilGrad * 100, bremse, Unruhe.faktor(ring, zivilGrad) * 100), ChatFormatting.YELLOW);

        int anzahl = 0;
        for (final WesenDefinition def : WesenRegister.alle(welt))
        {
            final int grundfront = Front.grundfront(server, def);
            final Vorkommen.Ergebnis e = Vorkommen.berechne(def, grundfront, Front.einwanderung(server, def), saison, biom, ring, bremse);
            if (e.anteil() <= 0 || def.ausserhalb())
            {
                continue;
            }
            anzahl++;
            zeile(src, String.format(Locale.GERMAN, "  %s: Häufigkeit %.0f %% (Grundfront %d, effektive Front %.2f)%s",
                    def.id().getPath(), e.anteil() * 100, grundfront, e.effektiveFront(),
                    e.grund() == Vorkommen.Grund.NUR_SONDERORTE ? ", nur an Sonderorten: " + String.join(", ", def.daten().orte()) : ""),
                    ChatFormatting.WHITE);
        }
        if (anzahl == 0)
        {
            zeile(src, "  Hier kommen gerade keine Wesen vor.", ChatFormatting.GRAY);
        }
        final Stufe stufe = Unruhe.stufe(level, pos);
        zeile(src, String.format(Locale.GERMAN, "Spawner: %d von %d Wesen im Umkreis, %d von %d im ganzen Gebiet (%s), Chance je Versuch %.0f %%",
                Spawner.anzahlNahe(level, pos), Spawner.obergrenze(welt, ring, Ruhe.bewohnt(zivilGrad)), Spawner.anzahl(level), Spawner.obergrenzeGesamt(welt), welt.anzeige(),
                Spawner.chance(stufe, ring, Ruhe.bewohnt(zivilGrad)) * 100), ChatFormatting.YELLOW);
        final double eliteMax = Config.ELITE_CHANCEN.get().size() == Stufe.values().length && stufe.ordinal() >= Stufe.UNRUHIG.ordinal()
                && !Ruhe.bewohnt(zivilGrad) ? Config.ELITE_CHANCEN.get().get(stufe.ordinal()) * (ring == 0 ? Config.ELITE_FAKTOR_RING0.get() : 1) : 0;
        zeile(src, String.format(Locale.GERMAN, "Ruhe: %s, feindliche Spawns %.0f %%, feindlich %d von %d im Umkreis. Ringbonus bis +%.0f %% Leben und +%.0f %% Schaden, Elite-Chance %.1f %%%s",
                Ruhe.bewohnt(zivilGrad) ? "bewohnt" : "nicht bewohnt", Ruhe.feindAnteil(zivilGrad) * 100,
                Spawner.anzahlFeindlichNahe(level, pos), Spawner.obergrenzeFeindlich(welt, ring, Ruhe.bewohnt(zivilGrad)),
                Staerke.ringBonus(Ringe.ringWert(level, pos), Config.RINGE_LEBEN.get()) * 100, Staerke.ringBonus(Ringe.ringWert(level, pos), Config.RINGE_SCHADEN.get()) * 100, eliteMax * 100,
                Staerke.apotheosisDa() ? "" : " (ohne Apotheosis keine Eliten)"), ChatFormatting.YELLOW);
        zeile(src, "Häufigkeit vor Licht und Tageszeit. Die Unruhe-Stufe wirkt auf Chance und Rudelgröße.", ChatFormatting.DARK_GRAY);
        return 1;
    }

    private static int tag(final CommandContext<CommandSourceStack> ctx)
    {
        zeile(ctx.getSource(), "Spieltag " + FremdeDaten.get(ctx.getSource().getServer()).spieltag(), ChatFormatting.GOLD);
        return 1;
    }

    private static int tagSetzen(final CommandContext<CommandSourceStack> ctx, final int tag)
    {
        FremdeDaten.get(ctx.getSource().getServer()).setzeSpieltag(tag);
        Chronik.pruefeVorruecken(ctx.getSource().getServer());
        ctx.getSource().sendSuccess(() -> Component.literal("Spieltag auf " + tag + " gesetzt"), true);
        return 1;
    }

    private static String unruheText(final ServerLevel level, final BlockPos pos)
    {
        final long region = Unruhe.region(pos);
        final double wert = Unruhe.wert(level, pos);
        final UnruheDaten.Eintrag e = UnruheDaten.get(level).eintrag(region);
        final long jetzt = FremdeDaten.get(level.getServer()).aktiveTicks();
        String zusatz = "";
        if (e != null && e.letzteTat() >= 0)
        {
            final double tage = (jetzt - e.letzteTat()) / (double) FremdeDaten.TICKS_PRO_TAG;
            zusatz = String.format(Locale.GERMAN, ", letzte Tat vor %.1f Spieltagen", tage);
        }
        return String.format(Locale.GERMAN, "Unruhe %.1f – %s (Region %d/%d%s)", wert, Stufe.von(wert).anzeige(),
                UnruheDaten.regionX(region), UnruheDaten.regionZ(region), zusatz);
    }

    private static int unruhe(final CommandContext<CommandSourceStack> ctx)
    {
        final CommandSourceStack src = ctx.getSource();
        if (Welt.von(src.getLevel()) == null)
        {
            zeile(src, "Die Unruhe gibt es nur in der Oberwelt, im Nether und im End.", ChatFormatting.GRAY);
            return 0;
        }
        zeile(src, unruheText(src.getLevel(), BlockPos.containing(src.getPosition())), ChatFormatting.GOLD);
        zeile(src, UnruheDaten.get(src.getLevel()).anzahl() + " Regionen mit Unruhe gespeichert (" + Welt.von(src.getLevel()).anzeige() + ")", ChatFormatting.GRAY);
        return 1;
    }

    private static int unruheSetzen(final CommandContext<CommandSourceStack> ctx, final double wert)
    {
        final CommandSourceStack src = ctx.getSource();
        if (Welt.von(src.getLevel()) == null)
        {
            zeile(src, "Die Unruhe gibt es nur in der Oberwelt, im Nether und im End.", ChatFormatting.RED);
            return 0;
        }
        final MinecraftServer server = src.getServer();
        final long region = Unruhe.region(BlockPos.containing(src.getPosition()));
        UnruheDaten.get(src.getLevel()).setze(region, wert, FremdeDaten.get(server).aktiveTicks());
        src.sendSuccess(() -> Component.literal(String.format(Locale.GERMAN, "Unruhe der Region %d/%d auf %.1f (%s) gesetzt",
                UnruheDaten.regionX(region), UnruheDaten.regionZ(region), wert, Stufe.von(wert).anzeige())), true);
        return 1;
    }

    private static int spawn(final CommandContext<CommandSourceStack> ctx, final boolean elite) throws CommandSyntaxException
    {
        final ResourceLocation id = ResourceLocationArgument.getId(ctx, "wesen");
        final WesenDefinition def = WesenRegister.get(id);
        if (def == null)
        {
            throw UNBEKANNT.create(id);
        }
        final CommandSourceStack src = ctx.getSource();
        final ServerLevel level = src.getLevel();
        final BlockPos pos = BlockPos.containing(src.getPosition());
        final var typ = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(def.entity());
        if (typ.isEmpty())
        {
            zeile(src, "Für " + id + " gibt es noch kein Wesen (" + def.entity() + ").", ChatFormatting.RED);
            return 0;
        }
        if (elite && (def.daten().elite().isEmpty() || !Staerke.apotheosisDa()))
        {
            zeile(src, def.daten().elite().isEmpty() ? id.getPath() + " hat keine Elite im Datapack." : "Eliten brauchen Apotheosis.", ChatFormatting.RED);
            return 0;
        }
        final var spieler = src.getPlayer();
        final int anzahl = elite ? 1 : Spawner.gruppe(def, Unruhe.stufe(level, pos), level.getRandom());
        int n = 0;
        for (int i = 0; i < anzahl * 3 && n < anzahl; i++)
        {
            final BlockPos p = i == 0 ? pos : pos.offset(level.getRandom().nextInt(5) - 2, 0, level.getRandom().nextInt(5) - 2);
            if (Spawner.spawne(level, typ.get(), p, net.minecraft.world.entity.MobSpawnType.COMMAND, mob -> {
                if (elite && spieler != null)
                {
                    Staerke.markieren(mob, def.daten().elite().get(), spieler);
                }
            }) != null)
            {
                n++;
            }
        }
        final int gespawnt = n;
        src.sendSuccess(() -> Component.literal(gespawnt + " × " + id.getPath() + " gespawnt (Gruppengröße nach Datapack und Unruhe, ohne Ortsregeln)"), true);
        return gespawnt;
    }

    private static int zivilisation(final CommandContext<CommandSourceStack> ctx)
    {
        final CommandSourceStack src = ctx.getSource();
        final ServerLevel level = src.getLevel();
        if (Welt.von(level) == null)
        {
            zeile(src, "Zivilisation zählt nur in der Oberwelt, im Nether und im End.", ChatFormatting.GRAY);
            return 0;
        }
        final Zivilisation.Bewertung b = Zivilisation.bewerte(level, BlockPos.containing(src.getPosition()));
        zeile(src, String.format(Locale.GERMAN, "Zivilisation %.0f %% (Blöcke %.0f %%, Kolonie %.0f %%)",
                b.gesamt() * 100, b.grad() * 100, b.kolonie() * 100), ChatFormatting.GOLD);
        zeile(src, String.format(Locale.GERMAN, "Punkte %.1f, Kategorien: %s (Mischung %.0f %%)", b.punkte(),
                b.kategorien().isEmpty() ? "keine" : String.join(", ", b.kategorien()), b.mischung() * 100), ChatFormatting.WHITE);
        zeile(src, String.format(Locale.GERMAN, "Front +%.2f Ringe, Unruhe-Anstieg %.0f %%",
                Zivilisation.frontBremse(b.gesamt()), Unruhe.faktor(level, BlockPos.containing(src.getPosition())) * 100), ChatFormatting.WHITE);
        return 1;
    }

    /**
     * Flugbann am ausfuehrenden Spieler: Flugzeit, freier Ort, Jagdchance und Himmelsjaeger in der Naehe.
     */
    private static int flug(final CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException
    {
        final CommandSourceStack src = ctx.getSource();
        final ServerPlayer spieler = src.getPlayerOrException();
        final ServerLevel level = src.getServer().overworld();
        final fantasyserver.fremde.flug.Flugbann.Zustand z = fantasyserver.fremde.flug.Flugbann.zustand(spieler);
        final BlockPos pos = spieler.blockPosition();
        final int ring = Ringe.ring(Ringe.ringWert(level, pos));
        final boolean frei = fantasyserver.fremde.flug.Flugbann.frei(ring, Zivilisation.grad(level, pos));
        final int schwelle = Config.FLUGBANN_FLUGZEIT.get();
        zeile(src, "Flugbann " + (Config.FLUGBANN_AKTIV.get() ? "aktiv" : "abgeschaltet")
                + (Config.FLUGBANN_GLEITFLUG.get() ? ", Gleitflug zählt" : ", nur Kreativflug"), ChatFormatting.GOLD);
        zeile(src, String.format(Locale.GERMAN, "Fliegt: %s, Ring %d, %s", fantasyserver.fremde.flug.Flugbann.fliegt(spieler) ? "ja" : "nein", ring,
                frei ? "frei (Heimatland oder bewohnt)" : "Jagdgebiet"), ChatFormatting.WHITE);
        zeile(src, String.format(Locale.GERMAN, "Flugzeit %.0f s von %d s, am Boden %.0f s von %d s", z.flugTicks() / 20.0, schwelle,
                z.bodenTicks() / 20.0, Config.FLUGBANN_BODENZEIT.get()), ChatFormatting.WHITE);
        if (!frei && z.flugTicks() >= schwelle * 20)
        {
            zeile(src, String.format(Locale.GERMAN, "Jagdchance je Versuch (alle %d s): bis %.0f %%", fantasyserver.fremde.flug.Flugbann.VERSUCH_TICKS / 20,
                    fantasyserver.fremde.flug.Flugbann.jagdChance(ring, z.flugTicks() / 20.0 - schwelle) * 100), ChatFormatting.WHITE);
        }
        final var bann = spieler.getEffect(fantasyserver.fremde.inhalt.FremdeEffekte.FLUGBANN);
        zeile(src, String.format(Locale.GERMAN, "Himmelsjäger in der Nähe: %d von %d, Bann: %s",
                fantasyserver.fremde.flug.Flugbann.anzahlNahe(level, pos), Config.FLUGBANN_CAP_SPIELER.get(),
                bann == null ? "nein" : (bann.getDuration() / 20) + " s"), ChatFormatting.WHITE);
        return 1;
    }

    private static int saison(final CommandContext<CommandSourceStack> ctx)
    {
        final CommandSourceStack src = ctx.getSource();
        final String quelle = Jahreszeit.erzwungen() != null ? "erzwungen per Befehl"
                : Jahreszeit.eclipticGeladen() ? "von Ecliptic Seasons" : "Ecliptic Seasons fehlt";
        zeile(src, "Jahreszeit: " + saisonText(Jahreszeit.aktuell(src.getLevel())) + " (" + quelle + ")", ChatFormatting.GOLD);
        return 1;
    }

    private static int saisonSetzen(final CommandContext<CommandSourceStack> ctx, final String saison)
    {
        Jahreszeit.erzwinge(saison);
        ctx.getSource().sendSuccess(() -> Component.literal(saison == null
                ? "Jahreszeit folgt wieder Ecliptic Seasons"
                : "Jahreszeit für die Fremde auf " + saisonText(saison) + " erzwungen (bis zum Neustart oder 'auto')"), true);
        return 1;
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> kataklysmusBefehl()
    {
        final com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> set = Commands.literal("set")
                .then(Commands.literal("auto").executes(ctx -> kataklysmusSetzen(ctx, false, null)))
                .then(Commands.literal("keiner").executes(ctx -> kataklysmusSetzen(ctx, true, null)));
        for (final String id : WesenDefinition.KATAKLYSMEN)
        {
            set.then(Commands.literal(id).executes(ctx -> kataklysmusSetzen(ctx, true, id)));
        }
        return Commands.literal("kataklysmus").requires(FremdeBefehl::admin).executes(FremdeBefehl::kataklysmus).then(set);
    }

    private static int kataklysmus(final CommandContext<CommandSourceStack> ctx)
    {
        final String quelle = Kataklysmus.wirdErzwungen() ? "erzwungen per Befehl" : Kataklysmus.verbunden() ? "vom Mod Kataklysmen" : "Mod Kataklysmen nicht vorhanden";
        zeile(ctx.getSource(), "Kataklysmus im Ausbruch: " + Kataklysmus.name(Kataklysmus.aktuell()) + " (" + quelle + ")", ChatFormatting.GOLD);
        return 1;
    }

    private static int kataklysmusSetzen(final CommandContext<CommandSourceStack> ctx, final boolean erzwingen, final String id)
    {
        if (erzwingen)
        {
            Kataklysmus.erzwinge(id);
        }
        else
        {
            Kataklysmus.automatisch();
        }
        ctx.getSource().sendSuccess(() -> Component.literal(!erzwingen
                ? "Kataklysmus nicht mehr erzwungen"
                : "Kataklysmus für die Fremde auf " + Kataklysmus.name(id) + " erzwungen (bis zum Neustart oder 'auto', nur für die Fremde)"), true);
        return 1;
    }

    private static String saisonText(final String saison)
    {
        if (saison == null)
        {
            return "keine";
        }
        return switch (saison)
        {
            case "fruehling" -> "Frühling";
            case "sommer" -> "Sommer";
            case "herbst" -> "Herbst";
            default -> "Winter";
        };
    }

    private static int wesenListe(final CommandContext<CommandSourceStack> ctx)
    {
        final CommandSourceStack src = ctx.getSource();
        final MinecraftServer server = src.getServer();
        final var arten = WesenRegister.alle(Welt.OBERWELT);
        if (arten.isEmpty())
        {
            zeile(src, "Keine Wesen geladen.", ChatFormatting.RED);
            return 0;
        }
        for (final WesenDefinition def : arten)
        {
            final int front = Front.grundfront(server, def);
            final double ein = Front.einwanderung(server, def);
            final String kills = front < def.heimatring()
                    ? String.format(Locale.GERMAN, ", Kills %.1f / %d", Zurueckdraengen.wert(server, def), Zurueckdraengen.schwelle(def))
                    : ", im Heimatring (kein Zurückdrängen)";
            zeile(src, String.format(Locale.GERMAN, "%s: Heimat %d, Grenze %d, Wanderzeit %d → Front Ring %d (eingewandert %.0f %%)%s",
                    def.id().getPath(), def.heimatring(), def.grenze(), def.wanderzeit(), front, ein * 100, kills), ChatFormatting.WHITE);
        }
        return arten.size();
    }

    private static int frontSetzen(final CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException
    {
        final ResourceLocation id = ResourceLocationArgument.getId(ctx, "wesen");
        final WesenDefinition def = WesenRegister.get(id);
        if (def == null)
        {
            throw UNBEKANNT.create(id);
        }
        if (!def.welt().wandert())
        {
            ctx.getSource().sendFailure(Component.literal(id.getPath() + " lebt im " + def.welt().anzeige() + ". Dort wandert nichts, die Front bleibt im Heimatring"));
            return 0;
        }
        final int ring = IntegerArgumentType.getInteger(ctx, "ring");
        Front.setze(ctx.getSource().getServer(), def, ring);
        final int ist = Front.grundfront(ctx.getSource().getServer(), def);
        ctx.getSource().sendSuccess(() -> Component.literal("Front von " + id.getPath() + " steht jetzt in Ring " + ist
                + (ist != ring ? " (begrenzt durch Heimatring/Grenze)" : "") + ", Wanderzeit startet neu"), true);
        return 1;
    }

    // ---------------------------------------------------------------- Bestiarium

    private static int bestiarium(final CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException
    {
        final CommandSourceStack src = ctx.getSource();
        final ServerPlayer spieler = src.getPlayerOrException();
        final BestiariumWissen w = Bestiarium.wissen(spieler);
        zeile(src, "Bestiarium von " + spieler.getGameProfile().getName() + ": " + w.anzahlGefunden() + " Einträge", ChatFormatting.GOLD);
        final java.util.Map<ResourceLocation, int[]> zaehler = new java.util.LinkedHashMap<>();
        for (final fantasyserver.fremde.bestiarium.Art art : fantasyserver.fremde.bestiarium.Art.alle())
        {
            final int[] z = zaehler.computeIfAbsent(fantasyserver.fremde.familie.FamilienRegister.get(art.familie()).id(), k -> new int[2]);
            z[1]++;
            if (w.stufe(art.id()) > BestiariumWissen.UNBEKANNT)
            {
                z[0]++;
            }
        }
        zaehler.forEach((familie, z) -> {
            final fantasyserver.fremde.familie.FamilienDefinition f = fantasyserver.fremde.familie.FamilienRegister.get(familie);
            final boolean voll = Bestiarium.familieVollstaendig(spieler, familie);
            src.sendSuccess(() -> Component.literal("  ").append(Component.translatable(f.nameSchluessel()))
                    .append(": " + z[0] + " von " + z[1] + (voll ? " (vollständig)" : ""))
                    .withStyle(voll ? ChatFormatting.YELLOW : ChatFormatting.GRAY), false);
        });
        return w.anzahlGefunden();
    }

    private static int freischalten(final CommandContext<CommandSourceStack> ctx, final ResourceLocation id) throws CommandSyntaxException
    {
        final ServerPlayer spieler = EntityArgument.getPlayer(ctx, "spieler");
        final List<fantasyserver.fremde.bestiarium.Art> liste = id == null ? fantasyserver.fremde.bestiarium.Art.alle() : List.of(artOderFehler(id));
        for (final fantasyserver.fremde.bestiarium.Art art : liste)
        {
            Bestiarium.alles(spieler, art);
        }
        ctx.getSource().sendSuccess(() -> Component.literal(liste.size() + " Einträge für " + spieler.getGameProfile().getName() + " freigeschaltet"), true);
        return liste.size();
    }

    private static fantasyserver.fremde.bestiarium.Art artOderFehler(final ResourceLocation id) throws CommandSyntaxException
    {
        final fantasyserver.fremde.bestiarium.Art art = fantasyserver.fremde.bestiarium.Art.get(id);
        if (art == null)
        {
            throw UNBEKANNT.create(id);
        }
        return art;
    }

    /**
     * Spawnt eine seltene Art am eigenen Standort, ohne Bedingungen. Wie bei /fremde spawn zaehlt das Wesen nicht fuers
     * Bestiarium. Eine Legende zaehlt nicht als Erscheinen (keine Abklingzeit).
     */
    private static int seltenSpawnen(final CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException
    {
        final ResourceLocation id = ResourceLocationArgument.getId(ctx, "art");
        final boolean farbschlag = WesenRegister.alle().stream().anyMatch(d -> d.id().getNamespace().equals(id.getNamespace())
                && d.daten().varianten().stream().anyMatch(v -> v.farbschlag() && v.id().equals(id.getPath())));
        final boolean normal = !farbschlag && artOderFehler(id).seltenheit() == fantasyserver.fremde.bestiarium.Art.NORMAL;
        final CommandSourceStack src = ctx.getSource();
        final BlockPos pos = BlockPos.containing(src.getPosition());
        ResourceLocation entity = null;
        String variante = "";
        final fantasyserver.fremde.selten.SeltenDefinition selten = fantasyserver.fremde.selten.SeltenRegister.get(id);
        if (selten != null)
        {
            entity = selten.entity();
        }
        else
        {
            for (final WesenDefinition def : WesenRegister.alle())
            {
                if (def.daten().varianten().stream().anyMatch(v -> v.id().equals(id.getPath())))
                {
                    entity = def.entity();
                    variante = id.getPath();
                }
            }
        }
        final var typ = entity == null ? java.util.Optional.<net.minecraft.world.entity.EntityType<?>>empty()
                : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(entity);
        if (normal || typ.isEmpty())
        {
            zeile(src, id + " ist keine seltene Art. Normale Wesen spawnen mit /fremde spawn.", ChatFormatting.RED);
            return 0;
        }
        final String v = variante;
        final var mob = Spawner.spawne(src.getLevel(), typ.get(), pos, net.minecraft.world.entity.MobSpawnType.COMMAND, m -> {
            if (m instanceof fantasyserver.fremde.entity.Variantentraeger t)
            {
                t.setzeVariante(v);
            }
        });
        if (mob == null)
        {
            zeile(src, "Kein Platz für " + id.getPath() + ".", ChatFormatting.RED);
            return 0;
        }
        src.sendSuccess(() -> Component.literal(id.getPath() + " gespawnt (ohne Bedingungen, zählt nicht fürs Bestiarium)"), true);
        return 1;
    }

    private static int legenden(final CommandContext<CommandSourceStack> ctx)
    {
        final CommandSourceStack src = ctx.getSource();
        final FremdeDaten daten = FremdeDaten.get(src.getServer());
        zeile(src, "Legenden (Spieltag " + daten.spieltag() + "):", ChatFormatting.GOLD);
        int n = 0;
        for (final fantasyserver.fremde.selten.SeltenDefinition def : fantasyserver.fremde.selten.SeltenRegister.alle())
        {
            if (!def.legendaer())
            {
                continue;
            }
            n++;
            final FremdeDaten.LegendenStand s = daten.legende(def.id());
            final String stand = s.unterwegs() ? "unterwegs, erscheint beim nächsten passenden Spieler"
                    : daten.spieltag() < s.abklingBis() ? "Abklingzeit bis Spieltag " + s.abklingBis()
                    : "wartet, " + Math.round(def.daten().chanceProTag() * Config.SELTEN_FAKTOR_LEGENDEN.get() * 100) + " % je Spieltag";
            zeile(src, "  " + def.id().getPath() + ": " + stand + ", verwirkt für " + daten.anzahlVerwirkt(def.id()) + " Spieler", ChatFormatting.GRAY);
        }
        if (n == 0)
        {
            zeile(src, "  keine legendären Arten im Datapack", ChatFormatting.GRAY);
        }
        return n;
    }

    private static int legendeUnterwegs(final CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException
    {
        final ResourceLocation id = ResourceLocationArgument.getId(ctx, "art");
        final fantasyserver.fremde.selten.SeltenDefinition def = fantasyserver.fremde.selten.SeltenRegister.get(id);
        if (def == null || !def.legendaer())
        {
            throw UNBEKANNT.create(id);
        }
        final FremdeDaten daten = FremdeDaten.get(ctx.getSource().getServer());
        daten.setzeLegende(id, new FremdeDaten.LegendenStand(true, daten.legende(id).abklingBis()));
        ctx.getSource().sendSuccess(() -> Component.literal(id.getPath() + " ist unterwegs und erscheint beim nächsten Spieler, der die Bedingungen erfüllt"), true);
        return 1;
    }

    /** Ob hier ein Fremdfuerst erscheinen kann, und wenn nicht, warum. */
    private static int fuersten(final CommandContext<CommandSourceStack> ctx)
    {
        final CommandSourceStack src = ctx.getSource();
        if (src.getLevel().dimension() != net.minecraft.world.level.Level.OVERWORLD)
        {
            zeile(src, "Fremdfürsten gibt es nur in der Oberwelt.", ChatFormatting.RED);
            return 0;
        }
        final BlockPos pos = BlockPos.containing(src.getPosition());
        final FremdeDaten daten = FremdeDaten.get(src.getServer());
        final long region = Unruhe.region(pos);
        final Fuersten.Grund grund = Fuersten.pruefe(src.getLevel(), pos);
        zeile(src, "Fremdfürsten in Region " + UnruheDaten.regionX(region) + "/" + UnruheDaten.regionZ(region) + " (Spieltag " + daten.spieltag() + "):",
                ChatFormatting.GOLD);
        zeile(src, switch (grund)
        {
            case JA -> "Hier kann ein Fürst erscheinen.";
            case RING -> "Nein: nur in Ring 4.";
            case UNRUHE -> "Nein: Die Region ist nicht erwacht (Unruhe ab 80).";
            case BEWOHNT -> "Nein: Der Ort ist bewohnt.";
            case ABKLINGZEIT -> "Nein: Die Region ruht bis Spieltag " + daten.fuerstAbklingBis(region) + ".";
            case LEBT -> "Nein: In der Nähe lebt schon ein Fürst.";
        }, grund == Fuersten.Grund.JA ? ChatFormatting.GREEN : ChatFormatting.GRAY);
        final List<WesenDefinition> liste = Fuersten.kandidaten(Jahreszeit.aktuell(src.getLevel()), src.getLevel().getBiome(pos));
        zeile(src, liste.isEmpty() ? "Zu Biom und Jahreszeit passt hier keiner."
                : "Passend zu Biom und Jahreszeit: " + String.join(", ", liste.stream().map(d -> d.id().getPath()).toList()), ChatFormatting.GRAY);
        return grund == Fuersten.Grund.JA ? 1 : 0;
    }

    /** Kaeme der Koenig in Gelb hier und jetzt? Mit {@code ruf} erscheint er sofort, ohne Stueck und Bedingungen. */
    private static int koenig(final CommandContext<CommandSourceStack> ctx, final boolean ruf) throws CommandSyntaxException
    {
        final ServerPlayer sp = ctx.getSource().getPlayerOrException();
        final fantasyserver.fremde.koenig.Vorhang.Grund grund = fantasyserver.fremde.koenig.Vorhang.bereit(sp);
        if (!ruf || grund == fantasyserver.fremde.koenig.Vorhang.Grund.LAEUFT)
        {
            ctx.getSource().sendSuccess(() -> grund == fantasyserver.fremde.koenig.Vorhang.Grund.BEREIT ? Component.literal("Der zweite Akt w\u00fcrde den K\u00f6nig hier rufen")
                    : Component.translatable("stueck.fremde.grund." + grund.name().toLowerCase(java.util.Locale.ROOT)), false);
            return grund == fantasyserver.fremde.koenig.Vorhang.Grund.BEREIT ? 1 : 0;
        }
        return fantasyserver.fremde.koenig.Vorhang.erscheine(sp) == null ? 0 : 1;
    }

    /** Testhilfe: ein Drachenhort mit schlafendem Drachen und Waechtern vor dem Spieler, ohne Ortsregeln. */
    private static int hort(final CommandContext<CommandSourceStack> ctx, final fantasyserver.fremde.drache.Drachenelement element,
                            final fantasyserver.fremde.drache.Drachenstufe stufe) throws CommandSyntaxException
    {
        final ServerPlayer sp = ctx.getSource().getPlayerOrException();
        final net.minecraft.world.phys.Vec3 blick = sp.getLookAngle().multiply(1, 0, 1).normalize().scale(10);
        final BlockPos pos = BlockPos.containing(sp.position().add(blick));
        if (stufe == fantasyserver.fremde.drache.Drachenstufe.JUNG || stufe == fantasyserver.fremde.drache.Drachenstufe.ERSTGEBOREN || !sp.serverLevel().getBlockState(pos).canBeReplaced() || fantasyserver.fremde.drache.Drachenhort.errichte(sp.serverLevel(), pos, Unruhe.region(pos), element, stufe) == null)
        {
            ctx.getSource().sendFailure(Component.literal("Kein Platz: 10 Bl\u00f6cke vor dir muss es eben und vier Bl\u00f6cke hoch frei sein (ein Heiligtum braucht 9 Bl\u00f6cke ringsum, junge Drachen haben keinen Hort)"));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal("Drachenhort an " + pos.toShortString() + " angelegt. Regeln hier: "
                + fantasyserver.fremde.drache.Drachenhort.pruefe(sp.serverLevel(), sp.blockPosition())), true);
        return 1;
    }

    /** Testhilfe: ein gefuellter Drachenaltar vor dem Spieler. Mit {@code rufen} beginnt das Ritual sofort, ohne Pruefung von Ring und Umgebung. */
    private static int erstgeboren(final CommandContext<CommandSourceStack> ctx, final boolean rufen) throws CommandSyntaxException
    {
        final ServerPlayer sp = ctx.getSource().getPlayerOrException();
        final BlockPos pos = BlockPos.containing(sp.position().add(sp.getLookAngle().multiply(1, 0, 1).normalize().scale(rufen ? 10 : 3)));
        final fantasyserver.fremde.drache.Drachenelement element = fantasyserver.fremde.drache.Drachenelement.von(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "element"));
        if (!sp.serverLevel().getBlockState(pos).canBeReplaced() || rufen && fantasyserver.fremde.drache.Drachenhort.platzFuer(sp.serverLevel(), pos,
                fantasyserver.fremde.drache.Drachenhort.typ(element), fantasyserver.fremde.drache.Drachenstufe.ERSTGEBOREN, 5, 14) == null)
        {
            ctx.getSource().sendFailure(Component.literal("Kein Platz: 10 Bl\u00f6cke vor dir muss es im Umkreis von 14 Bl\u00f6cken eben und sieben Bl\u00f6cke hoch frei sein"));
            return 0;
        }
        sp.serverLevel().setBlockAndUpdate(pos, fantasyserver.fremde.drache.Erstgeborene.DRACHENALTAR.get().defaultBlockState());
        if (sp.serverLevel().getBlockEntity(pos) instanceof fantasyserver.fremde.drache.DrachenaltarBlockEntity altar)
        {
            altar.fuelle(element);
            if (rufen)
            {
                altar.beginne();
            }
        }
        ctx.getSource().sendSuccess(() -> Component.literal("Drachenaltar an " + pos.toShortString() + ". Regeln hier: "
                + fantasyserver.fremde.drache.DrachenaltarBlockEntity.pruefe(sp.serverLevel(), pos, element)), true);
        return 1;
    }

    /** Testhilfe: ein eigener Drache in der gewuenschten Stufe, ohne Obergrenze je Spieler. */
    private static int drache(final CommandContext<CommandSourceStack> ctx, final boolean ausEi) throws CommandSyntaxException
    {
        final ServerPlayer sp = ctx.getSource().getPlayerOrException();
        final String stufe = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "stufe");
        final fantasyserver.fremde.entity.Jungdrache d = fantasyserver.fremde.entity.FremdeEntities.JUNGDRACHE.get().create(sp.serverLevel());
        if (d == null)
        {
            return 0;
        }
        d.praege(fantasyserver.fremde.drache.Drachenelement.von(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "element")), ausEi);
        if (!stufe.equals("schluepfling"))
        {
            // Erstgeboren ist kein eigener Drache
            final fantasyserver.fremde.drache.Drachenstufe s = fantasyserver.fremde.drache.Drachenstufe.von(stufe);
            d.setzeStufe(s == fantasyserver.fremde.drache.Drachenstufe.ERSTGEBOREN ? fantasyserver.fremde.drache.Drachenstufe.HEILIG : s, false);
        }
        final net.minecraft.world.phys.Vec3 vor = sp.position().add(sp.getLookAngle().multiply(1, 0, 1).normalize().scale(5));
        d.moveTo(vor.x, vor.y, vor.z, sp.getYRot(), 0);
        sp.serverLevel().addFreshEntity(d);
        d.zaehmversuch(sp, true);
        ctx.getSource().sendSuccess(() -> Component.literal("Eigener Drache: ").append(d.getDisplayName()), true);
        return 1;
    }

    /** Testhilfe: ein zahmer Drachenverwandter vor dem Spieler. */
    private static int verwandter(final CommandContext<CommandSourceStack> ctx, final boolean jung) throws CommandSyntaxException
    {
        final ServerPlayer sp = ctx.getSource().getPlayerOrException();
        final net.minecraft.world.phys.Vec3 vor = sp.position().add(sp.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
        final fantasyserver.fremde.entity.Verwandter v = fantasyserver.fremde.entity.Verwandter.bringe(sp.serverLevel(),
                fantasyserver.fremde.entity.Verwandter.Art.von(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "art")), jung, vor, sp.getYRot(), sp);
        if (v == null)
        {
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal("Zahm: ").append(v.getDisplayName()), true);
        return 1;
    }

    /** Testhilfe: ein wilder Schwingdrache mit Nest in der Naehe des Spielers. */
    /** Testhilfe: ein Greifenhorst 24 Bloecke vor dem Spieler, an der Oberflaeche. */
    private static int greifenhorst(final CommandContext<CommandSourceStack> ctx, final String wer) throws CommandSyntaxException
    {
        final ServerPlayer sp = ctx.getSource().getPlayerOrException();
        final net.minecraft.world.phys.Vec3 vor = sp.position().add(sp.getLookAngle().multiply(1, 0, 1).normalize().scale(24));
        final BlockPos platz = sp.serverLevel().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(vor));
        final int n = fantasyserver.fremde.flug.Horste.baue(sp.serverLevel(), fantasyserver.fremde.wesen.WesenRegister.get(fantasyserver.fremde.Fremde.id(wer)), platz,
                sp.getRandom());
        ctx.getSource().sendSuccess(() -> Component.literal("Greifenhorst an " + platz.toShortString() + ", Vogel: " + n), true);
        return n;
    }

    private static int nest(final CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException
    {
        final ServerPlayer sp = ctx.getSource().getPlayerOrException();
        final fantasyserver.fremde.entity.Schwingdrache d = fantasyserver.fremde.entity.FremdeEntities.SCHWINGDRACHE.get().create(sp.serverLevel());
        if (d == null)
        {
            return 0;
        }
        final net.minecraft.world.phys.Vec3 vor = sp.position().add(sp.getLookAngle().multiply(1, 0, 1).normalize().scale(14));
        d.moveTo(vor.x, vor.y + 8, vor.z, sp.getYRot(), 0);
        final BlockPos ort = d.baueNest(sp.serverLevel());
        if (ort == null)
        {
            ctx.getSource().sendFailure(Component.literal("Kein Platz f\u00fcr ein Nest: unter freiem Himmel auf festem Boden, nicht an einem bewohnten Ort"));
            return 0;
        }
        sp.serverLevel().addFreshEntity(d);
        ctx.getSource().sendSuccess(() -> Component.literal("Nest an " + ort.toShortString()), true);
        return 1;
    }

    /** Testhilfe: Der Spieler darf wieder einen Drachen bekommen. Vorhandene bleiben in der Welt. */
    private static int dracheVergessen(final CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException
    {
        final int n = fantasyserver.fremde.drache.EigeneDrachen.get(ctx.getSource().getServer()).vergiss(ctx.getSource().getPlayerOrException().getUUID());
        ctx.getSource().sendSuccess(() -> Component.literal(n + " Drachen vergessen"), true);
        return n;
    }

    /** Testhilfe: ein Lager der Schupplinge mit Totem, vier Schupplingen und einem Aeltesten, ohne Ortsregeln. */
    private static int lager(final CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException
    {
        final ServerPlayer sp = ctx.getSource().getPlayerOrException();
        final net.minecraft.world.phys.Vec3 blick = sp.getLookAngle().multiply(1, 0, 1).normalize().scale(8);
        final BlockPos totem = fantasyserver.fremde.drache.Lager.rufe(sp.serverLevel(), BlockPos.containing(sp.position().add(blick)));
        if (totem == null)
        {
            ctx.getSource().sendFailure(Component.literal("Kein freier, nat\u00fcrlicher Boden vor dir"));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal("Lager an " + totem.toShortString() + " errichtet"), true);
        return 1;
    }

    /** Testhilfe: ruft einen Gnom an ein Feld in der Naehe, auch bei Tag und ohne Zivilisation. */
    private static int feenvolkGnom(final CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException
    {
        final ServerPlayer sp = ctx.getSource().getPlayerOrException();
        final BlockPos feld = fantasyserver.fremde.kryptid.Feenvolk.feld(sp.serverLevel(), sp.blockPosition(), sp.getRandom());
        if (feld == null)
        {
            ctx.getSource().sendFailure(Component.literal("Kein Feld mit Feldfrucht in 24 Bl\u00f6cken gefunden"));
            return 0;
        }
        fantasyserver.fremde.kryptid.Feenvolk.rufeGnom(sp.serverLevel(), feld);
        ctx.getSource().sendSuccess(() -> Component.literal("Gnom an " + feld.toShortString() + " gerufen"), true);
        return 1;
    }

    /** Testhilfe: Die Mahr kommt sofort, auch ohne Zufall und Ortsregeln. Im Bett benutzen. */
    private static int feenvolkMahr(final CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException
    {
        final ServerPlayer sp = ctx.getSource().getPlayerOrException();
        if (fantasyserver.fremde.kryptid.Feenvolk.drueckt(sp.serverLevel(), sp) == null)
        {
            ctx.getSource().sendFailure(Component.literal("Ein H\u00fchnergott im Inventar h\u00e4lt die Mahr fern"));
            return 0;
        }
        return 1;
    }

    /** Testhilfe: setzt einen Klabautermann in das Boot, in dem der Spieler sitzt. */
    private static int feenvolkElfentanz(final CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException
    {
        final ServerPlayer sp = ctx.getSource().getPlayerOrException();
        final net.minecraft.world.phys.Vec3 blick = sp.getLookAngle().multiply(1, 0, 1).normalize().scale(6);
        final BlockPos platz = sp.serverLevel().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BlockPos.containing(sp.position().add(blick)));
        if (fantasyserver.fremde.kryptid.Feenvolk.rufeElfentanz(sp.serverLevel(), platz) == null)
        {
            ctx.getSource().sendFailure(Component.literal("Kein Elfentanz m\u00f6glich."));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal("Elfentanz erscheint sechs Bl\u00f6cke vor dir."), false);
        return 1;
    }

    private static int feenvolkKlabautermann(final CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException
    {
        final ServerPlayer sp = ctx.getSource().getPlayerOrException();
        if (!(sp.getVehicle() instanceof net.minecraft.world.entity.vehicle.Boat boot)
                || fantasyserver.fremde.kryptid.Feenvolk.anheuern(sp.serverLevel(), boot) == null)
        {
            ctx.getSource().sendFailure(Component.literal("Erst in ein Boot mit freiem Platz setzen (kein Kistenboot)"));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal("Klabautermann ist an Bord"), true);
        return 1;
    }

    private static int fuerstenBereit(final CommandContext<CommandSourceStack> ctx)
    {
        final long region = Unruhe.region(BlockPos.containing(ctx.getSource().getPosition()));
        FremdeDaten.get(ctx.getSource().getServer()).setzeFuerstAbkling(region, 0);
        ctx.getSource().sendSuccess(() -> Component.literal("Abklingzeit der Fremdfürsten in dieser Region gelöscht"), true);
        return 1;
    }

    private static WesenDefinition wesenOderFehler(final ResourceLocation id) throws CommandSyntaxException
    {
        final WesenDefinition def = WesenRegister.get(id);
        if (def == null)
        {
            throw UNBEKANNT.create(id);
        }
        return def;
    }

    private static int bestiariumLeeren(final CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException
    {
        final ServerPlayer spieler = EntityArgument.getPlayer(ctx, "spieler");
        Bestiarium.wissen(spieler).leeren();
        ctx.getSource().sendSuccess(() -> Component.literal("Bestiarium von " + spieler.getGameProfile().getName() + " geleert"), true);
        return 1;
    }

    private static void zeile(final CommandSourceStack src, final String text, final ChatFormatting farbe)
    {
        src.sendSystemMessage(Component.literal(text).withStyle(farbe));
    }
}
