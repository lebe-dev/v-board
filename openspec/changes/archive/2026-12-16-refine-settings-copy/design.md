# Design

## Context

The Android settings screens bind localized resource IDs to titles, subtitles, and hints. Some IDs are also used by the keyboard. The word-deletion pause is being delivered by `add-word-deletion-pause`, which already defines the slider's behavior and persistence.

## Goals / Non-Goals

- Deliver the proposed Russian and English copy in the audited settings controls.
- Keep existing control states, accessibility semantics, navigation, and callbacks.
- Limit code edits to settings text bindings. Keyboard UI, diagnostics payloads, settings storage, and backup format are outside the implementation scope.

## Decisions

1. Update resource values in place when all consumers are in scope. Where a resource is shared with the keyboard, use a settings-specific resource to keep the keyboard text stable. Keep format tokens, units, plurals, and Android XML escaping valid in both locales.
2. Use the existing supporting text API when a short label needs explanation. Remove the redundant square-key subtitle and its resource if unused. Add supporting text to the clipboard toggles and the word-pause slider in the existing tiles. Keep the slider label and value exposed to accessibility services.
3. Use the current recognition state to select the introduction. The system and Govorun strings describe their respective recognition methods. The existing status rows convey availability. Keep existing server warnings, data disclosures, and unavailable-state messages where the table specifies no replacement.
4. Use "панель над клавишами" and "suggestion strip" for the strip shared by suggestions and buttons. Use "клавиша удаления" and "Backspace" where an instruction refers to the key.

### Proposed copy for review

Resource IDs identify the existing setting or text slot. A new supporting slot is identified by its control. The text pairs below are the review draft for this change.

#### Main settings and appearance

| Setting or resource | Russian | English |
| --- | --- | --- |
| `settings_voice_link_summary` | Распознавание речи, микрофон и завершение диктовки | Speech recognition, microphone and dictation controls |
| `keys_link_summary` | Форма клавиш "?123", Enter и поиска | Shape of the "?123", Enter and Search keys |
| `keys_square_mode_summary` | Remove the subtitle | Remove the subtitle |
| `keys_square_action_summary` | Меняет форму клавиш Enter и поиска | Changes the shape of the Enter and Search keys |
| `theme_enter_only_summary` | Enter берёт цвет выбранной темы. Остальная клавиатура использует цвета темы "Классика". | Enter uses the selected theme's color. The rest of the keyboard uses Classic colors. |
| `settings_emoji_groups_summary` | Скрывайте группы, например "Спорт" или "Игры" | Hide groups such as Sports or Games |
| `settings_emoji_note` | Хотя бы одна категория должна оставаться включённой. | Keep at least one category enabled. |

#### Typing

| Setting or resource | Russian | English |
| --- | --- | --- |
| `settings_suggestions_link_summary` | Следующее слово и исправления опечаток | Next-word suggestions and typo corrections |
| `settings_suggest_always` | Подсказки в дополнительных полях | Suggestions in more fields |
| `settings_suggest_always_summary` | Например, в строках поиска. В полях паролей подсказки скрыты. | For example, in search boxes. Suggestions stay hidden in password fields. |
| `settings_suggest_next_word_summary` | Может предложить "утро" после слова "доброе" и пробела. Нужен словарь пар слов для русского языка. | After a space, the keyboard can suggest "утро" after "доброе". Requires the Russian word-pair dictionary. |
| `settings_suggestion_timeout_description` | После паузы в наборе подсказки исчезнут, и кнопки вернутся | After a pause in typing, the suggestions disappear and the buttons return |
| `settings_fuzzy_prefix` | Дополнять слова с опечатками | Complete words with typos |
| `settings_spatial_tap_model_summary` | Касание у края клавиши повышает вероятность соседней буквы | A tap near the edge of a key makes the neighboring letter more likely |
| `settings_tap_autocorrect` | Автоисправление опечаток | Autocorrect typos |
| `settings_tap_autocorrect_summary` | Срабатывает после пробела или знака препинания. Нажмите клавишу удаления сразу после исправления, чтобы вернуть исходное слово. | Applies after a space or punctuation mark. Press Backspace right away to restore what you typed. |
| `settings_two_edit_corrections` | Учитывать до двух опечаток | Allow up to two typos |
| `settings_two_edit_corrections_summary` | Для слов от 5 букв | Applies to words of 5 letters or more |
| `settings_space_drag_trackpad` | Трекпад | Trackpad |
| `settings_space_drag_trackpad_summary` | Удерживайте пробел и двигайте пальцем по клавиатуре. У края курсор продолжает двигаться. В многострочных полях можно двигаться вверх и вниз. | Hold the space bar and slide across the keyboard. The cursor keeps moving at the edge. In multiline fields, you can also move up and down. |
| `settings_space_drag_linear_summary` | Удерживайте пробел или ведите по нему. Курсор движется вдоль текста и может переходить между строками. | Hold or slide along the space bar. The cursor moves through the text and can cross line breaks. |
| `settings_fullscreen_summary` | Кнопка на панели над клавишами открывает текст поля на весь экран. Доступность зависит от приложения. | The button on the suggestion strip opens the field's text in full screen. Availability depends on the app. |
| `delete_key_note` | Выберите, как удаляется текст при удержании клавиши. | Choose how text is deleted when you hold Backspace. |
| `delete_word_pause` | Пауза между словами | Pause between words |
| Word-pause slider supporting text | При посимвольном удалении клавиатура делает паузу, когда слово удалено целиком. | When deleting one character at a time, the keyboard pauses after a whole word is gone. |
| `word_pairs_download_summary` | Помогает распознавать жесты с учётом предыдущего слова и подсказывать следующее. Для русского языка. Загрузка с GitHub, %1$d МБ на устройстве. | Uses the previous word to improve swipe recognition and suggest the next word. For Russian. Downloads from GitHub and uses %1$d MB on your device. |

