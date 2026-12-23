package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BardTheBowman.class, BardsCompany.class, GrizzlyBears.class})
class BardTheBowmanTest extends BaseCardTest {

    @Test
    @DisplayName("The second card draw targets a creature, puts a counter on it, and grants lifelink")
    void secondDrawTargetsCreatureAndAppliesEffects() {
        harness.addToBattlefieldAndReturn(player1, new BardTheBowman());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        draw(player1.getId());
        assertThat(gd.interaction.activeInteraction()).isNull();

        draw(player1.getId());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isTrue();
    }

    @Test
    @DisplayName("The draw trigger fires only on the second card drawn each turn")
    void triggersOnlyOnSecondDraw() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefieldAndReturn(player1, new BardTheBowman());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        draw(player1.getId());
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        draw(player1.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        draw(player1.getId());

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Granted lifelink wears off at end of turn")
    void lifelinkWearsOffAtEndOfTurn() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefieldAndReturn(player1, new BardTheBowman());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        draw(player1.getId());
        draw(player1.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isFalse();
    }

    @Test
    @DisplayName("Bard can target itself on its controller's second draw during an opponent's turn")
    void triggersDuringOpponentsTurnAndCanTargetItself() {
        Permanent bard = harness.addToBattlefieldAndReturn(player1, new BardTheBowman());
        harness.forceActivePlayer(player2);
        harness.setLibrary(player1, List.of(new BardTheBowman(), new BardTheBowman()));

        draw(player1.getId());
        draw(player1.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, bard.getId());
        harness.passBothPriorities();

        assertThat(bard.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, bard, Keyword.LIFELINK)).isTrue();
    }

    @Test
    @DisplayName("An opponent's second draw does not trigger Bard")
    void opponentsDrawsDoNotTrigger() {
        Permanent bard = harness.addToBattlefieldAndReturn(player1, new BardTheBowman());
        harness.setLibrary(player2, List.of(new BardTheBowman(), new BardTheBowman()));

        draw(player2.getId());
        draw(player2.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingInteractions).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(bard.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.hasKeyword(gd, bard, Keyword.LIFELINK)).isFalse();
    }

    @Test
    @DisplayName("The first draw counts even when Bard enters the battlefield afterward")
    void countsDrawBeforeBardEntered() {
        harness.setLibrary(player1, List.of(new BardTheBowman(), new BardTheBowman()));
        draw(player1.getId());
        Permanent bard = harness.addToBattlefieldAndReturn(player1, new BardTheBowman());

        draw(player1.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, bard.getId());
        harness.passBothPriorities();

        assertThat(bard.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, bard, Keyword.LIFELINK)).isTrue();
    }

    @Test
    @DisplayName("Bard does not trigger on the third draw when it entered after the second draw")
    void doesNotTriggerWhenBardEnteredAfterSecondDraw() {
        harness.setLibrary(player1, List.of(new BardTheBowman(), new BardTheBowman(), new BardTheBowman()));
        draw(player1.getId());
        draw(player1.getId());
        Permanent bard = harness.addToBattlefieldAndReturn(player1, new BardTheBowman());

        draw(player1.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingInteractions).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(bard.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @CardUsed({BardTheBowman.class, BardsCompany.class, GrizzlyBears.class})
    @DisplayName("A second draw while recruiting can target the Human Soldier that recruit created")
    void secondDrawWhileRecruitingCanTargetCreatedToken() {
        Permanent bard = harness.addToBattlefieldAndReturn(player1, new BardTheBowman());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        draw(player1.getId());
        harness.enterBattlefieldAndReturn(player1, new BardsCompany());

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        Permanent token = findPermanent(player1, "Human Soldier");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, token.getId());
        harness.passBothPriorities();

        assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, token, Keyword.LIFELINK)).isTrue();
        assertThat(bard.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void draw(java.util.UUID playerId) {
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, playerId));
    }
}
