# Style

This document locks the app's visible **style** — how controls, text, and
values look and read.

**Every rule here is a decision, not a suggestion.** If a rule here would be
broken by a new screen, the screen changes, not the rule. If a rule here is
wrong, the owner changes it here first, and then the code follows. Nothing gets
styled "just for this one screen".

It complements the "Text house style" in `CLAUDE.md`. It is a living document:
add a rule here the moment one is decided, rather than letting the same choice
get re-made differently on each screen.

---

## 1. The hard rules

These are the ones that keep getting broken. They are absolute.

1. **No pills. Ever.** Nothing on screen is a capsule, stadium, oval, or
   fully-rounded shape. Not buttons, not chips, not option rows, not filters.
2. **Outlined buttons.** Screen actions use `AppButton`; existing screen and
   top-bar treatments remain as recorded in the audit. Pop-up actions use
   `PopupButton`, with exactly two theme roles: Primary and Destructive.
   Both roles look identical today. Cancel/dismiss uses Primary; there is no
   Secondary style. Material's filled/elevated action buttons are never used.
3. **A button is framed exactly like a drop-down box** — same outline, same
   corner. A button and a drop-down sitting next to each other look like the
   same control.
   Outlined text fields (including form labels) and option-editor boxes share
   `AppTheme.shapes.textField`, preserving the label box's original Material
   extra-small corner (4dp). Their corners change together from the theme.
4. **No hard-coded sizes or colors in a screen.** No `18.sp`, no
   `Color(0xFF…)`, no `RoundedCornerShape(…)` at a call site. Screens ask the
   theme for a name.
5. **A drop-down never resizes itself.** Its width is set by the widest label it
   could ever show, and stays there.
6. **A hint goes under its label, never under the control.**
7. **Text labels never interrupt or notch through a framed control's outline.**
   Editable text fields use an external label above the field rather than
   Material's floating `label`, and a blank editable field does not contain its
   own field label. Dropdown labels may be above or beside the dropdown
   according to the screen's design, but never inside the box or breaking its
   border.
8. **Nothing goes inside a single-line or multi-line text box unless the owner
   specified it.** No label and no sample text. The box is empty until the
   user types in it; its label sits above it (rule 7). The one exception is
   rule 9.
9. **A field with a default value shows that default inside the box, slightly
   grayed out, while the user hasn't entered anything.** It is visible before
   the box is tapped, not only once the box is active, so the user can see
   what the value will be if they leave it blank.

---

## 2. Text

- **Labels and button captions use Title Case.** Capitalize every major word;
  minor words (a, an, the, and, or, of, to, for, in, on, at, by) stay lowercase
  unless they are the first word. Applies to every on-screen label, button, and
  disabled-state caption.
- **Body text, hints, descriptions, and confirmation questions are normal
  sentences**, not Title Case.

---

## 3. Type and color come from the theme — never from a screen

Every text size and every color is a **named value defined in
`app/src/main/java/com/datadragon/app/ui/theme/`**. A screen asks for a name; it
never states a number.

| File | What lives there | XML equivalent |
| --- | --- | --- |
| `Color.kt` | The raw brand colors | `colors.xml` |
| `Type.kt` | The type scale and the named text roles | `styles.xml` |
| `Shape.kt` | The control corner and outline thickness | shape drawables |
| `Spacing.kt` | The named vertical gaps (§11) | dimens.xml |
| `Theme.kt` | Ties them together and hands them to every screen | `themes.xml` |

- **Never write a font size (`18.sp`) or a color literal (`Color(0xFFC62828)`)
  in a screen file.** If a screen needs a size or a color that doesn't exist
  yet, add a name for it in the theme and use that name.
- **Ask for a Material slot** — `MaterialTheme.typography.bodyLarge`,
  `MaterialTheme.colorScheme.error` — or one of the app's own named styles,
  `AppTheme.textStyles.<name>`.
- **Never `.copy(fontSize = …)` a Material style at a call site.** That is a
  hard-coded size wearing a disguise, and a theme can't reach it.

Because of this, adding a theme later is a change to `Theme.kt`, `Type.kt`,
`Shape.kt`, and `Color.kt` only — no screen has to be touched.

### The named text roles (`AppTheme.textStyles`)

| Name | Used for |
| --- | --- |
| `sectionHeader` | A heading over a group of settings |
| `subsectionHeader` | A heading for one block inside a section |
| `settingTitle` | The main line of a row — the thing being set or chosen |
| `settingDescription` | Hint text under a heading or a label |
| `controlLabel` | Text inside a framed control: a button caption or a drop-down's current value |
| `dialogOptionTitle` | The main line of a tappable option in a dialog |
| `dialogOptionSubtitle` | The one-line explanation under a dialog option |
| `optionEditorHelp` | The explanatory lines under an option editor's heading (starts out matching `settingDescription`) |

