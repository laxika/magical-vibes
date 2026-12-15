package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.BendingType;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class KeywordActionHistoryTest {

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Test
    @DisplayName("Investigating, foretelling and flipping coins are credited to the player who did them")
    void playerActions() {
        TurnHistory history = TurnHistory.EMPTY
                .append(new ActionEvent.Investigated(alice, true), alice)
                .append(new ActionEvent.Foretold(bob, new Card()), alice)
                .append(new ActionEvent.CoinsFlipped(bob, 2), alice);

        assertThat(KeywordActionHistory.investigated(history, alice)).isTrue();
        assertThat(KeywordActionHistory.investigated(history, bob)).isFalse();
        assertThat(KeywordActionHistory.foretold(history, bob)).isTrue();
        assertThat(KeywordActionHistory.foretold(history, alice)).isFalse();
        assertThat(KeywordActionHistory.flippedCoins(history, bob)).isTrue();
        assertThat(KeywordActionHistory.flippedCoins(history, alice)).isFalse();
    }

    @Test
    @DisplayName("A player bent every way only once they waterbent, earthbent, firebent and airbent")
    void bentEveryWay() {
        TurnHistory history = TurnHistory.EMPTY
                .append(new ActionEvent.Bent(alice, BendingType.WATERBEND), alice)
                .append(new ActionEvent.Bent(alice, BendingType.EARTHBEND), alice)
                .append(new ActionEvent.Bent(bob, BendingType.FIREBEND), alice)
                .append(new ActionEvent.Bent(alice, BendingType.FIREBEND), alice);

        assertThat(KeywordActionHistory.bentEveryWay(history, alice)).isFalse();

        TurnHistory later = history.append(new ActionEvent.Bent(alice, BendingType.AIRBEND), alice);
        assertThat(KeywordActionHistory.bentEveryWay(later, alice)).isTrue();
        assertThat(KeywordActionHistory.bentEveryWay(later, bob)).isFalse();
    }

    @Test
    @DisplayName("An exerted creature is recorded by its id")
    void exerted() {
        UUID creatureId = UUID.randomUUID();
        TurnHistory history = TurnHistory.EMPTY.append(new ActionEvent.Exerted(alice, creatureId), alice);

        assertThat(KeywordActionHistory.exerted(history, creatureId)).isTrue();
        assertThat(KeywordActionHistory.exerted(history, UUID.randomUUID())).isFalse();
    }

    @Test
    @DisplayName("A creature that fought is recorded by its permanent's id")
    void fought() {
        Permanent fighter = new Permanent(new Card());
        TurnHistory history = TurnHistory.EMPTY.append(new ActionEvent.Fought(fighter, alice), alice);

        assertThat(KeywordActionHistory.fought(history, fighter.getId())).isTrue();
        assertThat(KeywordActionHistory.fought(history, UUID.randomUUID())).isFalse();
    }

    @Test
    @DisplayName("Exploring and venturing are credited to the exploring creature's controller and the venturing player")
    void exploredAndVentured() {
        TurnHistory history = TurnHistory.EMPTY
                .append(new ActionEvent.Explored(alice, null), alice)
                .append(new ActionEvent.Ventured(bob), alice);

        assertThat(KeywordActionHistory.controlledPermanentThatExplored(history, alice)).isTrue();
        assertThat(KeywordActionHistory.controlledPermanentThatExplored(history, bob)).isFalse();
        assertThat(KeywordActionHistory.ventured(history, bob)).isTrue();
        assertThat(KeywordActionHistory.ventured(history, alice)).isFalse();
    }

    @Test
    @DisplayName("Each spell or ability that caused a guess or a pile grouping counts once, whoever controlled it")
    void pileGroupingsOrGuesses() {
        TurnHistory history = TurnHistory.EMPTY
                .append(new ActionEvent.PileGroupingOrGuessCaused(alice), alice)
                .append(new ActionEvent.PileGroupingOrGuessCaused(bob), alice);

        assertThat(KeywordActionHistory.pileGroupingOrGuessCount(TurnHistory.EMPTY)).isZero();
        assertThat(KeywordActionHistory.pileGroupingOrGuessCount(history)).isEqualTo(2);
    }
}