#### Voice input and text improvement

| Setting or resource | Russian | English |
| --- | --- | --- |
| `settings_engine_system` | Системное распознавание | System recognition |
| `settings_engine_system_summary` | Использует язык раскладки. Системный сервис может отправлять аудио на свои серверы. | Uses the keyboard language. The system service may send audio to its servers. |
| `settings_voice_summary` | Речь распознаёт системный сервис. Он может отправлять аудио на свои серверы. | The system service recognizes speech and may send audio to its servers. |
| `settings_voice_summary_remote` | Аудио каждой фразы отправляется на выбранный сервер. | Audio from each phrase is sent to the selected server. |
| `settings_voice_summary_govorun` | Говорун распознаёт русскую речь офлайн. Аудио остаётся на телефоне. | Govorun recognizes Russian speech offline. Audio stays on your phone. |
| `settings_microphone_why` | Микрофон используется только во время диктовки. | The microphone is used only while you dictate. |
| `settings_pause` | Пауза в конце фразы | End-of-phrase pause |
| `settings_pause_summary` | Сколько ждать в тишине перед завершением фразы. | How long to wait in silence before ending a phrase. |
| `settings_mode_after_pause_summary` | Текст каждой фразы вставляется автоматически. | Each phrase is inserted automatically. |
| `settings_mode_repeat_tap_summary` | Нажмите микрофон ещё раз, чтобы вставить текст. Нажмите ×, чтобы отменить диктовку. | Tap the microphone again to insert the text. Tap × to cancel dictation. |
| `feature_dictation_summary` | Сервер получает распознанный текст. Клавиатура вставляет ответ сервера или исходный текст, если ответа нет. В режиме "После паузы" фразы отправляются по одной. | The server receives the transcript. The keyboard inserts the server's reply, or the original transcript if there's no reply. In "After a pause" mode, phrases are sent one at a time. |
| `feature_proofread_summary` | Кнопка вычитки отправляет на сервер выделенный текст или всё поле и заменяет отправленный текст ответом. Нажмите кнопку ещё раз, чтобы вернуть исходный текст до продолжения набора. | The proofreading button sends the selection or the entire field to the server and replaces the text it sent with the reply. Tap again before you resume typing to restore the original. |
| `prompts_note` | Промпты можно выбрать для диктовки, вычитки и распознавания на сервере. Если выбрано несколько, их тексты объединяются. | Choose prompts for dictation, proofreading or server recognition. If you select several, their text is combined. |
| `remote_language_summary` | Код языка, например ru или en. Пустое поле включает автоопределение. | Language code, such as ru or en. Leave blank for automatic detection. |
| `server_notice` | В зависимости от функции на выбранный сервер отправляется текст или аудио. Если задан API-ключ, он тоже передаётся серверу. За обработку данных отвечает владелец сервера. | Depending on the feature, the selected server receives text or audio. It also receives your API key if you've set one. The server owner is responsible for processing the data. |

