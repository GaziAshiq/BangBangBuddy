# Helping with BangBangBuddy

You can write in English or Bangla.

## Tell us something

In the app, open **Learn**, scroll to the bottom and tap **Write feedback**. Hero, item and story pages also have a **Something wrong? Tell us** link that fills in where you were. Or [open an issue](https://github.com/GaziAshiq/BangBangBuddy/issues/new/choose) here.

## Change something yourself

1. For anything larger than a small fix, open an issue first so we can agree on it before you spend time.
2. Fork the repository and make a branch. The [README](README.md#build-and-test) explains how to build and test, and where things are.
3. Run the tests: `./gradlew :app:testDebugUnitTest`
4. Open a pull request that says what changed and why. Add a screenshot if a screen looks different.

Please keep to these:

- **Both languages.** Every text on screen goes through `tr("English", "Bangla")`. The Bangla is friendly and spoken, with the game's own words in English.
- **Text files.** After editing `assets/text`, write the index again as [the README describes](README.md#after-a-game-patch).
- **Nothing of Moonton's in the repository.** No official data, text or pictures; only addresses. Write tips and stories in your own words.
- **No tracking, ads or accounts.**
