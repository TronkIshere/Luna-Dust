#!/usr/bin/env python3
"""Luna Dust issue execution-context tooling.

Commands (run from the repository root; Python 3.10+, standard library + the GitHub CLI `gh` for online use):

  python scripts/planning/issue_context.py generate --all          # create missing context docs from GitHub
  python scripts/planning/issue_context.py generate 145 146        # create docs for new issues
  python scripts/planning/issue_context.py generate 45 --refresh   # regenerate sections A-L, keep §M (handoff state)
  python scripts/planning/issue_context.py index                   # rebuild docs/planning/issue-context/INDEX.md
  python scripts/planning/issue_context.py check                   # full validation against GitHub
  python scripts/planning/issue_context.py check --offline         # file-only validation (CI-safe, no token)
  python scripts/planning/issue_context.py check --issue 45        # limit per-issue checks to one issue

See docs/planning/execution/ISSUE_CONTEXT_WORKFLOW.md. GitHub stays the source of truth for status and dependencies;
context documents hold the technical execution handoff.
"""
import argparse, datetime, json, os, re, subprocess, sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
CTX_DIR = os.path.join(ROOT, 'docs', 'planning', 'issue-context')
CTX_REL = 'docs/planning/issue-context/'
SECTIONS = ['A. Identity', 'B. Purpose and expected outcome', 'C. Minimum project context',
            'D. Prerequisites and upstream context', 'E. Current technical state', 'F. Architecture and contracts',
            'G. Execution instructions', 'H. Files and expected changes', 'I. Acceptance criteria and verification',
            'J. Test and validation strategy', 'K. Dependencies and parallel work', 'L. Definition of Done',
            'M. Execution and handoff state']
STATUSES = ('NOT STARTED', 'IN PROGRESS', 'BLOCKED', 'IN REVIEW', 'DONE')
FINAL_FIELDS = ('PR', 'Merged commit', 'Tests run and results', 'Final interfaces and contracts')
EMPTY = ('—', '-', '', 'TBD')
GENERIC_AC = {'Automated tests for the new behaviour pass in CI (link)',
              'Error cases produce documented errors rather than silent failure (tests list them)',
              'Contract compatibility verified (contract tests green) wherever a shared contract is touched'}

if hasattr(sys.stdout, 'reconfigure'):
    sys.stdout.reconfigure(encoding='utf-8')

# ---------------------------------------------------------------- project knowledge (stable, cited) ----
PHASES = {
    'P0': ('Alignment and Environment', 'P0_ALIGNMENT_AND_ENVIRONMENT.md',
           'Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).'),
    'P1': ('Research and Technical Spikes', 'P1_RESEARCH_AND_TECHNICAL_SPIKES.md',
           'Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.'),
    'P2': ('Core Foundations and First Vertical Slice', 'P2_FOUNDATIONS_AND_VERTICAL_SLICE.md',
           'Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.'),
    'P3': ('Core Gameplay Systems', 'P3_CORE_GAMEPLAY_SYSTEMS.md',
           'Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.'),
    'P4': ('Prototype Integration and Fun Validation', 'P4_PROTOTYPE_VALIDATION.md',
           'Playtest with 30–60 people and decide G1. No new systems and no content production.'),
    'P5': ('Online Backend Foundation', 'P5_ONLINE_BACKEND_FOUNDATION.md',
           'Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.'),
    'P6': ('Canto I Production', 'P6_CANTO_I_PRODUCTION.md',
           'Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.'),
    'P65': ('Refactor Assets', 'P6_5_REFACTOR_ASSETS.md',
            'Replace every Phase 6 placeholder asset (D-50) with Pixel Lab art (MCP) on one art bible v2, material palette and dynamic lighting. Opens after the P6 asset issues close; runs alongside P6; gate #332 before G2.'),
    'P13': ('Solana Ecosystem Expansion', 'P13_SOLANA_ECOSYSTEM_EXPANSION.md',
            'Devnet only. Portable ownership, guild-funded crafting orders and one external integration; wallet-free players take part in every order. Real value stays behind G3/G4.'),
    'P14': ('Solana Asset Mobility and Settlement', 'P14_SOLANA_ASSET_MOBILITY_AND_SETTLEMENT.md',
            'Qualify canonical asset custody, gifting, sale and re-entry on devnet with measured player friction and safe legacy migration. P13 still governs wider activation.'),
    'P15': ('Full Browser Game Port', 'P15_FULL_BROWSER_GAME_PORT.md',
            'Port the inventoried Godot player features to the browser while retaining the Java rules boundary and completing one integrated parity qualification.'),
    'P16': ('Hackathon Submission Readiness', 'P16_HACKATHON_SUBMISSION_READINESS.md',
            'Consolidate formal cases, player evidence and a reproducible submission package against one frozen candidate.'),
    'P7': ('Canto I Hardening and Release', 'P7_HARDENING_AND_RELEASE.md',
           'Regression, security, load, ledger sanity, operations, closed beta, release candidate (IP-5) and the G2 launch decision. No new features or content.'),
    'P8': ('Live Operations and Next Canto', 'P8_LIVE_OPERATIONS_AND_NEXT_CANTO.md',
           'Operate and balance, World Director v1/v2, first live event (IP-7, human canon approval), next Canto. Ongoing; re-planned each cycle.'),
    'P9': ('Solana Simulated Integration Module', 'P9_SOLANA_SIMULATION.md',
           'Complete simulated Solana module (feature flag off by default) after P5. Simulation only; never on the Canto I critical path.'),
}

ADRS = {  # id: (topic, decision issues)
    'ADR-01': ('Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror)', [30]),
    'ADR-02': ('Godot client language(s): GDScript / C#', [31]),
    'ADR-03': ('Client/server contract: commands, events, state, previews (v0 in P1, then change notes)', [32]),
    'ADR-04': ('Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6)', [33, 96]),
    'ADR-05': ('Prototype runtime (with ADR-09 local transport)', [34]),
    'ADR-06': ('Persistence strategy', [80]),
    'ADR-07': ('Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start)', [35, 80]),
    'ADR-08': ('Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start)', [37, 79]),
    'ADR-09': ('Client-server transport (local in P1, online in P5)', [34, 79]),
    'ADR-10': ('Solana simulation architecture (initial P1, final P9)', [36, 135]),
    'ADR-11': ('Authentication approach', [81]),
    'ADR-12': ('World Director modifier hook shape', [50]),
}
DECISIONS = {  # owner decisions / gates referenced by ID in bodies
    'OQ-32': [1], 'OQ-40': [89], 'OQ-21': [99], 'D-34': [100], 'D-32': [101], 'OQ-05': [122], 'OQ-39': [128],
    'OQ-38': [131], 'OQ-33': [131], 'OQ-36': [133], 'OQ-41': [15], 'D-31': [96], 'D-33': [50], 'OQ-37': [77],
    'G0': [38], 'G1': [77, 78], 'G2': [126],
}
DOMAIN_ADRS = {'RL': ['ADR-01', 'ADR-03', 'ADR-07'], 'RB': ['ADR-01', 'ADR-03', 'ADR-07'], 'GD': ['ADR-01', 'ADR-02', 'ADR-03'],
               'DATA': ['ADR-01', 'ADR-04'], 'BE': ['ADR-01', 'ADR-06', 'ADR-07', 'ADR-08', 'ADR-11'], 'SOL': ['ADR-10'],
               'LO': ['ADR-12', 'ADR-04'], 'RT': ['ADR-05', 'ADR-09'], 'NAR': ['ADR-04'], 'LD': ['ADR-04']}
