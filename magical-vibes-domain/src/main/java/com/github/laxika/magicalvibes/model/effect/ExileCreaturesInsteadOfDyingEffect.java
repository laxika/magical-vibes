package com.github.laxika.magicalvibes.model.effect;

/**
 * "If a creature [an opponent controls] would die, exile it instead [and its controller loses N life]": the ability of
 * a face-up plane (The Doctor's Tomb), or a rule a resolution floats on a player, from whom {@code controllers} is
 * judged ({@link GrantStaticEffectToPlayerEffect}, "this turn": Cry of the Carnarium, Malicious Eclipse). It reaches
 * creatures that enter later too (CR 611.2c). No permanent prints it;
 * {@link ExileOpponentCreaturesInsteadOfDyingEffect} is the static ability of one.
 *
 * @param controllers whose creatures: {@link Subjects#eachPlayer()} or {@link Subjects#eachOpponent()}
 * @param lifeLoss    how much life the controller of each exiled creature loses
 */
public record ExileCreaturesInsteadOfDyingEffect(PlayerSubject controllers, int lifeLoss) implements CardEffect {

    public ExileCreaturesInsteadOfDyingEffect {
        if (!(controllers instanceof PlayerSubject.Each)) {
            throw new IllegalArgumentException("Unsupported controllers for a static replacement: " + controllers);
        }
    }

    /** "If a creature {@code controllers} control would die, exile it instead." */
    public ExileCreaturesInsteadOfDyingEffect(PlayerSubject controllers) {
        this(controllers, 0);
    }

    /** "If a creature would die, exile it instead." */
    public ExileCreaturesInsteadOfDyingEffect() {
        this(Subjects.eachPlayer());
    }
}
