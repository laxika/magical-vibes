package com.github.laxika.magicalvibes.networking.model;

/**
 * One alternative cost a card in hand can be cast for, as the client offers it: the player picks one and the cast
 * request names it by {@code id} ({@code PlayCardRequest.alternativeCostId}). The counts say what the client must
 * collect for it: life, permanents to sacrifice, tap or return, and cards from hand to exile, discard or reveal.
 *
 * @param id    the identity the cast request names; {@code null} on a view of a card outside a game
 * @param label a short name for the cost ("Blitz", "Evoke", …); {@code null} outside a game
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
        boolean revealsHandCard
) {

    /** No alternative cost at all. */
    public static final AlternativeCostView NONE =
            new AlternativeCostView(null, null, null, 0, 0, 0, 0, 0, null, false, false);
}
