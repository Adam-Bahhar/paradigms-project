# UML notation audit — Questions 7–9

The maintained diagrams were checked against the OMG UML 2.5.1 specification and PlantUML's primary syntax documentation. Sources: https://www.omg.org/spec/UML/2.5.1/PDF and https://plantuml.com/sequence-diagram and https://plantuml.com/component-diagram.

| View | UML type | Notation and implementation checks |
| --- | --- | --- |
| Q7 components | Component diagram | UML component icons; provided interface balls with solid provider lines; directed usage dependencies; two independently deployable services; separate persistence ownership |
| Q7 deployment | Deployment diagram | Device and execution-environment nodes; deployed artifacts; container/runtime nesting; solid communication paths with actual protocols/ports; persistent volume labels |
| Q7 inbox | Sequence diagram | Typed lifelines, activations, synchronous calls and dashed replies; authenticated recipient derived by Recruitment; service-authenticated REST call |
| Q8 messaging | Component diagram | Service boundaries, protocol interface, durable broker resources and labelled information flows; resource names checked against BrokerConfig |
| Q8 producer | Sequence diagram | Guarded alternatives, transaction constraints, commit/rollback distinction, optional publication only after committed outbox; asynchronous AMQP publication and confirms |
| Q8 consumer | Sequence diagram | Typed lifelines; validation guards, duplicate branch, commit-before-ack, bounded failed-attempt loop; asynchronous ack/nack and dead-letter routing |
| Q9 pipeline | Activity diagram | Initial/final nodes, actions, guarded decision/merge nodes, ordered stages, failure exits, always-run reporting/cleanup and final workflow outcome |

Corrections included replacing generic architecture shapes with UML deployment/component elements, correcting asynchronous arrow semantics, rendering guard brackets without hyperlinks or duplicate brackets, and avoiding arbitrary combined-fragment operators for database transaction annotations. Transaction scopes are expressed as attached constraints. UML source files render without PlantUML syntax errors. PDF diagrams are vector drawings with selectable labels, not screenshots. Same question7.pdf/question8.pdf/question9.pdf paths are maintained.

Scope: the current Q7–Q9 package. Original Q1–Q6 artifacts remain preserved. A UML rendering check does not itself prove the runtime implementation; runtime evidence is tracked separately.
