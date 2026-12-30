# AGENTS.md

Guidance for AI coding agents (Antigravity, Claude Code and others) working in this repository. `CLAUDE.md` imports this file, so edit the rules here.

## What this is

A client-side Minecraft UI library (widgets, layouts, dialogs, textures) that the Enhanced mods bundle inside their own jars. One source tree builds for Minecraft 26.1–26.4 on Fabric and NeoForge with Stonecutter. Java 25.

The look and design rules are in `~/Documents/Mod-UI-Design-System/UI_DESIGN_SYSTEM.md`. Read it before changing anything visual.

## Commands

Gradle projects are named `<minecraft>-<loader>`, e.g. `:26.4-fabric`, `:26.1-neoforge`.

| Command | What it does |
|---|---|
| `./gradlew :26.4-fabric:test` | Unit tests on the active version (fast check) |
| `./gradlew :26.4-fabric:test --tests '*UiHistoryTest'` | A single test class; append `.methodName` for one method |
| `./gradlew build` | Compiles and tests all 8 version/loader projects, and checks the jar size |
| `./gradlew :26.4-fabric:runGallery` | Starts the game with the gallery; join a world and press G |
| `./gradlew :26.4-fabric:runGalleryTest` | Drives the gallery in the real game with mouse and keyboard; screenshots go to `build/gallery/<project>` |
| `./gradlew publishToMavenLocal` | Makes `com.github.kdgaming0:enhanced-ui-<loader>:<version>+<minecraft>` available to the mods on this PC |
| `./gradlew publish` | Releases all 8 to `https://maven.kdhub.dev/releases` after the tests, then tags the commit as `v<mod.version>` and pushes the tag. Needs everything committed. Only when the user asks: a released version can never be changed |

The gallery tasks exist only in the Fabric projects. There is no linter.

## Hard constraints

- **Public API is append-only.** The game loads only the newest copy of this library for all mods, so once a mod has been released with it, never rename or remove a public method or texture. Raise `mod.version` in `stonecutter.properties.toml` for every release.
- **Jar size limit** of 150,000 bytes without the license text (`maxJarSize` in both `build.*.gradle.kts`), enforced by `check`. Simplify something before raising it.
- No dependency on Fabric API in `src/main`; only the gallery uses it. `NeoForgeEntrypoint` is an intentionally empty class that NeoForge requires.
- What only makes sense in one mod belongs in that mod, by extending these classes there.
- **Only the main building blocks belong here.** Do not add a part for what a few lines with the existing ones can do, such as a reset button, a button that says "Copied!", or an item grid (`ItemGridPage` in the gallery builds one from `UiVirtualList`).

## Multi-version code

Write code for 26.4 (`26.4-fabric` is the active and VCS version). Two mechanisms cover older versions:

- `//? if >=26.4 { ... //?} else { /* ... *///?}` comments in the source. The commented-out branch is live code for other versions, so change both branches together. Keep these inside `UiScreen`, `UiWidget`, `UiTextField`, `UiScrollArea`, `UiVirtualList` and `UiColorPicker`, so that new parts need none.
- Text replacements in `stonecutter.gradle.kts` for simple renames (`minecraft.gui.setScreen`, `GuiPipeline.TEXTURED`, and the volume argument of `SimpleSoundInstance.forUI`). They match exact text, so write these calls the way existing code does.

Compiling on 26.4 proves nothing about the older versions; run `./gradlew build` after touching Minecraft APIs. Per-version dependencies are in `stonecutter.properties.toml`. The Fabric and NeoForge build scripts duplicate shared settings, so change both.

## Architecture

**Screens rebuild instead of updating.** A menu extends `UiScreen` and creates every widget in `build()` from its current state. `edit(change)` applies a change and calls `refresh()`, which throws all widgets away and calls `build()` again. So never keep widget references across a change, and keep state outside widgets. Continuity across rebuilds comes from string keys:

- `add(key, widget)` registers in `UiControls`, which finds the same control again by card, key and occurrence to restore focus. The gallery test also finds widgets by these keys.
- `addArea(key, area)` keeps the scroll position per key. Fill the area before `build()` ends.

`init()` and `rebuildWidgets()` are final; the hooks for menus are `build`, `onBuilt`, `renderBehind`, `renderInFront`, `tip`, `history`, `onHistoryMoved`, `hasUnsavedChanges` and `closeInner`.

**Undo** is optional: return a `UiHistory` of immutable state snapshots from `history()`. Live changes (slider drags, the color picker) go between `beginLive()` and `endLive(keep)`, using `UiHistory.replaceCurrent` meanwhile, and become one undo step. `pushTyping` merges typing in the same field into one.

**Popups are not screens, dialogs are.** `UiScreen` holds at most one `UiPopup`, draws it last and sends it all input, while widgets below see no mouse. `UiDialog` is itself a `UiScreen` with a `parent`. Mouse back/forward works through `closeInner()` (popup and screen), which returns the `Runnable` that opens the closed part again.

**Layout:** `UiToolbar` and `UiSidebar` are builders that create widgets and register them on the screen; `UiSidebar` puts rows in cards inside a `UiScrollArea`. `UiVirtualList` is for long lists, without a widget per row.

**Theme:** `UiTheme` reads its mode from a `Supplier` on every call because the user can switch at any time. Ask for colors and sprites while drawing, and never cache them. A mod can pass its own namespace to use its own textures.

**Rendering performance:** always draw surfaces with `UiDraw.sprite`, which splits them over strata to avoid quadratic overlap checks, and changing text with `UiText`, which only measures again when the text or width changes.

## Adding a part

| New | How |
|---|---|
| Widget | A class in `widget/` extending `UiWidget`; only `render`, `onClick` and `keyPressed` are needed |
| Popup | A class in `popup/` implementing `UiPopup`, opened with `UiScreen.showPopup` |
| Dialog | A class in `dialog/` extending `UiDialog`, or `UiSearchDialog` for a list with search |
| Kind of list entry | A `Lead` in `UiRowContent` |
| Kind of row in a card | A method in `UiSidebar` |
| Icon | A white 16×16 image in `sprites/ui/icon/`, used with `theme.icon("name")` |
| Themed surface | A sprite and its `.mcmeta` in each of `dark/`, `light/` and `transparent/` |
| Word used by several menus | `UiTexts` and `en_us.json` |

Then show it in the gallery and test its behavior in `GalleryTest`. JUnit tests in `src/test` cover only logic that needs no running game.

**The gallery** (`src/gallery`) is a neutral catalog of the library and must not look like the menu of one mod. Each `Page` is a class with cards; `GalleryCards.row` puts a name, the live part and the code that makes it in one row, and its tooltip says when to use the part. Also list new parts in `OverviewPage`. `ExampleMenu` is the complete example of a menu.
