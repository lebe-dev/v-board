# Design

## Context

`KeyboardView` owns the Delete press and repeat timer. `KeyboardService` forwards deletion to `InputLogic`, which handles composing text, autocorrect undo, and editor backspace. See [proposal.md](proposal.md) for the motivation and [the specification](specs/keyboard-deletion/spec.md) for the timing contract.

## Goals / Non-Goals

Keep word-boundary detection in the editing layer and timing in the view. Limit the change to repeats of the on-screen Delete key in character-by-character mode.

## Decisions

1. Store the pause in milliseconds in `KeyboardPrefs`, with a default of zero for existing installations and backups. Display the value in seconds on the Deleting text screen. Use the existing preference file so the setting travels with its backup.
2. Report whether a deletion completed a word from `InputLogic` through `KeyboardService`. Determine the result from the deletion path and editor context. A count of repeat ticks cannot account for composing text, autocorrect, or editor-managed deletion. Reuse the word rules for letters, digits, combining marks, hyphens, and apostrophes. Removing only whitespace or punctuation, undoing autocorrect, or trimming a word while its suffix remains to the right of the cursor does not complete a word.
3. Check completion after the initial key-down deletion and after each character repeat when the pause is positive. Schedule the next step after the greater of the configured pause and the delay that already applies to that step. Use the current repeat cancellation path on release or touch cancellation and bind pending work to the current input session.

## Risks / Trade-offs

- Editor backspace can be asynchronous and some editors expose limited surrounding text. Use the result of the actual edit where it can be confirmed, including through selection updates when needed. Follow the normal repeat cadence when the editor provides insufficient evidence to detect a completed word.
- Reading surrounding text adds work to a fast repeat loop. Use bounded context and skip pause detection entirely when the setting is zero.
