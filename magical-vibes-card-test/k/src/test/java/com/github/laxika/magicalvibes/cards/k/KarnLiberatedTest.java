package com.github.laxika.magicalvibes.cards.k;


import com.github.laxika.magicalvibes.model.rules.ActivationHistory;
import com.github.laxika.magicalvibes.model.PendingInteraction;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.d.DiregrafGhoul;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.s.SoulWarden;
import com.github.laxika.magicalvibes.cards.s.SteamVents;
import com.github.laxika.magicalvibes.cards.s.StigmaLasher;
import com.github.laxika.magicalvibes.cards.b.Batterskull;
import com.github.laxika.magicalvibes.cards.m.MutagenicGrowth;
import com.github.laxika.magicalvibes.cards.n.NumbingDose;
import com.github.laxika.magicalvibes.cards.p.PorcelainLegionnaire;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CopySpellOrAbilityEffect;
import com.github.laxika.magicalvibes.model.rules.EntryHistory;
import com.github.laxika.magicalvibes.model.rules.LifeEvent;
import com.github.laxika.magicalvibes.model.trigger.AbilityTrigger;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.RingState;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CopyTriggeringSpellEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedControllerSpellCastTriggerEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.SacrificeHistory;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import com.github.laxika.magicalvibes.testutil.LifeHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DayNight;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;

@CardUsed({KarnLiberated.class, GrizzlyBears.class, Forest.class})
class KarnLiberatedTest extends BaseCardTest {

