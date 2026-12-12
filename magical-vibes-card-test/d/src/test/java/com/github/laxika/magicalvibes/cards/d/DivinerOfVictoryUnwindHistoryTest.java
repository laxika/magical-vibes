package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DivinerOfVictoryUnwindHistory.class, GrizzlyBears.class, SerraAngel.class, Opt.class})
class DivinerOfVictoryUnwindHistoryTest extends BaseCardTest {

    @Test
    @DisplayName("Diviner enters prepared")
    void entersPrepared() {
        Permanent diviner = castDiviner();

        assertThat(diviner.isPrepared()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Unwind History bounces a small opposing creature, surveils 1, and pumps the Diviner")
    void unwindHistoryBouncesAndSurveils() {
        Permanent diviner = castDiviner();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));

        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castFromExile(player1, diviner.getPreparedSpellCardId(), bears.getId());
        assertThat(diviner.isPrepared()).isFalse();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears);
        assertThat(gd.playerHands.get(player2.getId())).extracting("name").contains("Grizzly Bears");
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).extracting("name").contains("Grizzly Bears");
        assertThat(gqs.getEffectivePower(gd, diviner)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, diviner)).isEqualTo(2);
    }

    @Test
    @DisplayName("Unwind History can't target a creature with mana value 4 or more")
    void cantTargetBigCreature() {
        Permanent diviner = castDiviner();
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());

        harness.addMana(player1, ManaColor.BLUE, 2);
        assertThatThrownBy(() -> harness.castFromExile(player1, diviner.getPreparedSpellCardId(), angel.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Unwind History can't target a creature you control")
    void cantTargetOwnCreature() {
        Permanent diviner = castDiviner();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.addMana(player1, ManaColor.BLUE, 2);
        assertThatThrownBy(() -> harness.castFromExile(player1, diviner.getPreparedSpellCardId(), bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Scrying pumps the Diviner +1/+1 until end of turn")
    void scryPumpsUntilEndOfTurn() {
        Permanent diviner = castDiviner();
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        harness.castFromHand(player1, new Opt(), "{U}");
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0), List.of()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, diviner)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, diviner)).isEqualTo(2);

        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(TurnStep.CLEANUP);

        assertThat(gqs.getEffectivePower(gd, diviner)).isEqualTo(1);
    }

    private Permanent castDiviner() {
        harness.setHand(player1, List.of(new DivinerOfVictoryUnwindHistory()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        return findPermanent(player1, "Diviner of Victory");
    }
}
