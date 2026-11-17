# Frontend Design — Executive Navy

Status: selected by the user on 2026-11-09, replacing the previously implemented Atelier Edition. The Angular interface now uses Executive Navy. Previous concept images and historical evidence remain archived; they are not the active design.

## Authoritative visual reference

[Executive Navy three-page board](frontend_themes/executive_navy/executive_navy_three_pages.png)

The user explicitly requested removing the previous implemented styling and adopting this formal navy-and-white direction. SRS business behavior and role/ownership permissions remain authoritative. The image's example data does not add features.

## Design system

- Navy #172B45 navigation and primary actions; white panels; cool gray #F3F5F8 canvas; slate #344054 text; steel-blue #365C83 active states; #D6DEE8 dividers.
- Inter with Segoe UI/Arial fallbacks; 17px base and control text; readable labels/metadata, clear 32–34px page titles. No decorative serif headings.
- Structured 5–6px-radius panels, restrained shadows and borders, formal concise copy, comfortably sized inputs/buttons.
- Candidate/public pages use navy horizontal navigation. Attached recruiters use a navy sidebar and workspace header, collapsing into a compact header and modal navigation drawer below 1100px.
- Job directory has a left filter panel and full-width result rows. Applicants have a structured desktop table and contextual preview pane; phones use labeled applicant cards and an immediate preview drawer. Final actions remain in the authorized application detail view.
- Candidate application details use clear stage indicators, history and interview/document panels. Private recruiter feedback remains excluded.
- Consistent forms, inbox, interviews, profile, company onboarding and account screens use the same system. Keep company join-code flow.
- Active navigation, keyboard focus, skip link, hover feedback and short entrance transitions. Reduced motion disables interface animations and transitions.
- Collapse advanced job filters on mobile while keeping keyword search and sorting visible. Render application and interview rows as labeled cards on phones. Maintain readability at 320, 768 and desktop widths.

## Implementation and validation

The maintained global theme is web_app/frontend/src/styles.css. The old Atelier refinement stylesheet was removed from source and build configuration. No Atelier font import or branding remains in the live theme. Existing roles, APIs and Java patterns are unchanged.

Actual screenshots are in part1-6/q5/evidence with executive_ prefixes. Browser checks cover candidate and recruiter responsiveness, connected workflows, typography and reduced motion. Detailed logs and updated report accompany question 5. Do not change to another theme without a user instruction.

## UI refinement — 2026-11-11

- PrimeNG 21 supplies modal navigation/applicant drawers and confirmation dialogs. The Executive Navy preset shares the existing navy palette. Lucide supplies a small, consistent set of navigation icons. Angular CDK is a compatible PrimeNG dependency. No second component suite is used.
- Public/candidate navigation becomes a compact menu below 1100px. The drawer has a name, explicit close control, Escape support, focus containment and trigger-focus restoration. Recruiter company identity and the signed-in user's account appear in workspace chrome.
- Keyword search stays above results. Advanced filters collapse below 850px, show their count, and produce removable applied-filter chips. Sorting sits beside the result count.
- Recruiter application filtering uses job titles from the authorized company-jobs endpoint. One applicant-preview action replaces competing row actions. The preview's primary link describes the review context; mutations still require the full detail view.
- Status badges use meaningful text and semantic colors. Recruitment progress is an ordered list with completed connectors, checkmarks and `aria-current="step"`. Rejected/withdrawn applications show a terminal notice and preserved history.
- Job forms group role details, compensation, and requirements. Save draft and Save changes are separate labels. Deadlines display in the browser's local zone and convert to UTC on save.
- Shared forms identify required/optional fields, associate hints/errors with controls, explain validation failures, focus the first invalid field, and support password visibility and appropriate autocomplete. Registration checks the existing password byte limit without exposing implementation terminology.
- In-app notification presentation normalizes legacy timestamp/status text without changing stored notification records. Interview updates remain in-app only.
- Profile fields use content-appropriate heights; independent panels avoid stretched blank space. Current and submitted CVs use document cards. Existing applications continue retaining their original snapshots.
- Hover states, keyboard focus, panel borders, spacing, body text and restrained motion follow the same system across all pages. Touch targets remain comfortable and reduced-motion preferences are respected.
- Brand assets: `web_app/frontend/public/brand/recruitment-icon.png`, browser favicon PNG/ICO, and Apple touch icon. The mark depicts people connected through an opportunity doorway. It replaces the placeholder initials and Angular favicon.
- Verification evidence and the targeted test suite are described in `ui_refinement_report.md`. Old screenshots remain historical evidence rather than the latest visual baseline.
