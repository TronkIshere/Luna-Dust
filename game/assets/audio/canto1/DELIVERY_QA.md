# Canto I audio delivery · Technical evidence

Checked the source audio tree at `eabe2a1c5175bcecf0eed88bfc5a315074e1227b` with no rendering, resampling or changes to an audio file. The [inventory and cut disposition](../../../../docs/AUDIO_LIST.md#delivery-disposition-for-p6) describe the review scope.

| #301 criterion | Technical evidence |
|---|---|
| AC1 · producer, license and status | Checked 114 unique inventory IDs. Each has a producer, license and delivery or cut status. All 34 library files have author/source links, accepted CC0 or CC BY terms and a matching SHA-256 in [the credit record](library/ATTRIBUTION.md). |
| AC2 · distinct cues | Checked three public categories against the published [v2 contract](../../../../contracts/wire/schema.json) and all nine authored intent types against the inventory. Their 11 cue WAVs have unique PCM and SHA-256. The three public cues also have different pitch contours or spacing, shown below. |
| AC3 · delivery or recorded cut | 111 inventory rows have assigned source assets. The acoustic cuts for N04, S05 and S20 preserve the existing rules action and EN/VI narrative references. The remaining dedicated arrangement cuts and their existing assets are recorded for [#116](https://github.com/TronkIshere/Luna-Dust/issues/116). |

Rescanned all 249 tracked audio files. All 215 procedural WAVs are mono PCM16 at 24 kHz. Their SHA-256, sample counts, nonzero peaks, silent endpoints and distinct PCM passed. The 64 WAVs from `b26281a167586fc2210eec980c2cf3f8246751ab` match byte for byte. All 151 new WAVs match the [remaining SFX manifest](remaining-sfx-qa.json). All 34 library hashes match the credit record. All declared reuse paths exist. No file transfer or release approval is inferred.

FFmpeg 9.1 decoded all 34 library files in full on 2026-11-27 with `-v error -xerror -map 0:a:0 -f null` and reported zero errors. The linked WAVs below are the source captures for this delivery check. The [intent](intent-qa.json), [UI](ui-qa.json) and [combat](combat-qa.json) manifests identify each original capture by its hash and duration.

## Public intent fingerprints

Pitch below is a mean from interpolated positive zero crossings in the named time windows. It checks that the cues differ in a way beyond the file name or hash. Listening and recognition in the final mix are part of the integrated self-review in [#108](https://github.com/TronkIshere/Luna-Dust/issues/108) and creative review at [#116](https://github.com/TronkIshere/Luna-Dust/issues/116).

| Public key | Evidence by cue |
|---|---|
| attack | [attack.wav](intent/attack.wav), 180 ms. Falls from 301 Hz at 25–51 ms to 201 Hz at 90–115 ms. |
| debuff | [debuff.wav](intent/debuff.wav), 380 ms. First pulse rises 260→294 Hz. Second falls 292→248 Hz. Samples at 124–156 ms are zero. |
| other | [other.wav](intent/other.wav), 250 ms. Holds 365 / 365 Hz at 30–66 ms and 130–166 ms. |

The additional authored variations are `melee`, `heavy`, `ranged`, `debuff`, `stress`, `heal_buff`, `displacement`, `guard_taunt` and `summon`. All are in [intent-qa.json](intent-qa.json). Use the observed `intent_type` first. A skill-specific replacement is available when the associated `skill_id` is visible. The technical evidence records asset readiness. It records no human listening or creative sign-off.
