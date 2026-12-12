package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ChooseCounterTypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseManaValueParityOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TributeEffect;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AsEntersInteractionServiceTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private PlayerInputService playerInputService;
    @Mock private AmountEvaluationService amountEvaluationService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private PermanentCounterSupport permanentCounterSupport;
    @Mock private EtbTriggerService etbTriggerService;

    private AsEntersInteractionService service;
    private GameData gameData;
    private UUID controllerId;

    @BeforeEach
    void setUp() {
        service = new AsEntersInteractionService(gameQueryService, playerInputService,
                amountEvaluationService, predicateEvaluationService, permanentCounterSupport,
                etbTriggerService);
        controllerId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "test", controllerId, "Player");
        gameData.orderedPlayerIds.add(controllerId);
        gameData.playerBattlefields.put(
                controllerId, Collections.synchronizedList(new ArrayList<>()));
    }

    @Test
    @DisplayName("An entry with no as-enters choice goes on to its entry triggers")
    void ordinaryEntryContinuesToEtbTriggerCollection() {
        Card card = creature("Ordinary Creature");
        gameData.playerBattlefields.get(controllerId).add(new Permanent(card));

        service.handleCreatureEnteredBattlefield(gameData, controllerId, card, null, false);

        verify(etbTriggerService).processCreatureETBEffects(
                gameData, controllerId, card, null, false, 0, 0, false,
                java.util.List.of(), java.util.List.of(), java.util.List.of());
    }

    @Test
    @DisplayName("A mana value parity choice waits for an answer before the entry triggers, keeping the cast context")
    void parityChoiceDefersCreatureEnterTriggersAndPreservesCastContext() {
        Card card = creature("Parity Creature");
        card.addStaticEffect(new ChooseManaValueParityOnEnterEffect());
        Permanent entering = new Permanent(card);
        gameData.playerBattlefields.get(controllerId).add(entering);
        UUID target = UUID.randomUUID();

        service.handleCreatureEnteredBattlefield(gameData, controllerId, card, target, true,
                2, 3, true, java.util.List.of(target));

        verify(playerInputService).beginManaValueParityChoice(gameData, controllerId,
                new ChoiceContext.ManaValueParityChoice(entering.getId(), card, target, true,
                        2, 3, true, java.util.List.of(target), java.util.List.of(), java.util.List.of()));
        verifyNoInteractions(etbTriggerService);
    }

    @Test
    @DisplayName("Tribute asks the opponent before the entry triggers are collected")
    void tributePromptsOpponentBeforeCollectingEtbTriggers() {
        UUID opponentId = UUID.randomUUID();
        gameData.orderedPlayerIds.add(opponentId);
        Card card = creature("Tribute Creature");
        card.addStaticEffect(new TributeEffect(2));
        gameData.playerBattlefields.get(controllerId).add(new Permanent(card));
        when(gameQueryService.getOpponentId(gameData, controllerId)).thenReturn(opponentId);

        service.handleCreatureEnteredBattlefield(gameData, controllerId, card, null, false);

        assertThat(gameData.pendingMayAbilities).hasSize(1);
        assertThat(gameData.pendingMayAbilities.getFirst().choicePlayerId()).isEqualTo(opponentId);
        verify(playerInputService).processNextMayAbility(gameData);
        verifyNoInteractions(etbTriggerService);
    }

    @Test
    @DisplayName("Choosing another creature starts before the entry triggers")
    void chooseAnotherCreatureStartsEntryChoiceBeforeEtbTriggers() {
        Card card = creature("Bodyguard");
        var choice = new ChoosePermanentOnEnterEffect(Subjects.otherCreaturesYouControl(), "another creature you control");
        card.addStaticEffect(choice);
        Permanent other = new Permanent(creature("Other Creature"));
        Permanent entering = new Permanent(card);
        gameData.playerBattlefields.get(controllerId).add(other);
        gameData.playerBattlefields.get(controllerId).add(entering);
        SubjectResolutionService subjects = org.mockito.Mockito.mock(SubjectResolutionService.class);
        service.setSubjectResolutionService(subjects);
        when(subjects.permanents(gameData, entering, controllerId, choice.candidates())).thenReturn(List.of(other));

        service.handleCreatureEnteredBattlefield(gameData, controllerId, card, null, false);

        verify(playerInputService).beginPermanentChoice(
                org.mockito.ArgumentMatchers.eq(gameData),
                org.mockito.ArgumentMatchers.eq(controllerId),
                anyList(), anyString());
        verifyNoInteractions(etbTriggerService);
    }

    @Test
    @DisplayName("Choosing counter types asks for the required number of distinct types")
    void chooseCounterTypesStartsTheRequiredNumberOfDistinctChoices() {
        Card card = creature("Grimdancer");
        card.addStaticEffect(new ChooseCounterTypeOnEnterEffect(2,
                        CounterType.MENACE, CounterType.DEATHTOUCH, CounterType.LIFELINK));
        gameData.playerBattlefields.get(controllerId).add(new Permanent(card));

        service.handleCreatureEnteredBattlefield(gameData, controllerId, card, null, false);

        var context = forClass(ChoiceContext.AsEntersCounterTypeChoice.class);
        verify(playerInputService).beginAsEntersCounterTypeChoice(eq(gameData), context.capture());
        assertThat(context.getValue().exiledCardCount()).isEqualTo(2);
        assertThat(context.getValue().counterTypes()).containsExactly(
                CounterType.MENACE, CounterType.DEATHTOUCH, CounterType.LIFELINK);
        assertThat(context.getValue().requireDifferentCounterTypes()).isTrue();
        verifyNoInteractions(etbTriggerService);
    }

    @Test
    @DisplayName("An Aura's as-enters creature choice offers creatures but never the entering Aura itself")
    void permanentChoiceOffersCandidatesButNotTheEnteringPermanent() {
        Card aura = new Card();
        aura.setName("Alteration");
        aura.setType(CardType.ENCHANTMENT);
        var choice = new ChoosePermanentOnEnterEffect(Subjects.allCreatures(), "a creature");
        aura.addStaticEffect(choice);
        Permanent entering = new Permanent(aura);
        Permanent creature = new Permanent(creature("Bears"));
        SubjectResolutionService subjects = org.mockito.Mockito.mock(SubjectResolutionService.class);
        service.setSubjectResolutionService(subjects);
        when(subjects.permanents(gameData, entering, controllerId, choice.candidates()))
                .thenReturn(List.of(entering, creature));
        UUID target = UUID.randomUUID();

        boolean asked = service.beginPermanentChoiceAsEnters(gameData, controllerId, aura, entering, target, true,
                0, 0, false, List.of(target), List.of(), List.of());

        assertThat(asked).isTrue();
        verify(playerInputService).beginPermanentChoice(gameData, controllerId,
                new ArrayList<>(List.of(creature.getId())), "Choose a creature.");
        assertThat(gameData.interaction.permanentChoiceContext())
                .isInstanceOf(PermanentChoiceContext.ChoosePermanentAsEnter.class);
    }

    @Test
    @DisplayName("With nothing but the entering permanent to choose, it enters with none chosen")
    void permanentChoiceWithNoCandidateIsNotAsked() {
        Card card = creature("Bodyguard");
        var choice = new ChoosePermanentOnEnterEffect(Subjects.allCreatures(), "a creature");
        card.addStaticEffect(choice);
        Permanent entering = new Permanent(card);
        SubjectResolutionService subjects = org.mockito.Mockito.mock(SubjectResolutionService.class);
        service.setSubjectResolutionService(subjects);
        when(subjects.permanents(gameData, entering, controllerId, choice.candidates())).thenReturn(List.of(entering));

        boolean asked = service.beginPermanentChoiceAsEnters(gameData, controllerId, card, entering, null, false,
                0, 0, false, List.of(), List.of(), List.of());

        assertThat(asked).isFalse();
        verifyNoInteractions(playerInputService);
    }

    @Test
    @DisplayName("A permanent that already made its as-enters choice is not asked again")
    void permanentChoiceAlreadyMadeIsNotAskedAgain() {
        Card card = creature("Bodyguard");
        card.addStaticEffect(new ChoosePermanentOnEnterEffect(Subjects.allCreatures(), "a creature"));
        Permanent entering = new Permanent(card);
        entering.setLinkedChoice(LinkedChoice.CHOSEN_PERMANENT, UUID.randomUUID());

        boolean asked = service.beginPermanentChoiceAsEnters(gameData, controllerId, card, entering, null, false,
                0, 0, false, List.of(), List.of(), List.of());

        assertThat(asked).isFalse();
        verifyNoInteractions(playerInputService);
    }

    private Card creature(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        return card;
    }
}
