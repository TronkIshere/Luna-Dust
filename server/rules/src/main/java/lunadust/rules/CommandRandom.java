package lunadust.rules;

/** ADR-07's xorshift32 stream, scoped to one accepted command. */
public final class CommandRandom {
    private int state;

    public CommandRandom(int seed, long acceptedSequence) {
        if (acceptedSequence < 1) {
            throw new IllegalArgumentException("Accepted command sequences start at one");
        }
        int mixed = seed ^ ((int) acceptedSequence * 0x9E3779B1);
        mixed ^= mixed >>> 16;
        mixed *= 0x045D9F3B;
        mixed ^= mixed >>> 16;
        state = mixed == 0 ? 0x6D2B79F5 : mixed;
    }

    public int below(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("Random bound must be positive");
        }
        state ^= state << 13;
        state ^= state >>> 17;
        state ^= state << 5;
        return Integer.remainderUnsigned(state, bound);
    }
}