DOMAIN_CONTEXT = {
    'RULES': [
        'Authoritative rules layer: pure and deterministic (no I/O, no clock), integer math only, in-house PRNG, per-action seeding `hash(expeditionSeed, seq)`; the exact PRNG and rounding rules come from ADR-07 part 1 ([TECHNICAL_ARCHITECTURE §3](../../TECHNICAL_ARCHITECTURE.md)).',
        'Illustrative interface: `create(setup, seed, content, activeModifiers)`, `apply(state, command) -> (newState, domainEvents)`, `settle(finalState)`.',
        'Where the rules execute is ADR-01. The Java backend is the final authority for persistent and economic outcomes (C-6, C-13). Under option B a shared specification and conformance vectors are mandatory.',
        'Rules never depend on presentation; animation, speed, skip and accessibility settings never change the state hash.',
        'Expeditions record `rules_version` and `content_version` and finish on the versions they started with.'],
    'GODOT': [
        'Godot 4.x (latest stable at project start, pinned; edition per ADR-02), desktop first ([TECHNICAL_ARCHITECTURE §2](../../TECHNICAL_ARCHITECTURE.md)).',
        '`SceneRouter` autoload; a session abstraction with a local session (prototype/tests/simulator) and a remote session (Java backend); presentation code is identical for both.',
        'Event-driven presentation: presenters animate domain events from a queue and never compute outcomes. UI uses Control scenes and one shared Theme.',
        'Client language GDScript and/or C# is ADR-02; do not assume it before #31 is closed.'],
    'BACKEND': [
        'Java backend (C-13). Framework and structure: ADR-08 (tentative in #37, final in #79); persistence ADR-06 (#80); authentication ADR-11 (#81) ([TECHNICAL_ARCHITECTURE §5–§7](../../TECHNICAL_ARCHITECTURE.md)).',
        'PostgreSQL is authoritative; Redis only for caches, rate limits and locks. No hard deletes of characters, items, Chronicles or ledger rows.',
        'Effectively-once outcomes: transactions, sequence numbers, idempotency keys, stored responses and resumable settlement. Exactly-once execution is not assumed (ADR-07).',
        'REST/JSON; `POST /expeditions/{id}/commands {seq, command}` (duplicate seq returns the stored result, a gap returns 409 with `last_seq`); problem+json errors with stable codes; short-lived access tokens + rotating refresh tokens with reuse detection.',
        'Before G1 (#78) only generic platform mechanisms; game-specific authority and settlement only after G1.'],
    'SOLANA': [
        'Educational simulation only: no real money, no mainnet, no token launch, no real NFT trading. Devnet only with explicit owner approval (C-8, ADR-10).',
        'The game must remain fully playable with the blockchain adapter disabled; chain work is never on the Canto I critical path.',
        'Shape under evaluation: a `BlockchainPort` in the Java backend, a transactional outbox, mock and local-validator adapters, reconciliation, wallet linking via message signing (no funds) ([TECHNICAL_ARCHITECTURE §10](../../TECHNICAL_ARCHITECTURE.md)).',
        'P1 spikes (E-12…E-14) are standalone and never connect to the game economy; the integrated module is P9.'],
    'DATA': [
        'Content is data: classes, enemies, items, regions, quests, dialogue references and modifiers live in data files ([TECHNICAL_ARCHITECTURE §4](../../TECHNICAL_ARCHITECTURE.md)).',
        'Format per ADR-04 part 1 (#33). Canto pack conventions per ADR-04 part 2 (#96, evidence E-16 #95); D-31 stays provisional until then.',
        'Namespaced stable IDs (e.g. `c01.region.catacombs`); released IDs are never deleted or reused, only deprecated; pack manifest `canto_id, version, requires, content hash`; migrations for any ID or schema change; saves are never invalidated.'],
    'CREATIVE': [
        'The team authors story, characters, dialogue, music, final art and detailed worldbuilding (C-12). These issues track and integrate team work; Claude must not write canonical content.',
        'Canon tiers and Canon Bible ownership: D-32 (#101). Canto I envelope: D-34 (#100). Framework: [WORLD_AND_CANTOS §5](../../WORLD_AND_CANTOS.md).',
        'Provisional technical art spec D-36: 640×360, 16 px tiles, staged combat view (validated at G0); final art direction is the team\'s ([GAME_DESIGN_DOCUMENT §10](../../GAME_DESIGN_DOCUMENT.md)).'],
    'LIVEOPS': [
        'World Director events are data built from a fixed, versioned modifier vocabulary (ADR-12 #50, D-33). A new combination needs no client update; a new modifier type needs a code release ([LIVE_OPERATIONS](../../LIVE_OPERATIONS.md)).',
        'Modifiers are pinned at Embark: activation never affects running expeditions. Every activation is audited. Values outside approved ranges are rejected.',
        'Event lifecycle DRAFT → SCHEDULED → ACTIVE → RESOLVING → CONCLUDED → CANONIZED. Canonical outcomes require human approval (OQ-39, #128).'],
    'OPS': [
        'Environments: local (Docker Compose), staging, production; containers; managed PostgreSQL with point-in-time recovery ([TECHNICAL_ARCHITECTURE §8–§9](../../TECHNICAL_ARCHITECTURE.md)).',
        'Audited admin and World Director tooling (`audit_log`); no direct production database edits.'],
    'PROCESS': [
        'Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).',
        'No invented people: owners are roles until #1 (OQ-32) records the team.'],
}
DOMAIN_GROUP = {'RL': 'RULES', 'RB': 'RULES', 'GD': 'GODOT', 'RT': 'GODOT', 'BE': 'BACKEND', 'SOL': 'SOLANA', 'DATA': 'DATA',
                'NAR': 'CREATIVE', 'ART': 'CREATIVE', 'AUD': 'CREATIVE', 'LD': 'CREATIVE', 'LO': 'LIVEOPS', 'OPS': 'OPS'}
DOCMAP = {
    'GDD': 'docs/GAME_DESIGN_DOCUMENT.md', 'GAME_DESIGN_DOCUMENT': 'docs/GAME_DESIGN_DOCUMENT.md', 'GAME_VISION': 'docs/GAME_VISION.md',
    'ROADMAP': 'docs/ROADMAP.md', 'LIVE_OPERATIONS': 'docs/LIVE_OPERATIONS.md', 'TECHNICAL_ARCHITECTURE': 'docs/TECHNICAL_ARCHITECTURE.md',
    'WORLD_AND_CANTOS': 'docs/WORLD_AND_CANTOS.md', 'ECONOMY_AND_ITEMS': 'docs/ECONOMY_AND_ITEMS.md',
    'OPEN_QUESTIONS_AND_DECISIONS': 'docs/OPEN_QUESTIONS_AND_DECISIONS.md',
    'RESEARCH_AND_REFERENCE_PLAN': 'docs/planning/RESEARCH_AND_REFERENCE_PLAN.md',
    'ARCHITECTURE_DECISIONS_TO_RESOLVE': 'docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md',
    'PHASE_BREAKDOWN': 'docs/planning/PHASE_BREAKDOWN.md', 'PHASE_STATUS': 'docs/planning/PHASE_STATUS.md',
    'GITHUB_WORKFLOW': 'docs/planning/execution/GITHUB_WORKFLOW.md', 'INTEGRATION_CHECKPOINTS': 'docs/planning/execution/INTEGRATION_CHECKPOINTS.md',
}
BRANCH_PREFIX = {'implementation': 'feature', 'testing': 'feature', 'content': 'feature', 'research': 'research', 'experiment': 'research',
                 'integration': 'integration', 'documentation': 'docs', 'architecture': 'docs', 'decision': 'docs', 'gate': 'docs', 'release': 'docs'}
PLANNED_DIRS = {'RULES': ['rules module (location per ADR-01: a Java module under `server/`, Godot scripts under `game/`, or both)', '`tools/sim/` (simulator, P3)'],
                'GODOT': ['`game/` (Godot project: `assets/`, `scenes/`, `src/`)'], 'BACKEND': ['`server/` (Java backend; layout per ADR-08)'],
                'DATA': ['`content/core/`, `content/cantos/canto_NN/`, `content/schemas/`'], 'SOLANA': ['backend module behind `BlockchainPort` (P9); P1 spikes live only on `research/` branches'],
                'CREATIVE': ['`game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`'], 'LIVEOPS': ['world-state / modifier modules in `server/` and `content/core/` (modifier vocabulary)'],
                'OPS': ['deployment and monitoring configuration (location set by #82 / #121)']}

# ---------------------------------------------------------------- GitHub access ----
def gh_json(args):
    r = subprocess.run(['gh'] + args, capture_output=True, text=True, encoding='utf-8')
    if r.returncode:
        raise RuntimeError(f"gh {' '.join(args[:3])}... failed: {r.stderr.strip()}")
    return json.loads(r.stdout)


