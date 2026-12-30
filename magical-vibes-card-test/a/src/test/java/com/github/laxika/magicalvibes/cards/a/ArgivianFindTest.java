package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.b.BenalishInfantry;
import com.github.laxika.magicalvibes.cards.g.GroundSeal;
import com.github.laxika.magicalvibes.cards.j.JanglingAutomaton;
import com.github.laxika.magicalvibes.cards.k.KithkinArmor;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArgivianFind.class, JanglingAutomaton.class, KithkinArmor.class, BenalishInfantry.class})
class ArgivianFindTest extends BaseCardTest {

    @Test
    @DisplayName("Returns target artifact card from your graveyard to your hand")
    void returnsArtifactFromGraveyardToHand() {
        Card artifact = new JanglingAutomaton();
        harness.setGraveyard(player1, List.of(artifact));
        harness.setHand(player1, List.of(new ArgivianFind()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, artifact.getId());

        GameData gd = harness.getGameData();
        assertThat(gd.playerHands.get(player1.getId())).anyMatch(c -> c.getId().equals(artifact.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).noneMatch(c -> c.getId().equals(artifact.getId()));
    }

    @Test
    @DisplayName("Returns target enchantment card from your graveyard to your hand")
    void returnsEnchantmentFromGraveyardToHand() {
        Card enchantment = new KithkinArmor();
        harness.setGraveyard(player1, List.of(enchantment));
        harness.setHand(player1, List.of(new ArgivianFind()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, enchantment.getId());

        GameData gd = harness.getGameData();
        assertThat(gd.playerHands.get(player1.getId())).anyMatch(c -> c.getId().equals(enchantment.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).noneMatch(c -> c.getId().equals(enchantment.getId()));
    }

    @Test
    @DisplayName("Cannot target a creature card")
    void cannotTargetCreatureCard() {
        Card creature = new BenalishInfantry();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new ArgivianFind()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a card in an opponent's graveyard")
    void cannotTargetOpponentGraveyard() {
        Card artifact = new JanglingAutomaton();
        harness.setGraveyard(player2, List.of(artifact));
        harness.setHand(player1, List.of(new ArgivianFind()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, artifact.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("your graveyard");
    }

    @Test
    @DisplayName("Casting without naming a target asks for one, which has to be chosen")
    void cannotCastWithoutTarget() {
        Card card = new JanglingAutomaton();
        harness.setGraveyard(player1, List.of(card));
        harness.setHand(player1, List.of(new ArgivianFind()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castInstant(player1, 0);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(card.getId());
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Returns only the targeted card when several cards could be targeted")
    void returnsOnlyTheTargetedCard() {
        Card artifact = new JanglingAutomaton();
        Card enchantment = new KithkinArmor();
        Card spell = new ArgivianFind();
        harness.setGraveyard(player1, List.of(artifact, enchantment));
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, enchantment.getId());

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(enchantment);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(artifact, spell);
    }

    @Test
    @CardUsed(GroundSeal.class)
    @DisplayName("Doesn't return the target if cards in graveyards can't be targeted anymore as it resolves")
    void doesNotResolveWhenGraveyardCardsCannotBeTargeted() {
        Card target = new JanglingAutomaton();
        Card spell = new ArgivianFind();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castInstant(player1, 0, target.getId());
        harness.addToBattlefield(player2, new GroundSeal());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(target, spell);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Does not return another card when the target leaves the graveyard")
    void doesNotReturnAnotherCardWhenTargetLeavesGraveyard() {
        Card target = new JanglingAutomaton();
        Card other = new KithkinArmor();
        Card spell = new ArgivianFind();
        harness.setGraveyard(player1, List.of(target, other));
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castInstant(player1, 0, target.getId());
        harness.setGraveyard(player1, List.of(other));
        harness.setExile(player1, List.of(target));
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(other, spell);
        assertThat(gd.stack).isEmpty();
    }
}
