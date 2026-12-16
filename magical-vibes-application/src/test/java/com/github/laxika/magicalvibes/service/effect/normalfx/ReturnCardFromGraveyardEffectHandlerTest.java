package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardReturnRiders;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import org.mockito.ArgumentCaptor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingGraveyardReturnBatch;
import com.github.laxika.magicalvibes.model.PendingGraveyardReturnChoice;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.CardKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.LegendRuleService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

@ExtendWith(MockitoExtension.class)
class ReturnCardFromGraveyardEffectHandlerTest {

    @Test
    @DisplayName("An all-graveyards choice keeps the mandatory and haste riders")
    void allGraveyardsChoicePreservesTheReturnRiders() {
        Card creature = createCard("Chosen creature");
        gd.playerGraveyards.get(player2Id).add(creature);
        CardPredicate filter = new CardTypePredicate(CardType.CREATURE);
        ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .source(GraveyardSearchScope.ALL_GRAVEYARDS)
                .filter(filter)
                .mandatory(true)
                .grantHaste(true)
                .build();
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Return spell"),
                player1Id, "Return spell", new ArrayList<>(List.of(effect)));
        when(predicateEvaluationService.matchesCardPredicate(
                eq(creature), eq(filter), eq(entry.getCard().getId()), eq(gd), isNull(),
                isNull(), isNull(), anyInt(), isNull(), any(), isNull())).thenReturn(true);

        returnCardFromGraveyardHandler.resolve(gd, entry, effect);

