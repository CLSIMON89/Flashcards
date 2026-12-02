# Project Flashcard

Android flashcard app built as a capstone project for my associate's degree in Programming at Vol State to specifications as set by the course.
Build decks of two-sided flash cards on the phone or written in any text editor to be imported as .txt file.
Decks are stored on the device.

<p>
  <img src="screenshots/01-first-launch.png" width="180" alt="Deck list on first launch">
  <img src="screenshots/02-picker.png" width="180" alt="Choosing a .txt file to import">
  <img src="screenshots/03-imported.png" width="180" alt="Imported deck added to the list">
  <img src="screenshots/04-play-question.png" width="180" alt="Playing a deck, question side">
  <img src="screenshots/05-play-answer.png" width="180" alt="Card flipped to the answer">
</p>

## Features

- **Build Deck** — create a deck and add cards one at a time
- **Import Deck** — turn a plain-text file into a deck (format below)
- **Play** — press ▶ to autoplay: each card flips, then slides left to the next. Tap a card to flip it,
  swipe left/right to move between cards
- Edit or delete decks from the deck list
- Two starter joke decks on first install

## Importing a deck

Write one card per block: the front on one line, the back on the next, and a blank line between cards.

```
What is TCP?
A connection-oriented transport protocol

What is UDP?
A connectionless transport protocol
```

- Save it as a `.txt` file (UTF-8). The file name becomes the deck title, so `Networking.txt` → "Networking".
- Copy it to the phone (Downloads, Google Drive, etc.), tap **Import Deck**, and pick the file.
- If anything is off, nothing is imported and the app lists each problem with its card and line number.
- Limit: 256 KB per file (about 3,000 cards).

A sample deck is in [`app/src/test/resources/lorem_deck_a.txt`](app/src/test/resources/lorem_deck_a.txt).

## Building

Requires the Android SDK and JDK 17. Runs on Android 7.1 (API 25) and up.

```
JAVA_HOME=$(/usr/libexec/java_home -v 17) ./gradlew installDebug
```

(`/usr/libexec/java_home` is macOS; on other systems point `JAVA_HOME` at a JDK 17 install.)

Run the unit tests with:

```
JAVA_HOME=$(/usr/libexec/java_home -v 17) ./gradlew :app:testDebugUnitTest
```
