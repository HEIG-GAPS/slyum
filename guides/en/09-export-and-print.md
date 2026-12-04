# 9. Export and print

[Contents](README.md) · Previous: [Diagrams and projects](08-diagrams-and-projects.md) · Next:
[Projects of Slyum 5](10-old-projects.md)

## Export

**File › Export** saves the open diagram as:

| Item | Format | Use |
|------|--------|-----|
| As image (PNG)… | PNG, transparent background | slides, web pages, documents |
| As image (JPEG)… | JPEG, white background | where transparency is not supported |
| As SVG… | vector image | web pages, drawing software |
| As EPS… | vector document | LaTeX |
| As PDF… | vector document | printing, sharing |

The exports are drawn exactly as on the screen, without the grey background of the diagram.

## Print

- **File › Print…** (⌘P on macOS, Ctrl+P elsewhere) prints the open diagram on one page, on white paper, reduced to fit
  the page, and in landscape when it is wider than high.
- **File › Page setup…** chooses the paper, its orientation and its margins for the next printings.

On macOS, “Open in Preview” of the PDF menu of the print dialog is not supported and sends the page to the printer:
choose “Save as PDF…” instead, or File › Export › As PDF… for a vector document.

## Title block

The exports and the printed diagrams have a frame and, at the bottom right, a **title block** as on a technical
drawing: the name of the project, the name of the view (the diagram), the type of the diagram, its version, the
authors and, when there is one, the description of the project.

These texts are edited in the properties panel when nothing is selected (see
[Diagrams and projects](08-diagrams-and-projects.md#properties-of-the-project)). Untick
**Title block in the exports and printing** to leave it out.