### Sizes that are already decided

- **A screen title** (the text in the top bar) is Material's `titleLarge`.
- **A section heading inside a screen** is `sectionHeader` — one step below the
  screen title, so it reads as a heading but never competes with the title.

---

## 4. Buttons

- **Screen buttons use `AppButton`; pop-up buttons use `PopupButton`.** Both
  draw a thin theme outline with the theme's control corner. Existing screen
  buttons are preserved; changing older screen treatments requires an owner decision.
- **Primary and Destructive are independent pop-up styles.** Change
  `ui/theme/PopupButtonStyle.kt` to adjust a role's color, border, typography,
  shape or padding centrally. Their current values are identical.
  Cancel/dismiss uses Primary. Delete, discard, replacement restore and undo
  import use Destructive. Pickers and export confirmation/dismiss actions use Primary.
- A pop-up button's visible outline is only its caption plus padding. Its tap
  area is still at least 48dp × 48dp, added invisibly with
  `Modifier.minimumInteractiveComponentSize()`. Its caption keeps Material's text-button style (14sp,
  Medium). Text can wrap. `AppDialog`
  actions wrap in their existing order when space is insufficient; dialog content
  scrolls when it exceeds the available height.
- **Tap area and visible size are separate (Android accessibility rule).**
  Anything tappable needs at least a 48dp × 48dp tap area. Meet it with
  `Modifier.minimumInteractiveComponentSize()` (an invisible area around the
  control, the way Material checkboxes and switches do it). Never make the
  visible box, outline or text bigger to meet it.
- **No press flash anywhere.** Pressing, hovering or dragging a control draws
  no ripple or highlight; `DataDragonTheme` sets this once through
  `LocalRippleConfiguration`. Only hardware-keyboard focus is highlighted, so
  keyboard users can see where they are. Do not add `ripple()` or other press
  indication to a control. Switches do not react to presses either: a switch in
  a row takes `onCheckedChange = null` and the row is `toggleable`.
- **Required is always a toggle, never a checkbox.** Every "Required" setting
  (form fields, Idea fields, and any added later) uses `SettingSwitchRow`
  titled "Required", off by default.
- **Never a pill, never a filled capsule, never a raised/elevated button.**
- **A button never resizes based on state.** A caption that changes with state
  (e.g. "Restore" / "Nothing to Restore") still lives in a button whose frame
  stays put.
- **A control the user may have already seen is never hidden when it becomes
  unavailable.** Keep it visible and disable (gray out) it instead, so it does
  not silently disappear and leave the user confused. A disabled button says why
  in Title Case in place of its normal caption (e.g. "Nothing to Restore").
- **Disabled looks exactly like stock Material's disabled button, not more
  washed out:** content (the text) at 38% alpha, the outline at 12% alpha.
  These are two different numbers — do not use one alpha for both.

---

## 5. Drop-downs

- **A label never sits inside a drop-down's box or interrupts its outline.**
  Not a floating label notching the border, not placeholder text sitting where the
  chosen value goes. The box stays visually empty until a value is chosen. The
  general framed-control rule in §1 also applies to every editable text field.

- **Where the label sits relative to the box — above it, or beside it on the
  same line — follows the direction given for that screen.** This is not one
  rigid layout forced everywhere; label-above is the current default (see
  `LabeledDropdown` in `CalendarConfigScreen.kt`), but a specific screen can
  call for something else.
- **A drop-down's label does not need a trailing colon.** Don't go hunt down
  and fix existing "Label:" drop-downs on your own initiative. But if a change
  already has you touching a screen and you notice that pattern there, fix
  every drop-down label on that same screen together — never just the one you
  happened to be near.
- **A drop-down's width never changes.** It is sized to the widest label it
  could ever show, plus a small, fixed slack, so choosing a different option
  never makes it grow, shrink, or shove its neighbors around. Nothing on the
  line is allowed to jump.
- **The box shows exactly the same wording as the menu.** An option has one
  name, never a short name in the box and a long name in the list.
- **The drop-down box and `AppButton` are framed identically.**
- **A hint under a drop-down follows §6** — label → hint → control — the same
  as any other labeled control.

`AppDropdown` / `AppDropdownRow` (`ui/components/AppControls.kt`) still draw
the label to the left of the box on the same line and have not been migrated
to the above-the-box default; screens using them keep that look until changed.

