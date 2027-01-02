"""Piezas comunes para generar los diagramas draw.io de cada feature."""
import base64
import html
import pathlib

ICONS = pathlib.Path(__file__).parent / "icons"
FILL = {
    "client": ("#d5e8d4", "#82b366"), "api": ("#dae8fc", "#6c8ebf"), "app": ("#fff2cc", "#d6b656"),
    "port": ("#ffffff", "#666666"), "infra": ("#e1d5e7", "#9673a6"), "db": ("#f5f5f5", "#666666"),
    "ext": ("#ffe6cc", "#d79b00"), "group": ("#fbfbfb", "#999999"), "error": ("#f8cecc", "#b85450"),
}


class Page:
    def __init__(self, name, title):
        self.name, self.cells, self.n, self.bottom, self.right = name, [], 0, 0, 900
        self._vertex(title, "text;html=1;fontSize=20;fontStyle=1;", 20, 10, 900, 30)

    def _id(self):
        self.n += 1
        return f"n{self.n}"

    def _vertex(self, value, style, x, y, w, h):
        ident = self._id()
        self.bottom, self.right = max(self.bottom, y + h), max(self.right, x + w)
        text = html.escape(value.replace("\n", "<br>"))
        self.cells.append(
            f'<mxCell id="{ident}" value="{text}" style="{style}" vertex="1" parent="1">'
            f'<mxGeometry x="{x}" y="{y}" width="{w}" height="{h}" as="geometry"/></mxCell>')
        return ident

    def box(self, text, x, y, w, h, kind, group=False, extra=""):
        fill, stroke = FILL[kind]
        style = f"rounded=1;arcSize=6;whiteSpace=wrap;html=1;fillColor={fill};strokeColor={stroke};fontSize=12;"
        if group:
            style += "verticalAlign=top;align=left;spacingLeft=14;spacingTop=4;fontStyle=1;fontSize=13;"
        return self._vertex(text, style + extra, x, y, w, h)

    def card(self, icon, color, title, subtitle, x, y, w=280, h=80):
        ident = self._vertex(
            f"<b>{title}</b>\n<font color=#555555>{subtitle}</font>",
            f"rounded=1;arcSize=10;shadow=1;whiteSpace=wrap;html=1;fillColor=#ffffff;strokeColor={color};"
            "strokeWidth=2;align=left;spacingLeft=70;fontSize=12;", x, y, w, h)
        svg = (ICONS / f"{icon}.svg").read_text(encoding="utf-8").replace("<svg ", f'<svg fill="{color}" ', 1)
        data = base64.b64encode(svg.encode()).decode()
        self._vertex("", f"shape=image;imageAspect=0;aspect=fixed;image=data:image/svg+xml,{data};",
                     x + 14, y + (h - 44) // 2, 44, 44)
        return ident

    def link(self, source, target, label="", dashed=False, extra=""):
        style = ("endArrow=block;endFill=1;html=1;rounded=1;edgeStyle=orthogonalEdgeStyle;fontSize=11;"
                 "labelBackgroundColor=#ffffff;") + ("dashed=1;" if dashed else "") + extra
        self.cells.append(
            f'<mxCell id="{self._id()}" value="{html.escape(label)}" style="{style}" edge="1" parent="1" '
            f'source="{source}" target="{target}"><mxGeometry relative="1" as="geometry"/></mxCell>')

    def arrow(self, x1, y1, x2, y2, label="", dashed=False, head="block", points=()):
        style = (f"endArrow={head};endFill=1;html=1;rounded=0;fontSize=11;labelBackgroundColor=#ffffff;"
                 "verticalAlign=bottom;") + ("dashed=1;" if dashed else "")
        via = "".join(f'<mxPoint x="{x}" y="{y}"/>' for x, y in points)
        via = f'<Array as="points">{via}</Array>' if via else ""
        self.bottom = max(self.bottom, y1, y2)
        self.cells.append(
            f'<mxCell id="{self._id()}" value="{html.escape(label)}" style="{style}" edge="1" parent="1">'
            f'<mxGeometry relative="1" as="geometry"><mxPoint x="{x1}" y="{y1}" as="sourcePoint"/>'
            f'<mxPoint x="{x2}" y="{y2}" as="targetPoint"/>{via}</mxGeometry></mxCell>')

    def lifelines(self, participants, height, width=170):
        """participants: lista de (clave, titulo, tipo, x_central). Devuelve clave -> x."""
        xs = {}
        for key, title, kind, x in participants:
            self.box(title, x - width // 2, 60, width, 50, kind)
            self.arrow(x, 110, x, 110 + height, dashed=True, head="none")
            xs[key] = x
        return xs

    def table(self, title, rows, x, y, w=620):
        self.box(f"<b>{title}</b>", x, y, w, 34, "api")
        for index, (column, kind, rule) in enumerate(rows):
            top = y + 34 + index * 30
            for text, left, width in ((column, 0, 190), (kind, 190, 110), (rule, 300, w - 300)):
                self._vertex(text, "rounded=0;whiteSpace=wrap;html=1;align=left;spacingLeft=8;fontSize=12;"
                             "fillColor=#ffffff;strokeColor=#999999;", x + left, top, width, 30)

    def guide(self, *lines):
        text = "\n".join(("<b>Como leer este diagrama</b>",) + lines)
        self.box(text, 20, self.bottom + 30, self.right - 20, 40 + 22 * len(lines), "ext")

    def xml(self, index):
        return (f'<diagram id="p{index}" name="{html.escape(self.name)}"><mxGraphModel grid="1" gridSize="10" page="0">'
                f'<root><mxCell id="0"/><mxCell id="1" parent="0"/>{"".join(self.cells)}</root></mxGraphModel></diagram>')


def save(path, pages):
    body = "".join(page.xml(i) for i, page in enumerate(pages))
    pathlib.Path(path).write_text(f"<mxfile>{body}</mxfile>", encoding="utf-8")
