# CapCut Parity Engineering Roadmap (Concat Android + Rust)

**Target Stack (Best-in-Class):**
- **Core Engine:** Rust (`src/crates/concat-mobile`) + FFmpeg 7+ (exposed via UniFFI)
- **Android UI:** Kotlin + Jetpack Compose (`android-native/app`)
- **CI / Signing:** GitHub Actions `arm64-v8a` builds (`.github/workflows/mobile.yml`) with fixed `.jks` keystore secrets

**Primary Device Target:** Redmi Note 12 5G (Snapdragon 4 Gen 1, `arm64-v8a`)

## Phase 1 — Touch-First 9:16 Reels Foundation
- [x] Verify green `arm64-v8a` CI build (`mobile.yml`)
- [x] Add `CapCutPresets.kt` (aspect ratios, Snapdragon-tuned export presets, velocity speed curves, clean Malayalam/English caption styles, color look deltas)
- [ ] Wire `CapCutPresets` into `EditorScreen.kt` (Quick Canvas picker), `ClipLook.kt` (1-tap look pills), and `Captions.kt` (style carousel)
- [ ] Confirm touch-first gestures across `Timeline.kt` (pinch-to-zoom, drag-to-reorder, swipe-to-delete) and haptic rotary dials

## Phase 2 — Audio, Beat Sync & Malayalam Captions
- [ ] Surface `Concat` on-device beat markers & *Cut on beats* in `MusicHubSheet.kt`
- [ ] Add on-demand royalty-free catalog entries + video-to-audio extraction polish
- [ ] Route Malayalam + English auto-captions through HarfBuzz shaping with animated word-by-word highlight presets

## Phase 3 — Pro Compositing, Cutout & Enhance
- [ ] Polish chroma key (color picker, strength, shadow, edge feather) and stacked clip masks in `Panels.kt`
- [ ] Port edge-aware refine brush patterns from `darkmode-studio/SubjectLift`
- [ ] Add 1-tap frame/clip enhance handoff to `darkmode-studio/UpscaleStudio` (Sharp Studio)

## Phase 4 — Asset Hub, Templates & Local AI Co-Editor (`EditPilot` equivalent)
- [ ] Connect `darkmode-studio/SandLens` Vercel Edge Proxy for stock B-roll, photos & stickers
- [ ] Add JSON template pack importer compatible with `ezhuthu-packs` style packs
- [ ] Wire `Concat` built-in MCP / JSON-RPC server behind an optional prompt bar (KitBox `AiCommandRouter` pattern) for natural-language rough cuts
