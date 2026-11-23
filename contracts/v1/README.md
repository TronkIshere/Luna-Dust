# Client and rules wire contract v1

Status: frozen for Phase 3 on 2026-11-24. The [packaged endpoint and client validation](../../docs/planning/phases/evidence/P2_IP1_VALIDATION.md) passed and met the [owner's conditional approval for both roles](https://github.com/TronkIshere/Luna-Dust/issues/54#issuecomment-7113038037). [#54](https://github.com/TronkIshere/Luna-Dust/issues/54) records the freeze.

This change note applies to both consuming roles. The v1 version tag identifies the new schema. Exploration and combat views now require a public integer `light` from 0 to 100. Java projects the current value and Godot displays it. The pinned modifier, future light, hidden rules inputs and random stream stay with Java. The command, query and event vocabulary otherwise carries over from [v0](../v0/README.md), which stays frozen.

Both sides validate the [schema](schema.json). A client using v0 rejects a v1 result and a server using v1 rejects a v0 request. An old view that merely changes its version tag still fails without `light`. The local adapter reports `invalid_contract_request` before transport and `incompatible_contract_response` for a response that violates its schema. Error envelopes carry the shared error shape.

Run `python scripts/ci/validate_local.py` to check the fixtures in both Java and Godot. The packaged IP-1 flow verifies the actual producers and consumers.
