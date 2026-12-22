package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.p.PhyrexianRager;
import com.github.laxika.magicalvibes.cards.r.Reverberate;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AggressiveSabotage.class, PhyrexianRager.class, Reverberate.class})
class AggressiveSabotageTest extends BaseCardTest {

    @Test
    @DisplayName("Without kicker, the target player discards two cards and is dealt no damage")
    void targetPlayerDiscardsTwoCardsWithoutKicker() {
        harness.setHand(player2, new ArrayList<>(List.of(
                new PhyrexianRager(), new PhyrexianRager(), new PhyrexianRager())));
        harness.setHand(player1, List.of(new AggressiveSabotage()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        int lifeBefore = gd.getLife(player2.getId());
        harness.castSorcery(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("When kicked, the target player discards two cards and is also dealt 3 damage")
    void kickedSpellAlsoDealsThreeDamageToTargetPlayer() {
        harness.setHand(player2, new ArrayList<>(List.of(
                new PhyrexianRager(), new PhyrexianRager(), new PhyrexianRager())));
        harness.setHand(player1, List.of(new AggressiveSabotage()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.RED, 1);

        int lifeBefore = gd.getLife(player2.getId());
        harness.castKickedInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 3);
    }

    @Test
    @DisplayName("Cannot target a permanent")
    void cannotTargetAPermanent() {
        harness.addToBattlefield(player2, new PhyrexianRager());
        var permanentId = harness.getPermanentId(player2, "Phyrexian Rager");
        harness.setHand(player1, List.of(new AggressiveSabotage()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, permanentId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only target players");
    }

    @Test
    @DisplayName("When kicked, a target player with an empty hand is still dealt 3 damage")
    void kickedSpellDealsDamageEvenWhenTargetHasNoCards() {
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new AggressiveSabotage()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.RED, 1);
        int lifeBefore = gd.getLife(player2.getId());
        int casterLifeBefore = gd.getLife(player1.getId());

        harness.castKickedInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 3);
        assertThat(gd.getLife(player1.getId())).isEqualTo(casterLifeBefore);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("When kicked, a target player with one card discards it and is dealt 3 damage")
    void kickedSpellDiscardsOnlyAvailableCardThenDealsDamage() {
        harness.setHand(player2, List.of(new PhyrexianRager()));
        harness.setHand(player1, List.of(new AggressiveSabotage()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.RED, 1);
        int lifeBefore = gd.getLife(player2.getId());

        harness.castKickedInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1);
        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The caster can target themselves and then discards and is dealt the damage")
    void kickedSpellCanTargetItsController() {
        harness.setHand(player1, List.of(new AggressiveSabotage(),
                new PhyrexianRager(), new PhyrexianRager(), new PhyrexianRager()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.RED, 1);
        int lifeBefore = gd.getLife(player1.getId());
        int opponentLifeBefore = gd.getLife(player2.getId());

        harness.castKickedInstant(player1, 0, player1.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(card -> card instanceof PhyrexianRager).hasSize(2);
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore - 3);
        assertThat(gd.getLife(player2.getId())).isEqualTo(opponentLifeBefore);
    }

    @Test
    @DisplayName("The kicked damage is dealt only after both cards are discarded")
    void kickedDamageWaitsUntilBothDiscardsAreComplete() {
        harness.setHand(player2, List.of(new PhyrexianRager(),
                new PhyrexianRager(), new PhyrexianRager()));
        harness.setHand(player1, List.of(new AggressiveSabotage()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.RED, 1);
        int lifeBefore = gd.getLife(player2.getId());

        harness.castKickedInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore);

        harness.handleCardChosen(player2, 0);
        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore);

        harness.handleCardChosen(player2, 0);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 3);
    }

    @Test
    @DisplayName("A copy of the kicked spell is also kicked and affects its own new target")
    void copyOfKickedSpellIsAlsoKicked() {
        AggressiveSabotage sabotage = new AggressiveSabotage();
        harness.setHand(player1, List.of(sabotage,
                new PhyrexianRager(), new PhyrexianRager(), new PhyrexianRager()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player2, List.of(new Reverberate()));
        harness.addMana(player2, ManaColor.RED, 2);
        int lifeBefore = gd.getLife(player1.getId());
        int opponentLifeBefore = gd.getLife(player2.getId());

        harness.castKickedInstant(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, sabotage.getId());
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, player1.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore - 3);
        assertThat(gd.getLife(player2.getId())).isEqualTo(opponentLifeBefore);

        harness.passBothPriorities();
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore - 3);
        assertThat(gd.getLife(player2.getId())).isEqualTo(opponentLifeBefore - 3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The red kicker can't be paid with only black mana")
    void cannotPayRedKickerWithOnlyBlackMana() {
        harness.setHand(player1, List.of(new AggressiveSabotage()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        assertThatThrownBy(() -> harness.castKickedInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }
}
