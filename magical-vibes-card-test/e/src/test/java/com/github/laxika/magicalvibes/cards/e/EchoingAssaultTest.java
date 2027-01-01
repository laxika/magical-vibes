package com.github.laxika.magicalvibes.cards.e;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({EchoingAssault.class, GrizzlyBears.class})
class EchoingAssaultTest extends BaseCardTest {

    @Test
    void attackTriggerTargetsOnlyANontokenCreatureAttackingThatPlayer() {
        harness.addToBattlefield(player1, new EchoingAssault());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent bystander = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));

        var choice = gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(attacker.getId());
        assertThat(choice.validIds()).doesNotContain(bystander.getId(), opponentCreature.getId());
    }

    @Test
    void createsAOneOneMenaceCopyThatAttacksAndIsSacrificedAtNextEndStep() {
        harness.addToBattlefield(player1, new EchoingAssault());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));
            harness.handlePermanentChosen(player1, attacker.getId());
            resolveAllTriggers();
        });

        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);
        assertThat(token.isTapped()).isTrue();
        assertThat(token.isAttacking()).isTrue();
        assertThat(token.getAttackTarget()).isEqualTo(player2.getId());
        assertThat(gqs.hasKeyword(gd, token, Keyword.MENACE)).isTrue();

        harness.passUntilWithNoAttackers(player1, TurnStep.CLEANUP);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(token);
    }

    @Test
    @CardUsed({JaceBeleren.class})
    @DisplayName("The token attacks the attacked player, with no choice of a planeswalker they control")
    void tokenAttacksTheAttackedPlayer() {
        harness.addToBattlefield(player1, new EchoingAssault());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        jace.setCounterCount(CounterType.LOYALTY, 3);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));
            harness.handlePermanentChosen(player1, attacker.getId());
            resolveAllTriggers();
        });

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).singleElement()
                .satisfies(token -> assertThat(token.getAttackTarget()).isEqualTo(player2.getId()));
    }
}
