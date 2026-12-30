package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import java.util.List;
import java.util.Objects;

/**
 * Exiles cards: whole graveyards and what a player chooses from their own, as the {@link GraveyardExileScope} says,
 * and, with the {@link GraveyardExileScope#CARDS} scope ({@link #cards(CardSubject)}), the cards a subject names in a
 * graveyard, a library (revealed) or a hand (chosen or revealed).
 *
 * <p>"Exile target card from a graveyard" is {@code cards(Subjects.targetCard(filter, scope))}, which declares that
 * one target; "exile up to three target cards from a single graveyard" and every other number of them is
 * {@code cards(Subjects.targetGraveyardCards(filter, scope, 3).fromASingleGraveyard())}.
 *
 * @param count            number of cards to exile (the OWN and TRIGGERING_PLAYER scopes) or to keep
 *                         (EACH_OPPONENT_KEEP); unused for every other scope
 * @param scope            which cards are exiled
 * @param filter           optional restriction on the cards to exile ({@code null} = any card); the OWN scope offers
 *                         only matching cards, judged with the source card ("other than this card")
 * @param trackWithSource  whether the cards are "exiled with" the source permanent
 * @param fromBattlefieldThisTurn whether matching cards must have been put into their graveyard
 *                                from the battlefield this turn
 * @param untilSourceLeaves whether the cards are exiled "until [the source] leaves the battlefield" (CR 610.3): each
 *                         returns to the zone it was exiled from (its owner's graveyard or hand) when the source permanent
 *                         leaves, and none move when the source has already left as the step applies (CR 610.3b). Only
 *                         the cards the source tracks: {@link #ownAllMatchingUntilSourceLeaves(CardPredicate)} and
 *                         {@link #cardsUntilSourceLeaves(CardSubject)} (a hand or graveyard card; a library card has no
 *                         return)
 * @param imprint          whether a card the {@link GraveyardExileScope#CARDS} scope exiles also becomes the source's
 *                         imprinted card ("the exiled card", Mirror Golem's protection, Mourner's Shield's colour),
 *                         tracked with the source permanent;
 *                         a resolving spell with no source permanent remembers it on its own card instead, for a
 *                         delayed trigger of the spell that copies "the exiled card" (Surge to Victory); see
 *                         {@link #imprintingOnSource()}
 * @param cards            the cards the {@link GraveyardExileScope#CARDS} scope exiles ("exile it from your graveyard"
 *                         after a discard step, {@code Subjects.cardsThisWay(StepKind.DISCARD)}; "that player exiles it"
 *                         after a hand choice, {@code Subjects.cardsThisWay(StepKind.CHOOSE)}; target cards);
 *                         {@code null} for every other scope
 * @param abilityLink      the link recorded on each card exiled with the source permanent, so only the abilities of that
 *                         link read it ({@code CardSubject.ExiledWithSource}); {@code null} for none. A borrowed imprint
 *                         exile records the borrower's gained link (CR 607.5)
 * @param faceDown         whether the {@link GraveyardExileScope#CARDS} scope exiles its cards face down ("that player
 *                         exiles a card from their hand face down"); who may look at them is what the source permanent
 *                         they are exiled with says (CR 406.3)
 * @param randomTarget     whether the one target card is chosen at random ({@link #chosenAtRandom()})
 */