def default_repo():
    try:
        url = subprocess.run(['git', 'remote', 'get-url', 'origin'], capture_output=True, text=True, cwd=ROOT).stdout.strip()
        m = re.search(r'github\.com[:/](.+?)(?:\.git)?$', url)
        if m:
            return m.group(1)
    except OSError:
        pass
    return 'TronkIshere/Luna-Dust'


def fetch_issues(repo):
    owner, name = repo.split('/')
    q = ('query($owner:String!,$name:String!,$cursor:String){repository(owner:$owner,name:$name){issues(first:50,after:$cursor,'
         'states:[OPEN,CLOSED],orderBy:{field:CREATED_AT,direction:ASC}){pageInfo{hasNextPage endCursor} nodes{number title state url body '
         'labels(first:20){nodes{name}} milestone{title} assignees(first:10){nodes{login}} blockedBy(first:100){nodes{number state}}}}}}')
    out, cursor = {}, None
    while True:
        args = ['api', 'graphql', '-f', f'query={q}', '-F', f'owner={owner}', '-F', f'name={name}']
        if cursor:
            args += ['-F', f'cursor={cursor}']
        page = gh_json(args)['data']['repository']['issues']
        for n in page['nodes']:
            n['body'] = (n['body'] or '').replace('\r\n', '\n')
            n['labels'] = [l['name'] for l in n['labels']['nodes']]
            n['assignees'] = [a['login'] for a in n['assignees']['nodes']]
            n['milestone'] = (n['milestone'] or {}).get('title')
            n['native'] = sorted(b['number'] for b in n['blockedBy']['nodes'])
            out[n['number']] = n
        if not page['pageInfo']['hasNextPage']:
            return out
        cursor = page['pageInfo']['endCursor']


# ---------------------------------------------------------------- issue body parsing ----
def body_sections(body):
    out, cur = {'_head': []}, '_head'
    for line in body.splitlines():
        m = re.match(r'^## (.+)$', line)
        if m:
            cur = m.group(1).strip(); out[cur] = []
        else:
            out[cur].append(line)
    return {k: '\n'.join(v).strip() for k, v in out.items()}


def parse_issue(it):
    s = body_sections(it['body'])
    head = {}
    for line in s['_head'].splitlines():
        for part in line.split(' \u00b7 '):
            m = re.match(r'\*\*(.+?):\*\* (.+)$', part.strip())
            if m:
                head[m.group(1)] = m.group(2).strip().strip('`')
    sc = s.get('Scope', '')
    inc = sc.split('**Excluded**')[0].replace('**Included**', '')
    exc = sc.split('**Excluded**')[1].split('**Boundary:**')[0] if '**Excluded**' in sc else ''
    bl = lambda t: [l[2:].strip() for l in t.splitlines() if l.startswith('- ')]
    ck = lambda t: [re.sub(r'^- \[[ xX]\] ', '', l).strip() for l in t.splitlines() if re.match(r'^- \[[ xX]\] ', l)]
    hard, _, soft = s.get('Prerequisites', '').partition('**Soft dependencies**')
    deps = s.get('Dependencies', '')
    dl = lambda label: [int(x) for x in re.findall(r'#(\d+)', (re.search(r'\*\*' + re.escape(label) + r':\*\* (.*)', deps) or [None, ''])[1])]
    key = head.get('Key') or (re.match(r'\[([^\]]+)\]', it['title']) or [None, f"ISSUE-{it['number']}"])[1]
    return dict(it, key=key, phase=key.split('-')[0], domain=(key.split('-') + ['', ''])[1], type=head.get('Type', 'implementation').split()[0],
                ws=head.get('Workstream', '—'), est=head.get('Estimate', '—').split(' — ')[0], plan=head.get('Phase plan', ''),
                context=s.get('Context', ''), objective=s.get('Objective', ''), include=bl(inc), exclude=bl(exc),
                kinds={int(m.group(1)): m.group(2) for m in re.finditer(r'^- \[ \] #(\d+) .*— \*(.+?)\*$', hard, re.M)},
                soft=[int(x) for x in re.findall(r'^- #(\d+) ', soft, re.M)], guidance=bl(s.get('Implementation guidance', '')),
                deliverables=bl(s.get('Deliverables', '')), ac=ck(s.get('Acceptance Criteria', '')), dod=ck(s.get('Definition of Done', '')),
                body_blocked=dl('Blocked by'), parallel=dl('Can run in parallel with'), checkpoint=dl('Integration checkpoint'),
                branch_text=s.get('Branch and PR', ''),
                text='\n'.join([s.get('Context', ''), s.get('Objective', ''), s.get('Scope', ''), s.get('Deliverables', ''), s.get('Acceptance Criteria', '')]
                               + [g for g in bl(s.get('Implementation guidance', '')) if not g.startswith('Do not implement details that depend')]
                               + [d for d in ck(s.get('Definition of Done', '')) if d.startswith('Documentation updated:')]))


# ---------------------------------------------------------------- rendering helpers ----
def ctx_name(n):
    return f'ISSUE-{n:04d}.md'


def ref(I, n, link=True):
    v = I.get(n)
    if not v:
        return f'#{n} (not found)'
    return f"[#{n}]({ctx_name(n)}) `{v['key']}`" if link else f"#{n} `{v['key']}`"


def rel_doc(path):  # repo path -> link relative to docs/planning/issue-context/
    return os.path.relpath(os.path.join(ROOT, path), CTX_DIR).replace('\\', '/')


def upstream(I, n, seen=None):
    seen = set() if seen is None else seen
    for b in I[n]['native']:
        if b in I and b not in seen:
            seen.add(b); upstream(I, b, seen)
    return seen


def downstream(I, n):
    return sorted(m for m, v in I.items() if n in v['native'])


def branch_name(v):
    return f"{BRANCH_PREFIX.get(v['type'], 'feature')}/{v['number']}-{v['key'].lower()}"


def paths_in(text):
    return sorted(set(p.rstrip('.,)') for p in re.findall(r'(?<![\w/.-])((?:docs|scripts|\.github|content|contracts|game|server|tools)/[\w./*§-]*[\w*])', text)))


def doc_mentions(text):
    found = {}
    for m in re.finditer(r'\b(' + '|'.join(sorted(DOCMAP, key=len, reverse=True)) + r')(?:\.md)?(?: (§ ?[\d.]+))?', text):
        found.setdefault(DOCMAP[m.group(1)], set())
        if m.group(2):
            found[DOCMAP[m.group(1)]].add(m.group(2).replace('§ ', '§'))
    return found


def relevant_adrs(v):
    ids = set(DOMAIN_ADRS.get(v['domain'], []))
    ids |= set('ADR-%02d' % int(x) for x in re.findall(r'ADR-(\d{2})', v['text'] + ' ' + v['title']))
    if v['phase'] in ('P2', 'P3') and v['type'] in ('integration', 'testing', 'gate'):
        ids.add('ADR-01')
    return sorted(i for i in ids if i in ADRS)


def relevant_decisions(v):
    return sorted(k for k in DECISIONS if re.search(r'(?<![\w-])' + re.escape(k) + r'(?![\w])', v['text'] + ' ' + v['title']))


def relation(I, v, dn, ups):
    if dn == v['number']:
        return 'Decided/recorded by **this issue**'
    if dn in ups:
        return 'Upstream: must be closed **before** this issue starts' + (' (direct)' if dn in v['native'] else ' (transitive)')
    if v['number'] in upstream(I, dn):
        if v['type'] in ('research', 'experiment'):
            return 'Downstream: this issue provides evidence for it'
        return 'Downstream (decided later): do not anticipate it'
    return 'Not upstream: do not assume its outcome; keep the work neutral to it'


