package lunadust.runtime;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import lunadust.rules.RankedBattle;
import lunadust.rules.RankedBattle.Action;
import lunadust.rules.RankedBattle.Fighter;
import lunadust.rules.RankedBattle.Pass;
import lunadust.rules.RankedBattle.Side;
import lunadust.rules.RankedBattle.Skill;
import lunadust.rules.RankedBattle.State;
import lunadust.rules.RankedBattle.Status;
import lunadust.rules.RankedBattle.Target;
import lunadust.rules.RankedBattle.UseSkill;

/** Server-side decision policy for one shared encounter. The store owns serialization and durability. */
final class CoopDecisionPolicy<S> {
    private static final int TURN_SECONDS = 30;

    record Window(long id, long battleSequence, String actorId, long ownerAccount, Instant deadline) {}
    record Live(Window window, RankedBattle battle, State state, Map<String, Long> owners, Action rulesForce) {}
    record Applied<S>(S snapshot, State nextBattleState) {}

    sealed interface Trigger permits Manual, Expiry { long decisionId(); }
    record Manual(long decisionId, long account, Action action) implements Trigger {
        Manual { Objects.requireNonNull(action); }
    }
    record Expiry(long decisionId) implements Trigger {}

    enum Source { MANUAL, TIMEOUT, FORCED_RULES }
    enum Outcome { APPLIED, ALREADY_RESOLVED, STALE, WRONG_ACCOUNT, TOO_EARLY, ILLEGAL_ACTION }
    record Receipt(long decisionId, String actorId, long ownerAccount, Source source, Action action, Instant decidedAt) {}
    record Result(Outcome outcome, Receipt receipt) {}

    /** Locks the shared encounter before loading it. The callback's writes commit together or all roll back. */
    interface Store<S> {
        Result transact(String encounterId, Function<Locked<S>, Result> callback);
    }

    interface Locked<S> {
        /** Null when the shared encounter has finished. */
        Live live();
        Receipt receipt(long decisionId);
        /** Sample the shared authoritative clock at invocation time, after the encounter lock. */
        Instant now();
        /** Execute the canonical transition, including stress and settlement preparation, on a detached snapshot. */
        Optional<Applied<S>> apply(Action action);
        /** Append a unique decision receipt and persist the new domain snapshot and optional next window atomically. */
        void save(Receipt receipt, Applied<S> applied, Window next);
    }

    private final Store<S> store;
    private final int turnSeconds;
    private final Map<String, Skill> skills;

    CoopDecisionPolicy(Store<S> store, List<Skill> pinnedCatalog) {
        this(store, pinnedCatalog, TURN_SECONDS);
    }

    CoopDecisionPolicy(Store<S> store, List<Skill> pinnedCatalog, int turnSeconds) {
        this.turnSeconds = turnSeconds;
        this.store = Objects.requireNonNull(store);
        skills = pinnedCatalog.stream().collect(Collectors.toUnmodifiableMap(Skill::id, Function.identity()));
    }

    /** Use when a shared fight opens or the previous accepted turn reaches its next player decision. */
    static Window open(long id, State state, Map<String, Long> owners, Instant openedAt) {
        return open(id, state, owners, openedAt, TURN_SECONDS);
    }

    static Window open(long id, State state, Map<String, Long> owners, Instant openedAt, int seconds) {
        Fighter actor = state.fighter(state.actorId());
        if (actor == null || actor.side() != Side.PARTY || actor.dead() || actor.condition(Status.STUN) != null) {
            throw new IllegalStateException("The rules have not reached a player decision");
        }
        Long owner = owners.get(actor.id());
        if (owner == null) throw new IllegalStateException("Deciding actor has no frozen owner");
        return new Window(id, state.sequence(), actor.id(), owner, openedAt.plusSeconds(seconds));
    }

    static Window restore(long id, State state, Map<String, Long> owners, Instant deadline) {
        return open(id, state, owners, deadline.minusSeconds(TURN_SECONDS));
    }

    Result resolve(String encounterId, Trigger trigger) {
        return store.transact(encounterId, locked -> resolve(locked, trigger));
    }

