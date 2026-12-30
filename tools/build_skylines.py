"""Draws the skyline of each emirate as a one-colour Android vector (640x150, ground at the bottom). Usage: build_skylines.py [preview.html]"""
import sys
from pathlib import Path
G = 150
def rect(x, w, h, base=G): return f"M{x} {base}v{-h}h{w}v{h}z"
def poly(*p): return "M" + "L".join(f"{x} {y}" for x, y in p) + "z"
def dome(x, r, base, tip=10):
    """An onion dome with its finial, standing on height base."""
    return (f"M{x-r} {base}C{x-r*1.28:.1f} {base-r*.75:.1f} {x-r*.62:.1f} {base-r*1.12:.1f} {x} {base-r*1.42:.1f}"
            f"C{x+r*.62:.1f} {base-r*1.12:.1f} {x+r*1.28:.1f} {base-r*.75:.1f} {x+r} {base}z" + f"M{x-.9} {base-r*1.3:.1f}v{-r*.12-tip:.1f}h1.8v{r*.12+tip:.1f}z")
def half(x, r, base): return f"M{x-r} {base}A{r} {r} 0 0 1 {x+r} {base}z"
def minaret(x, h, w=9):
    t = G - h
    return (rect(x - w/2, w, h*.42) + rect(x - w*.75, w*1.5, 3, G - h*.42) + rect(x - w*.36, w*.72, h*.3, G - h*.42)
            + rect(x - w*.6, w*1.2, 3, G - h*.72) + rect(x - w*.24, w*.48, h*.14, G - h*.72) + dome(x, w*.34, G - h*.86, h*.08))
def arches(x, w, n, h):
    """A wall with pointed openings."""
    step, s = w / n, rect(x, w, h)
    for i in range(n):
        m = x + step * (i + .5); a = step * .3
        s += f"M{m-a:.1f} {G}v{-h*.42:.1f}Q{m-a:.1f} {G-h*.66:.1f} {m:.1f} {G-h*.78:.1f}Q{m+a:.1f} {G-h*.66:.1f} {m+a:.1f} {G-h*.42:.1f}v{h*.42:.1f}z"
    return s
