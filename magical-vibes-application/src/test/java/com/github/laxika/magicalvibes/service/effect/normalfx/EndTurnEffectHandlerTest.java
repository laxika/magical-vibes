package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.GameLog;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaExpiry;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.EndTurnEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.combat.CombatService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.turn.TurnCleanupService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.DelayedReferents;
import com.github.laxika.magicalvibes.model.ExtraTurnGrant;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.ControllerLosesGameEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@ExtendWith(MockitoExtension.class)
class EndTurnEffectHandlerTest {

    @Test
    void endingExtraTurnExpiresOnlyItsOwnDelayedLoss() {
        Card source = new Card();
        var thisTurn = loseGameAtEndStep(source, DelayedReferents.NONE.duringExtraTurn(7L));
        var laterTurn = loseGameAtEndStep(source, DelayedReferents.NONE.duringExtraTurn(8L));
        var nextEndStep = loseGameAtEndStep(source, DelayedReferents.NONE.afterTurn(1));
        gd.currentExtraTurn = new ExtraTurnGrant(7L, player1Id, false, false, false);
        gd.temporaryGlobalTriggeredAbilities.add(thisTurn);
        gd.temporaryGlobalTriggeredAbilities.add(laterTurn);
        gd.temporaryGlobalTriggeredAbilities.add(nextEndStep);

        turnSupport.skipToCleanupStep(gd);

        assertThat(gd.delayedStepAbilities(StepTrigger.Moment.END_STEP))
                .containsExactly(laterTurn, nextEndStep);
    }

    private TemporaryGlobalTriggeredAbility loseGameAtEndStep(Card source, DelayedReferents referents) {
        return TemporaryGlobalTriggeredAbility.atNextStep(player1Id, source,
                new TriggeredAbility(Triggers.endStep(ActivePlayer.ANY), new ControllerLosesGameEffect()), null, null,
                null, referents);
    }