    @Test
    @DisplayName("Casting puts planeswalker spell on the stack")
    void castingPutsOnStack() {
        harness.setHand(player1, List.of(new KarnLiberated()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.castPlaneswalker(player1, 0);

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.PLANESWALKER_SPELL);
        assertThat(entry.getCard().getName()).isEqualTo("Karn Liberated");
    }

    @Test
    @DisplayName("Resolving puts Karn on battlefield with loyalty 6")
    void resolvingEntersBattlefieldWithLoyalty() {
        harness.setHand(player1, List.of(new KarnLiberated()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.castPlaneswalker(player1, 0);
        harness.passBothPriorities();

        Permanent karn = findPermanent(player1, "Karn Liberated");
        assertThat(karn.getCounterCount(CounterType.LOYALTY)).isEqualTo(6);
        assertThat(karn.isSummoningSick()).isFalse();
    }

    @Nested
    @DisplayName("+4 ability")
    @CardUsed({KarnLiberated.class, GrizzlyBears.class, Forest.class})
    class PlusFourAbility {

        @Test
        @DisplayName("+4 increases loyalty and prompts target to exile from hand")
        void plusFourIncreasesLoyaltyAndPrompts() {
            Permanent karn = addReadyKarn(player1);
            harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears(), new Forest())));

            harness.activateAbility(player1, 0, 0, null, player2.getId());
            harness.passBothPriorities();

            assertThat(karn.getCounterCount(CounterType.LOYALTY)).isEqualTo(10); // 6 + 4
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(((PendingInteraction.MultiGraveyardChoice) gd.interaction.activeInteraction()).playerId()).isEqualTo(player2.getId());
        }

        @Test
        @DisplayName("Target player exiles a card of their choice")
        void targetExilesCardOfChoice() {
            addReadyKarn(player1);
            GrizzlyBears bears = new GrizzlyBears();
            harness.setHand(player2, new ArrayList<>(List.of(bears, new Forest())));

            harness.activateAbility(player1, 0, 0, null, player2.getId());
            harness.passBothPriorities();

            // Target player (player2) chooses which card to exile
            harness.handleMultipleCardsChosen(player2, List.of(bears.getId()));

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
            assertThat(gd.playerHands.get(player2.getId()).getFirst().getName()).isEqualTo("Forest");

            // Card should be in exile, not graveyard
            assertThat(gd.getPlayerExiledCards(player2.getId()))
                    .anyMatch(c -> c.getName().equals("Grizzly Bears"));
            harness.assertNotInGraveyard(player2, "Grizzly Bears");
        }

        @Test
        @DisplayName("Exiled card is tracked with Karn's permanent")
        void exiledCardTrackedWithKarn() {
            Permanent karn = addReadyKarn(player1);
            harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears())));

            harness.activateAbility(player1, 0, 0, null, player2.getId());
            harness.passBothPriorities();

            // Card should be tracked in permanentExiledCards with Karn's permanent ID
            List<com.github.laxika.magicalvibes.model.Card> karnExiled = gd.getCardsExiledByPermanent(karn.getId());
            assertThat(karnExiled).isNotNull();
            assertThat(karnExiled).anyMatch(c -> c.getName().equals("Grizzly Bears"));
        }

        @Test
        @DisplayName("Can target self to exile from own hand")
        void canTargetSelf() {
            addReadyKarn(player1);
            Forest forest = new Forest();
            harness.setHand(player1, new ArrayList<>(List.of(new GrizzlyBears(), forest)));

            harness.activateAbility(player1, 0, 0, null, player1.getId());
            harness.passBothPriorities();

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(((PendingInteraction.MultiGraveyardChoice) gd.interaction.activeInteraction()).playerId()).isEqualTo(player1.getId());

            harness.handleMultipleCardsChosen(player1, List.of(forest.getId()));

            assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
            assertThat(gd.getPlayerExiledCards(player1.getId()))
                    .anyMatch(c -> c.getName().equals("Forest"));
        }

        @Test
        @DisplayName("Target with empty hand results in no prompt")
        void targetWithEmptyHand() {
            addReadyKarn(player1);
            harness.setHand(player2, new ArrayList<>());

            harness.activateAbility(player1, 0, 0, null, player2.getId());
            harness.passBothPriorities();

            // No exile prompt since hand is empty
            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        }

        @Test
        @DisplayName("Caster cannot make the exile choice for the target")
        void casterCannotChooseForTarget() {
            addReadyKarn(player1);
            GrizzlyBears bears = new GrizzlyBears();
            harness.setHand(player2, new ArrayList<>(List.of(bears, new Forest())));

            harness.activateAbility(player1, 0, 0, null, player2.getId());
            harness.passBothPriorities();

            assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(bears.getId())))
                    .isInstanceOf(IllegalStateException.class);
        }
    }

    @Nested
    @DisplayName("−3 ability")
    @CardUsed({KarnLiberated.class, GrizzlyBears.class})
    class MinusThreeAbility {

        @Test
        @DisplayName("−3 exiles target permanent and decreases loyalty")
        void minusThreeExilesTargetPermanent() {
            Permanent karn = addReadyKarn(player1);
            harness.addToBattlefield(player2, new GrizzlyBears());
            Permanent bears = findPermanent(player2, "Grizzly Bears");

            harness.activateAbility(player1, 0, 1, null, bears.getId());
            harness.passBothPriorities();

            assertThat(karn.getCounterCount(CounterType.LOYALTY)).isEqualTo(3); // 6 - 3
            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
            assertThat(gd.getPlayerExiledCards(player2.getId()))
                    .anyMatch(c -> c.getName().equals("Grizzly Bears"));
        }

        @Test
        @DisplayName("Exiled permanent is tracked with Karn's permanent")
        void exiledPermanentTrackedWithKarn() {
            Permanent karn = addReadyKarn(player1);
            harness.addToBattlefield(player2, new GrizzlyBears());
            Permanent bears = findPermanent(player2, "Grizzly Bears");

            harness.activateAbility(player1, 0, 1, null, bears.getId());
            harness.passBothPriorities();

            List<com.github.laxika.magicalvibes.model.Card> karnExiled = gd.getCardsExiledByPermanent(karn.getId());
            assertThat(karnExiled).isNotNull();
            assertThat(karnExiled).anyMatch(c -> c.getName().equals("Grizzly Bears"));
        }

        @Test
        @DisplayName("Can exile own permanent")
        void canExileOwnPermanent() {
            addReadyKarn(player1);
            harness.addToBattlefield(player1, new GrizzlyBears());
            Permanent bears = findPermanent(player1, "Grizzly Bears");

            // Karn is at index 0, bears at index 1
            harness.activateAbility(player1, 0, 1, null, bears.getId());
            harness.passBothPriorities();

            harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("Cannot activate with insufficient loyalty")
        void cannotActivateWithInsufficientLoyalty() {
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 2); // Less than 3
            harness.addToBattlefield(player2, new GrizzlyBears());
            Permanent bears = findPermanent(player2, "Grizzly Bears");

            assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, bears.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough loyalty");
        }
    }

    @Nested
    @DisplayName("−14 ability")
    @CardUsed({KarnLiberated.class, GrizzlyBears.class, Forest.class})
    class MinusFourteenAbility {

        @Test
        @DisplayName("−14 restarts the game and puts exiled cards onto battlefield")
        void restartGamePutsExiledCardsOntoBattlefield() {
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);

            // Exile a creature with Karn's -3 first
            harness.addToBattlefield(player2, new GrizzlyBears());
            Permanent bears = findPermanent(player2, "Grizzly Bears");
            harness.activateAbility(player1, 0, 1, null, bears.getId());
            harness.passBothPriorities();

            // Verify bear is tracked with Karn
            assertThat(gd.getCardsExiledByPermanent(karn.getId()))
                    .anyMatch(c -> c.getName().equals("Grizzly Bears"));

            // Reset loyalty ability flag and set loyalty to 14
            LastTurnFixtures.endTurn(gd);
            karn.setCounterCount(CounterType.LOYALTY, 14);

            // Activate -14 (ultimate)
            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();

            // Game enters mulligan phase after restart.
            assertThat(gd.status).isEqualTo(GameStatus.MULLIGAN);
            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
            assertThat(gd.playerHands.get(player1.getId())).hasSize(7);
            assertThat(gd.playerHands.get(player2.getId())).hasSize(7);

            // Complete mulligans — Karn's exiled cards enter battlefield
            harness.skipMulligan();

            // Grizzly Bears should be on player1's battlefield (controller of Karn)
            harness.assertOnBattlefield(player1, "Grizzly Bears");

            // ...and must have LEFT exile — a card can only exist in one zone
            assertThat(gd.getPlayerExiledCards(player1.getId()))
                    .noneMatch(c -> c.getName().equals("Grizzly Bears"));
            assertThat(gd.getPlayerExiledCards(player2.getId()))
                    .noneMatch(c -> c.getName().equals("Grizzly Bears"));

            // Controller goes first
            assertThat(gd.activePlayerId).isEqualTo(player1.getId());
        }

        @Test
        @DisplayName("−14 with no exiled cards still restarts the game")
        void restartWithNoExiledCards() {
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);

            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();

            // Game enters mulligan phase
            assertThat(gd.status).isEqualTo(GameStatus.MULLIGAN);

            // Complete mulligans
            harness.skipMulligan();

            // Game should have restarted — life reset, hands drawn
            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
            assertThat(gd.playerHands.get(player1.getId())).hasSize(7);
            assertThat(gd.playerHands.get(player2.getId())).hasSize(7);
        }

        @Test
        @DisplayName("−14 ends the delayed triggered abilities of the restarted game")
        void restartEndsDelayedAbilities() {
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            gd.addDelayedAbility(TemporaryGlobalTriggeredAbility.nextThisTurn(player1.getId(),
                    new GrizzlyBears(), new TriggeredAbility(Triggers.youActivateNonManaAbility()
                            .withKind(AbilityTrigger.AbilityKind.EXHAUST), CopySpellOrAbilityEffect.triggering()),
                    null));
            gd.addDelayedAbility(new TemporaryGlobalTriggeredAbility(player2.getId(),
                    new GrizzlyBears(), RegisterDelayedControllerSpellCastTriggerEffect.nextThisTurn(
                            CardPredicateUtils.instantOrSorcery(), List.of(new CopyTriggeringSpellEffect()))
                            .delayedAbility()));

            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();

            // The restarted game ended (CR 728.1); the new one has none of its delayed abilities.
            assertThat(gd.status).isEqualTo(GameStatus.MULLIGAN);
            assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
        }

        @Test
        @DisplayName("A phased-out permanent's card is in its owner's deck in the new game")
        void restartReturnsPhasedOutPermanents() {
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            gd.playerBattlefields.get(player2.getId()).remove(bears);
            gd.phasedOutPermanents.computeIfAbsent(player2.getId(), id -> new ArrayList<>()).add(bears);

            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();

            // Phased-out permanents are involved in the new game (CR 728.2).
            assertThat(gd.phasedOutPermanents.values()).allMatch(List::isEmpty);
            assertThat(handAndLibrary(player2)).contains(bears.getCard());
        }

        @Test
        @DisplayName("Anted cards are in their owners' decks in the new game and no longer in the ante")
        void restartReturnsAntedCards() {
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            Card stamped = new GrizzlyBears();
            stamped.setOwnerId(player1.getId());
            Card unstamped = new GrizzlyBears();
            gd.addToAnte(player1.getId(), stamped);
            gd.addToAnte(player2.getId(), unstamped);

            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();

            // CR 728.2: every card of the restarted game is in the new one.
            assertThat(gd.antedCardIds).isEmpty();
            assertThat(gd.exiledCards).isEmpty();
            assertThat(handAndLibrary(player1)).containsOnlyOnce(stamped);
            assertThat(handAndLibrary(player2)).containsOnlyOnce(unstamped);
        }

        @Test
        @DisplayName("A spell on the stack as the game restarts is in its owner's deck in the new game")
        void restartReturnsSpellsOnTheStack() {
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            GrizzlyBears bears = new GrizzlyBears();
            bears.setOwnerId(player2.getId());
            harness.activateAbility(player1, 0, 2, null, null);
            gd.stack.addFirst(new StackEntry(bears, player2.getId()));

            harness.passBothPriorities();

            assertThat(gd.status).isEqualTo(GameStatus.MULLIGAN);
            assertThat(gd.stack).isEmpty();
            assertThat(handAndLibrary(player2)).contains(bears);
        }

        @Test
        @DisplayName("Players keep no counters, designations or other effects of the restarted game")
        void restartForgetsWhatPlayersHad() {
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            gd.playerPoisonCounters.put(player2.getId(), 3);
            gd.playerEnergyCounters.put(player2.getId(), 4);
            gd.playerExperienceCounters.put(player2.getId(), 5);
            gd.playerRadCounters.put(player2.getId(), 6);
            gd.playersWithCityBlessing.add(player2.getId());
            gd.monarchPlayerId = player2.getId();
            gd.initiativePlayerId = player2.getId();
            gd.dayNight = DayNight.NIGHT;

            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();
            harness.skipMulligan();

            // "Players won't have any counters or emblems they had in the original game" (Karn Liberated's rulings).
            assertThat(gd.playerPoisonCounters.getOrDefault(player2.getId(), 0)).isZero();
            assertThat(gd.playerEnergyCounters.getOrDefault(player2.getId(), 0)).isZero();
            assertThat(gd.playerExperienceCounters.getOrDefault(player2.getId(), 0)).isZero();
            assertThat(gd.playerRadCounters.getOrDefault(player2.getId(), 0)).isZero();
            assertThat(gd.playersWithCityBlessing).isEmpty();
            assertThat(gd.monarchPlayerId).isNull();
            assertThat(gd.initiativePlayerId).isNull();
            assertThat(gd.dayNight).isNotEqualTo(DayNight.NIGHT);
        }

        @Test
        @DisplayName("In a Commander game each commander starts in the command zone, without tax or damage dealt, at 40 life")
        void restartedCommanderGame() {
            gd.format = DeckFormat.COMMANDER;
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            GrizzlyBears commander = new GrizzlyBears();
            commander.setOwnerId(player2.getId());
            gd.addCommander(player2.getId(), commander);
            gd.commanderTaxByCardId.put(commander.getId(), 4);
            gd.commanderDamageReceived.put(player1.getId(),
                    new ConcurrentHashMap<>(Map.of(commander.getId(), 9)));
            harness.addToBattlefield(player2, commander);

            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();
            harness.skipMulligan();

            // CR 903.6, 903.7 and Karn Liberated's rulings.
            assertThat(gd.playerCommandZones.get(player2.getId())).containsExactly(commander);
            assertThat(handAndLibrary(player2)).doesNotContain(commander);
            assertThat(gd.commanderTaxByCardId.get(commander.getId())).isZero();
            assertThat(gd.commanderDamageReceived).isEmpty();
            harness.assertLife(player1, 40);
            harness.assertLife(player2, 40);
        }

        @Test
        @DisplayName("A commander exiled with Karn enters the battlefield and stays its deck's commander")
        void restartWithExiledCommander() {
            gd.format = DeckFormat.COMMANDER;
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            GrizzlyBears commander = new GrizzlyBears();
            commander.setOwnerId(player2.getId());
            gd.addCommander(player2.getId(), commander);
            gd.addToExile(player2.getId(), commander, karn.getId());
            harness.runStateBasedActions();
            // Its owner leaves it in exile.
            harness.handleMayAbilityChosen(player2, false);

            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();
            harness.skipMulligan();

            // CR 728.5a: it doesn't begin the new game in the command zone.
            harness.assertOnBattlefield(player1, "Grizzly Bears");
            assertThat(gd.playerCommandZones.get(player2.getId())).doesNotContain(commander);
            assertThat(gd.isCommander(commander.getId())).isTrue();
        }

        @Test
        @DisplayName("The player who restarted the game takes the first turn, and the turn order is the default one again")
        void restartingPlayerStartsInDefaultTurnOrder() {
            List<UUID> seats = List.copyOf(gd.seatingOrder());
            Permanent karn = addReadyKarn(player2);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            gd.reverseTurnOrder();

            harness.activateAbility(player2, 0, 2, null, null);
            harness.passBothPriorities();
            harness.skipMulligan();

            // CR 728.1a, 103.1.
            assertThat(gd.startingPlayerId).isEqualTo(player2.getId());
            assertThat(gd.activePlayerId).isEqualTo(player2.getId());
            assertThat(gd.turnOrderReversed).isFalse();
            assertThat(gd.orderedPlayerIds).isEqualTo(seats);
        }

        @Test
        @CardUsed({DiregrafGhoul.class})
        @DisplayName("A permanent that entered tapped untaps in the first turn's untap step")
        void karnsCardUntapsInTheFirstUntapStep() {
            restartWithKarnsCard(new DiregrafGhoul());

            assertThat(findPermanent(player1, "Diregraf Ghoul").isTapped()).isFalse();
        }

        @Test
        @CardUsed({SteamVents.class})
        @DisplayName("A choice made as a card enters comes before the first untap step")
        void karnsLandAsksItsChoiceBeforeTheUntapStep() {
            restartWithKarnsCard(new SteamVents());

            harness.handleMayAbilityChosen(player1, false);

            harness.assertLife(player1, 20);
            assertThat(findPermanent(player1, "Steam Vents").isTapped()).isFalse();
            assertThat(gd.currentStep).isNotEqualTo(TurnStep.UNTAP);
        }

        @Test
        @CardUsed({SoulWarden.class})
        @DisplayName("Cards left in exile enter at the same time and see each other enter")
        void karnsCardsEnterTogether() {
            restartWithKarnsCard(new SoulWarden(), new SoulWarden());
            resolveAllTriggers();

            harness.assertLife(player1, 22);
        }

        @Test
        @CardUsed({JaceBeleren.class})
        @DisplayName("A planeswalker left in exile enters with its loyalty")
        void karnsPlaneswalkerEntersWithLoyalty() {
            restartWithKarnsCard(new JaceBeleren());

            assertThat(findPermanent(player1, "Jace Beleren").getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
        }

        @Test
        @CardUsed({LlanowarElves.class})
        @DisplayName("Creatures left in exile can attack and use {T} abilities in the first turn")
        void karnsCreaturesHaveNoSummoningSickness() {
            restartWithKarnsCard(new LlanowarElves());
            Permanent elves = findPermanent(player1, "Llanowar Elves");
            int index = gd.playerBattlefields.get(player1.getId()).indexOf(elves);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();

            harness.activateAbility(player1, index, null, null);
            assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);

            elves.untap();
            declareAttackers(List.of(index));
            harness.assertLife(player2, 19);
        }

        @Test
        @CardUsed({StigmaLasher.class})
        @DisplayName("An effect for the rest of the game ends with the restarted game")
        void restartEndsRestOfGameEffects() {
            Permanent lasher = addCreatureReady(player2, new StigmaLasher());
            declareAttackers(player2, List.of(gd.playerBattlefields.get(player2.getId()).indexOf(lasher)));
            resolveAllTriggers();
            int damaged = gd.getLife(player1.getId());
            harness.inMutationScope(() -> harness.getLifeSupport().applyGainLife(gd, player1.getId(), 3));
            harness.assertLife(player1, damaged);
            LastTurnFixtures.endTurn(gd);
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);

            harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(karn), 2, null, null);
            harness.passBothPriorities();
            harness.skipMulligan();

            harness.inMutationScope(() -> harness.getLifeSupport().applyGainLife(gd, player1.getId(), 3));
            harness.assertLife(player1, 23);
        }

        @Test
        @DisplayName("A card brought in from outside the game is in the deck of the player who brought it")
        void restartKeepsCardsBroughtIntoTheGame() {
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            GrizzlyBears brought = new GrizzlyBears();
            brought.setOwnerId(player1.getId());
            gd.bringIntoGame(brought, player2.getId());
            harness.addToBattlefield(player2, brought);

            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();

            // CR 728.2, 108.3.
            assertThat(handAndLibrary(player2)).contains(brought);
            assertThat(handAndLibrary(player1)).doesNotContain(brought);
        }

        /** Exiles {@code cards} with Karn's second ability, restarts the game and begins the new one. */
        private void restartWithKarnsCard(Card... cards) {
            Permanent karn = addReadyKarn(player1);
            for (Card card : cards) {
                karn.setCounterCount(CounterType.LOYALTY, 6);
                Permanent exiled = harness.addToBattlefieldAndReturn(player2, card);
                if (card.getLoyalty() != null) {
                    exiled.setCounterCount(CounterType.LOYALTY, card.getLoyalty());
                }
                harness.activateAbility(player1, 0, 1, null, exiled.getId());
                harness.passBothPriorities();
                LastTurnFixtures.endTurn(gd);
            }
            karn.setCounterCount(CounterType.LOYALTY, 14);
            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();
            harness.skipMulligan();
        }

        private List<Card> handAndLibrary(Player player) {
            List<Card> cards = new ArrayList<>(gd.playerHands.get(player.getId()));
            cards.addAll(gd.playerDecks.get(player.getId()));
            return cards;
        }

        @Test
        @DisplayName("−14 removes every player's Ring emblem and Ring-bearer")
        void restartRemovesTheRing() {
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            gd.ringStates.put(player2.getId(), new RingState(3, bears.getId()));

            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();

            assertThat(gd.status).isEqualTo(GameStatus.MULLIGAN);
            assertThat(gd.ringLevel(player2.getId())).isZero();
            assertThat(gd.ringBearerId(player2.getId())).isNull();
        }

        @Test
        @DisplayName("Cannot activate −14 with insufficient loyalty")
        void cannotActivateWithInsufficientLoyalty() {
            Permanent karn = addReadyKarn(player1);
            assertThat(karn.getCounterCount(CounterType.LOYALTY)).isEqualTo(6);

            assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough loyalty");
        }

        @Test
        @CardUsed({Batterskull.class})
        @DisplayName("Equipment returned by the restart triggers living weapon")
        void restartTriggersLivingWeapon() {
            Permanent karn = addReadyKarn(player1);
            Permanent equipment = harness.addToBattlefieldAndReturn(player2, new Batterskull());
            harness.activateAbility(player1, 0, 1, null, equipment.getId());
            harness.passBothPriorities();

            LastTurnFixtures.endTurn(gd);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();
            harness.skipMulligan();

            assertThat(gd.stack).anyMatch(entry -> entry.getCard() instanceof Batterskull);
            harness.passBothPriorities();
            Permanent germ = findPermanent(player1, "Phyrexian Germ");
            assertThat(findPermanent(player1, "Batterskull").getAttachedTo()).isEqualTo(germ.getId());
        }

        @Test
        @DisplayName("A player unable to draw seven opening cards loses after the restart")
        void restartWithTooFewOpeningCardsLoses() {
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            harness.setHand(player2, List.of());
            harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest(),
                    new Forest(), new Forest(), new Forest()));
            gd.playerGraveyards.get(player2.getId()).clear();

            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();
            harness.skipMulligan();

            if (gd.status != GameStatus.FINISHED) {
                harness.forceStep(TurnStep.UPKEEP);
                harness.runStateBasedActions();
            }
            assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
            assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
        }

        @Test
        @CardUsed({PorcelainLegionnaire.class})
        @DisplayName("A second restart returns an opponent's previously acquired card to its owner")
        void secondRestartPreservesOwnership() {
            Permanent karn = addReadyKarn(player1);
            PorcelainLegionnaire card = new PorcelainLegionnaire();
            card.setOwnerId(player2.getId());
            Permanent creature = harness.addToBattlefieldAndReturn(player2, card);
            harness.activateAbility(player1, 0, 1, null, creature.getId());
            harness.passBothPriorities();

            LastTurnFixtures.endTurn(gd);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();
            harness.skipMulligan();
            harness.assertOnBattlefield(player1, "Porcelain Legionnaire");

            Permanent secondKarn = addReadyKarn(player1);
            secondKarn.setCounterCount(CounterType.LOYALTY, 14);
            int index = gd.playerBattlefields.get(player1.getId()).indexOf(secondKarn);
            harness.activateAbility(player1, index, 2, null, null);
            harness.passBothPriorities();

            List<com.github.laxika.magicalvibes.model.Card> ownerCards = new ArrayList<>(gd.playerDecks.get(player2.getId()));
            ownerCards.addAll(gd.playerHands.get(player2.getId()));
            assertThat(ownerCards).contains(card);
            assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(card);
            assertThat(gd.playerHands.get(player1.getId())).doesNotContain(card);
        }

        @Test
        @CardUsed({NumbingDose.class, MutagenicGrowth.class})
        @DisplayName("Auras and instants exiled from hand return to the library on restart")
        void restartDoesNotKeepAurasOrInstants() {
            Permanent karn = addReadyKarn(player1);
            NumbingDose aura = new NumbingDose();
            MutagenicGrowth instant = new MutagenicGrowth();
            harness.setHand(player2, List.of(aura, instant));
            harness.activateAbility(player1, 0, 0, null, player2.getId());
            harness.passBothPriorities();
            harness.handleMultipleCardsChosen(player2, List.of(aura.getId()));
            LastTurnFixtures.endTurn(gd);
            harness.activateAbility(player1, 0, 0, null, player2.getId());
            harness.passBothPriorities();

            LastTurnFixtures.endTurn(gd);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();

            List<com.github.laxika.magicalvibes.model.Card> ownerCards = new ArrayList<>(gd.playerDecks.get(player2.getId()));
            ownerCards.addAll(gd.playerHands.get(player2.getId()));
            assertThat(ownerCards).contains(aura, instant);
            assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(aura, instant);
            harness.skipMulligan();
            harness.assertNotOnBattlefield(player1, "Numbing Dose");
        }

        @Test
        @DisplayName("A land exiled from hand enters before the restarted game's first turn")
        void restartKeepsLandExiledFromHand() {
            Permanent karn = addReadyKarn(player1);
            Forest forest = new Forest();
            harness.setHand(player2, List.of(forest));
            harness.activateAbility(player1, 0, 0, null, player2.getId());
            harness.passBothPriorities();

            LastTurnFixtures.endTurn(gd);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();
            assertThat(gd.getPlayerExiledCards(player2.getId())).contains(forest);
            assertThat(gd.playerHands.get(player2.getId())).doesNotContain(forest);
            assertThat(gd.playerDecks.get(player2.getId())).doesNotContain(forest);
            harness.skipMulligan();

            assertThat(gd.playerBattlefields.get(player1.getId()))
                    .anyMatch(permanent -> permanent.getCard() == forest);
            assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(forest);
            assertThat(gd.landsPlayedThisTurn(player1.getId())).isZero();
        }

        @Test
        @DisplayName("The restarted game's first turn keeps nothing of the turn Karn restarted it in")
        void restartedGameStartsWithFreshTurnRecords() {
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            PhaseFixtures.setCombatPhasesBegun(gd, 1);
            PhaseFixtures.begin(gd, StepTrigger.Moment.END_STEP);
            LifeHistoryFixtures.lostLife(gd, player2.getId(), 3);
            LifeHistoryFixtures.gainedLife(gd, player1.getId(), 2);
            castEarlierThisTurn(gd, player1.getId(), new GrizzlyBears());

            harness.activateAbility(player1, 0, 2, null, null);
            assertThat(ActivationHistory.activatedBy(gd.turnHistory(), player1.getId(),
                    ActivationHistory.ability(ActivationHistory::isLoyaltyAbility))).isTrue();
            harness.passBothPriorities();
            harness.skipMulligan();

            assertThat(gd.turnNumber).isEqualTo(1);
            assertThat(ActivationHistory.activations(gd.turnHistory())).isEmpty();
            assertThat(gd.combatPhasesThisTurn()).isZero();
            assertThat(PhaseFixtures.endStepsBegun(gd)).isZero();
            assertThat(gd.turnHistory().events(LifeEvent.Lost.class)).isEmpty();
            assertThat(gd.turnHistory().events(LifeEvent.Gained.class)).isEmpty();
            assertThat(gd.getSpellsCastThisTurnCount(player1.getId())).isZero();
            assertThat(gd.pastTurns.newestFirst()).isEmpty();
        }

        @Test
        @DisplayName("Restarting the game in an extra turn leaves no extra turn in the new game")
        void restartedGameHasNoExtraTurn() {
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            gd.addExtraTurn(player1.getId());
            gd.currentExtraTurn = gd.extraTurns.pollFirst();

            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();
            harness.skipMulligan();

            assertThat(gd.isExtraTurn()).isFalse();
            assertThat(gd.extraTurns).isEmpty();
        }

        @Test
        @DisplayName("A sacrifice of the turn Karn restarted the game in is not one of the new game's first turn")
        void restartedGameForgetsTheRestartingTurnsSacrifices() {
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.inMutationScope(() -> harness.departures().sacrifice(gd, bears));
            assertThat(SacrificeHistory.sacrificesBy(gd.turnHistory(), player1.getId()).findAny().isPresent()).isTrue();

            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();
            harness.skipMulligan();

            assertThat(SacrificeHistory.sacrificesBy(gd.turnHistory(), player1.getId()).findAny().isPresent()).isFalse();
        }

        @Test
        @DisplayName("Karn's cards entering before the new game's first turn did not enter this turn")
        void karnsCardsEnterBeforeTheFirstTurnsRecords() {
            Permanent karn = addReadyKarn(player1);
            karn.setCounterCount(CounterType.LOYALTY, 14);
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.activateAbility(player1, 0, 1, null, bears.getId());
            harness.passBothPriorities();
            LastTurnFixtures.endTurn(gd);
            karn.setCounterCount(CounterType.LOYALTY, 14);

            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();
            harness.skipMulligan();

            harness.assertOnBattlefield(player1, "Grizzly Bears");
            assertThat(gd.turnHistory().events(ZoneChangeEvent.class)).noneMatch(ZoneChangeEvent::enteredBattlefield);
            assertThat(EntryHistory.cardsEnteredUnder(gd.turnHistory(), player1.getId())).isEmpty();
        }
    }

    @Test
    @DisplayName("Cannot activate loyalty ability during opponent's turn")
    void cannotActivateOnOpponentsTurn() {
        addReadyKarn(player1);
        harness.forceActivePlayer(player2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("your turn");
    }

    @Test
    @DisplayName("Cannot activate two loyalty abilities on same Karn in one turn")
    void cannotActivateTwicePerTurn() {
        addReadyKarn(player1);
        harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears())));

        harness.activateAbility(player1, 0, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("one loyalty ability");
    }

    @Test
    @DisplayName("Karn dies when loyalty reaches 0")
    void diesWhenLoyaltyReachesZero() {
        Permanent karn = addReadyKarn(player1);
        karn.setCounterCount(CounterType.LOYALTY, 3);

        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent bears = findPermanent(player2, "Grizzly Bears");

        // -3 ability: 3 - 3 = 0, Karn dies to state-based actions
        harness.activateAbility(player1, 0, 1, null, bears.getId());

        harness.assertNotOnBattlefield(player1, "Karn Liberated");
        harness.assertInGraveyard(player1, "Karn Liberated");
        // Ability is still on the stack
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("−3 ability still resolves after Karn dies to SBA at 0 loyalty")
    void abilityResolvesAfterDeath() {
        Permanent karn = addReadyKarn(player1);
        karn.setCounterCount(CounterType.LOYALTY, 3);

        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent bears = findPermanent(player2, "Grizzly Bears");

        harness.activateAbility(player1, 0, 1, null, bears.getId());
        harness.passBothPriorities();

        // Bears should still be exiled even though Karn died
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getName().equals("Grizzly Bears"));
    }

    private Permanent addReadyKarn(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new KarnLiberated());
        perm.setCounterCount(CounterType.LOYALTY, 6);
        perm.setSummoningSick(false);
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return perm;
    }
}
