# DraftEye

An Android app for Mobile Legends: Bang Bang that shows which heroes are strong now and helps you learn them.

- **Heroes:** the best pick for your rank and lane, then every hero from S to D tier. Sort by win, pick or ban rate, or by who is rising. Search by name.
- **My heroes:** star heroes on their page to see your best bans for the lane you are playing, then each hero's trend, threats and which of your other heroes to pick instead. A swap is only shown when it clearly helps. Lanes you have not covered get a suggestion.
- **Hero page:** win rate over the last month and by rank, who to ban, who to avoid, who to pick instead, who to pick into, who to play with, skills and combos.

All hero data comes from the service behind the official [hero rankings](https://www.mobilelegends.com/rank). The tiers are the app's own rating, calculated from the official rates.

## Build and test

Needs JDK 17 or newer and Android SDK 36.

```
./gradlew :app:testDebugUnitTest
./gradlew :app:installRelease
```

Judge speed on the release build; debug builds of Compose apps are much slower. Release is signed with the debug key, for personal installs only.

## Where things are

| Path in `app/src/main/java/com/drafteye/mlbb` | What it does |
|---|---|
| `data/Dataset.kt` | The official requests |
| `data/OfficialParser.kt` | Reads replies and rejects incomplete ones |
| `data/HeroRepository.kt` | Loads saved data, refreshes it |
| `data/MetaScore.kt` | The tier rating. Change the numbers here to change what counts as strong |
| `data/MyHeroes.kt` | Bans, threats, backups and suggestions for starred heroes |
| `ui/home`, `ui/detail` | The two screens |

## About the data

- The service is undocumented and has no published reuse licence. It can change or close.
- It blocks busy clients with HTTP 405 for a while. The app sends one request at a time, at most every 12 hours per rank unless you pull to refresh.
- `assets/seed` holds a snapshot, so the app opens with data offline. Update it with
  `UPDATE_SEED=1 ./gradlew :app:testDebugUnitTest --tests '*SeedUpdate*' --rerun`
- Pick rate is a hero's share of all picks, so an average hero has about 0.75%.
- The dated rates are not daily values. Each is the average from that date to the newest day. Single weeks cannot be worked out from them, because the number of games is not given.
- Matchup numbers are the change in the hero's own win rate. The service lists only the five best and five worst.
- Images load from the official site and are kept on the phone after the first view.

The fonts are Sofia Sans and Sofia Sans Extra Condensed, under the [Open Font License](licenses/SofiaSans-OFL.txt).