def classify_ac(a):
    t = a.lower()
    if "machine" in t and 'ci' not in t.split():
        return ('Manual verification on each machine', 'Verification checklist entry per machine/OS with tool versions and command output', 'Every listed machine passes every step, or the failure has a documented workaround')
    if any(k in t for k in ('decision', 'decided', 'owner records', 'recorded by the owner', 'authorized', 'authorised')) and 'test' not in t:
        return ('Decision record inspection', 'Dated entry in the decision document + the decision owner\'s comment/approval link', 'The record exists, names the decision-maker role and date, and states the decision exactly')
    if 'demonstrat' in t:
        return ('Deliberate failure demonstration', 'CI or local run link showing the failure, then the passing run after revert', 'The failure occurs for the stated reason and disappears after the revert')
    if any(k in t for k in ('recording', 'recorded run', 'video')):
        return ('Recorded run of the stated scenario', 'Video/recording link in the issue or PR', 'The recording shows the full scenario as worded, without cuts at the critical step')
    if any(k in t for k in ('capture', 'screenshot')):
        return ('Visual capture', 'Screenshots/captures attached to the PR', 'Captures cover every case named in the criterion')
    if any(k in t for k in ('sign off', 'signs off', 'sign-off', 'approved', 'reviewed by', 'review links', 'comment linked', 'confirms')):
        return ('Review / sign-off by the named role', 'Linked review or comment from that role', 'An explicit approval from the named role (not the implementer)')
    if 'checklist' in t:
        return ('Checklist run', 'Completed checklist attached (who, when, result per item)', 'Every checklist item passes or has an accepted, recorded exception')
    if re.search(r'(≥|>=|≤|<=|\d+\s*%|\d[\d,]* (runs|seeds|sessions|testers|people|recruits|expeditions|minutes))', a) or any(k in t for k in ('measured', 'threshold', 'rate', 'p95', 'duration')):
        return ('Measurement against the stated threshold', 'Measurement output or report table with raw numbers and the method', 'Measured value meets the threshold exactly as worded')
    if 'milestone is closed' in t:
        return ('GitHub milestone query', '`gh issue list --milestone "<phase milestone>" --state open` output, with the deferral reason for each open issue', 'No open issue in the milestone without a recorded deferral reason')
    if re.search(r'\btests?\b|\(test|ci\b|regression|suite|replay|deterministic|validation\)|state hash|hashes|coverage check|automated scan|run twice|dependency check|event count', t):
        return ('Automated test(s) in CI', 'CI run link + names of the tests covering this criterion', 'Tests exist for every case named, run in CI, and pass')
    if any(k in t for k in ('no mainnet', 'no transaction', 'no rpc', 'no secrets', 'contains no', 'no real funds', 'no personal data')):
        return ('Inspection for absence (code/config search)', 'The search command used and its empty result, plus reviewer confirmation', 'Nothing prohibited is found anywhere in the change')
    if any(k in t for k in ('on github', 'opening a', 'pre-fills', 'offers the', 'merged via pr')):
        return ('Manual check in the GitHub UI or PR', 'Screenshot or link of the GitHub page/PR showing the behaviour', 'GitHub shows exactly the stated behaviour')
    if any(k in t for k in ('linked', 'attached', 'output', 'diff', 'branch/commit')):
        return ('Linked artifact inspection', 'The linked artifact (diff, commit, output, report) referenced in the issue', 'The link exists and the artifact itself shows the claim')
    if any(k in t for k in ('accepted', 'rejected', 'resumes', 'run in godot', 'load', 'renders', 'animate', 'complete fights', 'is played')):
        return ('Demonstrated behaviour (test or recorded run)', 'Test output or a recorded run of the stated behaviour', 'The behaviour occurs exactly as worded, including the negative cases named')
    if any(k in t for k in ('report', 'document', 'recorded', 'listed', 'cites', 'states', 'updated', 'note', 'record', 'published', 'shows', 'contains', 'marked', 'summarised',
                            'cited', 'covers', 'compared', 'comparison', 'table', 'diagram', 'sketch', 'answered', 'mapped', 'exists', 'lists', 'analysed', 'owner role',
                            'is written', 'specified', 'covers every', 'part of the contract', 'filled', 'retains', 'stated', 'planned', 'decided')):
        return ('Document inspection by the reviewer', 'Link to the merged document section (path + heading)', 'The merged document contains exactly what the criterion states')
    return ('Reviewer verification', 'Evidence link in the issue (PR, run, document or comment)', 'The reviewer confirms the criterion holds exactly as worded')


TYPE_STEPS = {
    'implementation': [
        'Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.',
        'Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.',
        'Write the tests named in §I/§J with the code; run them locally, then in CI.'],
    'testing': [
        'Write the test plan from the AC thresholds **before** executing (cases, data, environment, pass/fail rule).',
        'Execute, attach raw outputs, and file defects against their owning issues (this issue does not fix other issues\' code).'],
    'integration': [
        'Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).',
        'Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).',
        'Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.'],
    'experiment': [
        'Confirm the agreed criteria for this experiment (P1: #8 `P1-PLN-01`; otherwise the AC here). Do not start implementation before they are agreed.',
        'Build the disposable prototype on the `research/...` branch. Record time spent.',
        'Measure against the criteria and write the six-field report (question, scope, criteria, measured result, limitations, decision impact) via a docs PR. Prototype code is not merged into production paths.'],
    'research': [
        'Use only references marked VERIFIED by #9 `P1-REF-01` (or verify them yourself in that issue\'s format). Read-only: no forks, PRs or issues on external projects; copyleft code is study-only.',
        'Cite file paths and the commit SHA studied; separate "learn" from "do not copy".',
        'Write the note at the deliverable path following RESEARCH_AND_REFERENCE_PLAN §3.'],
    'architecture': [
        'Collect the evidence from the context documents and reports of the issues in §D.',
        'Draft the decision record (options, evidence, consequences, affected issues). Claude may draft it but **must not mark the ADR decided**: the decision owner role from #1 records the decision and approval.',
        'Update ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md only with that recorded approval; then list affected downstream issues in §M so their context documents are refreshed.'],
    'decision': [
        '**Owner-only decision.** Claude may prepare an options/consequences summary from the referenced documents but must never infer, propose as final, or record a decision the owner has not stated.',
        'Record the owner\'s stated decision verbatim with date and role in OPEN_QUESTIONS_AND_DECISIONS.md via a docs PR; list affected downstream issues in §M.'],
    'gate': [
        'For each AC, collect an evidence link (merged PR, report, CI run, decision record). An issue being closed is **not** evidence by itself.',
        'Record pass/fail per criterion in PHASE_STATUS.md (date + links). If any criterion fails, leave the gate open and comment what is missing.'],
    'release': [
        'For each G2 criterion, collect an evidence link. The owner records the launch decision; Claude never records it on the owner\'s behalf.',
        'Record the result in PHASE_STATUS.md.'],
    'content': [
        '**Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.',
        'Track delivery against the confirmed budget/plan; run the content validation named in §J.'],
    'documentation': [
        'Edit only the documents named in Deliverables. Keep links relative and run the link/planning checks before the PR.'],
}
TYPE_TESTS = {
    'implementation': ['Unit tests for every new rule, formula or branch named in the AC.', 'Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).'],
    'testing': ['The suite or study defined by this issue is the deliverable; its plan, raw output and evidence are attached.'],
    'integration': ['End-to-end tests of the combined system (not only the components).', 'Contract compatibility between all upstream components on the integrated build.'],
    'experiment': ['The test cases defined by the agreed criteria, plus the measurements; results recorded in the report.'],
    'research': ['No automated tests. Verification = every claim cites a verified source file and commit.'],
    'architecture': ['No automated tests. Verification = consistency review against the cited evidence and the other ADRs.'],
    'decision': ['No tests. Verification = the owner\'s dated decision record.'],
    'gate': ['No new tests. Verification = every exit criterion has an evidence link that a reviewer re-checks.'],
    'release': ['No new tests. Verification = every release criterion has an evidence link; the owner records the decision.'],
    'content': ['Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.'],
    'documentation': ['Markdown link check (CI from #5; planning docs: `python scripts/planning/issue_context.py check --offline`).'],
}
DOMAIN_TESTS = {
    'RULES': ['Golden replays (same seed + command log → identical state hash) on Windows and Linux.', 'Determinism and property (invariant) tests; under ADR-01 option B, conformance vectors for every new rule.'],
    'GODOT': ['Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.'],
    'BACKEND': ['Integration tests against real PostgreSQL (P5 plan: Testcontainers).', 'Failure injection: duplicates, concurrency, crash at each step; no duplicate effects, no partial writes.'],
    'SOLANA': ['Failure injection on the adapter(s); the full gameplay regression with the adapter disabled; no transaction sent outside the simulation.'],
    'DATA': ['Content validation: schemas, missing/orphan IDs, manifests; both sides load the same content hash.'],
    'LIVEOPS': ['Pinning invariance (activation never affects running expeditions); audit completeness; range rejection.'],
    'CREATIVE': ['Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.'],
    'OPS': ['Restore drill, alert tests and runbook review.'],
}


