# Tasks

## 1. Main settings, appearance, and typing

- [x] 1.1 Apply the reviewed main settings and appearance copy in both locales. Open the main list, Keys, Theme, and Emoji settings and verify the subtitle removal and the labels for the affected controls.
- [x] 1.2 Apply the reviewed typing, suggestion, autocorrection, cursor, full-screen, and word-pair copy. Verify the next-word dictionary hint, the autocorrection undo hint, the two cursor modes, and the formatted word-pair download size in both languages.
- [x] 1.3 Once the `add-word-deletion-pause` slider is in the implementation base, apply the deletion introduction and the new slider label and helper text. Run `DeleteKeyScreenTest` and verify the helper is shown with the slider in character-by-character mode.

## 2. Voice and text improvement

- [x] 2.1 Apply the reviewed voice entry, recognition, microphone, and dictation controls copy. Review the Settings introduction for system, Govorun, and server recognition in both locales and verify that the availability status still appears where applicable.
- [x] 2.2 Apply the reviewed server, dictation improvement, proofreading, and prompt copy. Verify the outgoing data descriptions against the current request types and check that the HTTP warnings and recognition data notice still appear in the applicable settings states.

## 3. Clipboard, buttons, and application settings

- [x] 3.1 Apply the clipboard, quick replies, custom buttons, and Unison copy. Open the clipboard in both switch states and verify the two supporting hints, the history information, and the continued disabled state of the extraction option when the suggestion strip option is off.
- [x] 3.2 Apply the diagnostics, updates, and backup copy. Review the local and exported log disclosures, the swipe log data fields, the update hint, and the warning shown for optional API-key export in both languages.

## 4. Integration verification

- [x] 4.1 Verify Russian and English resource parity, positional format arguments, and Android XML escaping for the changed strings. Check that resources shared with the keyboard still produce the existing keyboard copy.
- [x] 4.2 Run the existing `SettingsActivityRenderTest` and inspect the revised screens in both languages for readable wrapping, matching labels and supporting text, and preserved accessibility descriptions. Run `just test` and `just lint` before committing.
