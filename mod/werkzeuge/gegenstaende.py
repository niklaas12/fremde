"""
Erzeugt Item- und Blocktexturen (16x16) fuer Welle 1 im flaechigen Stil (kein Pixelrauschen) sowie die passenden Modelle,
und eine Vorschau nach docs/fremde/bilder/gegenstaende.png. Die Bilder sind als Pixelraster gezeichnet:
Jedes Zeichen ist ein Pixel, '.' ist durchsichtig, die Farben stehen in der Palette darueber.
"""
import json
import math
import os

from PIL import Image, ImageDraw, ImageFont

HIER = os.path.dirname(os.path.abspath(__file__))
MOD = os.path.dirname(HIER)
ASSETS = os.path.join(MOD, "src", "main", "resources", "assets", "fremde")
BILDER = os.path.join(os.path.dirname(MOD), "bilder")


def hexf(h):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


ITEMS = {
    "moosfell": ({"o": "#2e2418", "b": "#6b5a45", "h": "#7d6a52", "g": "#4f7a2a", "l": "#6a9e3a", "d": "#3d5e20"}, [
        "................",
        "....oo....oo....",
        "...oggo..oggo...",
        "..oglggoogllgo..",
        "..ogllgggglggo..",
        "...oggglgggdgo..",
        "...ogdggggggo...",
        "...obbbbbbbbo...",
        "..obhbbbbbbhbo..",
        "..obbbbbbbbbbo..",
        "...obbbhbbbbo...",
        "...obbbbbbbbo...",
        "..obbbbbbbhbbo..",
        "..oboobbbboobo..",
        "...o..oooo..o...",
        "................"]),
    "dornenfaser": ({"o": "#1e2412", "g": "#3d4a22", "l": "#5c6e30", "t": "#a89a6a", "w": "#d8cfa8"}, [
        "................",
        "..........t.....",
        ".......oooo.t...",
        "......olllgo....",
        "....toglggglo...",
        ".....oggoolgo...",
        "....olgo..ogo.t.",
        "...olgo..olgo...",
        "..tolgo.olgo....",
        "...ogloolgo.....",
        "...oglllgot.....",
        "....oggggo......",
        "..t..oooo.......",
        "......t.........",
        "................",
        "................"]),
    "distelfell": ({"o": "#4a3a26", "b": "#b89c70", "h": "#ccb488", "p": "#9a5cc8", "q": "#c08ae0", "s": "#5e7a3a"}, [
        "................",
        "......pq........",
        ".....pqqp..pq...",
        "......sp..pqqp..",
        "...oooosoooso...",
        "..obbbbhbbbbbo..",
        "..obhbbbbbbbbo..",
        "...obbbbbbhbo...",
        "...obbbbbbbbo...",
        "..obbhbbbbbbbo..",
        "..obbbbbbbhbbo..",
        "...obbbbbbbbo...",
        "..obbbbhbbbbbo..",
        "..oboobbbboobo..",
        "...o..oooo..o...",
        "................"]),
    "kraehenfeder": ({"o": "#0e0e12", "k": "#2a2a2e", "h": "#44444c", "r": "#ff8a2a", "y": "#ffc060", "s": "#8a8070"}, [
        "................",
        "............ry..",
        "...........rrr..",
        "..........okro..",
        ".........okhko..",
        "........okhkko..",
        ".......okhkko...",
        "......okhkko....",
        ".....okhkko.....",
        "....okhkko......",
        "...okkkko.......",
        "...okkoo........",
        "..s.oo..........",
        ".s..............",
        "s...............",
        "................"]),
    "sporenbeutel": ({"o": "#3a2614", "b": "#7a5233", "h": "#94663f", "s": "#c8b48a", "g": "#9ad86a", "l": "#d0f0a0"}, [
        "................",
        "....g.....l.....",
        "......l.g....g..",
        "...l....g.l.....",
        "......ssss......",
        ".....osssso.....",
        "......oboo......",
        ".....obbbbo.....",
        "....obhbbbbo....",
        "...obhbbbbbbo...",
        "...obbbbbbbbo...",
        "...obbbbbbbho...",
        "...obbbbbbbbo...",
        "....obbbbbbo....",
        ".....oooooo.....",
        "................"]),
    "silbermoos": ({"o": "#5a6260", "s": "#a8b8b4", "h": "#c4d2ce", "w": "#e6eeec", "d": "#8a9a96"}, [
        "................",
        "................",
        ".....w....w.....",
        "....whw..whw....",
        "...ohssoohsso...",
        "..ohsswsshsdo...",
        "..osshsssswso...",
        ".ohswsdshssssho.",
        ".ossssshsswsdso.",
        ".oshsdssssshsso.",
        "..ossswshssdso..",
        "..odsssssshsdo..",
        "...oddsdsdddo...",
        "....oooooooo....",
        "................",
        "................"]),
    "dornenbluete": ({"o": "#5a1a22", "r": "#d8384a", "h": "#f06a78", "y": "#ffd84a", "g": "#46562a", "t": "#a89a6a"}, [
        "................",
        "......o..o......",
        ".....oro.oro....",
        "....orhro.rho...",
        "...orrhrrorro...",
        "...orryyrhro....",
        "....oryyrrro....",
        "...orhrrrhro....",
        "....orro.oo.....",
        ".....oo.g.......",
        "........gt......",
        ".......tg.......",
        ".......g........",
        "......gt........",
        "......g.........",
        "................"]),
    "nebeldruese": ({"o": "#2e3826", "b": "#8a9a7a", "h": "#b8bca0", "d": "#6a7a5a", "n": "#e8ece4", "m": "#c8ccc0"}, [
        "................",
        "...nn.....mn....",
        "..nmmn...nmmn...",
        "...nn..mn..n....",
        "......oooo......",
        "....oobhhboo....",
        "...obhhbbbbdo...",
        "..obhbbbbbbbdo..",
        "..obbbbbbbbbdo..",
        "..obhbbbbbbddo..",
        "..obbbbbbbbddo..",
        "...obbbbbbddo...",
        "...oddbbbdddo...",
        "....oodddoo.....",
        "......oooo......",
        "................"]),
    "flusskiesel": ({"o": "#3a3e44", "g": "#8a929a", "h": "#b4bcc4", "d": "#6a7078", "w": "#e8f0f8", "y": "#d8b84a"}, [
        "................",
        "................",
        "................",
        "......oooo......",
        "....oohhggoo....",
        "...ohwhgggggo...",
        "..ohhhgggggddo..",
        "..ohgggggggddo..",
        ".ohggggggydgddo.",
        ".oggggggggddddo.",
        ".ogggggggddddo..",
        "..odgggdddddo...",
        "...ooddddooo....",
        ".....oooo.......",
        "................",
        "................"]),
    "mondsplitter": ({"o": "#2a3a5a", "b": "#9ac8ff", "h": "#d8ecff", "w": "#ffffff", "d": "#6a98d8"}, [
        "................",
        "..........ow....",
        ".........ohho...",
        "........ohwbo...",
        ".......ohhbdo...",
        "......ohwbbo....",
        ".....ohhbbdo....",
        "....ohhbbdo.....",
        "...ohwbbdo......",
        "...ohbbddo......",
        "..ohbbddo.......",
        "..ohbddo........",
        "..obddo.........",
        "...ooo..........",
        "................",
        "................"]),
    "mondgeweih": ({"o": "#4a5468", "w": "#f4faff", "b": "#d0e0f0", "d": "#a8b8cc"}, [
        "................",
        "..o.......o.....",
        ".owo.....owo....",
        ".owo..o..owo....",
        ".owo.owo.owo....",
        "..owoowo.owo..o.",
        "..owwbo..owo.owo",
        "...owbo..owwoowo",
        "...owbo...owbbo.",
        "....owbo..owbo..",
        ".....owbo.owdo..",
        "......owbbwdo...",
        ".......owddo....",
        ".......odddo....",
        "........ooo.....",
        "................"]),
    # Welle 2a
    "geweih": ({"o": "#2e2216", "b": "#6a5a3a", "h": "#8a7650", "g": "#5a8a3a", "v": "#b89ad8"}, [
        "................",
        ".........ov.....",
        ".........obo....",
        "..og......obo...",
        "..ohbo....obo...",
        "...ohbo..obbo...",
        "....ohbooobo....",
        ".....ohbbbo.....",
        "......ohbo......",
        "......ohbo......",
        ".....ohbo.......",
        ".....ohbo.......",
        "....ohbo........",
        "....obbo........",
        ".....oo.........",
        "................"]),
    "harz": ({"o": "#4a2a08", "a": "#c8780a", "h": "#f0b030", "w": "#ffe090", "d": "#8a4a06"}, [
        "................",
        "................",
        ".......oo.......",
        "......ohao......",
        "......ohao......",
        ".....ohwaao.....",
        ".....ohaaao.....",
        "....ohwaaado....",
        "....ohaaaado....",
        "...ohwaaaaado...",
        "...ohaaaaaddo...",
        "...oaaaaaaddo...",
        "....oaaaaddo....",
        ".....odddoo.....",
        "......ooo.......",
        "................"]),
    "hornspaene": ({"o": "#141210", "b": "#2a2622", "h": "#4a4440", "w": "#e8f4fa"}, [
        "................",
        "................",
        "......oo........",
        ".....owho.......",
        "....ohbbo..oo...",
        "....obo.o.owho..",
        "....obo...ohbo..",
        ".....oo...obbo..",
        "...oo......obo..",
        "..owho....obo...",
        "..ohbbo...oo....",
        "..obo.o.........",
        "..obo...........",
        "...oo...........",
        "................",
        "................"]),
    "eulenfeder": ({"o": "#3a3228", "b": "#a89c88", "d": "#7e7262", "w": "#d8d0c0", "s": "#5a4a38"}, [
        "................",
        "...........oo...",
        "..........owbo..",
        ".........owbdo..",
        "........owbdbo..",
        ".......owdbbo...",
        "......owbbdo....",
        ".....owbdbo.....",
        "....owdbbo......",
        "...owbbdo.......",
        "...obdbo........",
        "..obbso.........",
        "..oso...........",
        ".so.............",
        "so..............",
        "................"]),
    "baerenfell": ({"o": "#2a2826", "b": "#5a5856", "h": "#7a7672", "a": "#9a9690"}, [
        "................",
        "..oo........oo..",
        ".obbo......obbo.",
        ".obhboooooobhbo.",
        "..obbhbbbbhbbo..",
        "...obbbabbbbo...",
        "...obabbbbabo...",
        "...obbbbbbbbo...",
        "..obbhbbbbhbbo..",
        "..obbbbabbbbbo..",
        "...obbbbbbbbo...",
        "...obabbbbabo...",
        "..obbbbbbbbbbo..",
        "..oboobbbboobo..",
        "...o..oooo..o...",
        "................"]),
    "bernsteinsplitter": ({"o": "#3a2208", "a": "#d88a20", "h": "#f0b040", "l": "#ffe080", "d": "#a85e10"}, [
        "................",
        ".......oo.......",
        "......olho......",
        ".....ollhao.....",
        "....olhhaado....",
        "....olhaaado....",
        "...olhaaaaddo...",
        "...ohaaaaaddo...",
        "...ohaaaaaddo...",
        "...oaaaaaddo....",
        "....oaaaaddo....",
        "....oaaaddo.....",
        ".....oaddo......",
        "......odo.......",
        ".......o........",
        "................"]),
    "glutfell": ({"o": "#3a1a0a", "b": "#c87a3a", "h": "#e0965a", "a": "#ff5a1a"}, [
        "................",
        "..oo........oo..",
        ".obbo......obbo.",
        ".obhboooooobhbo.",
        "..obbhbbbbhbbo..",
        "...obbbabbbbo...",
        "...obabbbbabo...",
        "...obbbbbbbbo...",
        "..obbhbbbbhbbo..",
        "..obbbbabbbbbo..",
        "...obbbbbbbbo...",
        "...obabbbbabo...",
        "..obbbbbbbbbbo..",
        "..oboobbbboobo..",
        "...o..oooo..o...",
        "................"]),
    "glutschleim": ({"o": "#4a1a08", "s": "#ff7a1a", "h": "#ffb040", "l": "#ffe080", "d": "#c84a10"}, [
        "................",
        "................",
        "......oooo......",
        "....oohllhoo....",
        "...ohlllhhsso...",
        "..ohllhhsssso...",
        "..ohlhsssssso...",
        "..ohhssssssdo...",
        ".ohsssssssssdo..",
        ".ohssssssssddo..",
        ".osssssssssddo..",
        "..osssssssddo...",
        "...odssssddo....",
        "....oodddoo.....",
        "......ooo.......",
        "................"]),
    "fluesterstaub": ({"o": "#141218", "d": "#2a2734", "m": "#4a4560", "l": "#8a84a8", "w": "#d8d0f0"}, [
        "................",
        "................",
        "................",
        "........w.......",
        "....w...........",
        "..........w.....",
        "......oooo......",
        "....oodmmdoo....",
        "...odmmlmmddo...",
        "..odmlmmmmmddo..",
        "..odmmmmlmmddo..",
        ".odmmmmmmmmmddo.",
        ".oddmmmmmmmdddo.",
        "..ooddddddddoo..",
        "....oooooooo....",
        "................"]),
    "flimmerstaub": ({"o": "#5a3a10", "d": "#c88a30", "m": "#f0c060", "l": "#fff0b0", "w": "#fff8e0"}, [
        "................",
        "................",
        "................",
        "........w.......",
        "....w...........",
        "..........w.....",
        "......oooo......",
        "....oodmmdoo....",
        "...odmmlmmddo...",
        "..odmlmmmmmddo..",
        "..odmmmmlmmddo..",
        ".odmmmmmmmmmddo.",
        ".oddmmmmmmmdddo.",
        "..ooddddddddoo..",
        "....oooooooo....",
        "................"]),
    "frostessenz": ({"o": "#2a4a68", "d": "#6aa8d8", "m": "#a8d8f4", "l": "#e8f8ff", "w": "#ffffff"}, [
        "................",
        ".......oo.......",
        "......olmo......",
        ".....olmmdo.....",
        "....olmmmddo....",
        "...olwmmmmddo...",
        "...olmmmmmddo...",
        "..olmmmmmmmddo..",
        "..olmmmmmmmddo..",
        "...odmmmmmddo...",
        "...oddmmmmddo...",
        "....oddmmddo....",
        ".....oddddo.....",
        "......oddo......",
        ".......oo.......",
        "................"]),
    "weidenherz": ({"o": "#2a2016", "g": "#6a8a3a", "h": "#8aa84a", "b": "#5a4a34", "l": "#b8d070"}, [
        "................",
        "................",
        "..ooo......ooo..",
        ".ohhgo....ohhgo.",
        "ohlhggoooohhggbo",
        "ohhgbggggggbggbo",
        "ohggggbggbgggggo",
        "obggbgggggggbggo",
        ".ogggggbggggbgo.",
        "..ogbgggggbggo..",
        "...ogggbgggbo...",
        "....oggggggo....",
        ".....obggbo.....",
        "......oggo......",
        ".......oo.......",
        "................"]),
    "leuchtdruese": ({"o": "#1a4a44", "d": "#3a9a8a", "m": "#6ad0c0", "l": "#b8f4ea", "w": "#ffffff", "p": "#c8beb4"}, [
        "................",
        "................",
        "......oooo......",
        "....oommmmoo....",
        "...ommmllmmdo...",
        "..ommlwwlmmddo..",
        "..omlwwlmmmddo..",
        ".ommllmmmmmmddo.",
        ".ommmmmmmmmmddo.",
        ".ommmmmmmmmdddo.",
        "..ommmmmmmdddo..",
        "..oddmmmmdddoo..",
        "...ooddddddoo...",
        ".....oppppo.....",
        "......oooo......",
        "................"]),
    "windfeder": ({"o": "#3a3e44", "w": "#eef0f2", "g": "#c8ccd2", "d": "#8e969f", "s": "#6a7078", "t": "#4e5660"}, [
        "................",
        "............oo..",
        "...........otto.",
        "..........otdto.",
        ".........owgdo..",
        "........owgdo...",
        ".......owggo....",
        "......owgdo.....",
        ".....owgdo......",
        "....owgdo.......",
        "...owggo........",
        "...owdo.........",
        "..owso..........",
        "..oso...........",
        ".so.............",
        "s..............."]),
    "fremdhonig": ({"o": "#3a2a10", "g": "#d8e8f0", "h": "#f0b030", "l": "#ffd860", "d": "#c88a10", "p": "#e88ab8", "c": "#8a6a40"}, [
        "................",
        "......cccc......",
        "......cccc......",
        ".....oooooo.....",
        "....oggggggo....",
        "...oglhhhhhgo...",
        "...oglhhhhhdo...",
        "...ohlhpphhdo...",
        "...ohhppppddo...",
        "...ohhhpphddo...",
        "...ohhhhhdddo...",
        "...ohhhhddddo...",
        "....odddddo.....",
        ".....ooooo......",
        "................",
        "................"]),
    "glutstaub": ({"o": "#5a1e08", "r": "#e86a1a", "h": "#ff8a2a", "y": "#ffd060", "w": "#fff0b0"}, [
        "................",
        "................",
        ".......y........",
        "...........w....",
        "....r...........",
        "......ooo.......",
        ".....orrho..y...",
        "....orhyhro.....",
        "...orhyywhro....",
        "...orrhyhhro....",
        "....orrhrro..r..",
        ".y...oorroo.....",
        "......oooo......",
        "..r.........y...",
        "................",
        "................"]),
    "glutglas": ({"o": "#3a2a1a", "g": "#c8dce4", "h": "#e8f4f8", "c": "#8a6a40", "r": "#ff8a2a", "y": "#ffd060", "d": "#e86a1a"}, [
        "................",
        "......cccc......",
        "......oooo......",
        ".......gg.......",
        ".....ogggho.....",
        "....oggggggo....",
        "....ogryrggo....",
        "....ogdyydgo....",
        "....oggrrggo....",
        "....ogghgygo....",
        "....ogggggho....",
        "....oggggggo....",
        ".....oooooo.....",
        "................",
        "................",
        "................"]),
    "panzerplatte": ({"o": "#5a4220", "a": "#d8b878", "b": "#c8a868", "c": "#b8945a", "h": "#ecd49a"}, [
        "................",
        "................",
        "....oooooooo....",
        "...ohhhaaaaao...",
        "..ohaaaaaaaabo..",
        "..occcccccccco..",
        "..oaaaaaaaaabo..",
        "..occcccccccco..",
        "...oaaaaaaabo...",
        "...occcccccco...",
        "....oaaaaabo....",
        ".....occcco.....",
        "......oooo......",
        "................",
        "................",
        "................"]),
    "steinschuppe": ({"o": "#3a3a36", "a": "#8a8a82", "b": "#7a7a74", "c": "#5e5e58", "g": "#6a8a44", "y": "#d8a050"}, [
        "................",
        "................",
        ".....oooooo.....",
        "....oaaaaabo....",
        "...oaaaagaabo...",
        "...oaaaaaaabo...",
        "..oabbyabbbbco..",
        "..oabbbbbbbbco..",
        "..obbbbbgbbbco..",
        "..obbbbbbbbbco..",
        "...obbbbbbbco...",
        "...occcccccco...",
        "....oooooooo....",
        "................",
        "................",
        "................"]),
    "staublaeufer_ei": ({"o": "#5a4630", "a": "#e8dcc0", "h": "#f8f0dc", "b": "#d0c0a0", "s": "#a8885a"}, [
        "................",
        "......oooo......",
        ".....ohhaao.....",
        "....ohhaaaao....",
        "...ohhaasaaao...",
        "...ohaaaaaaao...",
        "..ohaaaaaasaao..",
        "..oaasaaaaaabo..",
        "..oaaaaaaaaabo..",
        "..oaaaaasaaabo..",
        "..obaaaaaaabbo..",
        "...obaasaaabo...",
        "...obbaaaabbo...",
        "....obbbbbbo....",
        ".....oooooo.....",
        "................"]),
    "spiegelei": ({"o": "#8a7a5a", "w": "#f4f0e4", "h": "#ffffff", "s": "#d8d0bc", "y": "#f0a020", "l": "#ffd060", "b": "#c88a30"}, [
        "................",
        "................",
        ".....ooooo......",
        "...oowwwwwoo....",
        "..owwwhwwwwwo...",
        "..owwwwwwwwwwo..",
        ".owwwwbyyywwwo..",
        ".owwwbylyyywwo..",
        ".owwwyyyyyywso..",
        ".owwwwyyyywwso..",
        "..owwwwwwwwsso..",
        "..owwwwwwwsso...",
        "...oosswwsoo....",
        ".....ooooo......",
        "................",
        "................"]),
    "bovistpulver": ({"o": "#4a3a26", "b": "#a89068", "h": "#c8b088", "k": "#6a5236", "s": "#ece4d0", "w": "#ffffff"}, [
        "................",
        ".........s......",
        "......s....w....",
        ".......kk.s.....",
        "......okko......",
        ".....obbbbo.....",
        "....obhbbbbo....",
        "...obhhbbbbbo...",
        "...obhbbbbbbo...",
        "...obbbbbbbbo...",
        "...obbbbbbbko...",
        "....obbbbbko....",
        ".....okkkko.....",
        "......oooo......",
        "................",
        "................"]),
    "schlingerschuppe": ({"o": "#2a3428", "a": "#6a7a68", "b": "#8a9a86", "h": "#c8d8c4", "d": "#4a5a48"}, [
        "................", "................", "......oooo......", "....oobbbboo....", "...obbhhbbbbo...", "..obbhhbbbbbbo..",
        "..obhbbbbbbbbo..", ".obbbbbaaabbbbo.", ".obbbbaaaaabbbo.", ".obbbaaddaaabbo.", "..obaaddddaabo..", "..oaaddddddaao..",
        "...oaddddddao...", "....ooddddoo....", "......oooo......", "................"]),
    "moorherz": ({"o": "#1a2014", "g": "#3e4a2e", "l": "#5a6a40", "y": "#c8a83a", "h": "#8a9a5a", "w": "#e8f0c0"}, [
        "................", "................", "...ooo....ooo...", "..ogggo..ogggo..", ".oghwggooggyggo.", ".oghggggggggggo.",
        ".oglgggggyggggo.", "..ogggggggggyo..", "...oggygggggo...", "....oggggggo....", ".....oggggo.....", "......oggo......",
        ".......oo.......", "..........w.....", "................", "................"]),
    "lichtqualle_eimer": ({"o": "#2a2a2e", "m": "#8a8a90", "l": "#b8b8c0", "w": "#3a6ad8", "c": "#8ad8e8", "e": "#e8f8ff"}, [
        "................", "................", "................", "...oooooooooo...", "..omwwccwwwwmo..", "..omwceecwwwmo..",
        "..omwwccwwwwmo..", "..omcwcwcwwwmo..", "...omllllllmo...", "...omllllllmo...", "....omllllmo....", "....omllllmo....",
        ".....oooooo.....", "................", "................", "................"]),
    "lichtgelee": ({"o": "#2a6a80", "a": "#8ad8e8", "h": "#d8f8ff", "c": "#f0fcff", "d": "#5ab8d0"}, [
        "................", "................", "................", "................", "................", "......oooo......",
        "....ooaaaaoo....", "...oahhaaaaao...", "..oahaaccaaaao..", "..oaaacccaaado..", "..oaaaaccaaddo..", "..odaaaaaaaddo..",
        "...oddddddddo...", "....oooooooo....", "................", "................"]),
    "nordlichtfell": ({"o": "#141a24", "d": "#26303e", "m": "#34404f", "g": "#5ae0a0", "v": "#a070e0"}, [
        "................",
        "................",
        "..oo........oo..",
        ".oddo......oddo.",
        ".odddoooooodddo.",
        "..oddddddddddo..",
        "..odmggmmddddo..",
        "..oddmggvvmddo..",
        "..odddmmvvmddo..",
        "..oddddddmmddo..",
        "..odggdddddddo..",
        "..oddggvvddddo..",
        ".oddddddvvdddo..",
        ".odddoooooodddo.",
        ".oddo......oddo.",
        "..oo........oo..",
    ]),
    "gelee_royale": ({"o": "#6a4a10", "w": "#f0d890", "y": "#f8e060", "h": "#fff8c0"}, [
        "................",
        "................",
        "................",
        ".....oooooo.....",
        "....owwwwwwo....",
        "...owyyyyyywo...",
        "...owyhhyyywo...",
        "...owyhyyyywo...",
        "...owyyyyyywo...",
        "...owyyyyyywo...",
        "...owyyyyyywo...",
        "....owwwwwwo....",
        ".....oooooo.....",
        "................",
        "................",
        "................",
    ]),
    "sternstaub": ({"o": "#1a2050", "b": "#3a4aa0", "l": "#7a8ae0", "w": "#f8f8ff"}, [
        "................",
        "................",
        ".......w........",
        "................",
        "...w.......w....",
        ".........w......",
        "......oooo......",
        "....oobllboo....",
        "...obbllwlbbo...",
        "..oblbbbblbbbo..",
        "..obbbwbbbblbo..",
        "..obbbbbbbbbbo..",
        "...oooooooooo...",
        "................",
        "................",
        "................",
    ]),
    "reifstaub": ({"o": "#5a7890", "b": "#b8d0e0", "h": "#e0f0ff", "w": "#ffffff"}, [
        "................",
        "................",
        ".......w........",
        "................",
        "...h.......w....",
        ".........h......",
        "......oooo......",
        "....oobhhboo....",
        "...obbhhwhbbo...",
        "..obhbbbbhbbbo..",
        "..obbbwbbbbhbo..",
        "..obbbbbbbbbbo..",
        "...oooooooooo...",
        "................",
        "................",
        "................",
    ]),
    "uraltpanzer": ({"o": "#2a2418", "s": "#6a6050", "l": "#8a8070", "m": "#4a6a30", "g": "#6a8a40"}, [
        "................",
        "................",
        ".....oooooo.....",
        "...oossssssoo...",
        "..osslllsssso...",
        ".osllsooslllso..",
        ".oslsoggosllso..",
        ".osssogmgossso..",
        ".osssoggossllo..",
        ".oslllsoossllo..",
        ".osllsssssslso..",
        "..osssslllsso...",
        "..omgssssssgo...",
        "...oommggmmo....",
        ".....oooooo.....",
        "................",
    ]),
    # Welle 3c (Wasser und Himmel)
    "gezeitenperle": ({"o": "#1e3a44", "b": "#c8d8dc", "h": "#eef8fa", "w": "#ffffff", "p": "#e4c4d4", "t": "#9cd0d0", "d": "#8aa4b0"}, [
        "................",
        "................",
        "................",
        "......oooo......",
        "....oohhbboo....",
        "...ohwhbbbpbo...",
        "...ohhbbbbppo...",
        "..obhbbbbbpppo..",
        "..obbbbbbtppdo..",
        "..obbbbbttpddo..",
        "..obbbbttbdddo..",
        "...obbttbdddo...",
        "...oobdddddoo...",
        ".....oooooo.....",
        "................",
        "................"]),
    "glimmhaut": ({"o": "#0e1a2e", "d": "#1e2e4e", "m": "#2a3e66", "g": "#7ae8ff", "w": "#e0fcff"}, [
        "................",
        "...........ooo..",
        ".........oommgo.",
        "........ommgwmo.",
        ".......ommmgmo..",
        "......ommgmmo...",
        ".....ommmmdo....",
        "....omgmmdo.....",
        "...omgwmdo......",
        "...ommgddo......",
        "..ommmddo.......",
        "..omgddo........",
        ".ommddo.........",
        ".oddoo..........",
        "..oo............",
        "................"]),
    "wolkenhaut": ({"o": "#5a6a7e", "w": "#f4f8fc", "g": "#dce4ee", "s": "#b4c2d2", "b": "#8e9eb2"}, [
        "................",
        "................",
        "...oooo.........",
        "..owwwwoo.......",
        "..owwgwwwoooo...",
        ".owwwwggwwwwoo..",
        ".owgwwwwgwwgwwo.",
        ".owwggwwwwwggso.",
        "..owwwgswwwwsso.",
        "..owwwwsswwssbo.",
        "...osswwssssbo..",
        "...ossssssbbo...",
        "....obbssbbo....",
        ".....oobbbo.....",
        ".......ooo......",
        "................"]),
    "falkenei": ({"o": "#4a2a1a", "a": "#d8b89a", "h": "#f0dcc4", "b": "#b8906c", "s": "#7a3e22"}, [
        "................",
        "................",
        "......oooo......",
        ".....ohhaao.....",
        "....ohhaasao....",
        "...ohhaaaaaao...",
        "...ohasaaaaao...",
        "..ohaaaaasaaao..",
        "..oaaaaaaaaabo..",
        "..oasaaaaasabo..",
        "..oaaaaaaaaabo..",
        "...obaaasaabo...",
        "...obbaaaabbo...",
        "....obbbbbbo....",
        ".....oooooo.....",
        "................"]),
    "reiflaterne": ({"o": "#2a3440", "i": "#6a7a8a", "c": "#b8e4ff", "w": "#f4fcff"}, [
        "................",
        "......oooo......",
        "......o..o......",
        ".....oiiiio.....",
        "....oiiiiiio....",
        ".....oiiiio.....",
        "....oiiiiiio....",
        "....oiccccio....",
        "....oicwwcio....",
        "....oicwwcio....",
        "....oiccccio....",
        "....oiiiiiio....",
        ".....oooooo.....",
        "................",
        "................",
        "................",
    ]),
    # Welle 3d: seltene Arten der Tiefen Fremde
    "goldhornspaene": ({"o": "#6a4a10", "h": "#fff0a0", "g": "#f0c040", "d": "#b8861c"}, [
        "................",
        "................",
        "...oo...........",
        "..ohho......oo..",
        "..ohgo.....ohho.",
        "...ogo....ohggo.",
        "...ogdo...ogo...",
        "....ogdo...ogo..",
        ".....ogo...ogdo.",
        "..oo..ogo...odo.",
        ".ohho..odo..oo..",
        ".ohggo..oo......",
        "..oggdo.........",
        "...oddo.........",
        "....oo..........",
        "................"]),
    "morchelsporen": ({"o": "#4a3a20", "h": "#e8d8a8", "c": "#c8a868", "p": "#7a5a30", "w": "#f0ead8", "s": "#6ab83a"}, [
        "................",
        ".s......oo....s.",
        ".......ohco.....",
        "......ohcpco..s.",
        ".....ocpcpcpo...",
        ".....ohcpcpco...",
        "..s..opcpcpco...",
        ".....ocpcpcpo..s",
        ".....ohcpcpco...",
        "......ocpcpo....",
        ".......owwo.....",
        ".s.....owwo.....",
        ".......owwo..s..",
        "......owwwwo....",
        "......oooooo....",
        "................"]),
    "tiefenperle": ({"o": "#0a0e24", "n": "#6a7ae8", "w": "#e8f0ff", "m": "#2a3488", "d": "#1a2060", "k": "#121638"}, [
        "................",
        "................",
        "................",
        "......oooo......",
        "....oonnmmoo....",
        "...onwnmmmmdo...",
        "...onnmmmmmdo...",
        "..onnmmmmmmddo..",
        "..ommmmmmmmddo..",
        "..ommmmmmmdddo..",
        "..ommmmmmdddko..",
        "...ommmmdddko...",
        "...oodddddkoo...",
        ".....oooooo.....",
        "................",
        "................"]),
    "quallenkrone": ({"o": "#1a1a4a", "w": "#e8eeff", "b": "#8a9ae8", "g": "#d8f0ff", "d": "#5a6ac8", "t": "#a8b8ff"}, [
        "................",
        "...o...oo...o...",
        "..owo.owwo.owo..",
        "..owo.owbo.obo..",
        "..owbooobboobo..",
        "..owbbbbbbbbbo..",
        "..obgbbgbbgbbo..",
        "..obbbbbbbbbdo..",
        "..oddddddddddo..",
        "...otto.ot.oto..",
        "...oto.oto.oto..",
        "....ot.ot..ot...",
        "....oto.oto.o...",
        ".....o...o......",
        "................",
        "................"]),
    "weissfalkenei": ({"o": "#5a5a62", "a": "#ecece8", "h": "#ffffff", "b": "#c8c8cc", "s": "#8a8a96"}, [
        "................",
        "................",
        "......oooo......",
        ".....ohhaao.....",
        "....ohhaasao....",
        "...ohhaaaaaao...",
        "...ohasaaaaao...",
        "..ohaaaaasaaao..",
        "..oaaaaaaaaabo..",
        "..oasaaaaasabo..",
        "..oaaaaaaaaabo..",
        "...obaaasaabo...",
        "...obbaaaabbo...",
        "....obbbbbbo....",
        ".....oooooo.....",
        "................"]),
}

