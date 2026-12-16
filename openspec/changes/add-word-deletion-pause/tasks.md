# Tasks

## 1. Pause setting

- [x] 1.1 Store the pause in keyboard preferences and add the English and Russian slider to the character-by-character settings. Verify zero for a fresh configuration, selection of 1 and 2 seconds, persistence after restart, and visibility when switching modes.

## 2. Word deletion and repeat timing

- [x] 2.1 Report completed word deletion through the editing layer. Add focused tests for committed text, composing text, and a swipe-typed word removed in one step. Cover a separator, an internal hyphen or apostrophe, and autocorrect undo so they do not trigger a premature pause.
- [x] 2.2 Apply the pause to the initial Delete press result and to automatic repeats. Verify with touch tests that a continuous hold pauses after each word, a release cancels the repeat, a new press deletes immediately, and zero and the other modes keep their current timing.
- [x] 2.3 Update the Delete modes section in `docs/architecture/editing-and-suggestions.md` and check that it describes how the editing layer reports a completed word and the view schedules the next repeat.

## 3. Integration verification

- [x] 3.1 Verify on Android that holding Delete at the end of multiple words preserves the preceding word and its following space during the pause, resumes when held, and cancels a pending repeat when switching input fields. Exercise both composing text and committed text handled by editor backspace.
- [x] 3.2 Run `just test` and `just lint`.
