package fantasyserver.fremde.client;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Irrlicht;
import fantasyserver.fremde.entity.Variantentraeger;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderer der Wesen (nur Client). Modelle, Texturen und Animationen aus assets/fremde, erzeugt mit werkzeuge/modelle.py.
 */
@EventBusSubscriber(modid = Fremde.MOD_ID, value = Dist.CLIENT)
public final class FremdeClient
{
    private FremdeClient()
    {
    }

    @SubscribeEvent
    public static void renderer(final EntityRenderersEvent.RegisterRenderers event)
    {
        event.registerEntityRenderer(FremdeEntities.MOOSBOCK.get(), MoosbockRenderer::new);
        event.registerEntityRenderer(FremdeEntities.DORNLING.get(), ctx -> geo(ctx, "dornling", false, 0.4f));
        event.registerEntityRenderer(FremdeEntities.DISTELHASE.get(), ctx -> geo(ctx, "distelhase", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.ASCHKRAEHEN.get(), ctx -> geo(ctx, "aschkraehe", true, 0.25f));
        event.registerEntityRenderer(FremdeEntities.PILZLING.get(), ctx -> geo(ctx, "pilzling", false, 0.5f));
        event.registerEntityRenderer(FremdeEntities.KNOCHENSAMMLER.get(), ctx -> geo(ctx, "knochensammler", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.IRRLICHT.get(), IrrlichtRenderer::new);
        event.registerEntityRenderer(FremdeEntities.STROHWAECHTER.get(), ctx -> geo(ctx, "strohwaechter", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.NEBELKROETE.get(), ctx -> geo(ctx, "nebelkroete", false, 0.6f));
        event.registerEntityRenderer(FremdeEntities.FLUSSKIESLER.get(), ctx -> geo(ctx, "flusskiesler", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.MONDHIRSCH.get(), ctx -> new WesenRenderer<>(ctx, "mondhirsch", true, 0.6f, true));
        event.registerEntityRenderer(FremdeEntities.DUENENFUCHS.get(), ctx -> geo(ctx, "duenenfuchs", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.FROSTMOTTE.get(), ctx -> geo(ctx, "frostmotte", false, 0.2f));
        // Hitbox 2,2-fach (FremdeEntities), Modell ebenso
        event.registerEntityRenderer(FremdeEntities.HAINTRAEGER.get(), ctx -> {
            final WesenRenderer<fantasyserver.fremde.entity.Haintraeger> r = new WesenRenderer<>(ctx, "haintraeger", true, 3.5f);
            r.withScale(2.2f);
            return r;
        });
        event.registerEntityRenderer(FremdeEntities.FROSTWOLF.get(), ctx -> geo(ctx, "frostwolf", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.SPORENHIRSCH.get(), ctx -> new ZustandsRenderer<fantasyserver.fremde.entity.Sporenhirsch>(ctx,
                "sporenhirsch", 0.6f, h -> h.hatGeweih() ? "sporenhirsch" : "sporenhirsch_ohne_geweih"));
        event.registerEntityRenderer(FremdeEntities.REIFGAMS.get(), ctx -> geo(ctx, "reifgams", true, 0.45f));
        event.registerEntityRenderer(FremdeEntities.RINDENHUETER.get(), ctx -> geo(ctx, "rindenhueter", true, 0.8f));
        event.registerEntityRenderer(FremdeEntities.SCHNEEHERMELIN.get(), ctx -> new ZustandsRenderer<fantasyserver.fremde.entity.Schneehermelin>(ctx,
                "schneehermelin", 0.25f, h -> h.winterfell() ? "schneehermelin_winter" : "schneehermelin"));
        event.registerEntityRenderer(FremdeEntities.GLANZELSTER.get(), ctx -> geo(ctx, "glanzelster", true, 0.25f));
        event.registerEntityRenderer(FremdeEntities.NEBELEULE.get(), ctx -> geo(ctx, "nebeleule", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.WABENHUMMEL.get(), ctx -> geo(ctx, "wabenhummel", false, 0.3f));
        event.registerEntityRenderer(FremdeEntities.GLUTFALTER.get(), ctx -> new WesenRenderer<>(ctx, "glutfalter", false, 0.15f, true));
        event.registerEntityRenderer(FremdeEntities.SANDLAEUFER.get(), ctx -> geo(ctx, "sandlaeufer", false, 0.6f));
        event.registerEntityRenderer(FremdeEntities.STEINSCHILD.get(), ctx -> geo(ctx, "steinschild", true, 1.0f));
        event.registerEntityRenderer(FremdeEntities.GRABWUEHLER.get(), ctx -> geo(ctx, "grabwuehler", true, 0.45f));
        event.registerEntityRenderer(FremdeEntities.STAUBLAEUFER.get(), ctx -> geo(ctx, "staublaeufer", true, 0.35f));
        event.registerEntityRenderer(FremdeEntities.ERZSCHNECKE.get(), ctx -> geo(ctx, "erzschnecke", true, 0.45f));
        event.registerEntityRenderer(FremdeEntities.BOVISTLING.get(), ctx -> new ZustandsRenderer<fantasyserver.fremde.entity.Bovistling>(ctx,
                "bovistling", 0.4f, b -> b.geplatzt() ? "bovistling_geplatzt" : "bovistling"));
        event.registerEntityRenderer(FremdeEntities.BOVISTPULVER.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(FremdeEntities.MOORGAENGER.get(), ctx -> geo(ctx, "moorgaenger", true, 0.7f));
        event.registerEntityRenderer(FremdeEntities.UFERSCHLINGER.get(), ctx -> geo(ctx, "uferschlinger", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.LICHTQUALLE.get(), LichtqualleRenderer::new);
        event.registerEntityRenderer(FremdeEntities.WINDREISSER.get(), ctx -> geo(ctx, "windreisser", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.HORNTRAEGER.get(), ctx -> geo(ctx, "horntraeger", true, 0.9f));
        event.registerEntityRenderer(FremdeEntities.ASCHBAER.get(), ctx -> geo(ctx, "aschbaer", true, 0.8f));
        event.registerEntityRenderer(FremdeEntities.BERNSTEINKAEFER.get(), ctx -> geo(ctx, "bernsteinkaefer", false, 0.5f));
        event.registerEntityRenderer(FremdeEntities.GLUTSCHAKAL.get(), ctx -> geo(ctx, "glutschakal", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.GLUTMADE.get(), ctx -> geo(ctx, "glutmade", false, 0.3f));
        event.registerEntityRenderer(FremdeEntities.FLUESTERER.get(), FluestererRenderer::new);
        event.registerEntityRenderer(FremdeEntities.SCHNEEGEIST.get(), ctx -> new GeistRenderer<>(ctx, "schneegeist", 8));
        event.registerEntityRenderer(FremdeEntities.FLIMMERGEIST.get(), ctx -> new GeistRenderer<>(ctx, "flimmergeist", 13));
        event.registerEntityRenderer(FremdeEntities.TIEFENSCHLEICHER.get(), ctx -> new WesenRenderer<>(ctx, "tiefenschleicher", true, 0.5f));
        event.registerEntityRenderer(FremdeEntities.WEIDENMUTTER.get(), ctx -> geo(ctx, "weidenmutter", true, 0.9f));
        event.registerEntityRenderer(FremdeEntities.GEZEITENSCHLINGE.get(), ctx -> geo(ctx, "gezeitenschlinge", true, 0.9f));
        event.registerEntityRenderer(FremdeEntities.GLIMMAAL.get(), ctx -> new WesenRenderer<>(ctx, "glimmaal", true, 0.2f, true));
        event.registerEntityRenderer(FremdeEntities.STURMFALKE.get(), ctx -> geo(ctx, "sturmfalke", true, 0.35f));
        event.registerEntityRenderer(FremdeEntities.WOLKENROCHEN.get(), ctx -> geo(ctx, "wolkenrochen", false, 1.2f));
        // Welle 3d: seltene Arten der Tiefen Fremde
        event.registerEntityRenderer(FremdeEntities.FELSENMURMEL.get(), ctx -> geo(ctx, "felsenmurmel", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.TIEFENNAUTILUS.get(), ctx -> geo(ctx, "tiefennautilus", false, 0.3f));
        event.registerEntityRenderer(FremdeEntities.MOOSMORCHEL.get(), MoosmorchelRenderer::new);
        event.registerEntityRenderer(FremdeEntities.NEUMONDQUALLE.get(), NeumondqualleRenderer::new);
        // Welle 4a: Das Unbekannte, Landwesen
        event.registerEntityRenderer(FremdeEntities.RIESE.get(), ctx -> geo(ctx, "riese", true, 1.0f));
        event.registerEntityRenderer(FremdeEntities.FELSBROCKEN.get(), ctx -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(ctx, 2.2f, false));
        event.registerEntityRenderer(FremdeEntities.RIESENLAEUFER.get(), ctx -> geo(ctx, "riesenlaeufer", true, 0.6f));
        // Hitbox 1,8-fach (FremdeEntities), Modell ebenso: der Acker liegt weiter auf Hoehe der Hitbox
        event.registerEntityRenderer(FremdeEntities.WANDERER.get(), ctx -> {
            final WesenRenderer<fantasyserver.fremde.entity.Wanderer> r = new WesenRenderer<>(ctx, "wanderer", true, 4.0f);
            r.withScale(1.8f);
            return r;
        });
        event.registerEntityRenderer(FremdeEntities.FIRNBAER.get(), ctx -> geo(ctx, "firnbaer", true, 1.0f));
        // Welle 4b: Das Unbekannte, Schemen und Tiefe
        event.registerEntityRenderer(FremdeEntities.WANDLER.get(), WandlerRenderer::new);
        event.registerEntityRenderer(FremdeEntities.SCHATTENLAEUFER.get(), ctx -> geo(ctx, "schattenlaeufer", true, 0f));
        event.registerEntityRenderer(FremdeEntities.EISWEBER.get(), ctx -> geo(ctx, "eisweber", true, 0.8f));
        event.registerEntityRenderer(FremdeEntities.KRISTALLHAEUTER.get(), ctx -> geo(ctx, "kristallhaeuter", true, 1.0f));
        event.registerEntityRenderer(FremdeEntities.STURMSCHWINGE.get(), ctx -> geo(ctx, "sturmschwinge", true, 1.2f));
        // Ueber den Wolken
        event.registerEntityRenderer(FremdeEntities.WOLKENWAL.get(), ctx -> {
            final WesenRenderer<fantasyserver.fremde.entity.Wolkenwal> r = new WesenRenderer<>(ctx, "wolkenwal", false, 2.5f);
            r.withScale(2.0f);
            return r;
        });
        event.registerEntityRenderer(FremdeEntities.SCHAEFCHENWOLKE.get(), SchaefchenwolkeRenderer::new);
        // Welle 4d: verborgene und legendaere Arten des Unbekannten
        event.registerEntityRenderer(FremdeEntities.EISKAUZ.get(), ctx -> geo(ctx, "eiskauz", true, 0.25f));
        event.registerEntityRenderer(FremdeEntities.ECHOSCHNECKE.get(), ctx -> new WesenRenderer<>(ctx, "echoschnecke", true, 0.35f, true));
        event.registerEntityRenderer(FremdeEntities.STERNLING.get(), ctx -> new WesenRenderer<>(ctx, "sternling", false, 0.2f, true));
        event.registerEntityRenderer(FremdeEntities.STERNENROCHEN.get(), ctx -> {
            final WesenRenderer<fantasyserver.fremde.entity.Sternenrochen> r = new WesenRenderer<>(ctx, "sternenrochen", false, 2.4f, true);
            r.withScale(2.0f);
            return r;
        });
        // Welle 4e: Fremdfuersten
        event.registerEntityRenderer(FremdeEntities.DORNENKOENIGIN.get(), ctx -> geo(ctx, "dornenkoenigin", true, 0.8f));
        event.registerEntityRenderer(FremdeEntities.GLUTWURM.get(), ctx -> {
            final WesenRenderer<fantasyserver.fremde.entity.Glutwurm> r = new WesenRenderer<>(ctx, "glutwurm", false, 1.1f);
            r.withScale(1.25f);
            return r;
        });
        event.registerEntityRenderer(FremdeEntities.KRAEHENFUERST.get(), ctx -> geo(ctx, "kraehenfuerst", true, 0.6f));
        event.registerEntityRenderer(FremdeEntities.LEITWOLF.get(), ctx -> geo(ctx, "leitwolf", true, 0.9f));
        event.registerEntityRenderer(FremdeEntities.DORNENRANKE.get(), DornenrankeRenderer::new);
        event.registerEntityRenderer(FremdeEntities.WURZELGRIFF.get(), WurzelgriffRenderer::new);
        event.registerEntityRenderer(FremdeEntities.EISNETZ_GESCHOSS.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(FremdeEntities.EISNETZ.get(), EisnetzRenderer::new);
        event.registerEntityRenderer(FremdeEntities.WOLKENOTTER.get(), ctx -> geo(ctx, "wolkenotter", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.STUECKWERK.get(), AberrationRenderer.StueckwerkRenderer::new);
        event.registerEntityRenderer(FremdeEntities.GLIEDERWURM.get(), AberrationRenderer.GliederwurmRenderer::new);
        event.registerEntityRenderer(FremdeEntities.GLIEDERWURM_GLIED.get(), ctx -> geo(ctx, "gliederwurm_glied", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.BRUTLING.get(), ctx -> geo(ctx, "brutling", true, 0.2f));
        event.registerEntityRenderer(FremdeEntities.JAGDHUND.get(), ctx -> geist(ctx, "jagdhund", 7, 1.0f));
        event.registerEntityRenderer(FremdeEntities.TAUSCHLING.get(), ctx -> geo(ctx, "tauschling", true, 0.5f));
        event.registerEntityRenderer(FremdeEntities.BRUTSACK.get(), ctx -> geo(ctx, "brutsack", true, 0.5f));
        event.registerEntityRenderer(FremdeEntities.LOTVERDERBER.get(), ctx -> geo(ctx, "lotverderber", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.ZEHRLING.get(), ctx -> geo(ctx, "zehrling", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.FAHLER_GAST.get(), ctx -> geo(ctx, "fahler_gast", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.HORIZONTGAENGER.get(), ctx -> geo(ctx, "horizontgaenger", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.TIEFENCHOR.get(), ctx -> geo(ctx, "tiefenchor", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.DUNKELGESTIRN.get(), ctx -> geo(ctx, "dunkelgestirn", false, 0.0f));
        event.registerEntityRenderer(FremdeEntities.TRAUMSCHLAEFER.get(), ctx -> geo(ctx, "traumschlaefer", false, 2.5f));
        // Koenig in Gelb: schwebt ohne Schatten, Fetzen durchscheinend, ein wenig eigenes Licht (Startwert 5)
        event.registerEntityRenderer(FremdeEntities.KOENIG_IN_GELB.get(), KoenigRenderer::new);
        event.registerEntityRenderer(FremdeEntities.WALDSCHRAT.get(), ctx -> geo(ctx, "waldschrat", true, 0.8f));
        event.registerEntityRenderer(FremdeEntities.SCHRATZEL.get(), ctx -> geo(ctx, "schratzel", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.HOLZWEIBEL.get(), ctx -> geo(ctx, "holzweibel", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.KLAGLING.get(), ctx -> geo(ctx, "klagling", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.WOLPERTINGER.get(), ctx -> geo(ctx, "wolpertinger", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.AST.get(), ctx -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(ctx, 1.2f, false));
        event.registerBlockEntityRenderer(fantasyserver.fremde.inhalt.FremdeItems.LICHTNISCHE_BE.get(), LichtnischeRenderer::new);
        event.registerBlockEntityRenderer(fantasyserver.fremde.drache.Erstgeborene.DRACHENALTAR_BE.get(), DrachenaltarRenderer::new);
        event.registerEntityRenderer(FremdeEntities.ROTAUGE.get(), ctx -> augen(ctx, "rotauge", true, 0.5f));
        event.registerEntityRenderer(FremdeEntities.SCHWARZER_HUND.get(), ctx -> augen(ctx, "schwarzer_hund", true, 0.6f));
        event.registerEntityRenderer(FremdeEntities.BROCKENGESPENST.get(), ctx -> geist(ctx, "brockengespenst", 0, 2.0f));
        event.registerEntityRenderer(FremdeEntities.HEMANN.get(), ctx -> geo(ctx, "hemann", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.WILDER_JAEGER.get(), ctx -> geist(ctx, "wilder_jaeger", 7, 1.0f));
        event.registerEntityRenderer(FremdeEntities.TATZELWURM.get(), ctx -> geo(ctx, "tatzelwurm", true, 0.5f));
        event.registerEntityRenderer(FremdeEntities.ZIEGENSAUGER.get(), ctx -> augen(ctx, "ziegensauger", true, 0.45f));
        event.registerEntityRenderer(FremdeEntities.SEEHALS.get(), ctx -> geo(ctx, "seehals", true, 0.0f));
        event.registerEntityRenderer(FremdeEntities.BERGMOENCH.get(), ctx -> augen(ctx, "bergmoench", true, 0.9f));
        event.registerEntityRenderer(FremdeEntities.RUEBEZAHL.get(), RuebezahlRenderer::new);
        event.registerEntityRenderer(FremdeEntities.HOEHLENBAER.get(), ctx -> geo(ctx, "hoehlenbaer", true, 1.0f));
        event.registerEntityRenderer(FremdeEntities.GRUBENWEBERIN.get(), ctx -> geo(ctx, "grubenweberin", true, 0.8f));
        event.registerEntityRenderer(FremdeEntities.HOEHLENAAL.get(), ctx -> geo(ctx, "hoehlenaal", false, 0.3f));
        event.registerEntityRenderer(FremdeEntities.GRUNDHUENE.get(), ctx -> geo(ctx, "grundhuene", true, 1.4f));
        event.registerEntityRenderer(FremdeEntities.RIFFSCHLINGER.get(), ctx -> geo(ctx, "riffschlinger", false, 0.3f));
        event.registerEntityRenderer(FremdeEntities.GRUNDROCHEN.get(), ctx -> geo(ctx, "grundrochen", false, 0.6f));
        event.registerEntityRenderer(FremdeEntities.STRANDLAEUFER.get(), ctx -> geo(ctx, "strandlaeufer", true, 0.25f));
        event.registerEntityRenderer(FremdeEntities.TANGGRAEBER.get(), ctx -> geo(ctx, "tanggraeber", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.GLOCKENWEBERIN.get(), ctx -> geo(ctx, "glockenweberin", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.MENSCHENFISCHLEIN.get(), ctx -> geo(ctx, "menschenfischlein", true, 0.25f));
        event.registerEntityRenderer(FremdeEntities.MOORBAER.get(), ctx -> geo(ctx, "moorbaer", true, 1.1f));
        event.registerEntityRenderer(FremdeEntities.NEBELSPINNE.get(), ctx -> geo(ctx, "nebelspinne", true, 0.6f));
        event.registerEntityRenderer(FremdeEntities.MOORSCHLINGER.get(), ctx -> geo(ctx, "moorschlinger", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.UNKENKOENIG.get(), ctx -> geo(ctx, "unkenkoenig", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.MOORLAEUFER.get(), ctx -> {
            final WesenRenderer<fantasyserver.fremde.entity.Moorlaeufer> r = new WesenRenderer<>(ctx, "moorlaeufer", true, 0.35f);
            r.withScale(0.8f);
            return r;
        });
        event.registerEntityRenderer(FremdeEntities.BILWIS.get(), ctx -> {
            final WesenRenderer<fantasyserver.fremde.entity.Bilwis> r = new WesenRenderer<>(ctx, "bilwis", true, 0.5f);
            r.withScale(0.55f);
            return r;
        });
        event.registerEntityRenderer(FremdeEntities.RASSELBOCK.get(), ctx -> geo(ctx, "rasselbock", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.BUSCHGROSSMUTTER.get(), ctx -> geo(ctx, "buschgrossmutter", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.GUETEL.get(), ctx -> {
            final WesenRenderer<fantasyserver.fremde.entity.Guetel> r = new WesenRenderer<>(ctx, "guetel", true, 0.35f);
            r.withScale(0.3f);
            return r;
        });
        event.registerEntityRenderer(FremdeEntities.FEE.get(), ctx -> new WesenRenderer<>(ctx, "fee", true, 0.15f, true));
        event.registerEntityRenderer(FremdeEntities.GNOM.get(), ctx -> new ZustandsRenderer<fantasyserver.fremde.entity.Gnom>(ctx, "gnom", 0.3f, g -> g.erstarrt() ? "gnom_stein" : "gnom"));
        event.registerEntityRenderer(FremdeEntities.MAHR.get(), ctx -> geo(ctx, "mahr", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.KLABAUTERMANN.get(), ctx -> geo(ctx, "klabautermann", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.ELFENTANZ.get(), ctx -> new WesenRenderer<>(ctx, "elfentanz", false, 0.0f, true));
        event.registerEntityRenderer(FremdeEntities.FLUGDRACHE.get(), ctx -> {
            final WesenRenderer<fantasyserver.fremde.entity.Flugdrache> r = new WesenRenderer<>(ctx, "flugdrache", true, 0.15f);
            r.withScale(0.5f);
            return r;
        });
        event.registerEntityRenderer(FremdeEntities.GLUTSALAMANDER.get(), ctx -> geo(ctx, "glutsalamander", true, 0.5f));
        event.registerEntityRenderer(FremdeEntities.SCHUPPLING.get(), ctx -> geo(ctx, "schuppling", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.SCHUPPENAELTESTER.get(), ctx -> geo(ctx, "schuppenaeltester", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.LINDWURM.get(), ctx -> geo(ctx, "lindwurm", true, 1.0f));
        event.registerEntityRenderer(FremdeEntities.SCHWINGDRACHE.get(), ctx -> geo(ctx, "schwingdrache", true, 1.3f));
        event.registerEntityRenderer(FremdeEntities.FEUERDRACHE.get(), ctx -> drache(ctx, "feuerdrache", 1.5f));
        event.registerEntityRenderer(FremdeEntities.HORTWAECHTER.get(), ctx -> geo(ctx, "hortwaechter", true, 0.5f));
        event.registerEntityRenderer(FremdeEntities.JUNGDRACHE.get(), EigenerDracheRenderer::new);
        event.registerEntityRenderer(FremdeEntities.BASILISK.get(), ctx -> new BasiliskRenderer(ctx));
        event.registerEntityRenderer(FremdeEntities.ERDDRACHE.get(), ctx -> drache(ctx, "erddrache", 1.5f));
        event.registerEntityRenderer(FremdeEntities.WASSERDRACHE.get(), ctx -> drache(ctx, "wasserdrache", 1.5f));
        event.registerEntityRenderer(FremdeEntities.LUFTDRACHE.get(), ctx -> drache(ctx, "luftdrache", 1.4f));
        event.registerEntityRenderer(FremdeEntities.LICHTDRACHE.get(), ctx -> drache(ctx, "lichtdrache", 1.4f));
        event.registerEntityRenderer(FremdeEntities.SCHATTENDRACHE.get(), ctx -> drache(ctx, "schattendrache", 1.4f));
        event.registerEntityRenderer(FremdeEntities.WYRM.get(), ctx -> geo(ctx, "wyrm", true, 0.9f));
        event.registerEntityRenderer(FremdeEntities.VERWANDTER.get(), VerwandterRenderer::new);
        event.registerEntityRenderer(FremdeEntities.RUSSBOCK.get(), ctx -> augen(ctx, "russbock", true, 0.5f));
        event.registerEntityRenderer(FremdeEntities.KETTENHUND.get(), KettenhundRenderer::new);
        event.registerEntityRenderer(FremdeEntities.SCHLACKENKROETE.get(), SchlackenkroeteRenderer::new);
        event.registerEntityRenderer(FremdeEntities.PECHKRAEHE.get(), PechkraeheRenderer::new);
        event.registerEntityRenderer(FremdeEntities.RAUCHFALTER.get(), RauchfalterRenderer::new);
        event.registerEntityRenderer(FremdeEntities.KLAGEWURZ.get(), ctx -> geo(ctx, "klagewurz", false, 0.4f));
        event.registerEntityRenderer(FremdeEntities.BUESSER.get(), BuesserRenderer::new);
        event.registerEntityRenderer(FremdeEntities.GLUTROCHEN.get(), ctx -> new WesenRenderer<>(ctx, "glutrochen", false, 1.2f, true));
        event.registerEntityRenderer(FremdeEntities.SAEULENGAENGER.get(), SaeulengaengerRenderer::new);
        event.registerEntityRenderer(FremdeEntities.VERSUNKENER.get(), VersunkenerRenderer::new);
        event.registerEntityRenderer(FremdeEntities.NAMENLOSER.get(), ctx -> geo(ctx, "namenloser", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.SUENDENBOCK.get(), SuendenbockRenderer::new);
        event.registerEntityRenderer(FremdeEntities.ASCHENHASE.get(), ctx -> geo(ctx, "aschenhase", true, 0.3f));
        event.registerEntityRenderer(FremdeEntities.WARZLING.get(), WarzlingRenderer::new);
        event.registerEntityRenderer(FremdeEntities.SCHWAMMBAER.get(), SchwammbaerRenderer::new);
        event.registerEntityRenderer(FremdeEntities.WIRRHIRSCH.get(), ctx -> augen(ctx, "wirrhirsch", true, 0.6f));
        event.registerEntityRenderer(FremdeEntities.SEELENSCHLINGER.get(), ctx -> augen(ctx, "seelenschlinger", false, 0f));
        event.registerEntityRenderer(FremdeEntities.GLUTREIHER.get(), ctx -> augen(ctx, "glutreiher", true, 0.5f));
        event.registerEntityRenderer(FremdeEntities.GLUTBALG.get(), ctx -> augen(ctx, "glutbalg", false, 0.6f));
        event.registerEntityRenderer(FremdeEntities.FLAMMENRAD.get(), ctx -> augen(ctx, "flammenrad", false, 0.7f));
        event.registerEntityRenderer(FremdeEntities.DREIGESICHT.get(), DreigesichtRenderer::new);
        event.registerEntityRenderer(FremdeEntities.KETTENLATERNE.get(), ctx -> augen(ctx, "kettenlaterne", true, 0.4f));
        event.registerEntityRenderer(FremdeEntities.SCHERBENKERN.get(), ScherbenkernRenderer::new);
        event.registerEntityRenderer(FremdeEntities.GREIFLING.get(), ctx -> augen(ctx, "greifling", true, 0.9f));
        event.registerEntityRenderer(FremdeEntities.BLINKHASE.get(), BlinkhaseRenderer::new);
        event.registerEntityRenderer(FremdeEntities.CHORUSBOCK.get(), ChorusbockRenderer::new);
        event.registerEntityRenderer(FremdeEntities.LEERENQUALLE.get(), LeerenqualleRenderer::new);
        event.registerEntityRenderer(FremdeEntities.STEINSETZER.get(), SteinsetzerRenderer::new);
        event.registerEntityRenderer(FremdeEntities.VERSATZWOLF.get(), VersatzwolfRenderer::new);
        event.registerEntityRenderer(FremdeEntities.LEERENROCHEN.get(), LeerenrochenRenderer::new);
        event.registerEntityRenderer(FremdeEntities.SCHALENWANDERER.get(), SchalenwandererRenderer::new);
        event.registerEntityRenderer(FremdeEntities.HALBGESICHT.get(), HalbgesichtRenderer::new);
        event.registerEntityRenderer(FremdeEntities.VERGESSENER.get(), VergessenerRenderer::new);
        event.registerEntityRenderer(FremdeEntities.ABGRUNDWAL.get(), AbgrundwalRenderer::new);
        event.registerEntityRenderer(FremdeEntities.LETZTER_ERBAUER.get(), LetzterErbauerRenderer::new);
        // neu.py: Renderer
        // Ausruestung
        event.registerEntityRenderer(fantasyserver.fremde.ausruestung.Ausruestung.KRAEHENPFEIL_ENTITY.get(), ctx -> new FederpfeilRenderer(ctx, "kraehenpfeil"));
        event.registerEntityRenderer(fantasyserver.fremde.ausruestung.Ausruestung.WINDPFEIL_ENTITY.get(), ctx -> new FederpfeilRenderer(ctx, "windpfeil"));
        event.registerEntityRenderer(fantasyserver.fremde.ausruestung.Ausruestung.PECHPFEIL_ENTITY.get(), ctx -> new FederpfeilRenderer(ctx, "pechpfeil"));
        event.registerEntityRenderer(fantasyserver.fremde.ausruestung.Ausruestung.WIRRPFEIL_ENTITY.get(), ctx -> new FederpfeilRenderer(ctx, "wirrpfeil"));
    }

    /** Ziehen des Frostbogens: gleiche Stufen wie beim Vanilla-Bogen (models/item/frostbogen.json). */
    @SubscribeEvent
    public static void einrichten(final net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event)
    {
        event.enqueueWork(() -> {
            net.minecraft.client.renderer.item.ItemProperties.register(fantasyserver.fremde.ausruestung.Ausruestung.KRUSTENSCHILD.get(),
                    ResourceLocation.withDefaultNamespace("blocking"), (stack, level, wer, saat) -> wer != null && wer.isUsingItem() && wer.getUseItem() == stack ? 1f : 0f);
            net.minecraft.client.renderer.item.ItemProperties.register(fantasyserver.fremde.ausruestung.Ausruestung.SPIEGELSCHILD.get(),
                    ResourceLocation.withDefaultNamespace("blocking"), (stack, level, wer, saat) -> wer != null && wer.isUsingItem() && wer.getUseItem() == stack ? 1f : 0f);
            fantasyserver.fremde.ausruestung.Satz.ECHTE_DRACHEN.forEach(s -> fantasyserver.fremde.ausruestung.Ausruestung.RUESTUNGEN.get(s).values().forEach(teil ->
                    net.minecraft.client.renderer.item.ItemProperties.register(teil.get(), Fremde.id("ur"),
                            (stack, level, wer, saat) -> fantasyserver.fremde.ausruestung.Ruestung.ur(stack) ? 1f : 0f)));
            final net.minecraft.world.item.Item bogen = fantasyserver.fremde.ausruestung.Ausruestung.FROSTBOGEN.get();
            net.minecraft.client.renderer.item.ItemProperties.register(bogen, ResourceLocation.withDefaultNamespace("pull"), (stack, level, wer, saat) ->
                    wer == null || wer.getUseItem() != stack ? 0f : (stack.getUseDuration(wer) - wer.getUseItemRemainingTicks()) / 20f);
            net.minecraft.client.renderer.item.ItemProperties.register(bogen, ResourceLocation.withDefaultNamespace("pulling"), (stack, level, wer, saat) ->
                    wer != null && wer.isUsingItem() && wer.getUseItem() == stack ? 1f : 0f);
        });
    }

    /** Urschuppe: Die Schuppe hat die Farbe ihres Elements, der Glanz darauf nicht. */
    @SubscribeEvent
    public static void farben(final net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event)
    {
        event.register((stack, lage) -> lage > 0 ? -1 : switch (fantasyserver.fremde.drache.Erstgeborene.Urschuppe.element(stack))
        {
            case FEUER -> 0xFFFF7A30;
            case ERDE -> 0xFF8AD850;
            case WASSER -> 0xFF40B8E8;
            case LUFT -> 0xFFC8E4FF;
            case LICHT -> 0xFFFFDC78;
            case DUNKELHEIT -> 0xFFB060F0;
        }, fantasyserver.fremde.drache.Erstgeborene.URSCHUPPE.get());
    }

    @SubscribeEvent
    public static void teilchen(final net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent event)
    {
        event.registerSpriteSet(fantasyserver.fremde.drache.Odem.FLAMME.get(), OdemPartikel.Macher::new);
        event.registerSpriteSet(fantasyserver.fremde.drache.Odem.WOLKE.get(), OdemPartikel.Macher::new);
        event.registerSpriteSet(fantasyserver.fremde.drache.Odem.GLANZ.get(), OdemPartikel.Macher::new);
    }

    /** Blickfeld zoomt beim Ziehen wie beim Vanilla-Bogen. */
    @SubscribeEvent
    public static void blickfeld(final net.neoforged.neoforge.client.event.ComputeFovModifierEvent event)
    {
        final net.minecraft.world.entity.player.Player p = event.getPlayer();
        if (p.isUsingItem() && p.getUseItem().is(fantasyserver.fremde.ausruestung.Ausruestung.FROSTBOGEN.get()))
        {
            final float zug = Math.min(1f, p.getTicksUsingItem() / 20f);
            event.setNewFovModifier(event.getNewFovModifier() * (1f - zug * zug * 0.15f));
        }
    }

    /** Sternenschwingen und Lederschwingen: eigene Fluegelschicht, weil Vanilla nur die eigenen Elytren zeichnet. */
    @SubscribeEvent
    public static void schichten(final EntityRenderersEvent.AddLayers event)
    {
        for (final net.minecraft.client.resources.PlayerSkin.Model form : event.getSkins())
        {
            if (event.getSkin(form) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer r)
            {
                r.addLayer(new Sternenfluegel<>(r, event.getEntityModels()));
            }
        }
        if (event.getRenderer(net.minecraft.world.entity.EntityType.ARMOR_STAND) instanceof net.minecraft.client.renderer.entity.ArmorStandRenderer r)
        {
            r.addLayer(new Sternenfluegel<>(r, event.getEntityModels()));
        }
    }

    private static final class Sternenfluegel<T extends net.minecraft.world.entity.LivingEntity, M extends net.minecraft.client.model.EntityModel<T>>
            extends net.minecraft.client.renderer.entity.layers.ElytraLayer<T, M>
    {
        private static final ResourceLocation TEXTUR = Fremde.id("textures/entity/sternenschwingen.png");
        private static final ResourceLocation LEDER = Fremde.id("textures/entity/lederschwingen.png");

        Sternenfluegel(final net.minecraft.client.renderer.entity.RenderLayerParent<T, M> eltern, final net.minecraft.client.model.geom.EntityModelSet modelle)
        {
            super(eltern, modelle);
        }

        @Override
        public boolean shouldRender(final net.minecraft.world.item.ItemStack stack, final T wer)
        {
            return stack.is(fantasyserver.fremde.ausruestung.Ausruestung.STERNENSCHWINGEN.get()) || stack.is(fantasyserver.fremde.ausruestung.Ausruestung.LEDERSCHWINGEN.get());
        }

        @Override
        public ResourceLocation getElytraTexture(final net.minecraft.world.item.ItemStack stack, final T wer)
        {
            return stack.is(fantasyserver.fremde.ausruestung.Ausruestung.LEDERSCHWINGEN.get()) ? LEDER : TEXTUR;
        }
    }

    /** Kraehen- und Windpfeil: textures/entity/projectiles/&lt;name&gt;.png. */
    private static final class FederpfeilRenderer extends net.minecraft.client.renderer.entity.ArrowRenderer<fantasyserver.fremde.ausruestung.Federpfeil>
    {
        private final ResourceLocation textur;

        FederpfeilRenderer(final EntityRendererProvider.Context ctx, final String name)
        {
            super(ctx);
            textur = Fremde.id("textures/entity/projectiles/" + name + ".png");
        }

        @Override
        public ResourceLocation getTextureLocation(final fantasyserver.fremde.ausruestung.Federpfeil pfeil)
        {
            return textur;
        }
    }

    /** Der eigene Drache traegt das Modell seines Elements, der Feuerschluepfling ein eigenes. */
    private static final class EigenerDracheRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Jungdrache>
    {
        EigenerDracheRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Jungdrache>(Fremde.id("jungdrache"), true)
            {
                @Override
                public ResourceLocation getModelResource(final fantasyserver.fremde.entity.Jungdrache d)
                {
                    return Fremde.id("geo/entity/" + d.gestalt() + ".geo.json");
                }

                @Override
                public ResourceLocation getTextureResource(final fantasyserver.fremde.entity.Jungdrache d)
                {
                    return Fremde.id("textures/entity/" + d.textur() + ".png");
                }

                @Override
                public ResourceLocation getAnimationResource(final fantasyserver.fremde.entity.Jungdrache d)
                {
                    return Fremde.id("animations/entity/" + d.gestalt() + ".animation.json");
                }
            });
            addRenderLayer(new HeiligSchicht<>(this));
            shadowRadius = 0.9f;
        }
    }

    /** Zahme Drachenverwandte sehen aus wie ihre wilden Artgenossen. */
    private static final class VerwandterRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Verwandter>
    {
        VerwandterRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Verwandter>(Fremde.id("schwingdrache"), true)
            {
                @Override
                public ResourceLocation getModelResource(final fantasyserver.fremde.entity.Verwandter v)
                {
                    return Fremde.id("geo/entity/" + v.gestalt() + ".geo.json");
                }

                @Override
                public ResourceLocation getTextureResource(final fantasyserver.fremde.entity.Verwandter v)
                {
                    return Fremde.id("textures/entity/" + v.gestalt() + ".png");
                }

                @Override
                public ResourceLocation getAnimationResource(final fantasyserver.fremde.entity.Verwandter v)
                {
                    return Fremde.id("animations/entity/" + v.gestalt() + ".animation.json");
                }
            });
            shadowRadius = 0.9f;
        }
    }

    /** Varianten, die im Dunkeln leuchten. */
    private static final java.util.Set<String> LEUCHTEND = java.util.Set.of("glimmpilzling", "nordlichtwolf", "kristallschnecke", "prismenhaeuter");

    /**
     * Textur der Grundform oder, bei einer seltenen Variante, textures/entity/&lt;variante&gt;.png.
     */
    private static ResourceLocation textur(final Object wesen, final ResourceLocation grundform)
    {
        if (wesen instanceof Variantentraeger t && t.selten())
        {
            return Fremde.id("textures/entity/" + t.variante() + ".png");
        }
        if (wesen instanceof fantasyserver.fremde.entity.EchterDrache d && d.erstgeboren())
        {
            return grundform.withPath(p -> p.replace(".png", "_erst.png"));
        }
        if (wesen instanceof fantasyserver.fremde.entity.EchterDrache d && d.heilig())
        {
            return grundform.withPath(p -> p.replace(".png", "_heilig.png"));
        }
        return grundform;
    }

    private static <T extends Mob & GeoEntity> GeoEntityRenderer<T> geo(final EntityRendererProvider.Context ctx, final String name,
                                                                        final boolean kopf, final float schatten)
    {
        return new WesenRenderer<>(ctx, name, kopf, schatten);
    }

    /** Echter Drache: Heilige haben eine eigene Textur mit leuchtenden Hoernern. */
    private static <T extends Mob & GeoEntity> GeoEntityRenderer<T> drache(final EntityRendererProvider.Context ctx, final String name, final float schatten)
    {
        final GeoEntityRenderer<T> r = new WesenRenderer<>(ctx, name, true, schatten);
        r.addRenderLayer(new HeiligSchicht<>(r));
        return r;
    }

    /** Wie {@link #geo}, dazu leuchtende Augen: textures/entity/&lt;name&gt;_augen.png. */
    private static <T extends Mob & GeoEntity> GeoEntityRenderer<T> augen(final EntityRendererProvider.Context ctx, final String name,
                                                                          final boolean kopf, final float schatten)
    {
        final GeoEntityRenderer<T> r = new WesenRenderer<>(ctx, name, kopf, schatten);
        r.addRenderLayer(new AugenSchicht<>(r));
        return r;
    }

    /**
     * Ruebezahl: Wer ihn durchs Fernrohr ansieht, sieht den Riesen, der er ist. Beide Gestalten teilen sich ein Modell (werkzeuge/modelle.py),
     * die Teile der anderen werden ausgeblendet. Nur dem Riesen leuchten die Augen.
     */
    private static final class RuebezahlRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Ruebezahl>
    {
        private static final String[] NUR_RIESE = {"sturmhaar", "felsen", "stamm"};
        private static final String[] NUR_WANDERER = {"hut", "ranzen", "stab"};

        RuebezahlRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<>(Fremde.id("ruebezahl"), true));
            shadowRadius = 0.5f;
            addRenderLayer(new AugenSchicht<>(this)
            {
                @Override
                public void render(final com.mojang.blaze3d.vertex.PoseStack pose, final fantasyserver.fremde.entity.Ruebezahl wesen,
                                   final software.bernie.geckolib.cache.object.BakedGeoModel modell, final RenderType typ, final MultiBufferSource puffer,
                                   final com.mojang.blaze3d.vertex.VertexConsumer vc, final float teil, final int licht, final int overlay)
                {
                    if (riese(wesen))
                    {
                        super.render(pose, wesen, modell, typ, puffer, vc, teil, licht, overlay);
                    }
                }
            });
        }

        private static boolean riese(final fantasyserver.fremde.entity.Ruebezahl wesen)
        {
            final net.minecraft.client.player.LocalPlayer p = net.minecraft.client.Minecraft.getInstance().player;
            return wesen.riese() || p != null && p.isScoping();
        }

        @Override
        public void preRender(final com.mojang.blaze3d.vertex.PoseStack pose, final fantasyserver.fremde.entity.Ruebezahl wesen,
                              final software.bernie.geckolib.cache.object.BakedGeoModel modell, final MultiBufferSource puffer,
                              final com.mojang.blaze3d.vertex.VertexConsumer vc, final boolean erneut, final float teil, final int licht, final int overlay,
                              final int farbe)
        {
            super.preRender(pose, wesen, modell, puffer, vc, erneut, teil, licht, overlay, farbe);
            final boolean riese = riese(wesen);
            for (final String n : NUR_RIESE)
            {
                modell.getBone(n).ifPresent(b -> b.setHidden(!riese));
            }
            for (final String n : NUR_WANDERER)
            {
                modell.getBone(n).ifPresent(b -> b.setHidden(riese));
            }
            if (!erneut && riese)
            {
                final float g = fantasyserver.fremde.entity.Ruebezahl.GROSS;
                pose.scale(g, g, g);
            }
        }
    }

    /** Durchscheinender Geist der Kryptiden. Mit Mindestlicht bekommt er leuchtende Augen, ohne ist er ein blasser Schemen. */
    private static <T extends Mob & GeoEntity> GeoEntityRenderer<T> geist(final EntityRendererProvider.Context ctx, final String name,
                                                                          final int licht, final float groesse)
    {
        final GeistRenderer<T> r = new GeistRenderer<>(ctx, name, licht);
        r.withScale(groesse);
        if (licht > 0)
        {
            r.addRenderLayer(new AugenSchicht<>(r));
        }
        else
        {
            r.deckkraft = 0.55f;
        }
        return r;
    }

    /** Diese Arten gibt es auch erloest ({@link fantasyserver.fremde.fluch.Erloesung}), der Moosbock hat einen eigenen Renderer. */
    private static final java.util.Set<String> RUSSSPUR = java.util.Set.of("nebelkroete", "aschkraehe", "glutfalter", "frostwolf", "distelhase", "pilzling",
            "moorbaer", "riesenlaeufer");

    /** Russspur im Fell eines Erloesten, ueber jeder Variante: textures/entity/&lt;name&gt;_russ.png. */
    private static final class RussSchicht<T extends Mob & GeoEntity> extends software.bernie.geckolib.renderer.layer.GeoRenderLayer<T>
    {
        private final ResourceLocation russ;

        RussSchicht(final GeoEntityRenderer<T> eltern, final String name)
        {
            super(eltern);
            russ = Fremde.id("textures/entity/" + name + "_russ.png");
        }

        @Override
        public void render(final com.mojang.blaze3d.vertex.PoseStack pose, final T wesen, final software.bernie.geckolib.cache.object.BakedGeoModel modell,
                           final RenderType typ, final MultiBufferSource puffer, final com.mojang.blaze3d.vertex.VertexConsumer vc, final float teil,
                           final int licht, final int overlay)
        {
            if (!wesen.isInvisible() && fantasyserver.fremde.fluch.Erloesung.erloest(wesen))
            {
                final RenderType art = RenderType.entityCutoutNoCull(russ);
                getRenderer().reRender(modell, pose, puffer, wesen, art, puffer.getBuffer(art), teil, licht, overlay, -1);
            }
        }
    }

    /** Zeichnet die Augen noch einmal voll leuchtend darueber. Varianten haben ihre eigenen. */
    private static class AugenSchicht<T extends Mob & GeoEntity> extends software.bernie.geckolib.renderer.layer.GeoRenderLayer<T>
    {
        AugenSchicht(final GeoEntityRenderer<T> eltern)
        {
            super(eltern);
        }

        @Override
        public void render(final com.mojang.blaze3d.vertex.PoseStack pose, final T wesen, final software.bernie.geckolib.cache.object.BakedGeoModel modell,
                           final RenderType typ, final MultiBufferSource puffer, final com.mojang.blaze3d.vertex.VertexConsumer vc, final float teil,
                           final int licht, final int overlay)
        {
            if (wesen.isInvisible())
            {
                return;
            }
            final RenderType augen = RenderType.eyes(getTextureResource(wesen).withPath(p -> p.replace(".png", "_augen.png")));
            getRenderer().reRender(modell, pose, puffer, wesen, augen, puffer.getBuffer(augen), teil, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, farbe(wesen, teil));
        }

        /** Dunkler gefaerbt glimmt es schwaecher. */
        protected int farbe(final T wesen, final float teil)
        {
            return -1;
        }
    }

    /** Blinkhase: Nach dem Sprung verblasst an der alten Stelle sein Nachbild. */
    private static final class BlinkhaseRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Blinkhase>
    {
        private float deckkraft = 1f;

        BlinkhaseRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Blinkhase>(Fremde.id("blinkhase"), true));
            shadowRadius = 0.35f;
            addRenderLayer(new AugenSchicht<>(this));
        }

        @Override
        public boolean shouldRender(final fantasyserver.fremde.entity.Blinkhase hase, final net.minecraft.client.renderer.culling.Frustum sicht, final double x, final double y, final double z)
        {
            return super.shouldRender(hase, sicht, x, y, z) || hase.nachbild(0) > 0;
        }

        @Override
        public void render(final fantasyserver.fremde.entity.Blinkhase hase, final float gier, final float teil, final com.mojang.blaze3d.vertex.PoseStack pose, final MultiBufferSource puffer,
                           final int licht)
        {
            super.render(hase, gier, teil, pose, puffer, licht);
            final float da = hase.nachbild(teil);
            final net.minecraft.world.phys.Vec3 weg = hase.nachbildOrt().subtract(hase.getPosition(teil));
            if (da <= 0 || weg.lengthSqr() > 32 * 32)
            {
                return;
            }
            deckkraft = 0.55f * da;
            pose.pushPose();
            pose.translate(weg.x, weg.y, weg.z);
            super.render(hase, gier, teil, pose, puffer, licht);
            pose.popPose();
            deckkraft = 1f;
        }

        @Override
        public software.bernie.geckolib.util.Color getRenderColor(final fantasyserver.fremde.entity.Blinkhase hase, final float teil, final int licht)
        {
            return deckkraft == 1f ? super.getRenderColor(hase, teil, licht) : software.bernie.geckolib.util.Color.ofRGBA(0.85f, 0.6f, 1f, deckkraft);
        }

        @Override
        public RenderType getRenderType(final fantasyserver.fremde.entity.Blinkhase hase, final ResourceLocation textur, final MultiBufferSource puffer, final float teil)
        {
            return deckkraft == 1f ? super.getRenderType(hase, textur, puffer, teil) : RenderType.entityTranslucent(textur);
        }
    }

    /** Leerenqualle: durchscheinend. Ihr Ursprung liegt am Saum der Glocke, damit man auf ihr landen kann, die Faeden haengen darunter. */
    private static final class LeerenqualleRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Leerenqualle>
    {
        private static final float GROESSE = 1.13f;
        private static final float SAUM = 2.2f;

        LeerenqualleRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Leerenqualle>(Fremde.id("leerenqualle")));
            shadowRadius = 0f;
            withScale(GROESSE);
            addRenderLayer(new AugenSchicht<>(this));
        }

        @Override
        public net.minecraft.world.phys.Vec3 getRenderOffset(final fantasyserver.fremde.entity.Leerenqualle qualle, final float teil)
        {
            return new net.minecraft.world.phys.Vec3(0, -SAUM * qualle.getScale(), 0);
        }

        @Override
        public RenderType getRenderType(final fantasyserver.fremde.entity.Leerenqualle qualle, final ResourceLocation textur, final MultiBufferSource puffer, final float teil)
        {
            return RenderType.entityTranslucent(textur);
        }

        @Override
        protected int getBlockLightLevel(final fantasyserver.fremde.entity.Leerenqualle qualle, final BlockPos pos)
        {
            return Math.max(9, super.getBlockLightLevel(qualle, pos));
        }
    }

    /** Versatzwolf: Gezeichnet wird er einen Schritt neben der Stelle, an der er steht, quer zum Blick. Der Schatten bleibt, wo er hingehoert. */
    private static final class VersatzwolfRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Versatzwolf>
    {
        VersatzwolfRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Versatzwolf>(Fremde.id("versatzwolf"), true));
            shadowRadius = 0.65f;
            addRenderLayer(new AugenSchicht<>(this));
        }

        @Override
        public boolean shouldRender(final fantasyserver.fremde.entity.Versatzwolf wolf, final net.minecraft.client.renderer.culling.Frustum sicht, final double x, final double y, final double z)
        {
            return super.shouldRender(wolf, sicht, x, y, z) || sicht.isVisible(wolf.getBoundingBoxForCulling().inflate(1.5));
        }

        @Override
        public net.minecraft.world.phys.Vec3 getRenderOffset(final fantasyserver.fremde.entity.Versatzwolf wolf, final float teil)
        {
            final net.minecraft.client.Camera kamera = entityRenderDispatcher.camera;
            if (kamera == null)
            {
                return net.minecraft.world.phys.Vec3.ZERO;
            }
            final net.minecraft.world.phys.Vec3 hin = wolf.getPosition(teil).subtract(kamera.getPosition()).multiply(1, 0, 1);
            if (hin.lengthSqr() < 1.0E-4)
            {
                return net.minecraft.world.phys.Vec3.ZERO;
            }
            final net.minecraft.world.phys.Vec3 quer = new net.minecraft.world.phys.Vec3(-hin.z, 0, hin.x).normalize();
            return quer.scale(wolf.versatz(teil) * fantasyserver.fremde.entity.Versatzwolf.DANEBEN);
        }
    }

    /** Leerenrochen: auch im Dunkeln ueber der Leere zu erkennen. */
    private static final class LeerenrochenRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Leerenrochen>
    {
        LeerenrochenRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Leerenrochen>(Fremde.id("leerenrochen"), false));
            shadowRadius = 0f;
            addRenderLayer(new AugenSchicht<>(this));
        }

        @Override
        protected int getBlockLightLevel(final fantasyserver.fremde.entity.Leerenrochen wesen, final BlockPos pos)
        {
            return Math.max(6, super.getBlockLightLevel(wesen, pos));
        }

        @Override
        public boolean shouldRender(final fantasyserver.fremde.entity.Leerenrochen wesen, final net.minecraft.client.renderer.culling.Frustum sicht, final double x, final double y, final double z)
        {
            return super.shouldRender(wesen, sicht, x, y, z) || sicht.isVisible(wesen.getBoundingBox().inflate(1.5));
        }
    }

    /** Schalenwanderer: Jede Schale hat eine andere Farbe. */
    private static final class SchalenwandererRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Schalenwanderer>
    {
        SchalenwandererRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Schalenwanderer>(Fremde.id("schalenwanderer"), false));
            shadowRadius = 0.5f;
            addRenderLayer(new AugenSchicht<>(this));
        }

        /** Die Schale traegt ihre Farbe, der Krebs seine eigene. */
        @Override
        public void renderRecursively(final com.mojang.blaze3d.vertex.PoseStack pose, final fantasyserver.fremde.entity.Schalenwanderer wesen, final software.bernie.geckolib.cache.object.GeoBone knochen,
                                      final RenderType art, final MultiBufferSource puffer, final com.mojang.blaze3d.vertex.VertexConsumer vc, final boolean erneut, final float teil,
                                      final int licht, final int overlay, final int ton)
        {
            final int schale = fantasyserver.fremde.entity.Schalenwanderer.FARBEN[wesen.farbe()] | 0xFF000000;
            super.renderRecursively(pose, wesen, knochen, art, puffer, vc, erneut, teil, licht, overlay, knochen.getName().equals("schale") ? net.minecraft.util.FastColor.ARGB32.multiply(ton, schale) : ton);
        }
    }

    /** Halbgesicht. */
    private static final class HalbgesichtRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Halbgesicht>
    {
        HalbgesichtRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Halbgesicht>(Fremde.id("halbgesicht"), true));
            shadowRadius = 0.5f;
            addRenderLayer(new AugenSchicht<>(this));
        }
    }

    /** Vergessener: In seinem Kopf leuchten Sterne, wenn er lauscht. */
    private static final class VergessenerRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Vergessener>
    {
        VergessenerRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Vergessener>(Fremde.id("vergessener"), false));
            shadowRadius = 0.6f;
            addRenderLayer(new AugenSchicht<>(this));
        }

        @Override
        public boolean shouldRender(final fantasyserver.fremde.entity.Vergessener wesen, final net.minecraft.client.renderer.culling.Frustum sicht, final double x, final double y, final double z)
        {
            return super.shouldRender(wesen, sicht, x, y, z) || sicht.isVisible(wesen.getBoundingBox().inflate(2));
        }
    }

    /** Abgrundwal: doppelt so gross wie sein Modell, damit man in seinem Maul sitzen kann. */
    private static final class AbgrundwalRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Abgrundwal>
    {
        AbgrundwalRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Abgrundwal>(Fremde.id("abgrundwal"), false));
            shadowRadius = 0f;
            withScale(2f);
            addRenderLayer(new AugenSchicht<>(this));
        }

        @Override
        protected int getBlockLightLevel(final fantasyserver.fremde.entity.Abgrundwal wesen, final BlockPos pos)
        {
            return Math.max(7, super.getBlockLightLevel(wesen, pos));
        }

        @Override
        public boolean shouldRender(final fantasyserver.fremde.entity.Abgrundwal wesen, final net.minecraft.client.renderer.culling.Frustum sicht, final double x, final double y, final double z)
        {
            return super.shouldRender(wesen, sicht, x, y, z) || sicht.isVisible(wesen.getBoundingBox().inflate(7));
        }
    }

    /** Ein Wesen, bei dem einzelne Knochen nur manchmal zu sehen sind. */
    private abstract static class TeileRenderer<T extends Mob & GeoEntity> extends GeoEntityRenderer<T>
    {
        TeileRenderer(final EntityRendererProvider.Context ctx, final String name, final boolean kopf, final float schatten)
        {
            super(ctx, new DefaultedEntityGeoModel<T>(Fremde.id(name), kopf));
            shadowRadius = schatten;
        }

        protected abstract void teile(T wesen, java.util.function.BiConsumer<String, Boolean> zeige);

        @Override
        public void preRender(final com.mojang.blaze3d.vertex.PoseStack pose, final T wesen, final software.bernie.geckolib.cache.object.BakedGeoModel modell,
                              final MultiBufferSource puffer, final com.mojang.blaze3d.vertex.VertexConsumer vc, final boolean erneut, final float teil, final int licht,
                              final int overlay, final int farbe)
        {
            super.preRender(pose, wesen, modell, puffer, vc, erneut, teil, licht, overlay, farbe);
            teile(wesen, (knochen, da) -> modell.getBone(knochen).ifPresent(b -> b.setHidden(!da)));
        }
    }

    /** Chorusbock: geschoren ohne Blueten. */
    private static final class ChorusbockRenderer extends TeileRenderer<fantasyserver.fremde.entity.Chorusbock>
    {
        ChorusbockRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, "chorusbock", true, 0.6f);
        }

        @Override
        protected void teile(final fantasyserver.fremde.entity.Chorusbock bock, final java.util.function.BiConsumer<String, Boolean> zeige)
        {
            for (int i = 1; i <= 6; i++)
            {
                zeige.accept("bluete" + i, !bock.geschoren());
            }
        }
    }

    /** Steinsetzer: Sein Turm steht nur im Bild, jeder Stein ein wenig schief, solange ihm niemand Ziegel gegeben hat. */
    private static final class SteinsetzerRenderer extends TeileRenderer<fantasyserver.fremde.entity.Steinsetzer>
    {
        SteinsetzerRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, "steinsetzer", true, 0.5f);
            addRenderLayer(new AugenSchicht<>(this));
        }

        @Override
        protected void teile(final fantasyserver.fremde.entity.Steinsetzer wesen, final java.util.function.BiConsumer<String, Boolean> zeige)
        {
            zeige.accept("stein", !wesen.fertigZuSehen());
        }

        @Override
        public boolean shouldRender(final fantasyserver.fremde.entity.Steinsetzer wesen, final net.minecraft.client.renderer.culling.Frustum sicht, final double x, final double y, final double z)
        {
            return super.shouldRender(wesen, sicht, x, y, z) || wesen.hoehe() > 0 && wesen.stapel().map(p -> sicht.isVisible(new net.minecraft.world.phys.AABB(p).expandTowards(0, 1, 0))).orElse(false);
        }

        @Override
        public void render(final fantasyserver.fremde.entity.Steinsetzer wesen, final float gier, final float teil, final com.mojang.blaze3d.vertex.PoseStack pose, final MultiBufferSource puffer,
                           final int licht)
        {
            super.render(wesen, gier, teil, pose, puffer, licht);
            final BlockPos p = wesen.stapel().orElse(null);
            if (p == null || wesen.hoehe() == 0)
            {
                return;
            }
            final net.minecraft.world.phys.Vec3 weg = net.minecraft.world.phys.Vec3.atBottomCenterOf(p).subtract(wesen.getPosition(teil));
            final int hell = net.minecraft.client.renderer.LevelRenderer.getLightColor(wesen.level(), p);
            final java.util.Random zufall = new java.util.Random(p.asLong());
            pose.pushPose();
            pose.translate(weg.x, weg.y, weg.z);
            for (int i = 0; i < wesen.hoehe(); i++)
            {
                // Je hoeher, desto schiefer. Gegebene Ziegel sitzen
                final float schief = i < wesen.ziegel() || wesen.fertigZuSehen() ? 0 : 0.25f + i * 0.15f;
                final float dreh = (zufall.nextFloat() - 0.5f) * 50 * schief;
                pose.translate((zufall.nextFloat() - 0.5f) * 0.14f * schief, 0, (zufall.nextFloat() - 0.5f) * 0.14f * schief);
                pose.pushPose();
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(dreh));
                pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((zufall.nextFloat() - 0.5f) * 7 * schief));
                pose.scale(0.62f, fantasyserver.fremde.entity.Steinsetzer.STEIN, 0.5f);
                pose.translate(-0.5f, 0, -0.5f);
                net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(net.minecraft.world.level.block.Blocks.END_STONE_BRICKS.defaultBlockState(), pose, puffer, hell,
                        net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null);
                pose.popPose();
                pose.translate(0, fantasyserver.fremde.entity.Steinsetzer.STEIN, 0);
            }
            pose.popPose();
        }
    }

    /** Warzling: getarnt nur ein Pilz, ohne Augen und Glieder. */
    private static final class WarzlingRenderer extends TeileRenderer<fantasyserver.fremde.entity.Warzling>
    {
        WarzlingRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, "warzling", false, 0.35f);
        }

        @Override
        protected void teile(final fantasyserver.fremde.entity.Warzling wesen, final java.util.function.BiConsumer<String, Boolean> zeige)
        {
            zeige.accept("augen", !wesen.getarnt());
        }
    }

    /** Dreigesicht: Nur der Kopf, der gerade wach ist, hat die Augen offen. */
    private static final class DreigesichtRenderer extends TeileRenderer<fantasyserver.fremde.entity.Dreigesicht>
    {
        private static final String[] KOPF = {"weint", "lacht", "zuernt"};

        DreigesichtRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, "dreigesicht", false, 0.5f);
            addRenderLayer(new AugenSchicht<>(this));
        }

        @Override
        protected void teile(final fantasyserver.fremde.entity.Dreigesicht wesen, final java.util.function.BiConsumer<String, Boolean> zeige)
        {
            for (int i = 0; i < KOPF.length; i++)
            {
                zeige.accept("offen_" + KOPF[i], wesen.laune().ordinal() == i);
                zeige.accept("zu_" + KOPF[i], wesen.laune().ordinal() != i);
            }
        }
    }

    /** Scherbenkern: Was abgeschlagen ist, fehlt im Ring. */
    private static final class ScherbenkernRenderer extends TeileRenderer<fantasyserver.fremde.entity.Scherbenkern>
    {
        ScherbenkernRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, "scherbenkern", true, 0.8f);
            addRenderLayer(new AugenSchicht<>(this));
        }

        @Override
        protected void teile(final fantasyserver.fremde.entity.Scherbenkern wesen, final java.util.function.BiConsumer<String, Boolean> zeige)
        {
            // Reihum gegenueber, damit der Ring nicht einseitig wird
            final int[] folge = {1, 4, 2, 5, 3, 6};
            for (int i = 0; i < folge.length; i++)
            {
                zeige.accept("platte" + folge[i], i < wesen.platten());
            }
        }
    }

    /** Schwammbaer: Geerntet fehlen die Pilze auf dem Ruecken. */
    private static final class SchwammbaerRenderer extends TeileRenderer<fantasyserver.fremde.entity.Schwammbaer>
    {
        SchwammbaerRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, "schwammbaer", true, 1.1f);
        }

        @Override
        protected void teile(final fantasyserver.fremde.entity.Schwammbaer wesen, final java.util.function.BiConsumer<String, Boolean> zeige)
        {
            zeige.accept("pilze", !wesen.geerntet());
        }
    }

