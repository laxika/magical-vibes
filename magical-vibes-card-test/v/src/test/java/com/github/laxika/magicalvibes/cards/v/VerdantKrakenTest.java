package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({VerdantKraken.class})
class VerdantKrakenTest extends BaseCardTest {

    private List<Permanent> tentacles(Player owner) {
        return gd.playerBattlefields.get(owner.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Forest Tentacle"))
                .toList();
    }

    @Test
    @DisplayName("Creates a 3/3 green Forest Tentacle land creature token during its controller's upkeep")
    void createsTokenDuringControllersUpkeep() {
        harness.addToBattlefield(player1, new VerdantKraken());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(tentacles(player1)).hasSize(1);
        Permanent token = tentacles(player1).getFirst();
        assertThat(token.getCard().getPower()).isEqualTo(3);
        assertThat(token.getCard().getToughness()).isEqualTo(3);
        assertThat(token.getCard().getColor()).isEqualTo(CardColor.GREEN);
        assertThat(token.getCard().getSubtypes()).contains(CardSubtype.FOREST, CardSubtype.TENTACLE);
        assertThat(token.getCard().hasType(CardType.LAND)).isTrue();
        assertThat(token.getCard().hasType(CardType.CREATURE)).isTrue();
    }

    @Test
    @DisplayName("Creates the token under its controller during an opponent's upkeep")
    void createsTokenDuringOpponentsUpkeep() {
        harness.addToBattlefield(player1, new VerdantKraken());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(tentacles(player1)).hasSize(1);
        assertThat(tentacles(player2)).isEmpty();
    }

    @Test
    @DisplayName("Forest Tentacle taps for green mana once no longer summoning sick")
    void tokenTapsForGreen() {
        harness.addToBattlefield(player1, new VerdantKraken());
        advanceToUpkeep(player1);
        harness.passBothPriorities();

        Permanent token = tentacles(player1).getFirst();
        harness.performUntapStep(player1);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(token));

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }
}
