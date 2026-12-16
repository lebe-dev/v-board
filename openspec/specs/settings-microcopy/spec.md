# settings-microcopy Specification

## Purpose

Help users understand what Android settings control and what happens to their data. The settings provide equivalent information in Russian and English.

## Requirements

### Requirement: Localized settings labels and help

The Android settings SHALL display labels, subtitles, and hints in the selected app language. The Russian and English text SHALL convey the same actions, conditions, and consequences and use consistent names for the same controls.

#### Scenario: Read a setting in either supported language

- **WHEN** a user opens an affected settings screen in Russian or English
- **THEN** the labels and supporting text use the selected language and preserve the meaning and conditions of the other locale
- **AND** formatted values remain readable with their units and the correct control

#### Scenario: Read the square symbol key setting

- **WHEN** a user opens the Keys screen
- **THEN** the square "?123" option identifies its effect in the label alone

### Requirement: Explain text entry and deletion controls

Settings help SHALL describe the conditions under which suggestions, autocorrection, cursor movement, and deletion act, including the required dictionary, how to undo an automatic correction, and the difference between pausing and deleting by words.

#### Scenario: Review next-word suggestions and autocorrection

- **WHEN** a user reads the next-word suggestions or autocorrection settings
- **THEN** the next-word hint identifies the Russian word-pair dictionary requirement
- **AND** the autocorrection hint identifies space and punctuation as triggers and explains that immediate Backspace restores the original word

#### Scenario: Review the way Delete repeats

- **WHEN** a user reads the text deletion settings in character-by-character mode
- **THEN** the hint explains that the pause starts when a word has been deleted in full
- **AND** the introductory copy describes holding Delete without promising a fixed result for every tap

### Requirement: Identify how speech recognition and text processing use data

Voice settings SHALL distinguish system recognition, recognition by Govorun on the device, and server recognition. Settings for text improvement and remote recognition SHALL identify the data sent, the recipient, and the applicable response or fallback behavior.

#### Scenario: Compare recognition methods

- **WHEN** a user reads the voice input entry or the help for an active recognition method
- **THEN** the entry describes voice settings without promising offline operation
- **AND** method-specific help identifies the possible transfer by the system service, offline Russian recognition by Govorun, or sending each phrase's audio to the selected server, as applicable

#### Scenario: Review privacy details before enabling a server feature

- **WHEN** a user reads server recognition, dictation improvement, or proofreading settings
- **THEN** the texts identify whether audio or text is sent, which server receives it, and when an API key or recognition parameters are included
- **AND** the relevant screens retain the HTTP warning and explain the effect of a missing response

### Requirement: Explain storage and export consequences

Clipboard, diagnostics, and settings backup copy SHALL explain relevant data retention, transmission, and export consequences at the controls that govern them.

#### Scenario: Review clipboard history and sync

- **WHEN** a user reads clipboard or Unison settings
- **THEN** the copy distinguishes kept local history from items sent to other devices
- **AND** it preserves the history limit and the applicable privacy exclusions

#### Scenario: Review diagnostic recording and export

- **WHEN** a user reads the local app log or swipe log settings
- **THEN** the app log copy describes local retention and manual export
- **AND** the swipe log copy discloses that stored data can include the previous and final words, including a retyped word
- **AND** the swipe log copy preserves its retention cap, private-field exclusions, manual export, and exclusion from error reports

#### Scenario: Export settings with API keys

- **WHEN** a user reviews the optional API-key export
- **THEN** the warning explains that included keys are unencrypted and that file recipients can make requests at the user's expense
