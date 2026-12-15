package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.rules.DepartureHistory;
import com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SpoilsOfBlood.class})
class SpoilsOfBloodTest extends BaseCardTest {

    @Test
    @DisplayName("Creates a zero-toughness Horror that dies when no creatures died this turn")
    void zeroToughnessHorrorDiesWithoutPriorCreatureDeaths() {
        castSpoilsOfBlood();

        assertThat(findPermanents(player1, "Horror")).isEmpty();
        assertThat(DepartureHistory.countCreatureDeathsUnder(gd.turnHistory(), player1.getId(), card -> true)).isEqualTo(1);
    }

    @Test
    @DisplayName("Creates one Horror token sized to all creature deaths this turn")
    void createsHorrorSizedToCreatureDeaths() {
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 2);
        TurnHistoryFixtures.creaturesDied(gd, player2.getId(), 3);

        castSpoilsOfBlood();

        List<Permanent> horrors = findPermanents(player1, "Horror");
        assertThat(horrors).hasSize(1);
        Permanent horror = horrors.getFirst();
        assertThat(horror.getCard().isToken()).isTrue();
        assertThat(horror.getCard().getColor()).isEqualTo(CardColor.BLACK);
        assertThat(horror.getCard().getSubtypes()).containsExactly(CardSubtype.HORROR);
        assertThat(gqs.getEffectivePower(gd, horror)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, horror)).isEqualTo(5);
    }

    @Test
    @DisplayName("Counts an opposing token that dies after casting but before resolution")
    void countsTokenDeathInResponse() {
        harness.setHand(player1, List.of(new SpoilsOfBlood()));
        harness.setHand(player2, List.of(new SpoilsOfBlood()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.castInstant(player1, 0);
        harness.castAndResolveInstant(player2, 0);

        assertThat(findPermanents(player2, "Horror")).isEmpty();
        assertThat(DepartureHistory.countCreatureDeathsUnder(gd.turnHistory(), player2.getId(), card -> true)).isEqualTo(1);

        harness.passBothPriorities();

        List<Permanent> horrors = findPermanents(player1, "Horror");
        assertThat(horrors).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, horrors.getFirst())).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, horrors.getFirst())).isEqualTo(1);
    }

    @Test
    @DisplayName("Token size remains fixed when the creature death count changes")
    void tokenSizeRemainsFixed() {
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 2);
        castSpoilsOfBlood();
        Permanent horror = findPermanent(player1, "Horror");

        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 4);
        assertThat(gqs.getEffectivePower(gd, horror)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, horror)).isEqualTo(2);
    }

    private void castSpoilsOfBlood() {
        harness.setHand(player1, List.of(new SpoilsOfBlood()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castAndResolveInstant(player1, 0);
    }
}
