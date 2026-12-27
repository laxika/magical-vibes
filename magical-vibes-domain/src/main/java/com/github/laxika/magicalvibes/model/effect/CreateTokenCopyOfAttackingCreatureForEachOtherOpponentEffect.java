package com.github.laxika.magicalvibes.model.effect;

/**
 * Creates a tapped and attacking token copy of the triggering attacker for each opponent other than the defending
 * player, all of them at once, each attacking that opponent.
 *
 * @param chosenOpponents    the opponents tokens are created for once "you may" has been answered for each of them;
 *                           {@code null}, as a card has it, for every opponent other than the defending player
 * @param mayCreate          "for each other opponent, you may create": each token is a choice of its own
 * @param removeLegendary    "except it isn't legendary"
 * @param exileAtEndStep     whether the tokens are exiled at the beginning of the next end step
 * @param exileAtEndOfCombat whether the tokens are exiled at end of combat; each may then attack its opponent or a
 *                           planeswalker they control (myriad, CR 702.116a)
 */
public record CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect(
        PlayerSubject chosenOpponents, boolean mayCreate, boolean removeLegendary, boolean exileAtEndStep,
        boolean exileAtEndOfCombat)
        implements CardEffect {

    public CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect() {
        this(false);
    }

    public CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect(boolean exileAtEndOfCombat) {
        this(null, true, false, !exileAtEndOfCombat, exileAtEndOfCombat);
    }

    /** Creates the optional Myriad variant, which exiles its copies at end of combat. */
    public static CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect myriad() {
        return new CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect(true);
    }

    /** Creates the mandatory, nonlegendary variant used by Shredder, Shadow Master. */
    public static CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect mandatoryNonLegendary() {
        return new CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect(null, false, true, false, false);
    }

    /** These tokens, created for {@code opponents}, for each of whom "you may" was answered with yes. */
    public CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect chosenFor(PlayerSubject opponents) {
        return new CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect(
                opponents, false, removeLegendary, exileAtEndStep, exileAtEndOfCombat);
    }
}
