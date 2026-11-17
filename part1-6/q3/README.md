# Question 3 deliverables

- `question_3.pdf`: primary answer; two explanation pages followed by the complete vector UML diagram.
- `class_diagram.pdf`: the same integrated diagram as a standalone zoomable PDF.
- `class_diagram.svg`: vector diagram for browser viewing.
- `class_diagram.png`: reduced overview preview; use PDF/SVG for readable details.
- `class_diagram.puml`: editable PlantUML source.
- `question_3.md`: editable explanation source.

The diagram page is deliberately larger than A4 to retain readable class members in a comprehensive model. Zoom in for digital review. If printing, use a poster-capable format or tiled printing rather than shrinking the diagram to A4.

Regeneration from the project directory (PowerShell):

```powershell
java -jar docs/tools/plantuml.jar -tsvg part1-6/q3/class_diagram.puml
python docs/generate_answer_pdfs.py
```

Rendering used Java 25, PlantUML 1.2026.9 with bundled Graphviz 2.44.1, Python with ReportLab and PyMuPDF, and Windows Calibri fonts. The generator also regenerates questions 1–2. PlantUML's JAR is a locally downloaded rendering dependency, not application code; the source diagram has no remote includes. Future implementation changes must be reflected in the UML and regenerated PDF.
