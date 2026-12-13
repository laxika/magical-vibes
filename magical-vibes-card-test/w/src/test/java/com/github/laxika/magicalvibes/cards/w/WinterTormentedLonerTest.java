package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.a.AjaniGoldmane;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({WinterTormentedLoner.class, GrizzlyBears.class, GiantSpider.class, AjaniGoldmane.class, Shock.class})
class WinterTormentedLonerTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrificing a creature makes each opponent sacrifice a creature")
    void sacrificeMakesOpponentSacrifice() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GiantSpider());

        castWinterToMayPrompt();
        harness.handleMayAbilityChosen(player1, true);
        Permanent bears = findPermanent(player1, "Grizzly Bears");
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Giant Spider");

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Giant Spider");
        harness.assertInGraveyard(player2, "Giant Spider");
    }

    @Test
    @DisplayName("A planeswalker can be sacrificed and Winter itself is a legal choice")
    void planeswalkerAndSelfAreLegalChoices() {
        Permanent ajani = harness.addToBattlefieldAndReturn(player1, new AjaniGoldmane());
        ajani.setCounterCount(CounterType.LOYALTY, 4);
        harness.addToBattlefield(player2, new GiantSpider());

        castWinterToMayPrompt();
        harness.handleMayAbilityChosen(player1, true);

        Permanent winter = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard() instanceof WinterTormentedLoner)
                .findFirst().orElseThrow();
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).containsExactlyInAnyOrder(ajani.getId(), winter.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(ajani.getId()));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Ajani Goldmane");
        harness.assertInGraveyard(player2, "Giant Spider");
    }

    @Test
    @DisplayName("Declining the sacrifice leaves opponents' creatures alone")
    void decliningDoesNothing() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GiantSpider());

        castWinterToMayPrompt();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Giant Spider");
    }

    @Test
    @DisplayName("Gets +1/+0 for each creature and planeswalker card in your graveyard only")
    void boostCountsCreatureAndPlaneswalkerCards() {
        Permanent winter = harness.addToBattlefieldAndReturn(player1, new WinterTormentedLoner());
        assertThat(gqs.getEffectivePower(gd, winter)).isEqualTo(0);

        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new AjaniGoldmane(), new Shock()));
        harness.setGraveyard(player2, List.of(new GiantSpider()));

        assertThat(gqs.getEffectivePower(gd, winter)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, winter)).isEqualTo(3);
    }

    private void castWinterToMayPrompt() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new WinterTormentedLoner(), "{2}{B}");
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
