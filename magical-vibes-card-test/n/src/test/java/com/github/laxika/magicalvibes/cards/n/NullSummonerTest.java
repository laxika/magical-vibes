package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({NullSummoner.class, GrizzlyBears.class, Forest.class, Unsummon.class})
class NullSummonerTest extends BaseCardTest {

    @Test
    @DisplayName("Enter trigger exiles a chosen nonland card from the opponent's hand with Null Summoner")
    void exilesChosenNonlandCard() {
        Card bears = new GrizzlyBears();
        Card land = new Forest();
        harness.setHand(player2, List.of(land, bears));

        castAndResolveTrigger();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.RevealedHandChoice.class).validIndices())
                .containsExactly(1);
        harness.handleCardChosen(player1, 1);

        Permanent summoner = findPermanent(player1, "Null Summoner");
        assertThat(gd.getCardsExiledByPermanent(summoner.getId())).containsExactly(bears);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(land);
    }

    @Test
    @DisplayName("With threshold, the controller may cast the exiled card spending mana of any type")
    void thresholdAllowsCastingExiledCardWithAnyMana() {
        Card bears = exileBears();
        fillGraveyard(7);
        prepareMainPhase();
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castFromExile(player1, bears.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Without threshold, the exiled card cannot be cast")
    void withoutThresholdCannotCast() {
        Card bears = exileBears();
        fillGraveyard(6);
        prepareMainPhase();
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castFromExile(player1, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Once Null Summoner leaves the battlefield, the exiled card stays exiled and cannot be cast")
    void cannotCastAfterSourceLeaves() {
        Card bears = exileBears();
        fillGraveyard(7);
        Permanent summoner = findPermanent(player1, "Null Summoner");
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player2, 0, summoner.getId());
        harness.assertNotOnBattlefield(player1, "Null Summoner");

        prepareMainPhase();
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(bears);
        assertThatThrownBy(() -> harness.castFromExile(player1, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can target only an opponent")
    void cannotTargetController() {
        harness.setHand(player1, List.of(new NullSummoner()));
        addSummonerMana();

        assertThatThrownBy(() -> harness.castCreature(player1, 0, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an opponent");
    }

    private Card exileBears() {
        Card bears = new GrizzlyBears();
        harness.setHand(player2, List.of(bears));
        castAndResolveTrigger();
        harness.handleCardChosen(player1, 0);
        return bears;
    }

    private void castAndResolveTrigger() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new NullSummoner()));
        addSummonerMana();
        harness.castCreature(player1, 0, 0, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private void addSummonerMana() {
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.BLACK, 2);
    }

    private void fillGraveyard(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new Forest());
        }
        harness.setGraveyard(player1, cards);
    }

    private void prepareMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
