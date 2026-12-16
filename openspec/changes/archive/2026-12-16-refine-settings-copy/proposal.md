# Refine Android settings copy

## Why

Several settings labels and hints make it hard to tell what a control changes. The voice input entry suggests that recognition is always offline, the Delete hint promises a single-character deletion, and the swipe log notice omits words that the log can store.

## What Changes

- Revise the audited settings labels, section headings, subtitles, and hints in Russian and English.
- Use consistent terms for the strip above the keys, recognition methods, and Delete actions. Remove the square-key subtitle where the label already describes the effect.
- Describe the available recognition methods, deletion behavior, data sent to servers, and data recorded or exported by diagnostics. Preserve the conditions users need to make informed choices.
- Limit UI changes to displaying the revised settings copy and placing supporting text beside the associated control.

## Capabilities

### New Capabilities

- `settings-microcopy` covers bilingual Android settings labels and supporting text, including disclosures about data, connectivity, and destructive actions.

### Modified Capabilities

## Impact

The change affects Android settings screens and their default and Russian string resources. Resources shared with the keyboard may need settings-specific keys. Settings behavior, the keyboard UI, persisted preferences, and backup compatibility are outside the change scope.
