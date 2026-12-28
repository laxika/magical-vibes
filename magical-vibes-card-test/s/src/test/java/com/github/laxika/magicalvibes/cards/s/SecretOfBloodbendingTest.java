package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SecretOfBloodbending.class, GrizzlyBears.class})
class SecretOfBloodbendingTest extends BaseCardTest {

    @Test
    void withoutWaterbendControlsOpponentsNextCombatOnly() {
        prepareSpell();

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(WaitingEffects.combatControl(gd)).containsEntry(player2.getId(), player1.getId());
        assertThat(gd.exiledCards).anyMatch(entry -> entry.card() instanceof SecretOfBloodbending);

        advanceToPlayer2Combat();

        assertThat(gd.mindControlledPlayerId()).isEqualTo(player2.getId());
        assertThat(gd.mindControllerPlayerId()).isEqualTo(player1.getId());
        assertThat(gd.playerControl().duration()).isEqualTo(Duration.DURING_AFFECTED_CONTROLLERS_NEXT_COMBAT);

        harness.forceStep(TurnStep.END_OF_COMBAT);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.mindControlledPlayerId()).isNull();
        assertThat(gd.mindControllerPlayerId()).isNull();
    }

    @Test
    void waterbendControlsOpponentsNextTurn() {
        prepareSpell();
        List<Permanent> sources = List.of(
                addCreatureReady(player1, new GrizzlyBears()), addCreatureReady(player1, new GrizzlyBears()),
                addCreatureReady(player1, new GrizzlyBears()), addCreatureReady(player1, new GrizzlyBears()),
                addCreatureReady(player1, new GrizzlyBears()), addCreatureReady(player1, new GrizzlyBears()),
                addCreatureReady(player1, new GrizzlyBears()), addCreatureReady(player1, new GrizzlyBears()),
                addCreatureReady(player1, new GrizzlyBears()), addCreatureReady(player1, new GrizzlyBears()));

        gs.playCard(gd, player1, CastRequest.forCard(0).targetId(player2.getId())
                .pay(CostPayment.permanents(CostKey.additional(0),
                        sources.stream().map(Permanent::getId).toList()))
                .waterbendPaid(true).build());
        harness.passBothPriorities();

        assertThat(sources).allMatch(Permanent::isTapped);
        assertThat(WaitingEffects.turnControl(gd)).containsEntry(player2.getId(), player1.getId());
        assertThat(WaitingEffects.combatControl(gd)).isEmpty();

        harness.forceStep(TurnStep.CLEANUP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gd.mindControlledPlayerId()).isEqualTo(player2.getId());
        assertThat(gd.mindControllerPlayerId()).isEqualTo(player1.getId());
        assertThat(gd.playerControl().duration()).isEqualTo(Duration.DURING_AFFECTED_PLAYERS_NEXT_TURN);
    }

    @Test
    void waterbendCanBePaidEntirelyWithManaAndControlExpiresNextTurn() {
        prepareSpell();
        harness.addMana(player1, ManaColor.COLORLESS, 10);

        castWithWaterbendUsingMana();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.exiledCards).anyMatch(entry -> entry.card() instanceof SecretOfBloodbending);
        harness.forceStep(TurnStep.CLEANUP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(gd.mindControlledPlayerId()).isEqualTo(player2.getId());
        assertThat(gd.mindControllerPlayerId()).isEqualTo(player1.getId());

        harness.forceStep(TurnStep.END_OF_COMBAT);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        assertThat(gd.mindControlledPlayerId()).isEqualTo(player2.getId());
        assertThat(gd.mindControllerPlayerId()).isEqualTo(player1.getId());

        harness.forceStep(TurnStep.CLEANUP);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        assertThat(gd.mindControlledPlayerId()).isNull();
        assertThat(gd.mindControllerPlayerId()).isNull();
    }

    @Test
    void laterCombatOnlyEffectOverwritesPendingFullTurnControl() {
        prepareSpell();
        harness.addMana(player1, ManaColor.COLORLESS, 10);
        castWithWaterbendUsingMana();

        harness.setHand(player1, List.of(new SecretOfBloodbending()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        harness.forceStep(TurnStep.CLEANUP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(gd.mindControlledPlayerId()).isNull();
        assertThat(gd.mindControllerPlayerId()).isNull();

        harness.passUntil(player2, TurnStep.BEGINNING_OF_COMBAT);
        assertThat(gd.mindControlledPlayerId()).isEqualTo(player2.getId());
        assertThat(gd.mindControllerPlayerId()).isEqualTo(player1.getId());
        assertThat(gd.playerControl().duration()).isEqualTo(Duration.DURING_AFFECTED_CONTROLLERS_NEXT_COMBAT);
    }

    @Test
    void cannotTargetYourself() {
        prepareSpell();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(WaitingEffects.combatControl(gd)).isEmpty();
        assertThat(WaitingEffects.turnControl(gd)).isEmpty();
    }

    private void castWithWaterbendUsingMana() {
        gs.playCard(gd, player1, CastRequest.forCard(0).targetId(player2.getId()).waterbendPaid(true)
                .build());
        harness.passBothPriorities();
    }

    private void prepareSpell() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new SecretOfBloodbending()));
        harness.addMana(player1, ManaColor.BLUE, 4);
    }

    private void advanceToPlayer2Combat() {
        harness.forceStep(TurnStep.CLEANUP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.BEGINNING_OF_COMBAT);
    }
}
