# Proposal

## Why

Holding Delete in character-by-character mode can erase part of the preceding word before the user has time to release the key. A configurable pause gives the user time to stop after a whole word has been removed.

## What Changes

- Add a pause slider to the character-by-character option on the Deleting text screen. The slider ranges from 0 to 2 seconds in 0.1-second steps and defaults to 0.
- Pause automatic repeats after each completed word deletion within the same hold. Releasing the key cancels the pending repeat.

## Capabilities

### New Capabilities

- `keyboard-deletion` covers text deletion with the keyboard Delete key.

### Modified Capabilities

## Impact

- Android deletion settings, keyboard preferences, and Delete key repeat scheduling.
- Core editing logic for detecting completed word deletion.
- English and Russian settings resources and the editing architecture documentation.
