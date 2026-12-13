package com.github.laxika.magicalvibes.networking.model;

import java.util.List;

/**
 * One alternative cost a card in hand can be cast for, as the client offers it: the player picks one and the cast
 * request names it by {@code id} ({@code PlayCardRequest.alternativeCostId}). The counts say what the client must
 * collect for it: life, energy, permanents to sacrifice, tap or return, cards from hand to exile, discard or reveal,
 * graveyard cards to exile as evidence, and a target for the Aura a bestowed spell is.
 *
 * @param id    the identity the cast request names; {@code null} on a view of a card outside a game
 * @param label a short name for the cost ("Blitz", "Evoke", …); {@code null} outside a game
 * @param faces the faces the card can be cast as for this cost, 0 its front face and 1 a modal double-faced card's
 *              back face, as the cast request names the face; each face is judged alone (CR 712.8c). Empty outside a
 *              hand
 * @param energyPayment         the energy it pays (Nissa, Worldsoul Speaker's); 0 for none
 * @param collectEvidenceAmount the total mana value of graveyard cards it exiles as evidence, which the cast request
 *                              carries in {@code exileGraveyardCardIndices} (Conspiracy Unraveler's); 0 for none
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
        List<Integer> faces,
        int energyPayment,
        int collectEvidenceAmount,
        boolean requiresTarget
) {

    /** No alternative cost at all. */
    public static final AlternativeCostView NONE =
            new AlternativeCostView(null, null, null, 0, 0, 0, 0, 0, null, false, false, List.of(), 0, 0, false);

    /** This cost, also paying {@code energyPayment}, collecting evidence and needing a target as given. */
    public AlternativeCostView withNonManaParts(int energyPayment, int collectEvidenceAmount, boolean requiresTarget) {
        return new AlternativeCostView(id, label, manaCost, lifePayment, sacrificeCount, tapCount, returnCount,
                exileHandCount, exileHandLabel, discardsHandCard, revealsHandCard, faces, energyPayment,
                collectEvidenceAmount, requiresTarget);
    }

    /** This cost, offered for the card's faces {@code faces}. */
    public AlternativeCostView withFaces(List<Integer> faces) {
        return new AlternativeCostView(id, label, manaCost, lifePayment, sacrificeCount, tapCount, returnCount,
                exileHandCount, exileHandLabel, discardsHandCard, revealsHandCard, List.copyOf(faces), energyPayment,
                collectEvidenceAmount, requiresTarget);
    }
}
