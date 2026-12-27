package com.github.laxika.magicalvibes.ai;

/** What came of activating the mana abilities planned for a payment. */
public enum PaymentResult {
    /** The mana pool pays the cost now. */
    PAID,
    /** A mana ability asks a question of its own: the payment is planned again once that is answered. */
    ASKED,
    /** The mana sources can't pay the cost. Nothing was tapped for it unless one gave less than it should have. */
    UNPAID
}