    /** Schlackenkroete: Die Risse glimmen im Takt des Atems, abgeschlagene Kruste fehlt, die Augen sind zu, bis jemand kommt. */
    private static final class SchlackenkroeteRenderer extends TeileRenderer<fantasyserver.fremde.entity.Schlackenkroete>
    {
        SchlackenkroeteRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, "schlackenkroete", false, 0.6f);
            addRenderLayer(new AugenSchicht<>(this)
            {
                @Override
                protected int farbe(final fantasyserver.fremde.entity.Schlackenkroete wesen, final float teil)
                {
                    final int hell = (int) (165 + 90 * net.minecraft.util.Mth.sin((wesen.tickCount + teil + wesen.getId() * 13) * 0.09f));
                    return net.minecraft.util.FastColor.ARGB32.color(255, hell, hell, hell);
                }
            });
        }

        @Override
        protected void teile(final fantasyserver.fremde.entity.Schlackenkroete wesen, final java.util.function.BiConsumer<String, Boolean> zeige)
        {
            zeige.accept("augen", wesen.offen());
            for (int i = 1; i <= fantasyserver.fremde.entity.Schlackenkroete.SCHICHTEN; i++)
            {
                zeige.accept("kruste" + i, wesen.kruste() >= i);
            }
        }
    }

    /** Saeulengaenger: Als Saeule glimmt nur selten die Fuge auf, die Augen sind dann zu. */
    private static final class SaeulengaengerRenderer extends TeileRenderer<fantasyserver.fremde.entity.Saeulengaenger>
    {
        SaeulengaengerRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, "saeulengaenger", true, 0.9f);
            addRenderLayer(new AugenSchicht<>(this)
            {
                @Override
                protected int farbe(final fantasyserver.fremde.entity.Saeulengaenger wesen, final float teil)
                {
                    final float welle = net.minecraft.util.Mth.sin((wesen.tickCount + teil + wesen.getId() * 13) * 0.05f);
                    final int hell = (int) (wesen.steht() ? 40 + 150 * Math.max(0, welle - 0.6f) : 215 + 40 * welle);
                    return net.minecraft.util.FastColor.ARGB32.color(255, hell, hell, hell);
                }
            });
        }

        @Override
        protected void teile(final fantasyserver.fremde.entity.Saeulengaenger wesen, final java.util.function.BiConsumer<String, Boolean> zeige)
        {
            zeige.accept("augen", !wesen.steht());
        }
    }

    /** Suendenbock: Nur die Lasten sind zu sehen, die er noch traegt, und die Fesseln nur im Schlaf. */
    private static final class SuendenbockRenderer extends TeileRenderer<fantasyserver.fremde.entity.Suendenbock>
    {
        SuendenbockRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, "suendenbock", true, 1.6f);
            addRenderLayer(new AugenSchicht<>(this)
            {
                @Override
                protected int farbe(final fantasyserver.fremde.entity.Suendenbock wesen, final float teil)
                {
                    final float welle = net.minecraft.util.Mth.sin((wesen.tickCount + teil) * (wesen.schlaeft() ? 0.05f : 0.16f));
                    final int hell = (int) (wesen.schlaeft() ? 95 + 40 * welle : 215 + 40 * welle);
                    return net.minecraft.util.FastColor.ARGB32.color(255, hell, hell, hell);
                }
            });
        }

        @Override
        protected void teile(final fantasyserver.fremde.entity.Suendenbock wesen, final java.util.function.BiConsumer<String, Boolean> zeige)
        {
            zeige.accept("fesseln", wesen.schlaeft());
            for (final fantasyserver.fremde.fuerst.Last l : fantasyserver.fremde.fuerst.Last.values())
            {
                zeige.accept("last_" + l.schluessel(), wesen.traegt(l));
            }
        }
    }

    /** Letzter Erbauer: Mit jeder Phase faellt ein Stueck Mensch von ihm ab, erst rechts, dann links. */
    private static final class LetzterErbauerRenderer extends TeileRenderer<fantasyserver.fremde.entity.LetzterErbauer>
    {
        LetzterErbauerRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, "letzter_erbauer", true, 0.9f);
            addRenderLayer(new AugenSchicht<>(this));
        }

        @Override
        protected void teile(final fantasyserver.fremde.entity.LetzterErbauer wesen, final java.util.function.BiConsumer<String, Boolean> zeige)
        {
            final boolean rechts = wesen.gestalt() < 2;
            final boolean links = wesen.gestalt() < 3;
            for (final String teil : new String[] {"mensch_bein_", "mensch_mantel_", "mensch_gesicht_", "mensch_aermel_", "mensch_hand_"})
            {
                zeige.accept(teil + "r", rechts);
                zeige.accept(teil + "l", links);
            }
            zeige.accept("finger_r", !rechts);
            zeige.accept("finger_l", !links);
        }
    }

    /** Versunkener: Eingesunken glimmt nur noch der Schaedel, und das schwach. */
    private static final class VersunkenerRenderer extends TeileRenderer<fantasyserver.fremde.entity.Versunkener>
    {
        VersunkenerRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, "versunkener", true, 1.4f);
            addRenderLayer(new AugenSchicht<>(this)
            {
                @Override
                protected int farbe(final fantasyserver.fremde.entity.Versunkener wesen, final float teil)
                {
                    final float welle = net.minecraft.util.Mth.sin((wesen.tickCount + teil + wesen.getId() * 13) * 0.07f);
                    final int hell = (int) (wesen.lauert() ? 70 + 40 * welle : wesen.fest() ? 255 : 200 + 40 * welle);
                    return net.minecraft.util.FastColor.ARGB32.color(255, hell, hell, hell);
                }
            });
        }

        @Override
        protected void teile(final fantasyserver.fremde.entity.Versunkener wesen, final java.util.function.BiConsumer<String, Boolean> zeige)
        {
        }
    }

    private static final class PechkraeheRenderer extends TeileRenderer<fantasyserver.fremde.entity.Pechkraehe>
    {
        PechkraeheRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, "pechkraehe", true, 0.25f);
        }

        @Override
        protected void teile(final fantasyserver.fremde.entity.Pechkraehe wesen, final java.util.function.BiConsumer<String, Boolean> zeige)
        {
            zeige.accept("gold", wesen.traegt());
        }
    }

    private static final class BuesserRenderer extends TeileRenderer<fantasyserver.fremde.entity.Buesser>
    {
        BuesserRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, "buesser", true, 0.4f);
        }

        @Override
        protected void teile(final fantasyserver.fremde.entity.Buesser wesen, final java.util.function.BiConsumer<String, Boolean> zeige)
        {
            zeige.accept("stein", wesen.stein());
        }
    }

    /** Rauchfalter: Fluegel wie duenner Rauch. */
    private static final class RauchfalterRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Rauchfalter>
    {
        RauchfalterRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Rauchfalter>(Fremde.id("rauchfalter")));
            shadowRadius = 0.15f;
        }

        @Override
        public RenderType getRenderType(final fantasyserver.fremde.entity.Rauchfalter wesen, final ResourceLocation textur, final MultiBufferSource puffer, final float teil)
        {
            return RenderType.entityTranslucent(textur);
        }
    }

    /** Wurzeln der Klagewurz. */
    private static final class WurzelgriffRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Wurzelgriff>
    {
        WurzelgriffRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Wurzelgriff>(Fremde.id("wurzelgriff")));
            shadowRadius = 0f;
        }
    }

    /** Kettenhund: Augen und Ketten glimmen. Haengt die Kette an jemandem, spannt sie sich von seinem Hals dorthin (Textur der Vanilla-Kette). */
    private static final class KettenhundRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Kettenhund>
    {
        private static final RenderType KETTE = RenderType.entityCutoutNoCull(ResourceLocation.withDefaultNamespace("textures/block/chain.png"));

        KettenhundRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Kettenhund>(Fremde.id("kettenhund"), true));
            shadowRadius = 0.6f;
            addRenderLayer(new AugenSchicht<>(this));
        }

        @Override
        public boolean shouldRender(final fantasyserver.fremde.entity.Kettenhund hund, final net.minecraft.client.renderer.culling.Frustum sicht, final double x, final double y,
                                    final double z)
        {
            return super.shouldRender(hund, sicht, x, y, z) || hund.gekettet() != null;
        }

        @Override
        public void render(final fantasyserver.fremde.entity.Kettenhund hund, final float drehung, final float teil, final com.mojang.blaze3d.vertex.PoseStack pose,
                           final MultiBufferSource puffer, final int licht)
        {
            super.render(hund, drehung, teil, pose, puffer, licht);
            final net.minecraft.world.entity.Entity ziel = hund.gekettet();
            if (ziel == null)
            {
                return;
            }
            final net.minecraft.world.phys.Vec3 hals = new net.minecraft.world.phys.Vec3(0, hund.getBbHeight() * 0.75, 0);
            final org.joml.Vector3f a = hals.toVector3f();
            final org.joml.Vector3f b = ziel.getPosition(teil).add(0, ziel.getBbHeight() * 0.55, 0).subtract(hund.getPosition(teil)).toVector3f();
            final org.joml.Vector3f lang = new org.joml.Vector3f(b).sub(a);
            final float weit = lang.length();
            if (weit < 0.1f)
            {
                return;
            }
            final org.joml.Vector3f seite = new org.joml.Vector3f(lang).cross(0, 1, 0);
            if (seite.lengthSquared() < 1.0E-4f)
            {
                seite.set(1, 0, 0);
            }
            seite.normalize(1.5f / 16);
            final org.joml.Vector3f hoch = new org.joml.Vector3f(seite).cross(lang).normalize(1.5f / 16);
            final com.mojang.blaze3d.vertex.VertexConsumer vc = puffer.getBuffer(KETTE);
            // Zwei gekreuzte Baender wie beim Block, je Block Laenge ein Bild
            for (float t = 0; t < weit; t++)
            {
                final float ende = Math.min(1, weit - t);
                final org.joml.Vector3f von = new org.joml.Vector3f(lang).mul(t / weit).add(a);
                final org.joml.Vector3f bis = new org.joml.Vector3f(lang).mul((t + ende) / weit).add(a);
                band(vc, pose.last(), von, bis, seite, 0, ende, licht);
                band(vc, pose.last(), von, bis, hoch, 3f / 16, ende, licht);
            }
        }

        private static void band(final com.mojang.blaze3d.vertex.VertexConsumer vc, final com.mojang.blaze3d.vertex.PoseStack.Pose pose, final org.joml.Vector3f von,
                                 final org.joml.Vector3f bis, final org.joml.Vector3f breit, final float u, final float ende, final int licht)
        {
            ecke(vc, pose, von.x - breit.x, von.y - breit.y, von.z - breit.z, u, 0, licht);
            ecke(vc, pose, bis.x - breit.x, bis.y - breit.y, bis.z - breit.z, u, ende, licht);
            ecke(vc, pose, bis.x + breit.x, bis.y + breit.y, bis.z + breit.z, u + 3f / 16, ende, licht);
            ecke(vc, pose, von.x + breit.x, von.y + breit.y, von.z + breit.z, u + 3f / 16, 0, licht);
        }

        private static void ecke(final com.mojang.blaze3d.vertex.VertexConsumer vc, final com.mojang.blaze3d.vertex.PoseStack.Pose pose, final float x, final float y,
                                 final float z, final float u, final float v, final int licht)
        {
            vc.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(licht)
                    .setNormal(pose, 0, 1, 0);
        }
    }

    /** Hoerner und Augen eines Heiligen und die Adern eines Erstgeborenen leuchten: textures/entity/&lt;drache&gt;_heilig_augen.png und _erst_augen.png. */
    private static final class HeiligSchicht<T extends Mob & GeoEntity> extends AugenSchicht<T>
    {
        HeiligSchicht(final GeoEntityRenderer<T> eltern)
        {
            super(eltern);
        }

        @Override
        public void render(final com.mojang.blaze3d.vertex.PoseStack pose, final T wesen, final software.bernie.geckolib.cache.object.BakedGeoModel modell,
                           final RenderType typ, final MultiBufferSource puffer, final com.mojang.blaze3d.vertex.VertexConsumer vc, final float teil,
                           final int licht, final int overlay)
        {
            final String pfad = getTextureResource(wesen).getPath();
            if (pfad.endsWith("_heilig.png") || pfad.endsWith("_erst.png"))
            {
                super.render(pose, wesen, modell, typ, puffer, vc, teil, licht, overlay);
            }
        }
    }

    private static final class WesenRenderer<T extends Mob & GeoEntity> extends GeoEntityRenderer<T>
    {
        private final boolean leuchtet;

        WesenRenderer(final EntityRendererProvider.Context ctx, final String name, final boolean kopf, final float schatten)
        {
            this(ctx, name, kopf, schatten, false);
        }

        WesenRenderer(final EntityRendererProvider.Context ctx, final String name, final boolean kopf, final float schatten, final boolean leuchtet)
        {
            super(ctx, new DefaultedEntityGeoModel<T>(Fremde.id(name), kopf)
            {
                @Override
                public ResourceLocation getTextureResource(final T wesen)
                {
                    return textur(wesen, super.getTextureResource(wesen));
                }
            });
            shadowRadius = schatten;
            this.leuchtet = leuchtet;
            if (RUSSSPUR.contains(name))
            {
                addRenderLayer(new RussSchicht<>(this, name));
            }
        }

        @Override
        public void preRender(final com.mojang.blaze3d.vertex.PoseStack pose, final T wesen, final software.bernie.geckolib.cache.object.BakedGeoModel modell,
                              final MultiBufferSource puffer, final com.mojang.blaze3d.vertex.VertexConsumer vc, final boolean erneut, final float teil,
                              final int licht, final int overlay, final int farbe)
        {
            super.preRender(pose, wesen, modell, puffer, vc, erneut, teil, licht, overlay, farbe);
            if (!erneut && wesen.isBaby())
            {
                pose.scale(0.55f, 0.55f, 0.55f);
            }
        }

        @Override
        protected int getBlockLightLevel(final T wesen, final BlockPos pos)
        {
            if (leuchtet || wesen instanceof Variantentraeger t && LEUCHTEND.contains(t.variante()))
            {
                return 15;
            }
            return super.getBlockLightLevel(wesen, pos);
        }
    }

    /**
     * Textur nach Zustand des Wesens (Fell je Jahreszeit, abgeworfenes Geweih): textures/entity/&lt;name&gt;.png.
     */
    private static final class ZustandsRenderer<T extends Mob & GeoEntity> extends GeoEntityRenderer<T>
    {
        ZustandsRenderer(final EntityRendererProvider.Context ctx, final String modell, final float schatten,
                         final java.util.function.Function<T, String> textur)
        {
            super(ctx, new DefaultedEntityGeoModel<T>(Fremde.id(modell), true)
            {
                @Override
                public ResourceLocation getTextureResource(final T wesen)
                {
                    return Fremde.id("textures/entity/" + textur.apply(wesen) + ".png");
                }
            });
            shadowRadius = schatten;
            if (modell.equals("sporenhirsch"))
            {
                addRenderLayer(new RussSchicht<>(this, modell));
            }
        }

        @Override
        public void preRender(final com.mojang.blaze3d.vertex.PoseStack pose, final T wesen, final software.bernie.geckolib.cache.object.BakedGeoModel modell,
                              final MultiBufferSource puffer, final com.mojang.blaze3d.vertex.VertexConsumer vc, final boolean erneut, final float teil,
                              final int licht, final int overlay, final int farbe)
        {
            super.preRender(pose, wesen, modell, puffer, vc, erneut, teil, licht, overlay, farbe);
            if (!erneut && wesen.isBaby())
            {
                pose.scale(0.55f, 0.55f, 0.55f);
            }
        }
    }

    /**
     * Geschoren: eigene Textur, in der die Moos-Wuerfel durchsichtig sind.
     */
    private static final class MoosbockRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Moosbock>
    {
        private static final ResourceLocation NORMAL = Fremde.id("textures/entity/moosbock.png");
        private static final ResourceLocation GESCHOREN = Fremde.id("textures/entity/moosbock_geschoren.png");
        private static final ResourceLocation SILBER = Fremde.id("textures/entity/silberbock.png");
        private static final ResourceLocation SILBER_GESCHOREN = Fremde.id("textures/entity/silberbock_geschoren.png");

        MoosbockRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Moosbock>(Fremde.id("moosbock"), true)
            {
                @Override
                public ResourceLocation getTextureResource(final fantasyserver.fremde.entity.Moosbock wesen)
                {
                    if (wesen.selten())
                    {
                        return wesen.geschoren() ? SILBER_GESCHOREN : SILBER;
                    }
                    return wesen.geschoren() ? GESCHOREN : NORMAL;
                }
            });
            shadowRadius = 0.5f;
            addRenderLayer(new RussSchicht<>(this, "moosbock"));
        }
    }

    /**
     * Schaefchenwolke: geschoren ohne den Knochen "flaum".
     */
    private static final class SchaefchenwolkeRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Schaefchenwolke>
    {
        SchaefchenwolkeRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Schaefchenwolke>(Fremde.id("schaefchenwolke"), true));
            shadowRadius = 0.4f;
        }

        @Override
        public void preRender(final com.mojang.blaze3d.vertex.PoseStack pose, final fantasyserver.fremde.entity.Schaefchenwolke wesen,
                              final software.bernie.geckolib.cache.object.BakedGeoModel modell, final MultiBufferSource puffer,
                              final com.mojang.blaze3d.vertex.VertexConsumer vc, final boolean erneut, final float teil, final int licht,
                              final int overlay, final int farbe)
        {
            modell.getBone("flaum").ifPresent(b -> b.setHidden(wesen.geschoren()));
            super.preRender(pose, wesen, modell, puffer, vc, erneut, teil, licht, overlay, farbe);
        }
    }

    /**
     * Moosmorchel: versteckt zeichnet sie nur einen Vanilla-Moosblock an ihrer Stelle.
     */
    private static final class MoosmorchelRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Moosmorchel>
    {
        MoosmorchelRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Moosmorchel>(Fremde.id("moosmorchel"), true));
            shadowRadius = 0.25f;
        }

        @Override
        public void render(final fantasyserver.fremde.entity.Moosmorchel wesen, final float yaw, final float teil,
                           final com.mojang.blaze3d.vertex.PoseStack pose, final MultiBufferSource puffer, final int licht)
        {
            if (!wesen.versteckt())
            {
                super.render(wesen, yaw, teil, pose, puffer, licht);
                return;
            }
            pose.pushPose();
            pose.translate(-0.5, 0.0, -0.5);
            net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                    net.minecraft.world.level.block.Blocks.MOSS_BLOCK.defaultBlockState(), pose, puffer, licht,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    /**
     * Neumondqualle: riesig (das Modell wird {@link #GROESSE}-fach gezeichnet), durchscheinend und voll leuchtend.
     */
    private static final class NeumondqualleRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Neumondqualle>
    {
        private static final float GROESSE = 2.8f;

        NeumondqualleRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Neumondqualle>(Fremde.id("neumondqualle")));
            shadowRadius = 0f;
            withScale(GROESSE);
        }

        @Override
        public RenderType getRenderType(final fantasyserver.fremde.entity.Neumondqualle wesen, final ResourceLocation textur,
                                        final MultiBufferSource puffer, final float teil)
        {
            return RenderType.entityTranslucentEmissive(textur);
        }

        @Override
        protected int getBlockLightLevel(final fantasyserver.fremde.entity.Neumondqualle wesen, final BlockPos pos)
        {
            return 15;
        }
    }

    /**
     * Lichtqualle: leuchtet voll und ist durchscheinend.
     */
    /**
     * Wandler: getarnt zeichnet er das echte Tiermodell (eine Attrappe, die seine Bewegung uebernimmt), aber ohne Schatten.
     */
    private static final class WandlerRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Wandler>
    {
        private final java.util.Map<fantasyserver.fremde.entity.Wandler, net.minecraft.world.entity.LivingEntity> attrappen = new java.util.WeakHashMap<>();
        private final java.util.Map<fantasyserver.fremde.entity.Wandler, Integer> stand = new java.util.WeakHashMap<>();

        WandlerRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Wandler>(Fremde.id("wandler"), true));
        }

        @Override
        public void render(final fantasyserver.fremde.entity.Wandler w, final float gier, final float teil,
                           final com.mojang.blaze3d.vertex.PoseStack pose, final MultiBufferSource puffer, final int licht)
        {
            final net.minecraft.world.entity.EntityType<?> typ = w.tarnTyp();
            if (typ == null)
            {
                shadowRadius = 0.5f;
                attrappen.remove(w);
                super.render(w, gier, teil, pose, puffer, licht);
                return;
            }
            shadowRadius = 0f;
            net.minecraft.world.entity.LivingEntity a = attrappen.get(w);
            if (a == null || a.getType() != typ)
            {
                a = typ.create(w.level()) instanceof net.minecraft.world.entity.LivingEntity l ? l : null;
                if (a == null)
                {
                    return;
                }
                attrappen.put(w, a);
            }
            a.setPos(w.getX(), w.getY(), w.getZ());
            a.yBodyRot = w.yBodyRot;
            a.yBodyRotO = w.yBodyRotO;
            a.yHeadRot = w.yHeadRot;
            a.yHeadRotO = w.yHeadRotO;
            a.setXRot(w.getXRot());
            a.xRotO = w.xRotO;
            a.setYRot(w.getYRot());
            a.yRotO = w.yRotO;
            a.tickCount = w.tickCount;
            a.hurtTime = w.hurtTime;
            a.deathTime = w.deathTime;
            a.setOnGround(w.onGround());
            // Laufbewegung einmal pro Tick nachziehen
            if (!Integer.valueOf(w.tickCount).equals(stand.get(w)))
            {
                stand.put(w, w.tickCount);
                a.walkAnimation.update(w.walkAnimation.speed(), 1.0f);
            }
            net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(a).render(a, gier, teil, pose, puffer, licht);
        }
    }

    /** Eisnetz: durchscheinend wie Eis. */
    private static final class EisnetzRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Eisnetz>
    {
        EisnetzRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Eisnetz>(Fremde.id("eisnetz")));
            shadowRadius = 0f;
        }

        @Override
        public RenderType getRenderType(final fantasyserver.fremde.entity.Eisnetz netz, final ResourceLocation textur,
                                        final MultiBufferSource puffer, final float teil)
        {
            return RenderType.entityTranslucent(textur);
        }
    }

    private static final class DornenrankeRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Dornenranke>
    {
        DornenrankeRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Dornenranke>(Fremde.id("dornenranke")));
            shadowRadius = 0f;
        }
    }

    private static final class LichtqualleRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Lichtqualle>
    {
        LichtqualleRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Lichtqualle>(Fremde.id("lichtqualle")));
            shadowRadius = 0f;
        }

        @Override
        public RenderType getRenderType(final fantasyserver.fremde.entity.Lichtqualle wesen, final ResourceLocation textur,
                                        final MultiBufferSource puffer, final float teil)
        {
            return RenderType.entityTranslucentEmissive(textur);
        }

        @Override
        protected int getBlockLightLevel(final fantasyserver.fremde.entity.Lichtqualle wesen, final BlockPos pos)
        {
            return 15;
        }
    }

    /**
     * Leuchtet immer voll und ist durchscheinend. Textur je Variante.
     */
    private static final class IrrlichtRenderer extends GeoEntityRenderer<Irrlicht>
    {
        private static final ResourceLocation BLAU = Fremde.id("textures/entity/irrlicht_blau.png");
        private static final ResourceLocation ROT = Fremde.id("textures/entity/irrlicht_rot.png");
        private static final ResourceLocation GRUEN = Fremde.id("textures/entity/irrlicht_gruen.png");

        IrrlichtRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<Irrlicht>(Fremde.id("irrlicht"))
            {
                @Override
                public ResourceLocation getTextureResource(final Irrlicht wesen)
                {
                    return wesen.farbe() == Irrlicht.ROT ? ROT : wesen.farbe() == Irrlicht.GRUEN ? GRUEN : BLAU;
                }
            });
            shadowRadius = 0f;
        }

        @Override
        public RenderType getRenderType(final Irrlicht wesen, final ResourceLocation textur, final MultiBufferSource puffer, final float teil)
        {
            return RenderType.entityTranslucentEmissive(textur);
        }

        @Override
        protected int getBlockLightLevel(final Irrlicht wesen, final BlockPos pos)
        {
            return 15;
        }
    }

    /**
     * Schwebende Geister: durchscheinend, mit eigenem Mindestlicht, ohne Schatten.
     */
    private static final class GeistRenderer<T extends Mob & GeoEntity> extends GeoEntityRenderer<T>
    {
        private final int licht;
        private float deckkraft = 1f;

        GeistRenderer(final EntityRendererProvider.Context ctx, final String name, final int licht)
        {
            super(ctx, new DefaultedEntityGeoModel<T>(Fremde.id(name), true));
            shadowRadius = 0f;
            this.licht = licht;
        }

        @Override
        public software.bernie.geckolib.util.Color getRenderColor(final T wesen, final float teil, final int packedLight)
        {
            final software.bernie.geckolib.util.Color c = super.getRenderColor(wesen, teil, packedLight);
            return deckkraft >= 1f ? c : software.bernie.geckolib.util.Color.ofRGBA(c.getRedFloat(), c.getGreenFloat(), c.getBlueFloat(), c.getAlphaFloat() * deckkraft);
        }

        @Override
        public RenderType getRenderType(final T wesen, final ResourceLocation textur, final MultiBufferSource puffer, final float teil)
        {
            return RenderType.entityTranslucent(textur);
        }

        @Override
        protected int getBlockLightLevel(final T wesen, final BlockPos pos)
        {
            return Math.max(licht, super.getBlockLightLevel(wesen, pos));
        }
    }

    /**
     * Der Koenig in Gelb: ruckt in Bildern statt sich zu bewegen ({@code getTick}). In Karkosa sieht jeder Spieler Abbilder, und jeder andere:
     * Sie stehen, wo niemand steht, blass und mit dem Gesicht zu ihm, und wechseln alle {@link #WECHSEL} Ticks den Ort.
     */
    private static final class KoenigRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.KoenigInGelb>
    {
        private static final int ABBILDER = 5;
        private static final int WECHSEL = 36;
        private float deckkraft = 1f;

        KoenigRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<>(Fremde.id("koenig_in_gelb"), true));
            shadowRadius = 0f;
        }

        @Override
        public void render(final fantasyserver.fremde.entity.KoenigInGelb wesen, final float gier, final float teil, final com.mojang.blaze3d.vertex.PoseStack pose,
                           final MultiBufferSource puffer, final int licht)
        {
            super.render(wesen, gier, 0, pose, puffer, licht);
            final net.minecraft.client.player.LocalPlayer p = net.minecraft.client.Minecraft.getInstance().player;
            if (wesen.szene() != 3 || wesen.geht() || wesen.isInvisible() || p == null)
            {
                return;
            }
            final java.util.Random zufall = new java.util.Random(p.getUUID().getLeastSignificantBits() * 31 + wesen.tickCount / WECHSEL);
            deckkraft = 0.5f;
            for (int i = 0; i < ABBILDER; i++)
            {
                final double w = zufall.nextDouble() * Math.PI * 2;
                final double r = 4 + zufall.nextDouble() * 9;
                pose.pushPose();
                pose.translate(Math.cos(w) * r, 0, Math.sin(w) * r);
                super.render(wesen, gier, 0, pose, puffer, licht);
                pose.popPose();
            }
            deckkraft = 1f;
        }

        @Override
        public boolean shouldRender(final fantasyserver.fremde.entity.KoenigInGelb wesen, final net.minecraft.client.renderer.culling.Frustum sicht, final double x, final double y, final double z)
        {
            // Die Abbilder stehen auch dort, wo er selbst nicht im Bild ist
            return wesen.szene() == 3 || super.shouldRender(wesen, sicht, x, y, z);
        }

        @Override
        public software.bernie.geckolib.util.Color getRenderColor(final fantasyserver.fremde.entity.KoenigInGelb wesen, final float teil, final int packedLight)
        {
            final software.bernie.geckolib.util.Color c = super.getRenderColor(wesen, teil, packedLight);
            return software.bernie.geckolib.util.Color.ofRGBA(c.getRedFloat(), c.getGreenFloat(), c.getBlueFloat(), c.getAlphaFloat() * deckkraft);
        }

        @Override
        public RenderType getRenderType(final fantasyserver.fremde.entity.KoenigInGelb wesen, final ResourceLocation textur, final MultiBufferSource puffer, final float teil)
        {
            return RenderType.entityTranslucent(textur);
        }

        @Override
        protected int getBlockLightLevel(final fantasyserver.fremde.entity.KoenigInGelb wesen, final BlockPos pos)
        {
            return Math.max(5, super.getBlockLightLevel(wesen, pos));
        }
    }

    /**
     * Fluesterer: nur zu sehen, wenn der Spieler ihn direkt ansieht (oder er leuchtet). Kein Schatten, der ihn verraet.
     */
    private static final class FluestererRenderer extends GeoEntityRenderer<fantasyserver.fremde.entity.Fluesterer>
    {
        FluestererRenderer(final EntityRendererProvider.Context ctx)
        {
            super(ctx, new DefaultedEntityGeoModel<fantasyserver.fremde.entity.Fluesterer>(Fremde.id("fluesterer"), true));
            shadowRadius = 0f;
        }

        @Override
        public void render(final fantasyserver.fremde.entity.Fluesterer wesen, final float gier, final float teil,
                           final com.mojang.blaze3d.vertex.PoseStack pose, final MultiBufferSource puffer, final int licht)
        {
            if (fantasyserver.fremde.entity.Fluesterer.sichtbarFuer(net.minecraft.client.Minecraft.getInstance().player, wesen, teil))
            {
                super.render(wesen, gier, teil, pose, puffer, licht);
            }
        }

        @Override
        public RenderType getRenderType(final fantasyserver.fremde.entity.Fluesterer wesen, final ResourceLocation textur,
                                        final MultiBufferSource puffer, final float teil)
        {
            return RenderType.entityTranslucent(textur);
        }
    }
}
