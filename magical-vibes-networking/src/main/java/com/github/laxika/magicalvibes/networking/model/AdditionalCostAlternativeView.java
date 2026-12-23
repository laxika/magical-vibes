package com.github.laxika.magicalvibes.networking.model;

import com.github.laxika.magicalvibes.model.CostKey;

import java.util.List;
import java.util.UUID;

/**
 * One way to pay a castable card's "[A] or [B]" additional cast cost ("sacrifice a creature or discard a card"), as the
 * client offers it when the player announces which alternative they pay (CR 601.2b). The client announces the chosen
 * alternative by keying a payment to {@code key}, which it echoes and never builds: naming the objects it picks from
 * those listed here, or nothing for the mana and the life alternatives. A request announcing none pays the mana
 * alternative.
 *
 * @param label                the option's text ("Sacrifice a creature", "Pay {3}")
 * @param payable              whether the player could pay it now (CR 118.3); an unpayable one is shown greyed out
 * @param permanentIds         the permanents that can pay a sacrifice, counters or tap alternative
 * @param handCardIndices      the hand indices of the cards a discard alternative can discard (never the spell)
 * @param graveyardCardIndices the graveyard indices of the cards a graveyard exile alternative can exile
 * @param count                how many permanents or cards the alternative takes; 0 for mana and life
 * @param manaCost             the mana a mana alternative adds to the spell's cost; null otherwise
 * @param key                  the key the payment announcing this alternative names
 */
public record AdditionalCostAlternativeView(Kind kind, String label, boolean payable, List<UUID> permanentIds,
                                            List<Integer> handCardIndices, List<Integer> graveyardCardIndices,
                                            int count, String manaCost, CostKey key) {

    /** What the client collects for an alternative. */
    public enum Kind {
        /** Nothing: a payment naming nothing announces it, and the mana is paid with the spell's cost. */
        PAY_MANA,
        /** Nothing: a payment naming nothing announces it. */
        PAY_LIFE,
        /** One hand card to discard. */
        DISCARD,
        /** One permanent to sacrifice. */
        SACRIFICE,
        /** One creature the counters are put on. */
        PUT_COUNTERS,
        /** The permanents tapped. */
        TAP,
        /** The graveyard cards exiled. */
        EXILE_FROM_GRAVEYARD,
        /** One hand card to reveal. */
        REVEAL
    }
}
