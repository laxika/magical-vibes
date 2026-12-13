package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.a.AjaniGoldmane;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.y.YavimayaHollow;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({LilianaTheRepentant.class, GrizzlyBears.class, AjaniGoldmane.class, YavimayaHollow.class})
class LilianaTheRepentantTest extends BaseCardTest {

    @Test
    @DisplayName("Another creature entering under your control mills two cards")
    void anotherCreatureEnteringMillsTwo() {
        harness.addToBattlefield(player1, new LilianaTheRepentant());
        harness.setLibrary(player1, libraryOfSize(5));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Liliana entering does not trigger her own ability")
    void ownEntryDoesNotMill() {
        harness.setLibrary(player1, libraryOfSize(5));
        harness.setHand(player1, List.of(new LilianaTheRepentant()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(5);
    }

    @Test
    @DisplayName("A creature entering under an opponent's control does not mill")
    void opponentCreatureDoesNotMill() {
        harness.addToBattlefield(player1, new LilianaTheRepentant());
        harness.setLibrary(player1, libraryOfSize(5));
        harness.addToBattlefield(player2, new GrizzlyBears());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(5);
    }

    @Test
    @DisplayName("Exhaust returns a planeswalker card to the battlefield, puts a +1/+1 counter on Liliana, and the entry mills two")
    void exhaustReturnsPlaneswalkerAndAddsCounter() {
        Permanent liliana = harness.addToBattlefieldAndReturn(player1, new LilianaTheRepentant());
        harness.setLibrary(player1, libraryOfSize(5));
        Card ajani = new AjaniGoldmane();
        harness.setGraveyard(player1, List.of(ajani));
        addExhaustMana();

        harness.activateAbility(player1, 0, 0, null, ajani.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Ajani Goldmane");
        harness.assertNotInGraveyard(player1, "Ajani Goldmane");
        assertThat(liliana.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Exhaust returns a creature card from your graveyard")
    void exhaustReturnsCreature() {
        harness.addToBattlefield(player1, new LilianaTheRepentant());
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        addExhaustMana();

        harness.activateAbility(player1, 0, 0, null, bears.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Exhaust cannot target a land card")
    void exhaustRejectsLandTarget() {
        harness.addToBattlefield(player1, new LilianaTheRepentant());
        Card land = new YavimayaHollow();
        harness.setGraveyard(player1, List.of(land));
        addExhaustMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, land.getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Exhaust cannot target a card in an opponent's graveyard")
    void exhaustRejectsOpponentGraveyard() {
        harness.addToBattlefield(player1, new LilianaTheRepentant());
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(bears));
        addExhaustMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, bears.getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Exhaust can be activated only as a sorcery")
    void exhaustOnlyAsSorcery() {
        harness.addToBattlefield(player1, new LilianaTheRepentant());
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        addExhaustMana();
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, bears.getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Exhaust can be activated only once")
    void exhaustOnlyOnce() {
        harness.addToBattlefield(player1, new LilianaTheRepentant());
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(first, second));
        addExhaustMana();
        harness.activateAbility(player1, 0, 0, null, first.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();
        harness.passBothPriorities();
        addExhaustMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, second.getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only once");
    }

    private void addExhaustMana() {
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
    }

    private List<Card> libraryOfSize(int size) {
        List<Card> library = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            library.add(new GrizzlyBears());
        }
        return library;
    }
}
