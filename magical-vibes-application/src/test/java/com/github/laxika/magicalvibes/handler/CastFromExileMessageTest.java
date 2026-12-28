package com.github.laxika.magicalvibes.handler;

import com.github.laxika.magicalvibes.cards.b.Boltfire;
import com.github.laxika.magicalvibes.cards.m.Mulldrifter;
import com.github.laxika.magicalvibes.cards.s.SinisterCryologist;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.networking.message.BeginCastRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Casting a card from exile for an alternative cost with the message that begins a cast")
class CastFromExileMessageTest extends BeginCastMessageTestBase {

    /** {@code card} in player one's exile, which they may play. */
    private void exilePlayable(Card card) {
        harness.setExile(player1, List.of(card));
        gd.grantExilePlayPermission(card.getId(), player1.getId(), Duration.PERMANENT);
    }

    private static BeginCastRequest fromExile(Card card, String alternativeCostId, Boolean alternateCost) {
        return new BeginCastRequest(0, null, null, card.getId(), null, null, null, alternativeCostId, null, null, null,
                null, alternateCost, null, null);
    }

    private int poolTotal() {
        return gd.playerManaPools.get(player1.getId()).getTotal();
    }

    @Test
    @DisplayName("A card with evoke is cast for its evoke cost when the message asks for its alternative cost unnamed")
    void evokedForItsUnnamedAlternativeCost() throws Exception {
        Mulldrifter mulldrifter = new Mulldrifter();
        exilePlayable(mulldrifter);
        harness.addMana(player1, ManaColor.BLUE, 3);

        begin(player1, fromExile(mulldrifter, null, true));

        assertNoError();
        assertThat(poolTotal()).isZero();
        assertThat(gd.stack).singleElement().satisfies(spell -> assertThat(spell.getCard()).isSameAs(mulldrifter));
    }

    @Test
    @DisplayName("A warp cost is refused, named or not, as warp casts the card only from its owner's hand")
    void warpCostIsRefused() throws Exception {
        SinisterCryologist cryologist = new SinisterCryologist();
        exilePlayable(cryologist);
        harness.addMana(player1, ManaColor.BLUE, 1);

        begin(player1, fromExile(cryologist, "printed", null));
        assertThat(gd.stack).isEmpty();
        begin(player1, fromExile(cryologist, null, true));

        assertThat(gd.stack).isEmpty();
        assertThat(poolTotal()).isEqualTo(1);
        assertThat(gd.findExiledCard(cryologist.getId())).isNotNull();
    }

    @Test
    @DisplayName("A card with flashforward is cast for the flashforward cost the message names")
    void flashforwardCostIsNamed() throws Exception {
        Boltfire boltfire = new Boltfire();
        exilePlayable(boltfire);
        harness.addMana(player1, ManaColor.RED, 5);

        begin(player1, fromExile(boltfire, "flashforward", null));
        harness.handlePermanentChosen(player1, player2.getId());

        assertNoError();
        assertThat(poolTotal()).isZero();
        assertThat(gd.stack).singleElement().satisfies(spell -> assertThat(spell.getCard()).isSameAs(boltfire));
    }
}