NOTES = {  # short issue-specific execution notes for issues that are startable now (P0); later issues are refreshed at phase entry
    1: ['Owner-only: the owner answers OQ-32 (team size, roles, availability, experience). Record roles, not personal data. Then update PA-3 and name the ADR/decision owner roles that every later decision issue relies on.'],
    2: ['Requires the owner\'s explicit authorization to commit and push. Before committing, run `git status` and confirm that only README.md, docs/** and scripts/planning/** are included and no unrelated user work is staged.',
        'Ask the owner whether docs/archive/v1 is kept or removed (it is non-authoritative). After merging, run `python scripts/planning/issue_context.py check` on master and attach the output.'],
    3: ['Mirror GITHUB_WORKFLOW.md; do not create a second workflow definition. Issue templates get an "Execution context" field; the PR template gets a checkbox "Context document §M updated" (ISSUE_CONTEXT_WORKFLOW.md).',
        'No CI exists yet (#5 depends on this issue): verify the templates by opening a draft issue/PR in the GitHub UI and attaching screenshots.'],
    4: ['Candidate verification commands (standard tool CLIs, **not yet verified in this repository**; record what actually worked): `godot --version` (or the downloaded Godot executable with `--version`), `java -version`, `docker compose version`, `docker compose up -d` + a PostgreSQL connection check, `solana --version`, `solana-test-validator`.',
        'On Windows the Solana validator may need WSL; if so, document the WSL steps (P0 plan §8 risk). Never configure mainnet/devnet keys or funds.'],
    5: ['Workflow file: `.github/workflows/ci.yml`. Jobs: Markdown link check, placeholder Godot export, placeholder Java build, and `python scripts/planning/issue_context.py check --offline` (works without a GitHub token).',
        'Demonstrate the failures once (broken link; a removed context section) on a throwaway branch and link both runs.'],
    6: ['Use the roles recorded by #1 only; never invent people. Fill the P1 plan §3 assignment table and record the time-box in PHASE_BREAKDOWN.md.'],
    7: ['Gate: collect evidence for each P0 exit criterion (OQ-32 record, merged baseline PR, environment checklist, green CI on master, P1 assignment table) and update PHASE_STATUS.md.'],
}


def contracts_for(v):
    g = DOMAIN_GROUP.get(v['domain'])
    c = []
    if g in ('RULES', 'GODOT') or v['type'] in ('integration',) and v['phase'] in ('P2', 'P3'):
        c.append('Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).')
    if g == 'DATA' or v['domain'] in ('NAR', 'LD'):
        c.append('Content schemas and IDs (ADR-04): format v0 from #33, pipeline v1 from #46, pack conventions from #96; the content schema owner reviews schema changes.')
    if g == 'BACKEND' or (v['phase'] in ('P5', 'P7') and v['type'] in ('integration', 'testing')):
        c.append('Backend API and error model (problem+json, stable codes), migrations numbered sequentially by the migration owner, ledger invariants (sum to zero, non-negative balances, unique idempotency keys).')
    if g == 'SOLANA' and v['phase'] == 'P9':
        c.append('`BlockchainPort` interface owned by #136 `P9-SOL-01`; adapter changes to the port need its owner\'s approval.')
    if g == 'LIVEOPS':
        c.append('World-state and event schemas (owned by #129 `P8-LO-01` in P8; modifier vocabulary versioned per ADR-12).')
    return c


def invariants_for(v):
    g = DOMAIN_GROUP.get(v['domain'])
    inv = ['Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.',
           'No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.']
    if g in ('RULES', 'GODOT') or v['phase'] in ('P2', 'P3'):
        inv.append('Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.')
    if g == 'BACKEND' or v['phase'] in ('P5', 'P7'):
        inv.append('Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.')
    if g in ('CREATIVE',) or v['phase'] in ('P6', 'P65', 'P8'):
        inv.append('Canonical content is authored and approved by the team (C-12, D-32).')
    if g == 'DATA' or v['phase'] in ('P5', 'P6', 'P8'):
        inv.append('Released content IDs are never deleted or reused; saves are never invalidated.')
    return inv


