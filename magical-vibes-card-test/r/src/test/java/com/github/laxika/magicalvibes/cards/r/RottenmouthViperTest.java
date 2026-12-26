package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.e.ExquisiteBlood;
import com.github.laxika.magicalvibes.cards.f.FountainportBell;
import com.github.laxika.magicalvibes.cards.i.IntoTheFloodMaw;
import com.github.laxika.magicalvibes.cards.l.LibraryOfLeng;
import com.github.laxika.magicalvibes.cards.s.Spellbook;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ExquisiteBlood.class, LibraryOfLeng.class, RottenmouthViper.class, Spellbook.class, Swamp.class, FountainportBell.class, IntoTheFloodMaw.class})
class RottenmouthViperTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrificing a nonland permanent reduces the cost and the ETB trigger uses one blight counter")
    void sacrificesNonlandPermanentAndResolvesEtbTrigger() {
        Permanent spellbook = harness.addToBattlefieldAndReturn(player1, new Spellbook());
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new RottenmouthViper()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreatureWithSacrificeForReduction(player1, 0, null, List.of(spellbook.getId()));
        resolveAllTriggers();

        Permanent viper = findPermanent(player1, "Rottenmouth Viper");
        assertThat(viper.getCounterCount(CounterType.BLIGHT)).isEqualTo(1);
        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
        harness.assertInGraveyard(player1, "Spellbook");
    }

    @Test
    @DisplayName("The attack trigger counts all blight counters on Rottenmouth Viper")
    void attackTriggerCountsExistingBlightCounters() {
        harness.setHand(player2, List.of());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new RottenmouthViper()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castCreatureWithSacrificeForReduction(player1, 0, null, List.of());
        resolveAllTriggers();

        Permanent viper = findPermanent(player1, "Rottenmouth Viper");
        viper.setCounterCount(CounterType.BLIGHT, 1);
        viper.setSummoningSick(false);

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(viper)));
        harness.passBothPriorities();

        assertThat(viper.getCounterCount(CounterType.BLIGHT)).isEqualTo(2);
        assertThat(gd.getLife(player2.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Opponent can discard instead of losing life to the enters trigger")
    void opponentDiscardsInsteadOfLosingLife() {
        harness.setHand(player2, List.of(new FountainportBell()));
        harness.setHand(player1, List.of(new RottenmouthViper()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castCreatureWithSacrificeForReduction(player1, 0, null, List.of());
        resolveAllTriggers();
        payUnlessAlternative(player2, "Discard");

        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player2, "Fountainport Bell");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Opponent can sacrifice an artifact instead of losing life to the enters trigger")
    void opponentSacrificesNoncreaturePermanent() {
        harness.addToBattlefield(player2, new FountainportBell());
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new RottenmouthViper()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castCreatureWithSacrificeForReduction(player1, 0, null, List.of());
        resolveAllTriggers();
        payUnlessAlternative(player2, "Sacrifice");

        harness.assertLife(player2, 20);
        harness.assertNotOnBattlefield(player2, "Fountainport Bell");
        harness.assertInGraveyard(player2, "Fountainport Bell");
    }

    @Test
    @DisplayName("More than five artifacts can be sacrificed while the black mana is still paid")
    void multipleSacrificesReduceAllGenericMana() {
        List<Permanent> bells = java.util.stream.IntStream.range(0, 6)
                .mapToObj(i -> harness.addToBattlefieldAndReturn(player1, new FountainportBell()))
                .toList();
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new RottenmouthViper()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castCreatureWithSacrificeForReduction(player1, 0, null,
                bells.stream().map(Permanent::getId).toList());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Rottenmouth Viper");
        harness.assertNotOnBattlefield(player1, "Fountainport Bell");
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(6);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Lands cannot be sacrificed to reduce the casting cost")
    void cannotSacrificeLandForReduction() {
        Permanent swamp = harness.addToBattlefieldAndReturn(player1, new Swamp());
        harness.setHand(player1, List.of(new RottenmouthViper()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        assertThatThrownBy(() -> harness.castCreatureWithSacrificeForReduction(
                player1, 0, null, List.of(swamp.getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Swamp");
        harness.assertInHand(player1, "Rottenmouth Viper");
    }

    @Test
    @DisplayName("Sacrifice choices are collected before any chosen permanents leave the battlefield")
    void sacrificesAreDeferredUntilAllChoicesAreMade() {
        Permanent viper = harness.addToBattlefieldAndReturn(player1, new RottenmouthViper());
        viper.setCounterCount(CounterType.BLIGHT, 1);
        viper.setSummoningSick(false);
        harness.addToBattlefield(player2, new FountainportBell());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new FountainportBell()));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(viper)));
            resolveAllTriggers();
            harness.handleListChoice(player2, "Sacrifice a nonland permanent");

            harness.assertOnBattlefield(player2, "Fountainport Bell");
            harness.assertNotInGraveyard(player2, "Fountainport Bell");
            harness.assertLife(player2, 20);

            payUnlessAlternative(player2, null);
            harness.assertLife(player2, 16);
            harness.assertInGraveyard(player2, "Fountainport Bell");
            harness.assertNotOnBattlefield(player2, "Fountainport Bell");
        });
    }

    @Test
    @DisplayName("Discard choices are collected before any chosen cards are discarded")
    void discardsAreDeferredUntilAllChoicesAreMade() {
        Permanent viper = harness.addToBattlefieldAndReturn(player1, new RottenmouthViper());
        viper.setCounterCount(CounterType.BLIGHT, 1);
        viper.setSummoningSick(false);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new FountainportBell(), new RottenmouthViper()));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(viper)));
            resolveAllTriggers();
            payUnlessAlternative(player2, "Discard");
            harness.handleCardChosen(player2, 0);

            assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
            assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();

            payUnlessAlternative(player2, null);
            harness.assertLife(player2, 16);
            harness.assertInGraveyard(player2, "Fountainport Bell");
            assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        });
    }

    @Test
    @DisplayName("Attack trigger uses last known blight counters when Viper is returned to hand")
    void attackTriggerUsesCountersFromDepartedViper() {
        Permanent viper = harness.addToBattlefieldAndReturn(player1, new RottenmouthViper());
        viper.setCounterCount(CounterType.BLIGHT, 2);
        viper.setSummoningSick(false);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new IntoTheFloodMaw()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(viper)));
            harness.ensurePriority(player2);
            harness.castInstantWithGift(player2, 0, viper.getId(), false);
            resolveAllTriggers();

            harness.assertInHand(player1, "Rottenmouth Viper");
            harness.assertNotOnBattlefield(player1, "Rottenmouth Viper");
            harness.assertLife(player2, 12);
        });
    }

    @Test
    @DisplayName("Library of Leng doesn't replace the discards, which are costs (CR 118.12a)")
    void discardsAreCosts() {
        Permanent viper = harness.addToBattlefieldAndReturn(player1, new RottenmouthViper());
        viper.setCounterCount(CounterType.BLIGHT, 1);
        viper.setSummoningSick(false);
        harness.addToBattlefield(player2, new LibraryOfLeng());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Swamp(), new FountainportBell(), new Swamp()));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(viper)));
            resolveAllTriggers();
            harness.handleListChoice(player2, "Discard a card");
            harness.handleCardChosen(player2, 0);
            harness.handleListChoice(player2, "Discard a card");
            harness.handleCardChosen(player2, 1);

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
            assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
            harness.assertLife(player2, 20);
        });
    }

    @Test
    @DisplayName("What an opponent chose for one counter isn't offered for the next; then all of it happens together")
    void chosenObjectsAreNotOfferedAgain() {
        Permanent viper = attackingViper(3);
        Permanent first = harness.addToBattlefieldAndReturn(player2, new FountainportBell());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new FountainportBell());
        Permanent third = harness.addToBattlefieldAndReturn(player2, new FountainportBell());
        harness.setHand(player2, List.of(new Swamp()));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(viper)));
            resolveAllTriggers();
            payUnlessAlternative(player2, "Discard");
            payUnlessAlternative(player2, "Sacrifice");
            harness.handlePermanentChosen(player2, first.getId());
            payUnlessAlternative(player2, "Sacrifice");
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                    .containsExactlyInAnyOrder(second.getId(), third.getId());
            harness.handlePermanentChosen(player2, second.getId());
            assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
            assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(3);
            payUnlessAlternative(player2, null);

            assertThat(gd.playerHands.get(player2.getId())).isEmpty();
            assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(third);
            harness.assertLife(player2, 16);
        });
    }

    @Test
    @DisplayName("An opponent loses 4 life once for each counter they didn't pay for, each a loss of its own")
    void eachUnpaidCounterIsALossOfItsOwn() {
        Permanent viper = attackingViper(1);
        harness.addToBattlefield(player1, new ExquisiteBlood());
        harness.setHand(player2, List.of());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(viper)));
            harness.passBothPriorities();

            harness.assertLife(player2, 12);
            assertThat(gd.stack).hasSize(2);
        });
    }

    @Test
    @DisplayName("Each opponent in turn order makes all of their choices before the next one, then everything happens")
    void eachOpponentMakesEveryChoiceInTurnOrder() {
        Permanent viper = attackingViper(1);
        com.github.laxika.magicalvibes.model.Player player3 = harness.addOpponent("Charlie");
        harness.setLife(player3, 20);
        harness.setHand(player2, List.of(new Swamp()));
        harness.setHand(player3, List.of(new Swamp(), new Swamp()));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(viper)));
            harness.inMutationScope(() -> harness.getStackResolutionService().resolveTopOfStack(gd));
            harness.handleMayAbilityChosen(player2, false);
            payUnlessAlternative(player2, "Discard");
            assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
            harness.assertLife(player2, 20);
            payUnlessAlternative(player3, "Discard");
            harness.handleCardChosen(player3, 0);
            payUnlessAlternative(player3, "Discard");

            assertThat(gd.playerHands.get(player2.getId())).isEmpty();
            assertThat(gd.playerHands.get(player3.getId())).isEmpty();
            harness.assertLife(player2, 16);
            harness.assertLife(player3, 20);
        });
    }

    /** A Viper ready to attack; its trigger puts one more blight counter on it first. */
    private Permanent attackingViper(int counters) {
        Permanent viper = harness.addToBattlefieldAndReturn(player1, new RottenmouthViper());
        viper.setCounterCount(CounterType.BLIGHT, counters);
        viper.setSummoningSick(false);
        harness.setHand(player1, List.of());
        return viper;
    }
}
