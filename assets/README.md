# Approved visual assets
- Source: existing Calma Figma Design, active page, no alteration to original design/backup.
- Logo, 12 LUMI-labeled expressions, 5 mood variants, three navigation icons and two header icons exported as isolated SVG. PNG counterparts rendered at 2x density with transparent backgrounds. Some labeled expressions use identical original vectors; do not invent new appearance to separate them without design review.
- Capsule-navigation.png is a bounded design reference, not an image to paste into the actual app. Implement using Compose components and vectors.
- Use Android VectorDrawable conversion only after verifying shapes; where SVG features are unsupported use PNG.
- Plus Jakarta Sans is not bundled; obtain from official licensed distribution with license file and verify weights at implementation. Design tokens are in design-tokens.json and node links in ASSET_MANIFEST.json.
- Screen-index JSON includes 270 frame references, including design system and non-screen frames, from three active pages. Consult docs/FIGMA_SCREEN_INDEX.md.

## Administrator Android v1.2
admin-android-preview.png adalah cuplikan asli tiga frame dari Figma page 264:1586; hanya referensi visual, bukan aset runtime.
