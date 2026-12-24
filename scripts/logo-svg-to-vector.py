#!/usr/bin/env python3
"""Convert a Figma SVG export of the Plantaludum flower to an Android vector drawable.

Usage: logo-svg-to-vector.py <export.svg> <size-in-dp> <out.xml> [<out.svg>]

The optional SVG output holds the same shapes as the vector drawable. It serves to compare
the conversion with the Figma export, and as the launch image of the iOS asset catalog.
"""
import re
import sys
import xml.etree.ElementTree as ET

SVG = "{http://www.w3.org/2000/svg}"
ANDROID = "http://schemas.android.com/apk/res/android"


def number(value):
    return f"{float(value):.4f}".rstrip("0").rstrip(".")


def circle_path(cx, cy, r):
    return (
        f"M{number(cx - r)},{number(cy)}"
        f"a{number(r)},{number(r)} 0 1,0 {number(2 * r)},0"
        f"a{number(r)},{number(r)} 0 1,0 {number(-2 * r)},0z"
    )


def flower_shapes(root):
    """Return the shapes of a flower frame, bottom to top.

    Figma exports the outside stroke of each circle as a stroke twice as wide, cut by a mask.
    An Android vector has no mask. Each circle is drawn again above its outside stroke with an
    opaque fill and an inside stroke, so a disc that reaches the outer edge of the outside
    stroke shows the same pixels as the masked stroke.
    """
    masked = [p for p in root.findall(f"{SVG}path") if p.get("mask")]
    outline_color = masked[0].get("stroke")
    outline_width = float(masked[0].get("stroke-width")) / 2

    circles = root.findall(f"{SVG}circle")
    shapes = []
    for c in circles:
        radius = float(c.get("r")) + float(c.get("stroke-width")) / 2 + outline_width
        shapes.append({
            "d": circle_path(float(c.get("cx")), float(c.get("cy")), radius),
            "fill": outline_color,
        })
    for c in circles:
        shapes.append({
            "d": circle_path(float(c.get("cx")), float(c.get("cy")), float(c.get("r"))),
            "fill": c.get("fill"),
            "stroke": c.get("stroke"),
            "stroke-width": c.get("stroke-width"),
        })
    return shapes


def path_shapes(root):
    shapes = []
    for p in root.findall(f"{SVG}path"):
        shape = {"d": p.get("d"), "fill": p.get("fill")}
        if p.get("fill-rule") == "evenodd":
            shape["even-odd"] = True
        shapes.append(shape)
    return shapes


def color(value):
    return "#000000" if value == "black" else value


def vector_xml(shapes, viewport, dp):
    lines = [
        f'<vector xmlns:android="{ANDROID}"',
        f'    android:width="{dp}dp"',
        f'    android:height="{dp}dp"',
        f'    android:viewportWidth="{viewport}"',
        f'    android:viewportHeight="{viewport}">',
    ]
    for s in shapes:
        lines.append("    <path")
        lines.append(f'        android:fillColor="{color(s["fill"])}"')
        if s.get("even-odd"):
            lines.append('        android:fillType="evenOdd"')
        if s.get("stroke"):
            lines.append(f'        android:strokeColor="{color(s["stroke"])}"')
            lines.append(f'        android:strokeWidth="{number(s["stroke-width"])}"')
        lines.append(f'        android:pathData="{s["d"]}" />')
    lines.append("</vector>")
    return "\n".join(lines) + "\n"


def plain_svg(shapes, viewport):
    lines = [
        f'<svg width="{viewport}" height="{viewport}" viewBox="0 0 {viewport} {viewport}" '
        'fill="none" xmlns="http://www.w3.org/2000/svg">'
    ]
    for s in shapes:
        attributes = f'd="{s["d"]}" fill="{s["fill"]}"'
        if s.get("even-odd"):
            attributes += ' fill-rule="evenodd"'
        if s.get("stroke"):
            attributes += f' stroke="{s["stroke"]}" stroke-width="{s["stroke-width"]}"'
        lines.append(f"<path {attributes}/>")
    lines.append("</svg>")
    return "\n".join(lines) + "\n"


def main():
    if len(sys.argv) not in (4, 5):
        sys.exit(__doc__)
    source, dp, out_xml = sys.argv[1:4]
    root = ET.parse(source).getroot()
    viewport = re.match(r"0 0 (\S+) (\S+)", root.get("viewBox")).group(1)
    shapes = flower_shapes(root) if root.find(f"{SVG}mask") is not None else path_shapes(root)
    with open(out_xml, "w") as f:
        f.write(vector_xml(shapes, viewport, dp))
    if len(sys.argv) == 5:
        with open(sys.argv[4], "w") as f:
            f.write(plain_svg(shapes, viewport))


if __name__ == "__main__":
    main()
