# Luna Dust — Game Vision

> Labels: see [/README.md](../README.md). This document says *why* and *what*. The rest of the docs say *how*.

## 1. Pitch

**Lead a doomed company of adventurers into the ruins left by a broken moon. Every descent gambles with their bodies, their minds, and what they carry, and nothing you lose comes back.**

## 2. Identity

| Aspect | Direction | Status |
|--------|-----------|--------|
| Genre | Turn-based tactical RPG + roguelite expeditions + roster management | CONFIRMED |
| Tone | Dark fantasy, psychological dread, grief, rare hope | CONFIRMED (dark fantasy) / tone details: the team's call |
| Presentation | Top-down pixel art | CONFIRMED |
| Engine | Godot | CONFIRMED |
| Online | A dedicated backend. Single-player-first, on a shared live world. | CONFIRMED (backend) / PROPOSED (model) |
| Release model | Episodic **Cantos**. Canto I targets approximately 90 minutes for a normal human first playthrough (C-10). [Owner decision](https://github.com/TronkIshere/Luna-Dust/issues/116#issuecomment-7233653777). | CONFIRMED |
| Live world | A **World Director** steers events between and within Cantos | CONFIRMED (direction) |
| Economy | Luna Dust as the primary currency. A player-driven economy. Item burning. | CONFIRMED (direction) |
| Blockchain | A planned direction, added only when justified (Solana preferred) | CONFIRMED (direction) / PROPOSED (timing) |
| Platforms | PC first | PROPOSED |

**Creative references:** the oppressive atmosphere of *Fear & Hunger*, and the expedition, stress, and roster structure of *Darkest Dungeon*. We take lessons, not names, assets, UI layouts, or systems wholesale.

## 3. Pillars

Every feature must serve at least one pillar.

| Pillar | Statement | Test |
|--------|-----------|------|
| **P1 Risk and consequence** | Decisions are irreversible. Greed is punished. Caution costs something. | Is there a real decision with a real downside? |
| **P2 Psychological tension** | The mind is as fragile as the body, and it shapes behaviour and perception | Does the *player* feel pressure, not just track a number? |
| **P3 Permanent loss, fair death** | Death is final, never arbitrary | After a death, can the player see why and what they could have done? |
| **P4 Emergent legend** | Systems create stories, and the game remembers them | Is it worth retelling, and is it recorded? |
| **P5 A world worth uncovering** | Mystery revealed through place and object, Canto by Canto | Is the player discovering, or being told? |
| **P6 An economy that grows out of play** | Value comes from risk, discovery, and history | Would it still be fun if Luna Dust had zero market value? |

## 4. Player fantasy

> *"I am the Captain. I send people I've come to care about into the dark. Some return rich, some return wrong, some don't return, and I remember them."*

The player commands. They are not the adventurer. Attachment comes from a character's history, not from playing them as an avatar.

## 5. Experience of one expedition

Hope (preparing) → curiosity (first rooms) → tension (light fading, stress rising) → **greed vs. fear (extract or push on?)** → relief, catastrophe, or triumph → reflection and grief back at the Sanctuary.

## 6. The live, episodic world

- **Cantos** deliver the authored story in chapters. Each one adds places, threats, and answers, and opens new questions.
- **The World Director** keeps the world moving between Cantos: eclipses, incursions, faction operations, community efforts. It works within the canon the team controls.
- Players' actions leave marks at three scales: their own company, the shared world's temporary state, and (rarely, and by team decision) canon.

## 7. Standing principles (PROPOSED)

| We will not | Why |
|-------------|-----|
| Offer paid combat upgrades, revival, or "death insurance" | Breaks P1 and P3, and the permadeath direction. Any future player-traded expedition gear follows the same eligibility and balance rules as earned gear under [OQ-21](OPEN_QUESTIONS_AND_DECISIONS.md#oq-21-business-model-decision). |
| Sell paid random loot packs | Gambling risk |
| Promise or imply token value or returns | Ethics and legal risk |
| Pay players for logging in | Claim-and-sell loops and bots |
| Punish breaks or create fear of missing out | Live events never lock away *power*. Returning is always welcome. |
| Require NFTs or purchased currency for any content | The game must be complete without crypto |
| Put a store or market offer near a death screen | Respect |

**Fair-death contract:** visible enemy intents (unreliability is always signalled). Last Breath before death. A retreat is always available outside sealed rooms. Server-side deterministic outcomes with no rerolls. Nothing advances while you're offline.

## 8. Audience

- **Primary:** players of tactical and roguelite RPGs (Darkest Dungeon, Fear & Hunger, XCOM, Battle Brothers).
- **Secondary:** dark-fantasy and lore seekers, who follow the Cantos.
- **Tertiary:** collectors and traders, once a market exists.
- **Not targeted:** yield farmers.

If the primary audience doesn't love the prototype, nothing else matters (Roadmap G1).

## 9. Success signals

- Players tell stories about specific characters by name.
- Players start another expedition after losing a favourite.
- Players hesitate at the extract-or-continue decision.
- Canto I players come back for Canto II and for live events.
- Non-traders enjoy the game as much as traders.
