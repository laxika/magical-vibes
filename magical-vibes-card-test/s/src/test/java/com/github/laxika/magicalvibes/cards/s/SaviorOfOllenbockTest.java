package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SaviorOfOllenbock.class, GrizzlyBears.class, HillGiant.class, Unsummon.class})
class SaviorOfOllenbockTest extends BaseCardTest {

    @Test
    @DisplayName("When Savior trains, it exiles a target creature from the battlefield")
    void trainsAndExilesBattlefieldCreature() {
        Permanent savior = addCreatureReady(player1, new SaviorOfOllenbock());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0, 1));
        harness.passBothPriorities();

        assertThat(savior.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getName)
                .containsExactly("Grizzly Bears");
    }

    @Test
    @DisplayName("When Savior trains, it can exile a creature card from a graveyard")
    void trainsAndExilesGraveyardCreature() {
        Permanent savior = addCreatureReady(player1, new SaviorOfOllenbock());
        addCreatureReady(player1, new GrizzlyBears());
        harness.setGraveyard(player2, List.of(new HillGiant()));
        UUID giantId = gd.playerGraveyards.get(player2.getId()).stream()
                .filter(card -> card.getName().equals("Hill Giant"))
                .findFirst().orElseThrow().getId();

        declareAttackers(List.of(0, 1));
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(giantId));
        harness.passBothPriorities();

        assertThat(savior.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.assertNotInGraveyard(player2, "Hill Giant");
        assertThat(gd.getPlayerExiledCards(player2.getId())).extracting(Card::getName)
                .containsExactly("Hill Giant");
    }

    @Test
    @DisplayName("Cards exiled by Savior return under their owners' control when it leaves")
    void exiledCardsReturnWhenSaviorLeaves() {
        Permanent savior = addCreatureReady(player1, new SaviorOfOllenbock());
        addCreatureReady(player1, new GrizzlyBears());
        harness.setGraveyard(player2, List.of(new HillGiant()));
        UUID giantId = gd.playerGraveyards.get(player2.getId()).getFirst().getId();

        declareAttackers(List.of(0, 1));
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(giantId));
        harness.passBothPriorities();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player2, 0, savior.getId());

        harness.assertInHand(player1, "Savior of Ollenbock");
        harness.assertNotOnBattlefield(player2, "Hill Giant");
        assertThat(gd.getPlayerExiledCards(player2.getId())).extracting(Card::getName)
                .containsExactly("Hill Giant");

        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Hill Giant");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Savior may train without choosing an exile target")
    void mayChooseNoTargets() {
        Permanent savior = addCreatureReady(player1, new SaviorOfOllenbock());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0, 1));
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(savior.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Attacking alone does not train Savior or trigger exile")
    void attackingAloneDoesNotTrain() {
        Permanent savior = addCreatureReady(player1, new SaviorOfOllenbock());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0));

        assertThat(savior.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Exile still resolves after Savior leaves, with no subsequent return")
    void leavingBeforeExileResolutionStillExilesTarget() {
        Permanent savior = addCreatureReady(player1, new SaviorOfOllenbock());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0, 1));
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, savior.getId());
        harness.assertInHand(player1, "Savior of Ollenbock");
        // Its leaves-the-battlefield ability triggers above the exile and finds nothing to return.
        assertThat(gd.stack).hasSize(2);

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getName)
                .containsExactly("Grizzly Bears");
    }
}
