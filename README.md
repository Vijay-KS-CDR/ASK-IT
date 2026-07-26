# Unique UI Message App — Android (Java + Gradle)

A native Android messaging app matching the "Unique UI Message App" Figma design:
dark theme, purple gradient bubbles, translate-in-chat feature with a language
picker, and a message long-press action sheet ("Read aloud" / "Translate").

## Screens implemented
1. **Messages list** — conversation list with avatars, unread badges, search bar.
2. **Chat / conversation** — incoming (dark) and outgoing (purple gradient) bubbles,
   timestamps, message input bar with emoji/attach/mic icons.
3. **Message actions sheet** — long-press any message bubble to open "Read aloud" / "Translate".
4. **Translate language picker** — searchable bottom sheet list of languages; selecting
   one attaches a translated-text card under the message bubble (like the German example
   in the design).

## Requirements
- Android Studio (Hedgehog or newer recommended)
- JDK 17
- Android SDK Platform 34

## How to open & run
1. Unzip the project.
2. Open the folder in Android Studio: **File → Open** → select `UniqueMessageApp`.
3. Let Gradle sync (it will download dependencies from Google/Maven the first time).
4. Run on an emulator or device (min SDK 24 / Android 7.0+).

Or from the command line:
```bash
cd UniqueMessageApp
./gradlew assembleDebug
# APK output: app/build/outputs/apk/debug/app-debug.apk
```

## Project structure
```
app/src/main/java/com/example/uniquemessage/
  MessagesListActivity.java      # Messages list screen
  ChatActivity.java              # Chat screen + send logic
  MessageActionsBottomSheet.java # "Read aloud" / "Translate" sheet
  TranslateLanguageBottomSheet.java # Language picker with search
  ConversationAdapter.java       # RecyclerView adapter for conversation list
  MessageAdapter.java            # RecyclerView adapter for chat bubbles
  LanguageAdapter.java           # RecyclerView adapter for language list
  Conversation.java / Message.java / Language.java  # Models
  DemoData.java                  # Static demo data (matches the design mockups)

app/src/main/res/
  layout/     # All screen & row/item layouts
  drawable/   # Bubble shapes, icons, gradients, badges
  values/     # colors.xml, strings.xml, themes.xml, dimens.xml
```

## Notes / what's mocked
- All data (conversations, messages, languages) is static demo data in `DemoData.java`
  matching the screenshots you shared — there's no backend.
- "Translate" selection appends a translated-text card to the message (mirroring the
  German example in the design) rather than calling a real translation API.
- "Read aloud" shows a placeholder toast — wire it up to Android's `TextToSpeech` API
  if you want it functional.
- Sending a message appends it to the current chat's outgoing list live.

## Customizing
- Colors live in `res/values/colors.xml` (`purple_primary`, `bg_root`, bubble colors, etc.)
- Avatar colors per contact are set in `DemoData.conversations()`.
- Swap `DemoData` for real data (API/DB) by keeping the same `Conversation`/`Message` models.
