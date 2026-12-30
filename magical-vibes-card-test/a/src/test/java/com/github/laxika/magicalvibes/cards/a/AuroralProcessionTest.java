package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GroundSeal;
import com.github.laxika.magicalvibes.cards.h.HolyDay;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AuroralProcession.class, GrizzlyBears.class, HolyDay.class})
class AuroralProcessionTest extends BaseCardTest {

    @Test
    @DisplayName("Returns target card from graveyard to hand")
    void returnsTargetCardFromGraveyardToHand() {
        Card card = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(card));
        harness.setHand(player1, List.of(new AuroralProcession()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, card.getId());

        GameData gd = harness.getGameData();
        assertThat(gd.playerHands.get(player1.getId())).anyMatch(c -> c.getId().equals(card.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).noneMatch(c -> c.getId().equals(card.getId()));
        harness.assertInGraveyard(player1, "Auroral Procession");
    }

    @Test
    @DisplayName("Cannot target a card in an opponent's graveyard")
    void cannotTargetCardInOpponentsGraveyard() {
        Card card = new HolyDay();
        harness.setGraveyard(player2, List.of(card));
        harness.setHand(player1, List.of(new AuroralProcession()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, card.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("your graveyard");
    }

    @Test
    @DisplayName("Fizzes if the targeted card leaves the graveyard before resolution")
    void fizzlesIfTargetLeavesGraveyardBeforeResolution() {
        Card card = new HolyDay();
        harness.setGraveyard(player1, List.of(card));
        harness.setHand(player1, List.of(new AuroralProcession()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0, card.getId());
        harness.getGameData().playerGraveyards.get(player1.getId()).clear();
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("fizzles"));
    }

    @Test
    @DisplayName("Returns only the targeted noncreature card")
    void returnsOnlyTargetedNoncreatureCard() {
        Card target = new AuroralProcession();
        Card other = new AuroralProcession();
        Card spell = new AuroralProcession();
        harness.setGraveyard(player1, List.of(target, other));
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());

        GameData gd = harness.getGameData();
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).containsExactly(target.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId)
                .containsExactly(other.getId(), spell.getId());
    }

    @Test
    @CardUsed(Forest.class)
    @DisplayName("Returns a land card from your graveyard to your hand")
    void returnsLandCard() {
        Card land = new Forest();
        Card spell = new AuroralProcession();
        harness.setGraveyard(player1, List.of(land));
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, land.getId());

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(land);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(spell);
    }

    @Test
    @DisplayName("Doesn't return anything if a second copy cast in response already returned the target")
    void doesNothingWhenResponseReturnedTheTarget() {
        Card target = new HolyDay();
        Card other = new GrizzlyBears();
        Card first = new AuroralProcession();
        Card second = new AuroralProcession();
        harness.setGraveyard(player1, List.of(target, other));
        harness.setHand(player1, List.of(first, second));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, target.getId());
        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(target);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(target);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(other, second, first);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed(GroundSeal.class)
    @DisplayName("Doesn't return the target if cards in graveyards can't be targeted anymore as it resolves")
    void doesNotResolveWhenGraveyardCardsCannotBeTargeted() {
        Card target = new HolyDay();
        Card spell = new AuroralProcession();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0, target.getId());
        harness.addToBattlefield(player2, new GroundSeal());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(target, spell);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Casting without naming a target asks for one, which has to be chosen")
    void cannotCastWithoutTarget() {
        Card card = new AuroralProcession();
        harness.setGraveyard(player1, List.of(card));
        harness.setHand(player1, List.of(new AuroralProcession()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(card.getId());
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }
}
