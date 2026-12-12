package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.a.AjaniGoldmane;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({IdentityEcho.class, AjaniGoldmane.class, FountainOfYouth.class, GrizzlyBears.class,
        LlanowarElves.class})
class IdentityEchoTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles your creature and puts the first revealed creature onto the battlefield, the rest on the bottom")
    void exilesCreatureAndReplacesItFromLibrary() {
        harness.addToBattlefield(player1, new IdentityEcho());
        LlanowarElves target = new LlanowarElves();
        harness.addToBattlefield(player1, target);
        FountainOfYouth revealed = new FountainOfYouth();
        GrizzlyBears found = new GrizzlyBears();
        FountainOfYouth unrevealed = new FountainOfYouth();
        harness.setLibrary(player1, List.of(revealed, found, unrevealed));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.activateAbility(player1, 0, null, harness.getPermanentId(player1, "Llanowar Elves"));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Llanowar Elves");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(target);
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(unrevealed, revealed);
    }

    @Test
    @DisplayName("Can exile a planeswalker you control and find a planeswalker card")
    void exilesPlaneswalkerAndFindsPlaneswalker() {
        harness.addToBattlefield(player1, new IdentityEcho());
        harness.addToBattlefieldAndReturn(player1, new AjaniGoldmane()).setCounterCount(CounterType.LOYALTY, 4);
        harness.setLibrary(player1, List.of(new FountainOfYouth(), new AjaniGoldmane()));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.activateAbility(player1, 0, null, harness.getPermanentId(player1, "Ajani Goldmane"));
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Ajani Goldmane"));
        harness.assertOnBattlefield(player1, "Ajani Goldmane");
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(card -> card.getName()).containsExactly("Fountain of Youth");
    }

    @Test
    @DisplayName("Cannot target a creature an opponent controls")
    void cannotTargetOpponentsCreature() {
        harness.addToBattlefield(player1, new IdentityEcho());
        harness.addToBattlefield(player2, new LlanowarElves());
        harness.addMana(player1, ManaColor.RED, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null,
                harness.getPermanentId(player2, "Llanowar Elves")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot be activated while the stack is not empty")
    void cannotActivateWithNonEmptyStack() {
        harness.addToBattlefield(player1, new IdentityEcho());
        harness.addToBattlefield(player1, new LlanowarElves());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.RED, 8);

        harness.activateAbility(player1, 0, null, harness.getPermanentId(player1, "Llanowar Elves"));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null,
                harness.getPermanentId(player1, "Grizzly Bears")))
                .isInstanceOf(IllegalStateException.class);
    }
}
