# Client and rules wire contract v1

Status: candidate for Phase 2 integration. [#52](https://github.com/TronkIshere/Luna-Dust/issues/52) validates the packaged client and rules endpoint. [#54](https://github.com/TronkIshere/Luna-Dust/issues/54) records the freeze for Phase 3.

This change note applies to both consuming roles. The v1 version tag identifies the new schema. Exploration and combat views now require a public integer `light` from 0 to 100. Java projects the current value and Godot displays it. The pinned modifier, future light, hidden rules inputs and random stream stay with Java. The command, query and event vocabulary otherwise carries over from [v0](../v0/README.md), which stays frozen.

Both sides validate the [schema](schema.json). A client using v0 rejects a v1 result and a server using v1 rejects a v0 request. An old view that merely changes its version tag still fails without `light`. The local adapter reports `invalid_contract_request` before transport and `incompatible_contract_response` for a response that violates its schema. Error envelopes carry the shared error shape.

Run `python scripts/ci/validate_local.py` to check the fixtures in both Java and Godot. The packaged IP-1 flow verifies the actual producers and consumers.
