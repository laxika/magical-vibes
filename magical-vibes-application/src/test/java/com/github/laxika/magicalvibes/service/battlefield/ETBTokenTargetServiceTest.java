package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ETBTokenTargetServiceTest {

    @Test
    void optionalPlayerTargetGroupAllowsTheControllerToBeSelected() {
        UUID otherPlayer = UUID.randomUUID();
        gd.orderedPlayerIds.add(otherPlayer);
        Card card = new Card();
        card.setName("Player targeting trigger");
        var effect = new com.github.laxika.magicalvibes.model.effect.LoseLifeEffect(
                1, Subjects.targetPlayer());
        card.target(0, 2).addTrigger(Triggers.enters(ObjectRelation.THIS), effect);
        var pending = new PermanentChoiceContext.ETBTokenMultiTargetTrigger(
                card, player1Id, List.of(effect), null, List.of(), 0, 0);
        gd.queueInteraction(pending);

        service.processNextETBTokenMultiTargetTrigger(gd);

        verify(playerInputService).beginMultiPermanentOrPlayerChoice(eq(gd), eq(player1Id),
                eq(List.of()), eq(List.of(player1Id, otherPlayer)), eq(List.of()), eq(2),
                eq(new com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext.EtbPlayerTargetGroup(pending)),
                org.mockito.ArgumentMatchers.anyString());
    }

    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private PlayerInputService playerInputService;
    @Mock private TargetLegalityService targetLegalityService;

    private ETBTokenTargetService service;
    private GameData gd;
    private UUID player1Id;

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient().when(gameQueryService.choosablePermanentIds(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any())).thenCallRealMethod();
        service = new ETBTokenTargetService(gameQueryService, new PredicateEvaluationService(gameQueryService),
                gameLogService, playerInputService, targetLegalityService,
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.target.TargetabilityService.class));

        player1Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
    }

    @Test
    @DisplayName("hasGroupWithMaxTargetsGreaterThanOne returns false for card with no spell target groups")
    void hasGroupWithMaxTargetsGreaterThanOne_returnsFalseWhenNoGroups() {
        Card card = new Card();
        card.setName("Test Card");

        assertThat(service.hasGroupWithMaxTargetsGreaterThanOne(card)).isFalse();
    }

    @Test
    @DisplayName("hasGroupWithMaxTargetsGreaterThanOne returns false when all groups have maxTargets of 1")
    void hasGroupWithMaxTargetsGreaterThanOne_returnsFalseWhenSingleTargetGroups() {
        Card card = new Card();
        card.setName("Test Card");
        card.target(null, 1, 1);

        assertThat(service.hasGroupWithMaxTargetsGreaterThanOne(card)).isFalse();
    }

    @Test
    @DisplayName("hasGroupWithMaxTargetsGreaterThanOne returns true when a group has maxTargets > 1")
    void hasGroupWithMaxTargetsGreaterThanOne_returnsTrueWhenGroupHasHighMaxTargets() {
        Card card = new Card();
        card.setName("Test Card");
        card.target(null, 1, 3);

        assertThat(service.hasGroupWithMaxTargetsGreaterThanOne(card)).isTrue();
    }

    @Test
    @DisplayName("processNextETBSpellTargetTrigger does nothing when queue is empty")
    void processNextETBSpellTargetTrigger_doesNothingWhenQueueEmpty() {
        assertThat(gd.hasPendingInteraction(PermanentChoiceContext.ETBSpellTargetTrigger.class)).isFalse();

        service.processNextETBSpellTargetTrigger(gd);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("processNextETBSpellTargetTrigger removes trigger and logs when stack has no valid spell targets")
    void processNextETBSpellTargetTrigger_removesAndLogsWhenNoSpellsOnStack() {
        Card sourceCard = new Card();
        sourceCard.setName("Snapcaster Mage");
        var trigger = new PermanentChoiceContext.ETBSpellTargetTrigger(
                sourceCard, player1Id, List.of(new GainLifeEffect(1)), null, false, null);
        gd.queueInteraction(trigger);

        service.processNextETBSpellTargetTrigger(gd);

        assertThat(gd.hasPendingInteraction(PermanentChoiceContext.ETBSpellTargetTrigger.class)).isFalse();
        assertThat(gd.stack).isEmpty();
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Snapcaster Mage's enter-the-battlefield ability has no valid spell targets.")));
    }

    @Test
    @DisplayName("processNextETBSpellTargetTrigger includes permanent targets for a mixed target effect")
    void processNextETBSpellTargetTrigger_includesPermanentTargetsForMixedEffect() {
        Permanent target = new Permanent(new Card());
        gd.playerBattlefields.get(player1Id).add(target);

        Card sourceCard = new Card();
        sourceCard.setName("Venser, Shaper Savant");
        var effect = ReturnToHandEffect.targetSpellOrPermanent(null);
        sourceCard.target(TargetFilters.permanent()).addTrigger(Triggers.enters(ObjectRelation.THIS), effect);
        gd.queueInteraction(new PermanentChoiceContext.ETBSpellTargetTrigger(
                sourceCard, player1Id, List.of(effect), null, false, null));

        service.processNextETBSpellTargetTrigger(gd);

        verify(playerInputService).beginAnyTargetChoice(
                eq(gd), eq(player1Id), eq(List.of(target.getId())), eq(List.of()),
                any(PermanentChoiceContext.ETBSpellTargetTrigger.class),
                eq("Venser, Shaper Savant's ability — Choose a target."));
    }

    @Test
    @DisplayName("Multi-target trigger skips a target group whose bound effect was gated out")
    void processNextETBTokenMultiTargetTrigger_skipsGatedOutGroup() {
        // Two target groups (like Noggle Hedge-Mage). The first group's effect was gated out
        // (its intervening-if wasn't met as the permanent entered), so only the second group's
        // effect survives in pending.effects(). The first group must be skipped so the second
        // group's target is still chosen — not treated as a mandatory group with no targets.
        Card card = new Card();
        card.setName("Noggle Hedge-Mage");
        var group0Effect = DealDamageEffect.toTargetPlayerOrPlaneswalker(1);
        card.target(null, 1, 1).addTrigger(Triggers.enters(ObjectRelation.THIS), group0Effect);
        var group1Effect = DealDamageEffect.toTargetPlayerOrPlaneswalker(2);
        card.target(null, 1, 1).addTrigger(Triggers.enters(ObjectRelation.THIS), group1Effect);

        gd.queueInteraction(new PermanentChoiceContext.ETBTokenMultiTargetTrigger(
                card, player1Id, List.of(group1Effect), UUID.randomUUID(), List.of(), 0, 0));

        service.processNextETBTokenMultiTargetTrigger(gd);
        service.processNextETBTokenMultiTargetTrigger(gd);

        // The first step skips group 0 (gated out); in the second the controller is prompted for group 1's target instead.
        verify(playerInputService).beginAnyTargetChoice(
                eq(gd), eq(player1Id), anyList(), eq(List.of(player1Id)), any(), contains("target 2"));
    }

    @Test
    @DisplayName("Removes a multi-group ability without any prompt when a later required group has no legal target")
    void laterRequiredGroupWithoutTargetsRemovesTheAbilityUnasked() {
        Permanent ownCreature = new Permanent(new Card());
        gd.playerBattlefields.get(player1Id).add(ownCreature);
        lenient().when(gameQueryService.isCreature(gd, ownCreature)).thenReturn(true);
        Card card = optionalCreatureThenOpponentTargetCard();
        gd.queueInteraction(new PermanentChoiceContext.ETBTokenMultiTargetTrigger(
                card, player1Id, card.getTriggerEffects(Triggers.enters(ObjectRelation.THIS)), UUID.randomUUID(),
                List.of(), 0, 0));

        service.processNextETBTokenMultiTargetTrigger(gd);

        verifyNoInteractions(playerInputService);
        assertThat(gd.hasPendingInteraction(PermanentChoiceContext.ETBTokenMultiTargetTrigger.class)).isFalse();
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) ->
                e.plainText().equals("Earth Rumble's ability has no valid targets.")));
    }

    @Test
    @DisplayName("Asks for an optional first group when the later required group has a legal target")
    void laterRequiredGroupWithATargetLetsTheOptionalGroupBeAsked() {
        UUID player2Id = UUID.randomUUID();
        gd.orderedPlayerIds.add(player2Id);
        Permanent ownCreature = new Permanent(new Card());
        gd.playerBattlefields.get(player1Id).add(ownCreature);
        when(gameQueryService.isCreature(gd, ownCreature)).thenReturn(true);
        lenient().when(targetLegalityService.matchesPlayerPredicate(eq(gd), eq(player1Id), eq(player2Id),
                any(), any(), any())).thenReturn(true);
        Card card = optionalCreatureThenOpponentTargetCard();
        gd.queueInteraction(new PermanentChoiceContext.ETBTokenMultiTargetTrigger(
                card, player1Id, card.getTriggerEffects(Triggers.enters(ObjectRelation.THIS)), UUID.randomUUID(),
                List.of(), 0, 0));

        service.processNextETBTokenMultiTargetTrigger(gd);

        verify(playerInputService).beginAnyTargetChoice(
                eq(gd), eq(player1Id), eq(List.of(ownCreature.getId())), eq(List.of(player1Id)),
                any(), contains("target 1"));
    }

    @Test
    @DisplayName("Controlled-by-first-target restricts a later creature group to the chosen player")
    void controlledByFirstTargetRestrictsLaterGroup() {
        UUID player2Id = UUID.randomUUID();
        gd.playerIds.add(player2Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));

        Permanent ownCreature = new Permanent(new Card());
        Permanent opponentCreature = new Permanent(new Card());
        gd.playerBattlefields.get(player1Id).add(ownCreature);
        gd.playerBattlefields.get(player2Id).add(opponentCreature);
        when(gameQueryService.isCreature(gd, ownCreature)).thenReturn(true);
        when(gameQueryService.isCreature(gd, opponentCreature)).thenReturn(true);
        when(gameQueryService.findPermanentController(gd, ownCreature.getId())).thenReturn(player1Id);
        when(gameQueryService.findPermanentController(gd, opponentCreature.getId())).thenReturn(player2Id);

        Card card = new Card();
        card.setName("Cloak and Dagger, Entwined");
        PlayerPredicateTargetFilter opponentFilter = new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT), "Target must be an opponent");
        PermanentPredicateTargetFilter creatureFilter = new PermanentPredicateTargetFilter(
                new PermanentIsCreaturePredicate(), "Target must be a creature that player controls");
        var handEffect = DealDamageEffect.toTargetPlayerOrPlaneswalker(1);
        var creatureEffect = new ExileTargetPermanentUntilSourceLeavesEffect();
        card.target(opponentFilter).addTrigger(Triggers.enters(ObjectRelation.THIS), handEffect);
        card.target(creatureFilter, 0, 1).addTrigger(Triggers.enters(ObjectRelation.THIS), creatureEffect);
        card.setMultiTargetConstraint(MultiTargetConstraint.CONTROLLED_BY_FIRST_TARGET);
        gd.queueInteraction(new PermanentChoiceContext.ETBTokenMultiTargetTrigger(
                card, player1Id, List.of(handEffect, creatureEffect), UUID.randomUUID(),
                List.of(player2Id), 1, 0, List.of(1), 0, List.of()));

        service.processNextETBTokenMultiTargetTrigger(gd);

        verify(playerInputService).beginAnyTargetChoice(
                eq(gd), eq(player1Id), eq(List.of(opponentCreature.getId())), eq(List.of(player1Id)),
                any(), contains("target 2"));
    }

    @Test
    @DisplayName("A one-per-controller trigger cannot stop while a legal controller remains")
    void mandatoryOnePerControllerDoesNotOfferStop() {
        UUID player2Id = UUID.randomUUID();
        gd.orderedPlayerIds.add(player2Id);
        Card creatureCard = new Card();
        Permanent candidate = new Permanent(creatureCard);
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>(List.of(candidate))));
        when(gameQueryService.isCreature(gd, candidate)).thenReturn(true);

        Card card = new Card();
        card.setName("Sylvan Primordial");
        card.setMultiTargetConstraint(MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE);
        var effect = new DestroyTargetPermanentEffect();
        card.target(null, 0, 99).addTrigger(Triggers.enters(ObjectRelation.THIS), effect);
        gd.queueInteraction(new PermanentChoiceContext.ETBTokenMultiTargetTrigger(
                card, player1Id, List.of(effect), UUID.randomUUID(), List.of(), 0, 0));

        service.processNextETBTokenMultiTargetTrigger(gd);

        verify(playerInputService).beginAnyTargetChoice(
                eq(gd), eq(player1Id), eq(List.of(candidate.getId())), eq(List.of()), any(), contains("target 1.1"));
    }

    @Test
    @DisplayName("Allows a target to be reused across target groups when the card permits it")
    void allowsSharedTargetsAcrossGroups() {
        Permanent candidate = new Permanent(new Card());
        gd.playerBattlefields.get(player1Id).add(candidate);
        when(gameQueryService.isCreature(gd, candidate)).thenReturn(true);

        Card card = new Card();
        card.setName("Flash Thompson, Spider-Fan");
        card.setAllowSharedTargets(true);
        var firstEffect = new DestroyTargetPermanentEffect();
        var secondEffect = new DestroyTargetPermanentEffect();
        card.target(null, 1, 1).addTrigger(Triggers.enters(ObjectRelation.THIS), firstEffect);
        card.target(null, 1, 1).addTrigger(Triggers.enters(ObjectRelation.THIS), secondEffect);
        gd.queueInteraction(new PermanentChoiceContext.ETBTokenMultiTargetTrigger(
                card, player1Id, List.of(firstEffect, secondEffect), UUID.randomUUID(),
                List.of(candidate.getId()), 1, 0, List.of(1), 0, List.of()));

        service.processNextETBTokenMultiTargetTrigger(gd);

        verify(playerInputService).beginAnyTargetChoice(
                eq(gd), eq(player1Id), eq(List.of(candidate.getId())), eq(List.of()), any(), contains("target 2"));
    }

    @Test
    @DisplayName("Choosing yourself targets you in an optional group that may target players")
    void controllerChoiceTargetsTheControllerWhenTheyAreALegalTarget() {
        Card card = optionalPlayerTargetCard();
        var pending = new PermanentChoiceContext.ETBTokenMultiTargetTrigger(
                card, player1Id, card.getTriggerEffects(Triggers.enters(ObjectRelation.THIS)), null, List.of(), 0, 0);
        when(targetLegalityService.matchesPlayerPredicate(eq(gd), eq(player1Id), eq(player1Id),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any())).thenReturn(true);

        assertThat(service.controllerChoiceStopsGroup(gd, pending)).isFalse();
    }

    @Test
    @DisplayName("Choosing yourself stops an optional group that cannot target players")
    void controllerChoiceStopsAGroupThatCannotTargetPlayers() {
        Card card = optionalCreatureTargetCard();
        var pending = new PermanentChoiceContext.ETBTokenMultiTargetTrigger(
                card, player1Id, card.getTriggerEffects(Triggers.enters(ObjectRelation.THIS)), null, List.of(), 0, 0);

        assertThat(service.controllerChoiceStopsGroup(gd, pending)).isTrue();
    }

    private static Card optionalPlayerTargetCard() {
        Card card = new Card();
        card.setName("Endurance");
        card.target(new PlayerPredicateTargetFilter(new PlayerRelationPredicate(PlayerRelation.ANY),
                        "Target must be a player"), 0, 1)
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        PutCardsIntoLibraryEffect.onBottomInRandomOrder(
                                Subjects.cardsInGraveyards(Subjects.targetPlayer(), null)));
        return card;
    }

    /** "Up to one target creature" then "target opponent", each with its own effect. */
    private static Card optionalCreatureThenOpponentTargetCard() {
        Card card = new Card();
        card.setName("Earth Rumble");
        card.target(new PermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(),
                        "Target must be a creature"), 0, 1)
                .addTrigger(Triggers.enters(ObjectRelation.THIS), new DestroyTargetPermanentEffect());
        card.target(new PlayerPredicateTargetFilter(new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "Target must be an opponent"))
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        new com.github.laxika.magicalvibes.model.effect.LoseLifeEffect(1, Subjects.targetPlayer()));
        return card;
    }

    private static Card optionalCreatureTargetCard() {
        Card card = new Card();
        card.setName("Ennis, Debate Moderator");
        card.target(new PermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(),
                        "Target must be a creature"), 0, 1)
                .addTrigger(Triggers.enters(ObjectRelation.THIS), new DestroyTargetPermanentEffect());
        return card;
    }
}
