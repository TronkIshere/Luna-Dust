"""Generates shared/vectors.json (N seeded random combats, inputs only) and shared/golden.json.
Outputs are NOT stored: each implementation computes events + hash and the driver compares them."""
import json, random, sys, pathlib
H = pathlib.Path(__file__).resolve().parent
N = int(sys.argv[1]) if len(sys.argv) > 1 and sys.argv[1].isdigit() else 500
WEAKEN = "--weaken" in sys.argv  # change-effort run: adds hex/weaken, writes vectors_weaken.json only
SKILLS = ["strike", "rend", "bash", "precise"] + (["hex"] if WEAKEN else [])
def combat(rng, n_side, n_cmds):
    units = []
    for side in (0, 1):
        for k in range(n_side):
            u = {"id": f"{'pe'[side]}{k+1}", "side": side, "hp": rng.randint(8, 30)}
            for st in ("str", "dex", "lck", "vit"): u[st] = rng.randint(3, 18)
            u.update(prot=rng.randint(0, 70), dodge=rng.randint(0, 25), resist=rng.randint(0, 40),
                     weapon=rng.choice(["sword", "dagger", "maul"]))
            if rng.random() < 0.3: u["cur_hp"] = rng.randint(0, u["hp"])
            sts = []
            if rng.random() < 0.25: sts.append({"id": "bleed", "stacks": rng.randint(1, 3), "turns": rng.randint(1, 3)})
            if rng.random() < 0.15: sts.append({"id": "stun", "stacks": 1, "turns": 1})
            if WEAKEN and rng.random() < 0.2: sts.append({"id": "weaken", "stacks": rng.randint(1, 2), "turns": rng.randint(1, 2)})
            if sts: u["statuses"] = sts
            units.append(u)
    cmds = [{"skill": rng.choice(SKILLS) if rng.random() < 0.97 else "nope", "target": rng.randrange(len(units)) if rng.random() < 0.95 else rng.choice([-1, len(units)])} for _ in range(n_cmds)]
    return {"seed": rng.randint(1, 2**31 - 1), "light": rng.randint(-10, 10), "units": units}, cmds
rng = random.Random(20261122)
vecs = []
for i in range(N):
    setup, cmds = combat(rng, rng.randint(1, 3), rng.randint(20, 80))
    vecs.append({"id": f"v{i:04d}", "setup": setup, "commands": cmds})
if WEAKEN:
    json.dump({"generator_seed": 20261122, "vectors": vecs}, open(H.parent / "build" / "e07_vectors_weaken.json", "w"))
    sys.exit(print(len(vecs), "weaken vectors"))
json.dump({"generator_seed": 20261122, "vectors": vecs}, open(H / "vectors.json", "w"))
g_setup, g_cmds = combat(random.Random(7), 2, 60)
json.dump({"id": "golden", "setup": g_setup, "commands": g_cmds}, open(H / "golden.json", "w"), indent=1)
print(len(vecs), "vectors;", sum(len(v["commands"]) for v in vecs), "commands")
