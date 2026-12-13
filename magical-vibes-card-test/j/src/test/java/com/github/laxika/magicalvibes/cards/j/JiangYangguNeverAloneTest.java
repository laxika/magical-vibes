package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({JiangYangguNeverAlone.class, GrizzlyBears.class})
class JiangYangguNeverAloneTest extends BaseCardTest {

    @Test
    @DisplayName("Entering creates Mowu, a legendary 3/3 green Dog token")
    void entersCreatesMowu() {
        harness.setHand(player1, List.of(new JiangYangguNeverAlone()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        List<Permanent> mowu = findPermanents(player1, "Mowu");
        assertThat(mowu).hasSize(1);
        Card token = mowu.getFirst().getCard();
        assertThat(token.isToken()).isTrue();
        assertThat(token.getPower()).isEqualTo(3);
        assertThat(token.getToughness()).isEqualTo(3);
        assertThat(token.getSubtypes()).contains(CardSubtype.DOG);
        assertThat(token.getSupertypes()).contains(CardSupertype.LEGENDARY);
    }

    @Test
    @DisplayName("At your end step, untaps tokens you control but not nontokens or opponents' tokens")
    void untapsOwnTokensAtYourEndStep() {
        harness.addToBattlefield(player1, new JiangYangguNeverAlone());
        Permanent ownToken = addCreature(player1, true);
        Permanent ownNontoken = addCreature(player1, false);
        Permanent opponentToken = addCreature(player2, true);

        harness.withAutoStop(TurnStep.END_STEP, () -> {
            advanceToEndStep(player1);
            tapAll(ownToken, ownNontoken, opponentToken);
            resolveAllTriggers();

            assertThat(ownToken.isTapped()).isFalse();
            assertThat(ownNontoken.isTapped()).isTrue();
            assertThat(opponentToken.isTapped()).isTrue();
        });
    }

    @Test
    @DisplayName("Does not untap tokens at an opponent's end step")
    void doesNotTriggerOnOpponentsEndStep() {
        harness.addToBattlefield(player1, new JiangYangguNeverAlone());
        Permanent ownToken = addCreature(player1, true);

        harness.withAutoStop(TurnStep.END_STEP, () -> {
            advanceToEndStep(player2);
            tapAll(ownToken);
            resolveAllTriggers();

            assertThat(gd.stack).isEmpty();
            assertThat(ownToken.isTapped()).isTrue();
        });
    }

    private Permanent addCreature(Player player, boolean token) {
        GrizzlyBears bears = new GrizzlyBears();
        bears.setToken(token);
        return harness.addToBattlefieldAndReturn(player, bears);
    }

    private void tapAll(Permanent... permanents) {
        for (Permanent permanent : permanents) {
            permanent.tap();
        }
    }

    private void advanceToEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }
}
