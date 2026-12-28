package com.github.laxika.magicalvibes.service.target;

import com.github.laxika.magicalvibes.model.effect.ExtraTurnEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.testutil.PrintedCharacteristics;
import com.github.laxika.magicalvibes.model.filter.StackEntryTruePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.effect.PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsFirstSpellOfKindThisTurnPredicate;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.LinkedScope;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySubtypeInPredicate;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerControlsMoreCreaturesThanControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerCastSpellThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerChosenBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerEnchantedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerOtherThanSourceOwnerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByEnchantedPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsSingleTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasOneTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueAtMostControllerGraveyardCountPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaSpentLessThanManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryColoredManaSpentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourceChosenNumberPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPowerOrToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsOpponentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsYouOrCreatureYouControlPredicate;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsYourPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasTypeShowingOnSourceTrackerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

@ExtendWith(MockitoExtension.class)
class TargetLegalityServiceTest {
    @Test
    @DisplayName("A player life comparison is checked again when the trigger resolves")
    void playerLifeComparisonIsRecheckedWhenATriggerResolves() {
        Card source = new Card();
        source.setName("Life comparison");
        var damage = DealDamageEffect.to(Subjects.targetPlayer(), 1);
        var entry = TestStackDoor.triggered(source, player1Id,
                "Life comparison", List.of(damage), player2Id, (UUID) null);
        entry.setTargetFilter(new com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter(
                new com.github.laxika.magicalvibes.model.filter.PlayerHasMoreLifeThanControllerPredicate(true),
                "Target must have more life"));
        gd.playerLifeTotals.put(player1Id, 10);
        gd.playerLifeTotals.put(player2Id, 11);
        assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();

        gd.playerLifeTotals.put(player2Id, 10);

        assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
    }

