# Question 4 deliverables

- `question_4.pdf`: complete answer with explanations and two vector sequence diagrams.
- `sequence_apply.pdf` / `.svg`: candidate application submission diagram.
- `sequence_interview.pdf` / `.svg`: recruiter progression and interview scheduling diagram.
- Matching `.puml` files: editable PlantUML sources.
- Matching `.png` files: reduced previews; use PDF/SVG to inspect details.
- `question_4.md`: editable explanation source.

The diagram pages are oversized to keep detailed interactions readable when zoomed. Use tiled/poster printing if needed. These are planned interactions, to be reconciled with code during implementation.

Regenerate from the project directory in PowerShell:

```powershell
java -jar docs/tools/plantuml.jar -tsvg part1-6/q4/sequence_apply.puml part1-6/q4/sequence_interview.puml
python docs/generate_answer_pdfs.py
```

The shared generator also regenerates questions 1–3. Rendering dependencies are documented in `../q3/README.md`.
