package com.github.laxika.magicalvibes.model.effect;

/**
 * "Chaos ensues": the chaos abilities of the face-up planar cards trigger. {@link #on(CardSubject)} makes only those of
 * the planar cards a step named trigger, also a card revealed in the planar deck ("chaos ensues on that plane", "each
 * of the revealed cards' chaos abilities triggers", CR 311.7), controlled by the planar controller.
 *
 * @param on the planar cards whose chaos abilities trigger; {@code null} for the face-up ones
 */
public record ChaosEnsuesEffect(CardSubject on) implements CardEffect {

    /** "Chaos ensues." */
    public ChaosEnsuesEffect() {
        this(null);
    }

    /** "Chaos ensues on [those planar cards]." */
    public static ChaosEnsuesEffect on(CardSubject cards) {
        return new ChaosEnsuesEffect(java.util.Objects.requireNonNull(cards, "cards"));
    }
}