# ---------------------------------------------------------------- render one context document ----
def render(I, n, today, maintained=None):
    v = I[n]
    ups = upstream(I, n)
    downs = downstream(I, n)
    ph = PHASES.get(v['phase'], ('?', '', ''))
    group = DOMAIN_GROUP.get(v['domain'])
    L = []
    w = L.append
    w('<!-- issue-context')
    w(f"issue: {n}\nkey: {v['key']}\nschema: 1\ngenerated: {today}\n-->")
    w(f"# Issue #{n} — {v['key']}: execution context\n")
    w(f"> Execution and handoff packet for [#{n}]({v['url']}). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. "
      f"Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate {n} --refresh` keeps §M). §M is maintained by whoever works on the issue. "
      f"Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).\n")

    w('## A. Identity\n')
    w('| Field | Value |\n|---|---|')
    w(f"| Issue | [#{n}]({v['url']}) |")
    w(f"| Title | {v['title']} |")
    w(f"| Key | `{v['key']}` |")
    w(f"| Phase | {v['phase']} — {ph[0]} ([plan](../phases/{ph[1]})) |")
    w(f"| Workstream | {v['ws']} |")
    w(f"| Type | {v['type']} |")
    w(f"| Estimate | {v['est']} (provisional until OQ-32) |")
    w(f"| GitHub state at generation | {v['state']} |")
    w(f"| Context document | schema 1 · generated {today} (sections A–L) |\n")

    w('## B. Purpose and expected outcome\n')
    w(f"- **Why it exists:** {v['context']}")
    w(f"- **Expected result:** {v['objective']}")
    w(f"- **Contribution to the phase:** {ph[2]}")
    if v['checkpoint']:
        w('- **Feeds:** ' + ', '.join(ref(I, c) for c in v['checkpoint'] if c in I) + ' (integration/acceptance checkpoint).')
    w('\n**Included**\n')
    L.extend(f'- {x}' for x in v['include'] or ['(see issue)'])
    w('\n**Excluded**\n')
    L.extend(f'- {x}' for x in v['exclude'] or ['(see issue)'])
    w('')

    w('## C. Minimum project context\n')
    w('Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:\n')
    w(f"- **Phase {v['phase']}:** {ph[2]}")
    for line in DOMAIN_CONTEXT.get(group, []):
        w(f'- {line}')
    for line in DOMAIN_CONTEXT['PROCESS']:
        w(f'- {line}')
    if v['phase'] in ('P2', 'P3', 'P5') and group in ('RULES', 'GODOT', 'BACKEND', None):
        w('- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).')
    md = doc_mentions(v['text'] + ' ' + v['title'])
    if md:
        w('\n**Authoritative documents referenced by this issue** (read only the named sections):\n')
        for p, secs in sorted(md.items()):
            exists = os.path.exists(os.path.join(ROOT, p))
            w(f"- [{p}]({rel_doc(p)})" + (f" — {', '.join(sorted(secs))}" if secs else '') + ('' if exists else ' (PLANNED, not yet created)'))
    w('')

    w('## D. Prerequisites and upstream context\n')
    if not v['native']:
        w('**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.\n')
    else:
        w('**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):\n')
        w('| Issue | Kind | Required result | Context file | GitHub state at generation |\n|---|---|---|---|---|')
        for p in v['native']:
            pv = I[p]
            w(f"| #{p} `{pv['key']}` {pv['title'].split('] ', 1)[-1]} | {v['kinds'].get(p, 'Hard dependency')} | {pv['objective']} | [{ctx_name(p)}]({ctx_name(p)}) | {pv['state']} |")
        w('')
        for p in v['native']:
            pv = I[p]
            kind = v['kinds'].get(p, 'Hard dependency')
            why = {'Phase gate': 'Phase entry: the previous phase\'s exit evidence (decisions, contracts, artifacts) must be accepted.',
                   'Decision dependency': 'A recorded decision fixes the direction this issue implements.',
                   'Integration dependency': 'An upstream component that this integration combines.'}.get(kind, 'Produces an output this issue builds on.')
            est = {'architecture': 'The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.',
                   'decision': 'The owner\'s recorded decision and its consequences.',
                   'experiment': 'Measured results, limitations and decision impact in its report.',
                   'research': 'Findings and recommendations in its research note.',
                   'gate': 'Phase exit evidence and every decision/contract recorded during that phase.'}.get(pv['type'], 'Final interfaces and contracts recorded in its context §M, plus its merged code.')
            w(f"#### #{p} `{pv['key']}`\n")
            w(f'- **Why required:** {why}')
            w('- **Outputs needed:** ' + ('; '.join(pv['deliverables']) or '(see issue)'))
            w(f'- **Decisions/contracts it establishes:** {est}')
            w(f"- **Check before starting:** #{p} is CLOSED with accepted evidence; [{ctx_name(p)}]({ctx_name(p)}) §M shows `DONE` with the merged commit; re-read its §M \"Final interfaces and contracts\" and \"Downstream implications\".\n")
    if v['soft']:
        w('**Soft prerequisites** (work may start earlier; they must be accepted before this issue is completed):\n')
        for s_ in v['soft']:
            if s_ in I:
                w(f"- {ref(I, s_)} — {I[s_]['objective']} (state at generation: {I[s_]['state']})")
        w('')
    inherited = []
    for adr in relevant_adrs(v):
        for dn in ADRS[adr][1]:
            if dn in ups and dn not in v['native']:
                inherited.append((dn, adr))
    for dkey in relevant_decisions(v):
        for dn in DECISIONS[dkey]:
            if dn in ups and dn not in v['native']:
                inherited.append((dn, dkey))
    same = sorted((u for u in ups if v['domain'] in DOMAIN_GROUP and I[u]['domain'] == v['domain'] and u not in v['native']), reverse=True)[:5]
    if inherited or same:
        w('**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):\n')
        for dn, what in sorted(set(inherited)):
            w(f"- {ref(I, dn)} — {what}: the recorded decision constrains this issue.")
        for u in same:
            w(f"- {ref(I, u)} — same workstream ({v['domain']}): reuse its interfaces/findings; do not re-derive them.")
        w('')

    w('## E. Current technical state\n')
    w(f'Snapshot at generation ({today}); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.\n')
    code_dirs = [d for d in ('game', 'server', 'content', 'contracts', 'tools', '.github') if os.path.exists(os.path.join(ROOT, d))]
    w('- **Repository:** ' + ('existing top-level code/config directories: ' + ', '.join(f'`{d}/`' for d in code_dirs) if code_dirs else
                             'no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.'))
    if group in PLANNED_DIRS:
        w('- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** ' + '; '.join(PLANNED_DIRS[group]) + '.')
    ps = paths_in(v['text'])
    if ps:
        w('- **Paths named by the issue:**')
        for p in ps:
            st = 'EXISTS' if ('*' not in p and os.path.exists(os.path.join(ROOT, p))) else 'PLANNED (not yet created)'
            w(f'  - `{p}` — {st}')
    w('- **Related tests:** none exist yet unless a prerequisite §M lists them.')
    w('- **Known defects / limitations:** none recorded. Add them in §M.')
    open_adrs = [a for a in relevant_adrs(v) if any(I.get(dn, {}).get('state') == 'OPEN' for dn in ADRS[a][1])]
    if open_adrs:
        w('- **Unresolved questions:** ' + ', '.join(open_adrs) + ' (see §F).')
    w('')

    w('## F. Architecture and contracts\n')
    rel = relevant_adrs(v)
    decs = relevant_decisions(v)
    if rel or decs:
        w('| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |\n|---|---|---|---|---|')
        for a in rel:
            for dn in ADRS[a][1]:
                st = 'OPEN' if I.get(dn, {}).get('state') == 'OPEN' else 'CLOSED on GitHub — read the recorded decision'
                w(f"| {a} | {ADRS[a][0]} | {ref(I, dn)} | {st} | {relation(I, v, dn, ups)} |")
        for k in decs:
            for dn in DECISIONS[k]:
                if dn == n and k not in ('G0', 'G1', 'G2'):
                    pass
                st = 'OPEN' if I.get(dn, {}).get('state') == 'OPEN' else 'CLOSED on GitHub — read the recorded decision'
                w(f"| {k} | owner decision / gate | {ref(I, dn)} | {st} | {relation(I, v, dn, ups)} |")
        w('')
    blocked_by_adr = [a for a in rel for dn in ADRS[a][1] if dn in ups and I.get(dn, {}).get('state') == 'OPEN']
    if blocked_by_adr:
        w(f"**Implementation is blocked until {', '.join(sorted(set(blocked_by_adr)))} {'is' if len(set(blocked_by_adr)) == 1 else 'are'} decided.** Proposals in the docs are not approvals.\n")
    w('**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).\n')
    cs = contracts_for(v)
    if cs:
        w('**Contracts and ownership:**\n')
        L.extend(f'- {c}' for c in cs)
        w('')
    w('**Invariants that must not be broken:**\n')
    L.extend(f'- {c}' for c in invariants_for(v))
    if v['type'] == 'integration':
        w('\n**Integration contract:** this issue combines the outputs of ' + ', '.join(ref(I, p) for p in v['native']) +
          '. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.')
    w('')

    w('## G. Execution instructions\n')
    steps = [
        'Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).',
        f"Verify readiness on GitHub: `gh issue view {n} --json state,title` and `gh api repos/{{owner}}/{{repo}}/issues/{n}/dependencies/blocked_by --jq '.[] | \"\\(.number) \\(.state)\"'` — every listed issue must be `closed` and accepted.",
        'Read §M of each prerequisite context document in §D (and only the inherited items listed there).',
        f"Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list \"*/{n}-*\"` (continue it if it exists; see §M).",
    ]
    if v['type'] in ('decision',):
        steps.append('No code branch. If the owner has stated the decision, record it on a `docs/...` branch.')
    else:
        steps.append(f"Create the branch only when Ready: `git switch -c {branch_name(v)} origin/master`. Record status `IN PROGRESS`, date and branch in §M.")
    if v['phase'] == 'P0' and v['type'] == 'implementation':
        steps += ['Implement only the **Included** scope: conventions, environment or CI scaffolding with no gameplay, backend or Solana logic (P0 plan §2).',
                  'Verify every AC exactly as worded and attach the evidence named in §I.']
    else:
        steps += TYPE_STEPS.get(v['type'], [])
    steps += NOTES.get(n, [])
    for gl in v['guidance']:
        if not gl.startswith('Do not implement details that depend on unresolved ADRs'):
            steps.append(f'Issue guidance: {gl}')
    steps += [
        f"Run the checks in §J and `python scripts/planning/issue_context.py check --issue {n} --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).",
        f"Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title \"[{v['key']}] …\" --body \"Closes #{n} …\"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.",
    ]
    for i, s_ in enumerate(steps, 1):
        w(f'{i}. {s_}')
    w('')

    w('## H. Files and expected changes\n')
    w('Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.\n')
    w('- **Inspect:** this document; the prerequisite context documents in §D; ' + (', '.join(f'`{p}`' for p in sorted(md)) if md else 'the documents in §C') + '.')
    creates = [p for p in paths_in('\n'.join(v['deliverables']))]
    w('- **Create / deliver:** ' + ('; '.join(v['deliverables']) or '—') + (f" (paths: {', '.join(f'`{p}`' for p in creates)})" if creates else ''))
    docs_upd = [d.split(':', 1)[1].strip() for d in v['dod'] if d.startswith('Documentation updated:')]
    w('- **Modify (documentation):** ' + (docs_upd[0] if docs_upd and docs_upd[0] != 'none' else 'none required beyond §M of this document') + '.')
    w(f'- **Always update:** §M of this document (`{CTX_REL}{ctx_name(n)}`).')
    nm = ['`docs/archive/**` (non-authoritative history)', 'other issues\' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md)']
    if v['type'] not in ('architecture', 'decision'):
        nm.append('decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md')
    if v['type'] in ('research', 'experiment'):
        nm.append('production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch')
    nm.append('shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner')
    w('- **Must not modify:** ' + '; '.join(nm) + '.\n')

    w('## I. Acceptance criteria and verification\n')
    w(f'Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.\n')
    w('| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |\n|---|---|---|---|---|')
    for i, a in enumerate(v['ac'], 1):
        m_, e_, p_ = classify_ac(a)
        w(f"| {i} | {a.replace('|', '/')} | {m_} | {e_} | {p_} |")
    w('')

    w('## J. Test and validation strategy\n')
    p0 = v['phase'] == 'P0' and v['type'] == 'implementation'
    for t in (['No product tests in P0 (P0 plan §7): verification is the evidence named in §I (checklists, demonstrations, CI runs).'] if p0 else TYPE_TESTS.get(v['type'], [])):
        w(f'- {t}')
    if v['type'] in ('implementation', 'testing', 'integration', 'content', 'experiment') and group in DOMAIN_TESTS:
        for t in DOMAIN_TESTS[group]:
            w(f'- {t}')
    named = [a for a in v['ac'] if re.search(r'\btests?\b|\(test|CI|replay|suite|measure|≥', a) and a not in GENERIC_AC]
    if named:
        w('- **Tests/measurements named by the AC:** ' + ' · '.join(named))
    w('- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.')
    w('- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.\n')

    w('## K. Dependencies and parallel work\n')
    open_pre = [p for p in v['native'] if I[p]['state'] == 'OPEN']
    w('- **Hard blockers:** ' + (', '.join(f"{ref(I, p)} ({I[p]['state']})" for p in v['native']) or 'none'))
    w('- **Soft dependencies:** ' + (', '.join(ref(I, s_) for s_ in v['soft'] if s_ in I) or 'none'))
    w('- **Can run in parallel with:** ' + (', '.join(ref(I, p) for p in v['parallel'] if p in I) or '—'))
    w('- **Integration point:** ' + (', '.join(ref(I, p) for p in v['checkpoint'] if p in I) or '—'))
    w('- **Downstream consumers (wait for this issue):** ' + (', '.join(ref(I, d) for d in downs) or 'none'))
    w('- **Readiness at generation:** ' + ('all hard prerequisites closed — confirm acceptance, then Ready.' if not open_pre else
                                         f"NOT READY — {len(open_pre)} hard prerequisite(s) open: " + ', '.join(f'#{p}' for p in open_pre) + '.'))
    w('- **Independence:** ' + ('can start now against the current contracts (no hard prerequisites).' if not v['native'] else
                               'runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.') + '\n')

    w('## L. Definition of Done\n')
    w('Synchronised from the GitHub issue:\n')
    L.extend(f'- [ ] {d}' for d in v['dod'])
    w('')

    if maintained:
        w(maintained.rstrip('\n'))
    else:
        nxt = (f"Wait: hard prerequisites {', '.join('#%d' % p for p in open_pre)} are open. Do not create a branch." if open_pre else
               f"Run CLAUDE_SESSION_STARTUP.md for #{n}, confirm Ready, then create `{branch_name(v)}`.")
        w('## M. Execution and handoff state\n')
        w('> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: '
          + ', '.join(f'`{s}`' for s in STATUSES) + '.\n')
        fields = [('Status', 'NOT STARTED'), ('Started', '—'), ('Branch', f'— (planned: `{branch_name(v)}`)'), ('PR', '—'),
                  ('Last verified commit', '—'), ('Merged commit', '—'), ('Work completed', '—'), ('Files changed', '—'),
                  ('Tests run and results', '—'), ('AC status', f"0/{len(v['ac'])} verified"), ('Final interfaces and contracts', '—'),
                  ('Known limitations / remaining work', '—'),
                  ('Blockers', ', '.join(f'#{p} open' for p in open_pre) or 'none'), ('Decisions made during execution', '—'),
                  ('Downstream implications', '—'), ('Next exact action', nxt),
                  ('Recommended next-session reading list', 'PROJECT_CONTEXT.md; this document; ' + (', '.join(ctx_name(p) for p in v['native']) or 'no prerequisite contexts') + '; the documents in §C')]
        for k, val in fields:
            w(f'- **{k}:** {val}')
        w('\n### Upstream change notices\n\n—\n\n### Session log\n\n| Date | Session summary |\n|---|---|\n| — | — |')
    return '\n'.join(L) + '\n'


