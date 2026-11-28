# IP-4b Canto I pack integration

Date: 2026-11-28 ICT. Reproduce from the repository root with `python scripts/ci/validate_canto_pack_integration.py <Windows export> --output <new build directory>` after building the service image. The runner starts an isolated PostgreSQL staging stack with the production Canto I content and the existing v2 command and co-op contracts.

| Criterion | Evidence |
|---|---|
| Matching pack activation | Before activation, the installed Canto pack is off. Activating real Canto I v1 rejects a Canto embark without the declaration or with an outdated Canto version. After activating the staging v2 manifest, v1 returns HTTP 426 with `required.canto1=2`. Two matching v2 Windows clients successfully embark from the existing roster UI. |
| Real save compatibility | Two accounts create a V4 Canto I run under v1 and advance in it. The service restarts on the same PostgreSQL database with the staging v2 manifest. Both authoritative projections match their pre-restart values, and the same run can move and persist both settlement effects. The pre-bump expedition still spends four light per move. |
| World Director preview | An audited admin action activates `canto_ruins_ip4b` with light decay 5 in the Canto I Ruins. Both exported clients display the changed risk line. The new Canto V4 expedition pins light decay 5, then both clients reach the objective and fully extract. The client executable and PCK are unchanged during this activation. |
| End-to-end integration | Real staging HTTP requests, a cold service restart, persisted PostgreSQL saves, two exported clients, visible UI assertions and matched settlement receipts are exercised in one run. |
| Contracts | The Godot client declares the installed manifests in the existing `X-Content-Packs` header. Canto co-op Embark reuses the pack compatibility check. V2 commands, co-op request bodies, the modifier schema and persisted settlement formats stay unchanged. |

The content version bump is isolated to staging. It uses existing production IDs and compatible content. A future revision that changes rules or removes an ID still needs the project's version archive and migration procedure.

[Integrated Canto I baseline](P6_INT01_INTEGRATION.md) · [World Director handoff](../../issue-context/ISSUE-0111.md#m-execution-and-handoff-state) · [Canto I pack conventions](../../../../content/cantos/canto_01/README.md).
