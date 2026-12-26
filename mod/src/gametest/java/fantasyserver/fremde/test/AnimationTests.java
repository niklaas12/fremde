package fantasyserver.fremde.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import cpw.mods.modlauncher.Launcher;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Verwandter;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Bewegung;
import fantasyserver.fremde.entity.SchwebeWesen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.asm.RuntimeDistCleaner;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.json.typeadapter.KeyFramesAdapter;
import software.bernie.geckolib.loading.object.BakedAnimations;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;
import software.bernie.geckolib.model.GeoModel;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Spielt die Animationen aller Wesen mit den echten Modellen, Animationsdateien und Controllern durch, ohne Spielfenster:
 * Gibt es alles, was der Code abspielt, bewegt sich auch langsames Gehen, und springt die Haltung nirgends?
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class AnimationTests
{
    private static final String TEMPLATE = "leer";
    /** Groesste Drehung eines Knochens in einem halben Tick. Rasche Fluegel und Hiebe bleiben darunter, ein Sprung nicht. */
    private static final double SPRUNG = 50;
    /** Knochen, die mit Absicht herumschnappen. */
    private static final Set<String> RUCKARTIG = Set.of("tauschling kopf");
    private static final double LANGSAM = 0.02;
    private static final double SCHNELL = 0.2;

    /** Modell aus den Dateien des Mods, merkt sich fehlende Animationen. */
    private static final class Probe extends GeoModel<GeoEntity>
    {
        private final BakedAnimations animationen;
        private final List<String> fehlt = new ArrayList<>();

        private Probe(final String name)
        {
            animationen = KeyFramesAdapter.GEO_GSON.fromJson(datei("animations/entity/" + name + ".animation.json").getAsJsonObject("animations"),
                    BakedAnimations.class);
            final BakedGeoModel modell = BakedModelFactory.getForNamespace(Fremde.MOD_ID).constructGeoModel(GeometryTree.fromModel(
                    KeyFramesAdapter.GEO_GSON.fromJson(datei("geo/entity/" + name + ".geo.json"), Model.class)));
            getAnimationProcessor().setActiveModel(modell);
        }

        @Override
        public Animation getAnimation(final GeoEntity wesen, final String name)
        {
            final Animation a = animationen.getAnimation(name);
            if (a == null && !fehlt.contains(name))
            {
                fehlt.add(name);
            }
            return a;
        }

        @Override
        public ResourceLocation getModelResource(final GeoEntity wesen)
        {
            return null;
        }

        @Override
        public ResourceLocation getTextureResource(final GeoEntity wesen)
        {
            return null;
        }

        @Override
        public ResourceLocation getAnimationResource(final GeoEntity wesen)
        {
            return null;
        }
    }

    /** Spielt ein Wesen ab und haelt fest, wie weit sich seine Knochen zwischen zwei Bildern drehen. */
    private static final class Film
    {
        private final GeoEntity wesen;
        private final LivingEntity leib;
        private final String name;
        private final Probe modell;
        private final AnimatableManager<GeoEntity> manager;
        private final Map<String, double[]> vorher = new HashMap<>();
        private double zeit = 1;
        private double groesster;
        private String wo = "";

        private Film(final LivingEntity leib, final String name)
        {
            this.leib = leib;
            this.name = name;
            wesen = (GeoEntity) leib;
            modell = new Probe(name);
            manager = wesen.getAnimatableInstanceCache().getManagerForId(leib.getId());
        }

        private void spiele(final int ticks, final double tempo, final String was)
        {
            for (int t = 0; t < ticks; t++)
            {
                final Vec3 p = leib.position();
                leib.setPos(p.x + tempo, p.y, p.z);
                leib.xo = p.x;
                leib.yo = p.y;
                leib.zo = p.z;
                leib.setOnGround(true);
                leib.tickCount++;
                for (int halb = 0; halb < 2; halb++)
                {
                    bild(tempo, was, halb * 0.5F);
                    zeit += 0.5;
                }
            }
        }

        private void bild(final double tempo, final String was, final float teil)
        {
            final AnimationState<GeoEntity> state = new AnimationState<>(wesen, 0, 0, teil, tempo > 0.05);
            state.animationTick = zeit;
            modell.getAnimationProcessor().tickAnimation(wesen, modell, manager, zeit, state, true);
            for (final GeoBone k : modell.getAnimationProcessor().getRegisteredBones())
            {
                if (RUCKARTIG.contains(name + " " + k.getName()))
                {
                    continue;
                }
                final double[] jetzt = {Math.toDegrees(k.getRotX()), Math.toDegrees(k.getRotY()), Math.toDegrees(k.getRotZ())};
                final double[] alt = vorher.put(k.getName(), jetzt);
                for (int i = 0; i < 3; i++)
                {
                    // Volle Umdrehungen beginnen bei 0 von vorn, das sieht man nicht
                    final double d = alt == null ? 0 : Math.abs(Math.IEEEremainder(jetzt[i] - alt[i], 360));
                    // Das erste Bild zeigt den Anfang der Animation, erst danach die eigene Stelle des Wesens
                    if (zeit > 2 && d > groesster || Double.isNaN(d))
                    {
                        groesster = Double.isNaN(d) ? 999 : d;
                        wo = was + " " + k.getName() + " " + "xyz".charAt(i) + " bei " + zeit;
                    }
                }
            }
        }

        private AnimationController<GeoEntity> bewegung()
        {
            return manager.getAnimationControllers().get("bewegung");
        }

        private String laeuft()
        {
            final var a = bewegung().getCurrentAnimation();
            return a == null ? "nichts" : a.animation().name();
        }
    }

    /**
     * Geckolib setzt beim Abspielen eine Variable in MolangQueries. Die Klasse nennt Klassen des Clients, die der Testserver nicht
     * laden will. Deshalb wird sie einmal von Hand geladen, mit offenem Filter. Benutzt wird davon nur die Variable.
     */
    private static void ladeMolang()
    {
        final RuntimeDistCleaner filter = (RuntimeDistCleaner) Launcher.INSTANCE.environment().findLaunchPlugin("runtimedistcleaner").orElseThrow();
        filter.setDistribution(Dist.CLIENT);
        try
        {
            Class.forName("software.bernie.geckolib.loading.math.MolangQueries");
        }
        catch (final ClassNotFoundException e)
        {
            throw new IllegalStateException(e);
        }
        finally
        {
            filter.setDistribution(FMLEnvironment.dist);
        }
    }

    private static final String ZAHM = "-zahm";

    private static JsonObject datei(final String pfad)
    {
        try (InputStream in = Fremde.class.getResourceAsStream("/assets/" + Fremde.MOD_ID + "/" + pfad.replace(ZAHM, "")))
        {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        catch (final IOException e)
        {
            throw new IllegalStateException(pfad, e);
        }
    }

    private static Map<String, LivingEntity> alle(final GameTestHelper h)
    {
        final Map<String, LivingEntity> r = new TreeMap<>();
        for (final EntityType<?> typ : BuiltInRegistries.ENTITY_TYPE)
        {
            final ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(typ);
            if (typ == FremdeEntities.VERWANDTER.get())
            {
                // Eine Klasse, drei Modelle: die der wilden Arten
                for (final Verwandter.Art art : Verwandter.Art.values())
                {
                    final Verwandter v = FremdeEntities.VERWANDTER.get().create(h.getLevel());
                    v.praege(art, false);
                    v.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
                    r.put(v.gestalt() + ZAHM, v);
                }
                continue;
            }
            if (id.getNamespace().equals(Fremde.MOD_ID) && typ.create(h.getLevel()) instanceof LivingEntity w && w instanceof GeoEntity)
            {
                w.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
                // Der Schwarm traegt das Modell der einzelnen Kraehe
                r.put(id.getPath().equals("aschkraehen") ? "aschkraehe" : id.getPath(), w);
            }
        }
        return r;
    }

    private static void keine(final GameTestHelper h, final List<String> fehler, final String was)
    {
        fehler.forEach(f -> Fremde.LOGGER.error("Animation: {}", f));
        h.assertTrue(fehler.isEmpty(), was + ": " + String.join("; ", fehler.subList(0, Math.min(6, fehler.size()))));
    }

    /** Stehen, langsam gehen, rennen, wieder stehen: alles vorhanden, kein Sprung, und langsames Gehen ist keine Ruhe. */
    @GameTest(template = TEMPLATE, batch = "animation", timeoutTicks = 400)
    public static void alleWesenBewegenSichFluessig(final GameTestHelper h)
    {
        ladeMolang();
        final List<String> fehler = new ArrayList<>();
        final Map<String, LivingEntity> wesen = alle(h);
        h.assertTrue(wesen.size() > 80, "Wesen gefunden: " + wesen.size());
        wesen.forEach((name, leib) -> {
            if (datei("geo/entity/" + name + ".geo.json") == null)
            {
                fehler.add(name + " hat kein Modell");
                return;
            }
            final Film f = new Film(leib, name);
            f.spiele(80, 0, "steht");
            f.spiele(40, LANGSAM, "langsam");
            final String langsam = f.bewegung() == null ? "" : f.laeuft();
            f.spiele(40, SCHNELL, "schnell");
            f.spiele(20, 0, "bleibt stehen");
            f.modell.fehlt.forEach(a -> fehler.add(name + " hat keine Animation " + a));
            if (f.groesster > SPRUNG)
            {
                fehler.add("%s springt um %.0f Grad: %s".formatted(name, f.groesster, f.wo));
            }
            if (f.bewegung() instanceof Bewegung && langsam.equals("misc.idle")
                    && (leib instanceof SchwebeWesen || f.modell.animationen.getAnimation("move.walk") != null))
            {
                fehler.add(name + " gleitet beim langsamen Gehen: " + langsam);
            }
        });
        keine(h, fehler, "fluessig");
        h.succeed();
    }

    /** Die Regungen stehender und sitzender Drachen gibt es in jedem Drachenmodell, und sie dauern so lange, wie Regung annimmt. */
    @GameTest(template = TEMPLATE, batch = "animation")
    public static void drachenregungen(final GameTestHelper h)
    {
        final List<String> fehler = new ArrayList<>();
        for (final String name : List.of("feuerdrache", "erddrache", "wasserdrache", "luftdrache", "lichtdrache", "schattendrache", "jungdrache"))
        {
            final Probe modell = new Probe(name);
            for (final var lage : fantasyserver.fremde.entity.Regung.Lage.values())
            {
                for (final var art : fantasyserver.fremde.entity.Regung.arten(lage, !name.equals("erddrache")))
                {
                    final Animation a = modell.getAnimation(null, art.name());
                    if (a == null || Math.abs(a.length() - art.ticks()) > 0.5)
                    {
                        fehler.add(name + " " + art.name() + ": " + (a == null ? "fehlt" : a.length() + " statt " + art.ticks()));
                    }
                }
            }
        }
        keine(h, fehler, "Regungen");
        h.succeed();
    }

    /** Alles, was per triggerAnim ausgeloest wird, steht auch in der Datei. */
    @GameTest(template = TEMPLATE, batch = "animation")
    public static void alleAusloeserHabenEineAnimation(final GameTestHelper h) throws ReflectiveOperationException
    {
        final var feld = AnimationController.class.getDeclaredField("triggerableAnimations");
        feld.setAccessible(true);
        final List<String> fehler = new ArrayList<>();
        int anzahl = 0;
        for (final var e : alle(h).entrySet())
        {
            final Probe modell = new Probe(e.getKey());
            final AnimatableManager<GeoEntity> manager = ((GeoEntity) e.getValue()).getAnimatableInstanceCache().getManagerForId(e.getValue().getId());
            for (final var c : manager.getAnimationControllers().values())
            {
                for (final Object a : ((Map<?, ?>) feld.get(c)).values())
                {
                    for (final RawAnimation.Stage s : ((RawAnimation) a).getAnimationStages())
                    {
                        if (e.getValue() instanceof Verwandter v && !s.animationName().equals(switch (v.art())
                        {
                            case SCHWINGDRACHE -> "attack.stich";
                            case LINDWURM -> "";
                            case WYRM -> "attack.ausbruch";
                        }))
                        {
                            // Eine Klasse fuer drei Arten: Jede loest nur ihre eigene Faehigkeit aus
                            continue;
                        }
                        anzahl++;
                        modell.getAnimation(null, s.animationName());
                    }
                }
            }
            modell.fehlt.forEach(a -> fehler.add(e.getKey() + " hat keine Animation " + a));
        }
        h.assertTrue(anzahl > 30, "Ausloeser gefunden: " + anzahl);
        keine(h, fehler, "Ausloeser");
        h.succeed();
    }
}
