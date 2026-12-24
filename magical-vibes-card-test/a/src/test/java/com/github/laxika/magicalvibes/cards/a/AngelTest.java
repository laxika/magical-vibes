package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.DeckDefinition;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.service.DeckValidationService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

@CardUsed({Angel.class, GrizzlyBears.class})
class AngelTest extends BaseCardTest {

    @Test
    @DisplayName("Flying prevents a non-flying creature from blocking Angel")
    void flyingPreventsNonFlyingCreatureFromBlocking() {
        addCreatureReady(player1, new Angel());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot block");
    }

    @Test
    @DisplayName("A flying Angel can block another flying Angel")
    void flyingCreatureCanBlockAngel() {
        addCreatureReady(player1, new Angel());
        addCreatureReady(player2, new Angel());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatCode(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Angel can block a creature without flying")
    void angelCanBlockNonFlyingCreature() {
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new Angel());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatCode(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Angel is a token, not a card, so it can't be in a casual starting deck")
    void tokenCannotBeInStartingDeck() {
        DeckDefinition deck = new DeckDefinition(List.of(
                new Angel(), new Angel(), new Angel(), new Angel(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()),
                List.of(), List.of());
        DeckValidationService validationService = new DeckValidationService(null);

        assertThat(validationService.validate(deck, DeckFormat.CASUAL).errors())
                .anyMatch(error -> error.contains("Angel"));
    }
}
