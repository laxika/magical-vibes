package com.github.laxika.magicalvibes.model.effect;

/**
 * "Copy the exiled card. You may cast the copy [without paying its mana cost]": copies cards in exile and offers the
 * controller a may-choice to cast each copy. The card itself stays exiled; a copy that is declined, or that can't be
 * cast, ceases to exist (CR 707.10a).
 *
 * <p>With no {@code cards} subject it copies the source's imprinted card and every other card exiled with the source
 * (Elite Arcanist, Isochron Scepter): a stack entry with a linked exiled card copies that one card (the registration of
 * a delayed ability a spell registers, Surge to Victory, records the card the spell exiled, so the ability keeps
 * copying it even when the same spell is cast again and exiles another card). {@code copyOtherExiledCard} is
 * Spellweaver Helix's "you may copy the other": every card exiled with the source but the first one with the same name
 * as the stack entry's triggering spell, read as the ability resolves (the live spell, else as it last existed on the
 * stack), and nothing when no exiled card has that name. An accepted copy of this form is cast for free through the
 * free-cast queue.
 *
 * <p>With a {@code cards} subject it copies the cards the subject names in exile, in a graveyard or in a hand
 * ({@code of(cardsThisWay(EXILE))}: "exile target instant or sorcery card from your graveyard. Copy it. You may cast
 * the copy"; {@code of(cardsThisWay(CHOOSE))} after a choice from a revealed hand; {@code of(triggeringCardsInHand())}:
 * "copy that card" of a card revealed as it was drawn; {@code of(enchantedCard())}: "copy the enchanted instant
 * card"), a card that has left that zone as it last existed there (CR 608.2h). Each copy is created in the zone its
 * card is in, or was in, and cast from there (CR 707.12): a "cast from your hand" or "from a graveyard" condition, a
 * zone's casting prohibition and a zone's cost changes judge that zone. An accepted copy is cast as
 * part of the resolution with this effect's cast options: {@code withoutPayingManaCost} (else its costs are paid, X
 * announced as normal), {@code lifeLossOnCast} ("you may cast the copy. If you do, you lose 2 life", Kaervek) and
 * {@code afterSuccessfulCastEffect} ("if you do, convert Soundwave"). Engine handlers that copy exiled cards park this
 * form with a subject naming them (a cipher card encoded on a creature: {@code exiledCards(CardIdSetPredicate)}).
 *
 * <p>{@code castsAtMost} ("you may cast up to three of the copies", "any number of the copies without paying their
 * mana costs"): instead of a "may" per copy, the copies of the named spell cards are offered in one choice of at most
 * that many, which also orders the casts (CR 608.2g); the unchosen copies cease to exist (CR 707.10a). Free casts
 * only. 0 is a "may" per copy.
 *
 * <p>{@code castIfAble} ("copy those cards. Cast the copies if able without paying their mana costs", Spelltwine): every
 * copy of a spell card is cast, none declined; with copies of more than one name the caster first chooses the order
 * of the casts (CR 608.2g). A copy that can't be cast, one with no legal target, ceases to exist (CR 707.10a). Free
 * casts only.
 *
 * <p>{@code alternativeManaCost} ("you may cast the copy by paying {1} rather than paying its mana cost") is the
 * mana cost the caster pays for a copy of a card subject instead of its own (CR 118.9); {@code null} for its own.
 *
 * <p>{@code castCostReduction} ("that copy costs {2} less to cast", God-Eternal Kefnet) is taken off the total cost of
 * each copy cast (CR 601.2f), after its cost increases; 0 for none.
 *
 * <p>{@code maxTotalManaValue} ("you may cast any number of spells with total mana value 6 or less from among the
 * copies", Uldaros Theorix) limits the choice among the copies: the spells cast count with their own mana values (a
 * split card's cast half, an adventurer's cast face; CR 709.3a, 716.3a), together at most this; {@code null} for no
 * limit. Only with {@code castsAtMost}.
 *
 * <p>{@code caster} is who copies the cards and may cast the copies: "that player copies each instant or sorcery card
 * exiled with this enchantment" names the player a spell-cast trigger was about (Eye of the Storm,
 * {@code Subjects.triggeringPlayer()}); {@code null} for the controller.
 */