---

## 6. Hints and subtext

- **A hint belongs directly under the label it explains, inside that label's
  own column.** It never spans the full width under a whole row, and it never
  sits under the control.
- **Order is always: label → hint → control.** A hint never comes after the
  thing it describes.
- A hint is a normal sentence, in `settingDescription`, colored
  `onSurfaceVariant`.
- **A hint only exists where the owner gave its exact words.** Do not add a
  hint under a control on your own initiative — not a paraphrase, not an
  "explanation" pulled from elsewhere in the code. No hint is correct far more
  often than a guessed one.

### Toggle rows with subtext

**Reuse `SettingSwitchRow(title = …, subtitle = …)`** from
`ui/screens/CreateLogScreen.kt` for a switch with explanatory subtext. This is
an existing shared style, including for Day of the Week's Default Entered Day.

- The label and its subtext occupy **one left-aligned text column**. The
  subtext starts directly beneath the label, with no extra paragraph or row gap.
- The switch sits **to the right of that column**, vertically centered against
  the combined label and subtext. It is not aligned only with the label or placed
  above the description.
- The text column takes the remaining width. Long labels and descriptions wrap
  inside it, reserving space for the switch instead of running underneath it.
- The existing label uses `MaterialTheme.typography.bodyLarge`; the existing
  subtext uses `MaterialTheme.typography.bodySmall`, colored
  `MaterialTheme.colorScheme.onSurfaceVariant`. These match the current named
  `settingTitle` / `settingDescription` theme roles. Keep these theme values.
- The existing row uses `AppTheme.spacing.related` for vertical outer padding
  and `AppTheme.spacing.rowInset` between the text column and switch. Do not add
  a separate gap between the label and subtext.
- The whole row, including its subtext, toggles the setting. The child switch
  has `onCheckedChange = null` and retains the named minimum touch target.
- Pass the description through `subtitle`. Do not put a separate `Text` below
  the entire toggle row. The subtext remains associated with its label, both
  visually and for accessibility.

For **Default Entered Day**, use exactly:
`When enabled all 7 week days must be displayed.`

This specifies the label/subtext relationship within a horizontal toggle row;
other labeled controls keep their documented label → hint → control layout.

---

## 7. Export dialogs

**Every export dialog in the app looks and reads like the Export List dialog.**
When a new thing becomes exportable, it gets the same dialog — not a new design
and not new phrasing for the formats it shares.

- **Title:** the word "Export", then the word for what is being exported.
  Nothing else — no file name, no quotes. "Export List". "Export Form". A new
  exportable thing gets "Export <Thing>", simple and direct.
- **One line under the title:** "Choose an export format".
- **One row per format**, using the option pattern in §8 below.
- **Shared formats keep their exact wording**, whatever is being exported.
  `<thing>` in the `.json` subtitle is the same word used in the title, in
  lowercase:

  | Format | Title | Subtitle | Offered for |
  | --- | --- | --- | --- |
  | `.txt` | Text Document (.txt) | Simple plain text file. | Everything |
  | `.md` | Markdown (.md) | Formatted text document. | Everything |
  | `.pdf` | PDF Document (.pdf) | Printable document format. | Everything |
  | `.csv` | Spreadsheet (.csv) | Table of entries for a spreadsheet app. | Forms, Data |
  | `.json` | Application Data (.json) | Use this file to import or restore this `<thing>` later. | Everything |
  | `.json` | Human Readable JSON (.json) | Clean data json with no app specific information. | Forms, Data, Lists, Lucky Lists |

- **Rows appear in that order**, always. Application Data (.json) is always
  last, except where Human Readable JSON (.json) is offered, where it sits directly below
  it (owner ruling, October 30 2026; extended to Data, Lists and Lucky Lists
  and renamed from "Clean JSON (.json)", owner ruling, November 13 2026).
- **A row is left out only when that thing genuinely cannot produce that file.**
  Lists have no rows of entries, so they offer no `.csv`; forms and Data
  (Clicker) groupings do, so they offer it. "Not one of the usual formats" is
  **not** a reason to drop a row — if a thing can be exported as it, the row is
  there.
- **Never reword a format to make it fit.** A format's title and subtitle are
  fixed above, whatever is being exported.
- **No paragraph at the bottom.** The subtitles are the whole explanation.
- **The `.json` export is the re-import file.** It is a backup file holding
  exactly one item, so Restore Individual Item can read it back and work out the
  type on its own.

## 8. Choosing from a list of options

Used by the export dialogs; the pattern for any "pick one of these" list.

