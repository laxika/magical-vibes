package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ReturnToTheLightRealms.class, GrizzlyBears.class, MindStone.class, Plains.class, LightningBolt.class})
class ReturnToTheLightRealmsTest extends BaseCardTest {

    private void castReturn() {
        harness.setHand(player1, List.of(new ReturnToTheLightRealms()));
        harness.addMana(player1, ManaColor.WHITE, 9);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Returns every nonland permanent card from your graveyard, leaving lands and nonpermanents")
    void returnsAllNonlandPermanentCards() {
        harness.setGraveyard(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new MindStone(), new Plains(), new LightningBolt()));

        castReturn();

        assertThat(findPermanents(player1, "Grizzly Bears")).hasSize(2);
        assertThat(findPermanents(player1, "Mind Stone")).hasSize(1);
        assertThat(findPermanents(player1, "Plains")).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Plains", "Lightning Bolt", "Return to the Light Realms");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Does not return cards from an opponent's graveyard")
    void ignoresOpponentGraveyard() {
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));

        castReturn();

        assertThat(findPermanents(player1, "Grizzly Bears")).isEmpty();
        assertThat(findPermanents(player2, "Grizzly Bears")).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Grizzly Bears");
    }
}
