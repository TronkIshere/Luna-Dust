# Load test

Simulated players against the packaged service, for [#521](https://github.com/TronkIshere/Luna-Dust/issues/521). It measures the service and the network path. It does not replace a playtest with people.

```sh
(cd server && ./mvnw -q clean package -DskipTests)
python tools/load/run.py try --seconds 40 --levels 0,150 --quick 0.2   # checks the tool, about 90 seconds
python tools/load/run.py pairs                                         # 50 parties of two, 60 minutes
python tools/load/run.py mixed                                         # 30 parties of two, 20 solo, 20 in the Sanctuary, 60 minutes
python tools/load/run.py raid --seconds 600                            # parties of seven and eight, both boss fronts
python tools/load/run.py drill --seconds 270 --levels 0 --quick 0.3    # switches the Ossuary Well's events off mid-run
```

Needs Docker. Run one at a time and leave the machine alone: a build beside it changes the numbers. Everything lives in containers and networks named `luna-load-*`, which are removed at the end. The summary goes to `build/load/<scenario>.json`.

- **Players** (`players.mjs`): each one is an independent client with the web client's polling rates, timeouts, resends and token refresh. They walk by the chart, fight, mine, vote on loot, extract, and every 5–10 minutes lose the connection for 3–10 seconds and sign in again. They pick legal attacks at random, so their win rate says nothing about balance.
- **Network** (`run.py`): `netem` on both ends of the players' network. A level of 150 ms means 75 ms each way, plus 2% packet loss each way. The database link is not touched.
- **World:** every 20 seconds the next region breaks out, with run effects on, so runs change rules in the middle of a turn.
- **Checks at the end:** ledger, settlements, gold, open expeditions and event logs in the database, then a service restart after which every open co-op run must look the same.
