# Implementation Plan: Drag and Drop for Pokémon TCG Cards

## 1. Prerequisites
- Install `@angular/cdk` to enable the Angular Drag and Drop utility.
- Add `DragDropModule` to the `imports` array in `play.component.ts`.

## 2. Structural Changes (Template)
- **Source Zone**: Hand cards will be marked with `cdkDrag` and stored in a `cdkDropList`.
- **Target Zones**:
  - **Your Bench**: `cdkDropList` to receive Basic Pokémon.
  - **Your Active**: `cdkDropList` to receive Active Pokémon or Evolutions.
  - **Attached Cards**: Individual drop lists on Pokémon to receive Energy or Tools.
- **Data Transfer**: Use `[cdkDragData]="card"` to pass the card instance during the drag.

## 3. Logic Implementation (`play.component.ts`)
- Implement a `handleDrop(event: CdkDragDrop<any>)` method.
- Determine the action based on `event.container.id` and `event.item.data`:
  - If `Target == Bench` and `Card == Basic Pokemon` -> Call `playPokemon()`.
  - If `Target == Active` and `Card == Basic/Evolution` -> Call `selectActive()` or `promptEvolve()`.
  - If `Target == Pokemon` and `Card == Energy` -> Call `promptAttachEnergy()`.
- Ensure the existing click-to-select flow remains as a fallback for accessibility.

## 4. Visual Feedback & UX
- Use CDK classes (`.cdk-drag-preview`, `.cdk-drop-list-dragging`) for animations.
- Implement conditional highlighting: only light up valid drop targets when a card is being dragged (e.g., highlight Bench when dragging a Basic Pokémon).
- Add "Snap back" animations for invalid drops.

## 5. Verification
- Verify that the `GameStateSnapshot` updates correctly via WebSockets after a successful drop action.
- Ensure no logic is calculated on the frontend (maintain the "dumb UI" principle).