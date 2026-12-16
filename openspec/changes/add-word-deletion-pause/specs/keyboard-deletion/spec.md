# Keyboard Deletion

## Purpose

Defines how the keyboard Delete key repeats and lets users control when it moves on to the next word.

## ADDED Requirements

### Requirement: Configure the pause after deleting a word

The keyboard SHALL offer a pause slider in character-by-character mode. The slider SHALL range from 0 to 2 seconds in 0.1-second steps, default to 0, and retain the selected value across mode changes and app restarts. The control SHALL be available in English and Russian.

#### Scenario: No pause has been configured

- **WHEN** a user opens character-by-character deletion settings without a saved pause
- **THEN** the slider shows 0 and Delete repeats at its usual cadence

#### Scenario: A user switches deletion modes

- **WHEN** a user sets the pause to 1.2 seconds, selects another deletion mode, and returns to character-by-character mode
- **THEN** the slider is hidden in the other mode and shows 1.2 seconds on return
- **AND** the other deletion mode follows its own timing

### Requirement: Pause after each completed word deletion

With a positive pause in character-by-character mode, the keyboard SHALL wait at least the selected duration after a Delete step removes the last remaining character of a word before performing another automatic step in the same hold. The initial Delete step SHALL count toward this rule.

#### Scenario: The user releases Delete after one word

- **WHEN** the user holds Delete at the end of "первое второе" until "второе" is gone and releases during the pause
- **THEN** "первое " remains, including its trailing space

#### Scenario: The user holds Delete across multiple words

- **WHEN** the user keeps holding Delete after a word is gone
- **THEN** deletion resumes after the pause and pauses again if it removes the next word

#### Scenario: The initial press deletes a whole word

- **WHEN** the initial press removes a one-character word or a swipe-typed word configured for whole-word removal and the user keeps holding
- **THEN** the automatic repeat waits for both the normal hold threshold and the configured pause measured from the initial deletion

#### Scenario: The user presses Delete again

- **WHEN** the user releases Delete during a pause and presses it again
- **THEN** the new press deletes immediately using the usual backspace behavior
