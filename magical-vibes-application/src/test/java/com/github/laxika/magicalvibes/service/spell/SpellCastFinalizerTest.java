package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseOwnCastCostUnlessRevealSubtypeEffect;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.SpellEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("SpellCastFinalizer")
class SpellCastFinalizerTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private ConditionEvaluationService conditionEvaluationService;
    @Mock private GameLogService gameLogService;
    @Mock private CardRevealService cardRevealService;
    @Mock private SpellEvents spellEvents;
    @Mock private TargetTriggers targetTriggers;

    private SpellCastFinalizer finalizer;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        finalizer = new SpellCastFinalizer(gameQueryService, predicateEvaluationService, conditionEvaluationService,
                gameLogService, cardRevealService, spellEvents, targetTriggers);
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.activePlayerId = player1Id;
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
        when(gameQueryService.effectiveCreatureSubtypes(any(), any())).thenReturn(Set.of());
    }

    private StackEntry spellOnStack(UUID controllerId) {
        Card card = new Card();
        card.setName("Test Sorcery");
        card.setType(CardType.SORCERY);
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card, controllerId, card.getName(),
                List.of(new DrawCardEffect(1)), 0, (UUID) null, null);
        gd.stack.add(entry);
        return entry;
    }

    private Permanent creatureOf(UUID controllerId, CardSubtype subtype) {
        Card card = new Card();
        card.setName("Test Creature");
        card.setType(CardType.CREATURE);
        Permanent permanent = new Permanent(card);
        gd.playerBattlefields.get(controllerId).add(permanent);
        when(gameQueryService.effectiveCreatureSubtypes(gd, permanent)).thenReturn(Set.of(subtype));
        return permanent;
    }

    @Nested
    @DisplayName("What the spell was cast as")
    class CastAsStamps {

        @Test
        @DisplayName("Records that its caster controlled a Dragon as it was cast")
        void stampsControlledDragon() {
            creatureOf(player1Id, CardSubtype.DRAGON);
            StackEntry entry = spellOnStack(player1Id);

            finalizer.becomesCast(gd, entry, Zone.LIBRARY);

            assertThat(entry.isControlledDragonAsCast()).isTrue();
            assertThat(entry.isControlledFaerieAsCast()).isFalse();
            assertThat(entry.isControlledMountAsCast()).isFalse();
        }

        @Test
        @DisplayName("An opponent's Dragon doesn't count as the caster's")
        void opponentsDragonDoesNotCount() {
            creatureOf(player2Id, CardSubtype.DRAGON);
            StackEntry entry = spellOnStack(player1Id);

            finalizer.becomesCast(gd, entry, Zone.LIBRARY);

            assertThat(entry.isControlledDragonAsCast()).isFalse();
        }

        @Test
        @DisplayName("Records that its caster controlled a Faerie and a Mount as it was cast")
        void stampsControlledFaerieAndMount() {
            creatureOf(player1Id, CardSubtype.FAERIE);
            creatureOf(player1Id, CardSubtype.MOUNT);
            StackEntry entry = spellOnStack(player1Id);

            finalizer.becomesCast(gd, entry, Zone.EXILE);

            assertThat(entry.isControlledFaerieAsCast()).isTrue();
            assertThat(entry.isControlledMountAsCast()).isTrue();
        }

        @Test
        @DisplayName("Records that it was cast during its caster's main phase")
        void stampsCastDuringMainPhase() {
            StackEntry entry = spellOnStack(player1Id);

            finalizer.becomesCast(gd, entry, Zone.GRAVEYARD);

            assertThat(entry.isCastDuringMainPhase()).isTrue();
        }

        @Test
        @DisplayName("A spell cast in its caster's combat isn't cast during a main phase")
        void notCastDuringMainPhaseInCombat() {
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;
            StackEntry entry = spellOnStack(player1Id);

            finalizer.becomesCast(gd, entry, Zone.GRAVEYARD);

            assertThat(entry.isCastDuringMainPhase()).isFalse();
        }

        @Test
        @DisplayName("A spell cast in an opponent's main phase isn't cast during its caster's main phase")
        void notCastDuringMainPhaseOnOpponentsTurn() {
            StackEntry entry = spellOnStack(player2Id);

            finalizer.becomesCast(gd, entry, Zone.HAND);

            assertThat(entry.isCastDuringMainPhase()).isFalse();
        }
    }

    @Nested
    @DisplayName("Recording the cast")
    class RecordingTheCast {

        @Test
        @DisplayName("Counts the cast and clears the passed priority")
        void recordsCastAndClearsPassedPriority() {
            gd.priorityPassedBy.add(player1Id);
            gd.priorityPassedBy.add(player2Id);
            StackEntry entry = spellOnStack(player1Id);

            finalizer.becomesCast(gd, entry, Zone.LIBRARY);

            assertThat(gd.getSpellsCastThisGameByNameCount(player1Id, "Test Sorcery")).isEqualTo(1);
            assertThat(gd.priorityPassedBy).isEmpty();
        }

        @Test
        @DisplayName("Emits the cast event from the zone it was cast from")
        void emitsCastFromZone() {
            StackEntry entry = spellOnStack(player1Id);

            finalizer.becomesCast(gd, entry, Zone.LIBRARY);

            verify(spellEvents).cast(eq(gd), eq(entry.getCard()), eq(player1Id), eq(Zone.LIBRARY), isNull(),
                    eq(false));
        }

        @Test
        @DisplayName("Passes the exile entry the card left exile as to the cast event")
        void passesExiledFrom() {
            StackEntry entry = spellOnStack(player1Id);
            ExiledCardEntry exiled = new ExiledCardEntry(entry.getCard(), player1Id, UUID.randomUUID(), false,
                    player1Id, 1, 0, null, null);

            finalizer.becomesCast(gd, SpellCastFinalizer.BecomesCast.of(entry, Zone.EXILE).exiledFrom(exiled));

            verify(spellEvents).cast(gd, entry.getCard(), player1Id, Zone.EXILE, exiled, false);
        }

        @Test
        @DisplayName("Writes the route's log line instead of the default one")
        void writesGivenLog() {
            StackEntry entry = spellOnStack(player1Id);
            GameLogEntry castLog = GameLog.text("Player1 casts it without paying its mana cost.");

            finalizer.becomesCast(gd, SpellCastFinalizer.BecomesCast.of(entry, Zone.LIBRARY).logged(castLog));

            verify(gameLogService).append(gd, castLog);
        }

        @Test
        @DisplayName("A spell cast from the command zone pays the commander tax and is cast from there")
        void commandZoneCastPaysCommanderTax() {
            StackEntry entry = spellOnStack(player1Id);

            finalizer.becomesCast(gd, entry, Zone.COMMAND);

            assertThat(gd.commanderTaxByCardId).containsEntry(entry.getCard().getId(), 2);
            assertThat(entry.getSourceZone()).isEqualTo(Zone.COMMAND);
            verify(spellEvents).cast(gd, entry.getCard(), player1Id, Zone.COMMAND, null, false);
        }

        @Test
        @DisplayName("A commander cast face down from the command zone is cast as a face-down spell")
        void commandZoneFaceDownCastIsFaceDown() {
            StackEntry entry = spellOnStack(player1Id);
            entry.setCastFaceDown(true);

            finalizer.becomesCast(gd, entry, Zone.COMMAND);

            verify(spellEvents).cast(eq(gd), any(), eq(player1Id), eq(Zone.COMMAND), isNull(), eq(true));
        }

        @Test
        @DisplayName("A spell cast from the hand pays no commander tax")
        void handCastPaysNoCommanderTax() {
            StackEntry entry = spellOnStack(player1Id);

            finalizer.becomesCast(gd, entry, Zone.HAND);

            assertThat(gd.commanderTaxByCardId).isEmpty();
        }
    }

    @Nested
    @DisplayName("What the cast triggers")
    class WhatTheCastTriggers {

        @Test
        @DisplayName("Its targets become its targets, even under another spell put on the stack after it")
        void checksTargetTriggersOfTheCastSpell() {
            StackEntry entry = spellOnStack(player1Id);
            spellOnStack(player1Id);

            finalizer.becomesCast(gd, entry, Zone.LIBRARY);

            verify(targetTriggers).checkCastSpellTargetTriggers(gd, entry);
        }

        @Test
        @DisplayName("Puts the triggers its costs and its mana abilities held on the stack above it")
        void flushesHeldTriggers() {
            StackEntry entry = spellOnStack(player1Id);
            StackEntry costTrigger = TestStackDoor.triggered(new Card(), player1Id, "Cost trigger",
                    List.of(new DrawCardEffect(1)));
            StackEntry manaTrigger = TestStackDoor.triggered(new Card(), player2Id, "Mana trigger",
                    List.of(new DrawCardEffect(1)));
            gd.pendingSpellCastCostTriggers.add(costTrigger);
            gd.pendingManaAbilityTriggers.add(manaTrigger);

            finalizer.becomesCast(gd, entry, Zone.HAND);

            assertThat(gd.stack.getFirst()).isSameAs(entry);
            assertThat(gd.stack).contains(costTrigger);
            assertThat(gd.pendingSpellCastCostTriggers).isEmpty();
            assertThat(gd.pendingManaAbilityTriggers).isEmpty();
        }
    }

    @Nested
    @DisplayName("Reveal-or-pay costs")
    class RevealOrPayCosts {

        private StackEntry beholdSpellOnStack() {
            Card card = new Card();
            card.setName("Test Behold Creature");
            card.setType(CardType.CREATURE);
            card.addStaticEffect(new IncreaseOwnCastCostUnlessRevealSubtypeEffect(2, CardSubtype.ELF, true));
            StackEntry entry = new StackEntry(StackEntryType.CREATURE_SPELL, card, player1Id, card.getName(),
                    List.of(), 0, (UUID) null, null);
            gd.stack.add(entry);
            return entry;
        }

        @Test
        @DisplayName("Reveals the hand card the cast chose for an explicit reveal-or-pay cost")
        void revealsChosenCard() {
            StackEntry entry = beholdSpellOnStack();
            Card revealed = new Card();
            revealed.setName("Test Elf");
            gd.playerHands.get(player1Id).add(revealed);

            finalizer.becomesCast(gd, new SpellCastFinalizer.BecomesCast(player1Id, entry.getCard(), entry,
                    Zone.HAND, false, null, null, revealed));

            verify(cardRevealService).revealToAllPlayers(gd, player1Id, GameEventFact.RevealZone.HAND,
                    List.of(revealed));
        }

        @Test
        @DisplayName("Reveals nothing for an explicit reveal-or-pay cost the cast chose no card for")
        void revealsNothingWithoutChosenCard() {
            StackEntry entry = beholdSpellOnStack();

            finalizer.becomesCast(gd, entry, Zone.HAND);

            verify(cardRevealService, never()).revealToAllPlayers(any(), any(), any(), any());
        }
    }
}