    @Mock private CombatService combatService;
    @Mock private GameLogService gameLogService;
    @Mock private CreatureControlService creatureControlService;
    @Mock private TurnCleanupService turnCleanupService;
    @Mock private ExileService exileService;
    @InjectMocks
    private TurnSupport turnSupport;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private EndTurnEffectHandler endTurnEffectHandler;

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
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        endTurnEffectHandler = new EndTurnEffectHandler(turnSupport, gameLogService, exileService);

    }

    // ===== Helper methods =====

        private Card createCard(String name, CardType type) {
            Card card = new Card();
            card.setName(name);
            card.setType(type);
            return card;
        }

        private StackEntry createTargetedEntry(Card card, UUID controllerId, UUID targetId, List<com.github.laxika.magicalvibes.model.effect.CardEffect> effects) {
            return new StackEntry(
                    StackEntryType.SORCERY_SPELL, card, controllerId, card.getName(),
                    effects, 0, targetId, null
            );
        }

        private StackEntry createUntargetedEntry(Card card, UUID controllerId, List<com.github.laxika.magicalvibes.model.effect.CardEffect> effects) {
            return new StackEntry(
                    StackEntryType.INSTANT_SPELL, card, controllerId, card.getName(),
                    effects, 0
            );
        }

        // =========================================================================
        // ExtraTurnEffect
        // =========================================================================

    @Test
            @DisplayName("Clears pending may abilities (rule 725.1a)")
            void clearsPendingMayAbilities() {
                Card sourceCard = createCard("Soul Warden", CardType.CREATURE);
                gd.pendingMayAbilities.add(new com.github.laxika.magicalvibes.model.PendingMayAbility(
                        sourceCard, player1Id, List.of(), GameText.plain("test")));

                Card card = createCard("Time Stop", CardType.INSTANT);
                StackEntry entry = createUntargetedEntry(card, player1Id, List.of(new EndTurnEffect()));

                endTurnEffectHandler.resolve(gd, entry, new EndTurnEffect());

                assertThat(gd.pendingMayAbilities).isEmpty();
            }

            @Test
            @DisplayName("Exiles spell cards on the stack (rule 725.1b)")
            void exilesSpellsOnStack() {
                Card creatureCard = createCard("Grizzly Bears", CardType.CREATURE);
                Card sorceryCard = createCard("Divination", CardType.SORCERY);
                StackEntry creatureEntry = new StackEntry(creatureCard, player1Id);
                StackEntry sorceryEntry = new StackEntry(
                        StackEntryType.SORCERY_SPELL, sorceryCard, player2Id, "Divination",
                        List.of(), 0
                );
                gd.stack.add(creatureEntry);
                gd.stack.add(sorceryEntry);

                Card timeStop = createCard("Time Stop", CardType.INSTANT);
                StackEntry entry = createUntargetedEntry(timeStop, player1Id, List.of(new EndTurnEffect()));

                endTurnEffectHandler.resolve(gd, entry, new EndTurnEffect());

                assertThat(gd.stack).isEmpty();
                verify(exileService).exileCard(gd, player1Id, creatureCard);
                verify(exileService).exileCard(gd, player2Id, sorceryCard);
            }

            @Test
            @DisplayName("Triggered abilities on the stack cease to exist without exile")
            void triggeredAbilitiesCeaseToExist() {
                Card triggerSource = createCard("Soul Warden", CardType.CREATURE);
                StackEntry triggeredEntry = TestStackDoor.triggered(triggerSource, player1Id, "Soul Warden trigger",
                        List.of(), 0
                );
                gd.stack.add(triggeredEntry);

                Card timeStop = createCard("Time Stop", CardType.INSTANT);
                StackEntry entry = createUntargetedEntry(timeStop, player1Id, List.of(new EndTurnEffect()));

                endTurnEffectHandler.resolve(gd, entry, new EndTurnEffect());

                assertThat(gd.stack).isEmpty();
                verify(exileService, never()).exileCard(eq(gd), eq(player1Id), eq(triggerSource));
            }

            @Test
            @DisplayName("Clears combat state")
            void clearsCombatState() {
                Card card = createCard("Time Stop", CardType.INSTANT);
                StackEntry entry = createUntargetedEntry(card, player1Id, List.of(new EndTurnEffect()));

                endTurnEffectHandler.resolve(gd, entry, new EndTurnEffect());

                verify(combatService).clearCombatState(gd);
            }

            @Test
            @DisplayName("Keeps the delayed at-end-of-combat abilities for the next end of combat (CR 603.7b)")
            void keepsDelayedEndOfCombatAbilities() {
                gd.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.atNextStep(
                        Triggers.endOfCombat(), player1Id, createCard("Geist of Saint Traft", CardType.CREATURE),
                        null, UUID.randomUUID(), new ExileTargetPermanentEffect()));

                Card card = createCard("Time Stop", CardType.INSTANT);
                StackEntry entry = createUntargetedEntry(card, player1Id, List.of(new EndTurnEffect()));

                endTurnEffectHandler.resolve(gd, entry, new EndTurnEffect());

                assertThat(gd.delayedStepAbilities(StepTrigger.Moment.END_OF_COMBAT)).hasSize(1);
            }

            @Test
            @DisplayName("Sets current step to CLEANUP (rule 725.1d)")
            void setsStepToCleanup() {
                gd.currentStep = TurnStep.PRECOMBAT_MAIN;

                Card card = createCard("Time Stop", CardType.INSTANT);
                StackEntry entry = createUntargetedEntry(card, player1Id, List.of(new EndTurnEffect()));

                endTurnEffectHandler.resolve(gd, entry, new EndTurnEffect());

                assertThat(gd.currentStep).isEqualTo(TurnStep.CLEANUP);
            }

            @Test
            @DisplayName("Resets end-of-turn modifiers")
            void resetsEndOfTurnModifiers() {
                Card card = createCard("Time Stop", CardType.INSTANT);
                StackEntry entry = createUntargetedEntry(card, player1Id, List.of(new EndTurnEffect()));

                endTurnEffectHandler.resolve(gd, entry, new EndTurnEffect());

                verify(turnCleanupService).applyCleanupResets(gd);
            }

            @Test
            @DisplayName("Returns stolen creatures")
            void returnsStolenCreatures() {
                Card card = createCard("Time Stop", CardType.INSTANT);
                StackEntry entry = createUntargetedEntry(card, player1Id, List.of(new EndTurnEffect()));

                endTurnEffectHandler.resolve(gd, entry, new EndTurnEffect());

                verify(creatureControlService).reconcileControl(gd);
            }

            @Test
            @DisplayName("Clears priority passed set")
            void clearsPriorityPassed() {
                gd.priorityPassedBy.add(player1Id);
                gd.priorityPassedBy.add(player2Id);

                Card card = createCard("Time Stop", CardType.INSTANT);
                StackEntry entry = createUntargetedEntry(card, player1Id, List.of(new EndTurnEffect()));

                endTurnEffectHandler.resolve(gd, entry, new EndTurnEffect());

                assertThat(gd.priorityPassedBy).isEmpty();
            }

            @Test
            @DisplayName("Exiles the resolving spell before skipping to cleanup instead of flagging it")
            void exilesResolvingSpellImmediately() {
                assertThat(gd.endTurnRequested).isFalse();

                Card card = createCard("Time Stop", CardType.INSTANT);
                StackEntry entry = createUntargetedEntry(card, player1Id, List.of(new EndTurnEffect()));

                endTurnEffectHandler.resolve(gd, entry, new EndTurnEffect());

                verify(exileService).exileCard(gd, player1Id, card);
                assertThat(gd.endTurnRequested).isFalse();
            }

            @Test
            @DisplayName("Logs 'The turn ends.'")
            void logsTurnEnds() {
                Card card = createCard("Time Stop", CardType.INSTANT);
                StackEntry entry = createUntargetedEntry(card, player1Id, List.of(new EndTurnEffect()));

                endTurnEffectHandler.resolve(gd, entry, new EndTurnEffect());

                verify(gameLogService).append(eq(gd), eq(GameLog.text("The turn ends.")));
            }

            @Test
            @DisplayName("Exiles multiple spell types from the stack")
            void exilesMultipleSpellTypes() {
                Card instant = createCard("Lightning Bolt", CardType.INSTANT);
                Card enchantment = createCard("Pacifism", CardType.ENCHANTMENT);
                Card artifact = createCard("Sol Ring", CardType.ARTIFACT);

                gd.stack.add(new StackEntry(
                        StackEntryType.INSTANT_SPELL, instant, player1Id, "Lightning Bolt",
                        List.of(), 0
                ));
                gd.stack.add(new StackEntry(
                        StackEntryType.ENCHANTMENT_SPELL, enchantment, player2Id, "Pacifism",
                        List.of(), 0
                ));
                gd.stack.add(new StackEntry(
                        StackEntryType.ARTIFACT_SPELL, artifact, player1Id, "Sol Ring",
                        List.of(), 0
                ));

                Card timeStop = createCard("Time Stop", CardType.INSTANT);
                StackEntry entry = createUntargetedEntry(timeStop, player1Id, List.of(new EndTurnEffect()));

                endTurnEffectHandler.resolve(gd, entry, new EndTurnEffect());

                assertThat(gd.stack).isEmpty();
                verify(exileService).exileCard(gd, player1Id, instant);
                verify(exileService).exileCard(gd, player2Id, enchantment);
                verify(exileService).exileCard(gd, player1Id, artifact);
            }

    @Test
    @DisplayName("Ending the combat phase or the turn ends the duration of mana kept until end of combat, then drains the pools")
    void combatManaIsLostWhenAnEffectEndsTheCombatPhase() {
        ManaPool pool = new ManaPool();
        pool.addManaUntilEndOfCombat(ManaColor.RED, 6);
        gd.playerManaPools.put(player1Id, pool);

        turnSupport.clearCombatState(gd);
        turnSupport.skipToCleanupStep(gd);

        assertThat(pool.get(ManaColor.RED, ManaExpiry.END_OF_COMBAT)).isZero();
        assertThat(pool.get(ManaColor.RED, ManaExpiry.STEP)).isEqualTo(6);
        verify(turnCleanupService).drainManaPools(gd);
    }
}
