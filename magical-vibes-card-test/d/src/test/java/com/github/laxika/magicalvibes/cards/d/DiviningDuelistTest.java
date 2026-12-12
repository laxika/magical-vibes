package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DiviningDuelist.class, Forest.class, GrizzlyBears.class})
class DiviningDuelistTest extends BaseCardTest {

    private static final String TAP_MODE = "Tap target creature";
    private static final String UNTAP_MODE = "Untap target creature";
    private static final String LOOT_MODE = "Draw a card, then discard a card";

    @Test
    @DisplayName("Choosing tap taps the target creature")
    void tapsTargetCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castDuelist();
        harness.handleListChoice(player1, TAP_MODE);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Choosing untap untaps the target creature")
    void untapsTargetCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        target.tap();

        castDuelist();
        harness.handleListChoice(player1, UNTAP_MODE);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Choosing loot draws a card, then discards a card")
    void drawsThenDiscards() {
        harness.setLibrary(player1, List.of(new Forest()));

        castDuelist(new GrizzlyBears());
        harness.handleListChoice(player1, LOOT_MODE);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("Rejects a noncreature target for the tap mode")
    void rejectsNoncreatureTarget() {
        UUID landId = harness.addToBattlefieldAndReturn(player2, new Forest()).getId();

        castDuelist();
        harness.handleListChoice(player1, TAP_MODE);

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, landId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid permanent");
    }

    private void castDuelist(Card... extraHand) {
        List<Card> hand = new ArrayList<>();
        hand.add(new DiviningDuelist());
        hand.addAll(List.of(extraHand));
        harness.setHand(player1, hand);
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }
}
