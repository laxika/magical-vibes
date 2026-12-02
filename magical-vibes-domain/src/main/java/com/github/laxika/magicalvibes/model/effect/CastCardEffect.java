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
 * ({@link #withoutPayingItsManaCost}), or for its mana cost with an "if you don't" ({@link #ifNotCast}), with none of
 * the graveyard riders (Adventure, exile instead, "if you do", any
 * mana type). "Exile cards until you exile a nonland card. You may cast that card without paying its mana cost" is
 * {@code of(cardsThisWay(EXILE)).withoutPayingItsManaCost()}; Transcendent Dragon's "exile it instead …, then you
 * may cast it" is {@code cardsThisWay(COUNTER_SPELL)}; "you may cast the discarded card", {@code cardsThisWay(DISCARD)}.
 * A card it names still revealed in a library is offered the same way, cast from the library (CR 701.20b): "reveal cards
 * until you reveal a nonland card. You may cast that card without paying its mana cost" is
 * {@code RevealCardsFromTopUntilEffect} + {@code of(revealedThisWay(nonland)).withoutPayingItsManaCost()}, the cards
 * named there offered in one choice of one to cast (a subject naming cards in several libraries: the first one's), and
 * "put all revealed cards not cast this way on the bottom" a later step over {@code revealedThisWay()}, which names
 * those still in the library. A declined card stays where it is.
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
 *                                      the resolving ability once this cast begins, so the caster casts the spells
 *                                      in the order of their choice (CR 608.2g)
 * @param maxSpellManaValue             engine-built: "a spell with mana value N or less", the most the spell's mana
 *                                      value may be as it is cast, a split card judged by the half cast (CR 709.3a);
 *                                      {@code null} for no limit
 * @param caster                        who is offered the named cards ("that player may cast that card"); {@code null}
 *                                      for the controller
 * @param ifNotCastEffect               "if you don't": resolved as part of this ability when no named exiled card was
 *                                      cast for its mana cost ({@link #ifNotCast}); {@code null} for none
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
        CardEffect ifNotCastEffect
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
        if (ifNotCastEffect != null && (cards == null || withoutPayingManaCost || allowAdventure || anyManaType
                || afterSuccessfulCastEffect != null || caster != null || choiceGroupId != null
                || !(exileInsteadOfGraveyardFilter instanceof CardAnyOfPredicate none && none.predicates().isEmpty()))) {
            throw new IllegalArgumentException("\"If you don't\" is read for a cast of named exiled cards for their"
                    + " mana cost, without other riders");
        }
    }

    /**
     * "You may cast {@code cards} [from your graveyard]", for its mana cost, as itself (not as an Adventure), put into a
     * graveyard as usual; a card named in exile is offered only once {@link #withoutPayingItsManaCost} makes the cast
     * free. A land card is never offered (it is played, not cast). A target subject's scope is the graveyards the card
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
     * "That player may cast that card": the first player {@code caster} names is offered the cast and casts it
     * (CR 608.2g), instead of the controller.
     */
    public CastCardEffect castBy(PlayerSubject caster) {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers,
                maxSpellManaValue, Objects.requireNonNull(caster, "caster"), ifNotCastEffect);
    }

    /** Engine-built: this offer judged by {@code boundFilter}, the filter as the step resolved (CR 608.2h). */
    public CastCardEffect withFilter(CardPredicate boundFilter) {
        return new CastCardEffect(Objects.requireNonNull(boundFilter, "boundFilter"), scope,
                exileInsteadOfGraveyardFilter, allowAdventure, withoutPayingManaCost, afterSuccessfulCastEffect,
                anyManaType, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster, ifNotCastEffect);
    }

    /** "… without paying its mana cost." */
    public CastCardEffect withoutPayingItsManaCost() {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure, true,
                afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster, ifNotCastEffect);
    }

    /** "… and mana of any type can be spent to cast that spell." */
    public CastCardEffect spendingManaOfAnyType() {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, true, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster, ifNotCastEffect);
    }

    /** "If that spell would be put into your graveyard, exile it instead." */
    public CastCardEffect exilingInsteadOfGraveyard() {
        return new CastCardEffect(filter, scope, new CardTruePredicate(), allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster, ifNotCastEffect);
    }

    /** An adventurer card may also be cast as its Adventure (CR 716.3a). */
    public CastCardEffect allowingAdventure() {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, true,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers, maxSpellManaValue, caster, ifNotCastEffect);
    }

    /** "If you do, {@code effect}": resolved as part of this ability once the spell is cast. */
    public CastCardEffect ifCast(CardEffect effect) {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, Objects.requireNonNull(effect, "effect"), anyManaType, cards, choiceGroupId,
                nextOffers, maxSpellManaValue, caster, ifNotCastEffect);
    }

    /**
     * "Exile [a card]. You may cast it. If you don't, {@code effect}" (Chandra, Torch of Defiance; Vaan, Street Thief):
     * the cards {@link #cards} names in exile are offered for their mana cost (the caster pays the spell's costs, CR
     * 601.2h, casting it during the resolution, CR 608.2g), and {@code effect} resolves next as part of this ability when
     * no card was cast: none was named or castable (a land can't be cast, CR 305.9), the cast was declined, or it
     * couldn't be finished (no legal target, a cost that couldn't be paid). One card is offered, the first nonland
     * one the subject names in exile that matches {@link #filter}; a named card elsewhere than exile is not offered.
     */
    public CastCardEffect ifNotCast(CardEffect effect) {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers,
                maxSpellManaValue, caster, Objects.requireNonNull(effect, "effect"));
    }

    /** Engine-built: this offer one of {@code groupId}'s, of which accepting one withdraws the others. */
    public CastCardEffect inChoiceGroup(UUID groupId) {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, groupId, nextOffers, maxSpellManaValue, caster, ifNotCastEffect);
    }

    /**
     * Engine-built: this offer cast only as a spell with mana value {@code limit} or less, a split card's half judged
     * alone (CR 709.3a).
     */
    public CastCardEffect castingSpellWithManaValueAtMost(int limit) {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, nextOffers, limit, caster, ifNotCastEffect);
    }

    /** Engine-built: this offer followed, once its cast begins, by {@code offers} (CR 608.2g). */
    public CastCardEffect thenOffering(CardEffect offers) {
        return new CastCardEffect(filter, scope, exileInsteadOfGraveyardFilter, allowAdventure,
                withoutPayingManaCost, afterSuccessfulCastEffect, anyManaType, cards, choiceGroupId, offers, maxSpellManaValue, caster, ifNotCastEffect);
    }

    @Override
    public TargetSpec targetSpec() {
        return cards == null ? TargetSpec.NONE : cards.targetSpec();
    }
}
