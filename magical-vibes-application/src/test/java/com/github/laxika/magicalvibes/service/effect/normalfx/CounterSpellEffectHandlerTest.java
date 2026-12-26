package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CounteredSpellDestination;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.state.StateTriggerService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CounterSpellEffectHandlerTest {

    @Mock private GraveyardService graveyardService;
    @Mock private ExileService exileService;
    @Mock private GameLogService gameLogService;
    @Mock private GameQueryService gameQueryService;
    @Mock private StateTriggerService stateTriggerService;
    @Mock private EffectResolutionService effectResolutionService;
    @Mock private com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;
    @Mock private com.github.laxika.magicalvibes.service.effect.SubjectResolutionService subjectResolutionService;
    @InjectMocks
    private CounterSupport counterSupport;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private CounterSpellEffectHandler counterSpellHandler;

    @Test
    @DisplayName("Desertion judges a disturbed spell by its back face, so an enchantment isn't gained")
    void desertionLeavesADisturbedEnchantmentToTheGraveyardMove() {
        Card front = new Card();
        front.setName("Front creature");
        front.setType(CardType.CREATURE);
        Card back = new Card();
        back.setName("Back enchantment");
        back.setType(CardType.ENCHANTMENT);
        front.setBackFaceCard(back);
        StackEntry target = instantSpellEntry(front, player1Id, null);
        target.setCastWithDisturb(true);
        gd.stack.add(target);
        StackEntry counter = counterSpellEntry(createInstantCard("Counter"), player2Id, front.getId());

        Card gained = counterSupport.counterSpellGainingArtifactOrCreatureControl(gd, counter, target);

        assertThat(gained).isNull();
        verify(graveyardService).putSpellIntoGraveyard(gd, target, false);
        assertThat(gd.stack).doesNotContain(target);
    }

    @Test
    @DisplayName("Records a spell cast transformed with its front face's mana value as the countered spell's")
    void recordsTransformedSpellWithItsFrontFacesManaValue() {
        Card front = createCard("Front battle");
        front.setType(CardType.BATTLE);
        front.setManaCost("{3}{W}{W}");
        Card back = createInstantCard("Back sorcery");
        front.setBackFaceCard(back);
        Card backUp = front.createRuntimeCopyWithFace(back);
        StackEntry target = instantSpellEntry(backUp, player1Id, null);
        target.setPhysicalCard(front);
        target.setCastTransformed(true);
        gd.stack.add(target);
        StackEntry counter = counterSpellEntry(createInstantCard("Counter"), player2Id, front.getId());

        counterSpellHandler.resolve(gd, counter, new CounterSpellEffect());

        assertThat(counter.getEventValue()).isEqualTo(5);
    }

    @Test
    @DisplayName("Counters each spell and ability an earlier step named, and none of the others")
    void countersEachObjectNamedThisWay() {
        StackEntry unpaid = instantSpellEntry(createInstantCard("Unpaid"), player1Id, null);
        StackEntry unpaidAbility = com.github.laxika.magicalvibes.testutil.TestStackDoor.triggered(
                createCreatureCard("Ability source"), player1Id, "Ability", List.of());
        StackEntry paid = instantSpellEntry(createInstantCard("Paid"), player1Id, null);
        gd.stack.addAll(List.of(unpaid, unpaidAbility, paid));
        StackEntry counter = counterSpellEntry(createInstantCard("Counter"), player2Id, null);
        CounterSpellEffect effect = new CounterSpellEffect(CounteredSpellDestination.GRAVEYARD,
                com.github.laxika.magicalvibes.model.effect.Subjects.thisWay(
                        com.github.laxika.magicalvibes.model.StepKind.CHOOSE));
        org.mockito.Mockito.when(subjectResolutionService.permanentIds(gd, counter, effect, effect.spell()))
                .thenReturn(List.of(unpaid.getTargetableId(), unpaidAbility.getTargetableId()));

        counterSpellHandler.resolve(gd, counter, effect);

        assertThat(gd.stack).containsExactly(paid);
        assertThat(counter.getResolutionResults().outcome(com.github.laxika.magicalvibes.model.StepKind.COUNTER_SPELL)
                .objectIds()).hasSize(2);
        verify(graveyardService).putSpellIntoGraveyard(gd, unpaid, false);
    }

    @Test
    void libraryTopCounterExilesFlashbackSpell() {
        Card spell = createInstantCard("Flashback spell");
        StackEntry target = instantSpellEntry(spell, player1Id, null);
        target.setCastWithFlashback(true);
        gd.stack.add(target);
        StackEntry counter = counterSpellEntry(createInstantCard("Counter"), player2Id, spell.getId());

        counterSpellHandler.resolve(gd, counter, new CounterSpellEffect(CounteredSpellDestination.LIBRARY_TOP));

        verify(exileService).exileCard(gd, player1Id, spell);
        assertThat(gd.stack).doesNotContain(target);
    }

    @Test
    void libraryEndCounterDoesNotOfferChoiceForFlashbackSpell() {
        Card spell = createInstantCard("Flashback spell");
        StackEntry target = instantSpellEntry(spell, player1Id, null);
        target.setCastWithFlashback(true);
        gd.stack.add(target);
        StackEntry counter = counterSpellEntry(createInstantCard("Counter"), player2Id, spell.getId());

        counterSpellHandler.resolve(gd, counter,
                new CounterSpellEffect(CounteredSpellDestination.LIBRARY_TOP_OR_BOTTOM));

        verify(exileService).exileCard(gd, player1Id, spell);
        verify(interactionHandlerRegistry, never()).begin(any(), any());
    }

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
        counterSpellHandler = new CounterSpellEffectHandler(counterSupport, interactionHandlerRegistry, gameQueryService,
                subjectResolutionService);

    }

    @Test
    void libraryBottomCounterPutsSpellOnBottomOfOwnersLibrary() {
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        Card existingTopCard = createCard("Existing top card");
        gd.playerDecks.get(player1Id).add(existingTopCard);

        Card spell = createCreatureCard("Spell");
        StackEntry spellEntry = creatureSpellEntry(spell, player1Id);
        gd.stack.add(spellEntry);
        StackEntry counterEntry = counterSpellEntry(createInstantCard("Spell Crumple"), player2Id, spell.getId());

        counterSpellHandler.resolve(gd, counterEntry,
                new CounterSpellEffect(CounteredSpellDestination.LIBRARY_BOTTOM));

        assertThat(gd.playerDecks.get(player1Id)).containsExactly(existingTopCard, spell);
        verify(graveyardService, never()).putSpellIntoGraveyard(any(), any(), anyBoolean());
    }

    @Test
    void libraryBottomCounterExilesFlashbackSpell() {
        Card spell = createInstantCard("Flashback spell");
        StackEntry target = instantSpellEntry(spell, player1Id, null);
        target.setCastWithFlashback(true);
        gd.stack.add(target);
        StackEntry counter = counterSpellEntry(createInstantCard("Spell Crumple"), player2Id, spell.getId());

        counterSpellHandler.resolve(gd, counter,
                new CounterSpellEffect(CounteredSpellDestination.LIBRARY_BOTTOM));

        verify(exileService).exileCard(gd, player1Id, spell);
        assertThat(gd.stack).doesNotContain(target);
    }

    // ===== Helper methods =====

        private Card createCard(String name) {
            Card card = new Card();
            card.setName(name);
            return card;
        }

        private Card createCreatureCard(String name) {
            Card card = createCard(name);
            card.setType(CardType.CREATURE);
            return card;
        }

        private Card createInstantCard(String name) {
            Card card = createCard(name);
            card.setType(CardType.INSTANT);
            return card;
        }

        private StackEntry creatureSpellEntry(Card card, UUID controllerId) {
            return new StackEntry(StackEntryType.CREATURE_SPELL, card, controllerId,
                    card.getName(), List.of());
        }

        private StackEntry instantSpellEntry(Card card, UUID controllerId, UUID targetId) {
            return new StackEntry(StackEntryType.INSTANT_SPELL, card, controllerId,
                    card.getName(), List.of(new CounterSpellEffect()), 0, targetId, null);
        }

        private StackEntry counterSpellEntry(Card card, UUID controllerId, UUID targetCardId) {
            return new StackEntry(StackEntryType.INSTANT_SPELL, card, controllerId,
                    card.getName(), List.of(new CounterSpellEffect()), 0, targetCardId, null);
        }

        // =========================================================================
        // resolveCounterSpell (CounterSpellEffect)
        // =========================================================================

    @Test
            @DisplayName("Counters a creature spell and puts it in the graveyard")
            void countersCreatureSpellAndPutsInGraveyard() {
                Card bears = createCreatureCard("Grizzly Bears");
                StackEntry bearsEntry = creatureSpellEntry(bears, player1Id);
                gd.stack.add(bearsEntry);

                Card cancel = createInstantCard("Cancel");
                StackEntry cancelEntry = counterSpellEntry(cancel, player2Id, bears.getId());

                counterSpellHandler.resolve(gd, cancelEntry, new CounterSpellEffect());

                assertThat(gd.stack).noneMatch(se -> se.getCard().getName().equals("Grizzly Bears"));
                verify(graveyardService).putSpellIntoGraveyard(gd, bearsEntry, false);
                verify(stateTriggerService).cleanupResolvedStateTrigger(gd, bearsEntry);
            }

            @Test
            @DisplayName("Counters an instant spell and puts it in the graveyard")
            void countersInstantSpellAndPutsInGraveyard() {
                Card might = createInstantCard("Might of Oaks");
                StackEntry mightEntry = new StackEntry(StackEntryType.INSTANT_SPELL, might, player1Id,
                        might.getName(), List.of());
                gd.stack.add(mightEntry);

                Card cancel = createInstantCard("Cancel");
                StackEntry cancelEntry = counterSpellEntry(cancel, player2Id, might.getId());

                counterSpellHandler.resolve(gd, cancelEntry, new CounterSpellEffect());

                assertThat(gd.stack).noneMatch(se -> se.getCard().getName().equals("Might of Oaks"));
                verify(graveyardService).putSpellIntoGraveyard(gd, mightEntry, false);
            }

            @Test
            @DisplayName("Counters a spell and puts it in its owner's hand")
            void countersSpellAndPutsItInOwnersHand() {
                gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
                gd.playerHands.put(player2Id, Collections.synchronizedList(new ArrayList<>()));

                Card bears = createCreatureCard("Grizzly Bears");
                StackEntry bearsEntry = creatureSpellEntry(bears, player1Id);
                gd.stack.add(bearsEntry);

                Card remand = createInstantCard("Remand");
                StackEntry remandEntry = new StackEntry(StackEntryType.INSTANT_SPELL, remand, player2Id,
                        remand.getName(), List.of(new CounterSpellEffect(CounteredSpellDestination.HAND)),
                        0, bears.getId(), null);

                counterSpellHandler.resolve(gd, remandEntry,
                        new CounterSpellEffect(CounteredSpellDestination.HAND));

                assertThat(gd.stack).noneMatch(se -> se.getCard().getName().equals("Grizzly Bears"));
                assertThat(gd.playerHands.get(player1Id)).containsExactly(bears);
                verify(graveyardService, never()).putSpellIntoGraveyard(any(), any(), anyBoolean());
            }

            @Test
            @DisplayName("Does nothing when target spell is no longer on the stack")
            void doesNothingWhenTargetNoLongerOnStack() {
                UUID removedCardId = UUID.randomUUID();
                Card cancel = createInstantCard("Cancel");
                StackEntry cancelEntry = counterSpellEntry(cancel, player2Id, removedCardId);

                counterSpellHandler.resolve(gd, cancelEntry, new CounterSpellEffect());

                verify(graveyardService, never()).putSpellIntoGraveyard(any(), any(), anyBoolean());
                verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
            }

            @Test
            @DisplayName("Does not counter an uncounterable spell")
            void doesNotCounterUncounterableSpell() {
                Card bears = createCreatureCard("Grizzly Bears");
                StackEntry bearsEntry = creatureSpellEntry(bears, player1Id);
                gd.stack.add(bearsEntry);

                Card cancel = createInstantCard("Cancel");
                StackEntry cancelEntry = counterSpellEntry(cancel, player2Id, bears.getId());

                when(gameQueryService.isUncounterable(gd, bears)).thenReturn(true);

                counterSpellHandler.resolve(gd, cancelEntry, new CounterSpellEffect());

                assertThat(gd.stack).contains(bearsEntry);
                verify(graveyardService, never()).putSpellIntoGraveyard(any(), any(), anyBoolean());
            }

            @Test
            @DisplayName("Countered spell is logged via broadcast")
            void counteredSpellIsLogged() {
                Card bears = createCreatureCard("Grizzly Bears");
                StackEntry bearsEntry = creatureSpellEntry(bears, player1Id);
                gd.stack.add(bearsEntry);

                Card cancel = createInstantCard("Cancel");
                StackEntry cancelEntry = counterSpellEntry(cancel, player2Id, bears.getId());

                counterSpellHandler.resolve(gd, cancelEntry, new CounterSpellEffect());

                verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Grizzly Bears is countered.")));
            }

            @Test
            @DisplayName("Countered copy ceases to exist and does not go to the graveyard")
            void counteredCopyDoesNotGoToGraveyard() {
                Card bears = createCreatureCard("Grizzly Bears");
                StackEntry bearsEntry = creatureSpellEntry(bears, player1Id);
                bearsEntry.setCopy(true);
                gd.stack.add(bearsEntry);

                Card cancel = createInstantCard("Cancel");
                StackEntry cancelEntry = counterSpellEntry(cancel, player2Id, bears.getId());

                counterSpellHandler.resolve(gd, cancelEntry, new CounterSpellEffect());

                assertThat(gd.stack).noneMatch(se -> se.getCard().getName().equals("Grizzly Bears"));
                verify(graveyardService, never()).putSpellIntoGraveyard(any(), any(), anyBoolean());
                verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Grizzly Bears is countered.")));
            }

            @Test
            @DisplayName("Does nothing when targetId is null")
            void doesNothingWhenTargetIdIsNull() {
                Card cancel = createInstantCard("Cancel");
                StackEntry cancelEntry = counterSpellEntry(cancel, player2Id, null);

                counterSpellHandler.resolve(gd, cancelEntry, new CounterSpellEffect());

                verify(graveyardService, never()).putSpellIntoGraveyard(any(), any(), anyBoolean());
                verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
            }

            @Test
            @DisplayName("Does not counter a spell protected from counter by spell color")
            void doesNotCounterProtectedBySpellColor() {
                Card bears = createCreatureCard("Grizzly Bears");
                StackEntry bearsEntry = creatureSpellEntry(bears, player1Id);
                gd.stack.add(bearsEntry);

                Card cancel = createInstantCard("Cancel");
                cancel.setColor(CardColor.BLUE);
                StackEntry cancelEntry = counterSpellEntry(cancel, player2Id, bears.getId());

                when(gameQueryService.isProtectedFromCounterBySpellColor(eq(gd), eq(player1Id), eq(cancelEntry)))
                        .thenReturn(true);

                counterSpellHandler.resolve(gd, cancelEntry, new CounterSpellEffect());

                assertThat(gd.stack).contains(bearsEntry);
                verify(graveyardService, never()).putSpellIntoGraveyard(any(), any(), anyBoolean());
            }

            @Test
            @DisplayName("Counters an activated ability A?€�t removes from stack without graveyard")
            void countersActivatedAbilityWithoutGraveyard() {
                Card fumeSpitter = createCreatureCard("Fume Spitter");
                StackEntry abilityEntry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, fumeSpitter, player1Id,
                        "Fume Spitter's ability", List.of());
                gd.stack.add(abilityEntry);

                Card stormtamer = createCreatureCard("Siren Stormtamer");
                StackEntry counterEntry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, stormtamer, player2Id,
                        "Siren Stormtamer's ability", List.of(new CounterSpellEffect()), 0,
                        abilityEntry.getTargetableId(), null);

                counterSpellHandler.resolve(gd, counterEntry, new CounterSpellEffect());

                assertThat(gd.stack).noneMatch(se -> se.getCard().getName().equals("Fume Spitter"));
                verify(graveyardService, never()).putSpellIntoGraveyard(any(), any(), anyBoolean());
                verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Fume Spitter's ability is countered.")));
            }

            @Test
            @DisplayName("Counters a triggered ability A?€�t removes from stack without graveyard")
            void countersTriggeredAbilityWithoutGraveyard() {
                Card source = createCreatureCard("Some Creature");
                StackEntry abilityEntry = TestStackDoor.triggered(source, player1Id,
                        "Some Creature's ability", List.of());
                gd.stack.add(abilityEntry);

                Card counter = createInstantCard("Stifle");
                StackEntry counterEntry = counterSpellEntry(counter, player2Id, abilityEntry.getTargetableId());

                counterSpellHandler.resolve(gd, counterEntry, new CounterSpellEffect());

                assertThat(gd.stack).noneMatch(se -> se.getCard().getName().equals("Some Creature"));
                verify(graveyardService, never()).putSpellIntoGraveyard(any(), any(), anyBoolean());
                verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Some Creature's ability is countered.")));
            }

    @Test
    @DisplayName("Counters the triggering spell without a target and leaves the trigger's own entry alone")
    void countersTheTriggeringSpell() {
        Card gorgers = createCreatureCard("Brain Gorgers");
        StackEntry spellEntry = creatureSpellEntry(gorgers, player1Id);
        gd.stack.add(spellEntry);
        CounterSpellEffect counter = CounterSpellEffect.triggeringSpell();
        StackEntry trigger = TestStackDoor.triggered(gorgers, player1Id, "Brain Gorgers's ability", List.of(counter));
        gd.stack.add(trigger);
        when(subjectResolutionService.spellOnStack(gd, trigger, counter.spell())).thenReturn(spellEntry);

        counterSpellHandler.resolve(gd, trigger, counter);

        assertThat(gd.stack).containsExactly(trigger);
        verify(graveyardService).putSpellIntoGraveyard(gd, spellEntry, false);
    }

    @Test
    @DisplayName("Does nothing when the triggering spell has left the stack")
    void doesNothingWhenTheTriggeringSpellLeft() {
        Card gorgers = createCreatureCard("Brain Gorgers");
        CounterSpellEffect counter = CounterSpellEffect.triggeringSpell();
        StackEntry trigger = TestStackDoor.triggered(gorgers, player1Id, "Brain Gorgers's ability", List.of(counter));
        gd.stack.add(trigger);
        when(subjectResolutionService.spellOnStack(gd, trigger, counter.spell())).thenReturn(null);

        counterSpellHandler.resolve(gd, trigger, counter);

        assertThat(gd.stack).containsExactly(trigger);
        verify(graveyardService, never()).putSpellIntoGraveyard(any(), any(), anyBoolean());
    }
}
