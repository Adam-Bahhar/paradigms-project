# Question 1 — Identify the Design Patterns

**Project 5: Recruitment and Job Application Platform**

The recruitment platform uses four design patterns:

| Design pattern | Category | Application in the recruitment platform |
| --- | --- | --- |
| **Builder** | Creational | Construct job postings with required information and optional details through named construction steps. |
| **Strategy** | Behavioral | Make job ordering interchangeable: newest published jobs first or nearest application deadline first. |
| **Observer** | Behavioral | Notify registered listeners of recruitment events so they can create relevant in-app notifications. |
| **Chain of Responsibility** | Behavioral | Pass an application submission through a sequence of eligibility checks; reject on failure or continue to the next handler. |

The patterns form part of one application design. Recruiters create postings through Builder; candidates browse them using a selected sorting Strategy; submissions pass through the validation chain; successful recruitment changes trigger Observer listeners that create in-app notifications.
