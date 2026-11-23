"""Standalone transaction lifecycle model and seeded fault-injection runner."""
from collections import Counter
from dataclasses import dataclass
from enum import Enum, auto
from random import Random


class State(Enum):
    BUILT = auto()
    SIGNED = auto()
    SUBMITTED = auto()
    PROCESSED = auto()
    CONFIRMED = auto()
    FINALIZED = auto()
    DROPPED = auto()
    EXPIRED = auto()
    FAILED = auto()


NEXT = {
    State.BUILT: State.SIGNED,
    State.SIGNED: State.SUBMITTED,
    State.SUBMITTED: State.PROCESSED,
    State.PROCESSED: State.CONFIRMED,
    State.CONFIRMED: State.FINALIZED,
}
FAULTS = {
    State.DROPPED: (State.SUBMITTED,),
    State.EXPIRED: (State.SIGNED, State.SUBMITTED),
    State.FAILED: (State.SUBMITTED, State.PROCESSED),
}


@dataclass(frozen=True)
class Status:
    attempt: int
    state: State


class MockChain:
    def __init__(self):
        self.statuses = {}
        self.transitions = []
        self.effects = Counter()

    def status(self, key):
        return self.statuses[key]

    def _record(self, key, attempt, state):
        status = Status(attempt, state)
        self.statuses[key] = status
        self.transitions.append((key, status))
        return status

    def submit(self, key):
        if key not in self.statuses:
            return self._record(key, 1, State.BUILT)
        current = self.status(key)
        if current.state in FAULTS:
            return self._record(key, current.attempt + 1, State.BUILT)
        return current

    def update(self, key, attempt, target):
        current = self.status(key)
        if attempt != current.attempt or current.state not in NEXT:
            return current
        if target != NEXT[current.state] and current.state not in FAULTS.get(target, ()):
            raise ValueError(f"Disallowed transition: {current.state.name} -> {target.name}")
        if target == State.FINALIZED:
            self.effects[key] += 1
        return self._record(key, attempt, target)


def require(condition, message):
    if not condition:
        raise AssertionError(message)


def main():
    seed = 12027
    runs = 1200
    rng = Random(seed)
    chain = MockChain()
    queried = Counter()
    injected = Counter()
    retries = 0

    def observe(key, expected):
        actual = chain.status(key)
        require(actual == expected, f"Wrong status for {key}: {actual}")
        require(chain.transitions[-1] == (key, expected), f"Missing log for {key}")
        queried[actual.state] += 1

    for key in range(runs):
        # Assign a failure class evenly, then randomize its permitted injection point
        # and retry timing. Every run ends with an acknowledged effect.
        fault = tuple(FAULTS)[key % len(FAULTS)]
        at = rng.choice(FAULTS[fault])
        duplicate_at = rng.choice(tuple(NEXT))
        current = chain.submit(key)
        observe(key, current)
        while current.state != at:
            current = chain.update(key, current.attempt, NEXT[current.state])
            observe(key, current)
        failed = chain.update(key, current.attempt, fault)
        observe(key, Status(current.attempt, fault))
        injected[(fault, at)] += 1
        current = chain.submit(key)
        observe(key, Status(failed.attempt + 1, State.BUILT))
        require(chain.update(key, failed.attempt, State.FINALIZED) == current,
                "Stale completion changed replacement status")
        while current.state in NEXT:
            if current.state == duplicate_at:
                require(chain.submit(key) == current, "Duplicate replaced an active attempt")
                retries += 1
            current = chain.update(key, current.attempt, NEXT[current.state])
            observe(key, current)
        require(chain.submit(key) == current, "Duplicate replaced a finalized attempt")
        require(chain.update(key, current.attempt, State.FINALIZED) == current,
                "Duplicate completion changed finalized status")
        require(chain.effects[key] == 1, f"Wrong effect count for {key}")
        retries += 1

    logged = Counter(status.state for _, status in chain.transitions)
    require(set(State) == set(logged) == set(queried), "Lifecycle coverage incomplete")
    require(logged == queried, "Status queries and transition logs disagree")
    require(sum(chain.effects.values()) == runs, "Invalid aggregate effect count")
    print(f"seed={seed} runs={runs} duplicate submits={retries} stale completions={runs}")
    for (fault, at), count in sorted(injected.items(), key=lambda item: (item[0][0].name, item[0][1].name)):
        print(f"{fault.name} from {at.name}: {count}")
    for state in State:
        print(f"{state.name}: queried={queried[state]} logged={logged[state]}")
    print(f"effects={sum(chain.effects.values())} duplicate effects=0 states=9/9")


if __name__ == "__main__":
    main()
