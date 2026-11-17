# Question 6 — Architecture evaluation

- [question_6.pdf](question_6.pdf): complete answer, comparison/recommendation, references and six vector UML diagrams; 13 pages.
- [question_6.md](question_6.md): editable written answer.
- `01_monolith_component.*` / `02_monolith_deployment.*`: current modular-monolith design.
- `03_microservices_component.*` / `04_microservices_deployment.*`: proposed two-service REST alternative.
- `05_event_driven_component.*` / `06_event_driven_deployment.*`: proposed distributed event-driven alternative.
- Each set contains `.puml` editable source, `.svg` vector, `.pdf` standalone vector diagram and `.png` overview preview.

The large diagram pages are intended for zooming; use PDF/SVG for detail, not the reduced previews. The three alternatives are evaluated designs; only the question 5 monolith is implemented. Docker, RabbitMQ and distributed-service implementation are not claimed by these diagrams.

From the project directory, regenerate using `python docs/tools/build_q6.py`. Dependencies: Java, bundled docs/tools/plantuml.jar, Python ReportLab/PyMuPDF and Windows Calibri fonts. Online references are linked in the answer. Regeneration touches only q6 outputs.


For the revised academic answers, regenerate all six PDFs with `python docs/generate_answer_pdfs.py` from the project directory. This reads the maintained Markdown and appends the existing vector diagrams. Previous versions are backed up under docs/.backups/answers-editorial-*.
