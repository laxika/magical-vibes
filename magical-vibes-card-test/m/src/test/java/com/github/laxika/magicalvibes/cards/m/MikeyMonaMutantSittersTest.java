package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GenerousPatron;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SolRing;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({MikeyMonaMutantSitters.class, Forest.class, GrizzlyBears.class, SolRing.class,
        GenerousPatron.class, MikeyLeoChaosOrder.class})
class MikeyMonaMutantSittersTest extends BaseCardTest {

    private static final String COUNTER_MODE =
            "Target player chooses a creature they control and puts two +1/+1 counters on it.";
    private static final String RETURN_MODE =
            "Target player returns a creature or land card from their graveyard to their hand.";

    @Test
    @DisplayName("Both modes target different players and resolve")
    void bothModesTargetDifferentPlayersAndResolve() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card returnedLand = new Forest();
        Card ineligibleCard = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(returnedLand, ineligibleCard));

        castMikeyAndMona();
        harness.handleListChoice(player1, COUNTER_MODE);
        harness.handleListChoice(player1, RETURN_MODE);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, creature.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMultipleCardsChosen(player2, List.of(returnedLand.getId()));

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerHands.get(player2.getId())).contains(returnedLand);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(ineligibleCard);
    }

    @Test
    @DisplayName("Cannot target the same player for both modes")
    void cannotTargetTheSamePlayerForBothModes() {
        castMikeyAndMona();
        harness.handleListChoice(player1, COUNTER_MODE);
        harness.handleListChoice(player1, RETURN_MODE);
        harness.handlePermanentChosen(player1, player1.getId());

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Counter mode alone lets opponent choose their creature")
    void counterModeAloneLetsOpponentChooseTheirCreature() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card land = new Forest();
        harness.setGraveyard(player2, List.of(land));

        castMikeyAndMona();
        harness.handleListChoice(player1, COUNTER_MODE);
        harness.handleListChoice(player1, "Done");
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player2, second.getId());

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(land);
    }

    @Test
    @DisplayName("Return mode alone returns creature without placing counters")
    void returnModeAloneReturnsCreatureWithoutPlacingCounters() {
        Card creature = new MikeyMonaMutantSitters();
        harness.setGraveyard(player1, List.of(creature));

        castMikeyAndMona();
        harness.handleListChoice(player1, RETURN_MODE);
        harness.handleListChoice(player1, "Done");
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(creature);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .allSatisfy(permanent -> assertThat(permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero());
    }

    @Test
    @DisplayName("Counter mode can target player without creatures")
    void counterModeCanTargetPlayerWithoutCreatures() {
        castMikeyAndMona();
        harness.handleListChoice(player1, COUNTER_MODE);
        harness.handleListChoice(player1, "Done");
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Return mode can target player with empty graveyard")
    void returnModeCanTargetPlayerWithEmptyGraveyard() {
        castMikeyAndMona();
        harness.handleListChoice(player1, RETURN_MODE);
        harness.handleListChoice(player1, "Done");
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Return mode ignores noncreature nonland cards")
    void returnModeIgnoresNoncreatureNonlandCards() {
        Card artifact = new SolRing();
        Card creature = new MikeyMonaMutantSitters();
        harness.setGraveyard(player2, List.of(artifact, creature));

        castMikeyAndMona();
        harness.handleListChoice(player1, RETURN_MODE);
        harness.handleListChoice(player1, "Done");
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).contains(creature).doesNotContain(artifact);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(artifact);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Both modes resolve when first player has no creatures")
    void bothModesResolveWhenFirstPlayerHasNoCreatures() {
        Card creature = new MikeyMonaMutantSitters();
        harness.setGraveyard(player1, List.of(creature));

        castMikeyAndMona();
        harness.handleListChoice(player1, COUNTER_MODE);
        harness.handleListChoice(player1, RETURN_MODE);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(creature);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Both modes resolve in printed order even when selected in reverse")
    void bothModesResolveInPrintedOrderEvenWhenSelectedInReverse() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card returnedCard = new MikeyMonaMutantSitters();
        harness.setGraveyard(player2, List.of(returnedCard));

        castMikeyAndMona();
        harness.handleListChoice(player1, RETURN_MODE);
        harness.handleListChoice(player1, COUNTER_MODE);
        // Targets are asked for in printed mode order: the counter mode's target first.
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(returnedCard);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(returnedCard);
        harness.handlePermanentChosen(player1, creature.getId());

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerHands.get(player2.getId())).contains(returnedCard);
    }

    private void castMikeyAndMona() {
        harness.setHand(player1, List.of(new MikeyMonaMutantSitters()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("The target player puts the counters: their ability triggers, not the one of Mikey & Mona's controller")
    void targetPlayerPutsTheCounters() {
        harness.addToBattlefield(player1, new GenerousPatron());
        Permanent mikeyLeo = harness.addToBattlefieldAndReturn(player2, new MikeyLeoChaosOrder());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Forest()));

        castMikeyAndMona();
        harness.handleListChoice(player1, COUNTER_MODE);
        harness.handleListChoice(player1, "Done");
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player2, mikeyLeo.getId());
        resolveAllTriggers();

        assertThat(mikeyLeo.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }
}