# ---------------------------------------------------------------- commands ----
def load_parsed(repo):
    raw = fetch_issues(repo)
    return {n: parse_issue(it) for n, it in raw.items()}


def split_maintained(text):
    i = text.find('\n## M. ')
    return text[i + 1:] if i >= 0 else None


def cmd_generate(a):
    I = load_parsed(a.repo)
    targets = sorted(I) if a.all else [int(x) for x in a.issues]
    today = datetime.date.today().isoformat()
    os.makedirs(CTX_DIR, exist_ok=True)
    made = refreshed = skipped = 0
    for n in targets:
        if n not in I:
            print(f'#{n}: not found on GitHub'); continue
        path = os.path.join(CTX_DIR, ctx_name(n))
        maintained = None
        if os.path.exists(path):
            if not a.refresh:
                skipped += 1; continue
            maintained = split_maintained(open(path, encoding='utf-8').read())
            refreshed += 1
        else:
            made += 1
        with open(path, 'w', encoding='utf-8', newline='\n') as f:
            f.write(render(I, n, today, maintained))
    print(f'created {made}, refreshed {refreshed} (§M kept), skipped {skipped} existing (use --refresh)')
    write_index(I)


def doc_field(text, name):
    m = re.search(r'^- \*\*' + re.escape(name) + r':\*\* (.*)$', text, re.M)
    return m.group(1).strip() if m else None


def write_index(I=None):
    files = sorted(f for f in os.listdir(CTX_DIR) if re.match(r'ISSUE-\d{4}\.md$', f))
    rows = []
    for f in files:
        t = open(os.path.join(CTX_DIR, f), encoding='utf-8').read()
        n = int(re.search(r'^issue: (\d+)', t, re.M).group(1))
        title = (re.search(r'^\| Title \| (.*) \|$', t, re.M) or [None, '?'])[1]
        typ = (re.search(r'^\| Type \| (.*) \|$', t, re.M) or [None, '?'])[1]
        key = re.search(r'^key: (.+)$', t, re.M).group(1)
        url = (re.search(r'^\| Issue \| \[#\d+\]\((.*)\) \|$', t, re.M) or [None, ''])[1]
        st = (I[n]['state'] if I and n in I else (re.search(r'^\| GitHub state at generation \| (.*) \|$', t, re.M) or [None, '?'])[1])
        rows.append((n, key, title, key.split('-')[0], typ, f, url, st, doc_field(t, 'Status') or '?'))
    L = ['# Issue Context Index', '',
         '> One execution-context document per GitHub issue. GitHub is the source of truth for status and dependencies; the context document holds the technical handoff. '
         'Rebuild with `python scripts/planning/issue_context.py index`. Workflow: [ISSUE_CONTEXT_WORKFLOW.md](../execution/ISSUE_CONTEXT_WORKFLOW.md). '
         'Session start: [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md). Project facts: [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md).', '',
         f'**{len(rows)} context documents.** "GitHub" is the issue state when the index was built; "Handoff" is §M Status in the context document.', '',
         '| # | Key | Title | Phase | Type | Context | GitHub | Handoff |', '|---|---|---|---|---|---|---|---|']
    for n, key, title, ph, typ, f, url, st, hs in rows:
        short = title.split('] ', 1)[-1].replace('|', '/')
        L.append(f'| [#{n}]({url}) | `{key}` | {short} | {ph} | {typ} | [{f}]({f}) | {st} | {hs} |')
    with open(os.path.join(CTX_DIR, 'INDEX.md'), 'w', encoding='utf-8', newline='\n') as fh:
        fh.write('\n'.join(L) + '\n')
    print(f'INDEX.md: {len(rows)} rows')


def cmd_index(a):
    I = None if a.offline else load_parsed(a.repo)
    write_index(I)


def md_links():
    errs = []
    files = [os.path.join(ROOT, 'README.md')]
    for base, _, fs in os.walk(os.path.join(ROOT, 'docs')):
        files += [os.path.join(base, f) for f in fs if f.endswith('.md')]
    for f in files:
        txt = open(f, encoding='utf-8').read()
        txt = re.sub(r'```.*?```', '', txt, flags=re.S)
        for m in re.finditer(r'\]\(([^)\s]+)\)', txt):
            t = m.group(1)
            if re.match(r'^(https?:|mailto:|#)', t):
                continue
            p = os.path.normpath(os.path.join(os.path.dirname(f), t.split('#')[0]))
            if not os.path.exists(p):
                errs.append(f'{os.path.relpath(f, ROOT)}: broken link -> {t}')
    return errs, len(files)


