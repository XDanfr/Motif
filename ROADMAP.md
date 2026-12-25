# Roadmap

## Phase 0: Definition and visual direction

- [x] Name and project concept
- [x] Define the first feature roadmap
- [X] Choose final repository name and visual identity

## Phase 1: Android foundation

- [X] Create the Kotlin/Jetpack Compose Android project
- [X] Set minimum and target Android versions
- [X] Add a simple Material 3 Expressive theme
- [X] Add light/dark system theme support (theme switch will also be in settings)
- [X] Add basic navigation between Home and Editor

## Phase 2: First usable editor

- [x] Render a custom wallpaper canvas
- [x] Add circles, rounded rectangles, polygons and lines
- [x] Select an object by tapping it
- [x] Drag objects around the canvas
- [x] Pinch to scale objects
- [x] Rotate objects with two-finger gestures
- [x] Add, duplicate and delete objects
- [x] Add a simple layer list and z-order controls
- [x] Add undo and redo
- [x] Save and restore a local project

## Phase 3: Colours and composition

- [x] Choose a seed colour
- [x] Generate a Material-style tonal palette
- [x] Apply palette roles to shapes and backgrounds
- [ ] Support custom colours and complete user palettes
- [x] Add opacity, outline, fill and dotted-fill options
- [x] Add curated composition presets
- [x] Add alignment guides, snapping and safe areas
- [ ] Add visual balance and contrast rules

## Phase 4: Automatic wallpaper generation

- [x] Add a random wallpaper action from the Home screen
- [x] Generate compositions from templates and constraints
- [x] Add minimum spacing and canvas-boundary rules
- [ ] Detect approximate shape overlaps
- [ ] Offer intentional overlap as an optional style
- [x] Add generation moods such as Calm, Playful, Bold and Organic
- [x] Allow generated wallpapers to be opened in the editor
- [ ] Add regenerate, lock and vary controls

## Phase 5: Export and device support

- [ ] Detect display dimensions and density
- [x] Allow manual canvas dimensions and aspect ratios
- [x] Support lock-screen and home-screen exports
- [x] Support separate cover and unfolded layouts for foldables
- [ ] Add wallpaper-safe areas and crop previews
- [x] Export PNG files at the selected resolution
- [x] Apply wallpapers through Android WallpaperManager
- [ ] Add share and save-to-gallery actions

## Phase 6: Images and richer objects

- [ ] Import images from the Android photo picker
- [ ] Place images inside supported shapes
- [ ] Crop, scale and reposition image contents
- [ ] Add image tint, blur and duotone treatments
- [ ] Extract colours from imported images
- [ ] Add texture and pattern fills
- [ ] Add custom SVG-like paths or additional shape types

## Phase 7: Home experience and presets

- [x] Design the Home screen around Saved, Featured and Create
- [x] Add saved wallpaper thumbnails
- [ ] Add editable preset collections
- [ ] Add favourites and recently edited projects
- [x] Add a featured section using bundled wallpapers initially
- [x] Add a polished empty state
- [x] Add a random wallpaper button to the create flow

## Phase 8: Quality and accessibility

- [ ] Test across phones, tablets and foldables
- [ ] Test portrait, landscape, folded and unfolded states
- [ ] Add accessibility labels and larger touch targets
- [ ] Support reduced motion where practical
- [ ] Optimise rendering and export memory usage
- [x] Add automated tests for palette generation and collision rules
- [ ] Add UI tests for core editing gestures
- [ ] Add crash reporting only if it remains privacy-respecting

## Phase 9: Optional community features

- [ ] Export/import project files
- [ ] Share preset files directly
- [ ] Optional online featured-wallpaper catalogue
- [ ] User submissions and moderation workflow
- [ ] Optional accounts and cloud backup
- [ ] Optional community browsing and remixing

> [!NOTE]
> This roadmap was generated in part by AI to help come up with goals for Motif.
