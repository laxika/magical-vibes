package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceIngeniousMindMage;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({MindMeanderer.class, GrizzlyBears.class, JaceIngeniousMindMage.class})
class MindMeandererTest extends BaseCardTest {

    @Test
    @DisplayName("Has vigilance while its controller controls a Jace planeswalker")
    void vigilanceWithJace() {
        Permanent meanderer = harness.addToBattlefieldAndReturn(player1, new MindMeanderer());
        harness.addToBattlefield(player1, new JaceIngeniousMindMage());

        assertThat(gqs.hasKeyword(gd, meanderer, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("Lacks vigilance without a Jace planeswalker")
    void noVigilanceWithoutJace() {
        Permanent meanderer = harness.addToBattlefieldAndReturn(player1, new MindMeanderer());
        harness.addToBattlefield(player2, new JaceIngeniousMindMage());

        assertThat(gqs.hasKeyword(gd, meanderer, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Fights the chosen opposing creature when it enters")
    void fightsOpposingCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castMeanderer(List.of(bears.getId()));

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(findPermanent(player1, "Mind Meanderer").getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("May enter without choosing a fight target")
    void fightTargetIsOptional() {
        harness.addToBattlefield(player2, new GrizzlyBears());

        castMeanderer(List.of());

        harness.assertOnBattlefield(player1, "Mind Meanderer");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Cannot target a creature its controller controls")
    void cannotTargetOwnCreature() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThatThrownBy(() -> castMeanderer(List.of(own.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castMeanderer(List<UUID> targetIds) {
        harness.setHand(player1, List.of(new MindMeanderer()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0, targetIds);
        resolveAllTriggers();
    }
}
