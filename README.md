# BangBangBuddy

A free Android app that helps you choose, build and learn heroes in Mobile Legends: Bang Bang, in English or in Bangla mixed with the game's own English words. It also tells the heroes' stories.

[![Downloads](https://img.shields.io/github/downloads/GaziAshiq/BangBangBuddy/total?label=Downloads&color=2ea44f)](https://github.com/GaziAshiq/BangBangBuddy/releases)

**[Download the latest version](https://github.com/GaziAshiq/BangBangBuddy/releases/latest)** · [How to install](#install) · [বাংলায় পড়ো](#বাংলায়)

> **Unofficial fan project.** BangBangBuddy is not made, endorsed or supported by Moonton. Mobile Legends: Bang Bang and its heroes, items, names, text and pictures belong to Moonton. The app is free, has no ads and earns no money.

| My heroes | Build | Counter items | Learn, in Bangla |
|---|---|---|---|
| ![My heroes with the best bans](docs/my-heroes.png) | ![Floryn's most used items](docs/build.png) | ![Items against five enemies](docs/counter.png) | ![Lessons in Bangla](docs/learn.png) |

| The Land of Dawn | A hero's story |
|---|---|
| ![Map of the ten lands](docs/map.png) | ![First page of Tigreal's story](docs/story.png) |

## Install

You need Android 8 or newer. There is no iPhone version.

1. On your phone, open the [latest version](https://github.com/GaziAshiq/BangBangBuddy/releases/latest) and download the `.apk` file under **Assets**.
2. Open the file. If Android asks, allow installs from your browser or file app.
3. Tap **Install**. Play Protect may warn you because the app is not from the Play Store.
4. Open the app **with the internet on**. The first start downloads the hero data. After that, everything you have opened before also works offline.

The app checks this page once a day and shows a notice when a new version is out. To update, install the newer APK over the old one. Your stars stay.

To pass the app to someone nearby, open **Learn**, tap the share button and choose Quick Share.

## বাংলায়

BangBangBuddy একটা free Android app। Mobile Legends-এ কোন hero এখন strong, কাকে ban করবে, কোন item কিনবে, আর কীভাবে আরও ভালো খেলবে, সব এক জায়গায়। সাথে আছে ১৩৪ জন hero-র গল্প। পুরো app বাংলায় চলে, শুধু game-এর শব্দগুলো English-এ।

1. Phone থেকে [নতুন version-এর page](https://github.com/GaziAshiq/BangBangBuddy/releases/latest) খোলো। **Assets**-এর নিচের `.apk` file-টা download করো। Android 8 বা তার পরের phone লাগবে।
2. File-টা খুলে **Install** চাপো। Android জিজ্ঞেস করলে browser-কে install করার অনুমতি দাও। Play Store-এর app না বলে Play Protect একটা warning দেখাতে পারে।
3. প্রথমবার **internet চালু রেখে** app খোলো। বাংলায় পড়তে উপরের **বাংলা** লেখাটা চাপো।

নতুন version এলে app নিজেই জানাবে। আগেরটার উপরেই install করো, তোমার star-গুলো থেকে যাবে। কোনো ভুল পেলে বা আইডিয়া থাকলে **Learn**-এর একদম নিচে **মতামত লেখো** চাপো।

এটা fan-দের বানানো app। Moonton এটা বানায়নি, approve-ও করেনি।

## What it does

- **Heroes:** the best pick for your rank and lane, then every hero from S to D tier. Sort by win, pick or ban rate, or by who is rising. Search by name.
- **Best lanes now:** the five lanes, ordered by how well their best heroes are winning at your rank. An arrow shows whether each lane is rising or falling this week. My heroes shows the same for the heroes you starred.
- **My heroes:** star heroes on their page to see your best bans for the lane you are playing, then each hero's trend, threats and which of your other heroes to pick instead. A swap is only shown when it clearly helps. Lanes you have not covered get a suggestion.
- **What changed:** a short summary of the recent game patches, your starred heroes first, with how each hero's win rate has moved.
- **Hero page:** win rate over the last month and by rank, who to ban, who to avoid, who to pick instead, who to pick into, who to play with, the most used builds by lane, skills and combos.
- **Counter:** choose the enemy heroes and your role to see which items answer them, and why. This is the app's own advice.
- **Items:** what every item does, when to buy it, and what it is made from.
- **Learn:** twelve short lessons on gold, the map, all five lanes, Turtle and Lord, team fights and drafting. Each ends with one thing to practise. These are the app's own advice.
- **Stories:** the story of every hero in short picture pages, a map of the ten lands, nine great tales that join the heroes together, and a web of who is family, friend or enemy. Told again in this app's own words; the stories and pictures are Moonton's, and the pictures and voices load from Moonton's servers and the [MLBB fan wiki](https://mobile-legends.fandom.com), so they need internet.
- **Feedback:** write to the developer from the Learn tab, or from the hero, item or story page that has a mistake. The text goes through your own email app or GitHub; the app does not send it by itself.
- **Language:** English, or Bangla with the game's own words kept in English. That covers skills, combos, matchup tips, items and spells.

All hero data comes from the service behind the official [hero rankings](https://www.mobilelegends.com/rank), and items and builds from its Academy. The "when to buy" tips are the app's own. The tiers are the app's own rating, calculated from the official rates.

## Build and test

Needs JDK 17 or newer and Android SDK 36.

```
./gradlew :app:testDebugUnitTest
./gradlew :app:installRelease
```

Judge speed on the release build; debug builds of Compose apps are much slower. Release builds use your debug key unless `keystore.properties` exists, so an APK you build cannot update one from Releases.

Many tests check this project's text and rules against the official data, which is not in this repository. They are skipped until you download it once into `official-data`, which git ignores:

```
UPDATE_SEED=all ./gradlew :app:testDebugUnitTest --tests '*SeedUpdate*' --rerun
```

## Where things are

| Path in `app/src/main/java/io/github/gaziashiq/buddy` | What it does |
|---|---|
| `data/Dataset.kt` | The official requests |
| `data/OfficialParser.kt` | Reads replies and rejects incomplete ones |
| `data/HeroRepository.kt` | Loads saved data, refreshes it |
| `data/MetaScore.kt` | The tier rating. Change the numbers here to change what counts as strong |
| `data/Usage.kt` | The anonymous count, sent only after the player agrees |
| `data/Lanes.kt` | Which lanes have the strongest heroes. A whole lane always wins about half its games, so it is not used |
| `data/MyHeroes.kt` | Bans, threats, backups and suggestions for starred heroes |
| `data/GearParser.kt`, `data/Gear.kt` | Items, spells, talents and builds |
| `ui/SkillText.kt` | How text to read looks: keyword colours, the highlighter stroke and combo steps |
| `data/OwnText.kt` | Downloads newer editions of the files in `assets/text` |
| `data/Patches.kt`, `ui/PatchScreen.kt` | The patch summaries |
| `ui/home`, `ui/counter`, `ui/items`, `ui/learn`, `ui/story`, `ui/detail` | The screens |
| `ui/Say.kt` | `tr("English", "Bangla")` picks the text for the chosen language |
| `assets/text/bangla-items.json` | Bangla for official item, spell and talent text, stored under a hash of the English line (`BanglaText.key`). A line changed by a patch shows in English until it is added here; `GearTest` lists what is missing |
| `assets/text/bangla-heroes.json` | The same for skills, combos, tips and hero introductions |
| `assets/text/counters.json` | Each hero's traits as letters, and which items answer them. `data/Counters.kt` explains the letters. Add new heroes here; `CountersTest` lists what is missing |
| `assets/text/lessons.json` | The lessons in both languages. `**words**` get a highlighter stroke, here and in the other text files. `LessonsTest` checks the Roam and Jungle numbers against the official item text; check the Turtle and Lord times by hand after a big patch |
| `assets/text/patches.json` | What the recent game patches changed, in both languages |
| `assets/text/stories.json` | The stories, lands, tales and ties in both languages, with picture and voice addresses only. `StoriesTest` checks that every hero has a story and a chapter |
| `assets/text/index.json` | Version and SHA-256 of the files above. Written by `TextIndexUpdate`, never by hand |
| `assets/text/item-advice.json` | The app's own item tips in both languages |

## After a game patch

Phones get new lessons, Bangla, tips and patch summaries without a new APK. They ask GitHub for `index.json` on the `main` branch at most once a day, and download only the files that changed.

1. Edit the files in `assets/text`. Put the new patch in `patches.json`, and remove patches from the last season.
2. Write the index: `UPDATE_INDEX=1 ./gradlew :app:testDebugUnitTest --tests '*TextIndexUpdate*' --rerun`
3. Run all the tests, then push to `main`. **Pushing publishes the text to every phone.**

If older apps could not read a changed file, raise `TextIndex.FORMAT` in the same release. Those apps then keep the text they have.

## About the data

- The service is undocumented and has no published reuse licence. It can change or close.
- It blocks busy clients with HTTP 405 for a while. The app sends one request at a time, at most every 12 hours per rank unless you pull to refresh.
- The app ships without official data. It downloads what it needs from the service and keeps it on the phone.
- Builds are three to four core items without boots. The app asks for one hero when their Build tab opens, because the service often fails (HTTP 500) when asked for a whole rank. Mythical Honor and Mythical Glory show the Mythic builds, labelled as such (`Rank.buildRank`).
- Hero data comes only from Moonton. Apart from pictures, the app asks one other place: GitHub, at most once a day for the newest release and once for newer text. It also sends the anonymous count below, if you agreed to it.
- The official skill, item and spell texts can lag behind a patch. In December 2026 the Retribution text still described a bonus the patch had removed.
- Android backs up only the player's own choices, such as stars and practised lessons (`res/xml/backup_rules.xml`).
- Pick rate is a hero's share of all picks, so an average hero has about 0.75%.
- The dated rates are not daily values. Each is the average from that date to the newest day. Single weeks cannot be worked out from them, because the number of games is not given.
- Matchup numbers are the change in the hero's own win rate. The service lists only the five best and five worst.
- Hero and item pictures load from Moonton's servers. Many story pictures load from the MLBB fan wiki's server, and each of those has a Moonton picture to show if it does not load. Pictures are kept on the phone after the first view.

## Privacy

There is no account and there are no ads. The app asks once whether it may count you, and **sends nothing unless you say yes**. You can change your answer at the bottom of the Learn tab.

If you say yes, it sends this to [Aptabase](https://aptabase.com/legal/privacy), a service for anonymous app counts, at most once a day for each page:

- the app's version, your Android version and the language you read the app in
- which pages you opened, such as "Items" or "a hero's page", but not which hero

Aptabase works out your country and region from your internet address, and says it does not store the address. Your name, stars, searches, phone model and any phone ID are never sent. The code is in `data/Usage.kt`, and a build from this source sends nothing, because it has no key.

## Help out

Report a problem, suggest an idea or change the code: see [CONTRIBUTING.md](CONTRIBUTING.md).

## Developer

Developed by Gazi Ashiq.

- Email: [gaziashiq.dev@gmail.com](mailto:gaziashiq.dev@gmail.com)
- GitHub: [GaziAshiq](https://github.com/GaziAshiq)
- Instagram: [gazi__ashiq](https://www.instagram.com/gazi__ashiq/)
- X (Twitter): [gazi__ashiq](https://x.com/gazi__ashiq)

## Licence

The code and the app's own advice are under the [MIT licence](LICENSE). It does not cover anything of Moonton's: the official data and pictures the app downloads, the game's names, the pictures in `docs`, or the official text behind the Bangla translations in `assets/text/bangla-*.json`.

The fonts are Sofia Sans and Sofia Sans Extra Condensed, under the [Open Font License](licenses/SofiaSans-OFL.txt).
