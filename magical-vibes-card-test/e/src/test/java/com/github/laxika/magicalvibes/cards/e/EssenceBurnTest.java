package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.g.GarrukWildspeaker;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({EssenceBurn.class, GrizzlyBears.class, SerraAngel.class, GarrukWildspeaker.class})
class EssenceBurnTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles a green creature that would die from the damage")
    void exilesGreenCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());

        castAt(harness.getPermanentId(player2, "Grizzly Bears"));

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("Exiles a green planeswalker that would die from the damage")
    void exilesGreenPlaneswalker() {
        Permanent garruk = harness.addToBattlefieldAndReturn(player2, new GarrukWildspeaker());
        garruk.setCounterCount(CounterType.LOYALTY, 4);

        castAt(garruk.getId());

        harness.assertNotOnBattlefield(player2, "Garruk Wildspeaker");
        harness.assertNotInGraveyard(player2, "Garruk Wildspeaker");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getName().equals("Garruk Wildspeaker"));
    }

    @Test
    @DisplayName("Cannot target a creature that is neither black nor green")
    void rejectsWhiteCreature() {
        harness.addToBattlefield(player2, new SerraAngel());
        harness.setHand(player1, List.of(new EssenceBurn()));
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.castInstant(
                player1, 0, harness.getPermanentId(player2, "Serra Angel")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a player")
    void rejectsPlayer() {
        harness.setHand(player1, List.of(new EssenceBurn()));
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castAt(UUID targetId) {
        harness.setHand(player1, List.of(new EssenceBurn()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveInstant(player1, 0, targetId);
    }
}