- **A Material 3 `Surface`, one option per full-width row** — not a card, not a
  button, not a pill.
- **Soft, not blocky:** the theme's control corner, filled with
  `MaterialTheme.colorScheme.surfaceContainerLow` so it blends into the dialog.
  No borders, no outlines, no dividers between rows.
- **No press flash.** `Surface(onClick = …)` follows the app-wide rule in §4:
  touch draws nothing; only hardware-keyboard focus is highlighted.
- **Two lines per option:** a title (`dialogOptionTitle`) and a one-line
  subtitle saying what the option is (`dialogOptionSubtitle`, in
  `onSurfaceVariant`).
- **The subtitles are the explanation.** No paragraph of disclaimer text under
  the list.
- **Light spacing between rows** (4.dp) and light padding inside them
  (16.dp × 10.dp) — never hard dividers or thick outlines.

---

## 9. Dialogs

Every simple confirm/notice dialog is built from `AppDialog`
(`ui/components/AppDialog.kt`) — not a bare `AlertDialog`. Pickers, export
dialogs (§7), and option-list dialogs (§8) keep their own patterns.

- **The question is the dialog's title**, phrased as a normal sentence:
  "Delete list?". The title is **centered**.
- **The body/subtext is left-aligned** — never centered.
- **Buttons sit in a centered row that wraps when needed.** The button that performs the action is on
  the **right**; Cancel (or any dismiss) is on the **left**.
- **One button color — no red.** Every dialog button uses the same color. They
  come from `AppDialog`'s button composables: `DialogActionButton` (the
  affirmative action), `DialogDestructiveButton` (delete/discard), and
  `DialogDismissButton` (Cancel). Destructive is a *separate* composable from
  the action button so a future theme can set it apart in one place — today it
  looks identical. Cancel uses the Primary role, not a separate dismiss style.

---

## 10. Screens

- **A screen longer than the display scrolls.** Any screen whose content can
  exceed the screen height gets a vertical scroll, so the last section is always
  reachable.
- **Sections are separated by a divider**, with the section heading first.

## 11. Vertical spacing

Named in `AppTheme.spacing` (`ui/theme/Spacing.kt`) — a screen never writes a
bare `8.dp` between rows.

- **`related` (8dp).** The gap between a hint and the control below it, and the
  default gap between rows in a section. The reference for this value is
  Settings: the space between "Only applies to future items." and the toggle
  under it. Any new "hint to control" or "row to row" gap uses this.
- **`distinctControls` (24dp).** Extra room between two standalone action
  controls stacked directly on each other — e.g. one button immediately
  followed by a second, unrelated button. Wider than `related` because neither
  control belongs to the other; without it, two buttons touching read as one
  broken control.

---

## 12. Dates and times

- **Human-readable timestamps read `Mon D, YYYY at H:MM AM/PM`** — for example,
  `Jul 24, 2026 at 2:05 PM`. The word "at" separates the date and the time;
  there is no comma before the time. (Stored/machine timestamps stay ISO-8601
  per the Formatting Specification; this rule is only for text shown to the
  user.)

## 13. Empty screens

When a screen has no data yet, it shows a two-line message in place of the
list, worded exactly like this (the Daily Task example):

- **Title:** `No daily tasks yet.` — "No", the lowercase name of the data
  type, "yet.", as a normal sentence. Material's `titleMedium`.
- **Body:** `Click the plus in the top right to begin.` — only when there is a
  "+" to click to start. Material's `bodyMedium`.

The message is **centered horizontally and vertically** inside the empty
space, and each line's text is centered.

The reference that does this correctly is the Ideas Home screen with no Idea
Logs ("No idea logs yet."), drawn by `EmptyMessage` in `HomeScreen.kt`.

## 14. Theme implementation and preservation audit (October 2026)

The theme now owns every nonzero screen/component dimension, explicit font
weight, application color fallback, and custom shape. Existing differences are
preserved as separate named roles. This refactor does **not** settle differences
between older screens and the rules above; those are recorded for the owner in
[STYLE_AUDIT.md](STYLE_AUDIT.md).

