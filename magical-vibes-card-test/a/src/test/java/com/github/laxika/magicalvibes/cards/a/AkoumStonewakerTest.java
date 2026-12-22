package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Keyword;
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

@CardUsed({AkoumStonewaker.class, Forest.class})
@DisplayName("Akoum Stonewaker")
class AkoumStonewakerTest extends BaseCardTest {

    @Test
    @DisplayName("Landfall offers payment for a hasty trampling Elemental")
    void landfallOffersPaymentForElemental() {
        addStonewaker();
        harness.setHand(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.playLand(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        Permanent elemental = findPermanent(player1, "Elemental");
        assertThat(gqs.getEffectivePower(gd, elemental)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, elemental)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, elemental, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, elemental, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Declining landfall creates no Elemental")
    void decliningLandfallCreatesNoElemental() {
        addStonewaker();
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(countPermanents(player1, "Elemental")).isZero();
    }

    @Test
    @DisplayName("The Elemental is exiled at the beginning of the next end step")
    void elementalIsExiledAtNextEndStep() {
        addStonewaker();
        harness.setHand(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.playLand(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(countPermanents(player1, "Elemental")).isEqualTo(1);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Elemental")).isZero();
    }

    @Test
    @DisplayName("An opponent's landfall does not trigger Akoum Stonewaker")
    void opponentLandfallDoesNotTrigger() {
        addStonewaker();
        harness.setHand(player2, List.of(new Forest()));

        harness.forceActivePlayer(player2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.playLand(player2, 0);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(countPermanents(player1, "Elemental")).isZero();
    }

    @Test
    @DisplayName("A land entering without being played during the end step makes an Elemental that stays until the next turn's end step")
    void elementalMadeDuringEndStepStaysUntilNextTurnsEndStep() {
        addStonewaker();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.END_STEP);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.enterLandBattlefieldAndReturn(player1, new Forest());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(countPermanents(player1, "Elemental")).isEqualTo(1);
        assertThat(gd.stack).isEmpty();

        harness.passUntil(player2, TurnStep.END_STEP);

        assertThat(countPermanents(player1, "Elemental")).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        assertThat(countPermanents(player1, "Elemental")).isZero();
    }

    @Test
    @DisplayName("The Elemental remains until its delayed exile trigger resolves")
    void elementalExileUsesTheStack() {
        addStonewaker();
        harness.setHand(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.playLand(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);

        assertThat(countPermanents(player1, "Elemental")).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        assertThat(countPermanents(player1, "Elemental")).isZero();
    }

    @Test
    @DisplayName("Payment is consumed even if Stonewaker leaves before the trigger resolves")
    void landfallResolvesWithoutItsSourceAndConsumesPayment() {
        Permanent stonewaker = addStonewaker();
        harness.setHand(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.playLand(player1, 0);
        gd.playerBattlefields.get(player1.getId()).remove(stonewaker);
        harness.setGraveyard(player1, List.of(stonewaker.getCard()));

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(countPermanents(player1, "Elemental")).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    private Permanent addStonewaker() {
        return harness.addToBattlefieldAndReturn(player1, new AkoumStonewaker());
    }
}