public record ExileCardsEffect(
        int count, GraveyardExileScope scope, CardPredicate filter,
        boolean trackWithSource, boolean fromBattlefieldThisTurn, boolean untilSourceLeaves, boolean imprint,
        CardSubject cards, String abilityLink, FaceDown faceDown, boolean randomTarget)
        implements CardEffect {

    /** Who may look at the cards a {@link GraveyardExileScope#CARDS} exile exiles face down (CR 406.3). */
    public enum FaceDown {
        /** The players the source permanent the cards are exiled with lets look at them. */
        AS_SOURCE_ALLOWS,
        /** "You may look at that card for as long as it remains exiled": you, whatever becomes of the source. */
        YOU_MAY_LOOK,
        /** "In a face-down pile, shuffle that pile": nobody, and the cards exiled with the source are shuffled. */
        SHUFFLED_PILE
    }

    public ExileCardsEffect {
        if ((cards != null) != (scope == GraveyardExileScope.CARDS)) {
            throw new IllegalArgumentException("Only the CARDS scope names a card subject: " + scope);
        }
        if (randomTarget && !namesOneTargetCard(cards)) {
            throw new IllegalArgumentException("Only one target card is chosen at random: " + scope);
        }
        if (untilSourceLeaves && (!trackWithSource || (scope != GraveyardExileScope.OWN_ALL_MATCHING
                && scope != GraveyardExileScope.CARDS))) {
            throw new IllegalArgumentException("Only cards tracked with the source return when it leaves: " + scope);
        }
        if (faceDown != null && scope != GraveyardExileScope.CARDS) {
            throw new IllegalArgumentException("Only the CARDS scope exiles face down: " + scope);
        }
        if (imprint && scope != GraveyardExileScope.CARDS) {
            throw new IllegalArgumentException("Only the CARDS scope imprints: " + scope);
        }
    }

    public ExileCardsEffect(int count, GraveyardExileScope scope, CardPredicate filter) {
        this(count, scope, filter, false, false, false, false, null, null, null, false);
    }

    public ExileCardsEffect(int count, GraveyardExileScope scope) {
        this(count, scope, null);
    }

    public ExileCardsEffect(GraveyardExileScope scope) {
        this(0, scope, null);
    }

    /**
     * "Exile {@code count} [filter] cards from your graveyard", chosen as it resolves: the controller picks when more
     * match, and the chosen cards are this step's EXILE result. "You may exile …" is a {@link MayEffect} around it, its
     * "if you do" a {@code ConditionalEffect(HappenedThisWay.exiled(), …)} after it.
     */
    public static ExileCardsEffect fromOwnGraveyard(int count, CardPredicate filter) {
        return new ExileCardsEffect(count, GraveyardExileScope.OWN, filter);
    }

    /** {@link #fromOwnGraveyard} tracked with the source permanent ("exiled with this creature"). */
    public static ExileCardsEffect fromOwnGraveyardWithSource(int count, CardPredicate filter) {
        return fromOwnGraveyard(count, filter).trackedWithSource();
    }

    /** "Exile all [filter] cards from your graveyard until [this permanent] leaves the battlefield" (CR 610.3). */
    public static ExileCardsEffect ownAllMatchingUntilSourceLeaves(CardPredicate filter) {
        return ownAllMatchingWithSource(filter).returnedWhenSourceLeaves();
    }

    /** Exiles matching cards from the controller's graveyard and tracks them with the source. */
    public static ExileCardsEffect ownAllMatchingWithSource(CardPredicate filter) {
        return new ExileCardsEffect(0, GraveyardExileScope.OWN_ALL_MATCHING, filter).trackedWithSource();
    }

    /** Exiles every opponent's graveyard and tracks the cards with the source permanent. */
    public static ExileCardsEffect allOpponentsWithSource() {
        return new ExileCardsEffect(GraveyardExileScope.ALL_OPPONENTS).trackedWithSource();
    }

    public static ExileCardsEffect allPlayersMatchingFromBattlefieldThisTurn(CardPredicate filter) {
        return new ExileCardsEffect(0, GraveyardExileScope.ALL_PLAYERS, filter, false, true, false, false, null, null,
                null, false);
    }

    /**
     * "Exile it from your graveyard" over the cards {@code cards} names that are in a graveyard as this step applies
     * (Leonardo da Vinci's discarded artifact card: {@code Subjects.cardsThisWay(StepKind.DISCARD)}), revealed in a
     * library ("exiles the rest", Clear the Land: {@code Subjects.cardsThisWay(StepKind.REVEAL, filter)}), or chosen or
     * revealed in a hand ("target player exiles a card from their hand": {@code ChooseCardEffect} over
     * {@code Subjects.cardsInHands(...)} by that player, then this over {@code Subjects.cardsThisWay(StepKind.CHOOSE)};
     * "if it's an instant or sorcery card, exile it": {@code Subjects.revealedThisWay(filter)}); the exiled cards are
     * this step's EXILE result, which "you may play that card" ({@code AllowPlayCardsFromExileEffect}), "create a token
     * that's a copy of it" ({@code CreateTokenCopyOfCardEffect}) and a delayed return
     * ({@code RegisterDelayedStepTriggerEffect.aboutExiled}) follow. Only {@code Subjects.targetCard(filter, scope)}
     * ("exile target card from a graveyard") declares a target.
     */
    public static ExileCardsEffect cards(CardSubject cards) {
        return new ExileCardsEffect(0, GraveyardExileScope.CARDS, null, false, false, false, false, cards, null, null,
                false);
    }

    /** {@link #cards(CardSubject)}, the cards tracked with the source permanent. */
    public static ExileCardsEffect cardsWithSource(CardSubject cards) {
        return cards(cards).trackedWithSource();
    }

    /**
     * "Exile a card from a graveyard", "you may exile a creature card from your graveyard": the cards {@code choice}
     * chooses are exiled. "If you do" is a later step about {@code HappenedThisWay.exiled()}, "that card"
     * {@code Subjects.cardsThisWay(StepKind.EXILE)}. Nothing is targeted.
     */
    public static SequenceEffect chosen(ChooseCardEffect choice) {
        return SequenceEffect.of(choice, cards(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }

    /** {@link #chosen(ChooseCardEffect)}, the cards tracked with the source permanent. */
    public static SequenceEffect chosenWithSource(ChooseCardEffect choice) {
        return SequenceEffect.of(choice, cardsWithSource(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }

    /**
     * {@link #cardsWithSource(CardSubject)} "until [this permanent] leaves the battlefield" (CR 610.3): each card returns
     * to its owner's hand or graveyard, the zone it was exiled from, when the source leaves; none move when it already
     * left (CR 610.3b). "For each opponent, exile a creature card they revealed this way until Valki leaves the
     * battlefield" is this over {@code Subjects.cardsThisWay(StepKind.CHOOSE)} after a {@code fromEachOwner()} choice.
     */
    public static ExileCardsEffect cardsUntilSourceLeaves(CardSubject cards) {
        return cardsWithSource(cards).returnedWhenSourceLeaves();
    }

    /** This exile, the cards tracked with the source permanent ("exiled with this creature"). */
    public ExileCardsEffect trackedWithSource() {
        return new ExileCardsEffect(count, scope, filter, true, fromBattlefieldThisTurn, untilSourceLeaves, imprint,
                cards, abilityLink, faceDown, randomTarget);
    }

    private ExileCardsEffect returnedWhenSourceLeaves() {
        return new ExileCardsEffect(count, scope, filter, trackWithSource, fromBattlefieldThisTurn, true, imprint,
                cards, abilityLink, faceDown, randomTarget);
    }

    /**
     * This {@link #cards(CardSubject)} exile, face down ("exiles a card from their hand face down"): only the players
     * the source permanent the cards are exiled with lets look at them may (CR 406.3).
     */
    public ExileCardsEffect exiledFaceDown() {
        return exiledFaceDown(FaceDown.AS_SOURCE_ALLOWS);
    }

    /** {@link #exiledFaceDown()} with who may look at the cards named. */
    public ExileCardsEffect exiledFaceDown(FaceDown who) {
        return new ExileCardsEffect(count, scope, filter, trackWithSource, fromBattlefieldThisTurn, untilSourceLeaves,
                imprint, cards, abilityLink, Objects.requireNonNull(who, "who"), randomTarget);
    }

    /**
     * This one-target exile, its target "chosen at random" ("exile target instant or sorcery card from your graveyard
     * chosen at random", Power Pack): picked among the legal targets as the ability is put on the stack, with none the
     * ability is removed (CR 603.3d).
     */
    public ExileCardsEffect chosenAtRandom() {
        return new ExileCardsEffect(count, scope, filter, trackWithSource, fromBattlefieldThisTurn, untilSourceLeaves,
                imprint, cards, abilityLink, faceDown, true);
    }

    /**
     * This {@link #cards(CardSubject)} exile, imprinting what it exiles: "Imprint — exile target card from a graveyard",
     * whose card the source's other abilities read as "the exiled card", "Imprint — whenever a nontoken creature dies,
     * you may exile that card" (Mimic Vat). Tracks the card with the source permanent too ("cards exiled with this
     * creature").
     */
    public ExileCardsEffect imprintingOnSource() {
        return new ExileCardsEffect(count, scope, filter, true, fromBattlefieldThisTurn, untilSourceLeaves, true,
                cards, abilityLink, faceDown, randomTarget);
    }

    /**
     * This exile, still tracked with its source, without imprinting: a borrowed copy of an imprint ability, whose
     * cards are not the borrower's imprint (CR 607.2a).
     */
    public ExileCardsEffect notImprinting() {
        return new ExileCardsEffect(count, scope, filter, trackWithSource, fromBattlefieldThisTurn, untilSourceLeaves,
                false, cards, abilityLink, faceDown, randomTarget);
    }

    /**
     * This exile recording {@code link} on the cards it exiles with the source: the abilities gained together with it
     * read only those (CR 607.5).
     */
    public ExileCardsEffect withAbilityLink(String link) {
        return new ExileCardsEffect(count, scope, filter, trackWithSource, fromBattlefieldThisTurn, untilSourceLeaves,
                imprint, cards, link, faceDown, randomTarget);
    }

    private static boolean namesOneTargetCard(CardSubject cards) {
        return cards instanceof CardSubject.TargetGraveyardCards group && group.minTargets() == 1
                && group.max().equals(new Fixed(1));
    }

    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return CardSubject.graveyardTargetsOf(cards);
    }

    /** Whether it exiles only its target cards, so with none chosen ("up to N", CR 601.2c) it does nothing. */
    @Override
    public boolean actsOnlyOnItsTargets() {
        return cards != null && cards.declaresTarget() || !graveyardTargets().isEmpty();
    }

    @Override
    public TargetSpec targetSpec() {
        TargetSpec spec = switch (scope) {
            case TARGET_PLAYER_ENTIRE, TARGET_PLAYER_ALL_MATCHING -> TargetSpec.benign(TargetPredicates.player());
            case CARDS -> cards.targetSpec();
            default -> TargetSpec.NONE;
        };
        return randomTarget ? spec.atRandom() : spec;
    }
}