| Setting | Central location | Access |
| --- | --- | --- |
| Material palette and dynamic light/dark selection | `ui/theme/Theme.kt`, `Color.kt` | `MaterialTheme.colorScheme` |
| Extra color roles: invalid stored color, primary/destructive pop-up text | `ui/theme/Appearance.kt` | `AppTheme.colors` |
| Complete Primary/Destructive outlined pop-up styles | `ui/theme/PopupButtonStyle.kt` | `AppTheme.popupButtons` |
| Disabled text and border opacity | `ui/theme/Appearance.kt` | `AppTheme.opacity` |
| Material type scale and semantic text/weight roles | `ui/theme/Type.kt` | `MaterialTheme.typography`, `AppTheme.textStyles` |
| Material component shapes and existing custom corners | `ui/theme/Shape.kt` | `MaterialTheme.shapes`, `AppTheme.shapes` |
| Gaps, padding, and indentation | `ui/theme/Spacing.kt` | `AppTheme.spacing` |
| Icon sizes, field widths/minimum heights, picker geometry, elevation | `ui/theme/Sizes.kt` | `AppTheme.sizes` |
| PDF fonts, colors, page dimensions, rules and spacing (points) | `export/PrintStyle.kt` | `PrintStyle` |
| Intrinsic XML vector tint and launcher background | `res/values/colors.xml` | XML resource references |

Fonts continue using the existing Material type scale and system font, with
`sp` so Android font scaling remains effective. Sizes use `dp`; minimum-height
text fields can still expand. The inline readout-label role supplies only a
weight, retaining each caller's existing inherited size and line height.

Android 12+ wallpaper colors remain enabled exactly as before. A future custom
palette can be selected in `DataDragonTheme`; provide matching foreground and
background roles together. App-specific colors are derived from that selected
scheme, so pop-up role colors also follow dynamic color. The two pop-up action
roles remain visually identical today but can be restyled independently.

Stored calendar colors, built-in selectable calendar palettes, and hex input
are user data. They remain their exact values when the app theme changes.
`contentColorFromHex` resolves stored colors with a themed invalid-value fallback.
The color picker still parses explicit opaque RGB input. Launcher artwork,
vector path coordinates, transparent sizing placeholders, zero spacing, layout
weights, aspect ratios, and measured pixel-to-dp conversions are geometry/content,
rather than application color or size literals to replace.

PDF output has its own print style so a dark device theme does not make printed
reports dark. Existing A4 dimensions, fonts, pagination and colors are preserved.

Run `python3 scripts/check_theme_tokens.py` when touching UI styling. CI runs
this check before the Android unit tests and release build. It rejects new raw
screen sizes/colors/shapes/fonts while allowing zero geometry and content-color
parsing. Add a named role to the theme for a genuinely new treatment; preserve
existing per-role differences unless the owner approves a visible change.

## 15. Accessibility without changing appearance

- A text field's accessibility name (content description) is set only while
  the field is empty. On Android a content description replaces the typed text
  for TalkBack, including character-by-character review while editing.
- External field labels remain outside their outline. Use
  `AccessibleOutlinedTextField` and `LocalAccessibleFieldLabel` (provided by
  `Labeled`) to attach the existing name to the editable node. Floating Material
  labels already supply their own field name. Expose validation errors in semantics.
- Measurement-only and decorative content must not create accessibility targets.
  Clear semantics on the dropdown's invisible measuring captions.
- Custom actions expose a button role. Selected mode/radio controls expose state.
  A whole toggle/radio row owns the action; its child indicator has no duplicate
  callback. Preserve the indicator's existing interactive layout footprint.
- Mark section headings as headings. Calendar cells expose their full date and
  existing result text; colors must not be the only accessible result.
- Reorder handles provide Move Up/Move Down actions and current position in
  addition to pointer dragging. Reuse existing reorder operations and identities.
- Device checks remain necessary for TalkBack, Switch Access, keyboard navigation,
  200% fonts, dynamic colors and actual hit bounds. See STYLE_AUDIT.md for remaining
  contrast, screen-layout and PDF accessibility work.

## 15. Lucky List (October 2026 owner decisions)

Lucky Lists reuse Lists' title field, home rows, item editor and reorder controls.
They have no completion toggle or sub-items. The add-item row is directly below
the items inside the scrolling list. The primary outlined selection button stays
centered at the bottom. The per-list settings cog precedes the editable title.
Winner dialogs use the normal shared dialog title and the named `luckyWinner`
text role, two sp larger than that title. Their actions are **Spin Again**, then
**Okay**, in that owner-specified order. Both use the Primary popup role.

## Compact export range row

Use ExportRangeRow in the export header. Group Export with the stable-width
AppDropdown. Keep the numeric AccessibleOutlinedTextField and unit together
on the same line when space permits, wrapping the pair as one unit. Measure
three digits in bodyLarge plus both fieldContentInsets. Use controlLabel,
related spacing, dialogOptionSubtitle and onSurfaceVariant. Use AppButton
and PopupButton for date controls and picker actions. Disabled format rows
use disabledContent. All colors, corners and spacing follow the active theme.
