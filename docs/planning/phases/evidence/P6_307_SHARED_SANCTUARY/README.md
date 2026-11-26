# #307 shared Sanctuary: machine runs

These are machine runs of the exported Windows client against local staging, not human playtests. Recorded on 2026-11-26.

## Two clients see each other move and form a party

The run is `python scripts/ci/validate_shared_sanctuary.py build/godot/windows --output build/shared-sanctuary --render --port 18307`.
Two packaged clients signed in as two accounts. Each one entered the Town tab and saw the other's avatar. Each walked for 1.5 s and saw the other's position change. The host invited the guest and the guest accepted, which formed a party of two. The host pressed Embark together, and both clients started their campaign expedition.

- [trace.jsonl](trace.jsonl): the ordered trace of both clients (`entered`, `sees_partner`, `walked`, `saw_partner_move`, `invited`/`accepted`, `party_formed`, `expedition_started`), with positions, partner positions and the party.
- [summary.json](summary.json): the database checks. The party is `embarked` with the host as leader and both members. One invitation is accepted. There is one presence row per account. Both accounts started an expedition.
- Captures per client: `host-1-sees-partner.png`, `host-2-saw-partner-move.png`, `host-3-party.png`, `host-4-expedition.png`, and the same four for the guest.

## Solo path: Sanctuary, expedition, settlement with no partner

The run is `LUNA_STAGING_PORT=18308 python scripts/ci/validate_online_loop.py build/godot/windows --output build/online-loop`.
One client entered the shared Sanctuary alone. It played three expeditions online and settled each one. The database matches the client. There is one presence row and no party membership. Result: [solo_online_loop.json](solo_online_loop.json).
