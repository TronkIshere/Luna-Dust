# Phase 3 recruit effectiveness

[Issue #57](https://github.com/TronkIshere/Luna-Dust/issues/57) requires the strongest and weakest generated recruits within each class to differ by at most 1.25×. The [owner approved simulation by role](https://github.com/TronkIshere/Luna-Dust/issues/57#issuecomment-7123243983) with the same equipment and encounter conditions within each class.

## Method

- Generate 25,000 level-one recruits per class using distinct recruit seeds 1–100,000. Each recruit uses the starter gear and equipped skills of its class. The test checks that every individual attribute offset stays within −2 to +2 and that the total stays within −3 to +5.
- Run the actual Java ranked combat authority with fixed encounter seeds 1–256, 75 lantern light and identical opponents and targets for a given role. Recruits with identical stats relevant to the scenario reuse the measured score. The benchmark executes 208,384 authority scenarios across those distinct stat combinations.
- Knight uses Interpose against one scripted enemy attack with 85 base accuracy and a 9–12 weapon roll. The test verifies the ward-targeted attack can be redirected and sums remaining HP of the Knight and a fixed ward that starts with 10 HP. Rogue sums damage from Backstab against a marked target. Barber-Surgeon sums effective HP restored by Field Surgery to an ally starting at Last Breath. Dustreader sums health damage from Pale Bolt. The score for a recruit is the sum over the 256 scenarios.
- Compare maxima and minima within each class. The test requires a positive minimum and checks the 1.25× limit with integer arithmetic before formatting the ratio.

## Result

| Class | Recruits | Distinct stat combinations | Authority scenarios | Lowest score (recruit seed) | Highest score (recruit seed) | Highest / lowest |
| --- | ---: | ---: | ---: | --- | --- | ---: |
| Knight | 25,000 | 30 | 7,680 | 10,067 (150) | 11,235 (41) | 1.116023 |
| Rogue | 25,000 | 125 | 32,000 | 2,443 (25052) | 2,762 (25010) | 1.130577 |
| Barber-Surgeon | 25,000 | 50 | 12,800 | 4,119 (50004) | 4,792 (50041) | 1.163389 |
| Dustreader | 25,000 | 609 | 155,904 | 1,900 (75996) | 2,367 (77802) | 1.245789 |

The initial Dustreader run at 90 Pale Bolt accuracy measured 1.272079 with the fixed benchmark. Prototype values 91 and 92 were still above the limit. Accuracy 93 brought the ratio to 1.245789. The final run kept the same seeds, equipment, policies and threshold.

Run `python scripts/ci/validate_local.py --java-only` to reproduce the table. It also runs `CharacterRulesTest`, which exercises all 25 prototype skills and checks gear-derived stats, hidden trait visibility, progression, and Chronicle entries. The live combat client hookup is tracked in [#59](https://github.com/TronkIshere/Luna-Dust/issues/59).
