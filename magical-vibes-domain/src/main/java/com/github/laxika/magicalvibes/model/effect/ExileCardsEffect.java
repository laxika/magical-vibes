package com.github.laxika.magicalvibes.model.effect;

import java.util.List;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import java.util.Objects;


/**
 * Exiles cards: mostly from graveyards, where the {@link GraveyardExileScope} selects which graveyard(s) are
 * affected and how targets (if any) are chosen, and, with the {@link GraveyardExileScope#CARDS} scope
 * ({@link #cards(CardSubject)}), the cards a subject names in a graveyard, a library (revealed) or a hand (chosen or
 * revealed).
 *
 * <p>Collapsed from {@code ExileCardsFromOwnGraveyardEffect} (OWN),
 * {@code ExileTargetCardFromGraveyardEffect} (TARGET_CARDS_ANY_GRAVEYARD),
 * {@code ExileTargetCardsFromOpponentGraveyardEffect} (TARGET_CARDS_OPPONENT_GRAVEYARD),
 * {@code ExileTargetPlayerGraveyardEffect} (TARGET_PLAYER_ENTIRE),
 * {@code ExileAllGraveyardsEffect} (ALL_PLAYERS) and
 * {@code ExileAllOpponentsGraveyardsEffect} (ALL_OPPONENTS).
 *
 * @param count            number of cards to exile (used by OWN and TARGET_CARDS_OPPONENT_GRAVEYARD;
 *                         1 for the single-target card scopes, or {@code > 1} for
 *                         TARGET_CARDS_ANY_GRAVEYARD's "up to N target cards from a single
 *                         graveyard" flavour — Rag Dealer; the most targets TARGET_CARDS_CONTROLLER_GRAVEYARD
 *                         takes, {@link Integer#MAX_VALUE} for "any number of target cards from your graveyard";
 *                         unused for the whole-graveyard scopes).
 *                         Kept as an int — no live card uses a dynamic count here.
 * @param scope            which graveyard(s) are affected and how targets are chosen
 * @param filter           optional type restriction on the cards to exile (null = any card); the OWN scope offers
 *                         only matching cards, judged with the source card ("other than this card")
 * @param fromBattlefieldThisTurn whether matching cards must have been put into their graveyard
 *                                from the battlefield this turn
 * @param eventValueFilter       optional filter whose matching exiled targets are recorded on the
 *                                stack entry's event value
 * @param grantPlayPermissionUntilEndOfTurn whether exiled targeted controller-graveyard cards
 *                                           may be played by the controller this turn
 * @param allowZeroTargets whether a targeted graveyard choice may contain zero cards
 * @param defendingPlayerOnly whether an attack trigger searches only the defending player's graveyard
 * @param imprint          whether a targeted card exiled this way also becomes the source's imprinted card ("the exiled
 *                         card", Mirror Golem's protection, Mourner's Shield's colour), tracked with the source permanent;
 *                         a resolving spell with no source permanent remembers it on its own card instead, for a
 *                         delayed trigger of the spell that copies "the exiled card" (Surge to Victory); see
 *                         {@link #imprintingOnSource()}
 * @param cards            the cards the {@link GraveyardExileScope#CARDS} scope exiles ("exile it from your graveyard"
 *                         after a discard step, {@code Subjects.cardsThisWay(StepKind.DISCARD)}; "that player exiles it"
 *                         after a hand choice, {@code Subjects.cardsThisWay(StepKind.CHOOSE)}); {@code null} for every
 *                         other scope
 * @param abilityLink      the link recorded on each card exiled with the source permanent, so only the abilities of that
 *                         link read it ({@code CardSubject.ExiledWithSource}); {@code null} for none. A borrowed imprint
 *                         exile records the borrower's gained link (CR 607.5)
 * @param faceDown         whether the {@link GraveyardExileScope#CARDS} scope exiles its cards face down ("that player
 *                         exiles a card from their hand face down"); who may look at them is what the source permanent
 *                         they are exiled with says (CR 406.3)
 * @param randomTarget     whether the one target card is chosen at random ({@link #chosenAtRandom()})
 * @param untilSourceLeaves whether the cards are exiled "until [the source] leaves the battlefield" (CR 610.3): each
 *                         returns to the zone it was exiled from (its owner's graveyard or hand) when the source permanent
 *                         leaves, and none move when the source has already left as the step applies (CR 610.3b). Only
 *                         the cards the source tracks: {@link #ownAllMatchingUntilSourceLeaves(CardPredicate)} and
 *                         {@link #cardsUntilSourceLeaves(CardSubject)} (a hand or graveyard card; a library card has no
 *                         return)
 */