    private Result resolve(Locked<S> locked, Trigger trigger) {
        Receipt prior = locked.receipt(trigger.decisionId());
        if (prior != null) {
            return wrongOwner(trigger, prior.ownerAccount()) ? declined(Outcome.WRONG_ACCOUNT)
                    : new Result(Outcome.ALREADY_RESOLVED, prior);
        }
        Live live = locked.live();
        if (live == null || live.window().id() != trigger.decisionId()) return declined(Outcome.STALE);
        Window window = live.window();
        if (wrongOwner(trigger, window.ownerAccount())) return declined(Outcome.WRONG_ACCOUNT);
        State state = live.state();
        if (state.sequence() != window.battleSequence() || !window.actorId().equals(state.actorId())
                || !Objects.equals(live.owners().get(window.actorId()), window.ownerAccount())) {
            throw new IllegalStateException("Decision does not match the locked encounter snapshot");
        }

        Instant at = locked.now();
        Source source;
        Action action;
        if (live.rulesForce() != null) {
            source = Source.FORCED_RULES;
            action = live.rulesForce();
        } else if (!at.isBefore(window.deadline())) {
            source = Source.TIMEOUT;
            action = defenceOrPass(live.battle(), state);
        } else if (trigger instanceof Manual manual) {
            source = Source.MANUAL;
            action = manual.action();
        } else {
            return declined(Outcome.TOO_EARLY);
        }

        Optional<Applied<S>> result = locked.apply(action);
        if (result.isEmpty()) {
            if (source == Source.MANUAL) return declined(Outcome.ILLEGAL_ACTION);
            throw new IllegalStateException("Rules rejected automatic action for decision " + window.id());
        }
        Applied<S> applied = result.orElseThrow();
        State nextState = applied.nextBattleState();
        Window next = null;
        if (nextState != null && nextState.actorId() != null) {
            if (nextState.sequence() <= state.sequence() || !nextState.encounterId().equals(state.encounterId())
                    || !nextState.rulesHash().equals(state.rulesHash())) {
                throw new IllegalStateException("Combat transition did not advance the pinned encounter");
            }
            Instant openedAt = locked.now();
            long id = Math.incrementExact(window.id());
            next = action instanceof RankedBattle.UseItem use && use.itemId().equals(lunadust.rules.ForgeSupplies.RAW)
                    ? restore(id, nextState, live.owners(), window.deadline())
                    : open(id, nextState, live.owners(), openedAt.isBefore(at) ? at : openedAt, turnSeconds);
        }
        Receipt receipt = new Receipt(window.id(), window.actorId(), window.ownerAccount(), source, action, at);
        locked.save(receipt, applied, next);
        return new Result(Outcome.APPLIED, receipt);
    }

    private Action defenceOrPass(RankedBattle battle, State state) {
        return battle.options(state).skillTargets().entrySet().stream()
                .filter(entry -> isDefensive(skills.get(entry.getKey())))
                .flatMap(entry -> entry.getValue().stream().map(target -> new UseSkill(entry.getKey(), target)))
                .filter(use -> state.fighter(use.targetId()).side() == Side.PARTY)
                .filter(use -> !state.actorId().equals(use.targetId()) || hasEffect(skills.get(use.skillId()), Status.WARD))
                .min(Comparator.comparingInt((UseSkill use) -> state.fighter(use.targetId()).rank())
                        .thenComparing(UseSkill::skillId).thenComparing(UseSkill::targetId))
                .<Action>map(use -> use).orElseGet(Pass::new);
    }

    // Explicit protection from the pinned content. No automatic resource usage or aggro changes.
    private static boolean isDefensive(Skill skill) {
        return skill != null && skill.target() != Target.OPPONENT
                && (hasEffect(skill, Status.WARD) || hasEffect(skill, Status.GUARD));
    }

    private static boolean hasEffect(Skill skill, Status status) {
        return skill.effects().stream().anyMatch(effect -> effect.chance() > 0 && effect.status() == status);
    }

    private static boolean wrongOwner(Trigger trigger, long owner) {
        return trigger instanceof Manual manual && manual.account() != owner;
    }

    private static Result declined(Outcome outcome) { return new Result(outcome, null); }
}
