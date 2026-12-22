# Home layouts: the design brief (v2)

Every home layout (Shelves, Icon grid, Carousel, Library, Console, Orbit, Spotlight, Stage, Prism) and every games view
follows this brief. It sits on top of [UI-RULES.md](UI-RULES.md) (fit, focus room, text on wallpaper) and the
covers rule in [ARCHITECTURE.md](ARCHITECTURE.md#covers). The visual check is `--tests '*HomeLayoutsShot*'
-Ptandem.shots` (every layout on a realistic library over a bright wallpaper, English and Arabic, plus the states
below: Console's system world, Carousel's box turned round).

## Why there are nine

v1 laid the same folders out in eight arrangements. v2's rule: **a layout earns its place by doing one thing no other
layout does, and by being driven differently.** If two layouts answer the same question the same way, one goes.

| Layout | The question it answers | The one thing it does best | What it shows | How it is driven |
| --- | --- | --- | --- | --- |
| **Shelves** | "What's in my collection?" | The physical shelf: cases at their real shapes, spines | Rows: Continue, systems, collections | ▲▼ shelf, ◀▶ along it, L1 / R1 a shelf |
| **Icon grid** | "Where's my stuff?" | A launcher you arrange yourself (folders, apps, widgets, consoles big or small) | Your tiles | Free 2D, L1 / R1 zoom, X swaps screens |
| **Carousel** | "What do I feel like playing?" | Cinema: one game at a time, the box turns round | Games only, in reels | ◀▶ boxes, L1 / R1 the reel, X the back of the box |
| **Library** | "Where is that one game?" | Speed: every game, filters, sorts, find | Games only, one list | ▲▼ rows, L1 / R1 the order, L2 / R2 letters, X find |
| **Console** | "Which system tonight?" | System worlds: a layout inside the layout | Continue, systems, collections; then one system | ◀▶ row, L1 / R1 tabs, A on a system enters its world, B leaves |
| **Orbit** | "Surprise me, prettily" | Tandem's own toy: a ring you spin | Orbs: systems, collections, apps | ◀▶ spin, A the fan of games |
| **Spotlight** | "Tell me about this game" | Rich detail: story, facts, play stats, screenshots | One rail per group | ▲▼ rail, L1 / R1 group, X the whole story |
| **Stage** | "Show me a system's games, big" | A page per system with its art behind | A page per group | ◀▶ row, L1 / R1 page, X find on the page |
| **Prism** | "What can I play on the next system?" | Switch systems without leaving the game list | A horizontal row of systems and a vertical list of games | ◀▶ system, ▲▼ game, B back to systems |

List was kept only as **Library** (the power view). Its v1 (a few big rows of the same folders) was removed: it did
nothing Shelves didn't.

## How a system, collection or folder opens

Each layout opens folders its own way, kept per layout in `Look.gameViews` (`Look.openView`, `defaultGameView`):

| Layout | Default | Why |
| --- | --- | --- |
| Shelves | Shelf | The physical collection, continued inside |
| Carousel | Carousel | (Carousel's home is already games in reels; a folder from search or a widget opens as one) |
| Library | List | The same rows inside a folder |
| Console | System world (Console only) | The layout inside the layout |
| Icon grid, Orbit, Spotlight, Stage | Grid | A plain, fast grid of covers |
| Prism | Grid | **Browse library** opens the folder from the end of the game list |

The player overrides it per layout: **Settings › Home & layout › How games show › Folders open as**, Start ›
**Folders open as** inside a folder, or the top bar's view chip. Each view keeps its own knobs: Grid its size, card
shape and titles; Shelf its bookcase look; Case and Carousel the card shape; List none (it is dense on purpose).
Shared looks carry the view of their layout.

## The top bar

Pip and Tandem (the name goes first when the bar is short of room), the crumb, Scraping and Open game pills when they matter, the games view chip inside a folder,
the radios, battery and clock. **Stats and Quick are gone by default** (Start and holding Start already open them);
**Dock & widgets › Stats and Quick buttons** brings them back.

## Each layout

### Console

- **Purpose:** pick a system, then live in it. Continue is the cross-system way in.
- **Interaction:** tabs Continue / Systems / Collections (L1 / R1, or ◀▶ past a row's end); ▼ always reaches the
  dock. A on a system **enters its world**: the ground in the system's colour, its art behind, its logo (or name) on
  top, its own tabs **Recent**, **Most played**, **All games**, **More** (its folders, System options with the
  emulator, the plain page). B goes back to Systems on the same system. A second Home press leaves the world too.
- **Sizes:** every tile 116 dp; only the highlighted one grows (FocusCard). No lift of its own: a tile standing
  higher than its neighbours made them count as "below" it, and Down slid sideways instead of reaching the dock.
- **No story:** Console keeps to the logo or name, a line of facts, the row and the dock, on one screen or two. The
  details on the other screen or Read the story (R3) tell it.
- **Motion and sound:** tabs slide the way the shoulder went (cross-fade with Reduce motion); `page` on L1 / R1,
  `select` entering a world, `back` leaving.
- **Bottom screen:** the highlighted game's or system's details.
- **A game running:** it leads Continue (and Recent in its world) and coming back lands on it. Live, not a separate
  element: a pulsing dot on its card and its tab, the hero says Playing now with the time open counting, and holds
  its own buttons, A Resume and Y Close game; Y asks in that hint (Again to close, four seconds) and the card says
  Close it?. A long press on the card opens its options. The shared pieces (LiveDot, LiveBadge, CloseHint in
  ui/LiveGame.kt) are the same on the Resume page, Now playing, the switcher and the bottom screen.
- **Opens on:** Recent, or All games, or the tab it was left on this run (Home & layout › How games show › Systems
  open on, `Look.worldStart`).
- **States:** a system never played opens on All games (empty tabs are dropped); no art leaves the system's ground;
  long names ellipsize in the header, whole on the bottom screen; RTL mirrors tabs and rows.

### Spotlight

- **Purpose:** the richest single-game view; what the owner loved in 0.4 (logo, chips, big readable story,
  play stats), at a higher level.
- **Layout:** a rail (a quarter of the screen) of covers; the highlighted one 1.5× the rest with its whole name on up
  to two lines. The art shows whole above; the logo stands on it with up to three screenshots beside it. Everything
  to read sits **on the art**, which falls softly into the theme's ground from a little above where the words begin
  (measured, so it follows them), in heavier type with the art's text shadow; coloured facts are measured against
  that ground: one quiet line of facts (system, year, rating), the story beside the details (every genre, developer,
  publisher, players; the genres only there), the play stats, the buttons. The buttons and play stats keep their room first; the story and
  details give up lines. No L1 R1 hint among the buttons: the strip over the rail shows the groups.
- **Interaction:** ▲▼ the rail, L1 / R1 the group, X the whole story (scrolling), ▶ away from the rail: only the art.
- **States:** no story: the words say how to get one (Y › Edit game › Find art); no logo: the name in display type;
  players stay left to right in Arabic.

### Carousel

- **Purpose:** the cinema. One game at a time, chosen by feel.
- **Layout:** the game's key art full bleed (on the night, fading at the bottom), a reel of boxes at a box's shape,
  the logo and facts under it, the reel strip above (Recent, All games, each system, each collection).
- **Interaction:** ◀▶ boxes, L1 / R1 spin to the next reel, X turns the box round to its back (story, facts, two
  screenshots, play stats; X or B turns it back, moving on does too), A plays, ▼ the dock.
- **Motion:** the front turns edge-on as the back turns in (one 420 ms float read in graphics layers); neighbours
  fade while the back is shown. Off with Reduce motion: it cuts.
- **States:** no games: the v1 entries with the empty-library prompt; no art: the wallpaper shows.

### Library

- **Purpose:** find any game fast in a big library.
- **Layout:** the count and the order on top (L1 Name R1), search's own filter chips (system, genre, decade,
  rating, status, played, favourites), dense 50 dp rows (cover, name, system · year · genre, and at the end the value
  the order is by: play time, last played, year, rating). The pane beside it: art, logo, facts, story, play stats on
  a legible card.
- **Interaction:** ▲▼ rows, L1 / R1 the order, L2 / R2 a letter (by name) or ten rows, X find among what is shown
  (A on a result lands on it), ▲ from the top row the chips, A on a chip its values.
- **States:** filters that match nothing: Pip and Clear filters; no games: the empty-library prompt.

### Stage

- **Purpose:** a system's games big, a page each, its art behind.
- **Interaction:** ◀▶ the row, L1 / R1 the page, L2 / R2 a letter, **X Find** on the page (search's keyboard and
  filters over the page's games; A lands on the result in the row). X swaps screens only with X button on Swap
  everywhere.
- **The story:** on a dual-screen device the details on the other screen tell it, so the top keeps to the logo, a
  line of facts and the art. With nothing below (one screen, Tandem's bottom screen not up, or showing art or the
  clock) it sits beside the words, plain on the art, as tall as their room (`PlainStory`, `storyBelow`).

### Shelves, Icon grid, Orbit

Unchanged in v2 apart from the shared rules: Shelves is the physical-collection home (and opens folders on a shelf
by default only here), the icon grid is the arrangeable launcher, Orbit the toy ring.

## The design system

### Spacing and type

- Spacing steps: 4, 6, 10, 14, 22, 30 dp. Gaps inside a block 4–6, between blocks 10–14, screen edges 22–30.
- Type steps: focal name `displaySmall` (or the logo, 46–120 dp tall); facts `titleSmall` / `labelLarge`; story
  `bodyMedium` / `bodyLarge` (24 sp lines on Spotlight), two to five lines; labels `labelSmall`. No more than
  three sizes in one block.
- The top bar (52 dp) lies over every layout but the icon grid; a layout's own top line starts under it.

### Focus and sizes

- One focal thing, the biggest and brightest. In a row or rail every item has the same size; only the highlighted
  one grows (FocusCard's growth, or Spotlight's 1.5× rail tile). Never a second transform that lifts it: that breaks
  D-pad geometry.
- ▼ from a layout's main row always reaches the dock when the dock is below it.

### Art on any theme

- Covers are opaque on their system's ground; covers that step back dim under the night, never go see-through.
- Key art lies on the theme's night, opaque, and fades with `fadeMask`; a system world's ground is the system's colour
  deepened into the night.
- **Words over art sit on a legible card** (`Legible.of`, measured contrast, rounded, the theme's own card colour)
  whenever they are more than a name and one line of facts: Carousel's box back, Library's pane.
  A name and one line may sit on the art with `overArt()` shadows. Spotlight is the one exception: its words sit on
  the art itself, which darkens (pales on a light theme) and falls into the theme's ground from just above them
  (measured), with `overArt()` type. No grey
  bands.

### Controller grammar

| Button | Meaning on every home |
| --- | --- |
| D-pad | One item |
| L1 / R1 | The next bigger unit of what is on screen: tab, reel, page, group, order (Library) |
| L2 / R2 | Letters (or a page) in a list of games; R2 opens the side panel where there is no list |
| X | Find (Stage, Library), More about this game (Spotlight's story, Carousel's box back), swap screens (icon grid, Orbit) |
| R3 | The highlighted game's whole story in the reader (every layout; a tap on a clipped story does the same) |
| Y | The highlighted thing's options |
| A / B | Open or play / one layer back (a world, a turned box, a story, then the layout's start) |
| Start / Select | The Start panel / Surprise me |

### Long stories

- A game's story is never cut with "…". Wherever it shows in part (Stage's card, Spotlight, Carousel's box
  back, Library's pane, a system's list, the details on the other screen) it is a `ClippedStory` (ui/StoryBox.kt):
  whole lines up to the box's line count and height, a fade where more is hidden, and a **Read more** hint (the Read
  the story command, R3 by default) in the box's end corner when something is.
- Once the highlight rests (2.5 s) the clipped story scrolls slowly to its end (`StoryDrift`, 18 dp/s), holds, and
  eases back to the top. Any input puts it back at the top to wait again, so it never moves while you navigate; it
  holds still with Reduce motion, animations off or Battery saver. One float in a graphics layer: no recomposition.
- R3, the hint or a tap opens `StoryReader`, the whole story with its paragraphs, in a popup: ▲▼ scroll, A or B close.
- The details on the other screen set the story plain on the art (`PlainStory`, ui/StoryBox.kt): only the soft
  art-tinted shade (`artScrim`) and the words' glow behind it, the last line fading, and the Read hint inline at its
  end with no pill. The logo gives way first (`detailsLogoCap`), so the story always keeps four whole lines; trophies
  and the play status share one line under the facts (`TrophyStatusLine`); the facts end with the time played, once.

### Motion

- One `Animatable` (or one animated float) per moving row, rail or turn, read in graphics layers; no recomposition
  per frame, no blur in a frame that moves.
- The backdrop and words follow the highlight only once it rests, so skimming loads no art.
- Pages, tabs and reels move the way the shoulder went (mirrored in right to left); Reduce motion cross-fades.

### Right to left

Rows run from the right, R1 is still the next thing. Latin names inside Arabic lines use `TextDirection.Content` and
`joinParts`; numbers without letters ("1–2") are isolated left to right.
