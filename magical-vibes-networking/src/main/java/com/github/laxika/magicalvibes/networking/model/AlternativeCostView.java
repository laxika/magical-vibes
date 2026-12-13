package com.github.laxika.magicalvibes.networking.model;

import java.util.List;

/**
 * One alternative cost a card in hand can be cast for, as the client offers it: the player picks one and the cast
 * request names it by {@code id} ({@code PlayCardRequest.alternativeCostId}). The counts say what the client must
 * collect for it: life, permanents to sacrifice, tap or return, and cards from hand to exile, discard or reveal.
 *
 * @param id    the identity the cast request names; {@code null} on a view of a card outside a game
 * @param label a short name for the cost ("Blitz", "Evoke", …); {@code null} outside a game
 * @param faces the faces the card can be cast as for this cost, 0 its front face and 1 a modal double-faced card's
 *              back face, as the cast request names the face; each face is judged alone (CR 712.8c). Empty outside a
 *              hand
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
        List<Integer> faces
) {

    /** No alternative cost at all. */
    public static final AlternativeCostView NONE =
            new AlternativeCostView(null, null, null, 0, 0, 0, 0, 0, null, false, false, List.of());

    /** This cost, offered for the card's faces {@code faces}. */
    public AlternativeCostView withFaces(List<Integer> faces) {
        return new AlternativeCostView(id, label, manaCost, lifePayment, sacrificeCount, tapCount, returnCount,
                exileHandCount, exileHandLabel, discardsHandCard, revealsHandCard, List.copyOf(faces));
    }
}
