# 07: UI refresh, app icon, light and dark mode

Screens read color, spacing and shape from the theme.
The app follows the system light or dark setting by default; Settings can force either.
The design is built; how it looks on a device is not checked by the build.

## Decisions

- Printer states use semantic `StatusColors` (printing, paused, finished, error, offline, unknown), each a container and content pair defined for light and for dark.
- Brand colors come from a fixed light and dark scheme in `MyBambuddyTheme`; dynamic (wallpaper) color is off by default and a switch in Settings turns it on for Android 12 and later.
- `ThemeMode.SYSTEM` is the default and follows `isSystemInDarkTheme()`.
- One `StateChip` renders every state chip, so no screen keeps its own.
- Spacing and shape values come from `Dimens` and the app shapes; the Material 3 type scale is used.
- The app is edge to edge.
- The launcher icon is an adaptive icon with a monochrome layer for themed icons, delivered as vector drawables (background, foreground, monochrome).

## Design

```mermaid
flowchart TD
  repo["SettingsRepository.themeMode, dynamicColor"] --> main[MainActivity]
  main --> theme["MyBambuddyTheme(themeMode, dynamicColor)"]
  theme --> dark["SYSTEM: isSystemInDarkTheme()<br/>LIGHT or DARK: forced"]
  theme --> dyn["dynamicColor and Android 12+: dynamic scheme<br/>else brand light or dark scheme"]
  theme --> status["LocalStatusColors provides StatusColors.Light or StatusColors.Dark"]
  dark --> screens["screens read MaterialTheme.colorScheme and MaterialTheme.statusColors"]
  dyn --> screens
  status --> screens
```

## Tests

- `StatusColorsTest` checks that every state pair and the brand pairs reach WCAG AA contrast (4.5) in light and dark.
- `ContrastRulesTest` checks the theme, chip, widget and icon color pairs (design 34).
- Not checked by the build: that no screen uses a literal color, and the look of each screen in both modes.