    @Test
    @DisplayName("A player matches \"can be made to discard\" only while the controller's effects can make them discard")
    void playerCanBeMadeToDiscardFollowsTheDiscardRestriction() {
        var predicate = new com.github.laxika.magicalvibes.model.filter.PlayerCanBeMadeToDiscardPredicate();
        when(gameQueryService.canEffectCauseDiscard(gd, player2Id, player1Id)).thenReturn(true, false);

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, predicate)).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, predicate)).isFalse();
    }

    @Test
    @DisplayName("A player matches \"at least N cards in a zone\" only while their own zone holds that many")
    void playerHasCardsInZoneAtLeastCountsThatPlayersOwnZone() {
        var graveyardOfThree = new com.github.laxika.magicalvibes.model.filter.PlayerHasCardsInZoneAtLeastPredicate(
                com.github.laxika.magicalvibes.model.Zone.GRAVEYARD, 3);
        var library = new com.github.laxika.magicalvibes.model.filter.PlayerHasCardsInZoneAtLeastPredicate(
                com.github.laxika.magicalvibes.model.Zone.LIBRARY, 1);
        gd.playerGraveyards.get(player1Id).addAll(List.of(new Card(), new Card(), new Card()));
        gd.playerGraveyards.get(player2Id).addAll(List.of(new Card(), new Card()));
        gd.playerDecks.get(player2Id).add(new Card());

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player1Id, graveyardOfThree)).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, graveyardOfThree)).isFalse();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player1Id, library)).isFalse();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, library)).isTrue();
    }

    @Test
    @DisplayName("Player protection is checked against every color of the source")
    void playerProtectionChecksEverySourceColor() {
        Card source = new Card();
        when(gameQueryService.getEffectiveCardColors(gd, source))
                .thenReturn(Set.of(CardColor.BLUE, CardColor.BLACK));
        when(gameQueryService.playerProtectionFrom(eq(gd), eq(player2Id), any(GameQueryService.ProtectionSource.class)))
                .thenAnswer(invocation -> invocation.<GameQueryService.ProtectionSource>getArgument(2).colors()
                        .contains(CardColor.BLACK) ? "black" : null);
        var filter = new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT), "Target must be an opponent");

        assertThat(sut.checkSpellPlayerTarget(gd, player2Id, player1Id, source, filter).map(GameText::renderPublic))
                .hasValueSatisfying(reason -> assertThat(reason).contains("protection from black"));
    }

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    @Mock
    private TargetValidationService targetValidationService;

    private TargetLegalityService sut;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    /** {@code target} has {@code restriction} on what may target it. */
    private void restrict(Permanent target, TargetingRestrictionEffect restriction) {
        when(gameQueryService.getActiveStaticEffects(eq(gd), eq(target), any())).thenReturn(List.of(restriction));
    }

    /** {@code target} has protection from {@code color}, whatever kind of source asks. */
    private void protectFrom(Permanent target, CardColor color) {
        when(gameQueryService.hasProtectionFrom(gd, target, color)).thenReturn(true);
        lenient().when(gameQueryService.hasProtectionFromSource(eq(gd), eq(target), any(Card.class), any()))
                .thenReturn(true);
        lenient().when(gameQueryService.hasProtectionFromSource(eq(gd), eq(target), any(Permanent.class), any(), any()))
                .thenReturn(true);
    }

    @BeforeEach
    void setUp() {
        PrintedCharacteristics.stubCardTypes(gameQueryService);
        lenient().when(gameQueryService.computeStaticBonus(any(), any()))
                .thenReturn(GameQueryService.StaticBonus.NONE);
        PrintedCharacteristics.stubCasts(predicateEvaluationService, gameQueryService);
        sut = new TargetLegalityService(gameQueryService, predicateEvaluationService, targetValidationService, null, null,
                new TargetabilityService(gameQueryService));
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        lenient().when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(true);
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerManaPools.put(player1Id, new ManaPool());
        gd.playerManaPools.put(player2Id, new ManaPool());
        gd.playerLifeTotals.put(player1Id, 20);
        gd.playerLifeTotals.put(player2Id, 20);
        gd.status = GameStatus.RUNNING;
        gd.activePlayerId = player1Id;
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;

        // Default: check methods return valid (empty = no error)
        lenient().when(predicateEvaluationService.checkTargetFilter(any(), any(), any()))
                .thenReturn(Optional.empty());
        lenient().when(targetValidationService.checkEffectTargets(any(), any()))
                .thenReturn(Optional.empty());
        // An unfiltered multi-target slot is narrowed by the restriction its effects declare ("any
        // target", "target creature"), which is a real predicate evaluation — a mocked one would
        // silently reject every candidate. Only that call delegates to a genuine evaluator over the
        // same mocked GameQueryService; TargetFilter checking stays mocked, as the tests rely on.
        PredicateEvaluationService realPredicates = new PredicateEvaluationService(gameQueryService);
        lenient().when(predicateEvaluationService.matchesPermanentPredicate(
                        any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                .thenAnswer(invocation -> realPredicates.matchesPermanentPredicate(
                        invocation.<Permanent>getArgument(0),
                        invocation.<PermanentPredicate>getArgument(1),
                        invocation.<FilterContext>getArgument(2)));
        lenient().when(gameQueryService.isCreature(eq(gd), any(Permanent.class)))
                .thenAnswer(invocation ->
                        invocation.<Permanent>getArgument(1).getCard().hasType(CardType.CREATURE));
        lenient().when(gameQueryService.isArtifact(eq(gd), any(Permanent.class)))
                .thenAnswer(invocation ->
                        invocation.<Permanent>getArgument(1).getCard().hasType(CardType.ARTIFACT));
        lenient().when(gameQueryService.isLand(eq(gd), any(Permanent.class)))
                .thenAnswer(invocation ->
                        invocation.<Permanent>getArgument(1).getCard().hasType(CardType.LAND));
        lenient().when(gameQueryService.getEffectiveCardColors(eq(gd), any(Card.class)))
                .thenAnswer(invocation -> effectiveColors(invocation.getArgument(1)));
        lenient().when(gameQueryService.getEffectiveSpellColors(eq(gd), any(StackEntry.class))).thenCallRealMethod();
        lenient().when(gameQueryService.getEffectiveCardPower(eq(gd), any(Card.class)))
                .thenAnswer(invocation -> invocation.<Card>getArgument(1).getPower());
        lenient().when(gameQueryService.getEffectiveCardToughness(eq(gd), any(Card.class)))
                .thenAnswer(invocation -> invocation.<Card>getArgument(1).getToughness());
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        lenient().when(gameQueryService.findStackEntryByCardId(any(), any())).thenCallRealMethod();
    }

    private static Set<CardColor> effectiveColors(Card card) {
        Set<CardColor> colors = new HashSet<>(card.getColors());
        if (card.getColor() != null) {
            colors.add(card.getColor());
        }
        return colors;
    }

    // ===== Helpers =====

    private static Card createCreature(String name, CardColor color) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setColor(color);
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    private static Card createCreatureWithKeyword(String name, CardColor color, Keyword keyword) {
        Card card = createCreature(name, color);
        card.setKeywords(EnumSet.of(keyword));
        return card;
    }

    private static Card createTargetingSpell(String name, CardColor color) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.INSTANT);
        card.setManaCost("{R}");
        card.setColor(color);
        card.addSpellEffect(DealDamageEffect.toAnyTarget(2));
        return card;
    }

    private static Card createModalSpell(String name, CardColor color, CardEffect mode1Effect, CardEffect mode2Effect) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.INSTANT);
        card.setManaCost("{1}");
        card.setColor(color);
        card.addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Mode 1", mode1Effect),
                new ChooseOneEffect.ChooseOneOption("Mode 2", mode2Effect)
        )));
        return card;
    }

    @Test
    @DisplayName("rejects single-graveyard exile targets spanning multiple graveyards")
    void rejectsSingleGraveyardExileTargetsSpanningMultipleGraveyards() {
        Card ownCard = createCreature("Own card", CardColor.GREEN);
        Card opponentCard = createCreature("Opponent card", CardColor.RED);
        ExileCardsFromGraveyardEffect effect = new ExileCardsFromGraveyardEffect(3, 0, true);
        when(gameQueryService.findCardInGraveyardById(gd, ownCard.getId())).thenReturn(ownCard);
        when(gameQueryService.findCardInGraveyardById(gd, opponentCard.getId())).thenReturn(opponentCard);
        when(gameQueryService.findGraveyardOwnerById(gd, ownCard.getId())).thenReturn(player1Id);
        when(gameQueryService.findGraveyardOwnerById(gd, opponentCard.getId())).thenReturn(player2Id);

        assertThat(sut.checkMultiTargetGraveyardAbility(
                gd, player1Id, List.of(effect), List.of(ownCard.getId(), opponentCard.getId())).map(GameText::renderPublic))
                .contains("All targets must be in a single graveyard");
    }

    @Test
    @DisplayName("rejects opponent graveyard exile targets spanning multiple opponent graveyards")
    void rejectsOpponentGraveyardExileTargetsSpanningMultipleGraveyards() {
        Card firstOpponentCard = createCreature("First opponent card", CardColor.GREEN);
        Card secondOpponentCard = createCreature("Second opponent card", CardColor.RED);
        UUID secondOpponentId = UUID.randomUUID();
        ExileCardsEffect effect =
                new ExileCardsEffect(2, GraveyardExileScope.TARGET_CARDS_OPPONENT_GRAVEYARD);
        when(gameQueryService.findCardInGraveyardById(gd, firstOpponentCard.getId())).thenReturn(firstOpponentCard);
        when(gameQueryService.findCardInGraveyardById(gd, secondOpponentCard.getId())).thenReturn(secondOpponentCard);
        when(gameQueryService.findGraveyardOwnerById(gd, firstOpponentCard.getId())).thenReturn(player2Id);
        when(gameQueryService.findGraveyardOwnerById(gd, secondOpponentCard.getId())).thenReturn(secondOpponentId);

        assertThat(sut.checkMultiTargetGraveyardAbility(
                gd, player1Id, List.of(effect), List.of(firstOpponentCard.getId(), secondOpponentCard.getId())).map(GameText::renderPublic))
                .contains("All targets must be in a single opponent's graveyard");
    }

    @Test
    @DisplayName("rejects listed graveyard cards, but not an empty list, while cards in graveyards can't be targeted")
    void rejectsGraveyardTargetsWhileTheyCannotBeTargeted() {
        when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(false);
        Card card = createCreature("Own card", CardColor.GREEN);
        ExileCardsFromGraveyardEffect effect = new ExileCardsFromGraveyardEffect(3, 0, true);

        assertThat(sut.checkMultiTargetGraveyardAbility(
                gd, player1Id, List.of(effect), List.of(card.getId())).map(GameText::renderPublic))
                .contains("Cards in graveyards can't be the targets of spells or abilities");
        assertThat(sut.checkMultiTargetGraveyardAbility(gd, player1Id, List.of(effect), List.of())).isEmpty();
    }

    @Test
    @DisplayName("rejects a listed land card an opponent's effect keeps from being targeted")
    void rejectsRestrictedLandCardInGraveyard() {
        Card land = createCreature("Land card", CardColor.GREEN);
        when(gameQueryService.findCardInGraveyardById(gd, land.getId())).thenReturn(land);
        when(gameQueryService.isLandCardTargetRestricted(gd, land, player1Id)).thenReturn(true);
        ExileCardsFromGraveyardEffect effect = new ExileCardsFromGraveyardEffect(3, 0, true);

        assertThat(sut.checkMultiTargetGraveyardAbility(
                gd, player1Id, List.of(effect), List.of(land.getId())).map(GameText::renderPublic))
                .hasValueSatisfying(reason -> assertThat(reason).contains("Land cards in graveyards"));
    }

    @Test
    @DisplayName("allows zero targets for an optional opponent graveyard exile")
    void allowsZeroTargetsForOptionalOpponentGraveyardExile() {
        ExileCardsEffect effect = ExileCardsEffect.upToOneTargetFromOpponentGraveyard();

        assertThat(sut.checkMultiTargetGraveyardAbility(gd, player1Id, List.of(effect), List.of())).isEmpty();
    }

    @Test
    @DisplayName("An optional graveyard exile ability accepts an omitted target while a mandatory one rejects it")
    void activatedGraveyardExileHonorsOptionalTargets() {
        Card source = createCreature("Source", CardColor.BLACK);
        ExileCardsEffect optional = new ExileCardsEffect(2,
                GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD,
                null, false, false, false, null, false, true);
        ActivatedAbility ability = new ActivatedAbility(false, "{1}{B}", List.of(optional), "Exile up to two cards.");

        assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability,
                List.of(optional), null, Zone.GRAVEYARD, source, 0)).isEmpty();

        ExileCardsEffect mandatory = new ExileCardsEffect(1,
                GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD);
        assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability,
                List.of(mandatory), null, Zone.GRAVEYARD, source, 0).map(GameText::renderPublic))
                .hasValueSatisfying(reason -> assertThat(reason).contains("requires a target"));
    }

    @Test
    @DisplayName("passes the source card ID to graveyard return predicates")
    void passesSourceCardIdToGraveyardReturnPredicate() {
        Card source = createCreature("Source", CardColor.WHITE);
        Card target = createCreature("Target", CardColor.WHITE);
        ReturnTargetCardsFromGraveyardToHandEffect effect =
                ReturnTargetCardsFromGraveyardToHandEffect.exactlyOne(new CardIsSelfPredicate());
        when(gameQueryService.findCardInGraveyardById(gd, target.getId())).thenReturn(target);
        when(predicateEvaluationService.matchesCardPredicateForAbility(target, effect.filter(), source.getId(), gd,
                target.getOwnerId(), null, null))
                .thenReturn(false);

        assertThat(sut.checkMultiTargetGraveyardAbility(
                gd, player1Id, List.of(effect), List.of(target.getId()), source.getId()).map(GameText::renderPublic))
                .hasValueSatisfying(reason -> assertThat(reason).contains("Target card must be a"));
    }

    @Test
    @DisplayName("A gained graveyard ability's card filter is judged under its gain link")
    void gainedGraveyardAbilityCardFilterReadsItsGainLink() {
        Card source = createCreature("Source", CardColor.WHITE);
        Card target = createCreature("Target", CardColor.WHITE);
        String gainLink = LinkedScope.gainLink(UUID.randomUUID());
        ReturnTargetCardsFromGraveyardToHandEffect effect =
                ReturnTargetCardsFromGraveyardToHandEffect.exactlyOne(new CardIsSelfPredicate());
        when(gameQueryService.findCardInGraveyardById(gd, target.getId())).thenReturn(target);
        when(predicateEvaluationService.matchesCardPredicateForAbility(target, effect.filter(), source.getId(), gd,
                target.getOwnerId(), null, gainLink))
                .thenReturn(true);

        assertThat(sut.checkMultiTargetGraveyardAbility(gd, player1Id, List.of(effect), List.of(target.getId()),
                source.getId(), null, gainLink)).isEmpty();

        verify(predicateEvaluationService).matchesCardPredicateForAbility(target, effect.filter(), source.getId(), gd,
                target.getOwnerId(), null, gainLink);
    }

    @Test
    @DisplayName("A gained graveyard ability's declared targets are judged under its gain link")
    void gainedGraveyardAbilityDeclaredTargetsReadItsGainLink() {
        Card source = createCreature("Source", CardColor.WHITE);
        Card target = createCreature("Target", CardColor.WHITE);
        String gainLink = LinkedScope.gainLink(UUID.randomUUID());
        CardEffect effect = new CardEffect() {
            @Override
            public com.github.laxika.magicalvibes.model.effect.TargetSpec targetSpec() {
                return com.github.laxika.magicalvibes.model.effect.TargetSpec.benign(
                        com.github.laxika.magicalvibes.model.effect.TargetPredicates.graveyardCard(
                                GraveyardSearchScope.ALL_GRAVEYARDS));
            }
        };

        assertThat(sut.checkMultiTargetGraveyardAbility(gd, player1Id, List.of(effect), List.of(target.getId()),
                source.getId(), null, gainLink)).isEmpty();

        verify(targetValidationService).checkEffectTargets(eq(List.of(effect)),
                org.mockito.ArgumentMatchers.argThat(context -> gainLink.equals(context.gainLink())));
    }

    @Test
    @DisplayName("A gained \"card of the chosen type\" graveyard return reads the type chosen under its gain")
    void gainedChosenTypeGraveyardReturnReadsItsGainsChoice() {
        Card sourceCard = createCreature("Source", CardColor.WHITE);
        Permanent source = addPermanent(player1Id, sourceCard);
        String gainLink = LinkedScope.gainLink(UUID.randomUUID());
        source.setChosenSubtype(CardSubtype.ELF);
        source.updateChoices(gainLink, choices -> choices.withSubtype(CardSubtype.GOBLIN));
        Card target = createCreature("Target", CardColor.RED);
        ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.HAND)
                .sourceChosenSubtype(true)
                .targetGraveyard(true)
                .build();
        lenient().when(gameQueryService.findCardInGraveyardById(gd, target.getId())).thenReturn(target);
        lenient().when(gameQueryService.findGraveyardOwnerById(gd, target.getId())).thenReturn(player1Id);
        lenient().when(gameQueryService.cardHasSubtype(eq(target), any(CardSubtype.class), eq(gd), any()))
                .thenAnswer(invocation -> invocation.getArgument(1) == CardSubtype.GOBLIN);

        assertThat(sut.checkMultiTargetGraveyardAbility(gd, player1Id, List.of(effect), List.of(target.getId()),
                sourceCard.getId(), null, gainLink)).isEmpty();
        assertThat(sut.checkMultiTargetGraveyardAbility(gd, player1Id, List.of(effect),
                List.of(target.getId()), sourceCard.getId(), null, null).map(GameText::renderPublic))
                .hasValueSatisfying(reason -> assertThat(reason).contains("chosen type"));
    }

    @Nested
    @DisplayName("Up to N target cards in graveyards named by a step")
    class TargetGraveyardCardsSubject {

        private CardEffect putOnBottom(GraveyardSearchScope scope, int upTo) {
            return PutCardsIntoLibraryEffect.onBottom(Subjects.targetGraveyardCards(null, scope, upTo));
        }

        private Card inGraveyard(UUID ownerId) {
            Card card = createCreature("Graveyard card", CardColor.GREEN);
            lenient().when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            lenient().when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(ownerId);
            return card;
        }

        @Test
        @DisplayName("Accepts no targets and up to N distinct cards from your graveyard")
        void acceptsUpToNCardsFromYourGraveyard() {
            CardEffect effect = putOnBottom(GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2);
            Card first = inGraveyard(player1Id);
            Card second = inGraveyard(player1Id);

            assertThat(sut.checkMultiTargetGraveyardAbility(gd, player1Id, List.of(effect), List.of())).isEmpty();
            assertThat(sut.checkMultiTargetGraveyardAbility(gd, player1Id, List.of(effect),
                    List.of(first.getId(), second.getId()))).isEmpty();
        }

        @Test
        @DisplayName("Rejects more than N cards, the same card twice and a card in another player's graveyard")
        void rejectsTooManyDuplicateAndForeignCards() {
            CardEffect effect = putOnBottom(GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2);
            Card first = inGraveyard(player1Id);
            Card second = inGraveyard(player1Id);
            Card third = inGraveyard(player1Id);
            Card foreign = inGraveyard(player2Id);

            assertThat(sut.checkMultiTargetGraveyardAbility(gd, player1Id, List.of(effect),
                    List.of(first.getId(), second.getId(), third.getId())).map(GameText::renderPublic))
                    .contains("Cannot target more than 2 cards");
            assertThat(sut.checkMultiTargetGraveyardAbility(gd, player1Id, List.of(effect),
                    List.of(first.getId(), first.getId())).map(GameText::renderPublic))
                    .contains("Cannot target the same card twice");
            assertThat(sut.checkMultiTargetGraveyardAbility(gd, player1Id, List.of(effect),
                    List.of(foreign.getId())).map(GameText::renderPublic))
                    .contains("Target must be in your graveyard");
        }

        @Test
        @DisplayName("From a single graveyard, rejects cards from two graveyards")
        void singleGraveyardRejectsTwoGraveyards() {
            CardEffect effect = PutCardsIntoLibraryEffect.shuffledIn(Subjects.targetGraveyardCards(
                    null, GraveyardSearchScope.ALL_GRAVEYARDS, 3).fromASingleGraveyard());
            Card own = inGraveyard(player1Id);
            Card foreign = inGraveyard(player2Id);

            assertThat(sut.checkMultiTargetGraveyardAbility(gd, player1Id, List.of(effect),
                    List.of(own.getId(), foreign.getId())).map(GameText::renderPublic))
                    .contains("All targets must be in a single graveyard");
        }

        @Test
        @DisplayName("Exactly N rejects fewer than N cards, none included")
        void exactlyNRejectsFewerCards() {
            CardEffect effect = new PutCardsOntoBattlefieldEffect(
                    Subjects.targetGraveyardCards(null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2).exactly());
            Card first = inGraveyard(player1Id);
            Card second = inGraveyard(player1Id);

            assertThat(sut.checkMultiTargetGraveyardAbility(gd, player1Id, List.of(effect),
                    List.of()).map(GameText::renderPublic))
                    .contains("Must select graveyard targets");
            assertThat(sut.checkMultiTargetGraveyardAbility(gd, player1Id, List.of(effect),
                    List.of(first.getId())).map(GameText::renderPublic))
                    .contains("Must target 2 cards");
            assertThat(sut.checkMultiTargetGraveyardAbility(gd, player1Id, List.of(effect),
                    List.of(first.getId(), second.getId()))).isEmpty();
        }

        @Test
        @DisplayName("Exactly N can be chosen only while N cards it could target are in the graveyards it searches")
        void exactlyNNeedsThatManyTargetableCards() {
            Card source = createCreature("Source", CardColor.BLACK);
            List<CardEffect> effects = List.of(new PutCardsOntoBattlefieldEffect(
                    Subjects.targetGraveyardCards(null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2).exactly()));
            when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(true);
            gd.playerGraveyards.get(player1Id).add(createCreature("Own", CardColor.GREEN));
            gd.playerGraveyards.get(player2Id).add(createCreature("Foreign", CardColor.GREEN));

            assertThat(sut.hasRequiredGraveyardCardTargets(gd, source, effects, player1Id)).isFalse();

            gd.playerGraveyards.get(player1Id).add(createCreature("Own", CardColor.GREEN));

            assertThat(sut.hasRequiredGraveyardCardTargets(gd, source, effects, player1Id)).isTrue();
        }

        @Test
        @DisplayName("Exactly N from a single graveyard needs N in one graveyard")
        void exactlyNFromASingleGraveyardNeedsThemInOne() {
            Card source = createCreature("Source", CardColor.BLACK);
            List<CardEffect> effects = List.of(new PutCardsOntoBattlefieldEffect(Subjects.targetGraveyardCards(
                    null, GraveyardSearchScope.ALL_GRAVEYARDS, 2).fromASingleGraveyard().exactly()));
            when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(true);
            gd.playerGraveyards.get(player1Id).add(createCreature("Own", CardColor.GREEN));
            gd.playerGraveyards.get(player2Id).add(createCreature("Foreign", CardColor.GREEN));

            assertThat(sut.hasRequiredGraveyardCardTargets(gd, source, effects, player1Id)).isFalse();

            gd.playerGraveyards.get(player2Id).add(createCreature("Foreign", CardColor.GREEN));

            assertThat(sut.hasRequiredGraveyardCardTargets(gd, source, effects, player1Id)).isTrue();
        }

        @Test
        @DisplayName("Two cards returned that must share a creature type need such a pair in their controller's graveyard")
        void sharedCreatureTypeNeedsAPair() {
            Card source = createCreature("Source", CardColor.BLACK);
            CardPredicate creature = new CardTypePredicate(CardType.CREATURE);
            List<CardEffect> effects = List.of(
                    ReturnTargetCardsFromGraveyardToHandEffect.exactlyTwoSharingCreatureType(creature));
            Card first = createCreature("First", CardColor.GREEN);
            Card second = createCreature("Second", CardColor.GREEN);
            when(gameQueryService.targetableGraveyardCards(gd, player1Id, player1Id)).thenReturn(List.of(first, second));
            when(predicateEvaluationService.matchesCardPredicate(any(), eq(creature), isNull(), eq(gd))).thenReturn(true);

            assertThat(sut.hasRequiredGraveyardCardTargets(gd, source, effects, player1Id)).isFalse();

            when(gameQueryService.shareCreatureType(gd, first, second)).thenReturn(true);

            assertThat(sut.hasRequiredGraveyardCardTargets(gd, source, effects, player1Id)).isTrue();
        }

        @Test
        @DisplayName("An independent target group that must have a target needs a card matching its own filter")
        void requiredIndependentGroupNeedsAMatchingCard() {
            Card source = createCreature("Source", CardColor.BLACK);
            CardPredicate required = new CardTypePredicate(CardType.CREATURE);
            CardPredicate optional = new CardTypePredicate(CardType.ARTIFACT);
            List<CardEffect> effects = List.of(new ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffect(
                    List.of(required, optional),
                    List.of(GraveyardChoiceDestination.BATTLEFIELD, GraveyardChoiceDestination.BATTLEFIELD),
                    List.of("creature card", "artifact card"), List.of(1, 0), false));
            Card candidate = createCreature("Candidate", CardColor.GREEN);
            when(gameQueryService.targetableGraveyardCards(gd, player1Id, player1Id)).thenReturn(List.of(candidate));

            assertThat(sut.hasRequiredGraveyardCardTargets(gd, source, effects, player1Id)).isFalse();

            when(predicateEvaluationService.matchesCardPredicate(candidate, required, source.getId(), gd))
                    .thenReturn(true);

            assertThat(sut.hasRequiredGraveyardCardTargets(gd, source, effects, player1Id)).isTrue();
        }

        @Test
        @DisplayName("Cards returned to the battlefield need as many matching cards as must be targeted")
        void returnToBattlefieldNeedsItsMinimum() {
            Card source = createCreature("Source", CardColor.BLACK);
            CardPredicate creature = new CardTypePredicate(CardType.CREATURE);
            List<CardEffect> effects = List.of(
                    ReturnTargetCardsFromGraveyardToBattlefieldEffect.withTargetBounds(creature, 2, 2));
            Card first = createCreature("First", CardColor.GREEN);
            Card second = createCreature("Second", CardColor.GREEN);
            when(gameQueryService.targetableGraveyardCards(gd, player1Id, player1Id)).thenReturn(List.of(first, second));
            when(predicateEvaluationService.matchesCardPredicate(first, creature, source.getId(), gd, player1Id))
                    .thenReturn(true);

            assertThat(sut.hasRequiredGraveyardCardTargets(gd, source, effects, player1Id)).isFalse();

            when(predicateEvaluationService.matchesCardPredicate(second, creature, source.getId(), gd, player1Id))
                    .thenReturn(true);

            assertThat(sut.hasRequiredGraveyardCardTargets(gd, source, effects, player1Id)).isTrue();
        }

        @Test
        @DisplayName("Up to N cards returned to the battlefield need no card at all")
        void upToNReturnedToBattlefieldNeedsNoCard() {
            Card source = createCreature("Source", CardColor.BLACK);

            assertThat(sut.hasRequiredGraveyardCardTargets(gd, source,
                    List.of(ReturnTargetCardsFromGraveyardToBattlefieldEffect.withTargetBounds(
                            new CardTypePredicate(CardType.CREATURE), 2, 0)), player1Id)).isTrue();
        }

        @Test
        @DisplayName("Up to N needs no card at all")
        void upToNNeedsNoCard() {
            Card source = createCreature("Source", CardColor.BLACK);

            assertThat(sut.hasRequiredGraveyardCardTargets(gd, source,
                    List.of(putOnBottom(GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2)), player1Id)).isTrue();
        }
    }

    private Permanent addPermanent(UUID playerId, Card card) {
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        gd.playerBattlefields.get(playerId).add(perm);
        lenient().when(gameQueryService.findPermanentById(gd, perm.getId())).thenReturn(perm);
        return perm;
    }

    // ===== validateSpellTargetOnStack =====

    @Nested
    @DisplayName("validateSpellTargetOnStack")
    class ValidateSpellTargetOnStack {

        @Test
        @DisplayName("throws when targetId is null")
        void throwsWhenTargetIdIsNull() {
            assertThat(sut.checkSpellTargetOnStack(gd, null, null, player1Id).map(GameText::renderPublic))
                    .contains("Must target a spell on the stack");
        }

        @Test
        @DisplayName("accepts a spell target chosen before its cast's payment was asked, though it left the stack")
        void acceptsSpellTargetChosenBeforePayment() {
            UUID goneSpell = UUID.randomUUID();
            gd.castTargetsChosenBeforePayment.add(goneSpell);

            assertThat(sut.checkSpellTargetOnStack(gd, goneSpell, null, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("throws when spell is not on the stack")
        void throwsWhenSpellNotOnStack() {
            assertThat(sut.checkSpellTargetOnStack(gd, UUID.randomUUID(), null, player1Id).map(GameText::renderPublic))
                    .contains("Target must be a spell on the stack");
        }

        @Test
        @DisplayName("accepts a spell on the stack")
        void acceptsSpellOnStack() {
            Card spell = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(spell, player2Id);
            gd.stack.add(entry);

            assertThat(sut.checkSpellTargetOnStack(gd, spell.getId(), null, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("rejects an ability on the stack without HasTarget predicate")
        void rejectsAbilityWithoutHasTargetPredicate() {
            Card source = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, source, player2Id, "test", List.of());
            gd.stack.add(entry);

            assertThat(sut.checkSpellTargetOnStack(gd, entry.getTargetableId(), null, player1Id).map(GameText::renderPublic))
                    .contains("Target must be a spell on the stack");
        }

        @Test
        @DisplayName("accepts an ability on the stack when filter contains HasTarget predicate")
        void acceptsAbilityWithHasTargetPredicate() {
            Card source = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, source, player2Id, "test", List.of());
            gd.stack.add(entry);

            StackEntryPredicateTargetFilter filter = new StackEntryPredicateTargetFilter(
                    new StackEntryHasTargetPredicate(), "error");

            assertThat(sut.checkSpellTargetOnStack(gd, entry.getTargetableId(), filter, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("throws when stack entry predicate does not match")
        void throwsWhenPredicateDoesNotMatch() {
            Card spell = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(spell, player2Id);
            gd.stack.add(entry);

            StackEntryPredicateTargetFilter filter = new StackEntryPredicateTargetFilter(
                    new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL)),
                    "Must target an instant spell");

            assertThat(sut.checkSpellTargetOnStack(gd, spell.getId(), filter, player1Id).map(GameText::renderPublic))
                    .contains("Must target an instant spell");
        }

        @Test
        @DisplayName("passes when stack entry predicate matches")
        void passesWhenPredicateMatches() {
            Card spell = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(spell, player2Id);
            gd.stack.add(entry);

            StackEntryPredicateTargetFilter filter = new StackEntryPredicateTargetFilter(
                    new StackEntryTypeInPredicate(Set.of(StackEntryType.CREATURE_SPELL)),
                    "Must target a creature spell");

            assertThat(sut.checkSpellTargetOnStack(gd, spell.getId(), filter, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("rejects triggered ability without HasTarget predicate")
        void rejectsTriggeredAbilityWithoutHasTargetPredicate() {
            Card source = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = TestStackDoor.triggered(source, player2Id, "test", List.of());
            gd.stack.add(entry);

            assertThat(sut.checkSpellTargetOnStack(gd, entry.getTargetableId(), null, player1Id).map(GameText::renderPublic))
                    .contains("Target must be a spell on the stack");
        }

        @Test
        @DisplayName("accepts triggered ability with HasTarget predicate nested in AllOf")
        void acceptsAbilityWithNestedHasTargetPredicate() {
            Card source = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = TestStackDoor.triggered(source, player2Id, "test", List.of());
            gd.stack.add(entry);

            StackEntryPredicateTargetFilter filter = new StackEntryPredicateTargetFilter(
                    new StackEntryAllOfPredicate(List.of(
                            new StackEntryHasTargetPredicate(),
                            new StackEntryTypeInPredicate(Set.of(StackEntryType.TRIGGERED_ABILITY))
                    )), "error");

            assertThat(sut.checkSpellTargetOnStack(gd, entry.getTargetableId(), filter, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("accepts an ability targeting a permanent when the filter matches that permanent")
        void acceptsAbilityViaTargetsPermanentPredicate() {
            Card source = createCreature("Source", CardColor.GREEN);
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            StackEntry entry = new StackEntry(
                    StackEntryType.ACTIVATED_ABILITY, source, player2Id, "test", List.of(), target.getId(), source.getId());
            gd.stack.add(entry);

            StackEntryPredicateTargetFilter filter = new StackEntryPredicateTargetFilter(
                    new StackEntryTargetsPermanentPredicate(new PermanentIsCreaturePredicate()), "error");

            assertThat(sut.checkSpellTargetOnStack(gd, entry.getTargetableId(), filter, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("throws when HasTarget predicate present but target not found on stack")
        void throwsWhenHasTargetPredicateButTargetNotOnStack() {
            StackEntryPredicateTargetFilter filter = new StackEntryPredicateTargetFilter(
                    new StackEntryHasTargetPredicate(), "error");

            assertThat(sut.checkSpellTargetOnStack(gd, UUID.randomUUID(), filter, player1Id).map(GameText::renderPublic))
                    .contains("Target must be a spell or ability on the stack");
        }

        // ----- Ability-type filter admits abilities without a HasTarget predicate (Nimble Obstructionist) -----

        private StackEntryPredicateTargetFilter counterOpponentAbilityFilter() {
            return new StackEntryPredicateTargetFilter(
                    new StackEntryAllOfPredicate(List.of(
                            new StackEntryTypeInPredicate(Set.of(
                                    StackEntryType.ACTIVATED_ABILITY, StackEntryType.TRIGGERED_ABILITY)),
                            new StackEntryNotPredicate(new StackEntryControlledByPredicate()))),
                    "Target must be an activated or triggered ability you don't control.");
        }

        @Test
        @DisplayName("accepts an opponent's ability when the filter names an ability type (no HasTarget)")
        void acceptsAbilityViaAbilityTypeFilter() {
            Card source = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, source, player2Id, "test", List.of());
            gd.stack.add(entry);

            assertThat(sut.checkSpellTargetOnStack(gd, entry.getTargetableId(), counterOpponentAbilityFilter(), player1Id)).isEmpty();
        }

        @Test
        @DisplayName("rejects an activated ability the validator controls")
        void rejectsAbilityYouControl() {
            Card source = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, source, player1Id, "test", List.of());
            gd.stack.add(entry);

            assertThat(sut.checkSpellTargetOnStack(gd, entry.getTargetableId(), counterOpponentAbilityFilter(), player1Id).map(GameText::renderPublic))
                    .contains("Target must be an activated or triggered ability you don't control.");
        }

        @Test
        @DisplayName("rejects a spell when the filter requires an ability type")
        void rejectsSpellWhenAbilityTypeRequired() {
            Card spell = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(spell, player2Id);
            gd.stack.add(entry);

            assertThat(sut.checkSpellTargetOnStack(gd, spell.getId(), counterOpponentAbilityFilter(), player1Id).map(GameText::renderPublic))
                    .contains("Target must be an activated or triggered ability you don't control.");
        }
    }

    // ===== validateSpellTargeting =====

    @Nested
    @DisplayName("validateSpellTargeting")
    class ValidateSpellTargeting {

        @Test
        @DisplayName("throws when target is not a permanent or player")
        void throwsWhenTargetIsInvalid() {
            Card spell = createTargetingSpell("Burn", CardColor.RED);

            assertThat(sut.checkSpellTargeting(gd, spell, UUID.randomUUID(), null, player1Id).map(GameText::renderPublic))
                    .contains("Invalid target");
        }

        @Test
        @DisplayName("passes a target chosen before its cast's payment was asked, though it is gone now")
        void passesTargetChosenBeforePayment() {
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            UUID goneTarget = UUID.randomUUID();
            gd.castTargetsChosenBeforePayment.add(goneTarget);

            assertThat(sut.checkSpellTargeting(gd, spell, goneTarget, null, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("passes when targeting a valid permanent")
        void passesWhenTargetingValidPermanent() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Burn", CardColor.RED);

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("passes when targeting a player")
        void passesWhenTargetingPlayer() {
            Card spell = createTargetingSpell("Burn", CardColor.RED);

            assertThat(sut.checkSpellTargeting(gd, spell, player2Id, null, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("throws when target has shroud")
        void throwsWhenTargetHasShroud() {
            Permanent target = addPermanent(player2Id,
                    createCreatureWithKeyword("Shrouded Guy", CardColor.GREEN, Keyword.SHROUD));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            when(gameQueryService.hasKeyword(gd, target, Keyword.SHROUD)).thenReturn(true);

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has shroud and can't be targeted"));
        }

        @Test
        @DisplayName("throws when opponent's target has hexproof")
        void throwsWhenOpponentTargetHasHexproof() {
            Permanent target = addPermanent(player2Id,
                    createCreatureWithKeyword("Hexproof Guy", CardColor.GREEN, Keyword.HEXPROOF));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            when(gameQueryService.hasKeyword(gd, target, Keyword.SHROUD)).thenReturn(false);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            when(gameQueryService.hasKeyword(gd, target, Keyword.HEXPROOF)).thenReturn(true);

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has hexproof and can't be targeted"));
        }

        @Test
        @DisplayName("passes when own target has hexproof")
        void passesWhenOwnTargetHasHexproof() {
            Permanent target = addPermanent(player1Id,
                    createCreatureWithKeyword("Hexproof Guy", CardColor.GREEN, Keyword.HEXPROOF));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("throws when target has protection from spell color")
        void throwsWhenTargetHasProtectionFromSpellColor() {
            Permanent target = addPermanent(player2Id, createCreature("Crusader", CardColor.WHITE));
            Card spell = createTargetingSpell("Dark Bolt", CardColor.BLACK);
            protectFrom(target, CardColor.BLACK);

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has protection from black"));
        }

        @Test
        @DisplayName("throws when target can't be targeted by spell color")
        void throwsWhenTargetCantBeTargetedBySpellColor() {
            Permanent target = addPermanent(player2Id, createCreature("Strider", CardColor.GREEN));
            Card spell = createTargetingSpell("Blue Bolt", CardColor.BLUE);
            restrict(target, TargetingRestrictionEffect.fromSpellColors(Set.of(CardColor.BLUE)));

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("can't be the target of blue spells"));
        }

        @Test
        @DisplayName("throws when opponent's creature has a granted restriction against opponents' spells and abilities")
        void throwsWhenTargetHasCantBeTargetEffect() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            restrict(target, TargetingRestrictionEffect.opponentSpellsAndAbilities());

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("can't be the target of spells or abilities opponents control"));
        }

        @Test
        @DisplayName("passes when own creature has granted hexproof")
        void passesWhenOwnTargetHasCantBeTargetEffect() {
            Permanent target = addPermanent(player1Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("throws when player target has shroud")
        void throwsWhenPlayerTargetHasShroud() {
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            when(gameQueryService.playerHasShroud(gd, player2Id)).thenReturn(true);

            assertThat(sut.checkSpellTargeting(gd, spell, player2Id, null, player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has shroud and can't be targeted"));
        }

        @Test
        @DisplayName("throws when player predicate filter rejects target (OPPONENT targeting self)")
        void throwsWhenPlayerPredicateRejectsTarget() {
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            spell.setCastTimeTargetFilter(new PlayerPredicateTargetFilter(
                    new PlayerRelationPredicate(PlayerRelation.OPPONENT), "Must target an opponent"));

            assertThat(sut.checkSpellTargeting(gd, spell, player1Id, null, player1Id).map(GameText::renderPublic))
                    .contains("Must target an opponent");
        }

        @Test
        @DisplayName("passes when player predicate filter accepts target (OPPONENT targeting opponent)")
        void passesWhenPlayerPredicateAcceptsTarget() {
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            spell.setCastTimeTargetFilter(new PlayerPredicateTargetFilter(
                    new PlayerRelationPredicate(PlayerRelation.OPPONENT), "Must target an opponent"));

            assertThat(sut.checkSpellTargeting(gd, spell, player2Id, null, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("validates target filter on permanent target")
        void validatesTargetFilter() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Artifact Blast", CardColor.RED);
            spell.setCastTimeTargetFilter(new PermanentPredicateTargetFilter(
                    new PermanentIsArtifactPredicate(), "Target must be an artifact"));
            when(predicateEvaluationService.checkTargetFilter(any(), eq(target), any()))
                    .thenReturn(Optional.of(GameText.plain("Target must be an artifact")));

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id).map(GameText::renderPublic))
                    .contains("Target must be an artifact");
        }

        @Test
        @DisplayName("throws when target has protection from source card type")
        void throwsWhenTargetHasProtectionFromSourceCardType() {
            Permanent target = addPermanent(player2Id, createCreature("Protected", CardColor.WHITE));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            when(gameQueryService.hasProtectionFromSource(gd, target, spell, player1Id)).thenReturn(true);
            when(gameQueryService.hasProtectionFromSourceCardTypes(gd, target, spell)).thenReturn(true);

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has protection from"));
        }

        @Test
        @DisplayName("throws when target can't be targeted by non-color sources")
        void throwsWhenTargetCantBeTargetedByNonColorSources() {
            Permanent target = addPermanent(player2Id, createCreature("Gaea's Revenge", CardColor.GREEN));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            restrict(target, TargetingRestrictionEffect.fromNonColorSources(CardColor.GREEN));

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("can't be the target of non-green spells or abilities"));
        }

        @Test
        @DisplayName("names a face-down target its controller can't target only to that controller (CR 708.5, 708.6)")
        void namesFaceDownTargetOnlyToItsController() {
            Permanent target = addPermanent(player1Id, createCreature("Gaea's Revenge", CardColor.GREEN));
            target.setFaceDown(2, 2, Set.of(CardType.CREATURE));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            restrict(target, TargetingRestrictionEffect.fromNonColorSources(CardColor.GREEN));

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id))
                    .hasValueSatisfying(reason -> {
                        assertThat(reason.renderFor(player1Id))
                                .isEqualTo("Gaea's Revenge can't be the target of non-green spells or abilities");
                        assertThat(reason.renderFor(player2Id))
                                .isEqualTo("a face-down permanent can't be the target of non-green spells or abilities");
                        assertThat(reason.renderPublic())
                                .isEqualTo("a face-down permanent can't be the target of non-green spells or abilities");
                    });
        }

        @Test
        @DisplayName("keeps the references of an effect validator's reason when it rejects the target")
        void keepsReferencesOfEffectValidatorReason() {
            Permanent target = addPermanent(player2Id, createCreature("Grizzly Bears", CardColor.GREEN));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            GameText reason = GameText.of(new GameText.ObjectRef(target.getCard(), "a face-down permanent",
                    Set.of(player2Id)), " has protection from red");
            when(targetValidationService.checkEffectTargets(any(), any())).thenReturn(Optional.of(reason));

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id)).contains(reason);
        }

        @Test
        @DisplayName("throws when opponent player target has hexproof")
        void throwsWhenOpponentPlayerTargetHasHexproof() {
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            when(gameQueryService.playerHasHexproof(gd, player2Id)).thenReturn(true);

            assertThat(sut.checkSpellTargeting(gd, spell, player2Id, null, player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has hexproof and can't be targeted"));
        }

        @Test
        @DisplayName("throws when player-only spell targets a permanent")
        void throwsWhenPlayerOnlySpellTargetsPermanent() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card spell = new Card();
            spell.setName("Traumatize");
            spell.setType(CardType.SORCERY);
            spell.setManaCost("{3}{U}{U}");
            spell.setColor(CardColor.BLUE);
            spell.addSpellEffect(new MillEffect(2, Subjects.targetPlayer()));

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id).map(GameText::renderPublic))
                    .contains("This spell can only target players");
        }

        @Test
        @DisplayName("passes when player-only spell targets a player")
        void passesWhenPlayerOnlySpellTargetsPlayer() {
            Card spell = new Card();
            spell.setName("Traumatize");
            spell.setType(CardType.SORCERY);
            spell.setManaCost("{3}{U}{U}");
            spell.setColor(CardColor.BLUE);
            spell.addSpellEffect(new MillEffect(2, Subjects.targetPlayer()));

            assertThat(sut.checkSpellTargeting(gd, spell, player2Id, null, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("throws when permanent-only spell targets a player")
        void throwsWhenPermanentOnlySpellTargetsPlayer() {
            Card spell = new Card();
            spell.setName("Destroy");
            spell.setType(CardType.INSTANT);
            spell.setManaCost("{B}");
            spell.setColor(CardColor.BLACK);
            spell.addSpellEffect(new DestroyTargetPermanentEffect());

            assertThat(sut.checkSpellTargeting(gd, spell, player2Id, null, player1Id).map(GameText::renderPublic))
                    .contains("This spell cannot target players");
        }

        @Test
        @DisplayName("passes when permanent-only spell targets a permanent")
        void passesWhenPermanentOnlySpellTargetsPermanent() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card spell = new Card();
            spell.setName("Destroy");
            spell.setType(CardType.INSTANT);
            spell.setManaCost("{B}");
            spell.setColor(CardColor.BLACK);
            spell.addSpellEffect(new DestroyTargetPermanentEffect());

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("passes when any-target spell targets a permanent")
        void passesWhenAnyTargetSpellTargetsPermanent() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Lightning Bolt", CardColor.RED);

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("passes when any-target spell targets a player")
        void passesWhenAnyTargetSpellTargetsPlayer() {
            Card spell = createTargetingSpell("Lightning Bolt", CardColor.RED);

            assertThat(sut.checkSpellTargeting(gd, spell, player2Id, null, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("throws when any-target effect has a permanent-only target filter")
        void throwsWhenAnyTargetEffectHasPermanentOnlyFilter() {
            Card spell = createTargetingSpell("Filtered Burn", CardColor.RED);
            spell.target(new PermanentPredicateTargetFilter(
                    new PermanentIsCreaturePredicate(), "Target must be a creature"));

            assertThat(sut.checkSpellTargeting(gd, spell, player2Id, null, player1Id).map(GameText::renderPublic))
                    .contains("This spell cannot target players");
        }

        @Test
        @DisplayName("passes when modal spell with permanent-targeting mode targets a permanent")
        void passesWhenModalSpellWithPermanentModeTargetsPermanent() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createModalSpell("Crushing Canopy", CardColor.GREEN,
                    new DestroyTargetPermanentEffect(), new DestroyTargetPermanentEffect());

            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id, true, 0)).isEmpty();
        }

        @Test
        @DisplayName("passes when modal spell with player-targeting mode targets a player")
        void passesWhenModalSpellWithPlayerModeTargetsPlayer() {
            Card spell = createModalSpell("Modal Burn", CardColor.RED,
                    new DestroyTargetPermanentEffect(), DealDamageEffect.to(Subjects.targetPlayer(), 3));

            assertThat(sut.checkSpellTargeting(gd, spell, player2Id, null, player1Id, true, 0)).isEmpty();
        }

        @Test
        @DisplayName("passes when modal spell with counter mode targets a permanent")
        void passesWhenModalSpellWithCounterAndBounceModeTargetsPermanent() {
            Permanent target = addPermanent(player2Id, createCreature("Artifact Creature", CardColor.BLUE));
            Card spell = createModalSpell("Steel Sabotage", CardColor.BLUE,
                    new CounterSpellEffect(), ReturnToHandEffect.target());

            // Bounce mode: needsTarget=true, targeting a permanent
            assertThat(sut.checkSpellTargeting(gd, spell, target.getId(), null, player1Id, true, 0)).isEmpty();
        }
    }

    // ===== validateActivatedAbilityTargeting =====

    @Nested
    @DisplayName("validateActivatedAbilityTargeting")
    class ValidateActivatedAbilityTargeting {

        @Test
        @DisplayName("Judges a gained ability's target filter and declared targets under its gain link")
        void judgesGainedAbilityTargetsUnderItsGainLink() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card sourceCard = createCreature("Source", CardColor.RED);
            String gainLink = LinkedScope.gainLink(UUID.randomUUID());
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test",
                    new PermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "Creature"))
                    .withGainLink(gainLink);

            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability, List.of(),
                    target.getId(), null, sourceCard, 0)).isEmpty();

            verify(predicateEvaluationService).checkTargetFilter(any(), eq(target),
                    org.mockito.ArgumentMatchers.argThat(context -> gainLink.equals(context.gainLink())));
            verify(targetValidationService).checkEffectTargets(eq(List.of()),
                    org.mockito.ArgumentMatchers.argThat(context -> gainLink.equals(context.gainLink())));
        }

        @Test
        @DisplayName("Judges a gained ability's player filter under its gain link")
        void judgesGainedAbilityPlayerFilterUnderItsGainLink() {
            Card sourceCard = createCreature("Source", CardColor.RED);
            Permanent source = addPermanent(player1Id, sourceCard);
            source.recordAsEntersPlayerChoice(null, List.of(player2Id));
            String gainLink = LinkedScope.gainLink(UUID.randomUUID());
            lenient().when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test",
                    new com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter(
                            new PlayerChosenBySourcePredicate(), "Target must be the chosen player"));

            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability, List.of(),
                    player2Id, null, sourceCard, 0)).isEmpty();
            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id,
                    ability.withGainLink(gainLink), List.of(), player2Id, null, sourceCard, 0).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Target must be the chosen player"));
        }

        @Test
        @DisplayName("passes with valid permanent target")
        void passesWithValidTarget() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card sourceCard = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test");

            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability, List.of(),
                    target.getId(), null, sourceCard, 0)).isEmpty();
        }

        @Test
        @DisplayName("throws when target has shroud")
        void throwsWhenTargetHasShroud() {
            Permanent target = addPermanent(player2Id,
                    createCreatureWithKeyword("Shrouded", CardColor.GREEN, Keyword.SHROUD));
            Card sourceCard = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test");
            when(gameQueryService.hasKeyword(gd, target, Keyword.SHROUD)).thenReturn(true);

            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability,
                    List.of(), target.getId(), null, sourceCard, 0).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has shroud and can't be targeted"));
        }

        @Test
        @DisplayName("throws when opponent's target has hexproof")
        void throwsWhenOpponentTargetHasHexproof() {
            Permanent target = addPermanent(player2Id,
                    createCreatureWithKeyword("Hexproof Guy", CardColor.GREEN, Keyword.HEXPROOF));
            Card sourceCard = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test");
            when(gameQueryService.hasKeyword(gd, target, Keyword.SHROUD)).thenReturn(false);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            when(gameQueryService.hasKeyword(gd, target, Keyword.HEXPROOF)).thenReturn(true);

            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability,
                    List.of(), target.getId(), null, sourceCard, 0).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has hexproof and can't be targeted"));
        }

        @Test
        @DisplayName("passes when own target has hexproof")
        void passesWhenOwnTargetHasHexproof() {
            Permanent target = addPermanent(player1Id,
                    createCreatureWithKeyword("Hexproof Guy", CardColor.GREEN, Keyword.HEXPROOF));
            Card sourceCard = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test");
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability, List.of(),
                    target.getId(), null, sourceCard, 0)).isEmpty();
        }

        @Test
        @DisplayName("throws when opponent's target has a granted restriction against opponents' spells and abilities")
        void throwsWhenTargetHasCantBeTargetEffect() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card sourceCard = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test");
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            restrict(target, TargetingRestrictionEffect.opponentSpellsAndAbilities());

            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability,
                    List.of(), target.getId(), null, sourceCard, 0).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("can't be the target of spells or abilities opponents control"));
        }

        @Test
        @DisplayName("validates ability target filter on permanent")
        void validatesAbilityTargetFilter() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card sourceCard = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test",
                    new PermanentPredicateTargetFilter(new PermanentIsArtifactPredicate(), "Target must be an artifact"));
            doReturn(Optional.of(GameText.plain("Target must be an artifact")))
                    .when(predicateEvaluationService).checkTargetFilter(any(), eq(target), any());

            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability,
                    List.of(), target.getId(), null, sourceCard, 0).map(GameText::renderPublic))
                    .contains("Target must be an artifact");
        }

        @Test
        @DisplayName("throws when OPPONENT predicate targets self")
        void throwsWhenOpponentPredicateTargetsSelf() {
            Card sourceCard = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test",
                    new PlayerPredicateTargetFilter(
                            new PlayerRelationPredicate(PlayerRelation.OPPONENT), "Must target an opponent"));

            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability,
                    List.of(), player1Id, null, sourceCard, 0).map(GameText::renderPublic))
                    .contains("Must target an opponent");
        }

        @Test
        @DisplayName("throws when AnyTarget OPPONENT predicate targets self")
        void throwsWhenAnyTargetOpponentPredicateTargetsSelf() {
            Card sourceCard = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test",
                    new AnyTargetPredicateTargetFilter(
                            new PermanentIsCreaturePredicate(),
                            new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                            "Target must be an opponent or a permanent an opponent controls"));

            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability,
                    List.of(), player1Id, null, sourceCard, 0).map(GameText::renderPublic))
                    .contains("Target must be an opponent or a permanent an opponent controls");
        }

        @Test
        @DisplayName("throws when SELF predicate targets opponent")
        void throwsWhenSelfPredicateTargetsOpponent() {
            Card sourceCard = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test",
                    new PlayerPredicateTargetFilter(
                            new PlayerRelationPredicate(PlayerRelation.SELF), "Must target yourself"));

            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability,
                    List.of(), player2Id, null, sourceCard, 0).map(GameText::renderPublic))
                    .contains("Must target yourself");
        }

        @Test
        @DisplayName("throws when player target has shroud")
        void throwsWhenPlayerTargetHasShroud() {
            Card sourceCard = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test");
            when(gameQueryService.playerHasShroud(gd, player2Id)).thenReturn(true);

            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability,
                    List.of(), player2Id, null, sourceCard, 0).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has shroud and can't be targeted"));
        }

        @Test
        @DisplayName("throws when target can't be targeted by non-color sources")
        void throwsWhenTargetCantBeTargetedByNonColorSources() {
            Permanent target = addPermanent(player2Id, createCreature("Gaea's Revenge", CardColor.GREEN));
            Card sourceCard = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test");
            restrict(target, TargetingRestrictionEffect.fromNonColorSources(CardColor.GREEN));

            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability,
                    List.of(), target.getId(), null, sourceCard, 0).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("can't be the target of non-green spells or abilities"));
        }

        @Test
        @DisplayName("passes when targetId is null")
        void passesWhenTargetIsNull() {
            Card sourceCard = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test");

            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability, List.of(),
                    null, null, sourceCard, 0)).isEmpty();
        }

        @Test
        @DisplayName("throws when opponent player target has hexproof")
        void throwsWhenOpponentPlayerTargetHasHexproof() {
            Card sourceCard = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test");
            when(gameQueryService.playerHasHexproof(gd, player2Id)).thenReturn(true);

            assertThat(sut.checkActivatedAbilityTargeting(gd, player1Id, ability,
                    List.of(), player2Id, null, sourceCard, 0).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has hexproof and can't be targeted"));
        }
    }

    // ===== validateMultiTargetAbility =====

    @Nested
    @DisplayName("validateMultiTargetAbility")
    class ValidateMultiTargetAbility {

        @Test
        @DisplayName("throws when too few targets")
        void throwsWhenTooFewTargets() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test", List.of(), 2, 3);
            Permanent p1 = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(p1.getId()), source).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must target between 2 and 3 targets"));
        }

        @Test
        @DisplayName("throws when too many targets")
        void throwsWhenTooManyTargets() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test", List.of(), 1, 2);
            Permanent p1 = addPermanent(player2Id, createCreature("Bear1", CardColor.GREEN));
            Permanent p2 = addPermanent(player2Id, createCreature("Bear2", CardColor.GREEN));
            Permanent p3 = addPermanent(player2Id, createCreature("Bear3", CardColor.GREEN));

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(p1.getId(), p2.getId(), p3.getId()), source).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must target between 1 and 2 targets"));
        }

        @Test
        @DisplayName("X-scaled ability throws when more targets than the paid X are chosen")
        void throwsWhenMoreTargetsThanPaidX() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{X}", List.of(), "test",
                    null, null, null, null, List.of(), 0, 100).withXScaledTargets();
            Permanent p1 = addPermanent(player2Id, createCreature("Bear1", CardColor.GREEN));
            Permanent p2 = addPermanent(player2Id, createCreature("Bear2", CardColor.GREEN));

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(p1.getId(), p2.getId()), source, 1).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must target between 0 and 1 targets"));
        }

        @Test
        @DisplayName("X-scaled ability accepts exactly the paid X targets")
        void acceptsExactlyPaidXTargets() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{X}", List.of(), "test",
                    null, null, null, null, List.of(), 0, 100).withXScaledTargets();
            Permanent p1 = addPermanent(player2Id, createCreature("Bear1", CardColor.GREEN));
            Permanent p2 = addPermanent(player2Id, createCreature("Bear2", CardColor.GREEN));

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability, List.of(p1.getId(), p2.getId()), source, 2)).isEmpty();
        }

        @Test
        @DisplayName("throws when targets are duplicated")
        void throwsWhenDuplicateTargets() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test", List.of(), 1, 3);
            Permanent p1 = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(p1.getId(), p1.getId()), source).map(GameText::renderPublic))
                    .contains("All targets must be different");
        }

        @Test
        @DisplayName("throws when target list is null")
        void throwsWhenNullTargets() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test", List.of(), 1, 3);

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability, null, source).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must target between"));
        }

        @Test
        @DisplayName("passes with valid distinct targets")
        void passesWithValidTargets() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test", List.of(), 1, 3);
            Permanent p1 = addPermanent(player2Id, createCreature("Bear1", CardColor.GREEN));
            Permanent p2 = addPermanent(player2Id, createCreature("Bear2", CardColor.GREEN));

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(p1.getId(), p2.getId()), source)).isEmpty();
        }

        @Test
        @DisplayName("accepts creatures that share a creature type")
        void acceptsCreaturesSharingType() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{4}", List.of(), "test", List.of(), 2, 2)
                    .withMultiTargetConstraint(
                            com.github.laxika.magicalvibes.model.MultiTargetConstraint.SHARE_CREATURE_TYPES);
            Permanent first = addPermanent(player1Id, createCreature("First", CardColor.GREEN));
            Permanent second = addPermanent(player1Id, createCreature("Second", CardColor.GREEN));
            when(gameQueryService.shareCreatureType(gd, first, second)).thenReturn(true);

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(first.getId(), second.getId()), source)).isEmpty();
        }

        @Test
        @DisplayName("rejects creatures that do not share a creature type")
        void rejectsCreaturesWithoutSharedType() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{4}", List.of(), "test", List.of(), 2, 2)
                    .withMultiTargetConstraint(
                            com.github.laxika.magicalvibes.model.MultiTargetConstraint.SHARE_CREATURE_TYPES);
            Permanent first = addPermanent(player1Id, createCreature("First", CardColor.GREEN));
            Permanent second = addPermanent(player1Id, createCreature("Second", CardColor.GREEN));

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(first.getId(), second.getId()), source).map(GameText::renderPublic))
                    .contains("Chosen creatures must share a creature type");
        }

        @Test
        @DisplayName("accepts one artifact, one creature, and one land in any order")
        void acceptsOneArtifactCreatureAndLand() {
            Card artifactCard = new Card();
            artifactCard.setType(CardType.ARTIFACT);
            Card creatureCard = createCreature("Bear", CardColor.GREEN);
            Card landCard = new Card();
            landCard.setType(CardType.LAND);
            Permanent artifact = addPermanent(player2Id, artifactCard);
            Permanent creature = addPermanent(player2Id, creatureCard);
            Permanent land = addPermanent(player2Id, landCard);
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test", List.of(), 0, 3)
                    .withMultiTargetConstraint(
                            com.github.laxika.magicalvibes.model.MultiTargetConstraint
                                    .AT_MOST_ONE_ARTIFACT_ONE_CREATURE_AND_ONE_LAND);

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(land.getId(), creature.getId(), artifact.getId()), source)).isEmpty();
        }

        @Test
        @DisplayName("rejects two artifacts for artifact, creature, and land slots")
        void rejectsTwoArtifacts() {
            Card firstCard = new Card();
            firstCard.setType(CardType.ARTIFACT);
            Card secondCard = new Card();
            secondCard.setType(CardType.ARTIFACT);
            Permanent first = addPermanent(player2Id, firstCard);
            Permanent second = addPermanent(player2Id, secondCard);
            when(gameQueryService.isArtifact(gd, first)).thenReturn(true);
            when(gameQueryService.isArtifact(gd, second)).thenReturn(true);

            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test", List.of(), 0, 3)
                    .withMultiTargetConstraint(
                            com.github.laxika.magicalvibes.model.MultiTargetConstraint
                                    .AT_MOST_ONE_ARTIFACT_ONE_CREATURE_AND_ONE_LAND);

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(first.getId(), second.getId()), source).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("at most one artifact"));
        }

        @Test
        @DisplayName("throws when permanent target has shroud")
        void throwsWhenPermanentTargetHasShroud() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test", List.of(), 1, 2);
            Permanent p1 = addPermanent(player2Id,
                    createCreatureWithKeyword("Shrouded", CardColor.GREEN, Keyword.SHROUD));
            when(gameQueryService.hasKeyword(gd, p1, Keyword.SHROUD)).thenReturn(true);

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(p1.getId()), source).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has shroud and can't be targeted"));
        }

        @Test
        @DisplayName("throws when opponent's permanent has hexproof")
        void throwsWhenOpponentPermanentHasHexproof() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test", List.of(), 1, 2);
            Permanent p1 = addPermanent(player2Id,
                    createCreatureWithKeyword("Hexproof Guy", CardColor.GREEN, Keyword.HEXPROOF));
            when(gameQueryService.hasKeyword(gd, p1, Keyword.SHROUD)).thenReturn(false);
            when(gameQueryService.findPermanentController(gd, p1.getId())).thenReturn(player2Id);
            when(gameQueryService.hasKeyword(gd, p1, Keyword.HEXPROOF)).thenReturn(true);

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(p1.getId()), source).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has hexproof and can't be targeted"));
        }

        @Test
        @DisplayName("passes when own permanent has hexproof")
        void passesWhenOwnPermanentHasHexproof() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test", List.of(), 1, 2);
            Permanent p1 = addPermanent(player1Id,
                    createCreatureWithKeyword("Hexproof Guy", CardColor.GREEN, Keyword.HEXPROOF));
            when(gameQueryService.findPermanentController(gd, p1.getId())).thenReturn(player1Id);

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(p1.getId()), source)).isEmpty();
        }

        @Test
        @DisplayName("throws when permanent target is invalid")
        void throwsWhenInvalidPermanentTarget() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test", List.of(), 1, 2);

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(UUID.randomUUID()), source).map(GameText::renderPublic))
                    .contains("Invalid target");
        }

        @Test
        @DisplayName("throws when player target has shroud")
        void throwsWhenPlayerTargetHasShroud() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test",
                    List.of(new PlayerPredicateTargetFilter(
                            new PlayerRelationPredicate(PlayerRelation.ANY), "target player")),
                    1, 1);
            when(gameQueryService.playerHasShroud(gd, player2Id)).thenReturn(true);

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(player2Id), source).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has shroud and can't be targeted"));
        }

        @Test
        @DisplayName("throws when OPPONENT filter but targeting self")
        void throwsWhenOpponentFilterTargetsSelf() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test",
                    List.of(new PlayerPredicateTargetFilter(
                            new PlayerRelationPredicate(PlayerRelation.OPPONENT), "Must target an opponent")),
                    1, 1);

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(player1Id), source).map(GameText::renderPublic))
                    .contains("Must target an opponent");
        }

        @Test
        @DisplayName("throws when SELF filter but targeting opponent")
        void throwsWhenSelfFilterTargetsOpponent() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test",
                    List.of(new PlayerPredicateTargetFilter(
                            new PlayerRelationPredicate(PlayerRelation.SELF), "Must target yourself")),
                    1, 1);

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(player2Id), source).map(GameText::renderPublic))
                    .contains("Must target yourself");
        }

        @Test
        @DisplayName("throws when opponent's creature has a granted restriction against opponents' spells and abilities")
        void throwsWhenTargetHasCantBeTargetEffect() {
            Card source = createCreature("Source", CardColor.RED);
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test", List.of(), 1, 2);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            restrict(target, TargetingRestrictionEffect.opponentSpellsAndAbilities());

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(target.getId()), source).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("can't be the target of spells or abilities opponents control"));
        }

        @Test
        @DisplayName("validates per-position target filter")
        void validatesPerPositionFilter() {
            Card source = createCreature("Source", CardColor.RED);
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test",
                    List.of(new PermanentPredicateTargetFilter(
                            new PermanentIsArtifactPredicate(), "Target must be an artifact")),
                    1, 1);
            when(predicateEvaluationService.checkTargetFilter(any(), eq(target), any()))
                    .thenReturn(Optional.of(GameText.plain("Target must be an artifact")));

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(target.getId()), source).map(GameText::renderPublic))
                    .contains("Target must be an artifact");
        }

        @Test
        @DisplayName("throws when target can't be targeted by non-color sources")
        void throwsWhenTargetCantBeTargetedByNonColorSources() {
            Card source = createCreature("Source", CardColor.RED);
            Permanent target = addPermanent(player2Id, createCreature("Gaea's Revenge", CardColor.GREEN));
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test", List.of(), 1, 2);
            restrict(target, TargetingRestrictionEffect.fromNonColorSources(CardColor.GREEN));

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(target.getId()), source).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("can't be the target of non-green spells or abilities"));
        }

        @Test
        @DisplayName("throws when one of several targets has protection from a color of the source")
        void throwsWhenOneTargetHasProtectionFromSourceColor() {
            Card source = createCreature("Source", CardColor.RED);
            Permanent legal = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Permanent protectedTarget = addPermanent(player2Id, createCreature("Knight", CardColor.WHITE));
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test", List.of(), 1, 2);
            protectFrom(protectedTarget, CardColor.RED);

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(legal.getId(), protectedTarget.getId()), source).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has protection from red"));
        }

        @Test
        @DisplayName("throws when one of several targets can't be the target of opponents' abilities")
        void throwsWhenOneTargetCantBeTargetOfOpponentAbilities() {
            Card source = createCreature("Source", CardColor.RED);
            Permanent target = addPermanent(player2Id, createCreature("Shanna", CardColor.GREEN));
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test", List.of(), 1, 2);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            restrict(target, TargetingRestrictionEffect.opponentAbilities());

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(target.getId()), source).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("can't be the target of abilities opponents control"));
        }

        @Test
        @DisplayName("throws when player position filter gets non-player target")
        void throwsWhenPlayerPositionFilterGetsNonPlayerTarget() {
            Card source = createCreature("Source", CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}", List.of(), "test",
                    List.of(new PlayerPredicateTargetFilter(
                            new PlayerRelationPredicate(PlayerRelation.ANY), "target player")),
                    1, 1);

            assertThat(sut.checkMultiTargetAbility(gd, player1Id, ability,
                    List.of(UUID.randomUUID()), source).map(GameText::renderPublic))
                    .contains("Invalid player target");
        }
    }

    // ===== validateMultiSpellTargets =====

    @Nested
    @DisplayName("validateMultiSpellTargets")
    class ValidateMultiSpellTargets {

        private Card createMultiTargetSpell(int minTargets, int maxTargets) {
            Card card = new Card();
            card.setName("Multi Target Spell");
            card.setType(CardType.SORCERY);
            card.setManaCost("{R}");
            card.setColor(CardColor.RED);
            card.target(null, minTargets, maxTargets)
                    .addSpellEffect(DealDamageEffect.toAnyTarget(2));
            return card;
        }

        @Test
        @DisplayName("throws when too few targets")
        void throwsWhenTooFewTargets() {
            Card spell = createMultiTargetSpell(2, 3);
            Permanent p1 = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));

            assertThat(sut.checkMultiSpellTargets(gd, spell, List.of(p1.getId()), player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must target between 2 and 3 targets"));
        }

        @Test
        @DisplayName("counts no target for the groups a reflexive or triggered ability of the card chooses")
        void leavesOutTheTargetsOfOtherAbilities() {
            Card spell = createMultiTargetSpell(1, 1);
            CardEffect reflexive = DealDamageEffect.toAnyTarget(3);
            spell.addSpellEffect(new QueueReflexiveAbilityEffect(reflexive));
            spell.target(null, 1, 1).bindEffect(reflexive);
            spell.target(null, 1, 1).addTrigger(Triggers.youCycleThisCard(), DealDamageEffect.toAnyTarget(1));
            UUID first = addPermanent(player2Id, createCreature("Bear1", CardColor.GREEN)).getId();
            UUID second = addPermanent(player2Id, createCreature("Bear2", CardColor.GREEN)).getId();

            assertThat(sut.spellTargetGroupBounds(gd, spell, player1Id, 0, false)).containsExactly(
                    new TargetLegalityService.TargetGroupBounds(0, 1, 1),
                    new TargetLegalityService.TargetGroupBounds(1, 0, 0),
                    new TargetLegalityService.TargetGroupBounds(2, 0, 0));
            assertThat(sut.checkMultiSpellTargets(gd, spell, List.of(first, second), player1Id)
                    .map(GameText::renderPublic)).isPresent();
        }

        @Test
        @DisplayName("throws when too many targets")
        void throwsWhenTooManyTargets() {
            Card spell = createMultiTargetSpell(1, 2);
            Permanent p1 = addPermanent(player2Id, createCreature("Bear1", CardColor.GREEN));
            Permanent p2 = addPermanent(player2Id, createCreature("Bear2", CardColor.GREEN));
            Permanent p3 = addPermanent(player2Id, createCreature("Bear3", CardColor.GREEN));

            assertThat(sut.checkMultiSpellTargets(gd, spell,
                    List.of(p1.getId(), p2.getId(), p3.getId()), player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must target between 1 and 2 targets"));
        }

        @Test
        @DisplayName("throws when targets are duplicated")
        void throwsWhenDuplicateTargets() {
            Card spell = createMultiTargetSpell(1, 3);
            Permanent p1 = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));

            assertThat(sut.checkMultiSpellTargets(gd, spell,
                    List.of(p1.getId(), p1.getId()), player1Id).map(GameText::renderPublic))
                    .contains("All targets must be different");
        }

        @Test
        @DisplayName("throws when target is not on battlefield")
        void throwsWhenTargetNotOnBattlefield() {
            Card spell = createMultiTargetSpell(1, 2);

            assertThat(sut.checkMultiSpellTargets(gd, spell,
                    List.of(UUID.randomUUID()), player1Id).map(GameText::renderPublic))
                    .contains("Invalid target");
        }

        @Test
        @DisplayName("throws when player target not allowed by spell effects")
        void throwsWhenPlayerTargetNotAllowed() {
            Card spell = new Card();
            spell.setName("Creature Only");
            spell.setType(CardType.SORCERY);
            spell.setManaCost("{R}");
            spell.setColor(CardColor.RED);
            spell.target(null, 1, 2);

            assertThat(sut.checkMultiSpellTargets(gd, spell,
                    List.of(player2Id), player1Id).map(GameText::renderPublic))
                    .contains("This spell cannot target players");
        }

        @Test
        @DisplayName("passes with valid creature targets")
        void passesWithValidCreatureTargets() {
            Card spell = createMultiTargetSpell(1, 3);
            Permanent p1 = addPermanent(player2Id, createCreature("Bear1", CardColor.GREEN));
            Permanent p2 = addPermanent(player2Id, createCreature("Bear2", CardColor.GREEN));
            when(gameQueryService.isCreature(gd, p1)).thenReturn(true);
            when(gameQueryService.isCreature(gd, p2)).thenReturn(true);

            assertThat(sut.checkMultiSpellTargets(gd, spell, List.of(p1.getId(), p2.getId()), player1Id)).isEmpty();
        }

        @Test
        @DisplayName("passes when targeting player with spell that allows it")
        void passesWhenTargetingPlayerWithAllowedSpell() {
            Card spell = createMultiTargetSpell(1, 2);

            assertThat(sut.checkMultiSpellTargets(gd, spell, List.of(player2Id), player1Id)).isEmpty();
        }

        @Test
        @DisplayName("explicit permanent group rejects player allowed by a bound effect")
        void explicitPermanentGroupRejectsPlayerAllowedByBoundEffect() {
            Card spell = new Card();
            spell.setName("Creature Targets");
            spell.setType(CardType.SORCERY);
            spell.target(new PermanentPredicateTargetFilter(
                            new PermanentIsCreaturePredicate(), "Targets must be creatures"), 0, 3)
                    .addSpellEffect(DealDamageEffect.toEachTarget(new Fixed(1)));

            assertThat(sut.checkMultiSpellTargets(
                    gd, spell, List.of(player2Id), player1Id, 0, false,
                    spell.getCastingCostsAndSpellEffects(), List.of(1)).map(GameText::renderPublic))
                    .contains("This spell cannot target players");
        }

        @Test
        @DisplayName("throws when target has shroud")
        void throwsWhenTargetHasShroud() {
            Card spell = createMultiTargetSpell(1, 2);
            Permanent target = addPermanent(player2Id,
                    createCreatureWithKeyword("Shrouded", CardColor.GREEN, Keyword.SHROUD));
            when(gameQueryService.isCreature(gd, target)).thenReturn(true);
            when(gameQueryService.hasKeyword(gd, target, Keyword.SHROUD)).thenReturn(true);

            assertThat(sut.checkMultiSpellTargets(gd, spell,
                    List.of(target.getId()), player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has shroud and can't be targeted"));
        }

        @Test
        @DisplayName("throws when opponent's target has hexproof")
        void throwsWhenOpponentTargetHasHexproof() {
            Card spell = createMultiTargetSpell(1, 2);
            Permanent target = addPermanent(player2Id,
                    createCreatureWithKeyword("Hexproof Guy", CardColor.GREEN, Keyword.HEXPROOF));
            when(gameQueryService.isCreature(gd, target)).thenReturn(true);
            when(gameQueryService.hasKeyword(gd, target, Keyword.SHROUD)).thenReturn(false);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            when(gameQueryService.hasKeyword(gd, target, Keyword.HEXPROOF)).thenReturn(true);

            assertThat(sut.checkMultiSpellTargets(gd, spell,
                    List.of(target.getId()), player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has hexproof and can't be targeted"));
        }

        @Test
        @DisplayName("throws when target has protection from spell color")
        void throwsWhenTargetHasProtectionFromColor() {
            Card spell = createMultiTargetSpell(1, 2);
            spell.setColor(CardColor.BLACK);
            Permanent target = addPermanent(player2Id, createCreature("Crusader", CardColor.WHITE));
            when(gameQueryService.isCreature(gd, target)).thenReturn(true);
            protectFrom(target, CardColor.BLACK);

            assertThat(sut.checkMultiSpellTargets(gd, spell,
                    List.of(target.getId()), player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has protection from black"));
        }

        @Test
        @DisplayName("throws when target can't be targeted by spell color")
        void throwsWhenTargetCantBeTargetedBySpellColor() {
            Card spell = createMultiTargetSpell(1, 2);
            spell.setColor(CardColor.BLUE);
            Permanent target = addPermanent(player2Id, createCreature("Strider", CardColor.GREEN));
            when(gameQueryService.isCreature(gd, target)).thenReturn(true);
            restrict(target, TargetingRestrictionEffect.fromSpellColors(Set.of(CardColor.BLUE)));

            assertThat(sut.checkMultiSpellTargets(gd, spell,
                    List.of(target.getId()), player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("can't be the target of blue spells"));
        }

        @Test
        @DisplayName("throws when an unfiltered any-target slot is given a non-creature")
        void throwsWhenAnyTargetSlotGivenNonCreature() {
            Card spell = createMultiTargetSpell(1, 2);
            Permanent target = addPermanent(player2Id, createArtifact());

            assertThat(sut.checkMultiSpellTargets(gd, spell,
                    List.of(target.getId()), player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("is not a legal target"));
        }

        @Test
        @DisplayName("an unfiltered any-target slot accepts a planeswalker (CR 115.4)")
        void anyTargetSlotAcceptsPlaneswalker() {
            Card spell = createMultiTargetSpell(1, 2);
            Card walkerCard = new Card();
            walkerCard.setName("Test Walker");
            walkerCard.setType(CardType.PLANESWALKER);
            walkerCard.setManaCost("{3}");
            Permanent walker = addPermanent(player2Id, walkerCard);
            when(gameQueryService.isPlaneswalker(gd, walker)).thenReturn(true);

            assertThat(sut.checkMultiSpellTargets(gd, spell, List.of(walker.getId()), player1Id)).isEmpty();
        }

        @Test
        @DisplayName("takes any permanent for a slot whose effect names a permanent without restricting it")
        void takesAnyPermanentWhenTheEffectRestrictsNone() {
            Card spell = bareMultiTargetSpell(new UntapPermanentsEffect(Subjects.allTargets()));
            Permanent target = addPermanent(player2Id, createArtifact());

            assertThat(sut.checkMultiSpellTargets(gd, spell, List.of(target.getId()), player1Id)).isEmpty();
        }

        @Test
        @DisplayName("takes no creature for a slot whose effect only affects a player")
        void takesNoCreatureForTargetPlayer() {
            Card spell = bareMultiTargetSpell(new ExtraTurnEffect(1));
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));

            assertThat(sut.checkMultiSpellTargets(gd, spell,
                    List.of(target.getId()), player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("is not a legal target"));
        }

        private Card bareMultiTargetSpell(CardEffect effect) {
            Card spell = new Card();
            spell.setName("Bare Multi Target Spell");
            spell.setType(CardType.SORCERY);
            spell.setManaCost("{R}");
            spell.setColor(CardColor.RED);
            spell.target(null, 1, 2).addSpellEffect(effect);
            return spell;
        }

        private Card createArtifact() {
            Card artifact = new Card();
            artifact.setName("Test Artifact");
            artifact.setType(CardType.ARTIFACT);
            artifact.setManaCost("{1}");
            return artifact;
        }

        @Test
        @DisplayName("throws when player target has shroud")
        void throwsWhenPlayerTargetHasShroud() {
            Card spell = createMultiTargetSpell(1, 2);
            when(gameQueryService.playerHasShroud(gd, player2Id)).thenReturn(true);

            assertThat(sut.checkMultiSpellTargets(gd, spell,
                    List.of(player2Id), player1Id).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("has shroud and can't be targeted"));
        }

        @Test
        @DisplayName("validates target filter when present")
        void validatesTargetFilterWhenPresent() {
            Card spell = createMultiTargetSpell(1, 2);
            spell.setCastTimeTargetFilter(new PermanentPredicateTargetFilter(
                    new PermanentIsCreaturePredicate(), "Target must be a creature"));
            Card artifact = new Card();
            artifact.setName("Test Artifact");
            artifact.setType(CardType.ARTIFACT);
            artifact.setManaCost("{1}");
            Permanent target = addPermanent(player2Id, artifact);
            doReturn(Optional.of(GameText.plain("Target must be a creature")))
                    .when(predicateEvaluationService).checkTargetFilter(any(), eq(target), any());

            assertThat(sut.checkMultiSpellTargets(gd, spell,
                    List.of(target.getId()), player1Id).map(GameText::renderPublic))
                    .contains("Target must be a creature");
        }

        @Test
        @DisplayName("validates per-position filter over card-level filter")
        void validatesPerPositionFilterOverCardFilter() {
            Card spell = new Card();
            spell.setName("Per-Position Spell");
            spell.setType(CardType.SORCERY);
            spell.setManaCost("{R}");
            spell.setColor(CardColor.RED);
            spell.setCastTimeTargetFilter(new PermanentPredicateTargetFilter(
                    new PermanentIsCreaturePredicate(), "Target must be a creature"));
            spell.target(new PermanentPredicateTargetFilter(
                    new PermanentIsArtifactPredicate(), "Target must be an artifact"))
                    .addSpellEffect(DealDamageEffect.toAnyTarget(2));
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            doReturn(Optional.of(GameText.plain("Target must be an artifact")))
                    .when(predicateEvaluationService).checkTargetFilter(any(), eq(target), any());

            assertThat(sut.checkMultiSpellTargets(gd, spell,
                    List.of(target.getId()), player1Id).map(GameText::renderPublic))
                    .contains("Target must be an artifact");
        }
    }

    @Nested
    @DisplayName("newTargetLegality")
    class NewTargetLegality {

        private MultiSpellTargetLegality legality(Card spell, int targetCount) {
            List<UUID> targets = new ArrayList<>();
            for (int i = 0; i < targetCount; i++) {
                targets.add(UUID.randomUUID());
            }
            return sut.newTargetLegality(gd, new StackEntry(StackEntryType.SORCERY_SPELL, spell, player1Id,
                    spell.getName(), spell.getCastingCostsAndSpellEffects(), 0, targets));
        }

        private Card anyTargetSpell(int maxTargets) {
            Card card = new Card();
            card.setName("Multi Target Spell");
            card.setType(CardType.SORCERY);
            card.target(null, 1, maxTargets)
                    .addSpellEffect(DealDamageEffect.toAnyTarget(2));
            return card;
        }

        private Card twoGroupSpell(boolean allowShared) {
            Card card = new Card();
            card.setName("Two Group Spell");
            card.setType(CardType.SORCERY);
            card.target(null, 1, 2)
                    .addSpellEffect(DealDamageEffect.toAnyTarget(2));
            card.target(null, 1, 1)
                    .addSpellEffect(DealDamageEffect.toAnyTarget(1));
            card.setAllowSharedTargets(allowShared);
            return card;
        }

        @Test
        @DisplayName("Judges one position without the other targets, and the targets together by distinctness")
        void splitsPositionFromConstraints() {
            Card spell = anyTargetSpell(2);
            Permanent bear = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Permanent other = addPermanent(player2Id, createCreature("Other", CardColor.GREEN));

            MultiSpellTargetLegality legality = legality(spell, 2);

            assertThat(legality.allowsAt(1, bear.getId())).isTrue();
            assertThat(legality.allowsAt(0, UUID.randomUUID())).isFalse();
            assertThat(legality.allowsTogether(List.of(bear.getId(), bear.getId()))).isFalse();
            assertThat(legality.allowsTogether(List.of(bear.getId(), other.getId()))).isTrue();
        }

        @Test
        @DisplayName("Holds a pairwise constraint only for the pairs with a changed target")
        void judgesPairwiseConstraintOnChangedPairs() {
            Card spell = anyTargetSpell(3);
            spell.setMultiTargetConstraint(com.github.laxika.magicalvibes.model.MultiTargetConstraint.DIFFERENT_NAMES);
            Permanent bear = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Permanent otherBear = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Permanent wolf = addPermanent(player2Id, createCreature("Wolf", CardColor.GREEN));
            Permanent thirdBear = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            when(gameQueryService.namesOf(eq(gd), any(Permanent.class))).thenAnswer(invocation ->
                    List.of(invocation.<Permanent>getArgument(1).getCard().getName()));

            MultiSpellTargetLegality legality = legality(spell, 3);

            assertThat(legality.allowsTogether(List.of(bear.getId(), otherBear.getId(), wolf.getId()))).isFalse();
            assertThat(legality.allowsChanged(List.of(bear.getId(), otherBear.getId(), wolf.getId()), Set.of(2)))
                    .isTrue();
            assertThat(legality.allowsChanged(List.of(bear.getId(), otherBear.getId(), thirdBear.getId()), Set.of(2)))
                    .isFalse();
        }

        @Test
        @DisplayName("Judges a graveyard target from the stack entry's effects, in the graveyard they name")
        void judgesGraveyardTargetFromTheEntry() {
            Card spell = new Card();
            spell.setName("Disentomb");
            spell.setType(CardType.SORCERY);
            CardEffect effect = ReturnCardFromGraveyardEffect.builder()
                    .destination(GraveyardChoiceDestination.HAND)
                    .source(GraveyardSearchScope.CONTROLLERS_GRAVEYARD)
                    .targetGraveyard(true)
                    .build();
            Card current = createCreature("Current", CardColor.GREEN);
            Card candidate = createCreature("Candidate", CardColor.GREEN);
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, spell, player1Id, "Disentomb",
                    List.of(effect), current.getId(), Zone.GRAVEYARD);
            when(gameQueryService.findCardInGraveyardById(gd, candidate.getId())).thenReturn(candidate);
            when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(true);

            assertThat(sut.isLegalNewTarget(gd, entry, 0, candidate.getId())).isTrue();
            when(targetValidationService.checkEffectTargets(eq(List.of(effect)), any(), anyBoolean()))
                    .thenReturn(Optional.of(GameText.plain("wrong graveyard")));
            assertThat(sut.isLegalNewTarget(gd, entry, 0, candidate.getId())).isFalse();
            assertThat(sut.isLegalNewTarget(gd, entry, 0, UUID.randomUUID())).isFalse();
        }

        @Test
        @DisplayName("Puts every position of a spell without shared targets in one distinct scope")
        void oneScopeWithoutSharedTargets() {
            MultiSpellTargetLegality legality = legality(twoGroupSpell(false), 3);

            assertThat(List.of(legality.distinctScope(0), legality.distinctScope(1), legality.distinctScope(2)))
                    .containsOnly(0);
        }

        @Test
        @DisplayName("Gives each target group its own distinct scope when targets may be shared across groups")
        void scopePerGroupWithSharedTargets() {
            MultiSpellTargetLegality legality = legality(twoGroupSpell(true), 3);

            assertThat(legality.distinctScope(0)).isEqualTo(legality.distinctScope(1));
            assertThat(legality.distinctScope(2)).isNotEqualTo(legality.distinctScope(0))
                    .isNotEqualTo(MultiSpellTargetLegality.NO_DISTINCT_SCOPE);
        }
    }

    // ===== isTargetIllegalOnResolution =====

    @Nested
    @DisplayName("isTargetIllegalOnResolution")
    class IsTargetIllegalOnResolution {

        @Test
        @DisplayName("returns false for non-targeting entry")
        void returnsFalseForNonTargetingEntry() {
            Card card = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = TestStackDoor.triggered(card, player1Id, "test", List.of());
            entry.setNonTargeting(true);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
        }

        @Test
        @DisplayName("returns false when target is still on battlefield")
        void returnsFalseWhenTargetStillOnBattlefield() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Burn",
                    spell.getCastingCostsAndSpellEffects(), 0, target.getId(), Map.of());

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
        }

        @Test
        @DisplayName("returns true when target left the battlefield")
        void returnsTrueWhenTargetLeftBattlefield() {
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Burn",
                    spell.getCastingCostsAndSpellEffects(), 0, UUID.randomUUID(), Map.of());

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        @Test
        @DisplayName("returns false when target is a player")
        void returnsFalseForPlayerTarget() {
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Burn",
                    spell.getCastingCostsAndSpellEffects(), 0, player2Id, Map.of());

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
        }

        @Test
        @DisplayName("returns true when the targeted graveyard card left the graveyard and came back")
        void returnsTrueWhenTheGraveyardTargetIsANewObject() {
            Card target = createCreature("Bear", CardColor.GREEN);
            gd.markGraveyardEntry(target);
            when(gameQueryService.findCardInGraveyardById(gd, target.getId())).thenReturn(target);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, createTargetingSpell("Return", CardColor.BLACK),
                    player1Id, "Return", List.of(), 0, target.getId(), null, Map.of(),
                    com.github.laxika.magicalvibes.model.Zone.GRAVEYARD, List.of(), List.of());
            gd.stack.add(entry);
            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();

            gd.markGraveyardExit(target.getId());
            gd.markGraveyardEntry(target);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        @Test
        @DisplayName("returns true when target has shroud")
        void returnsTrueWhenTargetHasShroud() {
            Permanent target = addPermanent(player2Id,
                    createCreatureWithKeyword("Shrouded", CardColor.GREEN, Keyword.SHROUD));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Burn",
                    spell.getCastingCostsAndSpellEffects(), 0, target.getId(), Map.of());
            when(gameQueryService.hasKeyword(gd, target, Keyword.SHROUD)).thenReturn(true);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        @Test
        @DisplayName("returns true when target has hexproof and is controlled by opponent")
        void returnsTrueWhenTargetHasHexproofAndControlledByOpponent() {
            Permanent target = addPermanent(player2Id,
                    createCreatureWithKeyword("Hexproof Guy", CardColor.GREEN, Keyword.HEXPROOF));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Burn",
                    spell.getCastingCostsAndSpellEffects(), 0, target.getId(), Map.of());
            when(gameQueryService.hasKeyword(gd, target, Keyword.SHROUD)).thenReturn(false);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            when(gameQueryService.hasKeyword(gd, target, Keyword.HEXPROOF)).thenReturn(true);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        @Test
        @DisplayName("returns false when target has hexproof but is controlled by self")
        void returnsFalseWhenTargetHasHexproofButControlledBySelf() {
            Permanent target = addPermanent(player1Id,
                    createCreatureWithKeyword("Hexproof Guy", CardColor.GREEN, Keyword.HEXPROOF));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Burn",
                    spell.getCastingCostsAndSpellEffects(), 0, target.getId(), Map.of());
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
        }

        @Test
        @DisplayName("returns true when target has granted hexproof from opponent")
        void returnsTrueWhenTargetHasCantBeTargetEffect() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Burn",
                    spell.getCastingCostsAndSpellEffects(), 0, target.getId(), Map.of());
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            restrict(target, TargetingRestrictionEffect.opponentSpellsAndAbilities());

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        @Test
        @DisplayName("returns true when target filter no longer matches")
        void returnsTrueWhenTargetFilterNoLongerMatches() {
            Card artifact = new Card();
            artifact.setName("Test Artifact");
            artifact.setType(CardType.ARTIFACT);
            artifact.setManaCost("{1}");
            Permanent target = addPermanent(player2Id, artifact);

            Card spell = createTargetingSpell("Destroy", CardColor.RED);
            spell.setCastTimeTargetFilter(new PermanentPredicateTargetFilter(
                    new PermanentIsCreaturePredicate(), "Target must be a creature"));
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Destroy",
                    spell.getCastingCostsAndSpellEffects(), 0, target.getId(), Map.of());
            when(predicateEvaluationService.checkTargetFilter(any(), eq(target), any()))
                    .thenReturn(Optional.of(GameText.plain("Target must be a creature")));

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        @Test
        @DisplayName("uses entry target filter over card target filter")
        void usesEntryTargetFilterOverCardFilter() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Spell", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Spell",
                    spell.getCastingCostsAndSpellEffects(), 0, target.getId(), Map.of());
            entry.setTargetFilter(new PermanentPredicateTargetFilter(
                    new PermanentIsArtifactPredicate(), "Target must be an artifact"));
            when(predicateEvaluationService.checkTargetFilter(any(), eq(target), any()))
                    .thenReturn(Optional.of(GameText.plain("Target must be an artifact")));

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        // ----- Spell protection at resolution -----

        @Test
        @DisplayName("returns true when target gained spell-color protection after cast")
        void returnsTrueWhenTargetGainedSpellColorProtection() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Burn",
                    spell.getCastingCostsAndSpellEffects(), 0, target.getId(), Map.of());
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            restrict(target, TargetingRestrictionEffect.fromSpellColors(Set.of(CardColor.RED)));

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        @Test
        @DisplayName("returns true when target has non-color source restriction at resolution")
        void returnsTrueWhenTargetHasNonColorSourceRestriction() {
            Permanent target = addPermanent(player2Id, createCreature("Gaea's Revenge", CardColor.GREEN));
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Burn",
                    spell.getCastingCostsAndSpellEffects(), 0, target.getId(), Map.of());
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            restrict(target, TargetingRestrictionEffect.fromNonColorSources(CardColor.GREEN));

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        @Test
        @DisplayName("returns false when activated ability target has spell-color protection")
        void returnsFalseWhenAbilityTargetHasSpellColorProtection() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card source = createCreature("Source", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, source, player1Id, "ability",
                    List.of(), 0, target.getId(), Map.of());
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            restrict(target, TargetingRestrictionEffect.fromSpellColors(Set.of(CardColor.RED)));

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
        }

        // ----- Graveyard targets -----

        @Test
        @DisplayName("returns false when graveyard target is present")
        void returnsFalseWhenGraveyardTargetPresent() {
            Card cardInGY = createCreature("Bear", CardColor.GREEN);

            Card spell = new Card();
            spell.setName("Raise Dead");
            spell.setType(CardType.SORCERY);
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, spell, player1Id, "Raise Dead",
                    List.of(), cardInGY.getId(), Zone.GRAVEYARD);
            when(gameQueryService.findCardInGraveyardById(gd, cardInGY.getId())).thenReturn(cardInGY);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
        }

        @Test
        @DisplayName("graveyard card targets with a total power cap stay legal while their powers fit under it")
        void totalPowerCappedTargetsStayLegalWithinTheCap() {
            StackEntry entry = totalPowerCappedReturn(6, 4);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
        }

        @Test
        @DisplayName("graveyard card targets whose total power grew past the cap are all illegal")
        void totalPowerCappedTargetsAreAllIllegalPastTheCap() {
            StackEntry entry = totalPowerCappedReturn(7, 4);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        @Test
        @DisplayName("graveyard card targets named by a step are illegal once they no longer match its filter")
        void namedGraveyardCardTargetsAreIllegalOnceTheyStopMatching() {
            StackEntry entry = totalPowerCappedReturn(1, 1, false);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        private StackEntry totalPowerCappedReturn(int firstPower, int secondPower) {
            return totalPowerCappedReturn(firstPower, secondPower, true);
        }

        private StackEntry totalPowerCappedReturn(int firstPower, int secondPower, boolean stillMatching) {
            Card first = createCreature("First", CardColor.GREEN);
            Card second = createCreature("Second", CardColor.GREEN);
            Card spell = new Card();
            spell.setName("Reunion");
            spell.setType(CardType.SORCERY);
            var put = new PutCardsOntoBattlefieldEffect(Subjects.targetGraveyardCards(
                    new CardTypePredicate(CardType.CREATURE), GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 99)
                    .withTotalPowerAtMost(10));
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, spell, player1Id, "Reunion",
                    List.of(put), 0, null, null, Map.of(), null, List.of(first.getId(), second.getId()), List.of());
            when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(true);
            when(gameQueryService.findCardInGraveyardById(gd, first.getId())).thenReturn(first);
            when(gameQueryService.findCardInGraveyardById(gd, second.getId())).thenReturn(second);
            lenient().when(gameQueryService.getEffectiveCardPower(gd, first)).thenReturn(firstPower);
            lenient().when(gameQueryService.getEffectiveCardPower(gd, second)).thenReturn(secondPower);
            when(gameQueryService.findGraveyardOwnerById(gd, first.getId())).thenReturn(player1Id);
            when(gameQueryService.findGraveyardOwnerById(gd, second.getId())).thenReturn(player1Id);
            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any(), any(), any(), any(),
                    any(), any(), any())).thenReturn(stillMatching);
            return entry;
        }

        @Test
        @DisplayName("returns true when graveyard target is gone")
        void returnsTrueWhenGraveyardTargetGone() {
            Card spell = new Card();
            spell.setName("Raise Dead");
            spell.setType(CardType.SORCERY);
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, spell, player1Id, "Raise Dead",
                    List.of(), UUID.randomUUID(), Zone.GRAVEYARD);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        // ----- Stack targets -----

        @Test
        @DisplayName("returns false when stack target is still on stack")
        void returnsFalseWhenStackTargetPresent() {
            Card targetSpell = createCreature("Bear", CardColor.GREEN);
            StackEntry targetEntry = new StackEntry(targetSpell, player2Id);
            gd.stack.add(targetEntry);

            Card counterSpell = new Card();
            counterSpell.setName("Counter");
            counterSpell.setType(CardType.INSTANT);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, counterSpell, player1Id, "Counter",
                    List.of(), targetSpell.getId(), Zone.STACK);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
        }

        @Test
        @DisplayName("A bare spell-target group stays legal beside a permanent-target group, each keeping its own target")
        void bareStackTargetGroupRemainsLegalAlongsidePermanentTarget() {
            Card targetSpell = createTargetingSpell("Target instant", CardColor.BLUE);
            StackEntry targetEntry = new StackEntry(StackEntryType.INSTANT_SPELL, targetSpell,
                    player2Id, "Target instant", List.of());
            gd.stack.add(targetEntry);
            Permanent permanent = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card spell = new Card();
            spell.setType(CardType.INSTANT);
            spell.target(new StackEntryPredicateTargetFilter(
                    new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL)), "Target a spell"));
            spell.target(1, 1).addSpellEffect(ReturnToHandEffect.target());
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id,
                    "Mixed targets", spell.getCastingCostsAndSpellEffects(), 0,
                    List.of(targetSpell.getId(), permanent.getId()));

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
            assertThat(entry.targetsForGroup(0)).containsExactly(targetSpell.getId());
            assertThat(entry.targetsForGroup(1)).containsExactly(permanent.getId());
        }

        @Test
        @DisplayName("generated triggers can resolve against activated and triggered abilities")
        void generatedTriggerRetainsAbilityTarget() {
            for (StackEntryType type : List.of(StackEntryType.ACTIVATED_ABILITY, StackEntryType.TRIGGERED_ABILITY)) {
                Card source = createCreature("Ability source", CardColor.BLUE);
                StackEntry target = type == StackEntryType.TRIGGERED_ABILITY
                        ? TestStackDoor.triggered(source, player2Id, "Ability", List.of(), null, Zone.STACK)
                        : new StackEntry(type, source, player2Id, "Ability", List.of(), null, Zone.STACK);
                gd.stack.add(target);
                StackEntry trigger = TestStackDoor.triggered(new Card(), player1Id,
                        "Counter trigger", List.of(), target.getTargetableId(), Zone.STACK);

                assertThat(sut.isTargetIllegalOnResolution(gd, trigger)).isFalse();
                gd.stack.remove(target);
                assertThat(sut.isTargetIllegalOnResolution(gd, trigger)).isTrue();
            }
        }

        @Test
        @DisplayName("returns true when stack target has resolved")
        void returnsTrueWhenStackTargetGone() {
            Card counterSpell = new Card();
            counterSpell.setName("Counter");
            counterSpell.setType(CardType.INSTANT);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, counterSpell, player1Id, "Counter",
                    List.of(), UUID.randomUUID(), Zone.STACK);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        // ----- Multi-target permanents -----

        @Test
        @DisplayName("returns true when all multi-target permanents are gone")
        void returnsTrueWhenAllMultiTargetPermanentsGone() {
            Card spell = createTargetingSpell("Multi", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, spell, player1Id, "Multi",
                    spell.getCastingCostsAndSpellEffects(), 0, List.of(UUID.randomUUID(), UUID.randomUUID()));

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        @Test
        @DisplayName("returns false when some multi-target permanents remain")
        void returnsFalseWhenSomeMultiTargetPermanentsRemain() {
            Permanent p1 = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Multi", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, spell, player1Id, "Multi",
                    spell.getCastingCostsAndSpellEffects(), 0, List.of(p1.getId(), UUID.randomUUID()));

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
        }

        @Test
        @DisplayName("returns false when multi-target includes a player")
        void returnsFalseWhenMultiTargetIncludesPlayer() {
            Card spell = createTargetingSpell("Multi", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, spell, player1Id, "Multi",
                    spell.getCastingCostsAndSpellEffects(), 0, List.of(player2Id, UUID.randomUUID()));

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
        }

        @Test
        @DisplayName("equal-toughness targets stay legal while they all still share a toughness")
        void equalToughnessTargetsStayLegalWhileToughnessMatches() {
            List<Permanent> targets = List.of(
                    addPermanentWithToughness("First", 2),
                    addPermanentWithToughness("Second", 2),
                    addPermanentWithToughness("Third", 2));
            StackEntry entry = equalToughnessSpell(targets);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
        }

        @Test
        @DisplayName("every equal-toughness target is illegal once a middle target's toughness differs")
        void everyEqualToughnessTargetIllegalWhenMiddleTargetDiffers() {
            List<Permanent> targets = List.of(
                    addPermanentWithToughness("First", 2),
                    addPermanentWithToughness("Second", 3),
                    addPermanentWithToughness("Third", 2));
            StackEntry entry = equalToughnessSpell(targets);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        private Permanent addPermanentWithToughness(String name, int toughness) {
            Permanent permanent = addPermanent(player2Id, createCreature(name, CardColor.GREEN));
            lenient().when(gameQueryService.getEffectiveToughness(gd, permanent)).thenReturn(toughness);
            return permanent;
        }

        private StackEntry equalToughnessSpell(List<Permanent> targets) {
            Card spell = createTargetingSpell("Equal Toughness", CardColor.BLACK);
            spell.setMultiTargetConstraint(
                    com.github.laxika.magicalvibes.model.MultiTargetConstraint.SHARE_TOUGHNESS);
            return new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Equal Toughness",
                    spell.getCastingCostsAndSpellEffects(), 0, targets.stream().map(Permanent::getId).toList());
        }

        @Test
        @DisplayName("uses the later target group's filter for an Aura ETB target")
        void usesLaterTargetGroupFilterForAuraEtbTarget() {
            Permanent enchanted = addPermanent(player1Id, createCreature("Enchanted", CardColor.GREEN));
            Permanent etbTarget = addPermanent(player2Id, createCreature("ETB target", CardColor.GREEN));
            PermanentPredicateTargetFilter enchantFilter = new PermanentPredicateTargetFilter(
                    new PermanentIsCreaturePredicate(), "Enchant creature");
            PermanentPredicateTargetFilter etbFilter = new PermanentPredicateTargetFilter(
                    new PermanentIsArtifactPredicate(), "ETB target");
            CardEffect etbEffect = new DestroyTargetPermanentEffect();
            Card aura = new Card();
            aura.setName("Aura");
            aura.setType(CardType.ENCHANTMENT);
            aura.setSubtypes(List.of(CardSubtype.AURA));
            aura.target(enchantFilter);
            aura.target(etbFilter).addTrigger(Triggers.enters(ObjectRelation.THIS), etbEffect);
            StackEntry entry = TestStackDoor.triggered(aura,
                    player1Id,
                    "Aura ETB",
                    List.of(etbEffect),
                    0,
                    enchanted.getId(),
                    UUID.randomUUID(),
                    Map.of(),
                    null,
                    List.of(),
                    List.of(etbTarget.getId()));

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
            verify(predicateEvaluationService).checkTargetFilter(eq(etbFilter), eq(etbTarget), any());
        }

        @Test
        @DisplayName("uses the bound target group's filter for a triggered ability's primary target")
        void usesBoundTargetGroupFilterForTriggeredPrimaryTarget() {
            Permanent target = addPermanent(player2Id, createCreature("Target", CardColor.GREEN));
            PermanentPredicateTargetFilter enchantFilter = new PermanentPredicateTargetFilter(
                    new PermanentIsCreaturePredicate(), "Enchant creature");
            PermanentPredicateTargetFilter triggerFilter = new PermanentPredicateTargetFilter(
                    new PermanentIsArtifactPredicate(), "Triggered ability target");
            CardEffect triggerEffect = new DestroyTargetPermanentEffect();
            Card aura = new Card();
            aura.setName("Aura");
            aura.setType(CardType.ENCHANTMENT);
            aura.setSubtypes(List.of(CardSubtype.AURA));
            aura.target(enchantFilter);
            aura.target(triggerFilter).addTrigger(Triggers.enchantedCreatureDealsCombatDamageToPlayer(), triggerEffect);
            StackEntry entry = TestStackDoor.triggered(aura,
                    player1Id,
                    "Aura trigger",
                    List.of(triggerEffect),
                    target.getId(),
                    UUID.randomUUID());

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
            verify(predicateEvaluationService).checkTargetFilter(eq(triggerFilter), eq(target), any());
        }

        @Test
        @DisplayName("Effect target validation at resolution keeps the defending player of the attack")
        void effectValidationRetainsDefendingPlayerAtResolution() {
            Permanent target = addPermanent(player2Id, createCreature("Target", CardColor.GREEN));
            Card source = createCreature("Source", CardColor.GREEN);
            CardEffect effect = new DestroyTargetPermanentEffect();
            StackEntry entry = TestStackDoor.triggered(source, player1Id,
                    "Reflexive ability", List.of(effect), target.getId(), UUID.randomUUID());
            entry.setAttackedTargetId(player2Id);
            when(gameQueryService.defendingPlayerOfAttackTarget(gd, player2Id)).thenReturn(player2Id);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();

            verify(targetValidationService).checkEffectTargets(eq(List.of(effect)),
                    org.mockito.ArgumentMatchers.argThat(context -> player2Id.equals(context.defendingPlayerId())), eq(false));
        }

        @Test
        @DisplayName("A gained ability's target filter and declared targets are rechecked under its gain link")
        void gainedAbilityTargetsAreRecheckedUnderItsGainLink() {
            Permanent target = addPermanent(player2Id, createCreature("Target", CardColor.GREEN));
            Card source = createCreature("Source", CardColor.GREEN);
            CardEffect effect = new DestroyTargetPermanentEffect();
            String gainLink = LinkedScope.gainLink(UUID.randomUUID());
            StackEntry entry = TestStackDoor.triggered(source, player1Id,
                    "Gained ability", List.of(effect), target.getId(), UUID.randomUUID());
            entry.setTargetFilter(new PermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "Creature"));
            entry.setGainLink(gainLink);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();

            verify(predicateEvaluationService).checkTargetFilter(any(), eq(target),
                    org.mockito.ArgumentMatchers.argThat(context -> gainLink.equals(context.gainLink())));
            verify(targetValidationService).checkEffectTargets(eq(List.of(effect)),
                    org.mockito.ArgumentMatchers.argThat(context -> gainLink.equals(context.gainLink())), eq(false));
        }

        @Test
        @DisplayName("skips a gated-out target group when validating later trigger targets")
        void skipsGatedOutTargetGroupFilter() {
            Permanent target = addPermanent(player2Id, createCreature("Target", CardColor.GREEN));
            PermanentPredicateTargetFilter firstFilter = new PermanentPredicateTargetFilter(
                    new PermanentIsArtifactPredicate(), "First target");
            PermanentPredicateTargetFilter secondFilter = new PermanentPredicateTargetFilter(
                    new PermanentIsCreaturePredicate(), "Second target");
            CardEffect firstEffect = new DestroyTargetPermanentEffect();
            CardEffect secondEffect = ReturnToHandEffect.target();
            Card source = createCreature("Source", CardColor.RED);
            source.target(firstFilter).addTrigger(Triggers.enters(ObjectRelation.THIS), firstEffect);
            source.target(secondFilter).addTrigger(Triggers.enters(ObjectRelation.THIS), secondEffect);
            StackEntry entry = TestStackDoor.triggered(source,
                    player1Id,
                    "Source ETB",
                    List.of(secondEffect),
                    UUID.randomUUID(),
                    List.of(target.getId()));

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
            verify(predicateEvaluationService).checkTargetFilter(eq(secondFilter), eq(target), any());
        }

        // ----- Multi-target card IDs (graveyard) -----

        @Test
        @DisplayName("returns true when all multi-target card IDs are gone from graveyard")
        void returnsTrueWhenAllTargetCardIdsGone() {
            Card spell = new Card();
            spell.setName("Exile Cards");
            spell.setType(CardType.SORCERY);
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, spell, player1Id, "Exile",
                    List.of(), List.of(UUID.randomUUID(), UUID.randomUUID()));

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        @Test
        @DisplayName("returns false when some multi-target card IDs remain in graveyard")
        void returnsFalseWhenSomeTargetCardIdsRemain() {
            Card cardInGY = createCreature("Bear", CardColor.GREEN);

            Card spell = new Card();
            spell.setName("Exile Cards");
            spell.setType(CardType.SORCERY);
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, spell, player1Id, "Exile",
                    List.of(), List.of(cardInGY.getId(), UUID.randomUUID()));
            when(gameQueryService.findCardInGraveyardById(gd, cardInGY.getId())).thenReturn(cardInGY);
            when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(true);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
        }

        @Test
        @DisplayName("returns false when entry has no target at all")
        void returnsFalseWhenNoTargetAtAll() {
            Card card = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
        }

        // ----- Player hexproof/shroud at resolution -----

        @Test
        @DisplayName("returns true when target player has hexproof and source is opponent")
        void returnsTrueWhenTargetPlayerHasHexproof() {
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            StackEntry entry = TestStackDoor.triggered(spell, player1Id, "ETB",
                    spell.getCastingCostsAndSpellEffects(), 0, player2Id, Map.of());
            when(gameQueryService.playerHasHexproof(gd, player2Id)).thenReturn(true);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        @Test
        @DisplayName("returns false when target player has hexproof but source is self")
        void returnsFalseWhenTargetPlayerHasHexproofButSelf() {
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            StackEntry entry = TestStackDoor.triggered(spell, player1Id, "ETB",
                    spell.getCastingCostsAndSpellEffects(), 0, player1Id, Map.of());

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
        }

        @Test
        @DisplayName("returns true when target player has shroud")
        void returnsTrueWhenTargetPlayerHasShroud() {
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            StackEntry entry = TestStackDoor.triggered(spell, player1Id, "ETB",
                    spell.getCastingCostsAndSpellEffects(), 0, player2Id, Map.of());
            when(gameQueryService.playerHasShroud(gd, player2Id)).thenReturn(true);

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isTrue();
        }

        @Test
        @DisplayName("returns false when target player has no hexproof or shroud")
        void returnsFalseWhenTargetPlayerHasNoProtection() {
            Card spell = createTargetingSpell("Burn", CardColor.RED);
            StackEntry entry = TestStackDoor.triggered(spell, player1Id, "ETB",
                    spell.getCastingCostsAndSpellEffects(), 0, player2Id, Map.of());

            assertThat(sut.isTargetIllegalOnResolution(gd, entry)).isFalse();
        }
    }

    // ===== matchesStackEntryPredicate =====

    @Nested
    @DisplayName("matchesStackEntryPredicate")
    class MatchesStackEntryPredicate {

        @Test
        @DisplayName("matches StackEntryControlledByEnchantedPlayerPredicate against the source attachment")
        void matchesControlledByEnchantedPlayerPredicate() {
            Permanent source = new Permanent(createCreature("Curse", CardColor.BLACK));
            source.setAttachedTo(player2Id);
            StackEntry entry = new StackEntry(createCreature("Bear", CardColor.GREEN), player2Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryControlledByEnchantedPlayerPredicate(), player1Id, source))
                    .isTrue();
            StackEntry opponentEntry = new StackEntry(createCreature("Bear", CardColor.GREEN), player1Id);
            assertThat(sut.matchesStackEntryPredicate(gd, opponentEntry,
                    new StackEntryControlledByEnchantedPlayerPredicate(), player1Id, source))
                    .isFalse();
        }

        @Test
        @DisplayName("matches StackEntryIsFirstSpellOfKindThisTurnPredicate only for its caster's first spell of a kind")
        void matchesFirstSpellOfKindPredicate() {
            var instant = new CardTypePredicate(CardType.INSTANT);
            var sorcery = new CardTypePredicate(CardType.SORCERY);
            var firstOfKind = new StackEntryIsFirstSpellOfKindThisTurnPredicate(List.of(instant, sorcery));
            lenient().when(predicateEvaluationService.matchesCardPredicate(
                            any(Card.class), any(CardTypePredicate.class), any(), eq(gd), eq(player1Id)))
                    .thenAnswer(invocation -> ((Card) invocation.getArgument(0))
                            .hasType(((CardTypePredicate) invocation.getArgument(1)).cardType()));
            Card firstInstant = createTargetingSpell("Shock", CardColor.RED);
            Card secondInstant = createTargetingSpell("Spark", CardColor.RED);
            Card firstSorcery = createTargetingSpell("Lava Axe", CardColor.RED);
            firstSorcery.setType(CardType.SORCERY);
            Card creature = createCreature("Bear", CardColor.GREEN);

            castEarlierThisTurn(gd, player1Id, firstInstant);
            assertThat(sut.matchesStackEntryPredicate(gd, new StackEntry(firstInstant, player1Id), firstOfKind,
                    player1Id, null)).isTrue();
            castEarlierThisTurn(gd, player1Id, secondInstant);
            assertThat(sut.matchesStackEntryPredicate(gd, new StackEntry(secondInstant, player1Id), firstOfKind,
                    player1Id, null)).isFalse();
            // The first sorcery is a first spell of a kind after two instants.
            castEarlierThisTurn(gd, player1Id, firstSorcery);
            assertThat(sut.matchesStackEntryPredicate(gd, new StackEntry(firstSorcery, player1Id), firstOfKind,
                    player1Id, null)).isTrue();
            // A copy of a card is cast (CR 707.12), a copy put on the stack isn't (CR 707.10).
            StackEntry sorceryCopy = new StackEntry(firstSorcery, player1Id);
            sorceryCopy.setCopy(true);
            assertThat(sut.matchesStackEntryPredicate(gd, sorceryCopy, firstOfKind, player1Id, null)).isFalse();
            sorceryCopy.setCastCopy(true);
            assertThat(sut.matchesStackEntryPredicate(gd, sorceryCopy, firstOfKind, player1Id, null)).isTrue();
            // A spell of none of the kinds never matches.
            castEarlierThisTurn(gd, player1Id, creature);
            assertThat(sut.matchesStackEntryPredicate(gd, new StackEntry(creature, player1Id), firstOfKind,
                    player1Id, null)).isFalse();
        }

        @Test
        @DisplayName("matches StackEntryHasTypeShowingOnSourceTrackerPredicate for a tracked type without a counter")
        void matchesTypeShowingOnSourceTrackerPredicate() {
            Permanent source = new Permanent(createCreature("Bucket List", CardColor.BLUE));
            var showing = new StackEntryHasTypeShowingOnSourceTrackerPredicate(
                    Set.of(CardType.ARTIFACT, CardType.CREATURE));
            StackEntry creatureSpell = new StackEntry(createCreature("Bear", CardColor.GREEN), player1Id);
            Card instant = createTargetingSpell("Shock", CardColor.RED);
            StackEntry instantSpell = new StackEntry(instant, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, creatureSpell, showing, player1Id, source)).isTrue();
            assertThat(sut.matchesStackEntryPredicate(gd, instantSpell, showing, player1Id, source)).isFalse();
            assertThat(sut.matchesStackEntryPredicate(gd, creatureSpell, showing, player1Id, null)).isFalse();

            source.setTrackedSpellCardTypesSourceCardId(source.getCard().getId());
            source.getTrackedSpellCardTypes().add(CardType.CREATURE);
            assertThat(sut.matchesStackEntryPredicate(gd, creatureSpell, showing, player1Id, source)).isFalse();

            // A tracker list kept for another card is empty for this one.
            source.setTrackedSpellCardTypesSourceCardId(UUID.randomUUID());
            assertThat(sut.matchesStackEntryPredicate(gd, creatureSpell, showing, player1Id, source)).isTrue();
        }

        @Test
        @DisplayName("matches StackEntryTypeInPredicate")
        void matchesTypeInPredicate() {
            Card card = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTypeInPredicate(Set.of(StackEntryType.CREATURE_SPELL)), player2Id))
                    .isTrue();
        }

        @Test
        @DisplayName("rejects StackEntryTypeInPredicate when not matching")
        void rejectsTypeInPredicateWhenNotMatching() {
            Card card = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL)), player2Id))
                    .isFalse();
        }

        @Test
        @DisplayName("matches StackEntryColorInPredicate")
        void matchesColorInPredicate() {
            Card card = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryColorInPredicate(Set.of(CardColor.GREEN)), player2Id))
                    .isTrue();
        }

        @Test
        @DisplayName("rejects StackEntryColorInPredicate when not matching")
        void rejectsColorInPredicateWhenNotMatching() {
            Card card = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryColorInPredicate(Set.of(CardColor.RED)), player2Id))
                    .isFalse();
        }

        @Test
        @DisplayName("StackEntryTargetsOpponentPredicate matches a spell targeting an opponent of the evaluator")
        void targetsOpponentPredicateMatchesOpponentTarget() {
            Card card = createTargetingSpell("Bolt", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card, player1Id, "Bolt",
                    card.getCastingCostsAndSpellEffects(), 0, player2Id, Map.of());

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTargetsOpponentPredicate(), player1Id)).isTrue();
            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTargetsOpponentPredicate(), player2Id)).isFalse();
        }

        @Test
        @DisplayName("StackEntryTargetsOpponentPredicate does not match a spell targeting a permanent")
        void targetsOpponentPredicateRejectsPermanentTarget() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card card = createTargetingSpell("Bolt", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card, player1Id, "Bolt",
                    card.getCastingCostsAndSpellEffects(), 0, target.getId(), Map.of());

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTargetsOpponentPredicate(), player1Id)).isFalse();
        }

        @Test
        @DisplayName("matches StackEntryIsSingleTargetPredicate with single target")
        void matchesSingleTargetPredicate() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card card = createTargetingSpell("Bolt", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card, player1Id, "Bolt",
                    card.getCastingCostsAndSpellEffects(), 0, target.getId(), Map.of());

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryIsSingleTargetPredicate(), player2Id))
                    .isTrue();
        }

        @Test
        @DisplayName("StackEntryHasOneTargetPredicate matches one target chosen once")
        void hasOneTargetPredicateMatchesOneTarget() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card card = createTargetingSpell("Bolt", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card, player1Id, "Bolt",
                    card.getCastingCostsAndSpellEffects(), 0, target.getId(), Map.of());

            assertThat(sut.matchesStackEntryPredicate(gd, entry, new StackEntryHasOneTargetPredicate(), player2Id))
                    .isTrue();
        }

        @Test
        @DisplayName("StackEntryHasOneTargetPredicate rejects a spell naming the same creature in two targets")
        void hasOneTargetPredicateRejectsTheSameTargetTwice() {
            Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card card = createTargetingSpell("Bolt", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card, player1Id, "Bolt",
                    card.getCastingCostsAndSpellEffects(), 0, List.of(target.getId(), target.getId()));

            assertThat(sut.matchesStackEntryPredicate(gd, entry, new StackEntryIsSingleTargetPredicate(), player2Id))
                    .isTrue();
            assertThat(sut.matchesStackEntryPredicate(gd, entry, new StackEntryHasOneTargetPredicate(), player2Id))
                    .isFalse();
        }

        @Test
        @DisplayName("rejects StackEntryIsSingleTargetPredicate when no target")
        void rejectsSingleTargetPredicateWhenNoTarget() {
            Card card = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryIsSingleTargetPredicate(), player2Id))
                    .isFalse();
        }

        @Test
        @DisplayName("StackEntryHasTargetPredicate always returns true")
        void hasTargetPredicateAlwaysReturnsTrue() {
            Card card = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryHasTargetPredicate(), player2Id))
                    .isTrue();
        }

        @Test
        @DisplayName("matches StackEntryManaValuePredicate")
        void matchesManaValuePredicate() {
            Card card = createCreature("Bear", CardColor.GREEN);
            card.setManaCost("{1}{G}"); // mana value 2
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryManaValuePredicate(2), player2Id))
                    .isTrue();
        }

        @Test
        @DisplayName("rejects StackEntryManaValuePredicate when not matching")
        void rejectsManaValuePredicateWhenNotMatching() {
            Card card = createCreature("Bear", CardColor.GREEN);
            card.setManaCost("{1}{G}"); // mana value 2
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryManaValuePredicate(3), player2Id))
                    .isFalse();
        }

        @Test
        @DisplayName("matches StackEntryManaSpentLessThanManaValuePredicate only when mana spent is lower")
        void matchesManaSpentLessThanManaValuePredicate() {
            Card card = createCreature("Bear", CardColor.GREEN);
            card.setManaCost("{2}{G}");
            StackEntry entry = new StackEntry(card, player1Id);

            entry.setManaSpentToCast(2);
            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryManaSpentLessThanManaValuePredicate(), player2Id))
                    .isTrue();

            entry.setManaSpentToCast(3);
            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryManaSpentLessThanManaValuePredicate(), player2Id))
                    .isFalse();
        }

        @Test
        @DisplayName("matches StackEntryColoredManaSpentPredicate only when colored mana was spent to cast the spell")
        void matchesColoredManaSpentPredicate() {
            Card card = createCreature("Golem", CardColor.GREEN);
            card.setManaCost("{2}");
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryColoredManaSpentPredicate(), player2Id))
                    .isFalse();

            gd.setSpellCastColorsSpent(card.getId(), java.util.EnumSet.of(ManaColor.RED));
            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryColoredManaSpentPredicate(), player2Id))
                    .isTrue();
        }

        @Test
        @DisplayName("matches StackEntryMaxManaValuePredicate at and below the limit")
        void matchesMaxManaValuePredicate() {
            Card card = createCreature("Spider", CardColor.GREEN);
            card.setManaCost("{3}{G}"); // mana value 4
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryMaxManaValuePredicate(4), player2Id))
                    .isTrue();
            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryMaxManaValuePredicate(5), player2Id))
                    .isTrue();
        }

        @Test
        @DisplayName("rejects StackEntryMaxManaValuePredicate above the limit")
        void rejectsMaxManaValuePredicateAboveLimit() {
            Card card = createCreature("Angel", CardColor.WHITE);
            card.setManaCost("{3}{W}{W}"); // mana value 5
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryMaxManaValuePredicate(4), player2Id))
                    .isFalse();
        }

        @Test
        @DisplayName("Mana value equal to the source's counters counts every X symbol")
        void sourceCounterPredicateCountsEveryXSymbol() {
            Permanent source = addPermanent(player1Id, createCreature("Source", CardColor.GREEN));
            source.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.CHARGE, 4);
            Card spell = createCreature("Double X", CardColor.GREEN);
            spell.setManaCost("{X}{X}");
            StackEntry entry = new StackEntry(StackEntryType.CREATURE_SPELL, spell, player2Id,
                    "Double X", List.of(), 2);
            var predicate = new com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourceCountersPredicate(
                    com.github.laxika.magicalvibes.model.CounterType.CHARGE);

            assertThat(sut.matchesStackEntryPredicate(gd, entry, predicate, player1Id, source)).isTrue();
            source.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.CHARGE, 2);
            assertThat(sut.matchesStackEntryPredicate(gd, entry, predicate, player1Id, source)).isFalse();
            Card noCostSpell = createCreature("No mana cost", CardColor.GREEN);
            noCostSpell.setManaCost(null);
            StackEntry noCostEntry = new StackEntry(StackEntryType.CREATURE_SPELL, noCostSpell, player2Id,
                    "No mana cost", List.of(), 0);
            source.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.CHARGE, 0);
            assertThat(sut.matchesStackEntryPredicate(gd, noCostEntry, predicate, player1Id, source)).isTrue();
        }

        @Test
        @DisplayName("matches a spell whose mana value equals the source power")
        void matchesManaValueEqualToSourcePower() {
            Permanent source = addPermanent(player1Id, createCreature("Source", CardColor.GREEN));
            when(predicateEvaluationService.sourcePower(gd, source)).thenReturn(2);
            Card card = createCreature("Matching creature", CardColor.GREEN);
            card.setManaCost("{2}");
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryManaValueEqualsSourcePowerPredicate(), player1Id, source))
                    .isTrue();
        }

        @Test
        @DisplayName("includes the chosen X when matching the source power")
        void includesChosenXWhenMatchingSourcePower() {
            Permanent source = addPermanent(player1Id, createCreature("Source", CardColor.GREEN));
            when(predicateEvaluationService.sourcePower(gd, source)).thenReturn(2);
            Card card = createCreature("X creature", CardColor.GREEN);
            card.setManaCost("{1}{X}");
            StackEntry entry = new StackEntry(StackEntryType.CREATURE_SPELL, card, player1Id,
                    "X creature", List.of(), 1);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryManaValueEqualsSourcePowerPredicate(), player1Id, source))
                    .isTrue();
        }

        @Test
        @DisplayName("matches a spell's mana value, power, or toughness against the source chosen number")
        void matchesManaValuePowerOrToughnessAgainstSourceChosenNumber() {
            Permanent source = new Permanent(createCreature("Source", CardColor.BLUE));
            source.setChosenNumber(4);

            Card powerMatchingCard = createCreature("Power match", CardColor.GREEN);
            powerMatchingCard.setManaCost("{2}");
            powerMatchingCard.setPower(4);
            powerMatchingCard.setToughness(3);
            StackEntry powerMatchingEntry = new StackEntry(powerMatchingCard, player2Id);

            assertThat(sut.matchesStackEntryPredicate(gd, powerMatchingEntry,
                    new StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate(),
                    player1Id, source)).isTrue();

            Card toughnessMatchingCard = createCreature("Toughness match", CardColor.GREEN);
            toughnessMatchingCard.setManaCost("{2}");
            toughnessMatchingCard.setPower(3);
            toughnessMatchingCard.setToughness(4);
            StackEntry toughnessMatchingEntry = new StackEntry(toughnessMatchingCard, player2Id);
            assertThat(sut.matchesStackEntryPredicate(gd, toughnessMatchingEntry,
                    new StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate(),
                    player1Id, source)).isTrue();

            Card nonmatchingCard = createCreature("No match", CardColor.GREEN);
            nonmatchingCard.setManaCost("{2}");
            nonmatchingCard.setPower(3);
            nonmatchingCard.setToughness(3);
            StackEntry nonmatchingEntry = new StackEntry(nonmatchingCard, player2Id);
            assertThat(sut.matchesStackEntryPredicate(gd, nonmatchingEntry,
                    new StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate(),
                    player1Id, source)).isFalse();

            Card xCard = createCreature("X spell", CardColor.BLUE);
            xCard.setManaCost("{X}{U}");
            StackEntry xEntry = new StackEntry(StackEntryType.CREATURE_SPELL, xCard, player2Id,
                    "X spell", List.of(), 3);

            assertThat(sut.matchesStackEntryPredicate(gd, xEntry,
                    new StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate(),
                    player1Id, source)).isTrue();
        }

        @Test
        @DisplayName("A gained ability reads only the number chosen for its own linked abilities")
        void gainedAbilityReadsOnlyTheNumberChosenForIt() {
            Permanent source = new Permanent(createCreature("Source", CardColor.BLUE));
            source.setChosenNumber(4);
            String gainLink = LinkedScope.gainLink(UUID.randomUUID());
            source.updateChoices(gainLink, choices -> choices.withNumber(2));
            Card four = createCreature("Four", CardColor.GREEN);
            four.setManaCost("{4}");
            Card two = createCreature("Two", CardColor.GREEN);
            two.setManaCost("{2}");
            StackEntryManaValueEqualsSourceChosenNumberPredicate predicate =
                    new StackEntryManaValueEqualsSourceChosenNumberPredicate();

            assertThat(sut.matchesStackEntryPredicate(gd, new StackEntry(four, player2Id), predicate, player1Id,
                    source, null, null, null)).isTrue();
            assertThat(sut.matchesStackEntryPredicate(gd, new StackEntry(four, player2Id), predicate, player1Id,
                    source, null, null, gainLink)).isFalse();
            assertThat(sut.matchesStackEntryPredicate(gd, new StackEntry(two, player2Id), predicate, player1Id,
                    source, null, null, gainLink)).isTrue();
            assertThat(sut.matchesStackEntryPredicate(gd, new StackEntry(four, player2Id), predicate, player1Id,
                    source, null, null, LinkedScope.gainLink(UUID.randomUUID()))).isFalse();
        }

        @Test
        @DisplayName("matches a spell with power or toughness at most a fixed number")
        void matchesPowerOrToughnessAtMost() {
            Card powerMatchingCard = createCreature("Power match", CardColor.GREEN);
            powerMatchingCard.setPower(2);
            powerMatchingCard.setToughness(4);
            StackEntry powerMatchingEntry = new StackEntry(powerMatchingCard, player2Id);

            assertThat(sut.matchesStackEntryPredicate(gd, powerMatchingEntry,
                    new StackEntryPowerOrToughnessAtMostPredicate(2), player1Id)).isTrue();

            Card toughnessMatchingCard = createCreature("Toughness match", CardColor.GREEN);
            toughnessMatchingCard.setPower(4);
            toughnessMatchingCard.setToughness(2);
            StackEntry toughnessMatchingEntry = new StackEntry(toughnessMatchingCard, player2Id);

            assertThat(sut.matchesStackEntryPredicate(gd, toughnessMatchingEntry,
                    new StackEntryPowerOrToughnessAtMostPredicate(2), player1Id)).isTrue();

            Card nonmatchingCard = createCreature("No match", CardColor.GREEN);
            nonmatchingCard.setPower(3);
            nonmatchingCard.setToughness(3);
            StackEntry nonmatchingEntry = new StackEntry(nonmatchingCard, player2Id);

            assertThat(sut.matchesStackEntryPredicate(gd, nonmatchingEntry,
                    new StackEntryPowerOrToughnessAtMostPredicate(2), player1Id)).isFalse();
        }

        @Test
        @DisplayName("A base power and toughness the spell got on the stack is what a power-or-toughness predicate reads")
        void powerOrToughnessAtMostReadsBasePowerToughnessSetOnTheStack() {
            Card card = createCreature("Big", CardColor.GREEN);
            card.setPower(4);
            card.setToughness(4);
            StackEntry entry = new StackEntry(card, player2Id);
            entry.setBasePowerOverrideOnEntry(1);
            entry.setBaseToughnessOverrideOnEntry(1);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryPowerOrToughnessAtMostPredicate(2), player1Id)).isTrue();
        }

        @Test
        @DisplayName("A colour and a subtype the spell gained on the stack count for colour and subtype predicates")
        void colourAndSubtypeGainedOnTheStackCount() {
            Card card = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(card, player2Id);
            entry.getGrantedColorsOnEntry().add(CardColor.BLACK);
            entry.getGrantedSubtypesOnEntry().add(CardSubtype.BIRD);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryColorInPredicate(Set.of(CardColor.BLACK)), player1Id)).isTrue();
            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryIsMulticoloredPredicate(), player1Id)).isTrue();
            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntrySubtypeInPredicate(Set.of(CardSubtype.BIRD)), player1Id)).isTrue();
        }

        @Test
        @DisplayName("StackEntryMaxManaValuePredicate counts the chosen X (CR 107.3a)")
        void maxManaValuePredicateCountsChosenX() {
            Card card = createCreature("X Spell", CardColor.BLUE);
            card.setManaCost("{X}{U}"); // mana value 1 + chosen X
            StackEntry entry = new StackEntry(StackEntryType.CREATURE_SPELL, card, player1Id,
                    "X Spell", List.of(), 4);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryMaxManaValuePredicate(4), player2Id))
                    .isFalse();
            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryMaxManaValuePredicate(5), player2Id))
                    .isTrue();
        }

        @Test
        @DisplayName("StackEntryManaValueAtMostControllerGraveyardCountPredicate uses the spell controller's graveyard")
        void manaValueAtMostControllerGraveyardCountMatches() {
            Card card = createCreature("Bear", CardColor.GREEN);
            card.setManaCost("{2}");
            StackEntry entry = new StackEntry(StackEntryType.CREATURE_SPELL, card, player1Id,
                    "Bear", List.of(), 0);
            gd.playerGraveyards.get(player1Id).add(createCreature("Graveyard Bear", CardColor.GREEN));
            gd.playerGraveyards.get(player1Id).add(createCreature("Graveyard Bear", CardColor.GREEN));

            StackEntryManaValueAtMostControllerGraveyardCountPredicate predicate =
                    new StackEntryManaValueAtMostControllerGraveyardCountPredicate();

            assertThat(sut.matchesStackEntryPredicate(gd, entry, predicate, player2Id)).isTrue();

            gd.playerGraveyards.get(player1Id).clear();
            assertThat(sut.matchesStackEntryPredicate(gd, entry, predicate, player2Id)).isFalse();
        }

        @Test
        @DisplayName("matches StackEntryTargetsYourPermanentPredicate when targeting your permanent")
        void matchesTargetsYourPermanentPredicate() {
            Permanent p1Creature = addPermanent(player1Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Bolt", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player2Id, "Bolt",
                    spell.getCastingCostsAndSpellEffects(), 0, p1Creature.getId(), Map.of());
            when(gameQueryService.findPermanentController(gd, p1Creature.getId())).thenReturn(player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTargetsYourPermanentPredicate(), player1Id))
                    .isTrue();
        }

        @Test
        @DisplayName("rejects StackEntryTargetsYourPermanentPredicate when not targeting your permanent")
        void rejectsTargetsYourPermanentPredicateWhenNotTargetingYours() {
            Permanent p2Creature = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Bolt", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Bolt",
                    spell.getCastingCostsAndSpellEffects(), 0, p2Creature.getId(), Map.of());
            when(gameQueryService.findPermanentController(gd, p2Creature.getId())).thenReturn(player2Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTargetsYourPermanentPredicate(), player1Id))
                    .isFalse();
        }

        @Test
        @DisplayName("matches StackEntryTargetsYourPermanentPredicate via multi-target")
        void matchesTargetsYourPermanentPredicateViaMultiTarget() {
            Permanent p1Creature = addPermanent(player1Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Multi", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, spell, player2Id, "Multi",
                    spell.getCastingCostsAndSpellEffects(), 0, List.of(p1Creature.getId()));
            when(gameQueryService.findPermanentController(gd, p1Creature.getId())).thenReturn(player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTargetsYourPermanentPredicate(), player1Id))
                    .isTrue();
        }

        @Test
        @DisplayName("matches StackEntryTargetsYouOrCreatureYouControlPredicate when targeting your creature")
        void matchesTargetsYouOrCreatureWhenTargetingYourCreature() {
            Permanent p1Creature = addPermanent(player1Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Bolt", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player2Id, "Bolt",
                    spell.getCastingCostsAndSpellEffects(), 0, p1Creature.getId(), Map.of());
            when(gameQueryService.findPermanentController(gd, p1Creature.getId())).thenReturn(player1Id);
            when(gameQueryService.isCreature(gd, p1Creature)).thenReturn(true);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTargetsYouOrCreatureYouControlPredicate(), player1Id))
                    .isTrue();
        }

        @Test
        @DisplayName("matches StackEntryTargetsYouOrCreatureYouControlPredicate when targeting you (the player)")
        void matchesTargetsYouOrCreatureWhenTargetingPlayer() {
            Card spell = createTargetingSpell("Bolt", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player2Id, "Bolt",
                    spell.getCastingCostsAndSpellEffects(), 0, player1Id, Map.of());

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTargetsYouOrCreatureYouControlPredicate(), player1Id))
                    .isTrue();
        }

        @Test
        @DisplayName("rejects StackEntryTargetsYouOrCreatureYouControlPredicate when targeting opponent's creature")
        void rejectsTargetsYouOrCreatureWhenTargetingOpponentsCreature() {
            Permanent p2Creature = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Bolt", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Bolt",
                    spell.getCastingCostsAndSpellEffects(), 0, p2Creature.getId(), Map.of());
            when(gameQueryService.findPermanentController(gd, p2Creature.getId())).thenReturn(player2Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTargetsYouOrCreatureYouControlPredicate(), player1Id))
                    .isFalse();
        }

        @Test
        @DisplayName("rejects StackEntryTargetsYouOrCreatureYouControlPredicate when targeting opponent player")
        void rejectsTargetsYouOrCreatureWhenTargetingOpponentPlayer() {
            Card spell = createTargetingSpell("Bolt", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Bolt",
                    spell.getCastingCostsAndSpellEffects(), 0, player2Id, Map.of());

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTargetsYouOrCreatureYouControlPredicate(), player1Id))
                    .isFalse();
        }

        @Test
        @DisplayName("matches StackEntryTargetsSourcePredicate when targeting the source permanent")
        void matchesTargetsSourcePredicate() {
            Permanent source = addPermanent(player1Id, createCreature("Mistfolk", CardColor.BLUE));
            Card spell = createTargetingSpell("Bolt", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player2Id, "Bolt",
                    spell.getCastingCostsAndSpellEffects(), 0, source.getId(), Map.of());

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTargetsSourcePredicate(), player1Id, source))
                    .isTrue();
        }

        @Test
        @DisplayName("rejects StackEntryTargetsSourcePredicate when targeting a different permanent")
        void rejectsTargetsSourcePredicateWhenTargetingOther() {
            Permanent source = addPermanent(player1Id, createCreature("Mistfolk", CardColor.BLUE));
            Permanent other = addPermanent(player1Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Bolt", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player2Id, "Bolt",
                    spell.getCastingCostsAndSpellEffects(), 0, other.getId(), Map.of());

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTargetsSourcePredicate(), player1Id, source))
                    .isFalse();
        }

        @Test
        @DisplayName("rejects StackEntryTargetsSourcePredicate when source is null")
        void rejectsTargetsSourcePredicateWithoutSource() {
            Permanent creature = addPermanent(player1Id, createCreature("Mistfolk", CardColor.BLUE));
            Card spell = createTargetingSpell("Bolt", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player2Id, "Bolt",
                    spell.getCastingCostsAndSpellEffects(), 0, creature.getId(), Map.of());

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTargetsSourcePredicate(), player1Id))
                    .isFalse();
        }

        @Test
        @DisplayName("matches StackEntryTargetsYouOrCreatureYouControlPredicate via multi-target")
        void matchesTargetsYouOrCreatureViaMultiTarget() {
            Permanent p1Creature = addPermanent(player1Id, createCreature("Bear", CardColor.GREEN));
            Card spell = createTargetingSpell("Multi", CardColor.RED);
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, spell, player2Id, "Multi",
                    spell.getCastingCostsAndSpellEffects(), 0, List.of(p1Creature.getId()));
            when(gameQueryService.findPermanentController(gd, p1Creature.getId())).thenReturn(player1Id);
            when(gameQueryService.isCreature(gd, p1Creature)).thenReturn(true);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryTargetsYouOrCreatureYouControlPredicate(), player1Id))
                    .isTrue();
        }

        @Test
        @DisplayName("matches AllOfPredicate when all inner predicates match")
        void matchesAllOfPredicate() {
            Card card = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryAllOfPredicate(List.of(
                            new StackEntryTypeInPredicate(Set.of(StackEntryType.CREATURE_SPELL)),
                            new StackEntryColorInPredicate(Set.of(CardColor.GREEN))
                    )), player2Id))
                    .isTrue();
        }

        @Test
        @DisplayName("rejects AllOfPredicate when one inner predicate does not match")
        void rejectsAllOfPredicate() {
            Card card = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryAllOfPredicate(List.of(
                            new StackEntryTypeInPredicate(Set.of(StackEntryType.CREATURE_SPELL)),
                            new StackEntryColorInPredicate(Set.of(CardColor.RED))
                    )), player2Id))
                    .isFalse();
        }

        @Test
        @DisplayName("matches AnyOfPredicate when one inner predicate matches")
        void matchesAnyOfPredicate() {
            Card card = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryAnyOfPredicate(List.of(
                            new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL)),
                            new StackEntryColorInPredicate(Set.of(CardColor.GREEN))
                    )), player2Id))
                    .isTrue();
        }

        @Test
        @DisplayName("rejects AnyOfPredicate when no inner predicate matches")
        void rejectsAnyOfPredicate() {
            Card card = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryAnyOfPredicate(List.of(
                            new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL)),
                            new StackEntryColorInPredicate(Set.of(CardColor.RED))
                    )), player2Id))
                    .isFalse();
        }

        @Test
        @DisplayName("matches NotPredicate when inner does not match")
        void matchesNotPredicate() {
            Card card = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryNotPredicate(new StackEntryColorInPredicate(Set.of(CardColor.RED))),
                    player2Id))
                    .isTrue();
        }

        @Test
        @DisplayName("rejects NotPredicate when inner matches")
        void rejectsNotPredicate() {
            Card card = createCreature("Bear", CardColor.GREEN);
            StackEntry entry = new StackEntry(card, player1Id);

            assertThat(sut.matchesStackEntryPredicate(gd, entry,
                    new StackEntryNotPredicate(new StackEntryColorInPredicate(Set.of(CardColor.GREEN))),
                    player2Id))
                    .isFalse();
        }

    }

    // ===== validateEffectTargetInZone =====

    @Nested
    @DisplayName("validateEffectTargetInZone")
    class ValidateEffectTargetInZone {

        @Test
        @DisplayName("passes when card has no effects requiring validation")
        void passesWhenNoEffectsRequireValidation() {
            Card card = new Card();
            card.setName("Vanilla");
            card.setType(CardType.SORCERY);

            assertThat(sut.checkEffectTargetInZone(gd, card, UUID.randomUUID(), Zone.BATTLEFIELD)).isEmpty();
        }

        @Test
        @DisplayName("overload with xValue passes when card has no effects requiring validation")
        void passesWithXValueWhenNoEffects() {
            Card card = new Card();
            card.setName("Vanilla");
            card.setType(CardType.SORCERY);

            assertThat(sut.checkEffectTargetInZone(gd, card, UUID.randomUUID(), Zone.GRAVEYARD, 3)).isEmpty();
        }
    }

    @Nested
    @DisplayName("At most one instant card and at most one sorcery card")
    class AtMostOneInstantAndOneSorcery {

        private Card graveyardCard(CardType type, CardType... additional) {
            Card card = new Card();
            card.setName(type.name());
            card.setType(type);
            card.setAdditionalTypes(Set.of(additional));
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            return card;
        }

        private Optional<GameText> checkCards(List<UUID> cardIds) {
            return sut.checkMultiTargetConstraint(gd, MultiTargetConstraint.AT_MOST_ONE_INSTANT_AND_ONE_SORCERY, cardIds);
        }

        @Test
        @DisplayName("A split instant and sorcery card fills the instant slot beside a sorcery")
        void splitCardBesideASorcery() {
            Card split = graveyardCard(CardType.INSTANT, CardType.SORCERY);
            Card sorcery = graveyardCard(CardType.SORCERY);

            assertThat(checkCards(List.of(split.getId(), sorcery.getId()))).isEmpty();
        }

        @Test
        @DisplayName("A split card chosen twice fills both slots, but not beside a third card")
        void splitCardTwice() {
            Card split = graveyardCard(CardType.INSTANT, CardType.SORCERY);
            Card instant = graveyardCard(CardType.INSTANT);

            assertThat(checkCards(List.of(split.getId(), split.getId()))).isEmpty();
            assertThat(checkCards(List.of(split.getId(), split.getId(), instant.getId()))).isPresent();
        }

        @Test
        @DisplayName("Two instants, or a card that is neither, don't fit")
        void twoInstantsOrANonSpell() {
            Card first = graveyardCard(CardType.INSTANT);
            Card second = graveyardCard(CardType.INSTANT);
            Card creature = graveyardCard(CardType.CREATURE);

            assertThat(checkCards(List.of(first.getId(), second.getId()))).isPresent();
            assertThat(checkCards(List.of(creature.getId()))).isPresent();
        }
    }

    @Test
    @DisplayName("A later target must have power less than or equal to the first target's, as both are now")
    void powerAtMostFirstTarget() {
        Permanent first = new Permanent(createCreature("First", CardColor.GREEN));
        Permanent equal = new Permanent(createCreature("Equal", CardColor.GREEN));
        Permanent stronger = new Permanent(createCreature("Stronger", CardColor.GREEN));
        for (Permanent creature : List.of(first, equal, stronger)) {
            when(gameQueryService.findPermanentById(gd, creature.getId())).thenReturn(creature);
        }
        when(gameQueryService.getEffectivePower(gd, first)).thenReturn(2);
        when(gameQueryService.getEffectivePower(gd, equal)).thenReturn(2);
        when(gameQueryService.getEffectivePower(gd, stronger)).thenReturn(3);
        MultiTargetConstraint constraint = MultiTargetConstraint.POWER_AT_MOST_FIRST_TARGET;

        assertThat(sut.checkMultiTargetConstraint(gd, constraint, List.of(first.getId()))).isEmpty();
        assertThat(sut.checkMultiTargetConstraint(gd, constraint, List.of(first.getId(), equal.getId()))).isEmpty();
        assertThat(sut.checkMultiTargetConstraint(gd, constraint, List.of(first.getId(), stronger.getId())))
                .isPresent();
    }

    @Test
    @DisplayName("matches an opponent who controls more creatures than the controller")
    void matchesOpponentWithMoreCreatures() {
        when(gameQueryService.controlsMoreCreaturesThan(gd, player2Id, player1Id)).thenReturn(true);

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id,
                new PlayerControlsMoreCreaturesThanControllerPredicate())).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player1Id,
                new PlayerControlsMoreCreaturesThanControllerPredicate())).isFalse();
    }

    @Test
    @DisplayName("Cast-a-spell-this-turn predicate matches only players who cast a spell its filter matches")
    void castSpellThisTurnPredicateMatchesOnlyPlayersWhoCastAMatchingSpell() {
        Card bears = createCreature("Grizzly Bears", CardColor.GREEN);
        castEarlierThisTurn(gd, player2Id, bears);
        CardNamedPredicate named = new CardNamedPredicate("Grizzly Bears");

        PlayerCastSpellThisTurnPredicate predicate = new PlayerCastSpellThisTurnPredicate(named);

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, predicate)).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player1Id, predicate)).isFalse();
    }

    @Test
    @DisplayName("Chosen-by-source predicate matches only the players the source chose")
    void chosenBySourcePredicateMatchesOnlyThePlayersTheSourceChose() {
        Permanent source = new Permanent(new Card());
        source.recordAsEntersPlayerChoice(null, List.of(player2Id));
        when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);

        PlayerChosenBySourcePredicate predicate = new PlayerChosenBySourcePredicate();

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, predicate, source.getId())).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player1Id, predicate, source.getId())).isFalse();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, predicate, null)).isFalse();
    }


    @Test
    @DisplayName("Chosen-by-source predicate of a gained ability matches only the players chosen for it")
    void chosenBySourcePredicateOfGainedAbilityMatchesOnlyItsChoice() {
        Permanent source = new Permanent(new Card());
        source.recordAsEntersPlayerChoice(null, List.of(player2Id));
        String gainLink = LinkedScope.gainLink(UUID.randomUUID());
        source.updateChoices(gainLink, choices -> choices.withPlayersChosen(null, List.of(player1Id)));
        when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);

        PlayerChosenBySourcePredicate predicate = new PlayerChosenBySourcePredicate();

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player1Id, predicate, source.getId(), null, gainLink))
                .isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, predicate, source.getId(), null, gainLink))
                .isFalse();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, predicate, source.getId(), null,
                LinkedScope.gainLink(UUID.randomUUID()))).isFalse();
    }

    @Test
    @DisplayName("Other-than-source-owner predicate excludes the owner but allows a non-owner controller")
    void sourceOwnerPredicateExcludesOwnerButAllowsNonOwnerController() {
        Card sourceCard = new Card();
        sourceCard.setOwnerId(player1Id);
        Permanent source = new Permanent(sourceCard);
        when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);

        PlayerOtherThanSourceOwnerPredicate predicate = new PlayerOtherThanSourceOwnerPredicate();

        assertThat(sut.matchesPlayerPredicate(gd, player2Id, player1Id, predicate, source.getId())).isFalse();
        assertThat(sut.matchesPlayerPredicate(gd, player2Id, player2Id, predicate, source.getId())).isTrue();
    }

    @Test
    @DisplayName("Enchanted-by-source predicate matches only the player the source Aura enchants")
    void enchantedBySourcePredicateMatchesEnchantedPlayer() {
        Permanent source = new Permanent(new Card());
        source.setAttachedTo(player2Id);
        when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);

        PlayerEnchantedBySourcePredicate predicate = new PlayerEnchantedBySourcePredicate();

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, predicate, source.getId())).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player1Id, predicate, source.getId())).isFalse();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, predicate, null)).isFalse();
    }

    @Test
    @DisplayName("Most-life predicate counts a tie, its strict form only more life than each other player")
    void mostLifePredicateCountsATieOnlyWhenNotStrict() {
        var tied = new com.github.laxika.magicalvibes.model.filter.PlayerHasMostLifePredicate();
        var strict = com.github.laxika.magicalvibes.model.filter.PlayerHasMostLifePredicate.strictly();
        gd.playerLifeTotals.put(player1Id, 20);
        gd.playerLifeTotals.put(player2Id, 20);

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, tied)).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, strict)).isFalse();

        gd.playerLifeTotals.put(player2Id, 21);

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, strict)).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player1Id, strict)).isFalse();
    }

    @Test
    @DisplayName("Greatest-speed predicate counts a tie and no speed as 0, its strict form only a greater speed than each other player's")
    void greatestSpeedPredicateCountsATieOnlyWhenNotStrict() {
        var tied = new com.github.laxika.magicalvibes.model.filter.PlayerHasGreatestSpeedPredicate();
        var strict = com.github.laxika.magicalvibes.model.filter.PlayerHasGreatestSpeedPredicate.strictly();

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, tied)).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, strict)).isFalse();

        gd.playerSpeeds.put(player2Id, 1);

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, strict)).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player1Id, tied)).isFalse();

        gd.playerSpeeds.put(player1Id, 1);

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, tied)).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, strict)).isFalse();
    }

    @Test
    @DisplayName("Most-cards-in-hand predicate counts a tie, its strict form only more cards than each other player")
    void mostCardsInHandPredicateCountsATieOnlyWhenNotStrict() {
        var tied = new com.github.laxika.magicalvibes.model.filter.PlayerHasMostCardsInHandPredicate();
        var strict = com.github.laxika.magicalvibes.model.filter.PlayerHasMostCardsInHandPredicate.strictly();
        gd.playerHands.put(player1Id, new ArrayList<>(List.of(new Card())));
        gd.playerHands.put(player2Id, new ArrayList<>(List.of(new Card())));

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, tied)).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, strict)).isFalse();

        gd.playerHands.get(player2Id).add(new Card());

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, strict)).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player1Id, strict)).isFalse();
    }

    @Test
    @DisplayName("Most-lands predicate counts a tie, its strict form only more lands than each other player")
    void mostLandsPredicateCountsATieOnlyWhenNotStrict() {
        var tied = new com.github.laxika.magicalvibes.model.filter.PlayerControlsMostLandsPredicate();
        var strict = com.github.laxika.magicalvibes.model.filter.PlayerControlsMostLandsPredicate.strictly();

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, tied)).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, strict)).isFalse();

        when(gameQueryService.controlsMoreLandsThan(gd, player2Id, player1Id)).thenReturn(true);

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, strict)).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player1Id, tied)).isFalse();
    }

    @Test
    @DisplayName("Most-creatures predicate with a filter counts a tie, its strict form only more than each other player")
    void mostMatchingCreaturesPredicateCountsATieOnlyWhenNotStrict() {
        var bears = new com.github.laxika.magicalvibes.model.filter.PermanentNamedPredicate("Bear");
        var tied = new com.github.laxika.magicalvibes.model.filter.PlayerControlsMostCreaturesPredicate(bears);
        var strict = com.github.laxika.magicalvibes.model.filter.PlayerControlsMostCreaturesPredicate.strictly(bears);
        when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class), eq(bears),
                any(FilterContext.class)))
                .thenAnswer(invocation -> "Bear".equals(invocation.<Permanent>getArgument(0).getCard().getName()));
        addPermanent(player1Id, createCreature("Bear", CardColor.GREEN));
        addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player1Id, tied)).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player1Id, strict)).isFalse();

        addPermanent(player2Id, createCreature("Strider", CardColor.GREEN));
        addPermanent(player1Id, createCreature("Bear", CardColor.GREEN));

        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player1Id, strict)).isTrue();
        assertThat(sut.matchesPlayerPredicate(gd, player1Id, player2Id, tied)).isFalse();
    }

    @Test
    @DisplayName("Without a filter of its own a spell's stack target is held to what its effect declares")
    void stackTargetFilterComesFromTheEffects() {
        CardEffect gust = new PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffect();
        CardEffect anySpell = new PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffect(
                new PermanentTruePredicate(), new StackEntryTruePredicate());
        StackEntryPredicateTargetFilter own =
                new StackEntryPredicateTargetFilter(new StackEntryTruePredicate(), "own");

        assertThat(TargetLegalityService.stackTargetFilter(null, List.of(gust)))
                .isInstanceOfSatisfying(StackEntryPredicateTargetFilter.class, filter -> assertThat(filter.predicate())
                        .isEqualTo(new StackEntryColorInPredicate(Set.of(CardColor.RED, CardColor.GREEN))));
        assertThat(TargetLegalityService.stackTargetFilter(null, List.of(anySpell))).isNull();
        assertThat(TargetLegalityService.stackTargetFilter(own, List.of(gust))).isSameAs(own);
    }

    @Nested
    @DisplayName("allowsTargetsChosenSoFar")
    class AllowsTargetsChosenSoFar {

        @Test
        @DisplayName("Allows a target of a one-card-per-color spell only in the group of its own color")
        void judgesEachColorGroupByItsColor() {
            Card spell = new Card();
            spell.setName("One Per Color");
            spell.setType(CardType.SORCERY);
            spell.setMultiTargetConstraint(MultiTargetConstraint.AT_MOST_ONE_PER_COLOR);
            for (CardColor color : List.of(CardColor.WHITE, CardColor.BLUE)) {
                spell.target(new GraveyardCardPredicateTargetFilter(new CardColorPredicate(color),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD), 0, 1);
            }
            Card white = createCreature("White", CardColor.WHITE);
            Card blue = createCreature("Blue", CardColor.BLUE);
            gd.playerGraveyards.get(player1Id).addAll(List.of(white, blue));
            lenient().when(gameQueryService.findCardInGraveyardById(eq(gd), any())).thenAnswer(invocation ->
                    gd.playerGraveyards.get(player1Id).stream()
                            .filter(card -> card.getId().equals(invocation.getArgument(1))).findFirst().orElse(null));
            lenient().when(gameQueryService.findGraveyardOwnerById(eq(gd), any())).thenReturn(player1Id);
            lenient().when(predicateEvaluationService.matchesCardPredicate(any(), any(CardColorPredicate.class), any(),
                    any(), any(), any(), any(), any(), any(), any(), any())).thenAnswer(invocation ->
                    effectiveColors(invocation.getArgument(0))
                            .contains(invocation.<CardColorPredicate>getArgument(1).color()));

            assertThat(allows(spell, List.of(white), 1)).isTrue();
            assertThat(allows(spell, List.of(blue), 1)).isFalse();
            assertThat(allows(spell, List.of(blue), 0, 1)).isTrue();
            assertThat(allows(spell, List.of(white), 0, 1)).isFalse();
            assertThat(allows(spell, List.of(white, blue), 1, 1)).isTrue();
        }

        private boolean allows(Card spell, List<Card> targets, Integer... groupSizes) {
            return sut.allowsTargetsChosenSoFar(gd, spell, targets.stream().map(Card::getId).toList(),
                    List.of(groupSizes), player1Id, 0, false, List.of());
        }
    }
}
