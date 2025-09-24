# ChessClock Dev Verification Checklist

This document helps manually verify advanced time-control & multi‑stage functionality.

## 1. Advanced OFF Mode
Goal: App behaves like classic single preset, no stage UI noise.

Steps:
1. Launch app (fresh install or clear data optionally).
2. Open Custom Time (Game screen -> Custom button).
3. Ensure the Advanced switch (id: `switchAdvanced`) is OFF by default.
4. Confirm UI elements NOT visible:
   - Per‑player tabs or player stage controls (groupAdvanced hidden).
   - Add Stage button (`btnAddStage`) is visible but adding a stage affects the shared list only (optional future change: hide entirely in OFF mode if desired).
   - Dots containers (`dotsTop`, `dotsBottom`) are hidden on the game screen.
5. Set a base time (e.g., 5 minutes, increment 0) and tap SAVE.
6. On presets list, select it and Start. Clock runs as expected.
7. No crashes, times decrement, increment behavior matches simple mode.

Acceptance:
- No stage dots rendered in GameFragment.
- Saving & starting works with no exceptions.

## 2. Advanced ON Mode (Editing & Managing Stages)
Goal: Per‑player (A/B) stage manipulation works; final stage always last.

Steps:
1. Open Custom Time.
2. Toggle `switchAdvanced` ON.
3. Verify both player stage lists are initialized (copied from shared or default single final stage) – lists are non‑empty.
4. Tap `btnAddStage`:
   - StageEditorDialog opens.
   - Optionally enter Moves = 40, base time delta if desired, leave increment.
   - Save – new stage appears before the final stage (final stage remains last).
5. Edit a stage (tap stage item):
   - Dialog prefilled.
   - Change e.g., moves to 50 -> Save -> list updates in place, order preserved (final stage still last).
6. Swipe a non-final stage to delete -> confirm; list updates.
7. Attempt to delete the last remaining stage -> deletion blocked (list remains with at least one final stage).
8. Turn Advanced OFF then ON again:
   - Previously created A/B lists retained (not re-copied).

Acceptance:
- Final (moves = null) stage always at end after adds/edits/deletes.
- Cannot fully clear list (auto or block ensures at least one final stage remains).

## 3. Saving & Starting Game (Advanced)
Goal: Stages persist; dots reflect counts; promotion updates active dot per side independently.

Steps:
1. With Advanced ON and at least 2 stages for Player A (and maybe distinct thresholds for Player B), SAVE.
2. Start the game from presets list.
3. Observe:
   - `dotsTop` & `dotsBottom` visible.
   - Number of dots = stagesCountA / stagesCountB (exposed in state) respectively.
   - Active dot (tag = `active`) aligns with stageIndexA / stageIndexB (initially 0).
4. Perform one valid TOP move sequence:
   - Start (tap panel appropriate to start clock if needed) then tap TOP panel when it's running to complete move.
   - If threshold met, Player A promotes: top active dot advances (previous becomes `filled`, new becomes `active`).
   - Bottom dots remain unchanged.
5. Repeat moves to test further promotions; ensure each promotion adds the next stage base time correctly.

Acceptance:
- Dot tagging progression: outline -> active -> filled as stages progress.
- Only the moving side’s stage index & dot set progress on its own threshold.

## 4. Legacy Preset Compatibility
Goal: Old serialized presets without stage data load as simple mode (advanced=false) with a single final stage.

Steps:
1. (Optional) Manually inject legacy JSON or use an older build’s saved preset (minutes/increment only).
2. Launch app; open presets list.
3. Select legacy preset -> open Custom Time for edit.
4. Confirm Advanced switch is OFF and shared list shows effectively one final stage (if surfaced later in UI).
5. Start game -> no dots shown.

Acceptance:
- No crash on load.
- advanced=false path taken; dots hidden.

## 5. Data Integrity & Sanitization
Goal: Save pipeline enforces constraints.

Verify (either by code inspection or logs):
- On SAVE, each baseSeconds coerced to < 60.
- Increment seconds non-negative.
- If user (hypothetically) removed all stages manually (future UI), sanitize re-inserts a final stage.
- Final stage present and last (moves=null) after serialization.

## 6. Sound & Clock Regression Sanity
Goal: Existing functionality unaffected.

Steps:
1. With a simple (advanced=false) preset: start, pause, reset cycles still work; increments applied.
2. With advanced preset (Fischer increments on first stage): increments fire after completing moves.
3. Delay stages (if added) count down the delay before main time decrements.

## 7. Edge Cases
- Very large base minutes on later stages: verify addition doesn’t overflow (expected Long safe within minutes range used).
- Promotion when multiple stages share the same move trigger (only first unmet triggers, subsequent requires surpassing trigger).
- Starting from paused state after partial promotions preserves current stage indices and dots.

## 8. Accessibility / Visual
- Dots have sufficient contrast on chosen themes (white vs panel backgrounds).
- Active dot visually distinguishable (ring).

## 9. Crash Watch
Use Logcat while performing steps; confirm no IllegalStateException, NPE, or index errors.

## Quick Reference IDs
| Feature | View ID |
|---------|---------|
| Advanced switch | switchAdvanced |
| Add Stage | btnAddStage |
| Dots top | dotsTop |
| Dots bottom | dotsBottom |
| Save preset | btnSave |
| Start preset | btn_start |
| Top panel | panelTop |
| Bottom panel | panelBottom |

## Follow-Up Enhancements (Optional)
- Player tab UI (A/B toggle) if not yet visible.
- Visual legend or tooltip for stage dots.
- Long-press dot to preview stage parameters.
- Export/import multi-stage presets.

---
Use this checklist before releases touching time control logic.

