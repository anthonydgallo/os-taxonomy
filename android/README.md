# Skill Atlas

1. Open **Explore** to search the offline curriculum by topic or standard code. Choose a subject or age to narrow results. Tap the heart to save a topic.
2. Open a topic and select **Skill trail** for prerequisites and next steps. Unfold to keep the trail beside the topic. The available width, hinge, and font size determine whether both panes fit.
3. Open **Activities** to play one of five bundled examples. A checkpoint resumes a teaching step. Transient animations and some partially answered challenges restart at the beginning of that step. On supported tabletop devices the lower pane offers lesson buttons alongside the guide.

## Build a debug APK

Use Android SDK 35 with build tools 35, JDK 17 or 21, Python 3.9+, Node 22 and npm. Run from the repository root. Initial dependency downloads require internet access.

```sh
npm run validate
npm test
cd android
./gradlew assembleDebug lintDebug
```

Gradle runs the catalogue and activity builders automatically. To rebuild just the offline assets from the android directory, run the following command.

```sh
python3 catalogue.py
```

Install on a connected Android 8 or newer device with USB debugging enabled.

```sh
adb install -r build/outputs/apk/debug/SkillAtlas-debug.apk
```

## Data and examples

Marble Skill Taxonomy (v1) · © Generative Spark, Inc. (Marble) · https://withmarble.com · licensed under ODbL 1.0 (database) and CC BY-SA 4.0 (content).

The build projects the [reviewed snapshot](https://github.com/withmarbleapp/os-taxonomy/tree/d0e6832) into SQLite, replaces three storage paths with public curriculum links, and adds mobile layout and checkpoint handling to the five Marble examples. These adaptations retain the respective database and content licenses. See [provenance](../PROVENANCE.md), [database license](../LICENSE), [content license](../LICENSE-CONTENT) and the individual example notices under [examples](../.agents/skills/marble-builder/examples). The information button in Explore opens the bundled notices. Opening a standard launches the device browser.