def section_text(t, letter):
    m = re.search(r'^## ' + letter + r'\. .*?$(.*?)(?=^## [A-M]\. |\Z)', t, re.M | re.S)
    return m.group(1) if m else ''


def cmd_check(a):
    errors, warnings = [], []
    files = sorted(f for f in os.listdir(CTX_DIR) if re.match(r'ISSUE-\d{4}\.md$', f)) if os.path.isdir(CTX_DIR) else []
    if a.issue is not None:
        files = [f for f in files if f == ctx_name(a.issue)]
    docs = {}
    for f in files:
        t = open(os.path.join(CTX_DIR, f), encoding='utf-8').read()
        m = re.search(r'^issue: (\d+)$', t, re.M)
        if not m:
            errors.append(f'{f}: missing "issue:" marker'); continue
        n = int(m.group(1))
        if ctx_name(n) != f:
            errors.append(f'{f}: marker says issue {n}')
        if n in docs:
            errors.append(f'issue {n}: more than one context document')
        docs[n] = t
    scope = [a.issue] if a.issue is not None else sorted(docs)
    # offline structure checks
    for n in scope:
        t = docs.get(n)
        if t is None:
            errors.append(f'#{n}: no context document'); continue
        for s_ in SECTIONS:
            if not re.search(r'^## ' + re.escape(s_) + r'\s*$', t, re.M):
                errors.append(f'{ctx_name(n)}: missing section "## {s_}"')
        st = doc_field(t, 'Status')
        if st not in STATUSES:
            errors.append(f'{ctx_name(n)}: §M Status "{st}" not in {STATUSES}')
        if not re.search(r'^\| 1 \| ', section_text(t, 'I'), re.M):
            errors.append(f'{ctx_name(n)}: §I has no acceptance criteria rows')
        if st == 'DONE':
            for fld in FINAL_FIELDS:
                if (doc_field(t, fld) or '—').split(' (')[0] in EMPTY:
                    errors.append(f'{ctx_name(n)}: Status DONE but "{fld}" is empty')
        for line in section_text(t, 'F').splitlines():
            if re.match(r'^\| (ADR-\d\d|[A-Z]{1,2}-?\d+|G\d) \|', line) and re.search(r'\b(DECIDED|APPROVED|ACCEPTED)\b', line):
                errors.append(f'{ctx_name(n)}: §F presents a decision as approved; only OPEN/CLOSED-on-GitHub are allowed: {line[:80]}')
    idx = os.path.join(CTX_DIR, 'INDEX.md')
    if a.issue is None:
        if not os.path.exists(idx):
            errors.append('INDEX.md missing')
        else:
            listed = set(int(x) for x in re.findall(r'^\| \[#(\d+)\]', open(idx, encoding='utf-8').read(), re.M))
            if listed != set(docs):
                errors.append(f'INDEX.md out of sync: missing {sorted(set(docs) - listed)}, extra {sorted(listed - set(docs))}')
        le, nfiles = md_links()
        errors += le
    online = 'skipped (--offline)'
    if not a.offline:
        try:
            I = load_parsed(a.repo)
        except (RuntimeError, OSError) as e:
            errors.append(f'GitHub unavailable, online checks NOT run: {e}')
            I = None
        if I is not None:
            online = f'{len(I)} issues fetched'
            if a.issue is None:
                for n in sorted(I):
                    if n not in docs:
                        errors.append(f'#{n}: GitHub issue has no context document')
            for n in scope:
                if n not in I:
                    errors.append(f'{ctx_name(n)}: references issue #{n}, which does not exist')
            for n in scope:
                if n not in I or n not in docs:
                    continue
                v, t = I[n], docs[n]
                title = (re.search(r'^\| Title \| (.*) \|$', t, re.M) or [None, ''])[1]
                if title != v['title']:
                    errors.append(f'{ctx_name(n)}: title differs from GitHub ("{title[:50]}" vs "{v["title"][:50]}") — run generate {n} --refresh')
                if f'{CTX_REL}{ctx_name(n)}' not in v['body']:
                    errors.append(f'#{n}: issue body does not link {CTX_REL}{ctx_name(n)}')
                d_text = section_text(t, 'D')
                d_table = '\n'.join(l for l in d_text.splitlines() if l.startswith('| #'))
                listed = set(int(x) for x in re.findall(r'^\| #(\d+) ', d_table, re.M))
                for p in v['native']:
                    if p not in listed:
                        errors.append(f'{ctx_name(n)}: direct prerequisite #{p} missing from §D — run generate {n} --refresh')
                for p in listed - set(v['native']):
                    errors.append(f'{ctx_name(n)}: §D lists #{p}, which is not a native prerequisite on GitHub')
                for p in set(int(x) for x in re.findall(r'#(\d+)', d_text + section_text(t, 'K'))):
                    if p not in I:
                        errors.append(f'{ctx_name(n)}: references nonexistent issue #{p}')
                if sorted(v['body_blocked']) != v['native']:
                    errors.append(f'#{n}: body "Blocked by" {sorted(v["body_blocked"])} differs from native {v["native"]}')
                i_text = section_text(t, 'I')
                for ac in v['ac']:
                    if ac.replace('|', '/') not in i_text:
                        errors.append(f'{ctx_name(n)}: AC not synchronised: "{ac[:70]}" — run generate {n} --refresh')
                st = doc_field(t, 'Status')
                if v['state'] == 'CLOSED' and st != 'DONE':
                    errors.append(f'#{n} is CLOSED but {ctx_name(n)} §M Status is "{st}" (final handoff missing)')
                if v['state'] == 'OPEN' and st == 'DONE':
                    warnings.append(f'{ctx_name(n)}: §M says DONE but #{n} is still open')
                for line in section_text(t, 'F').splitlines():
                    mm = re.match(r'^\| [^|]+ \| [^|]+ \| \[#(\d+)\]', line)
                    if mm and int(mm.group(1)) in I:
                        dn = int(mm.group(1))
                        if '| OPEN |' in line and I[dn]['state'] == 'CLOSED':
                            warnings.append(f'{ctx_name(n)}: §F shows #{dn} OPEN but it is CLOSED — revalidate (generate {n} --refresh)')
                plan = PHASES.get(v['phase'], (None, ''))[1]
                if plan and plan not in v['plan']:
                    errors.append(f'#{n}: phase plan in body ({v["plan"]}) does not match phase {v["phase"]}')
            # A targeted check still follows the selected issue's native prerequisites.
            color = {}
            def dfs(u, stack):
                color[u] = 1
                for b in I[u]['native']:
                    if b not in I:
                        errors.append(f'#{u}: native prerequisite #{b} does not exist')
                    elif color.get(b) == 1:
                        errors.append(f'dependency cycle: {" -> ".join(map(str, stack + [b]))}')
                    elif not color.get(b):
                        dfs(b, stack + [b])
                color[u] = 2

            roots = sorted(I) if a.issue is None else scope
            for u in roots:
                if u in I and not color.get(u):
                    dfs(u, [u])
    for w_ in warnings:
        print('WARNING', w_)
    for e in errors:
        print('ERROR  ', e)
    print(f'\ncontext documents: {len(docs)} · checked: {len(scope)} · GitHub: {online} · errors: {len(errors)} · warnings: {len(warnings)}')
    return 1 if errors else 0


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--repo', default=default_repo())
    sub = ap.add_subparsers(dest='cmd', required=True)
    g = sub.add_parser('generate'); g.add_argument('issues', nargs='*'); g.add_argument('--all', action='store_true'); g.add_argument('--refresh', action='store_true')
    i = sub.add_parser('index'); i.add_argument('--offline', action='store_true')
    c = sub.add_parser('check'); c.add_argument('--offline', action='store_true'); c.add_argument('--issue', type=int)
    a = ap.parse_args()
    if a.cmd == 'generate':
        if not a.all and not a.issues:
            ap.error('generate needs issue numbers or --all')
        cmd_generate(a)
    elif a.cmd == 'index':
        cmd_index(a)
    else:
        sys.exit(cmd_check(a))


if __name__ == '__main__':
    main()
