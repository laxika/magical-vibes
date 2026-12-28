package com.github.laxika.magicalvibes.networking.model;

/**
 * One alternative cost a card in hand can be cast for, as the client offers it: the player picks one and the cast
 * request names it by {@code id} ({@code BeginCastRequest.alternativeCostId}). The counts say what paying it takes:
 * life, energy, permanents to sacrifice, tap or return, cards from hand to exile, discard or reveal, graveyard
 * cards to exile as evidence, and a target for the Aura a bestowed spell is.
 *
 * @param id    the identity the cast request names
 * @param label a short name for the cost ("Blitz", "Evoke", …)
 * @param energyPayment         the energy it pays (Nissa, Worldsoul Speaker's); 0 for none
 * @param collectEvidenceAmount the total mana value of graveyard cards it exiles as evidence (Conspiracy Unraveler's);
 *                              0 for none
 * @param requiresTarget        whether the cast is a bestowed Aura spell, which targets a creature (CR 702.103b)
 */
public record AlternativeCostView(
        String id,
        String label,
        String manaCost,
        int lifePayment,
        int sacrificeCount,
        int tapCount,
        int returnCount,
        int exileHandCount,
        String exileHandLabel,
        boolean discardsHandCard,
        boolean revealsHandCard,
        int energyPayment,
        int collectEvidenceAmount,
        boolean requiresTarget
) {
}
