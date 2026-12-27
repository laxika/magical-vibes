package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * "You may cast [a card]" during the resolution, from a graveyard or, for a free cast, from exile: the controller (or
 * the {@link #caster}) is offered the cast, for the card's mana cost or without paying it ({@link #withoutPayingManaCost}, an alternative cost, CR 118.9; additional
 * costs are still paid, CR 118.8). The cast is asked through {@code CastingPermissionService} before it begins
 * (CR 601.3, 608.2g).
 *
 * <p>Which card: with {@link #cards} set, the cards that subject names in a graveyard ("cast this card",
 * {@code Subjects.sourceCard()}; "cast it" of a discard trigger, {@code triggeringCards(filter)}; "cast target
 * [filter] card from your graveyard", {@code targetCard(filter, scope)}, which declares the target), each one
 * offered on its own with a "may" (several are offered as one choice: accepting one withdraws the others). Without
 * it, the controller chooses one card matching {@link #filter} in the graveyards of {@link #scope} as the effect
 * resolves. Either way the card must still match {@link #filter} and be in a graveyard of {@link #scope} when the
 * cast is accepted.
 *
 * <p>A card {@link #cards} names in exile, whoever owns it, is offered too, cast from exile: for a free cast
 * ({@link #withoutPayingItsManaCost}), which may be exiled instead of put into a graveyard
 * ({@link #exilingInsteadOfGraveyard}, Storm of Memories), for its mana cost with an "if you don't"
 * ({@link #ifNotCast}), or for life ({@link #payingLifeEqualToManaValue}), with none of the other graveyard riders
 * (Adventure, "if you do", any mana type). "Exile cards until you exile a nonland card. You may cast that card without paying its mana cost" is
 * {@code of(cardsThisWay(EXILE)).withoutPayingItsManaCost()}; Transcendent Dragon's "exile it instead …, then you
 * may cast it" is {@code cardsThisWay(COUNTER_SPELL)}; "you may cast the discarded card", {@code cardsThisWay(DISCARD)}.
 * A card it names still revealed in a library is offered the same way, cast from the library (CR 701.20b): "reveal cards
 * until you reveal a nonland card. You may cast that card without paying its mana cost" is
 * {@code RevealCardsFromTopUntilEffect} + {@code of(revealedThisWay(nonland)).withoutPayingItsManaCost()}, the cards
 * named there offered in one choice of one to cast (a subject naming cards in several libraries: the first one's), and
 * "put all revealed cards not cast this way on the bottom" a later step over {@code revealedThisWay()}, which names
 * those still in the library. A declined card stays where it is. "You may play that card" is {@link #play}: a land
 * named in a library or in exile is offered as the caster's land play.
 *
 * @param filter                        which cards may be cast
 * @param scope                         whose graveyards
 * @param exileInsteadOfGraveyardFilter the cast spells that are exiled instead of being put into a graveyard
 * @param allowAdventure                whether an adventurer card may be cast as its Adventure, judged by the
 *                                      Adventure's characteristics (CR 716.3a)
 * @param withoutPayingManaCost         whether the spell is cast without paying its mana cost
 * @param afterSuccessfulCastEffect     "if you do": resolved as part of this ability once the spell is cast
 * @param anyManaType                   mana of any type can be spent to cast the spell (Tinybones, Quistis Trepe)
 * @param cards                         the cards offered, or {@code null} for a choice among the matching cards
 * @param choiceGroupId                 engine-built: offers made together, of which only one may be cast
 * @param nextOffers                    engine-built: the next round of an "any number" choice, made as part of
 *                                      the resolving ability once this spell is cast, so the caster casts the spells
 *                                      in the order of their choice (CR 608.2g)
 * @param maxSpellManaValue             engine-built: "a spell with mana value N or less", the most the spell's mana
 *                                      value may be as it is cast, a split card judged by the half cast (CR 709.3a);
 *                                      {@code null} for no limit
 * @param caster                        who is offered the named cards ("that player may cast that card"); {@code null}
 *                                      for the controller
 * @param ifNotCastEffect               "if you don't": resolved as part of this ability when no named exiled card was
 *                                      cast for its mana cost ({@link #ifNotCast}); {@code null} for none
 * @param copies                        "copy each of those spells N times" ({@link #copyingEach}): how many copies of a
 *                                      spell cast from a graveyard this way are put on the stack once no other such
 *                                      cast is offered, so the copies come after every cast (CR 707.10); 0 for none
 * @param eachOffered                   whether each named card is offered with its own "may" ({@link #offeringEach}:
 *                                      "for each opponent, you may cast up to one target card"), instead of the
 *                                      named cards being one choice of which only one may be cast
 * @param landsPlayable                 "you may play that card" ({@link #play}): the first card the subject names in a
 *                                      library is offered, a land as its caster's land play (CR 305.2a), a nonland card
 *                                      as the cast
 * @param lifeEqualToManaValue          "by paying life equal to the spell's mana value rather than paying its mana
 *                                      cost" ({@link #payingLifeEqualToManaValue}): a card named in exile is offered
 *                                      for that life
 * @param alternativeGenericCost        "by paying {N} rather than paying its mana cost"
 *                                      ({@link #byPayingRatherThanManaCost}): the generic mana a named card is cast
 *                                      for, from a library, exile, a graveyard or a hand; {@code null} for none
 * @param filterJudgesSpell             whether {@link #filter} judges the spell a card named in exile is cast as, not
 *                                      the card ({@link #ifTheSpellMatchesFilter}: "if the spell's mana value is …")
 */
public record CastCardEffect(
        CardPredicate filter,
        GraveyardSearchScope scope,
        CardPredicate exileInsteadOfGraveyardFilter,
        boolean allowAdventure,
        boolean withoutPayingManaCost,
        CardEffect afterSuccessfulCastEffect,
        boolean anyManaType,
        CardSubject cards,
        UUID choiceGroupId,
        CardEffect nextOffers,
        Integer maxSpellManaValue,
        PlayerSubject caster,
        CardEffect ifNotCastEffect,
        int copies,
        boolean eachOffered,
        boolean landsPlayable,
        boolean lifeEqualToManaValue,
        Integer alternativeGenericCost,
        boolean filterJudgesSpell
) implements CardEffect {

    public CastCardEffect(
            CardPredicate filter,
            GraveyardSearchScope scope,
            CardPredicate exileInsteadOfGraveyardFilter,
            boolean allowAdventure,
            boolean withoutPayingManaCost,
            CardEffect afterSuccessfulCastEffect,
            boolean anyManaType,
            CardSubject cards,
            UUID choiceGroupId,
            CardEffect nextOffers,
            Integer maxSpellManaValue,
            PlayerSubject caster,
            CardEffect ifNotCastEffect,
            int copies,
            boolean eachOffered,
            boolean landsPlayable,
            boolean lifeEqualToManaValue,
            Integer alternativeGenericCost) {
        this(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure, withoutPayingManaCost,
                afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster,
                ifNotCastEffect, copies, eachOffered, landsPlayable, lifeEqualToManaValue, alternativeGenericCost,
                false);
    }

    public CastCardEffect(
            CardPredicate filter,
            GraveyardSearchScope scope,
            CardPredicate exileInsteadOfGraveyardFilter,
            boolean allowAdventure,
            boolean withoutPayingManaCost,
            CardEffect afterSuccessfulCastEffect,
            boolean anyManaType,
            CardSubject cards,
            UUID choiceGroupId,
            CardEffect nextOffers,
            Integer maxSpellManaValue,
            PlayerSubject caster,
            CardEffect ifNotCastEffect,
            int copies,
            boolean eachOffered,
            boolean landsPlayable,
            boolean lifeEqualToManaValue) {
        this(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure, withoutPayingManaCost,
                afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster,
                ifNotCastEffect, copies, eachOffered, landsPlayable, lifeEqualToManaValue, null);
    }

    public CastCardEffect(
            CardPredicate filter,
            GraveyardSearchScope scope,
            CardPredicate exileInsteadOfGraveyardFilter,
            boolean allowAdventure,
            boolean withoutPayingManaCost,
            CardEffect afterSuccessfulCastEffect,
            boolean anyManaType,
            CardSubject cards,
            UUID choiceGroupId,
            CardEffect nextOffers,
            Integer maxSpellManaValue,
            PlayerSubject caster,
            CardEffect ifNotCastEffect,
            int copies,
            boolean eachOffered,
            boolean landsPlayable) {
        this(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure, withoutPayingManaCost,
                afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster,
                ifNotCastEffect, copies, eachOffered, landsPlayable, false, null);
    }

    public CastCardEffect(
            CardPredicate filter,
            GraveyardSearchScope scope,
            CardPredicate exileInsteadOfGraveyardFilter,
            boolean allowAdventure,
            boolean withoutPayingManaCost,
            CardEffect afterSuccessfulCastEffect,
            boolean anyManaType,
            CardSubject cards,
            UUID choiceGroupId,
            CardEffect nextOffers,
            Integer maxSpellManaValue,
            PlayerSubject caster,
            CardEffect ifNotCastEffect,
            int copies,
            boolean eachOffered) {
        this(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure, withoutPayingManaCost,
                afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster,
                ifNotCastEffect, copies, eachOffered, false);
    }

    public CastCardEffect(
            CardPredicate filter,
            GraveyardSearchScope scope,
            CardPredicate exileInsteadOfGraveyardFilter,
            boolean allowAdventure,
            boolean withoutPayingManaCost,
            CardEffect afterSuccessfulCastEffect,
            boolean anyManaType,
            CardSubject cards,
            UUID choiceGroupId,
            CardEffect nextOffers,
            Integer maxSpellManaValue,
            PlayerSubject caster,
            CardEffect ifNotCastEffect) {
        this(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure, withoutPayingManaCost,
                afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster,
                ifNotCastEffect, 0, false);
    }

    public CastCardEffect(
            CardPredicate filter,
            GraveyardSearchScope scope,
            CardPredicate exileInsteadOfGraveyardFilter,
            boolean allowAdventure,
            boolean withoutPayingManaCost,
            CardEffect afterSuccessfulCastEffect,
            boolean anyManaType,
            CardSubject cards,
            UUID choiceGroupId,
            CardEffect nextOffers,
            Integer maxSpellManaValue,
            PlayerSubject caster) {
        this(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure, withoutPayingManaCost,
                afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster,
                null);
    }

    public CastCardEffect(
            CardPredicate filter,
            GraveyardSearchScope scope,
            CardPredicate exileInsteadOfGraveyardFilter,
            boolean allowAdventure,
            boolean withoutPayingManaCost,
            CardEffect afterSuccessfulCastEffect,
            boolean anyManaType) {
        this(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure, withoutPayingManaCost,
                afterSuccessfulCastEffect, anyManaType, null, null, null, null, null);
    }

    public CastCardEffect(
            CardPredicate filter,
            GraveyardSearchScope scope,
            CardPredicate exileInsteadOfGraveyardFilter,
            boolean allowAdventure,
            boolean withoutPayingManaCost,
            CardEffect afterSuccessfulCastEffect) {
        this(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure, withoutPayingManaCost,
                afterSuccessfulCastEffect, false);
    }

    public CastCardEffect(
            CardPredicate filter,
            GraveyardSearchScope scope,
            CardPredicate exileInsteadOfGraveyardFilter,
            boolean allowAdventure) {
        this(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure, false, null);
    }

    public CastCardEffect(
            CardPredicate filter,
            GraveyardSearchScope scope,
            CardPredicate exileInsteadOfGraveyardFilter,
            boolean allowAdventure,
            boolean withoutPayingManaCost) {
        this(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure, withoutPayingManaCost, null);
    }

    public CastCardEffect {
        Objects.requireNonNull(filter, "filter");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(exileInsteadOfGraveyardFilter, "exileInsteadOfGraveyardFilter");
        if (caster != null && (cards == null || caster.declaresTarget())) {
            throw new IllegalArgumentException("The caster is named for a card subject, without a target: " + caster);
        }
        if (copies < 0) {
            throw new IllegalArgumentException("Negative copy count: " + copies);
        }
        if (landsPlayable && (cards == null || ifNotCastEffect != null || eachOffered)) {
            throw new IllegalArgumentException("\"Play that card\" names its cards, without \"if you don't\" or"
                    + " offering each");
        }
        if (lifeEqualToManaValue && (cards == null || withoutPayingManaCost || landsPlayable || ifNotCastEffect != null
                || eachOffered)) {
            throw new IllegalArgumentException("Paying life rather than the mana cost is read for named exiled cards,"
                    + " without a free cast, \"play\", \"if you don't\" or offering each");
        }
        if (alternativeGenericCost != null && (alternativeGenericCost < 0 || cards == null || withoutPayingManaCost
                || lifeEqualToManaValue || landsPlayable || ifNotCastEffect != null || eachOffered || copies > 0)) {
            throw new IllegalArgumentException("Paying generic mana rather than the mana cost is read for named cards,"
                    + " without a free cast, life, \"play\", \"if you don't\", offering each or copies");
        }
        if (filterJudgesSpell && cards == null) {
            throw new IllegalArgumentException("The spell is judged for named cards");
        }
        if (ifNotCastEffect != null && (cards == null || withoutPayingManaCost || allowAdventure || anyManaType
                || afterSuccessfulCastEffect != null || caster != null || choiceGroupId != null
                || !(exileInsteadOfGraveyardFilter instanceof CardAnyOfPredicate none && none.predicates().isEmpty()))) {
            throw new IllegalArgumentException("\"If you don't\" is read for a cast of named exiled cards for their"
                    + " mana cost, without other riders");
        }
    }

    /**
     * "You may cast {@code cards} [from your graveyard]", for its mana cost, as itself (not as an Adventure), put into a
     * graveyard as usual; a card the resolution exiled ({@code cardsThisWay(EXILE)}, "exile that card. You may cast the
     * exiled card") is offered from there, any other card named in exile only once {@link #withoutPayingItsManaCost}
     * makes the cast free. A land card is never offered (it is played, not cast). A target subject's scope is the graveyards the card
     * may be in.
     */
    public static CastCardEffect of(CardSubject cards) {
        Objects.requireNonNull(cards, "cards");
        GraveyardSearchScope scope = cards instanceof CardSubject.TargetCard target
                ? target.scope() : GraveyardSearchScope.ALL_GRAVEYARDS;
        return new CastCardEffect(new CardNotPredicate(new CardTypePredicate(CardType.LAND)), scope,
                new CardAnyOfPredicate(List.of()), false, false, null, false, cards, null, null, null, null);
    }

    /**
     * "You may cast {@code cards} [that match {@code filter}]": as {@link #of(CardSubject)}, only the nonland cards
     * that match {@code filter} offered. The filter is bound as the step resolves
     * ({@code SubjectResolutionService.bindResolutionFilter}, {@code AmountEvaluationService.bindAmounts}): "a card
     * that shares a card type with it" (Possibility Storm), "mana value less than or equal to the life you gained this
     * turn" (Bre of Clan Stoutarm).
     */
    public static CastCardEffect of(CardSubject cards, CardPredicate filter) {
        CastCardEffect any = of(cards);
        return new CastCardEffect(
                new CardAllOfPredicate(List.of(any.filter, Objects.requireNonNull(filter, "filter"))), any.scope,
                any.exileInsteadOfGraveyardFilter, false, false, null, false, cards, null, null, null, null);
    }

    /**
     * "You may play {@code cards} [without paying its mana cost]" (Djinn of Wishes, Quicksilver Sea): the first card the
     * subject names still in a library or in exile is offered (each of them with {@link #offeringEach}: "you may play
     * them"), from that zone and during the resolution (CR 608.2g). A
     * land is played as the caster's land play, so it is offered only on the caster's turn with a land play left
     * (CR 305.2a, 305.3; the main phase and empty stack a land play from a hand needs don't apply), and it counts
     * toward the lands they play this turn. A nonland library card is cast as {@link #of(CardSubject)} casts a library
     * card, so only with {@link #withoutPayingItsManaCost}; a nonland exiled card is cast for its mana cost, or free with
     * {@link #withoutPayingItsManaCost} ("exile a permanent card from your graveyard: you may play it",
     * {@code play(Subjects.exiledAsCost())}). A card that isn't played stays where it is and can't be played later: "if
     * you don't, exile it" is a later step over {@code Subjects.revealedThisWay()}, which names it only while it is
     * still in the library.
     */
    public static CastCardEffect play(CardSubject cards) {
        Objects.requireNonNull(cards, "cards");
        return new CastCardEffect(new CardTruePredicate(), GraveyardSearchScope.ALL_GRAVEYARDS,
                new CardAnyOfPredicate(List.of()), false, false, null, false, cards, null, null, null, null, null, 0,
                false, true);
    }

    /**
     * "That player may cast that card": the first player {@code caster} names is offered the cast and casts it
     * (CR 608.2g), instead of the controller. "Each player may cast the card they exiled" offers each player in turn
     * (CR 101.4; Guff Rewrites History): {@code RepeatEffect.forEachPlayer(ownersOf(cards),
     * of(ownedBy(cards, triggeringPlayer())).castBy(triggeringPlayer()))}.
     */
    public CastCardEffect castBy(PlayerSubject caster) {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers,
                maxSpellManaValue, Objects.requireNonNull(caster, "caster"), ifNotCastEffect, copies, eachOffered, landsPlayable,
                lifeEqualToManaValue, alternativeGenericCost, filterJudgesSpell);
    }

    /** Engine-built: this offer judged by {@code boundFilter}, the filter as the step resolved (CR 608.2h). */
    public CastCardEffect withFilter(CardPredicate boundFilter) {
        return new CastCardEffect(Objects.requireNonNull(boundFilter, "boundFilter"), scope,
                exileInsteadOfGraveyardFilter, allowAdventure, withoutPayingManaCost, afterSuccessfulCastEffect,
                anyManaType, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster, ifNotCastEffect, copies, eachOffered, landsPlayable,
                lifeEqualToManaValue, alternativeGenericCost, filterJudgesSpell);
    }

    /** "… without paying its mana cost." */
    public CastCardEffect withoutPayingItsManaCost() {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure, true,
                afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster, ifNotCastEffect, copies, eachOffered, landsPlayable,
                lifeEqualToManaValue, alternativeGenericCost, filterJudgesSpell);
    }

    /** "… and mana of any type can be spent to cast that spell." */
    public CastCardEffect spendingManaOfAnyType() {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, true, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster, ifNotCastEffect, copies, eachOffered, landsPlayable,
                lifeEqualToManaValue, alternativeGenericCost, filterJudgesSpell);
    }

    /**
     * "If that spell would be put into your graveyard, exile it instead" (CR 614.1a): for a card cast from a graveyard,
     * and for one named in exile cast without paying its mana cost.
     */
    public CastCardEffect exilingInsteadOfGraveyard() {
        return new CastCardEffect(filter, scope, new CardTruePredicate(), allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster, ifNotCastEffect, copies, eachOffered, landsPlayable,
                lifeEqualToManaValue, alternativeGenericCost, filterJudgesSpell);
    }

    /**
     * "You may cast that card by paying life equal to the spell's mana value rather than paying its mana cost" (Bismuth
     * Mindrender): the first nonland card {@link #cards} names in exile that matches {@link #filter} is offered, cast
     * during the resolution (CR 608.2g) for life instead of its mana cost, an alternative cost (CR 118.9; its additional
     * costs are still paid, CR 118.8), which can be paid only with the life it needs (CR 119.4). A declined card stays in exile; it can't be cast later.
     */
    public CastCardEffect payingLifeEqualToManaValue() {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers,
                maxSpellManaValue, caster, ifNotCastEffect, copies, eachOffered, landsPlayable, true, alternativeGenericCost, filterJudgesSpell);
    }

    /**
     * "You may cast it by paying {@code {N}} rather than paying its mana cost" (Jadzi, Oracle of Arcavios): a nonland
     * card {@link #cards} names still revealed in a library, in exile, in a graveyard or in a hand is offered as that
     * zone's card is offered for a free cast, and cast with {@code {N}} as an alternative cost (CR 118.9): its total cost
     * is {@code {N}} plus its additional costs and cost increases, less its cost reductions (CR 601.2f, 118.9d), the mana
     * paid from the pool or while a question lets the caster activate mana abilities (CR 601.2g); a split card's half is
     * judged alone (CR 709.3a), and a spell with {X} is cast with X = 0 (CR 107.3b). A library card whose total cost
     * can't be paid isn't offered; one not cast stays where it is.
     */
    public CastCardEffect byPayingRatherThanManaCost(int genericMana) {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers,
                maxSpellManaValue, caster, ifNotCastEffect, copies, eachOffered, landsPlayable, lifeEqualToManaValue,
                genericMana, filterJudgesSpell);
    }

    /**
     * "You may cast that card … if the spell's mana value is 8 or less" (Breaching Dragonstorm, Solstice Revelations):
     * {@link #filter} judges the spell a card named in exile would be cast as, not the card, so the card is offered
     * when one face or split half it may be cast as matches, and only such a face or half is cast, each judged by its
     * own characteristics (CR 601.3e, 709.3a, 712.8c, 716.3a). Without it, a card the filter admits ("if it's an
     * instant or sorcery card", Hidetsugu and Kairi) is cast as any of its spells.
     */
    public CastCardEffect ifTheSpellMatchesFilter() {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers,
                maxSpellManaValue, caster, ifNotCastEffect, copies, eachOffered, landsPlayable, lifeEqualToManaValue,
                alternativeGenericCost, true);
    }

    /** An adventurer card may also be cast as its Adventure (CR 716.3a). */
    public CastCardEffect allowingAdventure() {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, true,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster, ifNotCastEffect, copies, eachOffered, landsPlayable,
                lifeEqualToManaValue, alternativeGenericCost, filterJudgesSpell);
    }

    /** "If you do, {@code effect}": resolved as part of this ability once the spell is cast. */
    public CastCardEffect ifCast(CardEffect effect) {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, Objects.requireNonNull(effect, "effect"), anyManaType, cards, choiceGroupId,
                nextOffers, maxSpellManaValue, caster, ifNotCastEffect, copies, eachOffered, landsPlayable,
                lifeEqualToManaValue, alternativeGenericCost, filterJudgesSpell);
    }

    /**
     * "Exile [a card]. You may cast it. If you don't, {@code effect}" (Chandra, Torch of Defiance; Vaan, Street Thief):
     * the cards {@link #cards} names in exile are offered for their mana cost (the caster pays the spell's costs, CR
     * 601.2h, casting it during the resolution, CR 608.2g), and {@code effect} resolves next as part of this ability when
     * no card was cast: none was named or castable (a land can't be cast, CR 305.9), the cast was declined, or it
     * couldn't be finished (no legal target, a cost that couldn't be paid). One card is offered, the first one the
     * subject names in exile that {@link #filter} admits as a nonland card or by its Adventure's characteristics; an
     * adventurer card may be cast as its Adventure, a land card's included (CR 716.3a), the caster choosing when both
     * faces can be cast (CR 716.3). A named card elsewhere than exile is not offered.
     */
    public CastCardEffect ifNotCast(CardEffect effect) {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers,
                maxSpellManaValue, caster, Objects.requireNonNull(effect, "effect"), copies, eachOffered, landsPlayable,
                lifeEqualToManaValue, alternativeGenericCost, filterJudgesSpell);
    }

    /**
     * "If X is 10 or more, copy each of those spells twice" (Finale of Promise): each spell cast from a graveyard this
     * way is copied {@code copies} times, its controller may choose new targets for the copies (CR 707.10c); the
     * copies are put on the stack once no further cast with copies is offered, after every spell is cast.
     */
    public CastCardEffect copyingEach(int copies) {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers,
                maxSpellManaValue, caster, ifNotCastEffect, copies, eachOffered, landsPlayable,
                lifeEqualToManaValue, alternativeGenericCost, filterJudgesSpell);
    }

    /**
     * "For each opponent, you may cast up to one target [card] from that player's graveyard" (Diluvian Primordial):
     * every card {@link #cards} names is offered on its own, each cast or declined, in the order the caster answers.
     */
    public CastCardEffect offeringEach() {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers,
                maxSpellManaValue, caster, ifNotCastEffect, copies, true, landsPlayable, lifeEqualToManaValue, alternativeGenericCost, filterJudgesSpell);
    }

    /** Engine-built: this offer one of {@code groupId}'s, of which accepting one withdraws the others. */
    public CastCardEffect inChoiceGroup(UUID groupId) {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, groupId, nextOffers, maxSpellManaValue, caster, ifNotCastEffect, copies, eachOffered, landsPlayable,
                lifeEqualToManaValue, alternativeGenericCost, filterJudgesSpell);
    }

    /**
     * Engine-built: this offer cast only as a spell with mana value {@code limit} or less, a split card's half judged
     * alone (CR 709.3a).
     */
    public CastCardEffect castingSpellWithManaValueAtMost(int limit) {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers, limit, caster, ifNotCastEffect, copies, eachOffered, landsPlayable,
                lifeEqualToManaValue, alternativeGenericCost, filterJudgesSpell);
    }

    /** Engine-built: this offer followed, once its spell is cast, by {@code offers} (CR 608.2g). */
    public CastCardEffect thenOffering(CardEffect offers) {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, offers, maxSpellManaValue, caster, ifNotCastEffect, copies, eachOffered, landsPlayable,
                lifeEqualToManaValue, alternativeGenericCost, filterJudgesSpell);
    }

    @Override
    public TargetSpec targetSpec() {
        return cards == null ? TargetSpec.NONE : cards.targetSpec();
    }
}
