"""Beute der echten Drachen und ihrer Horte, je Element und Stufe (docs/fremde/13-echte-drachen.md, Abschnitt 8).

Schreibt loot_table/entities/<drache>[_<stufe>].json und loot_table/hort/<element>_<stufe>.json. Neues Element: Zeile in ELEMENTE.
"""
import json
import os

LOOT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "src/main/resources/data/fremde/loot_table")
# Element: (Drache, Schuppe, Ei oder None, bevorzugte Edelsteine im Hort).
ELEMENTE = {"feuer": ("feuerdrache", "fremde:drachenschuppe", "fremde:drachenei", "minecraft:diamond"),
            "erde": ("erddrache", "fremde:erdschuppe", "fremde:erddrachenei", "minecraft:emerald"),
            "wasser": ("wasserdrache", "fremde:wasserschuppe", "fremde:wasserdrachenei", "minecraft:lapis_lazuli"),
            "luft": ("luftdrache", "fremde:luftschuppe", "fremde:luftdrachenei", "minecraft:amethyst_shard"),
            "licht": ("lichtdrache", "fremde:lichtschuppe", "fremde:lichtdrachenei", "minecraft:diamond"),
            "dunkelheit": ("schattendrache", "fremde:schattenschuppe", "fremde:schattendrachenei", "minecraft:amethyst_shard")}
# Stufe: (Schuppen, Blut), Hort: (zusaetzliche Wuerfe Gold, Edelsteine, Fundstuecke, Chance auf ein Ei). Jung hat weder Hort noch Herz.
# Schuppen seit 0.6.0 um ein Viertel verringert
DROPS = {"jung": ((2, 5), (0, 1)), "erwachsen": ((6, 12), (1, 2)), "alt": ((11, 18), (2, 3)), "uralt": ((17, 27), (3, 5)), "heilig": ((24, 36), (5, 7)), "erstgeboren": ((36, 48), (8, 12))}
HORT = {"erwachsen": (0, 0, 0, 0.15), "alt": (2, 1, 1, 0.25), "uralt": (4, 2, 2, 0.4), "heilig": (6, 3, 3, 0.6)}


def spanne(a, b):
    return {"type": "minecraft:uniform", "min": a, "max": b}


def eintrag(name, menge=None, gewicht=None, pluendern=False, *weitere):
    e = {"type": "minecraft:item", "name": name}
    if gewicht:
        e["weight"] = gewicht
    f = [{"function": "minecraft:set_count", "count": spanne(*menge)}] if menge else []
    if pluendern:
        f.append({"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": spanne(0, 1)})
    f += weitere
    if f:
        e["functions"] = f
    return e


def topf(rolls, *eintraege, **mehr):
    return {"rolls": rolls, "bonus_rolls": 0, **mehr, "entries": list(eintraege)}


def schreib(pfad, art, toepfe):
    ziel = os.path.join(LOOT, pfad + ".json")
    with open(ziel, "w", encoding="utf-8", newline="") as f:
        f.write(json.dumps({"type": "minecraft:" + art, "pools": toepfe, "random_sequence": "fremde:" + pfad}, indent=2) + "\n")


def verzaubert(name, gewicht):
    return eintrag(name, None, gewicht, False, {"function": "minecraft:enchant_with_levels", "levels": spanne(25, 35), "options": "#minecraft:on_random_loot"})


def main():
    for element, (drache, schuppe, ei, stein) in ELEMENTE.items():
        for stufe, (schuppen, blut) in DROPS.items():
            herz = [] if stufe == "jung" else [topf(1, eintrag("fremde:drachenherz", None, None, False, {
                "function": "minecraft:set_components", "components": {"fremde:drachenherz": {"element": element, "stufe": stufe}}}))]
            # Erstgeborene (Abschnitt 19): dazu die Urschuppen und das Haupt als Trophaee
            ur = [] if stufe != "erstgeboren" else [topf(1, eintrag("fremde:urschuppe", (4, 6), None, False, {
                "function": "minecraft:set_components", "components": {"fremde:urschuppe": element}})), topf(1, eintrag("fremde:trophaee_" + element))]
            schreib("entities/" + drache + ("" if stufe == "erwachsen" else "_" + stufe), "entity",
                    herz + ur + [topf(1, eintrag(schuppe, schuppen, None, True)), topf(1, eintrag("fremde:drachenblut", blut, None, True))])
        for stufe, (gold, edel, fund, chance) in HORT.items():
            toepfe = [
                topf(spanne(6 + gold, 9 + gold), eintrag("minecraft:gold_ingot", (4, 12), 20), eintrag("minecraft:gold_nugget", (8, 24), 10),
                     eintrag("minecraft:gold_block", (1, 2), 5 + gold), eintrag("minecraft:raw_gold", (4, 10), 8), eintrag("minecraft:clock", None, 2),
                     eintrag("minecraft:golden_apple", (1, 2), 4)),
                topf(spanne(3 + edel, 5 + edel), eintrag("minecraft:diamond", (1, 4), 10 + 6 * (stein == "minecraft:diamond")),
                     eintrag("minecraft:emerald", (2, 8), 12 + 6 * (stein == "minecraft:emerald")), eintrag("minecraft:amethyst_shard", (4, 10), 8 + 6 * (stein == "minecraft:amethyst_shard")),
                     eintrag("minecraft:lapis_lazuli", (6, 16), 8 + 6 * (stein == "minecraft:lapis_lazuli")), eintrag("fremde:kristallsplitter", (2, 4), 6), eintrag("fremde:bernsteinsplitter", (3, 6), 6)),
                topf(spanne(2 + fund, 3 + fund), verzaubert("minecraft:book", 10), verzaubert("minecraft:diamond_sword", 3), verzaubert("minecraft:diamond_chestplate", 2),
                     verzaubert("minecraft:golden_helmet", 4), eintrag("fremde:frostklinge", None, 2), eintrag("fremde:lindwurm_brust", None, 2),
                     eintrag("fremde:sturmfaecher", None, 1), eintrag("fremde:wurmzahnspeer", None, 2))]
            if ei:
                toepfe.append(topf(1, eintrag(ei), conditions=[{"condition": "minecraft:random_chance", "chance": chance}]))
            schreib(f"hort/{element}_{stufe}", "chest", toepfe)


if __name__ == "__main__":
    main()
