# Enhanced UI

The menu library behind the Enhanced mods by Kd_Gaming1.

It runs on Minecraft 26.1 to 26.4, on both Fabric and NeoForge.

![The Enhanced UI gallery with the color picker open](docs/gallery.png)

## What's in it

- Buttons, switches, sliders, steppers, text fields, dropdowns, checklists and a color picker
- Rows, lists you can drag into another order, and a list that stays fast with thousands of entries
- Dialogs: confirm, pick something from a searchable list, or build your own
- Dark, light and transparent themes that can be switched while a menu is open
- Undo and redo, keyboard navigation, mouse back/forward, and a warning before unsaved changes are lost

The easiest way to see it all is the gallery, a menu that shows every part next to the code that makes it:

```
./gradlew :26.4-fabric:runGallery
```

Join a world and press G. Hover over a part to see when to use it, and click its code to copy it.

## Using it in your mod

Add the repository:

```kotlin
repositories {
    maven("https://maven.kdhub.dev/releases")
}
```

Then bundle the library with your mod.

Fabric:

```kotlin
include(implementation("com.github.kdgaming0:enhanced-ui-fabric:0.1.1+26.4")!!)
```

NeoForge:

```kotlin
jarJar(implementation("com.github.kdgaming0:enhanced-ui-neoforge:0.1.1+26.4")!!)
```

The part after the `+` is the Minecraft version: `26.1`, `26.2`, `26.3` or `26.4`.

If several installed mods bundle the library, the game loads only the newest copy and they all share it.

## Your first menu

Extend `UiScreen` and add your widgets in `build()`:

```java
public final class MyScreen extends UiScreen {
    private static UiThemeMode mode = UiThemeMode.DARK; // Load and save this with your config
    private static final UiTheme THEME = new UiTheme(() -> mode);

    private boolean muted;

    public MyScreen(Screen parent) {
        super(THEME, Component.literal("My mod"), parent);
    }

    @Override
    protected void build() {
        UiToolbar toolbar = new UiToolbar(this);
        toolbar.button(Side.RIGHT, "done", Variant.PRIMARY, CommonComponents.GUI_DONE, 60, this::onClose);
        toolbar.theme(Side.RIGHT, () -> mode = mode.next());

        UiScrollArea area = new UiScrollArea(THEME, width - UiSidebar.DEFAULT_W, UiToolbar.HEIGHT,
                UiSidebar.DEFAULT_W, height - UiToolbar.HEIGHT, Component.literal("Settings"));
        UiSidebar cards = new UiSidebar(this, area);
        cards.beginCard(Component.literal("Sound"), Component.empty());
        cards.label(Component.literal("Muted"));
        cards.toggle(muted, "muted", on -> muted = on);
        cards.nextRow();
        cards.endCard();
        cards.finish();
        addArea("settings", area);
    }
}
```

The one thing to know is that `build()` runs again after every change. Keep your settings in fields, as `muted` is here, and
don't hold on to widgets. When you change something yourself, wrap it in `edit(() -> ...)` so the menu updates. The names
you pass in, like `"muted"`, are how the menu finds the same control again, so keyboard focus and scroll position survive.

For undo, return a `UiHistory` from `history()`. `ExampleMenu` in `src/gallery` is a complete menu with undo, saving and a
live preview, and a good one to copy from.

## Working on the library

You need Java 25.

| Command | |
|---|---|
| `./gradlew :26.4-fabric:test` | Quick unit tests |
| `./gradlew build` | Builds and tests every version, and checks that the jars stay under 150 kB |
| `./gradlew :26.4-fabric:runGalleryTest` | Clicks through the gallery in a real game and saves screenshots in `build/gallery` |
| `./gradlew publishToMavenLocal` | Installs it on your own PC, to try a change in a mod before it's released. Add `mavenLocal()` to that mod's repositories |

The gallery test uses your clipboard, so don't run two at the same time.

Write code for 26.4. [Stonecutter](https://stonecutter.kikugie.dev/) turns it into the older versions, using the `//? if`
comments you'll see in a few base classes such as `UiScreen` and `UiWidget`. Run the full build before you're done, since
code that compiles on 26.4 can still break on 26.1.

New widgets extend `UiWidget`, popups implement `UiPopup`, and dialogs extend `UiDialog` or `UiSearchDialog`. Draw
backgrounds with `UiDraw.sprite` and text that changes with `UiText`, because the plain Minecraft calls get slow in big
menus. Add new parts to the gallery, and test what they do in `GalleryTest`.

Two things to keep in mind:

- Once a mod has shipped with the library, public methods and textures can't be renamed or removed. Since all mods share the
  newest copy, that would break the ones built against an older version.
- If only one mod would use something, it belongs in that mod.

## License

[GPL-3.0-or-later](LICENSE)