public record CopyImprintedCardAndMayCastCopyEffect(boolean requiresImprintedXCost,
                                                     boolean copyOtherExiledCard,
                                                     CardSubject cards,
                                                     boolean withoutPayingManaCost,
                                                     int lifeLossOnCast,
                                                     CardEffect afterSuccessfulCastEffect,
                                                     int castsAtMost,
                                                     boolean castIfAble,
                                                     PlayerSubject caster,
                                                     String alternativeManaCost,
                                                     int castCostReduction,
                                                     Integer maxTotalManaValue)
        implements ImprintedCardXCostEffect {

    public CopyImprintedCardAndMayCastCopyEffect {
        if (castsAtMost < 0) {
            throw new IllegalArgumentException("castsAtMost must not be negative: " + castsAtMost);
        }
        if (castsAtMost > 0 && (cards == null || !withoutPayingManaCost || lifeLossOnCast != 0
                || afterSuccessfulCastEffect != null)) {
            throw new IllegalArgumentException("A choice among the copies casts free copies of a card subject only");
        }
        if (cards == null && (!withoutPayingManaCost || lifeLossOnCast != 0 || afterSuccessfulCastEffect != null)) {
            throw new IllegalArgumentException("Cast options need a card subject");
        }
        if (cards != null && (requiresImprintedXCost || copyOtherExiledCard)) {
            throw new IllegalArgumentException("A card subject copies no imprinted card");
        }
        if (cards != null && cards.declaresTarget()) {
            throw new IllegalArgumentException("The copy step declares no target: " + cards);
        }
        if (castIfAble && (cards == null || !withoutPayingManaCost || lifeLossOnCast != 0
                || afterSuccessfulCastEffect != null || castsAtMost != 0)) {
            throw new IllegalArgumentException("Casting the copies if able casts free copies of a card subject only");
        }
        if (caster != null && (cards == null || caster.declaresTarget())) {
            throw new IllegalArgumentException("Another caster copies a card subject and declares no target: " + caster);
        }
        if (alternativeManaCost != null && (cards == null || withoutPayingManaCost || alternativeManaCost.isBlank())) {
            throw new IllegalArgumentException("An alternative mana cost is paid for a copy of a card subject cast "
                    + "paying its costs: " + alternativeManaCost);
        }
        if (castCostReduction < 0 || castCostReduction > 0 && cards == null) {
            throw new IllegalArgumentException("A cost reduction is a non-negative amount off a copy of a card "
                    + "subject: " + castCostReduction);
        }
        if (maxTotalManaValue != null && (maxTotalManaValue < 0 || castsAtMost == 0)) {
            throw new IllegalArgumentException("A total mana value limit is a non-negative limit of a choice among "
                    + "the copies: " + maxTotalManaValue);
        }
    }

    public CopyImprintedCardAndMayCastCopyEffect(boolean requiresImprintedXCost, boolean copyOtherExiledCard,
                                                 CardSubject cards, boolean withoutPayingManaCost,
                                                 int lifeLossOnCast, CardEffect afterSuccessfulCastEffect,
                                                 int castsAtMost, boolean castIfAble, PlayerSubject caster,
                                                 String alternativeManaCost, int castCostReduction) {
        this(requiresImprintedXCost, copyOtherExiledCard, cards, withoutPayingManaCost, lifeLossOnCast,
                afterSuccessfulCastEffect, castsAtMost, castIfAble, caster, alternativeManaCost, castCostReduction,
                null);
    }

    public CopyImprintedCardAndMayCastCopyEffect(boolean requiresImprintedXCost, boolean copyOtherExiledCard,
                                                 CardSubject cards, boolean withoutPayingManaCost,
                                                 int lifeLossOnCast, CardEffect afterSuccessfulCastEffect,
                                                 int castsAtMost, boolean castIfAble, PlayerSubject caster,
                                                 String alternativeManaCost) {
        this(requiresImprintedXCost, copyOtherExiledCard, cards, withoutPayingManaCost, lifeLossOnCast,
                afterSuccessfulCastEffect, castsAtMost, castIfAble, caster, alternativeManaCost, 0);
    }

    public CopyImprintedCardAndMayCastCopyEffect(boolean requiresImprintedXCost, boolean copyOtherExiledCard,
                                                 CardSubject cards, boolean withoutPayingManaCost,
                                                 int lifeLossOnCast, CardEffect afterSuccessfulCastEffect,
                                                 int castsAtMost, boolean castIfAble, PlayerSubject caster) {
        this(requiresImprintedXCost, copyOtherExiledCard, cards, withoutPayingManaCost, lifeLossOnCast,
                afterSuccessfulCastEffect, castsAtMost, castIfAble, caster, null);
    }

    public CopyImprintedCardAndMayCastCopyEffect(boolean requiresImprintedXCost, boolean copyOtherExiledCard,
                                                 CardSubject cards, boolean withoutPayingManaCost,
                                                 int lifeLossOnCast, CardEffect afterSuccessfulCastEffect,
                                                 int castsAtMost) {
        this(requiresImprintedXCost, copyOtherExiledCard, cards, withoutPayingManaCost, lifeLossOnCast,
                afterSuccessfulCastEffect, castsAtMost, false, null);
    }

    public CopyImprintedCardAndMayCastCopyEffect() {
        this(true, false);
    }

    public CopyImprintedCardAndMayCastCopyEffect(boolean requiresImprintedXCost) {
        this(requiresImprintedXCost, false);
    }

    public CopyImprintedCardAndMayCastCopyEffect(boolean requiresImprintedXCost, boolean copyOtherExiledCard) {
        this(requiresImprintedXCost, copyOtherExiledCard, null, true, 0, null, 0);
    }

    /** "You may copy the other" exiled card than the one with the triggering spell's name (Spellweaver Helix). */
    public static CopyImprintedCardAndMayCastCopyEffect otherExiledCard() {
        return new CopyImprintedCardAndMayCastCopyEffect(false, true);
    }

    /**
     * "Copy it. You may cast the copy without paying its mana cost" over the cards {@code cards} names in exile, usually
     * {@code Subjects.cardsThisWay(StepKind.EXILE)} after the exile step.
     */
    public static CopyImprintedCardAndMayCastCopyEffect of(CardSubject cards) {
        return new CopyImprintedCardAndMayCastCopyEffect(false, false, cards, true, 0, null, 0);
    }

    /** "You may cast the copy" paying its costs ("You still pay its costs", Nashi). */
    public CopyImprintedCardAndMayCastCopyEffect payingItsCosts() {
        return new CopyImprintedCardAndMayCastCopyEffect(requiresImprintedXCost, copyOtherExiledCard, cards, false,
                lifeLossOnCast, afterSuccessfulCastEffect, castsAtMost, castIfAble,
                caster, alternativeManaCost, castCostReduction, maxTotalManaValue);
    }

    /**
     * "You may cast the copy by paying {@code manaCost} rather than paying its mana cost": an alternative cost
     * (CR 118.9) the caster pays for the copy, its other costs still paid (Blue Mage's Cane's {3}).
     */
    public CopyImprintedCardAndMayCastCopyEffect payingInsteadOfManaCost(String manaCost) {
        return new CopyImprintedCardAndMayCastCopyEffect(requiresImprintedXCost, copyOtherExiledCard, cards, false,
                lifeLossOnCast, afterSuccessfulCastEffect, castsAtMost, castIfAble, caster, manaCost,
                castCostReduction, maxTotalManaValue);
    }

    /** "If you do, you lose {@code amount} life" after casting a copy (Kaervek). */
    public CopyImprintedCardAndMayCastCopyEffect losingLifeOnCast(int amount) {
        return new CopyImprintedCardAndMayCastCopyEffect(requiresImprintedXCost, copyOtherExiledCard, cards,
                withoutPayingManaCost, amount, afterSuccessfulCastEffect, castsAtMost, castIfAble,
                caster, alternativeManaCost, castCostReduction, maxTotalManaValue);
    }

    /** "If you do, [effect]" after casting a copy (Soundwave's "convert Soundwave"). */
    public CopyImprintedCardAndMayCastCopyEffect ifCastThen(CardEffect effect) {
        return new CopyImprintedCardAndMayCastCopyEffect(requiresImprintedXCost, copyOtherExiledCard, cards,
                withoutPayingManaCost, lifeLossOnCast, effect, castsAtMost, castIfAble,
                caster, alternativeManaCost, castCostReduction, maxTotalManaValue);
    }

    /** "You may cast up to {@code count} of the copies without paying their mana costs" (Baron Helmut Zemo). */
    public CopyImprintedCardAndMayCastCopyEffect castingUpTo(int count) {
        if (count <= 0) {
            throw new IllegalArgumentException("count must be positive: " + count);
        }
        return new CopyImprintedCardAndMayCastCopyEffect(requiresImprintedXCost, copyOtherExiledCard, cards,
                withoutPayingManaCost, lifeLossOnCast, afterSuccessfulCastEffect, count, castIfAble,
                caster, alternativeManaCost, castCostReduction, maxTotalManaValue);
    }

    /** "You may cast any number of the copies without paying their mana costs" (Arcane Bombardment). */
    public CopyImprintedCardAndMayCastCopyEffect castingAnyNumber() {
        return castingUpTo(Integer.MAX_VALUE);
    }

    /**
     * "You may cast any number of spells with total mana value {@code total} or less from among the copies" (Uldaros
     * Theorix): the choice among the copies spends at most {@code total} mana value. Follows {@code castingUpTo} /
     * {@code castingAnyNumber}.
     */
    public CopyImprintedCardAndMayCastCopyEffect withTotalManaValueAtMost(int total) {
        return new CopyImprintedCardAndMayCastCopyEffect(requiresImprintedXCost, copyOtherExiledCard, cards,
                withoutPayingManaCost, lifeLossOnCast, afterSuccessfulCastEffect, castsAtMost, castIfAble,
                caster, alternativeManaCost, castCostReduction, total);
    }

    /** "Cast the copies if able without paying their mana costs", in the order the caster chooses (Spelltwine). */
    public CopyImprintedCardAndMayCastCopyEffect castingIfAble() {
        return new CopyImprintedCardAndMayCastCopyEffect(requiresImprintedXCost, copyOtherExiledCard, cards,
                withoutPayingManaCost, lifeLossOnCast, afterSuccessfulCastEffect, castsAtMost, true,
                caster, alternativeManaCost, castCostReduction, maxTotalManaValue);
    }

    /**
     * "That player copies ... and may cast the copies": the player {@code player} names makes the copies and casts them
     * (Eye of the Storm's {@code Subjects.triggeringPlayer()}).
     */
    public CopyImprintedCardAndMayCastCopyEffect castBy(PlayerSubject player) {
        return new CopyImprintedCardAndMayCastCopyEffect(requiresImprintedXCost, copyOtherExiledCard, cards,
                withoutPayingManaCost, lifeLossOnCast, afterSuccessfulCastEffect, castsAtMost, castIfAble,
                player, alternativeManaCost, castCostReduction, maxTotalManaValue);
    }

    /** "That copy costs {@code amount} less to cast" (God-Eternal Kefnet's {2}). */
    public CopyImprintedCardAndMayCastCopyEffect costingLess(int amount) {
        return new CopyImprintedCardAndMayCastCopyEffect(requiresImprintedXCost, copyOtherExiledCard, cards,
                withoutPayingManaCost, lifeLossOnCast, afterSuccessfulCastEffect, castsAtMost, castIfAble,
                caster, alternativeManaCost, amount, maxTotalManaValue);
    }

    @Override
    public boolean requiresImprintedXCost() {
        return requiresImprintedXCost;
    }
}
