package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({KonstrariImproviserSoulTether.class})
class KonstrariImproviserSoulTetherTest extends BaseCardTest {

    @Test
    @DisplayName("Konstrari Improviser enters prepared")
    void entersPrepared() {
        Permanent improviser = castImproviser();

        assertThat(improviser.isPrepared()).isTrue();
        assertThat(improviser.getPreparedSpellCardId()).isNotNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Casting Soul Tether unprepares it and creates a red and green Heartwood token")
    void soulTetherCreatesHeartwood() {
        Permanent improviser = castImproviser();
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castFromExile(player1, improviser.getPreparedSpellCardId());
        assertThat(improviser.isPrepared()).isFalse();
        harness.passBothPriorities();

        Permanent heartwood = findPermanent(player1, "Heartwood");
        assertThat(heartwood.getCard().hasType(CardType.ARTIFACT)).isTrue();
        assertThat(heartwood.getCard().getColors()).containsExactlyInAnyOrder(CardColor.RED, CardColor.GREEN);
    }

    @Test
    @DisplayName("Soul Tether can't be cast again once the creature is unprepared")
    void cannotCastTwice() {
        Permanent improviser = castImproviser();
        harness.addMana(player1, ManaColor.RED, 6);
        var spellId = improviser.getPreparedSpellCardId();

        harness.castFromExile(player1, spellId);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.castFromExile(player1, spellId))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent castImproviser() {
        harness.setHand(player1, List.of(new KonstrariImproviserSoulTether()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        return findPermanent(player1, "Konstrari Improviser");
    }
}