#### Clipboard, custom buttons, and quick replies

| Setting or resource | Russian | English |
| --- | --- | --- |
| `settings_clipboard_link_summary` | Недавно скопированное и история | Recent clips and history |
| `settings_clipboard_off_summary` | Кнопка и недавние элементы скрыты. История сохранена, новые элементы в неё не добавляются. | The button and recent clips are hidden. Your saved history is kept. New clips aren't added. |
| `settings_clipboard_strip` | Недавнее на панели над клавишами | Recent clips on the suggestion strip |
| Clipboard recent clips supporting text | Показывать скопированный текст и изображения. | Show copied text and images. |
| `settings_clipboard_extracted` | Ссылки и контакты | Links and contact details |
| Clipboard links and contact details supporting text | Показывать ссылки, адреса электронной почты и номера телефонов из скопированного текста. | Show links, email addresses and phone numbers from copied text. |
| `quick_replies_note` | Сохраните частые фразы и выберите их для кнопки с действием "Быстрые ответы". | Save frequently used phrases and choose them for a button with the "Quick replies" action. |
| `custom_buttons_note` | Перетащите кнопки, чтобы изменить порядок. На панели над клавишами видны те, что помещаются. Подсказки слов могут занять их место. В полноэкранном режиме кнопки находятся над текстом. В полях паролей кнопки скрыты. | Drag buttons to reorder them. The suggestion strip shows as many as fit. Word suggestions can take their place. In full screen, buttons appear above the text. Buttons are hidden in password fields. |
| `custom_button_visibility_always` | Даже в пустом поле | Even in empty fields |
| `custom_button_visibility_always_summary` | Подсказки слов могут занять место кнопки. В полях паролей кнопка скрыта. | Word suggestions can take the button's place. The button is hidden in password fields. |
| `unison_summary` | Отправляет скопированное на другие устройства и показывает полученное на панели над клавишами | Sends copied items to your other devices and shows incoming clips on the suggestion strip |

#### Diagnostics, updates, and backups

| Setting or resource | Russian | English |
| --- | --- | --- |
| `settings_send_errors` | Отправлять отчёты об ошибках | Send error reports |
| `settings_send_errors_summary` | Разработчик получает тип ошибки, место сбоя в коде, версию приложения и модель телефона. Из отчётов исключаются набранный текст, аудио, содержимое буфера, адреса и ключи. По умолчанию выключено. | The developer receives the error type, where it occurred in the code, the app version and the phone model. Reports exclude typed text, audio, clipboard contents, addresses and keys. Off by default. |
| `app_log_local_note` | Журнал хранится на телефоне до 7 дней. Вы можете вручную сохранить или отправить его. | The log stays on your phone for up to 7 days. You can save or share it manually. |
| `swipe_log_title` | Журнал жестов | Swipe log |
| `swipe_log_privacy` | Хранит на телефоне до 500 жестов, предложенные слова с оценками, слово перед жестом и итоговое слово, в том числе если вы перенабрали его. Поля паролей и приватные поля исключены. Журнал можно выгрузить вручную. В отчёты об ошибках он не включается. | Stores up to 500 gestures on your phone, along with scored suggestions, the preceding word and the final word, including when you retype it. Password and private fields are excluded. You can export the log manually. It's excluded from error reports. |
| `updates_auto_summary` | Проверяет обновления в фоне. Новая версия появится вверху настроек без уведомления. | Checks for updates in the background. New versions appear at the top of Settings without a notification. |
| `backup_export_keys_warning` | Если включить API-ключи, они сохранятся в файле без шифрования. Любой, у кого есть файл, сможет делать запросы за ваш счёт. | If you include API keys, they'll be saved in the file without encryption. Anyone with the file can make requests at your expense. |

## Risks / Trade-offs

- Shorter disclosures can obscure privacy details. Check the approved copy against server recognition requests, error sanitization, and the swipe log fields. Keep the existing HTTP warnings, clipboard history limits, and Unison exclusions.
- Text that fits in one locale can wrap differently in the other. Use the existing settings screen render tests and inspect the revised rows in both locales, including the longer disclosure text and the pause slider.
- The word-pause slider is supplied by `add-word-deletion-pause`. Apply that copy row once the corresponding screen and resources are present in the implementation base.

## Migration Plan

Ship the updated settings resources and their text bindings in the same Android build. A rollback reverts those resources and bindings. This change requires no data migration.