        verify(interactionHandlerRegistry).begin(eq(gd), argThat(interaction ->
                interaction instanceof PendingInteraction.GraveyardChoice choice
                        && choice.cardPool().equals(List.of(creature))
                && choice.mandatory() && choice.returnEffect().equals(effect)));
    }

    @Test
    @DisplayName("A graveyard choice can be restricted to cards put there from a library this turn")
    void graveyardChoiceCanBeRestrictedToCardsPutThereFromLibrary() {
        Card eligible = createCard("Eligible creature");
        eligible.setOwnerId(player2Id);
        Card ineligible = createCard("Ineligible creature");
        ineligible.setOwnerId(player2Id);
        gd.rulesEvents.track(eligible, player2Id, Zone.LIBRARY);
        gd.playerGraveyards.get(player2Id).addAll(List.of(eligible, ineligible));

        CardPredicate filter = new CardTypePredicate(CardType.CREATURE);
        ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .source(GraveyardSearchScope.ALL_GRAVEYARDS)
                .filter(filter)
                .targetPutIntoGraveyardFromLibraryThisTurn(true)
                .build();
        StackEntry entry = TestStackDoor.triggered(createCard("Return source"),
                player1Id, "Return source", new ArrayList<>(List.of(effect)));
        when(predicateEvaluationService.matchesCardPredicate(
                any(Card.class), eq(filter), eq(entry.getCard().getId()), eq(gd), eq(player2Id),
                isNull(), isNull(), anyInt(), isNull(), any(), isNull())).thenReturn(true);

        returnCardFromGraveyardHandler.resolve(gd, entry, effect);

        verify(interactionHandlerRegistry).begin(eq(gd), argThat(interaction ->
                interaction instanceof PendingInteraction.GraveyardChoice choice
                        && choice.cardPool().equals(List.of(eligible))));
    }

    @Test
    @DisplayName("All-graveyard battlefield-origin returns use the spell controller's battlefield")
    void allGraveyardsBattlefieldOriginReturnsUnderControllerControl() {
        Card player1Card = createCard("Player 1 creature");
        player1Card.setOwnerId(player1Id);
        Card player2Card = createCard("Player 2 creature");
        player2Card.setOwnerId(player2Id);
        Card oldPlayer2Card = createCard("Old player 2 creature");
        oldPlayer2Card.setOwnerId(player2Id);
        gd.playerGraveyards.get(player1Id).add(player1Card);
        gd.playerGraveyards.get(player2Id).addAll(List.of(player2Card, oldPlayer2Card));
        TurnHistoryFixtures.departed(gd, player1Card, player1Id, Zone.GRAVEYARD);
        TurnHistoryFixtures.departed(gd, player2Card, player2Id, Zone.GRAVEYARD);

        CardPredicate filter = new CardTypePredicate(CardType.CREATURE);
        ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .source(GraveyardSearchScope.ALL_GRAVEYARDS)
                .filter(filter)
                .returnAll(true)
                .fromBattlefieldThisTurn(true)
                .build();
        Card source = createCard("Return spell");
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, source,
                player1Id, "Return spell", new ArrayList<>(List.of(effect)));
        when(predicateEvaluationService.matchesCardPredicate(
                any(Card.class), eq(filter), eq(source.getId()), eq(gd), any(UUID.class),
                isNull(), isNull(), anyInt(), isNull(), any(), isNull())).thenReturn(true);

        support.resolveReturnAll(gd, entry, effect, player1Id, source.getId());

        assertThat(enteringBatch()).allSatisfy(entering -> {
            assertThat(entering.controllerId()).isEqualTo(player1Id);
            assertThat(entering.origin()).isEqualTo(Zone.GRAVEYARD);
            assertThat(entering.returnRiders().effect()).isEqualTo(effect);
        }).extracting(BattlefieldEntryCard::card).containsExactlyInAnyOrder(player1Card, player2Card);
        verifyNoInteractions(battlefieldEntryService);
    }

    @Test
    @DisplayName("A return-all with riders hands every card to one entry batch, each carrying the riders, moving none")
    void riderReturnAllEntersAsOneBatchCarryingTheRiders() {
        Card first = createCard("First creature");
        first.setOwnerId(player1Id);
        Card second = createCard("Second creature");
        second.setOwnerId(player1Id);
        gd.playerGraveyards.get(player1Id).addAll(List.of(first, second));
        CardPredicate filter = new CardTypePredicate(CardType.CREATURE);
        ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .filter(filter)
                .returnAll(true)
                .grantHaste(true)
                .exileAtEndStep(true)
                .enterTapped(true)
                .build();
        Card source = createCard("Return spell");
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, source,
                player1Id, "Return spell", new ArrayList<>(List.of(effect)));
        when(predicateEvaluationService.matchesCardPredicate(
                any(Card.class), eq(filter), eq(source.getId()), eq(gd), any(UUID.class),
                isNull(), isNull(), anyInt(), isNull(), any(), isNull())).thenReturn(true);

        support.resolveReturnAll(gd, entry, effect, player1Id, source.getId());

        assertThat(enteringBatch()).allSatisfy(entering -> {
            assertThat(entering.controllerId()).isEqualTo(player1Id);
            assertThat(entering.zoneOwnerId()).isEqualTo(player1Id);
            assertThat(entering.tapped()).isTrue();
            assertThat(entering.returnRiders()).isEqualTo(GraveyardReturnRiders.of(effect));
        }).extracting(BattlefieldEntryCard::card).containsExactly(first, second);
        assertThat(gd.playerGraveyards.get(player1Id)).containsExactly(first, second);
        verifyNoInteractions(battlefieldEntryService);
    }

    @Test
    @DisplayName("A return of cards put into your graveyard this turn enters as one batch")
    void thisTurnReturnFromYourGraveyardEntersAsOneBatch() {
        Card first = createCard("First creature");
        first.setOwnerId(player1Id);
        Card second = createCard("Second creature");
        second.setOwnerId(player1Id);
        Card old = createCard("Old creature");
        old.setOwnerId(player1Id);
        gd.playerGraveyards.get(player1Id).addAll(List.of(old, first, second));
        TurnHistoryFixtures.departed(gd, first, player1Id, Zone.GRAVEYARD);
        TurnHistoryFixtures.departed(gd, second, player1Id, Zone.GRAVEYARD);
        CardPredicate filter = new CardTypePredicate(CardType.CREATURE);
        ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .filter(filter)
                .returnAll(true)
                .fromBattlefieldThisTurn(true)
                .build();
        Card source = createCard("Return spell");
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, source,
                player1Id, "Return spell", new ArrayList<>(List.of(effect)));
        when(predicateEvaluationService.matchesCardPredicate(
                any(Card.class), eq(filter), eq(source.getId()), eq(gd), any(UUID.class),
                isNull(), isNull(), anyInt(), isNull(), any(), isNull())).thenReturn(true);

        support.resolveReturnAll(gd, entry, effect, player1Id, source.getId());

        assertThat(enteringBatch()).extracting(BattlefieldEntryCard::card).containsExactly(first, second);
        verifyNoInteractions(battlefieldEntryService);
    }

    @Test
    @DisplayName("A return under its owners' control puts each card under its owner's control")
    void returnUnderOwnersControlUsesEachCardsOwner() {
        Card mine = createCard("My creature");
        mine.setOwnerId(player1Id);
        Card theirs = createCard("Their creature");
        theirs.setOwnerId(player2Id);
        gd.playerGraveyards.get(player1Id).add(mine);
        gd.playerGraveyards.get(player2Id).add(theirs);
        CardPredicate filter = new CardTypePredicate(CardType.CREATURE);
        ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .source(GraveyardSearchScope.ALL_GRAVEYARDS)
                .filter(filter)
                .returnAll(true)
                .underOwnersControl(true)
                .grantHaste(true)
                .build();
        Card source = createCard("Return spell");
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, source,
                player1Id, "Return spell", new ArrayList<>(List.of(effect)));
        when(predicateEvaluationService.matchesCardPredicate(
                any(Card.class), eq(filter), eq(source.getId()), eq(gd), any(UUID.class),
                isNull(), isNull(), anyInt(), isNull(), any(), isNull())).thenReturn(true);

        support.resolveReturnAll(gd, entry, effect, player1Id, source.getId());

        assertThat(enteringBatch()).extracting(BattlefieldEntryCard::card, BattlefieldEntryCard::controllerId)
                .containsExactlyInAnyOrder(tuple(mine, player1Id), tuple(theirs, player2Id));
    }

    @Test
    @DisplayName("Before entry, a returning permanent gets the return's haste until end of turn and its counters")
    void prepareReturnedEntryGivesHasteAndCounters() {
        Card card = createCard("Returning creature");
        ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .returnAll(true)
                .grantHaste(true)
                .hasteUntilEndOfTurn(true)
                .enterWithCounter(CounterType.STUN)
                .enterWithCounterCount(2)
                .build();
        Permanent permanent = new Permanent(card);
        BattlefieldEntryCard entering = new BattlefieldEntryCard(player1Id, player1Id, card, Zone.GRAVEYARD, null)
                .withReturnRiders(GraveyardReturnRiders.of(effect));

        GraveyardReturnRiders riders = support.prepareReturnedEntry(gd, entering, permanent);

        assertThat(riders.prepared()).isTrue();
        assertThat(riders.plusOneCountersInstructed()).isFalse();
        assertThat(gd.floatingEffects).singleElement().satisfies(haste -> {
            assertThat(haste.effect()).isEqualTo(new GrantKeywordEffect(Keyword.HASTE, Subjects.target()));
            assertThat(haste.affectedPermanentId()).isEqualTo(permanent.getId());
            assertThat(haste.duration()).isEqualTo(Duration.UNTIL_END_OF_TURN);
        });
        assertThat(permanent.takeInstructedEntryCounters()).containsEntry(CounterType.STUN, 2);
    }

    @Test
    @DisplayName("Once on the battlefield, each returned permanent gets its end-step exile and all share one upkeep exile")
    void finishReturnedEntriesSchedulesTheDelayedExiles() {
        ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .returnAll(true)
                .exileAtEndStep(true)
                .exileAtNextUpkeep(true)
                .build();
        gd.resolvingEntry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Return spell"),
                player1Id, "Return spell", new ArrayList<>(List.of(effect)));
        List<GraveyardReturnSupport.ReturnedEntry> returned = new ArrayList<>();
        for (String name : List.of("First creature", "Second creature")) {
            Card card = createCard(name);
            Permanent permanent = new Permanent(card);
            gd.playerBattlefields.get(player1Id).add(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(player1Id);
            returned.add(new GraveyardReturnSupport.ReturnedEntry(
                    new BattlefieldEntryCard(player1Id, player1Id, card, Zone.GRAVEYARD, null)
                            .withReturnRiders(GraveyardReturnRiders.of(effect).preparedWith(false)), permanent));
        }

        support.finishReturnedEntries(gd, returned);

        assertThat(gd.delayedStepAbilities(DelayedPermanentActionKind.EXILE_AT_END_STEP.moment())).hasSize(2);
        assertThat(gd.delayedStepAbilities(StepTrigger.Moment.UPKEEP)).singleElement()
                .satisfies(upkeep -> assertThat(upkeep.referents().permanentIds()).containsExactlyElementsOf(
                        returned.stream().map(r -> r.permanent().getId()).toList()));
    }

    @Test
    @DisplayName("A returned card whose entry was replaced gets none of the return's delayed abilities")
    void finishReturnedEntriesSkipsACardThatDidNotEnter() {
        Card card = createCard("Replaced creature");
        ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .returnAll(true)
                .sacrificeAtEndStep(true)
                .exileAtNextUpkeep(true)
                .build();

        support.finishReturnedEntries(gd, List.of(new GraveyardReturnSupport.ReturnedEntry(
                new BattlefieldEntryCard(player1Id, player1Id, card, Zone.GRAVEYARD, null)
                        .withReturnRiders(GraveyardReturnRiders.of(effect).preparedWith(false)), null)));

        assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
    }

    @Test
    @DisplayName("A permanent returned attacking attacks only when its controller is the attacking player in combat")
    void finishReturnedEntriesMakesItAttackOnlyInItsControllersCombat() {
        ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .returnAll(true)
                .enterAttacking(true)
                .build();
        Card mineCard = createCard("My creature");
        Permanent mine = new Permanent(mineCard);
        Card theirsCard = createCard("Their creature");
        Permanent theirs = new Permanent(theirsCard);
        gd.playerBattlefields.get(player1Id).add(mine);
        gd.playerBattlefields.get(player2Id).add(theirs);
        gd.activePlayerId = player1Id;
        gd.currentStep = TurnStep.DECLARE_ATTACKERS;
        when(gameQueryService.findPermanentController(gd, mine.getId())).thenReturn(player1Id);
        when(gameQueryService.findPermanentController(gd, theirs.getId())).thenReturn(player2Id);
        when(gameQueryService.isCreature(gd, mine)).thenReturn(true);
        GraveyardReturnRiders riders = GraveyardReturnRiders.of(effect).preparedWith(false);

        support.finishReturnedEntries(gd, List.of(
                new GraveyardReturnSupport.ReturnedEntry(new BattlefieldEntryCard(
                        player1Id, player1Id, mineCard, Zone.GRAVEYARD, null).withReturnRiders(riders), mine),
                new GraveyardReturnSupport.ReturnedEntry(new BattlefieldEntryCard(
                        player2Id, player2Id, theirsCard, Zone.GRAVEYARD, null).withReturnRiders(riders), theirs)));

        assertThat(mine.isAttacking()).isTrue();
        assertThat(theirs.isAttacking()).isFalse();
    }

    @Test
    @DisplayName("An Aura return-all hands each Aura in its graveyard to one entry batch, its hosts limited to what the return allows")
    void auraReturnAllEntersAsOneBatchWithItsHostRestriction() {
        Card firstAura = createCard("First Aura");
        firstAura.setSubtypes(List.of(CardSubtype.AURA));
        firstAura.setOwnerId(player1Id);
        Card secondAura = createCard("Second Aura");
        secondAura.setSubtypes(List.of(CardSubtype.AURA));
        secondAura.setOwnerId(player1Id);
        Card creature = createCard("Creature");
        creature.setOwnerId(player1Id);
        Card opponentsAura = createCard("Opponent's Aura");
        opponentsAura.setSubtypes(List.of(CardSubtype.AURA));
        opponentsAura.setOwnerId(player2Id);
        gd.playerGraveyards.get(player1Id).addAll(List.of(firstAura, creature, secondAura));
        gd.playerGraveyards.get(player2Id).add(opponentsAura);
        CardPredicate filter = new CardIsAuraPredicate();
        PermanentIsCreaturePredicate onlyCreatures = new PermanentIsCreaturePredicate();
        ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .filter(filter)
                .returnAll(true)
                .attachmentTarget(onlyCreatures)
                .build();
        Card source = createCard("Return spell");
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, source,
                player1Id, "Return spell", new ArrayList<>(List.of(effect)));
        when(predicateEvaluationService.matchesCardPredicate(
                any(Card.class), eq(filter), eq(source.getId()), eq(gd), any(UUID.class),
                isNull(), isNull(), anyInt(), isNull(), any(), isNull())).thenReturn(true);

        support.resolveReturnAll(gd, entry, effect, player1Id, source.getId());

        assertThat(enteringBatch()).allSatisfy(entering -> {
            assertThat(entering.controllerId()).isEqualTo(player1Id);
            assertThat(entering.origin()).isEqualTo(Zone.GRAVEYARD);
            assertThat(entering.hosts()).isNull();
            assertThat(entering.attachmentId()).isNull();
            assertThat(entering.returnRiders().hostRestriction()).isEqualTo(onlyCreatures);
        }).extracting(BattlefieldEntryCard::card).containsExactly(firstAura, secondAura);
        assertThat(gd.playerGraveyards.get(player1Id)).containsExactly(firstAura, creature, secondAura);
        verifyNoInteractions(battlefieldEntryService);
    }

    @Test
    @DisplayName("A chosen-card batch enters through one entry batch, each card under the player who chose it, tapped and with the counter")
    void chosenCardBatchEntersAsOneBatch() {
        Card mine = createCard("My creature");
        mine.setOwnerId(player1Id);
        Card theirs = createCard("Their creature");
        theirs.setOwnerId(player2Id);
        gd.playerGraveyards.get(player1Id).add(mine);
        gd.playerGraveyards.get(player2Id).add(theirs);
        PendingGraveyardReturnBatch batch = new PendingGraveyardReturnBatch(player1Id, List.of(mine, theirs),
                Map.of(mine.getId(), player1Id, theirs.getId(), player2Id), false, true, true,
                CounterType.PLUS_ONE_PLUS_ONE);

        support.returnChosenGraveyardCardsTogether(gd, batch);

        assertThat(enteringBatch()).allSatisfy(entering -> {
            assertThat(entering.origin()).isEqualTo(Zone.GRAVEYARD);
            assertThat(entering.tapped()).isTrue();
            assertThat(entering.entering().counter()).isEqualTo(CounterType.PLUS_ONE_PLUS_ONE);
            assertThat(entering.entering().counterCount()).isEqualTo(1);
        }).extracting(BattlefieldEntryCard::card, BattlefieldEntryCard::controllerId, BattlefieldEntryCard::zoneOwnerId)
                .containsExactly(tuple(mine, player1Id, player1Id), tuple(theirs, player2Id, player2Id));
        assertThat(gd.playerGraveyards.get(player1Id)).containsExactly(mine);
        assertThat(gd.playerGraveyards.get(player2Id)).containsExactly(theirs);
    }

    @Test
    @DisplayName("A chosen-card batch the controller takes puts another player's card under the controller")
    void chosenCardBatchTakesAnotherPlayersCardUnderTheController() {
        Card theirs = createCard("Their creature");
        theirs.setOwnerId(player2Id);
        gd.playerGraveyards.get(player2Id).add(theirs);

        support.returnChosenGraveyardCardsTogether(gd, new PendingGraveyardReturnBatch(
                player1Id, List.of(theirs), Map.of(theirs.getId(), player2Id)));

        assertThat(enteringBatch()).singleElement().satisfies(entering -> {
            assertThat(entering.controllerId()).isEqualTo(player1Id);
            assertThat(entering.zoneOwnerId()).isEqualTo(player2Id);
            assertThat(entering.tapped()).isFalse();
            assertThat(entering.entering().counterCount()).isZero();
        });
    }

    @Test
    @DisplayName("A card already chosen for the batch is not offered to the next choice")
    void cardChosenForTheBatchIsNotOfferedAgain() {
        Card chosen = createCard("Chosen creature");
        Card other = createCard("Other creature");
        gd.playerGraveyards.get(player1Id).addAll(List.of(chosen, other));
        CardPredicate filter = new CardTypePredicate(CardType.CREATURE);
        gd.pendingGraveyardReturnBatch = new PendingGraveyardReturnBatch(
                player1Id, List.of(chosen), Map.of(chosen.getId(), player1Id));
        gd.pendingGraveyardReturnQueue.add(new PendingGraveyardReturnChoice(player1Id, 1, filter,
                GraveyardChoiceDestination.BATTLEFIELD, true, false, false));
        when(predicateEvaluationService.matchesCardPredicate(any(Card.class), eq(filter), isNull(), eq(gd),
                eq(player1Id))).thenReturn(true);

        support.beginNextGraveyardReturnFromQueue(gd);

        verify(interactionHandlerRegistry).begin(eq(gd), argThat(interaction ->
                interaction instanceof PendingInteraction.GraveyardChoice choice
                        && choice.cardPool().equals(List.of(other))));
    }

    @Test
    @DisplayName("Cards returned from their owner's graveyard together enter through one entry batch, carrying the return")
    void ownGraveyardCardsEnterAsOneBatchCarryingTheReturn() {
        Card first = createCard("First card");
        Card second = createCard("Second card");
        gd.playerGraveyards.get(player1Id).addAll(List.of(first, second));
        ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .build();

        support.returnOwnGraveyardCardsTogether(gd, player1Id, List.of(first, second), true, effect);

        assertThat(enteringBatch()).allSatisfy(entering -> {
            assertThat(entering.controllerId()).isEqualTo(player1Id);
            assertThat(entering.zoneOwnerId()).isEqualTo(player1Id);
            assertThat(entering.tapped()).isTrue();
            assertThat(entering.returnRiders()).isEqualTo(GraveyardReturnRiders.of(effect));
        }).extracting(BattlefieldEntryCard::card).containsExactly(first, second);
        assertThat(gd.playerGraveyards.get(player1Id)).containsExactly(first, second);
    }

    @SuppressWarnings("unchecked")
    private List<BattlefieldEntryCard> enteringBatch() {
        ArgumentCaptor<List<BattlefieldEntryCard>> batch = ArgumentCaptor.forClass(List.class);
        verify(battlefieldEntryBatchSupport).begin(eq(gd), batch.capture());
        return batch.getValue();
    }

    @Mock
    private BattlefieldEntryService battlefieldEntryService;
    @Mock
    private com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    @Mock
    private PermanentRemovalService permanentRemovalService;
    @Mock
    private LegendRuleService legendRuleService;
    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private PredicateEvaluationService predicateEvaluationService;
    @Mock
    private GameLogService gameLogService;
    @Mock
    private PlayerInputService playerInputService;
    @Mock
    private LifeSupport lifeSupport;
    @Mock
    private ExileService exileService;
    @Mock
    private GraveyardService graveyardService;
    @Mock
    private InteractionHandlerRegistry interactionHandlerRegistry;
    @InjectMocks
    private GraveyardReturnSupport support;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private ReturnCardFromGraveyardEffectHandler returnCardFromGraveyardHandler;

    @BeforeEach
    void setUp() {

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
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        lenient().doAnswer(invocation -> {
            UUID handOwnerId = invocation.getArgument(2);
            Card card = invocation.getArgument(3);
            gd.addCardToHand(handOwnerId, card);
            return null;
        }).when(permanentRemovalService).addCardToHandFromGraveyard(
                eq(gd), any(UUID.class), any(UUID.class), any(Card.class));
        returnCardFromGraveyardHandler = new ReturnCardFromGraveyardEffectHandler(playerInputService, support, gameQueryService,
                null);

    }

    private static Card createCard(String name) {
            Card card = new Card();
            card.setName(name);
            return card;
        }

        // =========================================================================
        // describeFilter A?€�t static utility method
        // =========================================================================

    @Test
            @DisplayName("null predicate returns 'card'")
            void nullPredicateReturnsCard() {
                assertThat(CardPredicateUtils.describeFilter(null)).isEqualTo("card");
            }

            @Test
            @DisplayName("CardTypePredicate(CREATURE) returns 'creature card'")
            void cardTypePredicateCreature() {
                CardPredicate predicate = new CardTypePredicate(CardType.CREATURE);
                assertThat(CardPredicateUtils.describeFilter(predicate)).isEqualTo("creature card");
            }

            @Test
            @DisplayName("CardTypePredicate(ARTIFACT) returns 'artifact card'")
            void cardTypePredicateArtifact() {
                CardPredicate predicate = new CardTypePredicate(CardType.ARTIFACT);
                assertThat(CardPredicateUtils.describeFilter(predicate)).isEqualTo("artifact card");
            }

            @Test
            @DisplayName("CardSubtypePredicate returns subtype display name + 'card'")
            void cardSubtypePredicate() {
                CardPredicate predicate = new CardSubtypePredicate(CardSubtype.ZOMBIE);
                assertThat(CardPredicateUtils.describeFilter(predicate)).isEqualTo("Zombie card");
            }

            @Test
            @DisplayName("CardKeywordPredicate returns 'card with <keyword>'")
            void cardKeywordPredicate() {
                CardPredicate predicate = new CardKeywordPredicate(Keyword.INFECT);
                assertThat(CardPredicateUtils.describeFilter(predicate)).isEqualTo("card with infect");
            }

            @Test
            @DisplayName("CardKeywordPredicate with multi-word keyword uses spaces")
            void cardKeywordPredicateMultiWord() {
                CardPredicate predicate = new CardKeywordPredicate(Keyword.FIRST_STRIKE);
                assertThat(CardPredicateUtils.describeFilter(predicate)).isEqualTo("card with first strike");
            }

            @Test
            @DisplayName("CardIsAuraPredicate returns 'Aura card'")
            void cardIsAuraPredicate() {
                CardPredicate predicate = new CardIsAuraPredicate();
                assertThat(CardPredicateUtils.describeFilter(predicate)).isEqualTo("Aura card");
            }

            @Test
            @DisplayName("CardAllOfPredicate combines descriptions merging 'card with' parts")
            void cardAllOfPredicateMerges() {
                CardPredicate predicate = new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardKeywordPredicate(Keyword.INFECT)
                ));
                assertThat(CardPredicateUtils.describeFilter(predicate))
                        .isEqualTo("creature card with infect");
            }

            @Test
            @DisplayName("CardAnyOfPredicate with same suffix merges to 'X or Y card'")
            void cardAnyOfPredicateMergesSuffix() {
                CardPredicate predicate = new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.ARTIFACT),
                        new CardTypePredicate(CardType.CREATURE)
                ));
                assertThat(CardPredicateUtils.describeFilter(predicate))
                        .isEqualTo("artifact or creature card");
            }

            @Test
            @DisplayName("CardAnyOfPredicate with mixed predicates joins with 'or'")
            void cardAnyOfPredicateMixed() {
                CardPredicate predicate = new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardIsAuraPredicate()
                ));
                assertThat(CardPredicateUtils.describeFilter(predicate))
                        .isEqualTo("creature or Aura card");
            }


    @Test
            @DisplayName("Returns pre-targeted creature card from graveyard to hand")
            void returnsPreTargetedCreatureToHand() {
                Card creature = createCard("Grizzly Bears");

                ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.HAND)
                        .targetGraveyard(true)
                        .build();
                StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Recover"),
                        player1Id, "Recover", new ArrayList<>(List.of(effect)),
                        creature.getId(), Zone.GRAVEYARD);

                when(gameQueryService.findCardInGraveyardById(gd, creature.getId())).thenReturn(creature);

                returnCardFromGraveyardHandler.resolve(gd, entry, effect);

                verify(permanentRemovalService).removeCardFromGraveyardById(gd, creature.getId());
                assertThat(gd.playerHands.get(player1Id)).extracting(Card::getName)
                        .containsExactly("Grizzly Bears");
                verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                        logEntry.plainText().contains("Grizzly Bears") && logEntry.plainText().contains("graveyard to hand")));
            }

            @Test
            @DisplayName("Gains life equal to mana value when effect specifies it")
            void gainsLifeEqualToManaValue() {
                Card creature = createCard("Grizzly Bears");
                creature.setManaCost("{1}{G}");

                ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.HAND)
                        .targetGraveyard(true)
                        .gainLifeEqualToManaValue(true)
                        .build();
                StackEntry entry = TestStackDoor.triggered(createCard("Razor Hippogriff"),
                        player1Id, "Razor Hippogriff", new ArrayList<>(List.of(effect)),
                        creature.getId(), Zone.GRAVEYARD);

                when(gameQueryService.findCardInGraveyardById(gd, creature.getId())).thenReturn(creature);

                returnCardFromGraveyardHandler.resolve(gd, entry, effect);

                verify(permanentRemovalService).removeCardFromGraveyardById(gd, creature.getId());
                verify(lifeSupport).applyGainLife(gd, player1Id, 2);
            }

            @Test
            @DisplayName("Fizzles when pre-targeted card is no longer in graveyard")
            void fizzlesWhenTargetGone() {
                UUID targetId = UUID.randomUUID();

                ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.HAND)
                        .targetGraveyard(true)
                        .build();
                StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Recover"),
                        player1Id, "Recover", new ArrayList<>(List.of(effect)),
                        targetId, Zone.GRAVEYARD);

                when(gameQueryService.findCardInGraveyardById(gd, targetId)).thenReturn(null);

                returnCardFromGraveyardHandler.resolve(gd, entry, effect);

                assertThat(gd.playerHands.get(player1Id)).isEmpty();
                verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                        logEntry.plainText().contains("fizzles")));
            }


    @Test
            @DisplayName("Prompts graveyard choice when matching cards exist in any graveyard")
            void promptsChoiceWhenMatchingCardsExist() {
                Card creature = createCard("Grizzly Bears");
                Card artifact = createCard("Leonin Scimitar");
                gd.playerGraveyards.get(player1Id).add(creature);
                gd.playerGraveyards.get(player2Id).add(artifact);

                CardPredicate filter = new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.ARTIFACT),
                        new CardTypePredicate(CardType.CREATURE)
                ));
                ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.BATTLEFIELD)
                        .source(GraveyardSearchScope.ALL_GRAVEYARDS)
                        .filter(filter)
                        .build();
                StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Beacon of Unrest"),
                        player1Id, "Beacon of Unrest", new ArrayList<>(List.of(effect)));

                when(predicateEvaluationService.matchesCardPredicate(
                        eq(creature), eq(filter), eq(entry.getCard().getId()), eq(gd), isNull(),
                        isNull(), isNull(), anyInt(), isNull(), any(), isNull())).thenReturn(true);
                when(predicateEvaluationService.matchesCardPredicate(
                        eq(artifact), eq(filter), eq(entry.getCard().getId()), eq(gd), isNull(),
                        isNull(), isNull(), anyInt(), isNull(), any(), isNull())).thenReturn(true);

                returnCardFromGraveyardHandler.resolve(gd, entry, effect);

                verify(interactionHandlerRegistry).begin(eq(gd), argThat(i ->
                        i instanceof PendingInteraction.GraveyardChoice gc
                                && gc.playerId().equals(player1Id)));
            }

            @Test
            @DisplayName("Restricts an event-card graveyard choice to cards recorded by the event")
            void restrictsChoiceToEventCardIds() {
                Card unrelatedCreature = createCard("Unrelated Creature");
                Card destroyedCreature = createCard("Destroyed Creature");
                gd.playerGraveyards.get(player1Id).add(unrelatedCreature);
                gd.playerGraveyards.get(player2Id).add(destroyedCreature);

                CardPredicate filter = new CardTypePredicate(CardType.CREATURE);
                ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.BATTLEFIELD)
                        .source(GraveyardSearchScope.ALL_GRAVEYARDS)
                        .filter(filter)
                        .eventCardIdsOnly(true)
                        .build();
                StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Zero Point Ballad"),
                        player1Id, "Zero Point Ballad", new ArrayList<>(List.of(effect)));
                entry.setEventCardIds(List.of(destroyedCreature.getId()));

                when(predicateEvaluationService.matchesCardPredicate(
                        eq(destroyedCreature), eq(filter), eq(entry.getCard().getId()), eq(gd), isNull(),
                        isNull(), isNull(), anyInt(), isNull(), any(), isNull())).thenReturn(true);

                returnCardFromGraveyardHandler.resolve(gd, entry, effect);

                verify(interactionHandlerRegistry).begin(eq(gd), argThat(i ->
                        i instanceof PendingInteraction.GraveyardChoice gc
                                && gc.cardPool().equals(List.of(destroyedCreature))));
                verify(predicateEvaluationService, never()).matchesCardPredicate(
                        eq(unrelatedCreature), eq(filter), eq(entry.getCard().getId()), eq(gd), isNull(),
                        isNull(), isNull(), anyInt(), isNull(), any(), isNull());
            }

            @Test
            @DisplayName("Marks mandatory resolution-time graveyard choices as mandatory")
            void marksMandatoryChoiceAsMandatory() {
                Card creature = createCard("Grizzly Bears");
                gd.playerGraveyards.get(player1Id).add(creature);

                CardPredicate filter = new CardTypePredicate(CardType.CREATURE);
                ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.HAND)
                        .filter(filter)
                        .mandatory(true)
                        .build();
                StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Beacon of Unrest"),
                        player1Id, "Beacon of Unrest", new ArrayList<>(List.of(effect)));

                when(predicateEvaluationService.matchesCardPredicate(
                        eq(creature), eq(filter), eq(entry.getCard().getId()), eq(gd), isNull(),
                        isNull(), isNull(), anyInt(), isNull(), any(), isNull())).thenReturn(true);

                returnCardFromGraveyardHandler.resolve(gd, entry, effect);

                verify(interactionHandlerRegistry).begin(eq(gd), argThat(i ->
                        i instanceof PendingInteraction.GraveyardChoice gc && gc.mandatory()));
            }

            @Test
            @DisplayName("Logs message and removes shuffle effect when no matching cards in any graveyard")
            void logsMessageWhenNoMatchingCards() {
                CardPredicate filter = new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.ARTIFACT),
                        new CardTypePredicate(CardType.CREATURE)
                ));
                ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.BATTLEFIELD)
                        .source(GraveyardSearchScope.ALL_GRAVEYARDS)
                        .filter(filter)
                        .build();
                ShuffleIntoLibraryEffect shuffleEffect = new ShuffleIntoLibraryEffect();
                StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Beacon of Unrest"),
                        player1Id, "Beacon of Unrest", new ArrayList<>(List.of(effect, shuffleEffect)));

                returnCardFromGraveyardHandler.resolve(gd, entry, effect);

                verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                        logEntry.plainText().contains("no ") && logEntry.plainText().contains("in any graveyard")));
                // Shuffle effect should be removed when no valid targets
                assertThat(entry.getEffectsToResolve()).noneMatch(e -> e instanceof ShuffleIntoLibraryEffect);
            }

            @Test
            @DisplayName("Does not prompt when all graveyard cards fail predicate")
            void doesNotPromptWhenNoCardsMatchPredicate() {
                Card creature = createCard("Grizzly Bears");
                gd.playerGraveyards.get(player1Id).add(creature);

                CardPredicate filter = new CardTypePredicate(CardType.ARTIFACT);
                ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.BATTLEFIELD)
                        .source(GraveyardSearchScope.ALL_GRAVEYARDS)
                        .filter(filter)
                        .build();
                StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Beacon of Unrest"),
                        player1Id, "Beacon of Unrest", new ArrayList<>(List.of(effect)));

                when(predicateEvaluationService.matchesCardPredicate(
                        eq(creature), eq(filter), eq(entry.getCard().getId()), eq(gd), isNull(),
                        isNull(), isNull(), anyInt(), isNull(), any(), isNull())).thenReturn(false);

                returnCardFromGraveyardHandler.resolve(gd, entry, effect);

                verify(interactionHandlerRegistry, never()).begin(any(), any());
                verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                        logEntry.plainText().contains("no ") && logEntry.plainText().contains("in any graveyard")));
            }

            @Test
            @DisplayName("Filters resolution-time choices by mana value at most X")
            void filtersResolutionTimeChoicesByManaValueAtMostX() {
                Card expensive = createCard("Colossal Dreadmaw");
                expensive.setManaCost("{6}{G}");
                Card eligible = createCard("Grizzly Bears");
                eligible.setManaCost("{1}{G}");
                gd.playerGraveyards.get(player1Id).add(expensive);
                gd.playerGraveyards.get(player1Id).add(eligible);

                CardPredicate filter = new CardTypePredicate(CardType.CREATURE);
                ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.BATTLEFIELD)
                        .filter(filter)
                        .requiresManaValueAtMostX(true)
                        .enterTapped(true)
                        .build();
                StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, createCard("Black Sun's Twilight"),
                        player1Id, "Black Sun's Twilight", new ArrayList<>(List.of(effect)), 5);

                when(predicateEvaluationService.matchesCardPredicate(
                        any(Card.class), eq(filter), eq(entry.getCard().getId()), eq(gd), isNull(),
                        isNull(), isNull(), anyInt(), isNull(), any(), isNull()))
                        .thenReturn(true);

                returnCardFromGraveyardHandler.resolve(gd, entry, effect);

                verify(interactionHandlerRegistry).begin(eq(gd), argThat(i ->
                        i instanceof PendingInteraction.GraveyardChoice gc
                                && gc.validIndices().equals(List.of(1))));
            }

    @Test
    @DisplayName("Preserves mandatory and tapped flags on a resolution-time graveyard choice")
    void preservesMandatoryAndTappedFlagsOnResolutionTimeChoice() {
        Card land = createCard("Forest");
        gd.playerGraveyards.get(player1Id).add(land);
        CardPredicate filter = new CardTypePredicate(CardType.LAND);
        ReturnCardFromGraveyardEffect effect = ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .filter(filter)
                .mandatory(true)
                .enterTapped(true)
                .build();
        StackEntry entry = TestStackDoor.triggered(createCard("Test source"),
                player1Id, "Test source", new ArrayList<>(List.of(effect)));

        when(predicateEvaluationService.matchesCardPredicate(
                eq(land), eq(filter), eq(entry.getCard().getId()), eq(gd),
                isNull(), isNull(), isNull(), eq(0), isNull(), any(), isNull())).thenReturn(true);

        returnCardFromGraveyardHandler.resolve(gd, entry, effect);

        verify(interactionHandlerRegistry).begin(eq(gd), argThat(interaction ->
                interaction instanceof PendingInteraction.GraveyardChoice choice
                        && choice.mandatory()
                        && choice.enterTapped()
                        && choice.validIndices().equals(List.of(0))));
    }
}