public record ExileCardsEffect(
        int count, GraveyardExileScope scope, CardPredicate filter,
        boolean exactTargetCount, boolean trackWithSource, boolean fromBattlefieldThisTurn,
        CardPredicate eventValueFilter, boolean grantPlayPermissionUntilEndOfTurn,
        boolean allowZeroTargets, boolean putKickCounters,
        boolean untilSourceLeaves,
        boolean defendingPlayerOnly, boolean imprint, CardSubject cards, String abilityLink, FaceDown faceDown,
        boolean randomTarget)
        implements GraveyardCardChoosingEffect {

    /** Who may look at the cards a {@link GraveyardExileScope#CARDS} exile exiles face down (CR 406.3). */
    public enum FaceDown {
        /** The players the source permanent the cards are exiled with lets look at them. */
        AS_SOURCE_ALLOWS,
        /** "You may look at that card for as long as it remains exiled": you, whatever becomes of the source. */
        YOU_MAY_LOOK,
        /** "In a face-down pile, shuffle that pile": nobody, and the cards exiled with the source are shuffled. */
        SHUFFLED_PILE
    }

    public ExileCardsEffect(int count, GraveyardExileScope scope, CardPredicate filter,
                            boolean exactTargetCount,
                            boolean trackWithSource, boolean fromBattlefieldThisTurn,
                            CardPredicate eventValueFilter, boolean grantPlayPermissionUntilEndOfTurn,
                            boolean allowZeroTargets, boolean putKickCounters,
                            boolean untilSourceLeaves,
                            boolean defendingPlayerOnly, boolean imprint, CardSubject cards,
                            String abilityLink, FaceDown faceDown) {
        this(count, scope, filter, exactTargetCount, trackWithSource, fromBattlefieldThisTurn, eventValueFilter,
                grantPlayPermissionUntilEndOfTurn, allowZeroTargets, putKickCounters,
                untilSourceLeaves, defendingPlayerOnly, imprint, cards, abilityLink, faceDown,
                false);
    }

    public ExileCardsEffect(int count, GraveyardExileScope scope, CardPredicate filter,
                                     boolean exactTargetCount,
                                     boolean trackWithSource, boolean fromBattlefieldThisTurn,
                                     CardPredicate eventValueFilter, boolean grantPlayPermissionUntilEndOfTurn,
                                     boolean allowZeroTargets, boolean putKickCounters,
                                     boolean untilSourceLeaves,
                                     boolean defendingPlayerOnly, boolean imprint, CardSubject cards,
                                     String abilityLink) {
        this(count, scope, filter, exactTargetCount, trackWithSource, fromBattlefieldThisTurn, eventValueFilter,
                grantPlayPermissionUntilEndOfTurn, allowZeroTargets, putKickCounters,
                untilSourceLeaves, defendingPlayerOnly, imprint, cards, abilityLink, null);
    }

    public ExileCardsEffect(int count, GraveyardExileScope scope, CardPredicate filter,
                                     boolean exactTargetCount,
                                     boolean trackWithSource, boolean fromBattlefieldThisTurn,
                                     CardPredicate eventValueFilter, boolean grantPlayPermissionUntilEndOfTurn,
                                     boolean allowZeroTargets, boolean putKickCounters,
                                     boolean untilSourceLeaves,
                                     boolean defendingPlayerOnly, boolean imprint, CardSubject cards) {
        this(count, scope, filter, exactTargetCount, trackWithSource, fromBattlefieldThisTurn, eventValueFilter,
                grantPlayPermissionUntilEndOfTurn, allowZeroTargets, putKickCounters,
                untilSourceLeaves, defendingPlayerOnly, imprint, cards, null);
    }

    public ExileCardsEffect {
        if ((cards != null) != (scope == GraveyardExileScope.CARDS)) {
            throw new IllegalArgumentException("Only the CARDS scope names a card subject: " + scope);
        }
        if (cards != null && cards.declaresTarget()) {
            throw new IllegalArgumentException("The CARDS scope declares no target: " + cards);
        }
        if (randomTarget && (count != 1 || !exactTargetCount || (scope != GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD
                && scope != GraveyardExileScope.TARGET_CARDS_OPPONENT_GRAVEYARD
                && scope != GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD))) {
            throw new IllegalArgumentException("Only one target card is chosen at random: " + scope);
        }
        if (untilSourceLeaves && (!trackWithSource || (scope != GraveyardExileScope.OWN_ALL_MATCHING
                && scope != GraveyardExileScope.CARDS))) {
            throw new IllegalArgumentException("Only cards tracked with the source return when it leaves: " + scope);
        }
        if (faceDown != null && scope != GraveyardExileScope.CARDS) {
            throw new IllegalArgumentException("Only the CARDS scope exiles face down: " + scope);
        }
        if (imprint && scope != GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD
                && scope != GraveyardExileScope.TARGET_CARDS_OPPONENT_GRAVEYARD
                && scope != GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD
                && scope != GraveyardExileScope.CARDS) {
            throw new IllegalArgumentException("Only a target-card or CARDS scope imprints: " + scope);
        }
    }

    public ExileCardsEffect(int count, GraveyardExileScope scope, CardPredicate filter,
                                     boolean exactTargetCount,
                                     boolean trackWithSource, boolean fromBattlefieldThisTurn,
                                     CardPredicate eventValueFilter, boolean grantPlayPermissionUntilEndOfTurn,
                                     boolean allowZeroTargets, boolean putKickCounters,
                                     boolean untilSourceLeaves,
                                     boolean defendingPlayerOnly, boolean imprint) {
        this(count, scope, filter, exactTargetCount, trackWithSource, fromBattlefieldThisTurn, eventValueFilter,
                grantPlayPermissionUntilEndOfTurn, allowZeroTargets, putKickCounters,
                untilSourceLeaves, defendingPlayerOnly, imprint, null);
    }

    public ExileCardsEffect(int count, GraveyardExileScope scope, CardPredicate filter,
                                     boolean exactTargetCount,
                                     boolean trackWithSource, boolean fromBattlefieldThisTurn,
                                     CardPredicate eventValueFilter, boolean grantPlayPermissionUntilEndOfTurn,
                                     boolean allowZeroTargets, boolean putKickCounters,
                                     boolean untilSourceLeaves,
                                     boolean defendingPlayerOnly) {
        this(count, scope, filter, exactTargetCount, trackWithSource, fromBattlefieldThisTurn, eventValueFilter,
                grantPlayPermissionUntilEndOfTurn, allowZeroTargets, putKickCounters,
                untilSourceLeaves, defendingPlayerOnly, false);
    }

    public ExileCardsEffect(int count, GraveyardExileScope scope, CardPredicate filter,
                                     boolean exactTargetCount,
                                     boolean trackWithSource, boolean fromBattlefieldThisTurn,
                                     CardPredicate eventValueFilter, boolean grantPlayPermissionUntilEndOfTurn,
                                     boolean allowZeroTargets, boolean putKickCounters,
                                     boolean untilSourceLeaves) {
        this(count, scope, filter, exactTargetCount, trackWithSource,
                fromBattlefieldThisTurn, eventValueFilter, grantPlayPermissionUntilEndOfTurn,
                allowZeroTargets, putKickCounters, untilSourceLeaves, false);
    }

    /** Exiles a targeted card from the defending player's graveyard when attacking. */
    public static ExileCardsEffect fromDefendingPlayerGraveyard() {
        return new ExileCardsEffect(1, GraveyardExileScope.TARGET_CARDS_OPPONENT_GRAVEYARD,
                null, false, false, false, null, false, false, false, false, true);
    }

    public ExileCardsEffect(int count, GraveyardExileScope scope, CardPredicate filter,
                                     boolean exactTargetCount,
                                     boolean trackWithSource, boolean fromBattlefieldThisTurn,
                                     CardPredicate eventValueFilter,
                                     boolean grantPlayPermissionUntilEndOfTurn,
                                     boolean allowZeroTargets) {
        this(count, scope, filter, exactTargetCount, trackWithSource,
                fromBattlefieldThisTurn, eventValueFilter, grantPlayPermissionUntilEndOfTurn,
                allowZeroTargets, false, false);
    }

    public ExileCardsEffect(int count, GraveyardExileScope scope, CardPredicate filter,
                                     boolean exactTargetCount,
                                     boolean trackWithSource, boolean fromBattlefieldThisTurn,
                                     CardPredicate eventValueFilter,
                                     boolean grantPlayPermissionUntilEndOfTurn,
                                     boolean allowZeroTargets, boolean putKickCounters) {
        this(count, scope, filter, exactTargetCount, trackWithSource,
                fromBattlefieldThisTurn, eventValueFilter, grantPlayPermissionUntilEndOfTurn,
                allowZeroTargets, putKickCounters, false);
    }

    public ExileCardsEffect(int count, GraveyardExileScope scope, CardPredicate filter,
                                     boolean exactTargetCount,
                                     boolean trackWithSource, boolean fromBattlefieldThisTurn,
                                     CardPredicate eventValueFilter,
                                     boolean grantPlayPermissionUntilEndOfTurn) {
        this(count, scope, filter, exactTargetCount, trackWithSource,
                fromBattlefieldThisTurn, eventValueFilter, grantPlayPermissionUntilEndOfTurn, false);
    }

    public ExileCardsEffect(int count, GraveyardExileScope scope, CardPredicate filter,
                                     boolean exactTargetCount,
                                     boolean trackWithSource, boolean fromBattlefieldThisTurn) {
        this(count, scope, filter, exactTargetCount, trackWithSource,
                fromBattlefieldThisTurn, null, false);
    }

    public ExileCardsEffect(int count, GraveyardExileScope scope, CardPredicate filter,
                                     boolean exactTargetCount,
                                     boolean trackWithSource, boolean fromBattlefieldThisTurn,
                                     CardPredicate eventValueFilter) {
        this(count, scope, filter, exactTargetCount, trackWithSource,
                fromBattlefieldThisTurn, eventValueFilter, false);
    }

    public ExileCardsEffect(int count, GraveyardExileScope scope) {
        this(count, scope, null, false, false, false, null, false);
    }

    public ExileCardsEffect(int count, GraveyardExileScope scope, CardPredicate filter) {
        this(count, scope, filter, false, false, false, null, false);
    }

    public ExileCardsEffect(GraveyardExileScope scope) {
        this(0, scope, null, false, false, false, null, false);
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
        return new ExileCardsEffect(count, GraveyardExileScope.OWN, filter, false, true, false);
    }

    public static ExileCardsEffect targetedFromAnyGraveyardWithEventValue(
            int count, CardPredicate eventValueFilter) {
        return new ExileCardsEffect(count, GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD,
                null, false, false, false, eventValueFilter, false);
    }

    public static ExileCardsEffect exactTargetedFromAnyGraveyard(int count,
                                                                           CardPredicate filter,
                                                                           boolean trackWithSource) {
        return new ExileCardsEffect(count, GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD,
                filter, true, trackWithSource, false, null, false);
    }

    public static ExileCardsEffect ownAllMatchingUntilSourceLeaves(CardPredicate filter) {
        return new ExileCardsEffect(0, GraveyardExileScope.OWN_ALL_MATCHING,
                filter, false, true, false, null, false, false, false, true);
    }

    /** Exiles matching cards from the controller's graveyard and tracks them with the source. */
    public static ExileCardsEffect ownAllMatchingWithSource(CardPredicate filter) {
        return new ExileCardsEffect(0, GraveyardExileScope.OWN_ALL_MATCHING,
                filter, false, true, false, null, false, false, false, false);
    }

    /** Exiles every opponent's graveyard and tracks the cards with the source permanent. */
    public static ExileCardsEffect allOpponentsWithSource() {
        return new ExileCardsEffect(0, GraveyardExileScope.ALL_OPPONENTS,
                null, false, true, false, null, false);
    }

    public static ExileCardsEffect allPlayersMatchingFromBattlefieldThisTurn(CardPredicate filter) {
        return new ExileCardsEffect(0, GraveyardExileScope.ALL_PLAYERS,
                filter, false, false, true, null, false);
    }

    /** "Exile any number of target [filter] cards from your graveyard" (The Tale of Tamiyo). */
    public static ExileCardsEffect anyNumberOfTargetsFromControllerGraveyard(CardPredicate filter) {
        return new ExileCardsEffect(Integer.MAX_VALUE, GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD,
                filter, false, false, false, null, false, true);
    }

    /** "Exile any number of target cards from your graveyard. You may play those cards this turn." */
    public static ExileCardsEffect targetedFromControllerGraveyardMayPlayThisTurn() {
        return new ExileCardsEffect(Integer.MAX_VALUE, GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD,
                null, false, false, false, null, true, true);
    }

    /**
     * "Exile target [filter] card from your graveyard". Its EXILE result is what a later "create a token that's a copy
     * of it" ({@code CreateTokenCopyOfCardEffect} over {@code Subjects.cardsThisWay(StepKind.EXILE)}) copies.
     */
    public static ExileCardsEffect oneTargetFromControllerGraveyard(CardPredicate filter) {
        return new ExileCardsEffect(1, GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD,
                filter, true, false, false, null, false);
    }

    /**
     * "Exile it from your graveyard" over the cards {@code cards} names that are in a graveyard as this step applies
     * (Leonardo da Vinci's discarded artifact card: {@code Subjects.cardsThisWay(StepKind.DISCARD)}), revealed in a
     * library ("exiles the rest", Clear the Land: {@code Subjects.cardsThisWay(StepKind.REVEAL, filter)}), or chosen or
     * revealed in a hand ("target player exiles a card from their hand": {@code ChooseCardEffect} over
     * {@code Subjects.cardsInHands(...)} by that player, then this over {@code Subjects.cardsThisWay(StepKind.CHOOSE)};
     * "if it's an instant or sorcery card, exile it": {@code Subjects.revealedThisWay(filter)}); the exiled cards are
     * this step's EXILE result, which "you may play that card" ({@code AllowPlayCardsFromExileEffect}) and a delayed
     * return ({@code RegisterDelayedStepTriggerEffect.aboutExiled}) follow. Nothing is targeted.
     */
    public static ExileCardsEffect cards(CardSubject cards) {
        return new ExileCardsEffect(0, GraveyardExileScope.CARDS, null, false, false, false, null, false,
                false, false, false, false, false, cards);
    }

    /** {@link #cards(CardSubject)}, the cards tracked with the source permanent. */
    public static ExileCardsEffect cardsWithSource(CardSubject cards) {
        return new ExileCardsEffect(0, GraveyardExileScope.CARDS, null, false, true, false, null, false,
                false, false, false, false, false, cards);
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
        return new ExileCardsEffect(0, GraveyardExileScope.CARDS, null, false, true, false, null, false,
                false, false, true, false, false, cards);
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
        return new ExileCardsEffect(count, scope, filter, exactTargetCount, trackWithSource,
                fromBattlefieldThisTurn, eventValueFilter, grantPlayPermissionUntilEndOfTurn, allowZeroTargets,
                putKickCounters, untilSourceLeaves, defendingPlayerOnly, imprint, cards,
                abilityLink, Objects.requireNonNull(who, "who"), randomTarget);
    }

    /**
     * This one-target exile, its target "chosen at random" ("exile target instant or sorcery card from your graveyard
     * chosen at random", Power Pack): picked among the legal targets as the ability is put on the stack, with none the
     * ability is removed (CR 603.3d).
     */
    public ExileCardsEffect chosenAtRandom() {
        return new ExileCardsEffect(count, scope, filter, exactTargetCount, trackWithSource,
                fromBattlefieldThisTurn, eventValueFilter, grantPlayPermissionUntilEndOfTurn, allowZeroTargets,
                putKickCounters, untilSourceLeaves, defendingPlayerOnly, imprint, cards,
                abilityLink, faceDown, true);
    }

    /** "Exile target [filter] card from an opponent's graveyard". */
    public static ExileCardsEffect oneTargetFromOpponentGraveyard(CardPredicate filter) {
        return new ExileCardsEffect(1, GraveyardExileScope.TARGET_CARDS_OPPONENT_GRAVEYARD,
                filter, true, false, false, null, false);
    }

    /** "Exile up to one target [filter] card from your graveyard". */
    public static ExileCardsEffect upToOneTargetFromControllerGraveyard(CardPredicate filter) {
        return new ExileCardsEffect(1, GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD,
                filter, false, false, false, null, false, true);
    }

    /** "Exile up to one target [filter] card from a graveyard". */
    public static ExileCardsEffect upToOneTargetFromAnyGraveyard(CardPredicate filter) {
        return new ExileCardsEffect(1, GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD,
                filter, false, false, false, null, false, true);
    }

    /** "Exile target [filter] card from your graveyard", tracked with the source permanent ("exiled with ~"). */
    public static ExileCardsEffect oneTargetFromControllerGraveyardWithSource(CardPredicate filter) {
        return new ExileCardsEffect(1, GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD,
                filter, true, true, false, null, false);
    }

    /** "Exile up to one target [filter] card from your graveyard", tracked with the source permanent. */
    public static ExileCardsEffect upToOneTargetFromControllerGraveyardWithSource(CardPredicate filter) {
        return new ExileCardsEffect(1, GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD,
                filter, false, true, false, null, false, true);
    }

    /** "Exile up to one target [filter] card from an opponent's graveyard", tracked with the source permanent. */
    public static ExileCardsEffect upToOneTargetFromOpponentGraveyardWithSource(CardPredicate filter) {
        return new ExileCardsEffect(1, GraveyardExileScope.TARGET_CARDS_OPPONENT_GRAVEYARD,
                filter, false, true, false, null, false, true);
    }

    /**
     * This target exile, imprinting what it exiles: "Imprint — exile target card from a graveyard", whose card the
     * source's other abilities read as "the exiled card". Tracks the card with the source permanent too ("cards exiled
     * with this creature"). The target-card scopes and the {@link GraveyardExileScope#CARDS} scope imprint ("Imprint —
     * whenever a nontoken creature dies, you may exile that card", Mimic Vat).
     */
    public ExileCardsEffect imprintingOnSource() {
        return new ExileCardsEffect(count, scope, filter, exactTargetCount, true, fromBattlefieldThisTurn,
                eventValueFilter, grantPlayPermissionUntilEndOfTurn, allowZeroTargets, putKickCounters,
                untilSourceLeaves, defendingPlayerOnly, true, cards, abilityLink, faceDown,
                randomTarget);
    }

    /**
     * This exile, still tracked with its source, without imprinting: a borrowed copy of an imprint ability, whose
     * cards are not the borrower's imprint (CR 607.2a).
     */
    public ExileCardsEffect notImprinting() {
        return new ExileCardsEffect(count, scope, filter, exactTargetCount, trackWithSource,
                fromBattlefieldThisTurn, eventValueFilter, grantPlayPermissionUntilEndOfTurn, allowZeroTargets,
                putKickCounters, untilSourceLeaves, defendingPlayerOnly, false, cards,
                abilityLink, faceDown, randomTarget);
    }

    /**
     * This exile recording {@code link} on the cards it exiles with the source: the abilities gained together with it
     * read only those (CR 607.5).
     */
    public ExileCardsEffect withAbilityLink(String link) {
        return new ExileCardsEffect(count, scope, filter, exactTargetCount, trackWithSource,
                fromBattlefieldThisTurn, eventValueFilter, grantPlayPermissionUntilEndOfTurn, allowZeroTargets,
                putKickCounters, untilSourceLeaves, defendingPlayerOnly, imprint, cards, link,
                faceDown, randomTarget);
    }

    public static ExileCardsEffect upToOneTargetFromOpponentGraveyard() {
        return new ExileCardsEffect(1, GraveyardExileScope.TARGET_CARDS_OPPONENT_GRAVEYARD,
                null, false, false, false, null, false, true);
    }

    public static ExileCardsEffect upToOneTargetFromAnyGraveyard() {
        return new ExileCardsEffect(1, GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD,
                null, false, false, false, null, false, true);
    }

    /** Exiles up to one card from any graveyard and tracks it with the source permanent. */
    public static ExileCardsEffect upToOneTargetFromAnyGraveyardWithSource() {
        return upToOneTargetFromAnyGraveyardWithSource(null);
    }

    /** "Exile up to one target [filter] card from a graveyard", tracked with the source permanent. */
    public static ExileCardsEffect upToOneTargetFromAnyGraveyardWithSource(CardPredicate filter) {
        return new ExileCardsEffect(1, GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD,
                filter, false, true, false, null, false, true);
    }

    /**
     * Exiles any number of source-tracked controller-graveyard cards and marks each with a kick counter; the card's
     * target group limits how many.
     */
    public static ExileCardsEffect upToControllerGraveyardWithKickCounters(CardPredicate filter) {
        return new ExileCardsEffect(Integer.MAX_VALUE, GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD,
                filter, false, true, false, null, false, true, true);
    }

    @Override
    public boolean choosesGraveyardCards() {
        return switch (scope) {
            case TARGET_CARDS_ANY_GRAVEYARD, TARGET_CARDS_OPPONENT_GRAVEYARD,
                    TARGET_CARDS_CONTROLLER_GRAVEYARD -> true;
            default -> false;
        };
    }

    @Override
    public int graveyardChoiceMaxTargets() {
        return count;
    }

    @Override
    public CardPredicate graveyardChoiceFilter() {
        return filter;
    }

    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return CardSubject.graveyardTargetsOf(cards);
    }

    @Override
    public TargetSpec targetSpec() {
        // Per-scope spec reproducing the old conditional booleans exactly:
        //   TARGET_CARDS_ANY_GRAVEYARD      -> (graveyard=T, any=T)    -> ANY_GRAVEYARD_CARD
        //   TARGET_CARDS_OPPONENT_GRAVEYARD -> (graveyard=T, any=F)    -> GRAVEYARD_CARD
        //   TARGET_PLAYER_ENTIRE            -> (player=T)              -> PLAYER
        //   OWN / DYING_CREATURE_CONTROLLER /
        //   ALL_PLAYERS / ALL_OPPONENTS     -> no single validated target -> NONE
        TargetSpec spec = switch (scope) {
            case TARGET_CARDS_ANY_GRAVEYARD -> TargetSpec.benign(filter == null
                    ? TargetPredicates.graveyardCard(GraveyardSearchScope.ALL_GRAVEYARDS)
                    : TargetPredicates.graveyardCards(filter, GraveyardSearchScope.ALL_GRAVEYARDS));
            case TARGET_CARDS_OPPONENT_GRAVEYARD -> TargetSpec.benign(filter == null
                    ? TargetPredicates.graveyardCard(GraveyardSearchScope.OPPONENT_GRAVEYARD)
                    : TargetPredicates.graveyardCards(filter, GraveyardSearchScope.OPPONENT_GRAVEYARD));
            case TARGET_CARDS_CONTROLLER_GRAVEYARD -> TargetSpec.benign(filter == null
                    ? TargetPredicates.graveyardCard(GraveyardSearchScope.CONTROLLERS_GRAVEYARD)
                    : TargetPredicates.graveyardCards(filter, GraveyardSearchScope.CONTROLLERS_GRAVEYARD));
            case TARGET_PLAYER_ENTIRE, TARGET_PLAYER_ALL_MATCHING -> TargetSpec.benign(TargetPredicates.player());
            default -> TargetSpec.NONE;
        };
        return randomTarget ? spec.atRandom() : spec;
    }

    @Override
    public boolean hasOptionalTarget() {
        return choosesGraveyardCards() && !exactTargetCount;
    }

    @Override
    public boolean choosesFromEventPlayersGraveyard() {
        return defendingPlayerOnly;
    }
}
