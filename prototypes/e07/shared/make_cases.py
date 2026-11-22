"""Builds shared/cases.json: the named E-07 test cases. Seeds are picked by a search against the
Java rules (first seed whose run contains the wanted event); every expectation is then checked by hand
against SPEC.md (see the 'why' field). Run once; the output file is the frozen shared test set."""
import json, subprocess, sys, copy, pathlib
H = pathlib.Path(__file__).resolve().parent
JAVA = sys.argv[1]
def unit(i, side, **kw):
    u = {"id": i, "side": side, "hp": 20, "str": 10, "dex": 10, "lck": 10, "vit": 10, "prot": 0, "dodge": 0, "resist": 0, "weapon": "test_fixed"}
    u.update(kw); return u
P = lambda **kw: unit("p1", 0, **kw)
E = lambda **kw: unit("e1", 1, prot=20, **kw)
specs = [  # name, units, commands, wanted substring, why
 ("crit", [P(), E()], [("strike", 1)], "hit:p1:e1:12:1", "roll 10*100*100/10000=10, crit 10*3/2=15, PROT 20: (15*80+99)/100=12"),
 ("no_crit", [P(), E()], [("strike", 1)], "hit:p1:e1:8:0", "10, PROT 20: (10*80+99)/100=8"),
 ("bleed_tick", [P(statuses=[{"id": "bleed", "stacks": 2, "turns": 3}]), E()], [("strike", 1)], "tick:p1:2", "2 stacks tick 2 damage at the owner's turn start"),
 ("bleed_expire", [P(statuses=[{"id": "bleed", "stacks": 1, "turns": 1}]), E()], [("strike", 1)], "expire:p1:bleed", "turns 1 -> 0 removes bleed after the tick"),
 ("stun_skip", [P(statuses=[{"id": "stun", "stacks": 1, "turns": 1}]), E()], [("strike", 1)], "skip:p1", "stunned actor skips; no hit/miss event"),
 ("last_breath", [P(), E(hp=5)], [("strike", 1)], "lastbreath:e1", "8 damage on 5 hp -> 0 -> Last Breath, no deathblow on entry"),
 ("death_check_dies", [P(), E(cur_hp=0)], [("strike", 1)], "death:e1", "hit on a Last Breath unit: deathblow resist 30+2*0=30, d100 > 30 dies, side 1 empty -> over:0"),
 ("death_check_survives", [P(), E(cur_hp=0)], [("strike", 1)], "survive:e1", "d100 <= 30 survives at 0 hp"),
 ("bleed_death", [P(cur_hp=0, statuses=[{"id": "bleed", "stacks": 1, "turns": 2}]), E()], [("strike", 1)], "death:p1", "bleed tick on a Last Breath actor triggers the deathblow; actor dies, over:1"),
 ("bleed_apply_cap", [P(), E(statuses=[{"id": "bleed", "stacks": 3, "turns": 1}])], [("rend", 1)], "status:e1:bleed:3", "already 3 stacks: stays 3 (max_stacks), turns reset to 3"),
 ("stun_apply_then_skip", [P(), E()], [("bash", 1), ("strike", 0)], "skip:e1", "bash lands stun (60-0=60%), e1's next command is skipped"),
 ("reject_own_side", [P(), unit("p2", 0), E()], [("strike", 1)], "reject:side", "target on the actor's side is rejected, no seq consumed"),
]
cases, cand = [], []
for name, units, cmds, want, why in specs:
    for seed in range(1, 400):
        cand.append({"id": f"{name}#{seed}", "setup": {"seed": seed, "light": 0, "units": units}, "commands": [{"skill": s, "target": t} for s, t in cmds]})
tmp = H.parent / "build" / "e07_case_search.json"
json.dump({"vectors": cand}, open(tmp, "w"))
out = H.parent / "build" / "e07_case_search.out"
subprocess.run([JAVA, "-cp", str(H.parent / "build" / "shared"), "E07Cli", "vectors", str(H / "content.json"), str(tmp), str(out)], check=True)
res = {l.split("|")[0]: l.split("|")[1] for l in open(out).read().splitlines()}
for name, units, cmds, want, why in specs:
    if want is None: continue
    for seed in range(1, 400):
        ev = res[f"{name}#{seed}"]
        if want in ev.split(";"):
            cases.append({"name": name, "why": why, "setup": {"seed": seed, "light": 0, "units": units},
                          "commands": [{"skill": s, "target": t} for s, t in cmds], "expect_events": ev.split(";")})
            break
    else: sys.exit("no seed for " + name)
json.dump({"cases": cases}, open(H / "cases.json", "w"), indent=1)
for c in cases: print(c["name"], c["setup"]["seed"], c["expect_events"])
