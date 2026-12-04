package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.ResolutionResults;
import com.github.laxika.magicalvibes.model.StepKind;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PendingExileReturnsTest {

    private static final UUID OWNER_ID = UUID.randomUUID();

    private GameData gameData;

    @BeforeEach
    void setUp() {
        gameData = new GameData(UUID.randomUUID(), "pending-exile-returns", OWNER_ID, "Owner");
    }

    @Nested
    @DisplayName("exiledNow")
    class ExiledNow {

        @Test
        @DisplayName("Names only the cards in exile, each bound to the exile stay it is in now")
        void bindsTheExiledCardsToTheirStays() {
            Card exiled = new GrizzlyBears();
            Card notExiled = new GrizzlyBears();
            gameData.addToExile(OWNER_ID, exiled);

            ResolutionResults results = PendingExileReturns.exiledNow(gameData, List.of(exiled, notExiled, exiled));

            assertThat(results).isNotNull();
            assertThat(results.outcome(StepKind.EXILE).objectIds()).containsExactly(exiled.getId());
            List<MovedCard> moved = results.outcome(StepKind.EXILE).movedCards();
            assertThat(moved).hasSize(1);
            assertThat(gameData.isInStay(moved.getFirst())).isTrue();
        }

        @Test
        @DisplayName("A card that leaves exile and is exiled again is no longer in the stay it was bound to")
        void cardExiledAgainLeavesItsBoundStay() {
            Card exiled = new GrizzlyBears();
            gameData.addToExile(OWNER_ID, exiled);
            ResolutionResults results = PendingExileReturns.exiledNow(gameData, List.of(exiled));

            gameData.removeFromExile(exiled.getId());
            gameData.addToExile(OWNER_ID, exiled);

            assertThat(gameData.isInStay(results.outcome(StepKind.EXILE).movedCards().getFirst())).isFalse();
        }

        @Test
        @DisplayName("Is null when none of the cards is in exile")
        void nullWhenNoneIsExiled() {
            assertThat(PendingExileReturns.exiledNow(gameData, List.of(new GrizzlyBears()))).isNull();
        }
    }
}