def fort(x, w, h):
    s = rect(x, w, h)
    for i in range(int(w // 8)): s += rect(x + 2 + i * 8, 4.5, 5, G - h)
    return s
def tower(x, w, h):
    s = poly((x, G), (x + w*.1, G - h), (x + w*.9, G - h), (x + w, G))
    for i in range(int(w*.8 // 7)): s += rect(x + w*.1 + 1 + i * 7, 4, 5, G - h)
    return s
def palm(x, h):
    y = G - h; s = f"M{x-1.6} {G}Q{x+2} {G-h/2} {x-.8} {y}h2.4Q{x+5} {G-h/2} {x+1.8} {G}z"
    for dx, dy in ((-17, 7), (-14, -5), (-5, -12), (6, -12), (15, -5), (18, 7)): s += f"M{x} {y}Q{x+dx*.5} {y+dy-7} {x+dx} {y+dy}Q{x+dx*.45} {y+dy*.4+1} {x} {y+2.5}z"
    return s
def ridge(*p): return poly((0, G), *p, (640, G))

khalifa = "M298 150V112l3-3V88l4-4V64l4-4V42l3-3V24l2.5-3V-0h1.6V21l2.5 3v15l3 3v18l4 4v20l4 4v21l3 3v38z"
sail = "M150 150C148 112 155 78 176 50V44h2v6C190 80 194 112 192 150zM171 62h-9l3-4h7z"
SKY = {
 "dubai": [(.5, [rect(60,20,38), rect(84,16,54), rect(104,24,34), rect(206,18,58), rect(228,14,44), rect(346,16,60), rect(366,22,44), rect(392,14,70), rect(410,20,50), rect(502,20,46), rect(526,16,64), rect(546,26,36), rect(576,16,28)]),
           (1, [khalifa, sail, "M246 150V70l14-20v100zM264 150V60l14-20v110z", "M440 150V66h42v84h-7V77h-28v73z", rect(120,16,26), rect(284,12,34), rect(332,14,38), rect(426,10,28), rect(490,10,24)])],
 "abudhabi": [(.5, [dome(210,14,112,5), dome(430,14,112,5), dome(268,17,104,6), dome(372,17,104,6)]),
           (1, [arches(120,400,20,30), rect(270,100,46), rect(292,56,58), dome(320,30,92,12), dome(276,13,104,6), dome(364,13,104,6), *[dome(x,8,120,3) for x in (145,170,195,235,405,445,470,495)],
                minaret(112,128), minaret(528,128), minaret(222,112,8), minaret(418,112,8)])],
 "sharjah": [(.5, [rect(70,22,46), rect(96,18,62), rect(118,24,38), rect(488,20,56), rect(512,24,40), rect(540,18,64), rect(562,24,34)]),
           (1, [arches(232,176,11,28), rect(262,116,44), rect(284,72,60), half(320,31,90), "M319 60h2v-14h-2z", half(279,19,106), half(361,19,106), half(250,13,122), half(390,13,122), minaret(216,132,7), minaret(424,132,7), palm(176,36), palm(464,36), palm(150,28), palm(482,26)])],
 "ajman": [(.5, [palm(116,58), palm(140,46), palm(500,54), palm(524,42)]),
           (1, [fort(210,220,36), tower(188,44,70), tower(408,44,70), rect(296,48,52), fort(296,48,58), rect(304,8,18,92), rect(328,8,18,92), rect(300,40,5,74), "M520 142h78q-8 8-16 8h-48q-10 0-14-8zM556 142V84h2v58zM559 88q30 22 28 48h-28zM553 96v40h-22q4-24 22-40z"])],
 "rasalkhaimah": [(.45, [ridge((46,70),(92,88),(150,40),(196,66),(262,12),(312,44),(362,18),(420,58),(478,34),(540,74),(596,56))]),
           (1, [ridge((60,106),(120,120),(182,84),(226,104),(284,70),(330,100),(392,78),(446,110),(512,88),(570,118)), poly((370,96),(373,62),(397,62),(400,96)), rect(373,5,5,62), rect(382,5,5,62), rect(391,6,5,62)])],
 "fujairah": [(.45, [ridge((70,74),(118,92),(196,46),(250,74),(322,38),(388,70),(452,44),(520,86),(580,68))]),
           (1, [ridge((150,132),(240,118),(400,118),(490,132)), rect(276,94,30,122), rect(256,30,52,122), rect(350,34,60,122), rect(302,26,42,122), *[rect(256+i*8,5,5,70) for i in range(4)], *[rect(351+i*8,5,5,62) for i in range(4)], *[rect(303+i*8,5,5,80) for i in range(3)], palm(196,40), palm(446,44), palm(468,32)])],
 "desert": [(.45, ["M0 150Q120 66 250 104T470 92T640 150z"]), (1, ["M0 150Q150 104 300 130T640 150z", palm(214,56), palm(236,42), palm(430,48)])],
}
SKY["ummalquwain"] = SKY["ajman"]
out = Path(__file__).resolve().parent.parent / "res/drawable"
for name, layers in SKY.items():
    if name == "ummalquwain": continue
    body = "".join(f'    <path android:fillColor="#FFFFFF" android:fillAlpha="{a}" android:pathData="{"".join(shapes)}" />\n' for a, shapes in layers)
    (out / f"sky_{name}.xml").write_text('<!-- Made by tools/build_skylines.py -->\n<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="640dp" android:height="150dp" android:viewportWidth="640" android:viewportHeight="150">\n' + body + "</vector>\n")
if len(sys.argv) > 1:
    Path(sys.argv[1]).write_text("<body style='margin:0;background:#f0a070;font:14px sans-serif'>" + "".join(
        f"<div style='float:left;width:640px;height:178px'>{n}<svg style='display:block;overflow:visible' width=640 height=150>" + "".join(f"<path fill='#4a2a50' opacity='{a}' d='{''.join(s)}'/>" for a, s in l) + "</svg></div>" for n, l in SKY.items()))
