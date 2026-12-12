package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.d.DaggerfangDuo;
import com.github.laxika.magicalvibes.cards.f.FeedTheCycle;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TheoreticalNecromancer.class, DaggerfangDuo.class, FeedTheCycle.class})
class TheoreticalNecromancerTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles itself from the graveyard and returns another target creature card to hand")
    void exilesItselfAndReturnsAnotherCreatureToHand() {
        Card necromancer = new TheoreticalNecromancer();
        Card creature = new DaggerfangDuo();
        harness.setGraveyard(player1, List.of(necromancer, creature));
        addActivationMana();

        harness.activateGraveyardAbilityWithGraveyardTargets(player1, 0, 0, List.of(creature.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(creature);
        assertThat(gd.exiledCards).anyMatch(exiled -> exiled.card().getId().equals(necromancer.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).contains(creature.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Cannot target itself")
    void cannotTargetItself() {
        Card necromancer = new TheoreticalNecromancer();
        harness.setGraveyard(player1, List.of(necromancer));
        addActivationMana();

        assertThatThrownBy(() -> harness.activateGraveyardAbilityWithGraveyardTargets(
                player1, 0, 0, List.of(necromancer.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(necromancer);
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    @DisplayName("Cannot target a noncreature card")
    void cannotTargetNoncreatureCard() {
        Card necromancer = new TheoreticalNecromancer();
        Card instant = new FeedTheCycle();
        harness.setGraveyard(player1, List.of(necromancer, instant));
        addActivationMana();

        assertThatThrownBy(() -> harness.activateGraveyardAbilityWithGraveyardTargets(
                player1, 0, 0, List.of(instant.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot target a creature card in an opponent's graveyard")
    void cannotTargetOpponentsCreatureCard() {
        Card necromancer = new TheoreticalNecromancer();
        Card creature = new DaggerfangDuo();
        harness.setGraveyard(player1, List.of(necromancer));
        harness.setGraveyard(player2, List.of(creature));
        addActivationMana();

        assertThatThrownBy(() -> harness.activateGraveyardAbilityWithGraveyardTargets(
                player1, 0, 0, List.of(creature.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(creature);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot activate without black mana")
    void cannotActivateWithoutBlackMana() {
        Card necromancer = new TheoreticalNecromancer();
        Card creature = new DaggerfangDuo();
        harness.setGraveyard(player1, List.of(necromancer, creature));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.activateGraveyardAbilityWithGraveyardTargets(
                player1, 0, 0, List.of(creature.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(necromancer, creature);
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    @DisplayName("Does nothing if the target leaves the graveyard before resolution")
    void doesNothingWhenTargetLeavesGraveyard() {
        Card necromancer = new TheoreticalNecromancer();
        Card target = new DaggerfangDuo();
        Card other = new DaggerfangDuo();
        harness.setGraveyard(player1, List.of(necromancer, target, other));
        addActivationMana();

        harness.activateGraveyardAbilityWithGraveyardTargets(player1, 0, 0, List.of(target.getId()));
        harness.setGraveyard(player1, List.of(other));
        harness.setHand(player1, List.of(target));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(target);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(other);
    }

    private void addActivationMana() {
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }
}