BLOECKE = {
    "knochenhort_oben": ({"e": "#5a4a35", "f": "#4a3c2a", "k": "#e0d8c0", "s": "#a89e82", "z": "#6e5236", "y": "#8a6a44"}, [
        "eeeezzeeeeeekkse",
        "efeeezyeeeekkse.",
        "eekkeezzeeksseee",
        "ekkkseezeeeeeeee",
        "eeksseeezyeefeee",
        "eeeeeeeeezzeeeee",
        "eezzeefeeeezeekk",
        "eeyzzeeeeeeeekks",
        "eeeeyzeekkkseess",
        "efeeeeekkkkssee.",
        "eeeeeeeesseeeeee",
        "ekkeeeeeeeezzeee",
        "eksseeeffeeyzzee",
        "eeseezeeeeeeeyze",
        "eeeeezzyeeeeeeee",
        "eeeeeeezeeekkeee"]),
    "knochenhort_seite": ({"e": "#5a4a35", "f": "#4a3c2a", "k": "#e0d8c0", "s": "#a89e82", "z": "#6e5236", "y": "#8a6a44", ".": None}, [
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "....kk...zy.....",
        ".kksskzzyzz.kks.",
        "eeeeeeeeeeeeeeee",
        "eeyzeeeekkseeefe",
        "efeeeezzeeeeyzee",
        "ffffffffffffffff"]),
    "glimmsporen": ({"o": "#1e3c78", "b": "#3a78c8", "h": "#7ac0ff", "w": "#d8f4ff", "s": "#5a4a38"}, [
        "................",
        "................",
        "................",
        "......w.........",
        "..h.......w..h..",
        "........h.......",
        "....w.........w.",
        ".h.....h..w.....",
        "......ohho......",
        "...ohwo.ohhbo...",
        "..ohhbbohwbbo...",
        "..obbbbbbbbbbo..",
        ".ohwbbohhbbwbbo.",
        ".obbbbbbbbbbbbo.",
        "sssssssssssssss.",
        "................"]),
    "strohwaechterkopf_seite": ({"a": "#c8ac7a", "b": "#b89c6a", "c": "#a88c5a", "n": "#7a5a38"}, [
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaanaaaaaaaaa",
        "aaaaaaanaaaaaaaa",
        "aaaaaanaaaaaaaaa",
        "aaaaaaanaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "bbbbbbbbbbbbbbbb",
        "bbbbbbbbbbbbbbbb",
        "bbbbbbbbbbbbbbbb",
        "bbbbbbbbbbbbbbbb",
        "cccccccccccccccc"]),
    "strohwaechterkopf_gesicht": ({"a": "#c8ac7a", "b": "#b89c6a", "c": "#a88c5a", "n": "#5a4028", "e": "#ff9a2a", "f": "#ffd070"}, [
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaneeaaaaeenaaa",
        "aaaneffaaffenaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaanananananaaa",
        "aaaaanananananaa",
        "bbbbbbbbbbbbbbbb",
        "bbbbbbbbbbbbbbbb",
        "bbbbbbbbbbbbbbbb",
        "bbbbbbbbbbbbbbbb",
        "cccccccccccccccc"]),
    # Vogelscheuche: Hemd aus Leinen mit Flicken und Hut aus Filz, flaechig ohne Rauschen
    "vogelscheuche_hemd": ({"a": "#5b6f86", "b": "#4c5e73", "c": "#3e4d5f", "p": "#a5733f", "q": "#8a5d31", "n": "#d8c9a0"}, [
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaapppppa",
        "aaaaaaaaaapqqqpa",
        "aaaaaaaaaanppppa",
        "aaaaaaaaaapppnpa",
        "bbbbbbbbbbbbbbbb",
        "aaaaaaaaaaaaaaaa",
        "aanaanaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "bbbbbbbbbbbbbbbb",
        "bbbbbbbbbbbbbbbb",
        "cccccccccccccccc"]),
    "vogelscheuche_hut": ({"a": "#6b4a2e", "b": "#5a3d25", "c": "#47301d", "r": "#9a3b2f"}, [
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "bbbbbbbbbbbbbbbb",
        "rrrrrrrrrrrrrrrr",
        "rrrrrrrrrrrrrrrr",
        "cccccccccccccccc",
        "bbbbbbbbbbbbbbbb",
        "bbbbbbbbbbbbbbbb",
        "bbbbbbbbbbbbbbbb",
        "cccccccccccccccc"]),
    "glutglas_block": ({"g": "#c8dce4", "h": "#f4fbff", "w": "#f0dcc0", "f": "#ffe8b0", "o": "#7a9aa8", "r": "#ff8a2a", "y": "#ffd060", "d": "#e86a1a", "c": "#8a6a40", "k": "#6a4e2e"}, [
        "ggggckccgggggggg",
        "ggggcckcgggggggg",
        "gggggggggggggggg",
        "gggggggggggggggg",
        "gggggooooooggggg",
        "gggggohwwgoryggg",
        "gggggohwfwoyfggg",
        "gggggohwwwofyggg",
        "gggggogwwgoyrggg",
        "gggggoggwgoggggg",
        "gggggoggggoggggg",
        "gggggooooooggggg",
        "gggggoggggoggggg",
        "gggggoggggoggggg",
        "gggggoggggoggggg",
        "gggggooooooggggg"
    ]),
    "lichtgelee_block": ({"a": "#8ad8e8", "e": "#5ab8d0", "h": "#d8f8ff", "d": "#4aa0b8", "c": "#f0fcff", "k": "#b8f0ff"}, [
        "aaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaa",
        "aaaaeeeeeeeeaaaa",
        "aaaaehhaaaaeaaaa",
        "aaaaehaaaaaeaaaa",
        "aaaaeaaaaaaeaaaa",
        "aaaaeaaaaaaeaaaa",
        "aaaaeaaaaaaeaaaa",
        "aaaaeaaaaaaeaaaa",
        "aaaaeeeeeeeeaaaa",
        "aaaaeeeeeeeeaaaa",
        "kckaehaaaaaeaaaa",
        "cccaeaaaaaaeaaaa",
        "kckaeaaaaaaeaaaa",
        "aaaaeaaaaaaeaaaa",
        "aaaaddddddddaaaa"
    ]),
    "fossilsplitter": ({"a": "#e0d8c0", "b": "#c8bea2", "c": "#a89e82", "d": "#7a6e58", "s": "#8a7a5a"}, [
        "................",
        "................",
        "...dd...........",
        "..dabd....dd....",
        "..dabbd..dabd...",
        "...dabbddabd....",
        "....dabbabd.....",
        ".....dabbd......",
        "....dabbabd.....",
        "...dabd.dabd....",
        "..dabd...dabd...",
        "..dbd.....dbd...",
        "...d.......d....",
        "..........s.....",
        ".....s..........",
        "................"]),
    "reiflaterne": ({"o": "#2a3440", "i": "#6a7a8a", "c": "#b8e4ff", "w": "#f4fcff", ".": None}, [
        "iiii............",
        "iiii.......ooo..",
        "oooooo.....o.o..",
        "icccci..........",
        "icwwci..........",
        "icwwci..........",
        "icccci..........",
        "icccci..........",
        "oooooo..........",
        "iiiiii..........",
        "iooooi..........",
        "ioiioi..........",
        "ioiioi..........",
        "iooooi..........",
        "iiiiii..........",
        "................",
    ]),
    "hainbluete": ({"g": "#3a6a2a", "l": "#5a8a3a", "p": "#e890b8", "h": "#ffd0e8", "y": "#f8e070", ".": None}, [
        "................",
        "................",
        ".....pp..pp.....",
        "....phhppphp....",
        "....ppyyhpp.....",
        ".....phyypp.....",
        "......pppp..pp..",
        "..pp...gl..phhp.",
        ".phhp..g...ppyp.",
        ".ppyp..gl...ppl.",
        "..ppl..g....lg..",
        "....lg.g...lg...",
        ".....lgg..lg....",
        "......lggg......",
        ".......gg.......",
        ".......gg.......",
    ]),
}


def _nest_raster(seite):
    """Falkennest: oben ein Ring aus schraeg gelegten Zweigen um eine dunkle Mulde mit zwei Daunenbueschen, an der Seite
    waagerechte Zweiglagen. Regelmaessige Striche statt Einzelpixeln (kein Krisseln)."""
    zeilen = []
    for y in range(16):
        z = ""
        for x in range(16):
            if seite:
                if y % 3 == 0:
                    z += "b" if (x + y) % 7 else "a"
                elif y % 3 == 1:
                    z += "c" if (x + 2 * y) % 6 < 3 else "a"
                else:
                    z += "a"
                continue
            rand = min(x, y, 15 - x, 15 - y)
            if rand < 3:
                k = (x + y) % 5 if (x < 3 or x > 12) == (y < 3 or y > 12) or rand == min(y, 15 - y) else (x - y) % 5
                z += "c" if k == 0 else ("b" if k == 1 else "a")
            elif rand == 3:
                z += "b"
            else:
                z += "d"
        zeilen.append(z)
    for x, y in ((6, 6), (7, 6), (6, 7), (9, 9), (10, 9), (9, 10)):
        if not seite:
            zeilen[y] = zeilen[y][:x] + "f" + zeilen[y][x + 1:]
    return zeilen


def _ei_raster(stufe):
    """Falkenei-Block: Schale mit Lichtkante oben links, wenigen Sprenkeln und Rissen je Brutstufe. Genutzt wird nur die
    Mitte (x 5-11, y 4-12, siehe UVs im Modell)."""
    sprenkel = {(6, 8), (7, 8), (9, 6), (10, 10), (9, 10), (6, 11), (10, 5)}
    risse = [set(), {(8, 4), (8, 5), (9, 6), (9, 7)}, {(8, 4), (8, 5), (9, 6), (9, 7), (8, 8), (7, 9), (10, 6), (11, 6), (7, 5)}][stufe]
    zeilen = []
    for y in range(16):
        z = ""
        for x in range(16):
            t = (x - 5) + (y - 4)
            if (x, y) in risse:
                z += "k"
            elif (x, y) in sprenkel:
                z += "s"
            elif t <= 2:
                z += "h"
            elif t >= 10:
                z += "b"
            else:
                z += "a"
        zeilen.append(z)
    return zeilen


_NEST = {"a": "#7a5a3a", "b": "#5a4028", "c": "#9a7a52", "d": "#3e2e1e", "f": "#e8e0d0"}
_EI = {"a": "#d8b89a", "h": "#ecd6be", "b": "#b8906c", "s": "#7a3e22", "k": "#3a2010"}
BLOECKE["falkennest_oben"] = (_NEST, _nest_raster(False))
BLOECKE["falkennest_seite"] = (_NEST, _nest_raster(True))
for _stufe in range(3):
    BLOECKE["falkenei_" + str(_stufe)] = (_EI, _ei_raster(_stufe))
# Weissfalken-Ei: weisse Schale, graue Sprenkel
_EI_WEISS = {"a": "#ecece8", "h": "#ffffff", "b": "#c4c4ca", "s": "#8a8a96", "k": "#4a4a54"}
for _stufe in range(3):
    BLOECKE["weissfalkenei_" + str(_stufe)] = (_EI_WEISS, _ei_raster(_stufe))


