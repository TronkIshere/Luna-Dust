# P15 #449: online Sanctuary and co-op (PR 1)

## Scope of this PR
- **Route `sanctuary`** (`src/features/online/sanctuary-screen.ts`), a port of `shared_sanctuary.gd` and the co-op half of `ranked_combat.gd`. The guild screen gains "Enter the Sanctuary", and sign-in returns there.
- **Street.** Enter and leave. The player walks with arrows or WASD (Shift to run) at the Godot walk and run speeds. The position is sent every 200 ms (`/sanctuary/moves` with a rising seq), and only the refused part is reconciled. Other players are shown at their latest seq.
  - shortcut: the street is a plain plane with markers, not the `sanctuary.tscn` art.
- **Social panel.** Players present, Invite, the invitation rows (Accept, Decline, Cancel), the party, and Leave party.
- **Co-op setup.** "Choose two Wayfarers" draws from the online company (hub `get_sanctuary`), then `/coop/v1/parties/{id}/ready`. The leader picks a co-op route and embarks.
- **Co-op run.**
  - `playExpedition` runs with a co-op host:
    - commands go to `/explore`, or to `/decide` while a fight window is open;
    - the run is polled every 600 ms;
    - a newer revision is shown through the new `ExpeditionPlay.offer`.
  - The turn owner and timer are shown in `#coop-turn`.
  - A lost reply is never resent. The page reads the run again: a newer revision is shown as the answer, and otherwise the refusal is shown over the fresh view.
- **Rejoin.** On entering, `/coop/v1/current` resumes a run in progress. An embarked party seen on entry is the one coming back, so it is left, as `open()` does.

## Evidence
`e2e-online.json` comes from `node tools/e2e-online.mjs`: two independent Chrome contexts on the same Java service.
1. Each client signs up and enters, and each sees the other on the street.
2. A invites and B accepts, so both show the party as `forming`.
3. Each readies two Wayfarers, and A embarks `expedition`.
4. Both clients show the run: room-0, revision 0, and the same legal commands.
5. B reloads. Tokens are kept in memory only, so B signs in again and rejoins with exactly the same room, revision and commands.
6. A takes a Desperate Retreat (revision 1). B sees revision 1 through polling, then retreats (revision 2). Each shows its settlement once.
7. Exactly 2 co-op commands were sent, with 2 distinct Idempotency-Keys.
8. Back in the Sanctuary, the party is gone for both. There were no page errors.

`online-A.png` and `online-B.png` are the final screens. `unit-tests.txt` shows 42 tests, including the snapshot parsers.

## PR 2: fights, timeouts, two tabs and lost replies
`e2e-online.json` now holds four scenarios. All of them PASS on the same Java service.
- `coop-rejoin-retreat`: as above.
- `coop-fight-rejoin-timeout`:
  - A explores until a fight opens. B, in another room, has no window.
  - A owns the 30 s window and decides through the combat UI.
  - A reloads mid-fight and rejoins with the same revision and legal actions. Nothing is sent while rejoining.
  - A then leaves a window unanswered. Java resolves it at the deadline (revision 8 → 9) with no command from the page.
  - A fights to the end. The number of `decide` calls equals the number of decisions made, each with its own key.
- `two-tabs-one-account`: A opens a second tab, which signs in again and shows the same run. Both tabs send a move for the same revision at once. Java applies one (revision +1), and both tabs end showing the same state.
- `coop-lost-reply`: the proxy lets Java commit an `explore` and then cuts the reply. The transport resends the same key and bytes, and Java answers from its stored response. The revision moves by one.

The AC4/AC5 rules are in `web-game/CONVENTIONS.md` §5, "Online state: lost replies, concurrent commands and resync": when to keep a key, stale actions, fresh snapshots, what clears at a resync, and which receipt identifies an applied command.
