package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.a.AjaniGoldmane;
import com.github.laxika.magicalvibes.cards.g.GreenwoodSentinel;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({LilianaTheFaultless.class, GreenwoodSentinel.class, AjaniGoldmane.class})
class LilianaTheFaultlessTest extends BaseCardTest {

    @Test
    @DisplayName("Gains 1 life when another creature you control enters")
    void gainsLifeOnCreatureEnter() {
        harness.setLife(player1, 20);
        harness.addToBattlefield(player1, new LilianaTheFaultless());
        harness.castFromHand(player1, new GreenwoodSentinel(), "{1}{G}");
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(21);
    }

    @Test
    @DisplayName("Gains 1 life when a planeswalker you control enters")
    void gainsLifeOnPlaneswalkerEnter() {
        harness.setLife(player1, 20);
        harness.addToBattlefield(player1, new LilianaTheFaultless());
        harness.castFromHand(player1, new AjaniGoldmane(), "{2}{W}{W}");
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(21);
    }

    @Test
    @DisplayName("Does not trigger on its own entry or an opponent's creature")
    void noLifeOnOwnOrOpponentEnter() {
        harness.setLife(player1, 20);
        harness.castFromHand(player1, new LilianaTheFaultless(), "{W}");
        resolveAllTriggers();
        harness.enterBattlefieldAndReturn(player2, new GreenwoodSentinel());
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Discarding a card grants another creature you control hexproof until end of turn")
    void grantsHexproofUntilEndOfTurn() {
        Permanent liliana = addCreatureReady(player1, new LilianaTheFaultless());
        Permanent target = addCreatureReady(player1, new GreenwoodSentinel());
        harness.setHand(player1, List.of(new GreenwoodSentinel()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleCardChosen(player1, 0);
        assertThat(liliana.isTapped()).isTrue();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.HEXPROOF)).isTrue();
        harness.assertInGraveyard(player1, "Greenwood Sentinel");

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.HEXPROOF)).isFalse();
    }

    @Test
    @DisplayName("Cannot target itself")
    void cannotTargetSelf() {
        Permanent liliana = addCreatureReady(player1, new LilianaTheFaultless());
        harness.setHand(player1, List.of(new GreenwoodSentinel()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, liliana.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a creature an opponent controls")
    void cannotTargetOpponentCreature() {
        addCreatureReady(player1, new LilianaTheFaultless());
        Permanent opposing = addCreatureReady(player2, new GreenwoodSentinel());
        harness.setHand(player1, List.of(new GreenwoodSentinel()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, opposing.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
}