def _perlmutt_raster():
    """Perlmutt: wellige Schichten in hellen Rosa-, Blau- und Cremetoenen, ruhig und ohne Einzelpixel."""
    zeilen = []
    for y in range(16):
        z = ""
        for x in range(16):
            welle = round(1.6 * math.sin(x / 2.6 + y * 0.35))
            z += "abcde"[((y + welle) // 2) % 5]
        zeilen.append(z)
    return zeilen


BLOECKE["perlmutt"] = ({"a": "#f2eae6", "b": "#e6dcea", "c": "#dae6ee", "d": "#ece2d2", "e": "#e0d6e8"}, _perlmutt_raster())


# ---------------------------------------------------------------- Welle 4a: Das Unbekannte, Landwesen

ITEMS["riesenknochen"] = ({"o": "#4a4030", "b": "#d8ccae", "h": "#f0e8d4", "d": "#b0a280"}, [
    "................",
    "...........oo...",
    "..........ohho..",
    "........oohhhdo.",
    ".......ohhhhddo.",
    "........ohhddo..",
    ".......ohhdo....",
    "......ohhdo.....",
    ".....ohhdo......",
    "....ohhdo.......",
    "..oohhddo.......",
    ".ohhhhddo.......",
    ".ohhddoo........",
    "..oddo..........",
    "...oo...........",
    "................"])
ITEMS["firnpelz"] = ({"o": "#5a646c", "b": "#e8eef2", "h": "#ffffff", "a": "#c4d0d8"}, ITEMS["baerenfell"][1])

# Welle 4b
ITEMS["wandlerhaut"] = ({"o": "#16121a", "b": "#4a4250", "h": "#625870", "d": "#383040", "w": "#e4dcd2", "k": "#1e1a20"}, [
    "................",
    "...oo......oo...",
    "..ohbo....obho..",
    "..obbboooobbdo..",
    "...obhhbbwwbdo..",
    "...ohhbbwwwbdo..",
    "..obhbbbbwbbddo.",
    "..obbbkkbbbbddo.",
    "..obbkkkbbhbddo.",
    "..obbbkbbbbbddo.",
    "...obbbbbwbddo..",
    "...obbbbwwbddo..",
    "..obddbbbbbddo..",
    "..odo.oooo.odo..",
    "...o........o...",
    "................"])
ITEMS["frostseide"] = ({"o": "#3a5a78", "d": "#8ab8dc", "m": "#c4e2f6", "l": "#eef8ff", "w": "#ffffff"}, [
    "................",
    "................",
    ".....oooooo.....",
    "....omllmlmo....",
    "...omlddlmldo...",
    "..omlddlmlddmo..",
    "..olddlmlddmlo..",
    "..oddlmlddmldo..",
    "..odlmlddmlddo..",
    "..olmlddmlddmo..",
    "..omlddmlddmdo..",
    "...oddmlddmdo...",
    "....oddmddddo...",
    ".....ooooooolww.",
    "............o..w",
    "................"])
ITEMS["schattenessenz"] = ({"o": "#0a080e", "d": "#1e1828", "m": "#3a2a5a", "v": "#7a4ac0", "l": "#c8a8ff", "w": "#f4ecff"}, [
    "................",
    "........o.......",
    ".......odo......",
    "......odmo...o..",
    ".....odmmo..odo.",
    "....odmvmdooddo.",
    "...odmvlvmdmdo..",
    "...odvlwlvmmdo..",
    "..odmvlwlvmdo...",
    "..odmvvlvvmdo...",
    "..oddmvvvmddo...",
    "...oddmmmmdo....",
    "....oddddoo.....",
    ".....oooo.......",
    "................",
    "................"])
ITEMS["kristallsplitter"] = ({"o": "#2a1e3a", "v": "#a47ad8", "l": "#e0c8ff", "d": "#6a4a9a", "t": "#6ac8d0", "u": "#c8f4f8", "s": "#3a8890"}, [
    "................",
    ".........o......",
    "........olo.....",
    "...o....olvo....",
    "..ouo...olvo....",
    "..outo..ovvdo...",
    "..outso.ovvdo...",
    "..otts.olvvdo...",
    "...otso.olvdo.o.",
    "...otsoolvvdoolo",
    "....oso.ovvdoovo",
    "....oo.olvdooodo",
    "......olvvddo.o.",
    ".....ooooooooo..",
    "................",
    "................"])


# Sturmschwinge: grosse, sturmgraue Feder mit hellen Baendern, hell aufleuchtender Vorderkante und goldenem Kiel
ITEMS["sturmschwingenfeder"] = ({"o": "#14181f", "d": "#2a3240", "m": "#46505e", "b": "#7a8696", "w": "#e8eef8", "q": "#d8c890", "s": "#c8a84a"}, [
    "............ooo.",
    ".........ooowqqo",
    "........owwbqqo.",
    ".......owmmqqbo.",
    "......owbbqqdbo.",
    ".....owmmqqddo..",
    "....owmmqqbbdo..",
    "...owbbqqddbo...",
    "...owmbqddddo...",
    "...ommqbbddo....",
    "..owbqddbbo.....",
    "..owqbddoo......",
    "..osdboo........",
    ".osooo..........",
    "oso.............",
    ".o.............."])

# Prachtlaeufer: tuerkise Schwungfeder mit rostrotem Grund und hellem Kiel
ITEMS["prachtfeder"] = ({"o": "#0e2a2c", "d": "#14706e", "m": "#22a8a0", "b": "#5ed8cc", "w": "#d8fff6", "r": "#b0482a", "s": "#6a2a1a", "k": "#f0e8d8"}, [
    "............ooo.",
    "..........oobbwo",
    ".........obbmmbo",
    "........obmmkddo",
    ".......obmmkddo.",
    "......obmmkddo..",
    ".....obmmkddmo..",
    "....obmmkddmo...",
    "....obmkddmo....",
    "...ormmkdddo....",
    "...orrkrddo.....",
    "..orrkrrso......",
    "..orksrso.......",
    ".oskooo.........",
    "oko.............",
    ".o.............."])

# Schaefchenwolke, geschoren: ein Bausch Wolke
ITEMS["wolkenflaum"] = ({"o": "#7d90a8", "w": "#f8fbfe", "g": "#e0e9f2", "s": "#b9c8d9"}, [
    "................",
    "................",
    "......ooo.......",
    ".....owwwoo.....",
    "...ooowwwwwo....",
    "..owwwwwwwwwo...",
    ".owwwwgwwwwwoo..",
    ".owwwgwwwwgwwwo.",
    ".owwwwwwwwwgwwo.",
    ".ogwwwwgwwwwwgo.",
    "..ogggwwwggwggo.",
    "..ossggggsggsso.",
    "...oossssossoo..",
    ".....oooo.oo....",
    "................",
    "................"])

# Wolkenwal: duftender, wolkiger Ambraklumpen
ITEMS["himmelsambra"] = ({"o": "#4a5570", "a": "#8fa2c4", "h": "#c3d0e6", "w": "#f3f6fb", "d": "#6c7d9f", "g": "#e8cf9a"}, [
    "................",
    "................",
    "................",
    ".....oooo.......",
    "....ohhhhoo.....",
    "...ohwwhhhhoo...",
    "..ohwwhhaahhho..",
    "..ohhhaaaaahao..",
    ".oahhaagaaaaado.",
    ".oaaaagggaaaado.",
    ".oaaaaagaaaaddo.",
    "..odaaaaaagddo..",
    "..oddaaaaddddo..",
    "...ooddddddoo...",
    ".....oooooo.....",
    "................"])

# Sternenrochen, beruehrt: nachtblaue Schuppe mit Sternfunken
ITEMS["sternenschuppe"] = ({"o": "#0a0e26", "n": "#1a2458", "m": "#2a3a8a", "h": "#5a6ac8", "w": "#f4f0d8", "g": "#e8d070"}, [
    "................",
    "......oooo......",
    "....oohhhhoo....",
    "...ohhmmmmhho...",
    "..ohmmmwmmmmho..",
    "..ohmmwwwmmmho..",
    ".ohmmmmwmmnmmho.",
    ".ohmmmmmmmnnmho.",
    ".ommmnnmmmgnmmo.",
    ".onmmnnnmmmmnno.",
    "..onnnnnnwnnno..",
    "..onnmnnnnnnno..",
    "...onnnnnnnno...",
    "....oonnnnoo....",
    "......oooo......",
    "................"])

# Sternenrochen, erlegt: ein Stueck nachtblauer Flughaut voller Sterne
ITEMS["sternenhaut"] = ({"o": "#060a1c", "n": "#141c48", "m": "#22307a", "h": "#4a5ab8", "w": "#f4f0d8", "g": "#e8d070", "s": "#9aa8f0"}, [
    "................",
    ".oo.............",
    ".ohoo......ooo..",
    ".ohmmoo..oohho..",
    "..ohmwmmoommhho.",
    "..onmmmmmmgmmho.",
    "..onnmsmmmmmmho.",
    "...onnmmmwmnmho.",
    "...onmmgmmmnno..",
    "....onnmmmsnno..",
    "...onnwnnmmnno..",
    "..onnnnnnnnno...",
    "..onnmnnoono....",
    "...ooonno.oo....",
    "......oo........",
    "................"])


def _prisma_raster():
    """Prismenkristall: klare, schraeg gebrochene Facetten, durch die ein Regenbogen laeuft."""
    zeilen = []
    for y in range(16):
        z = ""
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                z += "k"
            elif (x + y) % 8 == 0 or (x - y) % 11 == 0:
                z += "w"
            else:
                z += "rogtbv"[((x + 2 * y) // 5) % 6]
        zeilen.append(z)
    return zeilen


BLOECKE["prismenkristall"] = ({"k": "#b8c8d8", "w": "#ffffff", "r": "#eebccc", "o": "#f2d4aa", "g": "#ececb0",
                               "t": "#bce8c6", "b": "#b8d8f2", "v": "#d4c0ee"}, _prisma_raster())


def _knochen_seite():
    """Riesenknochenblock, Seite: senkrechte Knochenfasern mit Rillen, dunkler Rand oben und unten (wie der Knochenblock)."""
    zeilen = []
    for y in range(16):
        z = ""
        for x in range(16):
            if y in (0, 15):
                z += "d"
            elif x in (3, 8, 13) or (x == 11 and 5 <= y <= 9):
                z += "b"
            elif x in (4, 9, 14):
                z += "c"
            else:
                z += "a"
        zeilen.append(z)
    return zeilen


def _knochen_oben():
    """Riesenknochenblock, Stirnseite: Ringe um ein dunkleres Mark."""
    zeilen = []
    for y in range(16):
        z = ""
        for x in range(16):
            r = max(abs(x - 7.5), abs(y - 7.5))
            z += "d" if r > 7 else "c" if r > 6 else "a" if r > 4 else "b" if r > 3 else "e"
        zeilen.append(z)
    return zeilen


_KNOCHEN = {"a": "#e0d6bc", "b": "#c8bc9c", "c": "#ece4cc", "d": "#b4a888", "e": "#a8987a"}
BLOECKE["riesenknochenblock_seite"] = (_KNOCHEN, _knochen_seite())
BLOECKE["riesenknochenblock_oben"] = (_KNOCHEN, _knochen_oben())


def quader(von, bis, tex, uv=None, vorne=None, oben=None, uv_oben=None):
    """Element mit allen sechs Seiten. vorne (Norden) und oben duerfen eine eigene Textur haben.

    Teile oberhalb von y=16 brauchen ausdrueckliche UVs, sonst rechnet Minecraft negative Koordinaten aus.
    """
    flaechen = {}
    for f in ("north", "south", "east", "west", "up", "down"):
        textur = tex
        if f == "north" and vorne:
            textur = vorne
        if f in ("up", "down") and oben:
            textur = oben
        eintrag = {"texture": textur}
        if f in ("up", "down") and uv_oben:
            eintrag["uv"] = uv_oben
        elif uv:
            eintrag["uv"] = uv
        flaechen[f] = eintrag
    return {"from": von, "to": bis, "faces": flaechen}


def vogelscheuche_modell():
    """Knapp zwei Bloecke hoch, Gesicht nach Norden; der Blockzustand dreht sie in Blickrichtung."""
    return {
        "parent": "minecraft:block/block",
        "ambientocclusion": False,
        "textures": {"particle": "minecraft:block/hay_block_side", "holz": "minecraft:block/stripped_oak_log",
                     "stroh": "minecraft:block/hay_block_side", "strohoben": "minecraft:block/hay_block_top",
                     "hemd": "fremde:block/vogelscheuche_hemd", "hut": "fremde:block/vogelscheuche_hut",
                     "kuerbis": "minecraft:block/pumpkin_side", "gesicht": "minecraft:block/carved_pumpkin",
                     "kuerbisoben": "minecraft:block/pumpkin_top"},
        "elements": [
            quader([7, 0, 7], [9, 20, 9], "#holz", uv=[7, 0, 9, 16], uv_oben=[7, 7, 9, 9]),
            quader([0, 15, 7], [16, 17, 9], "#holz", uv=[0, 7, 16, 9], uv_oben=[0, 7, 16, 9]),
            quader([4, 9, 6], [12, 19, 10], "#hemd", uv=[4, 3, 12, 13], uv_oben=[4, 0, 12, 4]),
            quader([4.5, 7, 6.5], [11.5, 9, 9.5], "#stroh", uv=[4, 7, 11, 9]),
            quader([0, 13, 7.5], [2, 15, 8.5], "#stroh", uv=[0, 0, 2, 2]),
            quader([14, 13, 7.5], [16, 15, 8.5], "#stroh", uv=[0, 0, 2, 2]),
            quader([4.5, 19, 4.5], [11.5, 26, 11.5], "#kuerbis", uv=[0, 0, 16, 16], vorne="#gesicht", oben="#kuerbisoben"),
            quader([3, 26, 3], [13, 27, 13], "#hut", uv=[3, 12, 13, 13], uv_oben=[3, 0, 13, 8]),
            quader([5, 27, 5], [11, 31, 11], "#hut", uv=[5, 7, 11, 13], uv_oben=[5, 0, 11, 6]),
        ]}


# Effektsymbole (18 x 18 im Spiel): 16er-Raster mittig, mit optionalem roten Schraegstrich
EFFEKTE = {
    "tiefensegen": ({"o": "#141a44", "w": "#e8f0ff", "s": "#8a9ae8", "d": "#4a5ab8", "t": "#b8c8ff"}, [
        "................",
        ".....oooooo.....",
        "...oowwwsssoo...",
        "..owwssssssddo..",
        ".owwsssssssssdo.",
        ".owssssssssssdo.",
        ".oddddddddddddo.",
        "..oo.ot.ot.ooo..",
        "....ot..ot.ot...",
        "....ot.ot..ot...",
        "...ot..ot...ot..",
        "...ot...ot..ot..",
        "...o....ot...o..",
        "........o.......",
        "................",
        "................"], False),
    "mondsegen": ({"o": "#2a3448", "w": "#eef4ff", "s": "#b8c8e8", "d": "#7a90c0"}, [
        "................",
        ".....ooooo......",
        "...oowwssoo.....",
        "..owwsso..wsw...",
        ".owwso.....w....",
        ".owso......w....",
        "owwso...........",
        "owsdo...........",
        "owsdo...........",
        "owwso...........",
        ".owsdo..........",
        ".owwsdo.........",
        "..owwssdo.......",
        "...oowssddoo....",
        ".....oooooo.....",
        "................"], False),
    "unbemerkt": ({"o": "#1e3a2c", "l": "#d0ecdc", "m": "#9cc8b0", "d": "#5e8e74"}, [
        "................",
        "................",
        "................",
        "....oooooooo....",
        "..oolllllllloo..",
        ".ollllllllllllo.",
        "ollmmmmmmmmmmllo",
        "ommmmmmmmmmmmmmo",
        ".odmmmmmmmmmmdo.",
        "..oddddddddddo..",
        "...oooooooooo...",
        "..o..o....o..o..",
        ".o...o....o...o.",
        "................",
        "................",
        "................"], False),
    "busslast": ({"o": "#17151b", "b": "#3c3844", "h": "#5c5668", "d": "#2a2730", "g": "#c8962a", "p": "#8f8378"}, [
        "................",
        "......oooo......",
        "....oohhhbo.....",
        "...ohhbbbbboo...",
        "..ohbbbbbbbddo..",
        "..obbbgbbbbbdo..",
        ".ohbbggbbbbbddo.",
        ".obbbbgggbbbbdo.",
        ".obbdbbbggbbddo.",
        ".obbbbbbbgggddo.",
        "..obbbdbbbbdgo..",
        "..oddbbbddddo...",
        "...pp......pp...",
        "....pppppppp....",
        ".....pppppp.....",
        "................"], False),
    "unterkuehlung": ({"o": "#1e3a5c", "w": "#eef8ff", "b": "#8ac8f0", "d": "#4a8ac0"}, [
        "......ooo.......",
        ".....oowoo......",
        ".....owwwo......",
        "...oooowoooo....",
        "...owoowoowo....",
        ".oooowobowoooo..",
        "oowooobbbooowoo.",
        "owwwwbbdbbwwwwo.",
        "oowooobbbooowoo.",
        ".oooowobowoooo..",
        "...owoowoowo....",
        "...oooowoooo....",
        ".....owwwo......",
        ".....oowoo......",
        "......ooo.......",
        "................"], False),
    "benebelt": ({"o": "#3a3428", "c": "#d8d0bc", "s": "#a89c80", "d": "#7a705a"}, [
        "................",
        "................",
        "................",
        ".....oooo.......",
        "...ooccsso.oo...",
        "..occcsssoocco..",
        ".occcccsssccsso.",
        ".occcsssssssddo.",
        "..ossssssddddo..",
        "...oooddddooo...",
        "......ooo.......",
        "................",
        "..s....s....s...",
        "....s.....s.....",
        ".......s........",
        "................"], False),
    "flugbann": ({"o": "#2a2e34", "w": "#eef0f2", "g": "#b8bec6", "s": "#6a7078"}, [
        "................",
        "...........ooo..",
        "..........owwgo.",
        ".........owwggo.",
        "........owwggo..",
        ".......owwggo...",
        "......owwggo....",
        ".....owwggo.....",
        "....owwggo......",
        "...owwggo.......",
        "..owwggo........",
        "..owggo.........",
        ".owgo...........",
        ".oso............",
        "oso.............",
        "so.............."], True),
    "himmelssegen": ({"o": "#141a3a", "n": "#2a3a8a", "m": "#4a5ab8", "h": "#8a9ae8", "w": "#f4f0d8", "g": "#e8d070"}, [
        "................",
        "..w.............",
        ".www.......g....",
        "..w.............",
        "......oooo......",
        "....oonnmmoo....",
        "..oonnnmmhhmoo..",
        ".onnnnmmhhhmmno.",
        "onnnmmmhhmmmnnno",
        ".ooonnmmmmnnooo.",
        "....oonnnnoo....",
        "......onno......",
        ".......oo.......",
        ".......on.......",
        "..g.....o...w...",
        "................"], False),
}


def male(palette, raster):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, zeile in enumerate(raster):
        assert len(zeile) == 16, (zeile, len(zeile))
        for x, c in enumerate(zeile):
            if c == "." or palette.get(c) is None:
                continue
            px[x, y] = hexf(palette[c])
    return img


def _hell(c):
    return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]


def _faktor(c, f):
    return tuple(max(0, min(255, round(v * f))) for v in c[:3]) + (c[3],)


def vanilla_umriss(img, raster, umriss=0.45, licht=1.12, schatten=0.86):
    """Item-Feinschliff wie bei Vanilla (Stilpruefung 2026-12-15):
    - Umriss ('o') nicht fast schwarz, sondern im dunklen Ton der angrenzenden Farbe (etwa 45 % Helligkeit).
    - Hauptmaterialien (mind. 15 % der Flaeche) bekommen innen am Rand Licht von links oben und Schatten rechts unten.
    Kleine Details (Augen, Glanzpunkte, Partikel) bleiben unveraendert."""
    alt = img.load()
    neu = img.copy()
    px = neu.load()

    def offen(x, y):
        return not (0 <= x < 16 and 0 <= y < 16) or raster[y][x] == "."

    def ist_rand(x, y):
        return offen(x, y) or raster[y][x] == "o"

    # 1) Umriss: haeufigste Nicht-Umriss-Farbe der Nachbarn (erst 4er, dann 8er, sonst naechste per Suche)
    for y in range(16):
        for x in range(16):
            if raster[y][x] != "o":
                continue
            quelle = None
            for nachbarn in (((1, 0), (-1, 0), (0, 1), (0, -1)), ((1, 1), (-1, 1), (1, -1), (-1, -1))):
                farben = [alt[x + dx, y + dy] for dx, dy in nachbarn
                          if not offen(x + dx, y + dy) and raster[y + dy][x + dx] != "o"]
                if farben:
                    quelle = max(set(farben), key=lambda c: (farben.count(c), _hell(c)))
                    break
            if quelle is None:
                besuch, rand = {(x, y)}, [(x, y)]
                while rand and quelle is None:
                    weiter = []
                    for (ax, ay) in rand:
                        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                            bx, by = ax + dx, ay + dy
                            if (bx, by) in besuch or offen(bx, by):
                                continue
                            besuch.add((bx, by))
                            if raster[by][bx] != "o":
                                quelle = alt[bx, by]
                                break
                            weiter.append((bx, by))
                        if quelle:
                            break
                    rand = weiter
            if quelle is None:
                continue
            # Dunkle Materialien (Kraehenfeder, Fluesterstaub) duerfen nicht im Umriss verschwinden: Mindestabstand
            f = umriss if _hell(quelle) > 60 else 0.6
            px[x, y] = _faktor(quelle, f)
    # 2) Licht und Schatten am Innenrand der Hauptmaterialien
    zaehl = {}
    for zeile in raster:
        for ch in zeile:
            if ch not in ".o":
                zaehl[ch] = zaehl.get(ch, 0) + 1
    gesamt = max(1, sum(zaehl.values()))
    haupt = {ch for ch, n in zaehl.items() if n / gesamt >= 0.15}
    for y in range(16):
        for x in range(16):
            if raster[y][x] not in haupt:
                continue
            if ist_rand(x - 1, y) or ist_rand(x, y - 1):
                px[x, y] = _faktor(alt[x, y], licht)
            elif ist_rand(x + 1, y) or ist_rand(x, y + 1):
                px[x, y] = _faktor(alt[x, y], schatten)
    return neu


def blockton(img, raster, zeichen, seed, staerke=0.06, weben=False):
    """Blockflaechen wie Vanilla (Stilpruefung 2026-12-15): schwache Tonwolken statt glatter Flaeche, damit eigene Flaechen
    neben Vanilla-Texturen (Heuballen, Kuerbis) nicht wie Pappe wirken. weben: feines 2x2-Gewebe (Sackleinen).
    Nur die Grundmaterialien in 'zeichen', Augen, Knoepfe usw. bleiben unveraendert. Bloecke haben Mipmaps,
    deshalb darf es etwas kraeftiger sein als bei Mobs."""
    import random
    rnd = random.Random(seed)
    neu = img.copy()
    px = neu.load()
    if weben:
        for y in range(16):
            for x in range(16):
                if raster[y][x] in zeichen:
                    px[x, y] = _faktor(px[x, y], 1.03 if (x // 2 + y // 2) % 2 == 0 else 0.97)
    gesetzt = set()
    for _ in range(26):
        f = 1 - staerke if rnd.random() < 0.55 else 1 + staerke
        klumpen = [(rnd.randrange(16), rnd.randrange(16))]
        for _ in range(rnd.randint(2, 5)):
            ax, ay = rnd.choice(klumpen)
            dx, dy = rnd.choice(((1, 0), (-1, 0), (0, 1), (0, -1)))
            klumpen.append(((ax + dx) % 16, (ay + dy) % 16))
        for x, y in klumpen:
            if (x, y) not in gesetzt and raster[y][x] in zeichen:
                gesetzt.add((x, y))
                px[x, y] = _faktor(px[x, y], f)
    return neu


# Bloecke, deren eigene Flaechen neben Vanilla-Texturen stehen: (Grundmaterialien, Seed, Gewebe)
BLOCKTON = {
    "strohwaechterkopf_gesicht": ("abc", 41, True),
    "strohwaechterkopf_seite": ("abc", 41, True),
    "vogelscheuche_hemd": ("abc", 43, False),
    "vogelscheuche_hut": ("abcr", 47, False),
    "glutglas_block": ("gck", 53, False),
    "lichtgelee_block": ("a", 59, False),
    "falkennest_oben": ("abd", 61, False),
    "falkennest_seite": ("abc", 61, False),
    "perlmutt": ("abcde", 67, False),
    "riesenknochenblock_seite": ("ac", 71, False),
    "riesenknochenblock_oben": ("a", 73, False),
    "prismenkristall": ("rogtbv", 79, False),
}


# ---------------------------------------------------------------- Welle 4e (Fremdfuersten)
ITEMS["dornenkrone"] = ({"o": "#1e2a12", "g": "#4a5a2c", "h": "#667a3c", "d": "#d8cca0", "e": "#a89c70", "r": "#a8283c", "s": "#d04a5c"}, [
    "................",
    "........d.......",
    "...d...dde..d...",
    "...de..dee.de...",
    ".d.de..dee.de.d.",
    ".deddeodddodeede",
    ".oeohhohhhohhoeo",
    ".ohhrrhgghhrrhgo",
    "ohgrsrrggrrsrrgo",
    "oggrrrghhgrrrggo",
    "ogggrghhhhgrgggo",
    ".oghhggrrgghhgo.",
    "..oogggrsggggo..",
    "....oooggooo....",
    ".......oo.......",
    "................"])
ITEMS["glutkern"] = ({"o": "#2a0e04", "b": "#5a2410", "r": "#c83a10", "g": "#ff7a1a", "h": "#ffb040", "w": "#fff0b0"}, [
    "................",
    "......oooo......",
    "....oobbbboo....",
    "...obbgbbbbbo...",
    "..obbghgbbgbbo..",
    "..obrggrbghgbo..",
    ".obbbrrgghhggbo.",
    ".obgbbghwwhgrbo.",
    ".obggbghwwhgbbo.",
    ".obrggghhhggbbo.",
    "..obrrrggggrbo..",
    "..obbbbrggrbbo..",
    "...obbbbrrbbo...",
    "....oobbbboo....",
    "......oooo......",
    "................"])
ITEMS["kraehenauge"] = ({"o": "#0e0e12", "f": "#2a2a2e", "a": "#5a5a62", "g": "#ff8a2a", "h": "#ffb860", "p": "#141416", "w": "#ffffff"}, [
    "................",
    "..........oo....",
    ".......oooffo...",
    ".....oofaffo....",
    "...ooffffaffo...",
    "..offooooooffo..",
    ".offoghhhggoffo.",
    ".ofoghwpphggofo.",
    ".ofogghppgggofo.",
    ".offogggggroffo.".replace("r", "g"),
    "..offooooooffo..",
    "...offaffaffo...",
    "....offfaffo....",
    ".....oofffo.....",
    ".......ooo......",
    "................"])
ITEMS["leitwolfzahn"] = ({"o": "#4a5a68", "w": "#ffffff", "h": "#f4f0e0", "b": "#dcd4bc", "d": "#b4a88c", "e": "#a8d8f4", "l": "#6a4a30"}, [
    "................",
    "..lll...........",
    ".l...l..........",
    ".l...looo.......",
    "..ll.oeeeo......",
    "....leeweeo.....",
    "....oeeeeeeo....",
    "....ohheeebbo...",
    "....ohwhhbbdo...",
    ".....ohwhhbdo...",
    ".....ohwhhbbdo..",
    "......ohwhhbdo..",
    ".......ohwhbdo..",
    "........ohhbdo..",
    ".........oobo...",
    "...........o...."])

ITEMS["nahtgarn"] = ({"o": "#3a1a20", "r": "#8a2a3a", "h": "#b84a5a", "n": "#c8ccd4", "w": "#f0f4f8"}, [
    "................",
    "............ow..",
    "...........onw..",
    "..........onn...",
    "....ooooo.on....",
    "...orrrrroo.....",
    "..orhrhrhro.....",
    "..orrrrrrro.....",
    "..orhrhrhro.....",
    "..orrrrrrro.....",
    "..orhrhrhro.....",
    "...orrrrro......",
    "....ooooo.......",
    "................",
    "................",
    "................"])

ITEMS["gliederknochen"] = ({"o": "#5a4a3a", "b": "#e2d8c4", "d": "#b8a88c", "h": "#f4ecdc"}, [
    "................",
    "................",
    "......oooo......",
    ".....obhhbo.....",
    "..ooobhbbbbooo..",
    ".obbbbbbbbbbddo.",
    ".ohbbbbbbbbbbdo.",
    "..ooobbbbbdooo..",
    "....obbbbbdo....",
    "....obdddddo....",
    "..ooobbbbbdooo..",
    ".ohbbbbbbbbbbdo.",
    ".obbbbbbbbbbddo.",
    "..ooobbbbbdooo..",
    ".....oooooo.....",
    "................"])

ITEMS["tauschhaut"] = ({"o": "#7a5a50", "s": "#d8b8a8", "h": "#ecd4c4", "d": "#b89888", "e": "#f4ece0", "p": "#3a1a2a"}, [
    "................",
    "................",
    "...oooo..ooo....",
    "..ohhhhoohhhoo..",
    "..ohssssssssso..",
    "..osseppssssdo..",
    "...osssssssdo...",
    "...ossssseppo...",
    "..osssssssssdo..",
    "..osdssssssddo..",
    "...odddsssddo...",
    "....oooddoooo...",
    ".......oo.......",
    "................",
    "................",
    "................"])

ITEMS["brutdruese"] = ({"o": "#5a2030", "p": "#c87a8a", "h": "#e8a8b4", "d": "#9a4a5a", "w": "#fce0e4"}, [
    "................",
    "................",
    "......oooo......",
    "....oophhpoo....",
    "...ophwhhpppo...",
    "...ophhhpppdo...",
    "..oppphppppddo..",
    "..opppppppdddo..",
    "..oppppppddddo..",
    "...opppppdddo...",
    "...oppddddddo...",
    "....oodddddoo...",
    "......ooooo.....",
    "................",
    "................",
    "................"])

ITEMS["schwerekern"] = ({"o": "#1a1238", "v": "#6a4ac8", "h": "#a890ff", "d": "#3a2878", "w": "#e8e0ff", "r": "#b8a8ff"}, [
    "................",
    "................",
    "......oooo......",
    "....oovhhvoo....",
    "...ovhwhvvvdo...",
    "..ovhhvvvvvddo..",
    "..orrrrvvvvddo..",
    "..ovvvvrrrrrdo..",
    "..ovvvvvvvvrro..",
    "...ovvvvvdddo...",
    "...oodddddddo...",
    "....oooooooo....",
    "................",
    "................",
    "................",
    "................"])

ITEMS["zehrfaser"] = ({"o": "#3a3834", "g": "#8a8680", "h": "#b0aca4", "l": "#d8d4c8"}, [
    "................",
    "..o.o.....o.o...",
    "..l.h.o..ol.h...",
    "...lhh.oohlh....",
    "...ohlhhhlho....",
    "....ohllhho.....",
    "....oghhhgo.....",
    "....ogghggo.....",
    "....oghhhgo.....",
    "...ohlhhhlho....",
    "..olh.hhh.hlo...",
    "..lh..h.h..hl...",
    ".l...h...h...l..",
    "o....o...o....o.",
    "................",
    "................"])

ITEMS["gelbes_tuch"] = ({"o": "#5a4410", "d": "#a8841c", "g": "#d8b030", "h": "#f0d468", "l": "#fae8a0"}, [
    "................",
    "................",
    "...oooooooooo...",
    "..ohhhhhhhhhgo..",
    "..ohllhhhhhggo..",
    "..ohhhhhhhhggo..",
    "..odggggggggdo..",
    "..ohhhhhhhhggo..",
    "..ohlhhhhhhggo..",
    "..odggggggggdo..",
    "..ohhhhhhhgggo..",
    "..ohhhhhhgggdo..",
    "..oggdgdggdgdo..",
    "...o.o.o.o.o.o..",
    "................",
    "................"])

ITEMS["chorstein"] = ({"o": "#1e3038", "d": "#4a6a76", "g": "#7a9aa6", "h": "#a8c4cc", "l": "#d8ecf0", "w": "#2a4a58"}, [
    "................",
    "................",
    ".....oooooo.....",
    "....ohhhhggo....",
    "...ohllhhgggo...",
    "..ohlhwwwwhggo..",
    "..ohhwhhhhwggo..",
    "..ohhwhwwhwgdo..",
    "..oghwhwhhwgdo..",
    "..oghwhhwwhgdo..",
    "..oggwwhhhggdo..",
    "...oggggggddo...",
    "....oggdddo.....",
    ".....oooooo.....",
    "................",
    "................"])

ITEMS["traumkern"] = ({"o": "#2a2038", "d": "#5a4a78", "g": "#8a78b0", "h": "#b8a8e0", "l": "#ece4ff", "w": "#fff8ff"}, [
    "................",
    "................",
    "......oooo......",
    "....oohhhhoo....",
    "...ohhllllhho...",
    "...ohlwwllhgo...",
    "..ohllwllhhggo..",
    "..ohhlllhhgggo..",
    "..oghhhhhgggdo..",
    "..ogghhhgggddo..",
    "...ogggggddo....",
    "...oogggddoo....",
    ".....oooooo.....",
    "................",
    "................",
    "................"])

ITEMS["stueck"] = ({"o": "#3a2a10", "d": "#9a7820", "Y": "#f0d468", "y": "#d8b030", "s": "#2a1a08", "p": "#ece4cc"}, [
    "................",
    "...ooooooooooo..",
    "..odYYYYYYYYYyo.",
    "..odyyyyyyyyyyo.",
    "..odyyyysyyyyyo.",
    "..odyyysssyyyyo.",
    "..odyyyysyysyyo.",
    "..odyyysyyyyyyo.",
    "..odyysyysyyyyo.",
    "..odyyyssyyyyyo.",
    "..odyyyyyyyyyyo.",
    "..odyyyyyyyyyyo.",
    "..odppppppppppo.",
    "...ooooooooooo..",
    "................",
    "................"])

ITEMS["einladung"] = ({"o": "#5a4410", "Y": "#f4e08c", "y": "#e0c050", "d": "#b8962c", "l": "#8a6a1c", "s": "#2a1a08", "S": "#5a3a18"}, [
    "................",
    "................",
    "................",
    ".oooooooooooooo.",
    ".oYYYYYYYYYYYYo.",
    ".oYyyyyyyyyyydo.",
    ".oYyllllllyyydo.",
    ".oYyyyyyyyyyydo.",
    ".oYyllllyyyyydo.",
    ".oYyyyyyyyssddo.",
    ".oYyyyyyyysSsdo.",
    ".oddddddddddddo.",
    ".oooooooooooooo.",
    "................",
    "................",
    "................"])

ITEMS["mantelfetzen"] = ({"o": "#5a4410", "Y": "#e8c860", "y": "#c8a030", "d": "#8a6a1c"}, [
    "................",
    "................",
    "....oooo........",
    "...oYYYYoo......",
    "..oYyyyyYYoo....",
    "..oyyyyyyyyYo...",
    "...oyyyyyyyyyo..",
    "...oyydyyyyyyo..",
    "..oyyyddyyyyo...",
    "..oyyyyyddyyo...",
    "...oyyyyyyddo...",
    "...oyo.oyyyo....",
    "....o...oyo.....",
    ".........o......",
    "................",
    "................"])

ITEMS["schrathaar"] = ({"o": "#2e2016", "a": "#5e4632", "b": "#7e6248"}, [
    "................",
    "................",
    ".......oo.......",
    "......oaao..o...",
    ".....oabao.oao..",
    "....oaabaoobao..",
    "...oaabaaoabao..",
    "...oabaaabaao...",
    "..oaabaabaao....",
    "..oabaaabaao....",
    ".oaabaabaao.....",
    ".oabaaabao......",
    ".oaaabaao.......",
    "..oaaaao........",
    "...oooo.........",
    "................"])

ITEMS["holzspaene"] = ({"o": "#6a4e2e", "a": "#e0c488", "b": "#b8945a"}, [
    "................",
    "................",
    "...oooo.........",
    "..oabbao..ooo...",
    ".oab..bao.oabo..",
    ".oa....ao.ob.ao.",
    ".oab..bao..oaao.",
    "..oabbao..oabbo.",
    "...oooo..oab.ao.",
    "....oooo.oa..ao.",
    "...oabbao.oaao..",
    "..oab..bao.oo...",
    "..oa....ao......",
    "..oab..bao......",
    "...oabbao.......",
    "....oooo........"])

ITEMS["klagtraenen"] = ({"o": "#3a3a48", "g": "#c8d8e8", "t": "#6ab0e0", "h": "#ffffff", "k": "#8a6a48"}, [
    "................",
    "......oooo......",
    "......okko......",
    "......okko......",
    ".......oo.......",
    "......ohgo......",
    "......oggo......",
    ".....oggggo.....",
    "....oghttggo....",
    "...oghttttggo...",
    "...ogtttttgto...",
    "...ogtttttttgo..",
    "...ogtttttttgo..",
    "....ogtttttgo...",
    ".....oggggoo....",
    "......oooo......"])

# Kryptiden (10-kryptiden.md): Spuren, Kreuzstumpf, Fangsack
BLOECKE["spur_gross"] = ({'o': '#3e3226', '.': None}, ['................', '..oo............', '.oooo...........', '.oooo.......oo..', '.oooo......oooo.', '..ooo......oooo.', '..oo.......oooo.', '..ooo.......ooo.', '.oooo.......oo..', '.oooo.......ooo.', '.oooo......oooo.', '..oo.......oooo.', '...........oooo.', '............oo..', '................', '................'])
BLOECKE["spur_klein"] = ({'o': '#3e3226', '.': None}, ['................', '................', '..o.............', '.ooo......o.....', '.ooo.....ooo....', '..o......ooo....', '..........o.....', '................', '.....o..........', '....ooo.....o...', '....ooo....ooo..', '.....o.....ooo..', '............o...', '................', '................', '................'])
BLOECKE["spur_pfote"] = ({'o': '#3e3226', '.': None}, ['................', '.o.o............', '................', '.ooo.......o.o..', '.ooo............', '...........ooo..', '...........ooo..', '................', '....o.o.........', '................', '....ooo.....o.o.', '....ooo.........', '............ooo.', '............ooo.', '................', '................'])
BLOECKE["kreuzstumpf_oben"] = ({'a': '#b8945f', 'c': '#9c7b4b', 'b': '#6b5132', 'x': '#3e2a16'}, ['bbbbbbbbbbbbbbbb', 'baaaaaaaaaaaaaab', 'bacccccccccccccb', 'bacaaaaaaaaaacab', 'bacaxaaaaaaaacab', 'bacxxxaaaaxaacab', 'bacaxaaaaxxxacab', 'bacaaaaaaaxaacab', 'bacaaaaxaaaaacab', 'bacaaaxxxaaaacab', 'bacaaaaxaaaaacab', 'bacaaaaaaaaaacab', 'bacccccccccccccb', 'baaaaaaaaaaaaaab', 'bbbbbbbbbbbbbbbb', 'bbbbbbbbbbbbbbbb'])
ITEMS["fangsack"] = ({'o': '#3a2a1a', 'a': '#b89a6a', 'b': '#9a7e52', 's': '#5a3e26'}, ['................', '................', '......ssss......', '.....s....s.....', '......ssss......', '.....oaaaao.....', '....oaabbaao....', '...oaaaabaaao...', '...oaabaaaaao...', '..oaaaaaabaaao..', '..oaabaaaaaaao..', '..oaaaaabaaaao..', '...oaaaaaaaao...', '....oooooooo....', '................', '................'])
ITEMS["fangsack_voll"] = ({'o': '#3a2a1a', 'a': '#b89a6a', 'b': '#9a7e52', 's': '#5a3e26', 'g': '#d8c8a0'}, ['................', '......g..g......', '......gssg......', '.....s....s.....', '......ssss......', '....ooaaaaoo....', '...oaabbaaaao...', '..oaaaaabaaaao..', '.oaaabaaaabaaao.', '.oaaaaaaaaaaaao.', '.oaabaaaaaaabao.', '.oaaaaabaaaaaao.', '..oaaaaaaaabao..', '...oaaaaaaaao...', '....oooooooo....', '................'])
BLOECKE["kadaver"] = ({"a": "#cfc6bc", "h": "#dad3ca", "d": "#bdb3a8"}, ['aaaaaaaaaaaaaaaa', 'aahhhhhaaaaaaaaa', 'ahhhhhhaaaaaaaaa', 'ahhhhhaaaaaaaaaa', 'aaaaaaaaaahhhhaa', 'aaaaaaaaahhhhhaa', 'aaaaaaadddhhhaaa', 'aaaaaadddaaaaaaa', 'aaaaaaaaaaaaaaaa', 'aaaddddaaaaaaaaa', 'aadddddaaaaaaaaa', 'aaddddaaaaadddda', 'aaaaaaaaaaddddda', 'aaaaaaaaaaddddaa', 'aaaaaaaaaaaaaaaa', 'aaaaaaaaaaaaaaaa'])
BLOECKE["kadaver_kopf"] = ({"a": "#cfc6bc", "o": "#3a3230", "r": "#7a1c1c"}, ['aaaaaaaaaaaaaaaa', 'aaaaaaaaaaaaaaaa', 'aaaaaaaaaaaaaaaa', 'aaaaaaaaaaaaaaaa', 'aaaaaaaaaaaaaaaa', 'aaaoaaaaaaaoaaaa', 'aaoaoaaaaaoaoaaa', 'aaaoaaaaaaaoaaaa', 'aaaaaaaaaaaaaaaa', 'aaaaaaaaaaaaaaaa', 'aaaaaaaaaaaaaaaa', 'aaaaaaaaaaaaaaaa', 'aaaaarraarraaaaa', 'aaaaaraaaaraaaaa', 'aaaaaaaaaaaaaaaa', 'aaaaaaaaaaaaaaaa'])
EFFEKTE["drachenblut"] = ({"o": "#2a080a", "r": "#a81c1c", "R": "#f07048", "d": "#6a1014"}, ["................", ".......oo.......", "......orro......", ".....orRro......", ".....oRRrro.....", "....orRrrro.....", "....oRrrrrro....", "...orRrrrrro....", "...oRRrrrrrro...", "...oRrrrrrrro...", "...oRrrrrrrdo...", "...orrrrrrddo...", "....orrrrddo....", ".....oodddo.....", ".......ooo......", "................"], False)
EFFEKTE["bruechig"] = ({"o": "#2e2a24", "a": "#7a7468", "h": "#b0a890", "k": "#2e2a24"}, ["................", "................", "...oooooooooo...", "...oahhkhhhao...", "...oahhkkhhao...", "...oahhhkhhao...", "...oahhkkhhao...", "...oahkkhhhao...", "...oahkhhkhao...", "...oaahkkhaao...", "....oahhkhao....", "....oaahkaao....", ".....oaakao.....", "......oaao......", ".......oo.......", "................"], False)
EFFEKTE["giftfest"] = ({"o": "#24301c", "a": "#5f8a3a", "h": "#9ac85a", "w": "#f0f4e0"}, ['................','................','...oooooooooo...','...oahhhhhhao...','...oahhhhhhao...','...oahwwhhhao...','...oahwhhhwao...','...oahhwhwhao...','...oahhhwhhao...','...oaahwhwaao...','....oahhhhao....','....oaahhaao....','.....oaaaao.....','......oaao......','.......oo.......','................'], False)
EFFEKTE["verlegt"] = ({'o': '#2a2018', 'a': '#d8c8a8', 'b': '#8a7a66'}, ['................', '................', '...oooo.........', '..oaaaao........', '..oabbao...o....', '..oaaaao..oao...', '...oooo..oaaao..', '........oaaaaao.', '.o.......oaao...', 'oao.......oo....', '.ob........oooo.', '..ob......oaaaao', '...obbbbbboabbao', '....oooooooaaaao', '...........oooo.', '................'], False)
EFFEKTE["last_zorn"] = ({"o": "#3a0e08", "r": "#e0451f", "h": "#ffb060", "d": "#8a2412"}, ["................", ".......oo.......", "......orro......", ".....orrro......", ".....orhro.oo...", "..oo.orhrroro...", "..oroorhhrrro...", "..orrrrhhhrro...", "..orrhhhhhrdo...", "..odrhhhhhrdo...", "...orrhhhrdo....", "...odrrrrrdo....", "....oddrddo.....", ".....ooooo......", "................", "................"], False)
EFFEKTE["last_gier"] = ({"o": "#3a2808", "g": "#f0b83c", "h": "#ffe890", "d": "#a87818"}, ["................", "................", ".....oooooo.....", "...oogggghhoo...", "..oggggggghhho..", "..odgggggggggo..", "..oddddgggddddo.", "..ogodddddddogo.", "..oggooooooggho.", "..odggggggghhho.", "..odddggggggggo.", "...oodddddddoo..", ".....oooooooo...", "................", "................", "................"], False)
EFFEKTE["last_traegheit"] = ({"o": "#1c2430", "s": "#7a828e", "h": "#a8b0bc", "d": "#525a66", "b": "#6ab4e8"}, ["................", "................", ".....oooooo.....", "...oohhhhssoo...", "..ohhhssssssdo..", "..ohsssssssddo..", ".ohsssobbosssdo.", ".osssobbbbossdo.", ".osssobbbbossdo.", ".osssdobbodssdo.", "..osssssssssdo..", "..odsssssssddo..", "...ooddddddoo...", ".....oooooo.....", "................", "................"], False)
EFFEKTE["last_neid"] = ({"o": "#0e2a16", "g": "#58d070", "h": "#c8ffd0", "d": "#2e8a44", "p": "#0a1a0e"}, ["................", "................", "................", ".....oooooo.....", "...oogggggggoo..", "..oghhgggggggdo.", ".oghhggpppgggdo.", ".oghggpphppggdo.", ".ogggggpppgggdo.", "..odggggggggdo..", "...ooddddddoo...", ".....oooooo.....", "......odo.......", ".......o........", "................", "................"], False)
EFFEKTE["last_hochmut"] = ({"o": "#3a2e10", "g": "#e0b040", "h": "#fff0a0", "d": "#9a7420", "w": "#d8d0dc"}, ["................", "................", "..o....oo....o..", ".oho..ohho..oho.", ".ogo..oggo..ogo.", ".oggo.oggo.oggo.", ".ogggogggggoggo.", ".oghhhghhhghggo.", ".odggggggggggdo.", "..odggwggwggdo..", "..oddddddddddo..", "..oggggggggggo..", "..oooooooooooo..", "................", "................", "................"], False)

ITEMS["tatzelwurmschuppe"] = ({"o": "#2c2e20", "a": "#5f6348", "b": "#7a7c5c", "h": "#a4a47c", "g": "#c8c060"}, [
    "................",
    "......oooo......",
    "....oobbbboo....",
    "...obbhhhbbao...",
    "..obbhhbbbbaao..",
    "..obhhbbggbbao..",
    "..obhbbgbbgbao..",
    "..obbbgbbbbgao..",
    "..oabbbbggbbao..",
    "..oabbbgbbgaao..",
    "...oabbbbbbao...",
    "...oaabbbbaao...",
    "....oaabbaao....",
    ".....oaaaao.....",
    "......oooo......",
    "................"])

ITEMS["ruebezahls_laub"] = ({"o": "#3a3418", "a": "#7a7a34", "b": "#9c9440", "h": "#c8b858", "g": "#f0dc7a", "s": "#5a4628"}, [
    "................",
    "...........ooo..",
    ".........oobho..",
    "........obbhgo..",
    ".......obbhgbo..",
    "..ooo..obhgbbo..",
    ".obbho.obgbbo...",
    ".obhhbooohboo...",
    "..obghbo.so.....",
    "..oobgbbso..ooo.",
    "....oobbs.oobho.",
    "......oos.obhgo.",
    ".......osobhgbo.",
    "........sobgbo..",
    ".......s..ooo...",
    "......s........."])

# Falterlaterne: rauchgraues Eisen, warmes Licht. Im Flackern matter
FALTERLATERNE_FARBEN = {"o": "#1e1b1e", "i": "#5c565a", "c": "#ffb458", "w": "#ffe6a8"}
ITEMS["falterlaterne"] = (FALTERLATERNE_FARBEN, ITEMS["reiflaterne"][1])
BLOECKE["falterlaterne"] = ({**FALTERLATERNE_FARBEN, ".": None}, BLOECKE["reiflaterne"][1])
BLOECKE["falterlaterne_matt"] = ({**FALTERLATERNE_FARBEN, "c": "#b8682c", "w": "#e8a050", ".": None}, BLOECKE["reiflaterne"][1])

# Grubenlampe: gleiche Form wie die Reiflaterne, Eisen und warmes Licht
GRUBENLAMPE_FARBEN = {"o": "#262220", "i": "#5c564e", "c": "#ffc860", "w": "#fff0b8"}
ITEMS["grubenlampe"] = (GRUBENLAMPE_FARBEN, ITEMS["reiflaterne"][1])
BLOECKE["grubenlampe"] = ({**GRUBENLAMPE_FARBEN, ".": None}, BLOECKE["reiflaterne"][1])

ITEMS["grubenseide"] = ({"o": "#2a282c", "a": "#5a565c", "b": "#8a4a2e", "c": "#7a767c"}, [
    "................",
    ".......oo.......",
    "....oobcaaoo....",
    "...oabaacbaao...",
    "..oabaaabcaabo..",
    "..obacabaacbao..",
    "..baaabaaabcaa..",
    ".ocaabacabaacbo.",
    ".oacbaaabaaabco.",
    "..abcaabacabaa..",
    "..oaacbaaabaao..",
    "..oaabcaabacao..",
    "...obaacbaaao...",
    "....ooabcaoo....",
    ".......oo.......",
    "................"])

ITEMS["glockenseide"] = ({"o": "#8a9aa6", "a": "#d8e4ec", "b": "#b8c8d4", "h": "#ffffff"}, [
    "................",
    "................",
    ".....ooaaoo.....",
    "...ooabaaaaoo...",
    "...ohhhabaaao...",
    "..obhhhaaabaao..",
    "..oahhhaaaaabo..",
    "..aaaaabaaaaaa..",
    "..baaaaaabaaaa..",
    "..oabaaaaaabao..",
    "..oaaabaaaaaao..",
    "...oaaaabaaao...",
    "...ooaaaaaboo...",
    ".....ooaaoo.....",
    "................",
    "................"])

ITEMS["olmhaut"] = ({"o": "#c89a8e", "a": "#f0d4c8", "b": "#e4b8ac", "c": "#d84a52"}, [
    "................",
    "....oooooo......",
    "...oaaaaaaooo...",
    "..oaabaaaaaaao..",
    "..oaaaaaabaaaao.",
    ".oaaaaaaaaaaabo.",
    ".oaabaaccaaaaao.",
    ".oaaaaccccaaao..",
    "..oaaaacccaaao..",
    "..oaaaaaaaaaao..",
    "...oaabaaaaao...",
    "...oaaaaabaao...",
    "....oaaaaaao....",
    ".....oooooo.....",
    "................",
    "................"])

ITEMS["unkenkrone"] = ({"o": "#6a4a10", "a": "#e8b830", "b": "#c89020", "r": "#c83a3a"}, [
    "................",
    "................",
    "................",
    "..o....o....o...",
    "..oo..oro..oo...",
    "..oao.oao.oao...",
    "..oaaoaaaoaao...",
    "..oaaaaaaaaao...",
    "..obbbbbbbbbo...",
    "..oarabararao...",
    "..obbbbbbbbbo...",
    "..ooooooooooo...",
    "................",
    "................",
    "................",
    "................"])

ITEMS["rasselbockgeweih"] = ({"o": "#6a5a44", "a": "#e0d4b8", "b": "#8a7a62"}, [
    "................",
    "..o.........o...",
    "..ao..o..o.oa...",
    "...ao.ao.oao....",
    "...oaoaoao......",
    "....oaaao..o....",
    ".....oaao.oa....",
    "......oaaoa.....",
    "......oaaao.....",
    ".......oaao.....",
    ".......oaao.....",
    ".......obbo.....",
    "......obbbbo....",
    "......oobboo....",
    "................",
    "................"])

ITEMS["feenstaub"] = ({"o": "#c070b0", "y": "#f0b8e4", "a": "#fff6b0"}, [
    "................",
    "...a............",
    "..aaa......a....",
    "...a......aaa...",
    "...........a....",
    "......a.........",
    ".....aaa........",
    "......a.....a...",
    "...........aaa..",
    "......oooo..a...",
    "....ooyyyyoo....",
    "...oyyyyyyyyo...",
    "..oyyyayyyyyyo..",
    "..oyyyyyyyayyo..",
    "...oooooooooo...",
    "................"])

ITEMS["fee_im_glas"] = ({"o": "#9ab8c8", "d": "#8a6a3e", "y": "#f8e070", "a": "#fffbe0", "g": "#d8eef6"}, [
    "................",
    "......dddd......",
    "......dddd......",
    ".......oo.......",
    "......o..o......",
    ".....o....o.....",
    "....o.gggg.o....",
    "...o.gyyyyg.o...",
    "...o.yyaayy.o...",
    "...o.yaaaay.o...",
    "...o.yyaayy.o...",
    "...o.gyyyyg.o...",
    "...o..gggg..o...",
    "....o......o....",
    ".....oooooo.....",
    "................"])

# Stimmenglas: ein Bild fuer alle Teile. Links Wand (6 x 9) und Boden (6 x 6), rechts Hals, Korken (4 x 2 und 4 x 4) und die Stimme (4 x 7)
BLOECKE["stimmenglas"] = ({"o": "#9ab8c8", "w": "#eef8fc", "g": "#b4ccd8", "k": "#8a6a3e", "K": "#6e5230", "s": "#d8d0e4", ".": None}, [
    "oooooo..gggg....",
    "ow...o..........",
    "ow...o..kkkk....",
    "o....o..kKkk....",
    "o....o..KkkK....",
    "o....o..kkkk....",
    "o...wo..kkKk....",
    "o...wo..kkkk....",
    "oooooo...ss.....",
    "........s..s....",
    "oooooo.....s....",
    "o....o....ss....",
    "o....o...s......",
    "o....o...ss.....",
    "o....o....s.....",
    "oooooo.........."])
ITEMS["stimmenglas"] = ({"o": "#9ab8c8", "w": "#eef8fc", "g": "#b4ccd8", "k": "#8a6a3e", "K": "#6e5230", "s": "#d8d0e4"}, [
    "................",
    "......kkkk......",
    "......KkkK......",
    ".......oo.......",
    "......o..o......",
    ".....o....o.....",
    "....o..ss..o....",
    "...ow.s..s..o...",
    "...ow....s..o...",
    "...o....ss..o...",
    "...o...s....o...",
    "...o...ss..wo...",
    "...o....s..wo...",
    "....o......o....",
    ".....oooooo.....",
    "................"])

ITEMS["huehnergott"] = ({"o": "#3a3a40", "g": "#6a6a72", "h": "#8a8a92", "s": "#d8d0b8"}, [
    "................",
    "......ss........",
    ".....s..s.......",
    ".....s..s.......",
    "......ss........",
    ".......s........",
    ".....oooo.......",
    "....oghhgo......",
    "...ogghhggo.....",
    "...ogg..ggo.....",
    "...ogg..ggo.....",
    "...oggggggo.....",
    "....oggggo......",
    ".....oooo.......",
    "................",
    "................"])

ITEMS["segelhaut"] = ({"o": "#6a2810", "r": "#a63c12", "a": "#e8701c", "b": "#f8b838"}, [
    "................",
    "..........ooo...",
    "........oorbbo..",
    "......ooarbbbo..",
    ".....oaaarbbbo..",
    "....oaaaraabbo..",
    "...oaaaraaabbo..",
    "...oaaraaarbbo..",
    "..oaaraaarabbo..",
    "..oaraaaraaabo..",
    "..oraaaraaarbo..",
    "..ooaaraaaraao..",
    "....oraaaraao...",
    ".....ooaaooo....",
    ".......oo.......",
    "................"])

ITEMS["salamanderhaut"] = ({"o": "#120c0e", "b": "#2a2024", "h": "#44322f", "r": "#e8481c", "g": "#ff9a30"}, [
    "................",
    "...oo......oo...",
    "..obbo....obbo..",
    "..obbboooobbbo..",
    "...obbbhhbbbo...",
    "....obhrrhbo....",
    "...obbrggrbbo...",
    "...obhrgrbbbo...",
    "...obbhrbbrbo...",
    "...obbbbbrgro...",
    "...obrrbbhrbo...",
    "..obbrgrbbbbbo..",
    "..obbbrhobbbbo..",
    "...oboo..oobo...",
    "....o......o....",
    "................"])

ITEMS["lindwurmschuppe"] = ({"o": "#1a2414", "d": "#33442a", "b": "#54683c", "h": "#7c9458", "g": "#b8c88a", "r": "#a8442a"}, [
    "................",
    "......oooo......",
    "....oobhhboo....",
    "...obbhggbbdo...",
    "..obbhgghbbbdo..",
    "..obhgghbbbbdo..",
    "..obhghbbbbddo..",
    "..obhhbbbbbddo..",
    "..obbbbbbbdddo..",
    "...obbbbbdddo...",
    "...obbbbbddro...",
    "....obbbddro....",
    "....orbbdrro....",
    ".....orrrro.....",
    "......oooo......",
    "................"])

ITEMS["wurmzahn"] = ({"o": "#4a3c24", "d": "#b09c6a", "b": "#dccfa0", "h": "#f4ecd0", "r": "#8a3438"}, [
    "................",
    "..........ooo...",
    ".........orro...",
    "........orrdo...",
    ".......ohbbdo...",
    "......ohhbbdo...",
    "......ohbbddo...",
    ".....ohhbbdo....",
    ".....ohbbddo....",
    "....ohhbbdo.....",
    "....ohbbdo......",
    "...ohhbdo.......",
    "...ohbdo........",
    "...ohdo.........",
    "...ooo..........",
    "................"])

ITEMS["schwingenleder"] = ({"o": "#38201a", "k": "#74493a", "d": "#8a4430", "g": "#a8583c", "h": "#c47850"}, [
    "................",
    ".ooo............",
    ".okkooooooo.....",
    ".okhkkkkkkkooo..",
    "..okhggghggkkko.",
    "..ogkhgggghggko.",
    "..ogdkhgggggdo..",
    "..ohgdkhgggdo...",
    "..oggddkhggdo...",
    "..ohggddkhgo....",
    "..oggo.ogkho....",
    "..ohdo..ogko....",
    "...oo...odgko...",
    ".........odko...",
    "..........oo....",
    "................"])

ITEMS["drachenstachel"] = ({"o": "#100c0a", "b": "#2a1a18", "h": "#5a3c34", "g": "#7a9a2c", "G": "#b8e03c"}, [
    "................",
    ".............oo.",
    "............oGo.",
    "...........oGgo.",
    "..........oGgo..",
    ".........ohgo...",
    "........ohbo....",
    ".......ohbbo....",
    "......ohhbo.....",
    "....oohhbbo.....",
    "...ohhhbbbo.....",
    "..ohhgbbbbo.....",
    "..ohbbbgbbo.....",
    "..obbbbbbo......",
    "...oobbooo......",
    ".....oo........."])

ITEMS["drachenherz"] = ({"o": "#2a0a0c", "b": "#a02420", "h": "#e0583c", "g": "#ffc040", "d": "#6a1418", "v": "#7a2a34"}, [
    "................",
    ".........vv.....",
    "...vv...vvv.....",
    "...ovv.ovvo.....",
    "..ooooooooooo...",
    "..obbhhobbbbbo..",
    ".obhhhbbbbbbbo..",
    ".obhgbbbbgbbdo..",
    ".obbbgbbgbbbdo..",
    ".obbbbggbbbbdo..",
    "..obbbgbbbbdo...",
    "..oobbgbbbddo...",
    "...oobbbbddo....",
    "....oobbddo.....",
    ".....oodoo......",
    ".......o........"])

ITEMS["drachenschuppe"] = ({"o": "#2c0e10", "b": "#8c2e26", "h": "#c8583c", "g": "#e0a840", "d": "#5a1c1c"}, [
    "................",
    ".......oo.......",
    "......ohho......",
    ".....ohhbbo.....",
    "....ohhbbbbo....",
    "....ohbbbbbo....",
    "...ohhbbbbbdo...",
    "...ohbbbbbbdo...",
    "...ohbbgbbbdo...",
    "...ohbbgbbbdo...",
    "...oobbgbbddo...",
    "....obbgbbdo....",
    "....oobbbddo....",
    ".....oobddo.....",
    ".......ooo......",
    "................"])

ITEMS["drachenblut"] = ({"o": "#4a5058", "w": "#d4e0e8", "k": "#6a4a2c", "K": "#8a6640", "r": "#a81c1c", "R": "#f07048", "d": "#6a1014"}, [
    "................",
    "......kkkk......",
    "......kKkk......",
    ".....oooooo.....",
    "......owwo......",
    "......owwo......",
    ".....owwwwo.....",
    "....owrrrrwo....",
    "...owrRrrrrwo...",
    "...owRRrrrrwo...",
    "...owRrrrrdwo...",
    "...owrrrrrdwo...",
    "...owrrrrddwo...",
    "....owrrddwo....",
    ".....oooooo.....",
    "................"])

ITEMS["basiliskenauge"] = ({"o": "#2a1c10", "g": "#f4d428", "G": "#fff08a", "d": "#b88a18", "s": "#14140c", "r": "#a82c24", "w": "#e8dcb0"}, [
    "................",
    "................",
    ".....oooooo.....",
    "...oowwwwwwoo...",
    "..owwrwwwwrwwo..",
    "..owwgggggdwwo..",
    ".owwgGGsggddwwo.",
    ".owwgGGssggdwwo.",
    ".owwggGssgddwwo.",
    ".orwggGssggdwro.",
    "..owwggsgddwwo..",
    "..owwwgddddwwo..",
    "...oowrwwrwoo...",
    ".....oooooo.....",
    "................",
    "................"])

ITEMS["erdschuppe"] = ({"o": "#26221c", "b": "#7a6a4e", "h": "#a89878", "m": "#6a7e42", "k": "#4a4234", "d": "#544a38"}, [
    "................",
    ".......oo.......",
    ".....oohhoo.....",
    "....ohhhbbbo....",
    "...ohhmbbbbbo...",
    "...ohmmbbbbbo...",
    "..ohhmbbbkbbdo..",
    "..ohbbbbkkbbdo..",
    "..ohbbbkkbbbdo..",
    "..ohbbbkbbbbdo..",
    "..oobbbbbmbddo..",
    "...obbbbmmbdo...",
    "...oobbbbbddo...",
    "....oobbbddo....",
    "......ooooo.....",
    "................"])

ITEMS["drachenzaumzeug"] = ({"o": "#24160e", "l": "#7a4a28", "h": "#a8703c", "d": "#54301a", "e": "#a8b0b8", "E": "#dce4ea", "s": "#8c2e26", "S": "#c8583c"}, [
    "................",
    "....oooooooo....",
    "...ohhhhhhhlo...",
    "..ohlooooooldo..",
    "..ohlo....oldo..",
    "..osSo....oSso..",
    "..osSo....oSso..",
    "..ohlo....oldo..",
    "..ohloooooldo...",
    "..oeEhhhhhhEeo..",
    "..oeeooooooeeo..",
    "...oo.ohlo.oo...",
    "......oldo......",
    ".....ohlo.......",
    ".....oddo.......",
    "......oo........"])

ITEMS["wasserschuppe"] = ({"o": "#122a34", "b": "#2f6f80", "h": "#8ad6c8", "k": "#c4e0d2", "d": "#1d4656"}, [
    "................",
    ".......o........",
    "......oho.......",
    ".....ohhbo......",
    "....ohhbbbo.....",
    "....ohbbbbo.....",
    "...ohhbkbbdo....",
    "...ohbbkbbdo....",
    "..ohhbbkbkbdo...",
    "..ohbkbkbkbdo...",
    "..ohbkbbbkbdo...",
    "..obbbkbkbbdo...",
    "...obbbkbbdo....",
    "....obbbddo.....",
    ".....ooooo......",
    "................"])

ITEMS["luftschuppe"] = ({"o": "#4a5e74", "b": "#b4c6d2", "h": "#f6f8f4", "k": "#8aa2b6", "d": "#7890a6"}, [
    "................",
    "...........oo...",
    ".........oohho..",
    "........ohhhho..",
    ".......ohhkbbo..",
    "......ohhkbbo...",
    ".....ohhkbbbo...",
    ".....ohkbbbo....",
    "....ohhkbbdo....",
    "....ohkbbdo.....",
    "....okbbdo......",
    "...okbddo.......",
    "...okddo........",
    "..okooo.........",
    "..oo............",
    "................"])

ITEMS["lichtschuppe"] = ({"o": "#7a5820", "b": "#ecdcae", "h": "#fffaf0", "k": "#d0a648", "d": "#d8b878", "r": "#f0a0b8"}, [
    "................",
    ".......oo.......",
    "......ohho......",
    ".....ohhbbo.....",
    ".....ohbkbo.....",
    "....ohhbkbbo....",
    "....ohbbkbbo....",
    "...ohhbbkbbbo...",
    "...ohbkbkbkbo...",
    "...ohbbkkkbbo...",
    "...ohbbbkbbdo...",
    "...obrbbkbrdo...",
    "....orrbkrro....",
    ".....orrrro.....",
    "......oooo......",
    "................"])

ITEMS["schattenschuppe"] = ({"o": "#0c0a12", "b": "#38304a", "h": "#6a5c7c", "k": "#1e1a2a", "d": "#2a2438", "v": "#c060ff"}, [
    "................",
    "..oo........oo..",
    "..obo..oo..obo..",
    "...obboohoobo...",
    "...ohbbhhbbbo...",
    "....ohbbkbbo....",
    "....ohbkkbbo....",
    "....ohbkvkbo....",
    "....ohbvvkbo....",
    "....obbkvkbo....",
    "....obbkkbdo....",
    ".....obbbdo.....",
    ".....obbbdo.....",
    "......obdo......",
    ".......oo.......",
    "................"])

ITEMS["wyrmkralle"] = ({"o": "#2c1a0c", "d": "#543418", "b": "#7c5230", "h": "#a87844", "w": "#d8bc88"}, [
    "................",
    "............oo..",
    "...........owwo.",
    "..........owhwo.",
    ".........ohhho..",
    "........ohhbo...",
    ".......ohhbbo...",
    "......ohhbbo....",
    "....oohhbbdo....",
    "...ohhhbbdo.....",
    "..ohhbbbdo......",
    "..ohbbbdo.......",
    "..obbbddo.......",
    "..oddddo........",
    "...oooo.........",
    "................"])

ITEMS["russfell"] = ({"o": "#120e0d", "b": "#38312e", "h": "#4a413c", "g": "#6c6560", "l": "#8c847c", "d": "#544d49", "a": "#ff7a2a"}, [
    "................",
    "....oo....oo....",
    "...oggo..oggo...",
    "..oglggoogllgo..",
    "..ogllgggglggo..",
    "...oggglgggdgo..",
    "...ogdggagggo...",
    "...obbbabbbbo...",
    "..obhbbabbbhbo..",
    "..obbbbaabbbbo..",
    "...obbbhbabbo...",
    "...obbbbbbabo...",
    "..obbbbbbbhbbo..",
    "..oboobbbboobo..",
    "...o..oooo..o...",
    "................"])

ITEMS["rauchfleisch"] = ({"o": "#24120c", "r": "#7a3a26", "d": "#5a281a", "b": "#a86a4a", "w": "#e0d4c0"}, [
    "................",
    "................",
    ".........ooo....",
    "......ooobbbo...",
    "....oorrrbbbbo..",
    "...orrdrrrbbbo..",
    "..orrrrrdrrbo...",
    "..ordrrrrrrro...",
    ".orrrrdrrrdro...",
    ".orrrrrrrrro....",
    ".ordrrrdrro.....",
    "..orrrrroo......",
    "..owwroo........",
    "..owoo..........",
    "...o............",
    "................"])

ITEMS["kettenglied"] = ({"o": "#1e1a19", "b": "#4a4442", "a": "#6c6562", "h": "#948c88", "g": "#ff7a2a"}, [
    "................",
    "................",
    "........oooo....",
    ".......ohhhho...",
    "......ohaaaaho..",
    ".....ohaoooabo..",
    "....ohao...oabo.",
    "...ohao....oabo.",
    "...oaao...oabo..",
    "...ogao..oabo...",
    "...ogaoooabo....",
    "...obgaaabo.....",
    "....obbbbo......",
    ".....oooo.......",
    "................",
    "................"])

ITEMS["schlackenkruste"] = ({"o": "#171211", "b": "#3f3531", "h": "#5e514a", "d": "#2c2421", "a": "#ff8a2a"}, [
    "................",
    "......oooo......",
    "....oobbbboo....",
    "...obbhhbbbbo...",
    "..obhhbbabbbbo..",
    "..obhbbaabbddo..",
    ".obbbbaaobbbbdo.",
    ".obabbaobbaabdo.",
    ".obaaabbbbbaado.",
    ".obbbaabbdbbabo.",
    "..obbbabbddbbo..",
    "..oddbaabbbddo..",
    "...oddbabbddo...",
    "....ooddddoo....",
    "......oooo......",
    "................"])

ITEMS["pechfeder"] = ({"o": "#0e0c11", "b": "#26232c", "h": "#565064", "d": "#1a181f", "w": "#6d6052"}, [
    "................",
    "............oo..",
    "..........oobbo.",
    ".........obhbo..",
    "........obhbbo..",
    ".......obhbbo...",
    "......obhbbbo...",
    "......ohbbdo....",
    ".....obwbbdo....",
    ".....obwbdo.....",
    "....obwbdo......",
    "....odwdo.......",
    "....oowo........",
    "....owo.........",
    "...owo..........",
    "....o..........."])

ITEMS["rauchstaub"] = ({"o": "#2a272a", "b": "#5c565a", "d": "#474247", "l": "#8d868a", "w": "#d2cacd", "h": "#79727a"}, [
    "................",
    "................",
    "................",
    "................",
    "......hh........",
    ".....hllh..h....",
    "....hlwwlh......",
    "...hlwwbllh.....",
    "...olbbbbbloo...",
    "..obbbbdbbbbo...",
    ".obbdbbbbbdbbo..",
    ".obbbbbdbbbbbo..",
    "..oobbbbbbboo...",
    "....ooooooo.....",
    "................",
    "................"])

ITEMS["klagewurzel"] = ({"o": "#231f1c", "b": "#8a8078", "h": "#b0a598"}, [
    "................",
    "..........oo....",
    ".........obbo...",
    "....oo..obho....",
    "...obbo.obo.....",
    "....ohbobbo.....",
    ".....obbhbo.oo..",
    "......obbboobbo.",
    ".....obhbbbbho..",
    "....obbboobo....",
    "...obho.obbo....",
    "..obbo...obho...",
    ".obbo.....obo...",
    ".oho......obbo..",
    "..o........oo...",
    "................"])

ITEMS["bussstein"] = ({"o": "#17151b", "b": "#3c3844", "h": "#5c5668", "d": "#2a2730", "g": "#c8962a"}, [
    "................",
    "................",
    "......oooo......",
    "....oohhhbo.....",
    "...ohhbbbbboo...",
    "..ohbbbbbbbddo..",
    "..obbbgbbbbbdo..",
    ".ohbbggbbbbbddo.",
    ".obbbbgggbbbbdo.",
    ".obbdbbbggbbddo.",
    ".obbbbbbbgggddo.",
    "..obbbdbbbbdgo..",
    "..oddbbbddddo...",
    "...oodddddoo....",
    ".....ooooo......",
    "................"])

ITEMS["gluthaut"] = ({"o": "#1f1716", "s": "#4d4341", "h": "#6a5d58", "d": "#33292a", "g": "#ff7a2a", "l": "#ffb050"}, [
    "................",
    "................",
    "....ooooo.......",
    "...ohhhhsoo.....",
    "..ohhssgssdoo...",
    "..ohssglgsssdo..",
    ".ohssgssgssssdo.",
    ".osssgssslgssdo.",
    ".ossglsssssgsdo.",
    ".odsgsssgssgsdo.",
    "..odssglssglsdo.",
    "..oddsssgssgdo..",
    "...ooddssssdo...",
    ".....ooddddo....",
    ".......oooo.....",
    "................"])

ITEMS["basaltkern"] = ({"o": "#222126", "s": "#525158", "h": "#68676d", "d": "#3a393e", "g": "#ff7a2a", "l": "#ffc060"}, [
    "................",
    "................",
    ".....oooooo.....",
    "....ohhhhhso....",
    "...ohhhsssssdo..",
    "...osssssssddo..",
    "...oddgggggddo..",
    "...odgllllgddo..",
    "...odgllllgddo..",
    "...oddgggggddo..",
    "...osssssssddo..",
    "...ossdssdssdo..",
    "...osddsddsddo..",
    "....oddddddoo...",
    ".....oooooo.....",
    "................"])

ITEMS["schwarzglut"] = ({"o": "#120e10", "b": "#2a2226", "h": "#443a40", "d": "#1c1619", "g": "#ff7a2a", "r": "#a83a16", "l": "#ffc060"}, [
    "................",
    "................",
    ".......oo.......",
    "......ohho......",
    ".....ohhbbo.....",
    "....ohhbbbdo....",
    "...ohbbrgbbdo...",
    "...obbrglgrbdo..",
    "..ohbbrgllgrdo..",
    "..obbbbrglgrdo..",
    "..obdbbbrgrbdo..",
    "...odbbbbrbddo..",
    "...oddbbbbddo...",
    "....ooddddoo....",
    "......oooo......",
    "................"])

ITEMS["geliehene_stimme"] = ({"o": "#3a3440", "w": "#f0ecf4", "h": "#d8d0e4", "m": "#b0a4c4", "d": "#80749a"}, [
    "................",
    "................",
    ".......ooo......",
    ".....oowwwoo....",
    "....owwhhhhmo...",
    "...owhmmmmhmdo..",
    "...owhmooomhdo..",
    "...ohmo..owhdo..",
    "...ohmo.owhmdo..",
    "....omdoohmdo...",
    "....oomdddmo....",
    "......oooomdo...",
    "...oo....omdo...",
    "....ommoomdo....",
    ".....odddoo.....",
    "......ooo......."])

ITEMS["aschenflaum"] = ({"o": "#2a2628", "a": "#8c8480", "h": "#b4aca6", "d": "#5f585a", "g": "#ff7a2a"}, [
    "................",
    "................",
    ".....ooo........",
    "....ohhhoo......",
    "...ohhaahho.oo..",
    "..ohhaaahhaohho.",
    "..ohaaagaaahhao.",
    ".ohhaaaaadaaaao.",
    ".ohaadaaaaagado.",
    ".oaaaaaadaaaado.",
    "..oadaaaaaaado..",
    "..odagaadaado...",
    "...oddaaaddo....",
    "....ooddddo.....",
    "......oooo......",
    "................"])

ITEMS["glutspore"] = ({"o": "#3a1012", "r": "#c03a2c", "l": "#ffb35a", "d": "#8a1f24"}, [
    "................",
    "......ooo.......",
    ".....orrro......",
    "....orlrrro.....",
    "....orrrrdo.ooo.",
    "....orrrddoorro.",
    ".....oddoorlrrdo",
    "..ooo.oo.orrrrdo",
    ".orrro...orrrddo",
    "orlrrdo...oddoo.",
    "orrrrdo....oo...",
    "orrrddo..ooo....",
    ".oddoo..orlro...",
    "..ooo...orrdo...",
    ".........ooo....",
    "................"])

ITEMS["rueckenpilz"] = ({"o": "#3a1614", "r": "#d8562c", "h": "#f08a4a", "w": "#ffd8a0", "d": "#8a2f22", "s": "#e0c0a0", "t": "#b08c74"}, [
    "................",
    "................",
    ".....ooooo......",
    "...oorrhhroo....",
    "..orrhhrrrrro...",
    ".orrhrrwrrrrro..",
    ".orrrrrrrrwrrdo.",
    "orwrrrrrrrrrrdo.",
    "orrrrrwrrrrrddo.",
    ".oddddddddddoo..",
    "..oooossssoo....",
    ".....osstso.....",
    ".....osstto.....",
    "....osssstto....",
    "....oooooooo....",
    "................"])

ITEMS["wirrgeweih"] = ({"o": "#0e2c2e", "t": "#2a8a82", "h": "#6ff0dc", "b": "#8a7a6a"}, [
    "................",
    "...t.........t..",
    "...tt.......th..",
    "...ott..t..oth..",
    "....oth.th.oto..",
    "....ototth.tto..",
    ".....ottto.oto..",
    "......ottoott...",
    ".......otttto...",
    "........ottho...",
    ".......oottho...",
    "......obbto.....",
    ".....obbbo......",
    "....obbo........",
    "....ooo.........",
    "................"])

ITEMS["schlingerzahn"] = ({"o": "#2a221c", "w": "#f0e8d8", "h": "#c8bca4", "d": "#8a7c68"}, [
    "................",
    "..........ooo...",
    "........oowwwo..",
    ".......owwwwwho.",
    "......owwwwhhdo.",
    ".....owwwwhhdo..",
    ".....owwwhhdo...",
    "....owwwhhdo....",
    "....owwhhdo.....",
    "....owwhdo......",
    "....owhhdo......",
    "....owhdo.......",
    ".....owdo.......",
    ".....owo........",
    "......o.........",
    "................"])

ITEMS["glutfeder"] = ({"o": "#2a1412", "l": "#ffd060", "g": "#ff8a3a", "r": "#c8441c", "s": "#5a2a20"}, [
    "................",
    "............ooo.",
    "..........oolgo.",
    ".........olggro.",
    "........oglsgro.",
    ".......oggsgrro.",
    "......oggsgrro..",
    ".....oggsgrrro..",
    ".....ogsgrrro...",
    "....oggsgrro....",
    "....ogsgrroo....",
    "....osgroo......",
    "...osooo........",
    "..os............",
    ".os.............",
    "................"])

ITEMS["balgleder"] = ({"o": "#2a1410", "l": "#8a4630", "h": "#b0623e", "d": "#6a3422", "g": "#ff8a2a", "m": "#c8963c"}, [
    "................",
    "..oooooooooooo..",
    ".omlllllllllmo..",
    ".olhhhhhhhhhlo..",
    "..ogggggggggo...",
    ".olllllllllllo..",
    ".olhhhhhhhhhdo..",
    "..ogggggggggo...",
    ".olllllllllllo..",
    ".olhhhhhhhhhdo..",
    "..ogggggggggo...",
    ".olllllllllllo..",
    ".omddddddddmdo..",
    "..oooooooooooo..",
    "................",
    "................"])

ITEMS["radspeiche"] = ({"o": "#3a2c1c", "k": "#d8c8a8", "h": "#f0e6cc", "d": "#a08a68", "g": "#ff7a2a", "l": "#ffd060"}, [
    "................",
    "...........ooo..",
    "..........olgko.",
    ".........ooggko.",
    "........okhkoo..",
    ".......okhkdo...",
    "......okhkdo....",
    ".....okhkdo.....",
    "....okhkdo......",
    "...ookkdo.......",
    "..okgoooo.......",
    "..olggo.........",
    "..okgdo.........",
    "...ooo..........",
    "................",
    "................"])

ITEMS["maskensplitter"] = ({"o": "#1a1014", "t": "#2f7a74", "r": "#8a3040", "g": "#d8a83a", "s": "#3c3036", "l": "#ffd860"}, [
    "................",
    "....ooooo.......",
    "...osssssoo.....",
    "..osrssssrso....",
    "..ossllsllso....",
    "..oggggggggo....",
    "..orrrrrrrro....",
    "..orllrrllro....",
    "...orrrrrro.....",
    "...orgggro......",
    "...oooooo.......",
    "...otttto.......",
    "....ottto.......",
    ".....oto........",
    "......o.........",
    "................"])

ITEMS["seelendocht"] = ({"o": "#0c2a34", "e": "#5c6470", "d": "#3a4048", "s": "#58d8e8", "l": "#d8ffff", "m": "#8cf0f8"}, [
    "................",
    "........oo......",
    ".......osmo.....",
    ".......osso.....",
    "......osmsso....",
    "......osllmso...",
    ".....osmllmso...",
    ".....ossllmso...",
    "......ossmso....",
    ".......osso.....",
    ".......oeo......",
    "......oedo......",
    ".......oedo.....",
    "......oedo......",
    ".......oo.......",
    "................"])

ITEMS["kernsplitter"] = ({"o": "#26252a", "s": "#4b4a50", "h": "#68676d", "g": "#ff6a1e", "l": "#ffb040", "w": "#fff0b0"}, [
    "................",
    ".......oo.......",
    "......ohho......",
    ".....ohsgo......",
    ".....osglo......",
    "....ohsglgo.....",
    "....osglwgso....",
    "...ohsglwlgso...",
    "...ohsglwlgso...",
    "...ohsgllgsso...",
    "....ohsglgso....",
    "....ohsggsso....",
    ".....ohsgso.....",
    "......ohso......",
    ".......oo.......",
    "................"])

ITEMS["steinnagel"] = ({"o": "#0e080a", "n": "#2a1c22", "h": "#4a343c", "l": "#6e525a", "g": "#ff6a2a", "s": "#6a3a3e"}, [
    "................",
    "................",
    ".........ooo....",
    ".......oohlho...",
    "......ohllhno...",
    ".....ohllhnno...",
    "....ohllhnnno...",
    "....ohlhnnnno...",
    "...ohlhnnnno....",
    "...ohlhnnno.....",
    "...ohhnnno......",
    "..osssnoo.......",
    "..osgsso........",
    "..osssgo........",
    "...oooo.........",
    "................"])

ITEMS["blinkfell"] = ({"o": "#6e6c44", "f": "#dedeaa", "h": "#f4f4d6", "d": "#b4b27c", "n": "#1e1434", "s": "#e488ff"}, [
    "................",
    "..ooooo.........",
    ".ofhhffoo.......",
    ".ofhhhfffo......",
    ".offhhffffn.....",
    "..offfffdnsn....",
    "..offfffnn..nn..",
    "...offdns..nffo.",
    "...offnn..nsffo.",
    "...odfn..nnfhfo.",
    "....on..nsffhfo.",
    "......nnfffhffo.",
    ".....nsfffffffo.",
    ".....offfdfdfo..",
    "......ooooooo...",
    "................"])

ITEMS["chorusknospe"] = ({"o": "#3c2640", "r": "#8b6590", "k": "#a77fab", "b": "#f2dcf6", "l": "#c9a2d2"}, [
    "................",
    "......oooo......",
    ".....obbbbo.....",
    "....oblbblbo....",
    "...obbbbbbbbo...",
    "...oblbllblbo...",
    "...obbllllbbo...",
    "....olbllblo....",
    ".....okkkko.....",
    "......orro......",
    "......orro..oo..",
    "......orrooorko.",
    "......orrrrrkko.",
    ".......ooorroo..",
    ".........orro...",
    "..........oo...."])

ITEMS["leerengallerte"] = ({"o": "#1a0f34", "t": "#2a1a50", "m": "#4a2f86", "r": "#8c62d6", "s": "#f3d2ff", "p": "#2fb0a8"}, [
    "................",
    "................",
    ".....oooooo.....",
    "...oommmmmmoo...",
    "..ommsmmmmrmmo..",
    ".ommmmmmsmmrmmo.",
    ".omtmmmmmmmmmmo.",
    "ottsmmrmmmsmmmto",
    "otttmmmmmmmmmtto",
    "ottttsmmmmttttto",
    ".otttttttttsttto",
    ".opttsttttttttpo",
    "..oopttttttpoo..",
    "....oopttpoo....",
    "......oooo......",
    "................"])

ITEMS["altes_lot"] = ({"o": "#4a3a10", "s": "#d8d0b8", "d": "#a89f84", "g": "#c8b04a", "h": "#ecd880", "k": "#8c7a30"}, [
    "......sss.......",
    ".....s...s......",
    ".....d...s......",
    "......d.s.......",
    ".......s........",
    ".......d........",
    ".......s........",
    ".......d........",
    "......ooo.......",
    ".....oghko......",
    "....ogghgko.....",
    "....oghhgko.....",
    "....oggggko.....",
    ".....ogggo......",
    "......ogo.......",
    ".......o........"])

ITEMS["versatzzahn"] = ({"o": "#5a5834", "k": "#dcdaa4", "h": "#f4f2d0", "d": "#aeab74", "n": "#1e1628", "l": "#c35cf0"}, [
    "................",
    "...oooo.........",
    "..ohhkko........",
    "..ohkkkdo.......",
    "..ohkkkdo.......",
    "..okkkkdn.......",
    "...okkdnl.......",
    "....onnl..n.....",
    ".....l..nnko....",
    ".......lnkkdo...",
    "........okkdo...",
    "........ohkdo...",
    ".........okdo...",
    ".........okdo...",
    "..........oo....",
    "................"])

ITEMS["leerenhaut"] = ({"o": "#6e6c44", "f": "#dcdca4", "d": "#b9b97c", "n": "#1e1434", "m": "#33235a", "s": "#e488ff"}, [
    "................",
    "..oooo..........",
    ".offffoo........",
    ".offffffooo.....",
    ".offdffffffoo...",
    "..offfffdfffoo..",
    "..offffffffnno..",
    "...offfffnnmno..",
    "...ofdfnnmmnno..",
    "....offnmsmmno..",
    "....offnmmmmno..",
    ".....ofnnmmsno..",
    ".....offnmmmno..",
    "......oonnmno...",
    "........oooo....",
    "................"])

ITEMS["schalenstueck"] = ({"o": "#5c4a66", "w": "#efe6f2", "r": "#cdbfd2", "d": "#a894b0", "n": "#1e1434"}, [
    "................",
    "................",
    "......ooo.......",
    "....oowwwoo.....",
    "...owwwwwwwo....",
    "..owwrrwwrrwo...",
    "..owwrrwwrrwo...",
    ".owwwwwwwwwwwo..",
    ".orwwwwwwwwwro..",
    ".orrwwwwwwwrro..",
    ".onrrrwwwrrrno..",
    "..onnrrrrrnno...",
    "...oonnonnoo....",
    ".....oo.oo......",
    "................",
    "................"])

ITEMS["gesichtsscherbe"] = ({"o": "#2a2026", "h": "#b39a8a", "l": "#cdb6a6", "d": "#8a746c", "a": "#f4ecdc", "b": "#4a6a8c", "s": "#1d1922", "v": "#c868f0", "m": "#8a5a50"}, [
    "................",
    ".....ooooo......",
    "....ohhhsso.....",
    "...ohlhhssso....",
    "...ohlhhssso....",
    "...olhhhssso....",
    "..ohddhhsssso...",
    "..ohabhhsvvso...",
    "..ohhhhdssso....",
    "...ohhhdsso.....",
    "...ohhhhso......",
    "...ommmho.......",
    "....ohho........",
    ".....oo.........",
    "................",
    "................"])

ITEMS["hohlknochen"] = ({"o": "#0e0c12", "k": "#3a3244", "l": "#584c66", "d": "#241e2c", "n": "#1e1434", "s": "#e488ff"}, [
    "................",
    "..........ooo...",
    ".........olkko..",
    ".........okkkoo.",
    "........oolkkklo",
    ".......olkkdkkko",
    "......olkkdooko.",
    ".....olkkdo..o..",
    "....olkkdo......",
    "..oolkkdo.......",
    ".okkkkdo........",
    ".onnkkko........",
    ".onsnkdo........",
    "..onnko.........",
    "...ooo..........",
    "................"])

ITEMS["abgrundtran"] = ({"o": "#1a1236", "g": "#6a5596", "t": "#5a2a92", "l": "#c868f0", "h": "#ffe0ff", "k": "#8a6a48"}, [
    "................",
    "......kkk.......",
    "......kkk.......",
    ".....ooooo......",
    "......ogo.......",
    "......ogo.......",
    ".....ogggo......",
    "....ogtttgo.....",
    "...ogtlttlgo....",
    "...ottlhttto....",
    "..ogtltttlhgo...",
    "..ogthltttlgo...",
    "..ogttttlttgo...",
    "...ogtttttgo....",
    "....ooooooo.....",
    "................"])

# neu.py: Gegenstaende


# Schuppentotem (12-drachen.md, Abschnitt 5): Holzpfosten, geschnitzter Echsenkopf, rote Federn, Knochen
BLOECKE["totem_holz"] = ({'a': '#3a2a1a', 'b': '#6b4e30', 'c': '#8a6840'}, ['abbcbbabbcbbabba', 'abccbbabccbbabba', 'abbbbbabbbbbabca', 'aabbcbaabbcbaaba', 'abbbbbabbbbbabba', 'abcbbbabcbbbabba', 'abbbbbabbbbbabca', 'aabbbbaabbbbaaba', 'abbbcbabbbcbabba', 'abbbbbabbbbbabba', 'abccbbabccbbabca', 'abbbbbabbbbbabba', 'aabbbbaabbbbaaba', 'abbcbbabbcbbabba', 'abbbbbabbbbbabca', 'aabbbbaabbbbaaba'])
BLOECKE["totem_schuppe"] = ({'d': '#2c4a2c', 'g': '#44703c', 'h': '#6a9850'}, ['dggddggddggddggd', 'ghhgghhgghhgghhg', 'ghggghggghggghgg', 'dggddggddggddggd', 'gddggddggddggddg', 'hgghhgghhgghhggh', 'hggghggghggghggg', 'gddggddggddggddg', 'dggddggddggddggd', 'ghhgghhgghhgghhg', 'ghggghggghggghgg', 'dggddggddggddggd', 'gddggddggddggddg', 'hgghhgghhgghhggh', 'hggghggghggghggg', 'gddggddggddggddg'])
BLOECKE["totem_feder"] = ({'q': '#6a1c14', 'r': '#a83020', 'R': '#d8553a'}, ['rrRRrrrRRrrrRRrr', 'rRRrrrRRrrrRRrrr', 'rrrrRrrrrrRrrrrR', 'qrrrqrrrqrrrqrrr', 'rrRRrrrRRrrrRRrr', 'rRRrrrRRrrrRRrrr', 'rrrrRrrrrrRrrrrR', 'qrrrqrrrqrrrqrrr', 'rrRRrrrRRrrrRRrr', 'rRRrrrRRrrrRRrrr', 'rrrrRrrrrrRrrrrR', 'qrrrqrrrqrrrqrrr', 'rrRRrrrRRrrrRRrr', 'rRRrrrRRrrrRRrrr', 'rrrrRrrrrrRrrrrR', 'qrrrqrrrqrrrqrrr'])
BLOECKE["totem_knochen"] = ({'w': '#e4dcc4', 'v': '#b8ac8c'}, ['wwwwwwwwwwwwwwww', 'wwvwwwwwwvwwwwww', 'wwwwwwvwwwwwwwvw', 'vwwwwwwwwwwvwwww', 'wwwwwwwwwwwwwwww', 'wwvwwwwwwvwwwwww', 'wwwwwwvwwwwwwwvw', 'vwwwwwwwwwwvwwww', 'wwwwwwwwwwwwwwww', 'wwvwwwwwwvwwwwww', 'wwwwwwvwwwwwwwvw', 'vwwwwwwwwwwvwwww', 'wwwwwwwwwwwwwwww', 'wwvwwwwwwvwwwwww', 'wwwwwwvwwwwwwwvw', 'vwwwwwwwwwwvwwww'])


def _gold_raster(seite):
    """Drachenhort: dicht liegende Muenzen, versetzt gelegt, dazwischen dunkle Fugen und einzelne Edelsteine."""
    zeilen = []
    for y in range(16):
        z = ""
        for x in range(16):
            sx, sy = (x + (y // 3) * 2) % 4, y % 3
            z += "f" if sy == 2 and sx != 1 else "h" if sy == 0 and sx in (1, 2) else "d" if sx == 3 else "g"
        zeilen.append(z)
    for x, y, c in ((3, 4, "r"), (4, 4, "R"), (11, 9, "b"), (12, 9, "B"), (6, 12, "e"), (13, 2, "r")) if not seite else ((5, 7, "b"), (12, 10, "r")):
        zeilen[y] = zeilen[y][:x] + c + zeilen[y][x + 1:]
    return zeilen


def _drachenei_raster(stufe):
    """Drachenei: rote Schuppen mit heller Kante, je Brutstufe mehr gluehende Risse."""
    risse = [set(), {(4, 4), (5, 5), (5, 6), (10, 9), (11, 10)}, {(4, 4), (5, 5), (5, 6), (6, 7), (10, 9), (11, 10), (9, 8), (12, 4), (11, 5), (3, 11), (4, 12)}][stufe]
    zeilen = []
    for y in range(16):
        z = ""
        for x in range(16):
            sx, sy = (x + (y // 4) * 2) % 4, y % 4
            z += "k" if (x, y) in risse else "d" if sy == 3 or (sy == 2 and sx in (0, 3)) else "h" if sy == 0 and sx in (1, 2) else "b"
        zeilen.append(z)
    return zeilen


_GOLD = {"g": "#d8a030", "h": "#f8d868", "d": "#b07c20", "f": "#7a5214", "r": "#b02838", "R": "#e86070", "b": "#2c6cb0", "B": "#70b0e8", "e": "#2c9a54"}
BLOECKE["drachenhort_oben"] = (_GOLD, _gold_raster(False))
BLOECKE["drachenhort_seite"] = (_GOLD, _gold_raster(True))
for _stufe in range(3):
    BLOECKE["drachenei_" + str(_stufe)] = ({"b": "#8c2e26", "h": "#c8583c", "d": "#5a1c1c", "k": "#ffb040"}, _drachenei_raster(_stufe))
    BLOECKE["erddrachenei_" + str(_stufe)] = ({"b": "#7a6a4e", "h": "#a89878", "d": "#4a4234", "k": "#8ae04a"}, _drachenei_raster(_stufe))
    BLOECKE["wasserdrachenei_" + str(_stufe)] = ({"b": "#2f6f80", "h": "#6cc0bc", "d": "#1d4656", "k": "#d8f4e4"}, _drachenei_raster(_stufe))
    BLOECKE["luftdrachenei_" + str(_stufe)] = ({"b": "#b4c6d2", "h": "#eef2ee", "d": "#7890a6", "k": "#58c8f0"}, _drachenei_raster(_stufe))
    BLOECKE["lichtdrachenei_" + str(_stufe)] = ({"b": "#ecdcae", "h": "#fffaf0", "d": "#d0a648", "k": "#f08cb0"}, _drachenei_raster(_stufe))
    BLOECKE["wyrmei_" + str(_stufe)] = ({"b": "#d2a566", "h": "#f0deb0", "d": "#8a5230", "k": "#e8582c"}, _drachenei_raster(_stufe))
    BLOECKE["schattendrachenei_" + str(_stufe)] = ({"b": "#38304a", "h": "#5e4c78", "d": "#1e1a2a", "k": "#c060ff"}, _drachenei_raster(_stufe))


# Schwingennest (13-echte-drachen.md, Abschnitt 17): Geflecht aus Aesten, darin das Junge in den Farben des Schwingdrachen
_AST = {"b": "#6a4c30", "h": "#8c6a44", "d": "#4a3220", "k": "#cdbf9c"}
BLOECKE["schwingennest_ast"] = (_AST, ["".join("k" if (x * 7 + y * 5) % 61 == 0 else "hbbd"[(y + (x // 5) * 2) % 4] for x in range(16)) for y in range(16)])
BLOECKE["schwingennest_haut"] = ({"b": "#7a5040", "h": "#96664e", "d": "#4a322c", "k": "#d0a87c"}, ["".join("d" if y % 4 == 3 and (x + y) % 4 else "h" if y % 4 == 0 else "b" for x in range(16)) for y in range(16)])
BLOECKE["schwingennest_auge"] = ({"g": "#b8e03c"}, ["g" * 16] * 16)


def _stufenmodell(kaesten, oben, seite):
    """Block aus gestapelten Kaesten. Jede Flaeche nimmt den Ausschnitt ihrer Lage."""
    teile = []
    for (x0, y0, z0), (x1, y1, z1) in kaesten:
        breit, tief = {"texture": "#seite", "uv": [x0, 16 - y1, x1, 16 - y0]}, {"texture": "#seite", "uv": [z0, 16 - y1, z1, 16 - y0]}
        teile.append({"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": {
            "north": breit, "south": breit, "east": tief, "west": tief, "up": {"texture": "#oben", "uv": [x0, z0, x1, z1]},
            "down": {"texture": "#oben", "uv": [x0, z0, x1, z1], **({"cullface": "down"} if y0 == 0 else {})}}})
    return {"parent": "minecraft:block/block", "textures": {"particle": oben, "oben": oben, "seite": seite}, "elements": teile}


def drachenbloecke(mod_block, mod_item):
    """Drachenhort (Goldhaufen mit Kelch) und Drachenei in drei Brutstufen."""
    def js(pfad, inhalt):
        with open(pfad, "w", encoding="utf-8") as f:
            json.dump(inhalt, f, indent=2)
    nest_modelle(mod_block)
    greifenhorst_modelle(mod_block)
    siegelstein_modelle(mod_block)
    erstgeborene_modelle(mod_block, mod_item)
    haufen = [([0, 0, 0], [16, 4, 16]), ([1, 4, 2], [14, 7, 15]), ([3, 7, 4], [12, 9, 13]), ([5, 9, 6], [10, 10, 11]),
              ([11, 7, 3], [13, 8, 5]), ([11.5, 8, 3.5], [12.5, 10, 4.5]), ([10.5, 10, 2.5], [13.5, 13, 5.5])]
    js(os.path.join(mod_block, "drachenhort.json"), _stufenmodell(haufen, "fremde:block/drachenhort_oben", "fremde:block/drachenhort_seite"))
    js(os.path.join(ASSETS, "blockstates", "drachenhort.json"), {"variants": {"": {"model": "fremde:block/drachenhort"}}})
    ei = [([5, 0, 5], [11, 1, 11]), ([4, 1, 4], [12, 3, 12]), ([3, 3, 3], [13, 8, 13]), ([4, 8, 4], [12, 11, 12]), ([5, 11, 5], [11, 13, 11]), ([6, 13, 6], [10, 14, 10])]
    for name in ("drachenei", "erddrachenei", "wasserdrachenei", "luftdrachenei", "lichtdrachenei", "schattendrachenei", "wyrmei"):
        for stufe in range(3):
            bild = "fremde:block/" + name + "_" + str(stufe)
            js(os.path.join(mod_block, name + "_" + str(stufe) + ".json"), _stufenmodell(ei, bild, bild))
        js(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {"schlupf=" + str(st): {"model": "fremde:block/" + name + "_" + str(st)} for st in range(3)}})
        js(os.path.join(mod_item, name + ".json"), {"parent": "fremde:block/" + name + "_0"})


# Siegelsteine der Drachenheiligtuemer (13-echte-drachen.md, Abschnitt 18): Stein aus dem Grundspiel, darauf eine leuchtende Rune je Element
_RUNEN = {
    "feuer": ("#ffb040", "#ff6a20", ["...##...", "..##....", "..###...", ".##.##..", ".#...##.", ".#.#..#.", ".##..##.", "..####.."]),
    "erde": ("#b8f070", "#5ab03a", ["...##...", "..####..", ".##..##.", "##....##", "########", "...##...", "...##...", ".######."]),
    "wasser": ("#90f0ff", "#30a8e0", ["........", ".##...##", "#..#.#..", "....#...", ".##...##", "#..#.#..", "....#...", "........"]),
    "luft": ("#ffffff", "#90c8f8", ["..####..", ".#....#.", "......#.", "######..", "........", "#######.", ".......#", "....###."]),
    "licht": ("#fff8d0", "#ffd24a", ["#..##..#", ".#.##.#.", "..####..", "###..###", "###..###", "..####..", ".#.##.#.", "#..##..#"]),
    "dunkelheit": ("#e0a0ff", "#9040e0", ["..####..", ".###....", "###.....", "###.....", "###.....", "###....#", ".###..##", "..####.."])}
for _e, (_h, _d, _r) in _RUNEN.items():
    BLOECKE["siegelrune_" + _e] = ({"a": _h, "b": _d}, ["".join("." if _r[y // 2][x // 2] == "." else "a" if (x + y) % 4 < 2 else "b" for x in range(16)) for y in range(16)])


def siegelstein_modelle(mod_block):
    """Stele aus gemeisseltem Tiefenschiefer mit goldener Kappe, gebrochen nur noch der Stumpf."""
    def js(pfad, inhalt):
        with open(pfad, "w", encoding="utf-8") as f:
            json.dump(inhalt, f, indent=2)

    def kasten(von, bis, tex, **mehr):
        return {"from": von, "to": bis, **mehr, "faces": {s: {"texture": "#" + tex} for s in ("north", "south", "east", "west", "up", "down")}}
    grund = {"particle": "minecraft:block/deepslate_bricks", "stein": "minecraft:block/deepslate_bricks", "fuss": "minecraft:block/polished_deepslate", "gold": "minecraft:block/gold_block",
             "riss": "minecraft:block/cracked_deepslate_bricks"}
    varianten = {}
    for e in _RUNEN:
        teile = [kasten([1, 0, 1], [15, 4, 15], "fuss"), kasten([3, 4, 3], [13, 16, 13], "stein"), kasten([3, 16, 3], [13, 24, 13], "stein"), kasten([2, 24, 2], [14, 26, 14], "gold"),
                 kasten([4, 26, 4], [12, 28, 12], "fuss")]
        rune = {"from": [2.9, 10, 2.9], "to": [13.1, 20, 13.1], "shade": False, "neoforge_data": {"block_light": 15, "sky_light": 15},
                "faces": {s: {"texture": "#rune", "uv": [0, 0, 16, 16]} for s in ("north", "south", "east", "west")}}
        js(os.path.join(mod_block, "siegelstein_" + e + ".json"), {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
                                                                   "textures": dict(grund, rune="fremde:block/siegelrune_" + e), "elements": teile + [rune]})
        varianten["element=" + e + ",gebrochen=false"] = {"model": "fremde:block/siegelstein_" + e}
        varianten["element=" + e + ",gebrochen=true"] = {"model": "fremde:block/siegelstein_gebrochen"}
    js(os.path.join(mod_block, "siegelstein_gebrochen.json"), {"parent": "minecraft:block/block", "textures": grund, "elements": [
        kasten([1, 0, 1], [15, 4, 15], "fuss"), kasten([3, 4, 3], [13, 8, 13], "riss"), kasten([3, 8, 3], [8, 11, 13], "riss"), kasten([8, 8, 3], [13, 9.5, 8], "riss"),
        kasten([11, 0, 12], [16, 3, 16], "riss"), kasten([0, 0, 0], [4, 2, 3], "gold")]})
    js(os.path.join(ASSETS, "blockstates", "siegelstein.json"), {"variants": varianten})


# Erstgeborene (13-echte-drachen.md, Abschnitt 19): Altar und Trophaeen aus Texturen des Grundspiels
_GLUT = {"feuer": "magma", "erde": "emerald_block", "wasser": "sea_lantern", "luft": "blue_ice", "licht": "glowstone", "dunkelheit": "crying_obsidian"}


def erstgeborene_modelle(mod_block, mod_item):
    def js(pfad, inhalt):
        os.makedirs(os.path.dirname(pfad), exist_ok=True)
        with open(pfad, "w", encoding="utf-8") as f:
            json.dump(inhalt, f, indent=2)

    def kasten(von, bis, tex, hell=False):
        mehr = {"shade": False, "neoforge_data": {"block_light": 15, "sky_light": 15}} if hell else {}
        return {"from": von, "to": bis, **mehr, "faces": {s: {"texture": "#" + tex} for s in ("north", "south", "east", "west", "up", "down")}}

    # Altar: Sockel, Schaft, Platte mit Mulde, an den Ecken goldene Krallen
    ecken = [(0, 0), (13, 0), (0, 13), (13, 13)]
    for aktiv in (False, True):
        js(os.path.join(mod_block, "drachenaltar" + ("_aktiv" if aktiv else "") + ".json"), {"parent": "minecraft:block/block", "textures": {
            "particle": "minecraft:block/polished_deepslate", "stein": "minecraft:block/deepslate_bricks", "platte": "minecraft:block/polished_deepslate", "gold": "minecraft:block/gold_block",
            "mulde": "minecraft:block/" + ("shroomlight" if aktiv else "crying_obsidian")}, "elements": [
                kasten([0, 0, 0], [16, 3, 16], "platte"), kasten([3, 3, 3], [13, 9, 13], "stein"), kasten([1, 9, 1], [15, 12, 15], "platte"),
                kasten([4, 12, 4], [12, 12.5, 12], "mulde", True)]
            + [kasten([x, 9.5, z], [x + 3, 14, z + 3], "gold") for x, z in ecken]
            + [kasten([2.5, 5, 6], [13.5, 7, 10], "gold"), kasten([6, 5, 2.5], [10, 7, 13.5], "gold")]})
    js(os.path.join(ASSETS, "blockstates", "drachenaltar.json"), {"variants": {"aktiv=false": {"model": "fremde:block/drachenaltar"}, "aktiv=true": {"model": "fremde:block/drachenaltar_aktiv"}}})
    js(os.path.join(mod_item, "drachenaltar.json"), {"parent": "fremde:block/drachenaltar"})
    # Haupt: schwarzer Schaedel auf goldenem Sockel, Augen, Rachen und Stirnkamm gluehen im Element. Blick nach Norden
    for e, glut in _GLUT.items():
        name = "trophaee_" + e
        js(os.path.join(mod_block, name + ".json"), {"parent": "minecraft:block/block", "textures": {
            "particle": "minecraft:block/blackstone", "sockel": "minecraft:block/polished_blackstone", "gold": "minecraft:block/gold_block", "schuppe": "minecraft:block/blackstone",
            "horn": "minecraft:block/basalt_side", "zahn": "minecraft:block/bone_block_side", "glut": "minecraft:block/" + glut}, "elements": [
                kasten([2, 0, 3], [14, 2, 15], "sockel"), kasten([3, 2, 4], [13, 3, 14], "gold"),
                # Schaedel, Schnauze, Unterkiefer, Rachen
                kasten([4, 5, 7], [12, 11, 14], "schuppe"), kasten([5, 7, 1], [11, 10, 7], "schuppe"), kasten([5, 3.5, 2], [11, 5, 12], "schuppe"), kasten([5.5, 5, 3], [10.5, 7, 12], "glut", True),
                # Brauen, Augen, Stirnkamm, Nuestern
                kasten([3.6, 9.5, 6.4], [6.5, 11.6, 10], "schuppe"), kasten([9.5, 9.5, 6.4], [12.4, 11.6, 10], "schuppe"),
                kasten([3.8, 8.2, 7.4], [4, 9.5, 9.4], "glut", True), kasten([12, 8.2, 7.4], [12.2, 9.5, 9.4], "glut", True),
                kasten([7.4, 10, 4], [8.6, 12, 13], "glut", True),
                kasten([5.4, 10, 1.6], [6.8, 10.8, 3], "schuppe"), kasten([9.2, 10, 1.6], [10.6, 10.8, 3], "schuppe"),
                # Hoerner nach hinten und oben, Zaehne
                {**kasten([3.4, 10, 11], [5.4, 12, 16], "horn"), "rotation": {"origin": [4.4, 11, 11], "axis": "x", "angle": 22.5}},
                {**kasten([10.6, 10, 11], [12.6, 12, 16], "horn"), "rotation": {"origin": [11.6, 11, 11], "axis": "x", "angle": 22.5}},
                kasten([5.1, 5.8, 1.3], [5.8, 7, 2], "zahn"), kasten([10.2, 5.8, 1.3], [10.9, 7, 2], "zahn"), kasten([5.1, 5.8, 4], [5.7, 7, 4.7], "zahn"), kasten([10.3, 5.8, 4], [10.9, 7, 4.7], "zahn"),
                kasten([5.1, 5, 2.4], [5.7, 6, 3.1], "zahn"), kasten([10.3, 5, 2.4], [10.9, 6, 3.1], "zahn")]})
        js(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {"facing=" + r: dict({"model": "fremde:block/" + name}, **({"y": y} if y else {}))
                                                                             for r, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        js(os.path.join(mod_item, name + ".json"), {"parent": "fremde:block/" + name})
    daten = os.path.join(os.path.dirname(os.path.dirname(ASSETS)), "data", "fremde", "loot_table", "blocks")
    for name in ["drachenaltar"] + ["trophaee_" + e for e in _GLUT]:
        js(os.path.join(daten, name + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": "fremde:" + name}],
                                                                                     "conditions": [{"condition": "minecraft:survives_explosion"}]}], "random_sequence": "fremde:blocks/" + name})
    # Urschuppe: graue Schuppe, die das Spiel im Ton des Elements faerbt, darueber ein ungefaerbter goldener Rand
    schuppe = ["................", "................", ".......aa.......", "......aabb......", ".....aabbbb.....", "....aabbbbcc....", "....abbbbbcc....", "...aabbdbbbcc...", "...abbddbbbcc...", "...abbbddbbcc...",
               "....bbbbdbcc....", "....bbbbbccc....", ".....bbbccc.....", "......bccc......", ".......cc.......", "................"]
    rand = ["................", ".......gg.......", "......g..h......", ".....g....h.....", "....g......h....", "...g........h...", "...g........h...", "..g..........h..", "..g..........h..", "..g..........h..",
            "...g........h...", "...g........h...", "....g......h....", ".....g....h.....", "......g..h......", ".......hh......."]
    male({"a": "#ffffff", "b": "#d0d0d0", "c": "#9a9a9a", "d": "#ffffff"}, schuppe).save(os.path.join(ASSETS, "textures", "item", "urschuppe.png"))
    male({"g": "#ffd860", "h": "#a87420"}, rand).save(os.path.join(ASSETS, "textures", "item", "urschuppe_rand.png"))
    js(os.path.join(mod_item, "urschuppe.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "fremde:item/urschuppe", "layer1": "fremde:item/urschuppe_rand"}})


def nest_modelle(mod_block):
    """Nest: Boden, Rand aus vier Balken mit abstehenden Aesten. Mit Jungem schauen Kopf, Hals und Ruecken heraus."""
    rand = [([1, 0, 1], [15, 2, 15]), ([0, 1, 0], [16, 5, 3]), ([0, 1, 13], [16, 5, 16]), ([0, 1, 3], [3, 5, 13]), ([13, 1, 3], [16, 5, 13]),
            ([2, 5, 0.5], [9, 6.5, 2]), ([8, 5, 14], [15, 6.5, 15.5]), ([0.5, 5, 6], [2, 6, 13]), ([14, 5, 3], [15.5, 6, 10])]
    leer = _stufenmodell(rand, "fremde:block/schwingennest_ast", "fremde:block/schwingennest_ast")

    def dazu(kaesten, tex):
        teile = _stufenmodell(kaesten, "fremde:block/schwingennest_" + tex, "fremde:block/schwingennest_" + tex)["elements"]
        for t in teile:
            for flaeche in t["faces"].values():
                flaeche["texture"] = "#" + tex
        return teile
    junges = dazu([([5, 2, 6], [11, 6, 12]), ([6.5, 5, 4.5], [9.5, 9, 7]), ([6, 8, 2], [10, 11, 6]), ([6.75, 8.2, 0], [9.25, 9.8, 2])], "haut")
    augen = dazu([([5.7, 9.4, 3], [6, 10.4, 4.2]), ([10, 9.4, 3], [10.3, 10.4, 4.2])], "auge")
    voll = dict(leer, elements=leer["elements"] + junges + augen, textures=dict(leer["textures"], haut="fremde:block/schwingennest_haut", auge="fremde:block/schwingennest_auge"))
    for name, inhalt in (("schwingennest", leer), ("schwingennest_junges", voll)):
        with open(os.path.join(mod_block, name + ".json"), "w", encoding="utf-8") as f:
            json.dump(inhalt, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "schwingennest.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"junges=false": {"model": "fremde:block/schwingennest"}, "junges=true": {"model": "fremde:block/schwingennest_junges"}}}, f, indent=2)



def greifenhorst_modelle(mod_block):
    """Horst der Greifvoegel: Geflecht mit hellen Federn, darin drei Eier. Gross (Sturmschwinge): hoeherer Rand, zwei dunkle Eier."""
    rand = [([1, 0, 1], [15, 2, 15]), ([0, 1, 0], [16, 4, 3]), ([0, 1, 13], [16, 4, 16]), ([0, 1, 3], [3, 4, 13]), ([13, 1, 3], [16, 4, 13]),
            ([3, 4, 0.5], [12, 5, 2]), ([5, 4, 14], [14, 5, 15.5]), ([0.5, 4, 4], [2, 5, 11]), ([14, 4, 6], [15.5, 5, 13])]
    hoch = [([0.5, 4, 0.5], [15.5, 6, 2.5]), ([0.5, 4, 13.5], [15.5, 6, 15.5]), ([0.5, 4, 2.5], [2.5, 6, 13.5]), ([13.5, 4, 2.5], [15.5, 6, 13.5]), ([4, 6, 1], [11, 7, 2]), ([14, 6, 5], [15, 7, 12])]
    klein_ei = [([4.5, 2, 5], [7, 5, 7.5]), ([8.5, 2, 4.5], [11, 5, 7]), ([6.5, 2, 9], [9, 5, 11.5])]
    gross_ei = [([4, 2, 4.5], [8, 7, 8.5]), ([8.5, 2, 8], [12.5, 7, 12])]
    for name, nest, eier, ton in (("greifenhorst", rand, klein_ei, "minecraft:block/bone_block_side"), ("greifenhorst_gross", rand + hoch, gross_ei, "minecraft:block/light_blue_terracotta")):
        modell = _stufenmodell(nest, "fremde:block/schwingennest_ast", "fremde:block/schwingennest_ast")
        for kasten, tex in [(k, "ei") for k in eier] + [(([11.5, 2, 10], [12.5, 2.6, 13]), "feder"), (([3.2, 2, 9], [6, 2.6, 10]), "feder")]:
            teil = _stufenmodell([kasten], "x", "x")["elements"][0]
            for flaeche in teil["faces"].values():
                flaeche["texture"] = "#" + tex
            modell["elements"].append(teil)
        modell["textures"].update(ei=ton, feder="minecraft:block/white_wool")
        with open(os.path.join(mod_block, name + ".json"), "w", encoding="utf-8") as f:
            json.dump(modell, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "greifenhorst.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"gross=false": {"model": "fremde:block/greifenhorst"}, "gross=true": {"model": "fremde:block/greifenhorst_gross"}}}, f, indent=2)

    def pool(was, von, bis, *bedingungen):
        return {"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": was, "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": von, "max": bis}}]}], "conditions": [*bedingungen, {"condition": "minecraft:survives_explosion"}]}
    gross = {"condition": "minecraft:block_state_property", "block": "fremde:greifenhorst", "properties": {"gross": "true"}}
    ziel = os.path.join(os.path.dirname(os.path.dirname(ASSETS)), "data", "fremde", "loot_table", "blocks", "greifenhorst.json")
    with open(ziel, "w", encoding="utf-8") as f:
        json.dump({"type": "minecraft:block", "pools": [pool("minecraft:stick", 3, 6), pool("fremde:windfeder", 1, 3),
                                                        pool("fremde:sturmschwingenfeder", 1, 1, gross, {"condition": "minecraft:random_chance", "chance": 0.25})],
                   "random_sequence": "fremde:blocks/greifenhorst"}, f, indent=2)


def totem_modell():
    """Ein Block Pfosten, darauf der Kopf bis zwei Bloecke Hoehe. Blick nach Norden."""
    def teil(von, bis, tex, drehung=None):
        sx, sy, sz = (min(16, bis[i] - von[i]) for i in range(3))
        uv = lambda b, h: {"texture": "#" + tex, "uv": [0, 0, b, h]}
        e = {"from": von, "to": bis, "faces": {"north": uv(sx, sy), "south": uv(sx, sy), "east": uv(sz, sy), "west": uv(sz, sy), "up": uv(sx, sz), "down": uv(sx, sz)}}
        if drehung:
            e["rotation"] = drehung
        return e
    dreh = lambda achse, winkel, um: {"origin": um, "axis": achse, "angle": winkel}
    teile = [teil([5, 0, 5], [11, 2, 11], "holz"), teil([6, 2, 6], [10, 19, 10], "holz"),
             # Querholz mit Knochen
             teil([1, 13, 7], [15, 15, 9], "holz"), teil([2, 8, 7.5], [3, 13, 8.5], "knochen"), teil([4, 10, 7.5], [5, 13, 8.5], "knochen"),
             teil([13, 8, 7.5], [14, 13, 8.5], "knochen"), teil([11, 10, 7.5], [12, 13, 8.5], "knochen"),
             # Kopf: Schaedel, Schnauze, Kiefer, Augen, Zaehne
             teil([4.5, 19, 4.5], [11.5, 25, 11.5], "schuppe"), teil([5.5, 21, 0.5], [10.5, 24, 4.5], "schuppe"), teil([5.5, 19.3, 1.5], [10.5, 20.3, 4.5], "schuppe"),
             teil([4.2, 22.5, 5.5], [4.5, 24, 7], "knochen"), teil([11.5, 22.5, 5.5], [11.8, 24, 7], "knochen"),
             teil([5.8, 20.2, 1], [6.4, 21, 1.6], "knochen"), teil([9.6, 20.2, 1], [10.2, 21, 1.6], "knochen"),
             # Kamm aus Federn
             teil([7.5, 25, 5], [8.5, 30, 7], "feder", dreh("x", -22.5, [8, 25, 6])), teil([7.5, 25, 8], [8.5, 31, 10], "feder", dreh("x", -22.5, [8, 25, 9])),
             teil([7.5, 23, 10.5], [8.5, 28, 12.5], "feder", dreh("x", -45, [8, 23, 11.5])),
             teil([4.5, 15, 7.5], [5.5, 19, 9], "feder", dreh("z", 22.5, [5, 15, 8])), teil([10.5, 15, 7.5], [11.5, 19, 9], "feder", dreh("z", -22.5, [11, 15, 8]))]
    return {"parent": "minecraft:block/block", "textures": {"particle": "fremde:block/totem_holz",
            **{t: "fremde:block/totem_" + t for t in ("holz", "schuppe", "feder", "knochen")}}, "elements": teile,
            "display": {"gui": {"rotation": [20, 145, 0], "translation": [0, -3.5, 0], "scale": [0.5, 0.5, 0.5]},
                        "ground": {"translation": [0, 1, 0], "scale": [0.25, 0.25, 0.25]}, "fixed": {"translation": [0, -4, 0], "scale": [0.5, 0.5, 0.5]},
                        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 1, 0], "scale": [0.3, 0.3, 0.3]},
                        "firstperson_righthand": {"rotation": [0, 135, 0], "translation": [0, -1, 0], "scale": [0.35, 0.35, 0.35]}}}


def krustenschild(tex_item):
    """Krustenschild: Masse und Aufteilung wie der Spiegelschild. Holz mit drei Schlackenplatten, dazwischen glimmt es."""
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = img.load()
    for y in range(22):
        for x in range(12):
            rand = x in (0, 11) or y in (0, 21)
            fuge = y in (7, 14) or (x == 6 and 7 < y < 14)
            ton = (x * 5 + y * 3 + x * y) % 7
            glut = fuge and (x * 3 + y) % 5 < 2
            px[x, y] = hexf("#211b19" if rand else "#ff8a2a" if glut else "#171211" if fuge else "#5e514a" if y in (1, 8, 15) else "#2c2421" if ton == 0 else "#3f3531")
            px[12 + x, y] = hexf("#3c2a18" if rand else "#6a4c2c" if x % 4 else "#54391f")
    for y in range(22, 32):
        for x in range(32):
            px[x, y] = hexf("#2c2421" if x < 16 else "#54391f" if (x + y) % 5 else "#46301a")
    img.save(os.path.join(tex_item, "krustenschild.png"))


def spiegelschild(mod_item, tex_item):
    """Spiegelschild: Masse und Haltung wie der Vanilla-Schild (den zeichnet das Spiel von Hand, deshalb hier als eigenes Modell).
    Textur 32 x 32: oben links die Vorderseite, daneben Rueckseite, unten Kante und Griff."""
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = img.load()
    for y in range(22):
        for x in range(12):
            rand = x in (0, 11) or y in (0, 21)
            leiste = x in (1, 10) or y in (1, 20)
            schraeg = (x + y) % 11
            px[x, y] = hexf("#4a4e56" if rand else "#8e949e" if leiste else "#f4fbff" if schraeg in (4, 5) else "#d6ecf6" if schraeg in (3, 6) else "#a8cede" if y < 13 else "#90b8cc")
            px[12 + x, y] = hexf("#3c2a18" if rand else "#6a4c2c" if x % 4 else "#54391f")
    for x, y in ((1, 1), (10, 1), (1, 20), (10, 20)):
        px[x, y] = hexf("#d8b04c")
    for y in range(22, 32):
        for x in range(32):
            px[x, y] = hexf("#6c7078" if x < 16 else "#54391f" if (x + y) % 5 else "#46301a")
    img.save(os.path.join(tex_item, "spiegelschild.png"))

    def f(u0, v0, u1, v1):
        return {"uv": [u0 / 2, v0 / 2, u1 / 2, v1 / 2], "texture": "#s"}
    kante, griff = f(0, 22, 12, 23), f(16, 22, 22, 28)
    teile = [{"from": [-6, -11, 1], "to": [6, 11, 2], "faces": {"south": f(0, 0, 12, 22), "north": f(12, 0, 24, 22), "up": kante, "down": kante,
                                                               "east": f(0, 22, 1, 32), "west": f(0, 22, 1, 32)}},
             {"from": [-1, -3, -5], "to": [1, 3, 1], "faces": {s: griff for s in ("north", "up", "down", "east", "west")}}]

    def lage(d, v, g=1):
        return {"rotation": d, "translation": v, "scale": [g, g, g]}
    gui = lage([15, -25, -5], [2, 3, 0], 0.65)
    ruhe = {"thirdperson_righthand": lage([0, 90, 0], [10, 6, -4]), "thirdperson_lefthand": lage([0, 90, 0], [10, 6, 12]),
            "firstperson_righthand": lage([0, 180, 5], [-10, 2, -10], 1.25), "firstperson_lefthand": lage([0, 180, 5], [10, 0, -10], 1.25),
            "gui": gui, "fixed": lage([0, 180, 0], [-4.5, 4.5, -5], 0.55), "ground": lage([0, 0, 0], [2, 4, 2], 0.25)}
    block = {"thirdperson_righthand": lage([45, 155, 0], [-3.49, 11, -2]), "thirdperson_lefthand": lage([45, 155, 0], [11.51, 7, 2.5]),
             "firstperson_righthand": lage([0, 180, -5], [-15, 5, -11], 1.25), "firstperson_lefthand": lage([0, 180, -5], [5, 5, -11], 1.25), "gui": gui}
    for schild in ("spiegelschild", "krustenschild"):
        tex = "fremde:item/" + schild
        for name, haltung, mehr in ((schild, ruhe, {"overrides": [{"predicate": {"blocking": 1}, "model": tex + "_block"}]}), (schild + "_block", block, {})):
            with open(os.path.join(mod_item, name + ".json"), "w", encoding="utf-8") as datei:
                json.dump({"gui_light": "front", "textures": {"s": tex, "particle": tex}, "display": haltung, "elements": teile, **mehr}, datei, indent=2)
    return img


def main():
    tex_item = os.path.join(ASSETS, "textures", "item")
    tex_block = os.path.join(ASSETS, "textures", "block")
    mod_item = os.path.join(ASSETS, "models", "item")
    mod_block = os.path.join(ASSETS, "models", "block")
    for d in (tex_item, tex_block, mod_item, mod_block, os.path.join(ASSETS, "blockstates")):
        os.makedirs(d, exist_ok=True)
    bilder = []
    for name, (pal, raster) in ITEMS.items():
        img = vanilla_umriss(male(pal, raster), raster)
        img.save(os.path.join(tex_item, name + ".png"))
        with open(os.path.join(mod_item, name + ".json"), "w", encoding="utf-8") as f:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "fremde:item/" + name}}, f, indent=2)
        bilder.append((name, img))
    tex_effekt = os.path.join(ASSETS, "textures", "mob_effect")
    os.makedirs(tex_effekt, exist_ok=True)
    for name, (pal, raster, strich) in EFFEKTE.items():
        symbol = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
        symbol.alpha_composite(male(pal, raster), (1, 1))
        if strich:
            # Riss: roter Schraegstrich quer ueber die Feder, mit dunklem Rand
            px = symbol.load()
            for i in range(3, 15):
                px[i, i] = hexf("#d83a2a")
                px[i + 1, i] = hexf("#d83a2a")
                if i + 2 < 18:
                    px[i + 2, i] = hexf("#5a1410")
        symbol.save(os.path.join(tex_effekt, name + ".png"))
        bilder.append(("effekt " + name, symbol))
    for name, (pal, raster) in BLOECKE.items():
        img = male(pal, raster)
        if name in BLOCKTON:
            zeichen, seed, weben = BLOCKTON[name]
            img = blockton(img, raster, zeichen, seed, weben=weben)
        # Durchscheinende Stellen (Modelle rendern translucent): Glas des Glutglases, Gelee ohne den Kern
        # Deckkraft je Zeichen: Rand dichter als die Flaeche, wie bei Vanilla-Honig und -Glas (Stilpruefung 2026-12-15)
        durch = {"glutglas_block": {"g": 80, "w": 110, "f": 130, "h": 190, "o": 200},
                 "lichtgelee_block": {"a": 140, "e": 205, "h": 200, "d": 215}}.get(name)
        if durch:
            px = img.load()
            for y in range(16):
                for x in range(16):
                    if raster[y][x] in durch:
                        r, g, b, _ = px[x, y]
                        px[x, y] = (r, g, b, durch[raster[y][x]])
        img.save(os.path.join(tex_block, name + ".png"))
        bilder.append((name, img))
    # Knochenhort: flacher Haufen (6 px hoch) mit zwei Knochen obenauf
    modell = {
        "parent": "minecraft:block/block",
        "textures": {"particle": "fremde:block/knochenhort_oben", "oben": "fremde:block/knochenhort_oben", "seite": "fremde:block/knochenhort_seite"},
        "elements": [
            {"from": [1, 0, 1], "to": [15, 4, 15], "faces": {
                "up": {"texture": "#oben", "uv": [1, 1, 15, 15]}, "down": {"texture": "#oben", "uv": [1, 1, 15, 15], "cullface": "down"},
                "north": {"texture": "#seite", "uv": [1, 12, 15, 16]}, "south": {"texture": "#seite", "uv": [1, 12, 15, 16]},
                "east": {"texture": "#seite", "uv": [1, 12, 15, 16]}, "west": {"texture": "#seite", "uv": [1, 12, 15, 16]}}},
            {"from": [3, 4, 4], "to": [12, 6, 6], "rotation": {"origin": [8, 4, 8], "axis": "y", "angle": 22.5}, "faces": {
                f: {"texture": "#oben", "uv": [8, 8, 12, 9]} for f in ("up", "down", "north", "south", "east", "west")}},
            {"from": [5, 4, 9], "to": [13, 5.5, 11], "rotation": {"origin": [8, 4, 8], "axis": "y", "angle": -45}, "faces": {
                f: {"texture": "#oben", "uv": [8, 8, 12, 9]} for f in ("up", "down", "north", "south", "east", "west")}},
        ]}
    with open(os.path.join(mod_block, "knochenhort.json"), "w", encoding="utf-8") as f:
        json.dump(modell, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "knochenhort.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"": {"model": "fremde:block/knochenhort"}}}, f, indent=2)
    # Honigvorrat des Aschbaeren: Wabenhaufen mit Honigklecks, nur Vanilla-Texturen
    def seiten(tex_seite, tex_oben, h):
        return {"up": {"texture": tex_oben}, "down": {"texture": tex_oben, "cullface": "down"},
                **{s: {"texture": tex_seite, "uv": [0, 16 - h, 16, 16]} for s in ("north", "south", "east", "west")}}
    with open(os.path.join(mod_block, "honigvorrat.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:block/block",
                   "textures": {"particle": "minecraft:block/honeycomb_block", "wabe": "minecraft:block/honeycomb_block",
                                "honig": "minecraft:block/honey_block_top", "seite": "minecraft:block/honey_block_side"},
                   "elements": [{"from": [1, 0, 1], "to": [15, 4, 15], "faces": seiten("#wabe", "#wabe", 4)},
                                {"from": [3, 4, 2], "to": [12, 7, 10], "faces": seiten("#wabe", "#wabe", 3)},
                                {"from": [8, 4, 9], "to": [14, 6, 14], "faces": seiten("#seite", "#honig", 2)}]}, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "honigvorrat.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"gross=false": {"model": "fremde:block/honigvorrat"}, "gross=true": {"model": "fremde:block/honigvorrat"}}}, f, indent=2)
    with open(os.path.join(mod_block, "vogelscheuche.json"), "w", encoding="utf-8") as f:
        json.dump(vogelscheuche_modell(), f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "vogelscheuche.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"facing=" + r: {"model": "fremde:block/vogelscheuche", **({"y": w} if w else {})}
                                for r, w in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}, f, indent=2)
    with open(os.path.join(mod_item, "vogelscheuche.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "fremde:block/vogelscheuche", "display": {
            "gui": {"rotation": [30, 225, 0], "translation": [0, -3.5, 0], "scale": [0.45, 0.45, 0.45]},
            "ground": {"translation": [0, 2, 0], "scale": [0.3, 0.3, 0.3]},
            "fixed": {"translation": [0, -3, 0], "scale": [0.45, 0.45, 0.45]},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 1, 0], "scale": [0.3, 0.3, 0.3]},
            "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.3, 0.3, 0.3]}}}, f, indent=2)
    # Strohwaechterkopf: Sackleinen-Kopf mit Strohhut (Hutkrempe und Krone aus Heu), Gesicht nach Norden
    kopf = {
        "parent": "minecraft:block/block",
        "textures": {"particle": "fremde:block/strohwaechterkopf_seite", "seite": "fremde:block/strohwaechterkopf_seite",
                     "gesicht": "fremde:block/strohwaechterkopf_gesicht", "stroh": "minecraft:block/hay_block_side",
                     "strohoben": "minecraft:block/hay_block_top"},
        "elements": [
            quader([3, 0, 3], [13, 10, 13], "#seite", uv=[3, 2, 13, 12], vorne="#gesicht", uv_oben=[3, 3, 13, 13]),
            quader([1, 10, 1], [15, 11, 15], "#stroh", uv=[1, 0, 15, 1], oben="#strohoben", uv_oben=[1, 1, 15, 15]),
            quader([4, 11, 4], [12, 15, 12], "#stroh", uv=[4, 2, 12, 6], oben="#strohoben", uv_oben=[4, 4, 12, 12]),
        ]}
    kopf["elements"][0]["faces"]["north"]["uv"] = [3, 2, 13, 12]
    with open(os.path.join(mod_block, "strohwaechterkopf.json"), "w", encoding="utf-8") as f:
        json.dump(kopf, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "strohwaechterkopf.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"facing=" + r: {"model": "fremde:block/strohwaechterkopf", **({"y": w} if w else {})}
                                for r, w in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}, f, indent=2)
    with open(os.path.join(mod_item, "strohwaechterkopf.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "fremde:block/strohwaechterkopf"}, f, indent=2)
    # Glimmsporen: Kreuzmodell wie eine Pflanze, durchscheinende Stellen ausgeschnitten
    with open(os.path.join(mod_block, "glimmsporen.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:block/cross", "render_type": "minecraft:cutout",
                   "textures": {"cross": "fremde:block/glimmsporen", "particle": "fremde:block/glimmsporen"}}, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "glimmsporen.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"": {"model": "fremde:block/glimmsporen"}}}, f, indent=2)
    with open(os.path.join(mod_item, "glimmsporen.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "fremde:block/glimmsporen"}}, f, indent=2)
    # Glutfeuer: Vanilla-Feuermodell (Boden), ausgeschnitten gerendert
    with open(os.path.join(mod_block, "glutfeuer.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:block/template_fire_floor", "render_type": "minecraft:cutout",
                   "textures": {"particle": "minecraft:block/fire_0", "fire": "minecraft:block/fire_0"}}, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "glutfeuer.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"": {"model": "fremde:block/glutfeuer"}}}, f, indent=2)
    # Glutglas: Glas mit Korken, 6x10 Pixel; durchscheinend gerendert
    glas = {
        "parent": "minecraft:block/block", "render_type": "minecraft:translucent", "ambientocclusion": False,
        "textures": {"particle": "fremde:block/glutglas_block", "glas": "fremde:block/glutglas_block"},
        "elements": [
            {"from": [7, 1, 7], "to": [9, 5, 9], "shade": False, "faces": {f: {"texture": "#glas", "uv": [11, 5, 13, 9]}
                                                                           for f in ("north", "south", "east", "west", "up", "down")}},
            {"from": [5, 0, 5], "to": [11, 8, 11], "faces": {
                "north": {"texture": "#glas", "uv": [5, 4, 11, 12]}, "south": {"texture": "#glas", "uv": [5, 4, 11, 12]},
                "east": {"texture": "#glas", "uv": [5, 4, 11, 12]}, "west": {"texture": "#glas", "uv": [5, 4, 11, 12]},
                "up": {"texture": "#glas", "uv": [5, 4, 11, 10]}, "down": {"texture": "#glas", "uv": [5, 10, 11, 16], "cullface": "down"}}},
            {"from": [6, 8, 6], "to": [10, 10, 10], "faces": {f: {"texture": "#glas", "uv": [4, 0, 8, 2]}
                                                              for f in ("north", "south", "east", "west", "up", "down")}},
        ]}
    with open(os.path.join(mod_block, "glutglas.json"), "w", encoding="utf-8") as f:
        json.dump(glas, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "glutglas.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"": {"model": "fremde:block/glutglas"}}}, f, indent=2)
    # Fossilsplitter: flach am Boden (1 Pixel), dreht sich in Blickrichtung
    fossil = {
        "parent": "minecraft:block/block", "render_type": "minecraft:cutout",
        "textures": {"particle": "fremde:block/fossilsplitter", "fossil": "fremde:block/fossilsplitter"},
        "elements": [{"from": [0, 0.1, 0], "to": [16, 1, 16], "faces": {
            "up": {"texture": "#fossil", "uv": [0, 0, 16, 16]}, "down": {"texture": "#fossil", "uv": [0, 16, 16, 0], "cullface": "down"}}}]}
    with open(os.path.join(mod_block, "fossilsplitter.json"), "w", encoding="utf-8") as f:
        json.dump(fossil, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "fossilsplitter.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"facing=" + r: {"model": "fremde:block/fossilsplitter", **({"y": w} if w else {})}
                                for r, w in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}, f, indent=2)
    with open(os.path.join(mod_item, "fossilsplitter.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "fremde:block/fossilsplitter"}}, f, indent=2)
    # Lichtgelee: Geleeklumpen 8x6 mit hellem Kern, durchscheinend; steht auch unter Wasser
    gelee = {
        "parent": "minecraft:block/block", "render_type": "minecraft:translucent", "ambientocclusion": False,
        "textures": {"particle": "fremde:block/lichtgelee_block", "gelee": "fremde:block/lichtgelee_block"},
        "elements": [
            {"from": [6.5, 1, 6.5], "to": [9.5, 4, 9.5], "shade": False, "faces": {f: {"texture": "#gelee", "uv": [0, 11, 3, 14]}
                                                                                  for f in ("north", "south", "east", "west", "up", "down")}},
            {"from": [4, 0, 4], "to": [12, 6, 12], "faces": {
                "north": {"texture": "#gelee", "uv": [4, 10, 12, 16]}, "south": {"texture": "#gelee", "uv": [4, 10, 12, 16]},
                "east": {"texture": "#gelee", "uv": [4, 10, 12, 16]}, "west": {"texture": "#gelee", "uv": [4, 10, 12, 16]},
                "up": {"texture": "#gelee", "uv": [4, 2, 12, 10]}, "down": {"texture": "#gelee", "uv": [4, 2, 12, 10], "cullface": "down"}}},
        ]}
    with open(os.path.join(mod_block, "lichtgelee.json"), "w", encoding="utf-8") as f:
        json.dump(gelee, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "lichtgelee.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"waterlogged=" + w: {"model": "fremde:block/lichtgelee"} for w in ("false", "true")}}, f, indent=2)
    # Reiflaterne: Vanilla-Laternenmodell mit eigener Textur (stehend und haengend)
    for name, vorlage in (("grubenlampe", "template_lantern"), ("grubenlampe_haengend", "template_hanging_lantern")):
        with open(os.path.join(mod_block, name + ".json"), "w", encoding="utf-8") as f:
            json.dump({"parent": "minecraft:block/" + vorlage, "render_type": "minecraft:cutout", "textures": {"lantern": "fremde:block/grubenlampe"}}, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "grubenlampe.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {f"hanging={h},waterlogged={w}": {"model": "fremde:block/grubenlampe" + ("_haengend" if h == "true" else "")}
                                for h in ("false", "true") for w in ("false", "true")}}, f, indent=2)
    for tex in ("falterlaterne", "falterlaterne_matt"):
        for endung, vorlage in (("", "template_lantern"), ("_haengend", "template_hanging_lantern")):
            with open(os.path.join(mod_block, tex + endung + ".json"), "w", encoding="utf-8") as f:
                json.dump({"parent": "minecraft:block/" + vorlage, "render_type": "minecraft:cutout", "textures": {"lantern": "fremde:block/" + tex}}, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "falterlaterne.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {f"hanging={h},unruhe={u},waterlogged={w}": {"model": "fremde:block/falterlaterne" + ("_matt" if u == 2 else "") + ("_haengend" if h == "true" else "")}
                                for h in ("false", "true") for u in (0, 1, 2) for w in ("false", "true")}}, f, indent=2)
    for name, vorlage in (("reiflaterne", "template_lantern"), ("reiflaterne_haengend", "template_hanging_lantern")):
        with open(os.path.join(mod_block, name + ".json"), "w", encoding="utf-8") as f:
            json.dump({"parent": "minecraft:block/" + vorlage, "render_type": "minecraft:cutout",
                       "textures": {"lantern": "fremde:block/reiflaterne"}}, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "reiflaterne.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {f"hanging={h},waterlogged={w}": {"model": "fremde:block/reiflaterne" + ("_haengend" if h == "true" else "")}
                                for h in ("false", "true") for w in ("false", "true")}}, f, indent=2)
    # Hainbluete: Kreuzmodell wie eine Blume
    with open(os.path.join(mod_block, "hainbluete.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:block/cross", "render_type": "minecraft:cutout",
                   "textures": {"cross": "fremde:block/hainbluete", "particle": "fremde:block/hainbluete"}}, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "hainbluete.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"": {"model": "fremde:block/hainbluete"}}}, f, indent=2)
    with open(os.path.join(mod_item, "hainbluete.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "fremde:block/hainbluete"}}, f, indent=2)
    # Kryptiden: Spur (flach, drei Formen), Lichtnische (Mulde in gestampftem Lehm), Kreuzstumpf (Saeule)
    for form, tex in enumerate(("spur_gross", "spur_klein", "spur_pfote")):
        with open(os.path.join(mod_block, tex + ".json"), "w", encoding="utf-8") as f:
            json.dump({"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False,
                       "textures": {"particle": "minecraft:block/dirt", "spur": "fremde:block/" + tex},
                       "elements": [{"from": [0, 0.05, 0], "to": [16, 0.1, 16], "faces": {"up": {"texture": "#spur", "uv": [0, 0, 16, 16]}}}]},
                      f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "spur.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {f"facing={r},form={n}": {"model": "fremde:block/" + t, **({"y": w} if w else {})}
                                for r, w in (("north", 0), ("east", 90), ("south", 180), ("west", 270))
                                for n, t in enumerate(("spur_gross", "spur_klein", "spur_pfote"))}}, f, indent=2)
    # Buessermal: ein Haufen Steine aus Schwarzstein, einer davon mit Gold
    steine = [([3, 0, 3], [9, 4, 8], "s"), ([8, 0, 5], [13, 3, 11], "s"), ([4, 0, 8], [9, 3, 13], "g"), ([5, 3, 6], [10, 6, 10], "s"), ([6, 6, 7], [9, 8, 9], "s")]
    with open(os.path.join(mod_block, "buessermal.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:block/block", "textures": {"particle": "minecraft:block/blackstone", "s": "minecraft:block/blackstone", "g": "minecraft:block/gilded_blackstone"},
                   "elements": [{"from": a, "to": b, "faces": {r: {"texture": "#" + t} for r in ("north", "south", "east", "west", "up", "down")}} for a, b, t in steine]}, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "buessermal.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"": [{"model": "fremde:block/buessermal", **({"y": w} if w else {})} for w in (0, 90, 180, 270)]}}, f, indent=2)
    # Blutleerer Kadaver (Ziegensauger): liegt auf der Seite, Kopf nach Norden, zwei Einstiche am Hals
    def fleisch(von, bis, t="#fell"):
        return {"from": von, "to": bis, "faces": {s: {"texture": t, "uv": [1, 1, 9, 7]} for s in ("north", "south", "east", "west", "up", "down")}}
    with open(os.path.join(mod_block, "kadaver.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:block/block", "textures": {"particle": "fremde:block/kadaver", "fell": "fremde:block/kadaver", "kopf": "fremde:block/kadaver_kopf"},
                   "elements": [fleisch([4, 0, 5], [12, 5, 15]), fleisch([5, 5, 6], [11, 6, 14]), fleisch([6, 0, 3], [10, 4, 5]),
                                {"from": [5, 0, -2], "to": [10, 4, 3], "faces": dict({s: {"texture": "#fell", "uv": [1, 1, 6, 5]} for s in ("north", "south", "east", "west", "down")},
                                                                                     up={"texture": "#kopf", "uv": [0, 0, 16, 16]})},
                                fleisch([12, 0, 6], [17, 2, 8]), fleisch([12, 1, 8.5], [16, 3, 10.5]), fleisch([12, 0, 12], [17, 2, 14]),
                                fleisch([3, 0, 1], [5, 1, 3])]}, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "kadaver.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {f"facing={r},form={n}": {"model": "fremde:block/kadaver", **({"y": w} if w else {})}
                                for r, w in (("north", 0), ("east", 90), ("south", 180), ("west", 270)) for n in range(3)}}, f, indent=2)
    with open(os.path.join(mod_item, "kadaver.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "fremde:block/kadaver"}, f, indent=2)
    lehm = "minecraft:block/packed_mud"
    def wuerfel(von, bis, cull=()):
        return {"from": von, "to": bis, "faces": {s: {"texture": "#lehm", **({"cullface": s} if s in cull else {})}
                                                for s in ("north", "south", "east", "west", "up", "down")}}
    nische = {"parent": "minecraft:block/block", "textures": {"particle": lehm, "lehm": lehm, "russ": "minecraft:block/mud"},
              "elements": [wuerfel([0, 0, 0], [16, 5, 16], ("down", "east", "west", "south")),
                           wuerfel([0, 11, 0], [16, 16, 16], ("up", "east", "west", "south")),
                           wuerfel([0, 5, 0], [5, 11, 16], ("west", "south")),
                           wuerfel([11, 5, 0], [16, 11, 16], ("east", "south")),
                           {"from": [5, 5, 6], "to": [11, 11, 16], "faces": {"north": {"texture": "#russ"}, "south": {"texture": "#lehm", "cullface": "south"}}}]}
    with open(os.path.join(mod_block, "lichtnische.json"), "w", encoding="utf-8") as f:
        json.dump(nische, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "lichtnische.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"facing=" + r: {"model": "fremde:block/lichtnische", **({"y": w} if w else {})}
                                for r, w in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}, f, indent=2)
    with open(os.path.join(mod_item, "lichtnische.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "fremde:block/lichtnische"}, f, indent=2)
    def glasteil(von, bis, seite, oben=None, **mehr):
        flaechen = {s: {"texture": "#glas", "uv": seite} for s in ("north", "south", "east", "west")}
        if oben:
            flaechen.update({s: {"texture": "#glas", "uv": oben} for s in ("up", "down")})
        return {"from": von, "to": bis, "faces": flaechen, **mehr}
    stimme = [{"from": von, "to": bis, "shade": False, "rotation": {"origin": [8, 1, 8], "axis": "y", "angle": 45},
               "faces": {s: {"texture": "#glas", "uv": [8, 8, 12, 15]} for s in seiten}}
              for von, bis, seiten in (([6, 1, 8], [10, 8, 8], ("north", "south")), ([8, 1, 6], [8, 8, 10], ("east", "west")))]
    with open(os.path.join(mod_block, "stimmenglas.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"particle": "fremde:block/stimmenglas", "glas": "fremde:block/stimmenglas"},
                   "elements": [glasteil([5, 0, 5], [11, 9, 11], [0, 0, 6, 9], [0, 10, 6, 16]), glasteil([6, 9, 6], [10, 10, 10], [8, 0, 12, 1]),
                                glasteil([6, 10, 6], [10, 12, 10], [8, 2, 12, 4], [8, 4, 12, 8]), *stimme]}, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "stimmenglas.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"": {"model": "fremde:block/stimmenglas"}}}, f, indent=2)
    with open(os.path.join(mod_block, "kreuzstumpf.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:block/cube_column", "textures": {"end": "fremde:block/kreuzstumpf_oben", "side": "minecraft:block/oak_log"}},
                  f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "kreuzstumpf.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"": {"model": "fremde:block/kreuzstumpf"}}}, f, indent=2)
    with open(os.path.join(mod_item, "kreuzstumpf.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "fremde:block/kreuzstumpf"}, f, indent=2)
    with open(os.path.join(mod_block, "schuppentotem.json"), "w", encoding="utf-8") as f:
        json.dump(totem_modell(), f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "schuppentotem.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"facing=" + r: {"model": "fremde:block/schuppentotem", **({"y": w} if w else {})}
                                for r, w in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}, f, indent=2)
    with open(os.path.join(mod_item, "schuppentotem.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "fremde:block/schuppentotem"}, f, indent=2)
    drachenbloecke(mod_block, mod_item)
    spiegelschild(mod_item, tex_item)
    krustenschild(tex_item)
    # Falkennest: flacher Boden und ein Ring aus Zweigen (4 px hoch), mit Ei in der Mulde (ei=true)
    def kasten(von, bis, tex_oben, tex_seite, uv_oben=None, uv_seite=None):
        oben = {"texture": tex_oben, **({"uv": uv_oben} if uv_oben else {})}
        seite = {"texture": tex_seite, **({"uv": uv_seite} if uv_seite else {})}
        return {"from": von, "to": bis, "faces": {
            "up": oben, "down": {**oben, **({"cullface": "down"} if von[1] == 0 else {})},
            **{f: dict(seite) for f in ("north", "south", "east", "west")}}}
    nest = [kasten([1, 0, 1], [15, 1, 15], "#oben", "#seite"),
            kasten([0, 0, 0], [16, 4, 3], "#oben", "#seite"), kasten([0, 0, 13], [16, 4, 16], "#oben", "#seite"),
            kasten([0, 0, 3], [3, 4, 13], "#oben", "#seite"), kasten([13, 0, 3], [16, 4, 13], "#oben", "#seite")]
    ei = [kasten([6, 1, 6], [10, 6, 10], "#ei", "#ei", [6, 6, 10, 10], [6, 6, 10, 11]),
          kasten([6.5, 6, 6.5], [9.5, 7, 9.5], "#ei", "#ei", [6.5, 6.5, 9.5, 9.5], [6.5, 4, 9.5, 5])]
    for name, teile, ei_tex in (("falkennest", nest, "falkenei_0"), ("falkennest_ei", nest + ei, "falkenei_0"),
                                ("falkennest_ei_weiss", nest + ei, "weissfalkenei_0")):
        with open(os.path.join(mod_block, name + ".json"), "w", encoding="utf-8") as f:
            json.dump({"parent": "minecraft:block/block",
                       "textures": {"particle": "fremde:block/falkennest_oben", "oben": "fremde:block/falkennest_oben",
                                    "seite": "fremde:block/falkennest_seite", "ei": "fremde:block/" + ei_tex},
                       "elements": teile}, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "falkennest.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"ei=true,weiss=false": {"model": "fremde:block/falkennest_ei"},
                                "ei=true,weiss=true": {"model": "fremde:block/falkennest_ei_weiss"},
                                "ei=false,weiss=false": {"model": "fremde:block/falkennest"},
                                "ei=false,weiss=true": {"model": "fremde:block/falkennest"}}}, f, indent=2)
    # Falkenei: Ei aus zwei Kaesten, Risse je Brutstufe
    for stufe in range(3):
        with open(os.path.join(mod_block, "falkenei_" + str(stufe) + ".json"), "w", encoding="utf-8") as f:
            json.dump({"parent": "minecraft:block/block",
                       "textures": {"particle": "fremde:block/falkenei_" + str(stufe), "ei": "fremde:block/falkenei_" + str(stufe)},
                       "elements": [kasten([5, 0, 5], [11, 6, 11], "#ei", "#ei", [5, 5, 11, 11], [5, 6, 11, 12]),
                                    kasten([5.5, 6, 5.5], [10.5, 8, 10.5], "#ei", "#ei", [5.5, 5.5, 10.5, 10.5], [5.5, 4, 10.5, 6])]},
                      f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "falkenei.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"schlupf=" + str(st): {"model": "fremde:block/falkenei_" + str(st)} for st in range(3)}}, f, indent=2)
    # Weissfalken-Ei: gleiche Form, weisse Schale
    for stufe in range(3):
        with open(os.path.join(mod_block, "weissfalkenei_" + str(stufe) + ".json"), "w", encoding="utf-8") as f:
            json.dump({"parent": "fremde:block/falkenei_" + str(stufe),
                       "textures": {"particle": "fremde:block/weissfalkenei_" + str(stufe), "ei": "fremde:block/weissfalkenei_" + str(stufe)}},
                      f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "weissfalkenei.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"schlupf=" + str(st): {"model": "fremde:block/weissfalkenei_" + str(st)} for st in range(3)}}, f, indent=2)
    # Perlmutt: voller Block
    with open(os.path.join(mod_block, "perlmutt.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:block/cube_all", "textures": {"all": "fremde:block/perlmutt"}}, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "perlmutt.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"": {"model": "fremde:block/perlmutt"}}}, f, indent=2)
    with open(os.path.join(mod_item, "perlmutt.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "fremde:block/perlmutt"}, f, indent=2)
    # Prismenkristall: leuchtender Deko-Block
    with open(os.path.join(mod_block, "prismenkristall.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:block/cube_all", "textures": {"all": "fremde:block/prismenkristall"}}, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "prismenkristall.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"": {"model": "fremde:block/prismenkristall"}}}, f, indent=2)
    with open(os.path.join(mod_item, "prismenkristall.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "fremde:block/prismenkristall"}, f, indent=2)
    # Riesenknochenblock: Saeule wie der Knochenblock, in drei Richtungen setzbar
    with open(os.path.join(mod_block, "riesenknochenblock.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:block/cube_column", "textures": {"end": "fremde:block/riesenknochenblock_oben",
                                                                        "side": "fremde:block/riesenknochenblock_seite"}}, f, indent=2)
    with open(os.path.join(ASSETS, "blockstates", "riesenknochenblock.json"), "w", encoding="utf-8") as f:
        json.dump({"variants": {"axis=x": {"model": "fremde:block/riesenknochenblock", "x": 90, "y": 90},
                                "axis=y": {"model": "fremde:block/riesenknochenblock"},
                                "axis=z": {"model": "fremde:block/riesenknochenblock", "x": 90}}}, f, indent=2)
    with open(os.path.join(mod_item, "riesenknochenblock.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "fremde:block/riesenknochenblock"}, f, indent=2)
    vorschau(bilder)


def vorschau(bilder):
    s = 8
    je_zeile = 12
    zeilen = (len(bilder) + je_zeile - 1) // je_zeile
    breite = min(len(bilder), je_zeile) * (16 * s + 24) + 24
    bild = Image.new("RGB", (breite, zeilen * (16 * s + 60) + 10), (32, 30, 28))
    d = ImageDraw.Draw(bild)
    try:
        schrift = ImageFont.truetype("arial.ttf", 14)
    except OSError:
        schrift = ImageFont.load_default()
    for i, (name, img) in enumerate(bilder):
        x = 24 + (i % je_zeile) * (16 * s + 24)
        y = 20 + (i // je_zeile) * (16 * s + 60)
        hinter = Image.new("RGBA", (16 * s, 16 * s), (58, 54, 50, 255))
        hinter.alpha_composite(img.resize((16 * s, 16 * s), Image.NEAREST))
        bild.paste(hinter.convert("RGB"), (x, y))
        d.text((x, y + 16 * s + 8), name, fill=(230, 225, 210), font=schrift)
    bild.save(os.path.join(BILDER, "gegenstaende.png"))


if __name__ == "__main__":
    main()
