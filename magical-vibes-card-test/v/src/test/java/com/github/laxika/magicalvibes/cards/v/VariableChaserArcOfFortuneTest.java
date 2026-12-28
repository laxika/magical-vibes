package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.z.ZooEscapees;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({VariableChaserArcOfFortune.class, ZooEscapees.class})
class VariableChaserArcOfFortuneTest extends BaseCardTest {

    @Test
    @DisplayName("Variable Chaser enters prepared with a castable Arc of Fortune copy in exile")
    void entersPrepared() {
        Permanent chaser = castChaser();

        assertThat(chaser.isPrepared()).isTrue();
        UUID copyId = chaser.getPreparedSpellCardId();
        assertThat(gd.findExiledCard(copyId)).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, copyId)).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Casting Arc of Fortune unprepares the creature, each player may wheel, and prowess triggers")
    void castingArcOfFortune() {
        Permanent chaser = castChaser();
        UUID copyId = chaser.getPreparedSpellCardId();
        Card p1Card = new ZooEscapees();
        Card p2Card = new ZooEscapees();
        harness.setHand(player1, List.of(p1Card));
        harness.setHand(player2, List.of(p2Card));
        fillLibrary(player1, 10);
        fillLibrary(player2, 10);
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castFromExile(player1, copyId);
        assertThat(chaser.isPrepared()).isFalse();
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(7);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(p1Card);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(p2Card);
        assertThat(gqs.getEffectivePower(gd, chaser)).isEqualTo(3);
    }

    private Permanent castChaser() {
        harness.setHand(player1, List.of(new VariableChaserArcOfFortune()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
        return findPermanent(player1, "Variable Chaser");
    }

    private void fillLibrary(Player player, int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new ZooEscapees());
        }
        harness.setLibrary(player, cards);
    }
}
