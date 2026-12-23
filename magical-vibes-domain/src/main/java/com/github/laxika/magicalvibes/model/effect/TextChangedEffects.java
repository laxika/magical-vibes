package com.github.laxika.magicalvibes.model.effect;

import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which effect instance each effect rewritten by a text change (CR 612.1) was made from. A card binds its effects to
 * target groups, and marks them simultaneous, by instance; a rewritten effect is a new instance, and is found there
 * through its printed one. A copy of a spell reads it too: text changes aren't copied (CR 707.2).
 *
 * <p>The link is a fact about two immutable objects, the same for every game that shares them, so it is kept here and
 * not in any game's state. It lasts as long as the rewritten effect does.
 */
public final class TextChangedEffects {

    private static final Map<Object, CardEffect> PRINTED = new ConcurrentHashMap<>();
    private static final ReferenceQueue<CardEffect> COLLECTED = new ReferenceQueue<>();

    private TextChangedEffects() {
    }

    /** Records that {@code rewritten} is {@code original} with its words changed; {@code original} may be rewritten too. */
    public static void record(CardEffect rewritten, CardEffect original) {
        for (Object collected = COLLECTED.poll(); collected != null; collected = COLLECTED.poll()) {
            PRINTED.remove(collected);
        }
        PRINTED.put(new Rewritten(rewritten), printed(original));
    }

    /** The effect as it was before every text change, {@code effect} itself when none made it. */
    public static CardEffect printed(CardEffect effect) {
        if (effect == null || PRINTED.isEmpty()) {
            return effect;
        }
        return PRINTED.getOrDefault(new Lookup(effect), effect);
    }

    /** A key equal to another by the instance it holds, which it doesn't keep alive. */
    private static final class Rewritten extends WeakReference<CardEffect> {

        private final int hash;

        private Rewritten(CardEffect effect) {
            super(effect, COLLECTED);
            this.hash = System.identityHashCode(effect);
        }

        @Override
        public int hashCode() {
            return hash;
        }

        @Override
        public boolean equals(Object other) {
            return this == other || other instanceof Lookup lookup && lookup.effect == get();
        }
    }

    private record Lookup(CardEffect effect) {

        @Override
        public int hashCode() {
            return System.identityHashCode(effect);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Rewritten rewritten && rewritten.get() == effect
                    || other instanceof Lookup lookup && lookup.effect == effect;
        }
    }
}
