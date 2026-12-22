# PULSE Launcher Project Rules

Follow the global Design Tokens (`{4, 8, 12, 16, 24, 32}` spacing, `12.dp` radius, fixed `{13, 14, 20, 28}` sp type scale, `20/500` titles, `14` body, `>= 44x44dp` tap targets, all 6 states with Skeleton loading and Icon+Line+CTA empty states) and hardware constraints (`3GB RAM`, `Unisoc T603`, `PowerVR GE8322`, `Android 16 API 36`).

- Always reference tokens in `PulseTokens` (`DesignTokens.kt`) rather than magic `dp`/`sp` literals.
- Keep Home Screen free of widgets, clock, date, and dock borders while preserving clean wallpaper passthrough.
- Keep App Drawer free of A-Z alphabet sidebar navigation.
- Use Material vector `ImageVector` SVGs only — no raw emoji characters in UI.
