package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.h.HolyDay;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BalaGedRecovery.class, BalaGedSanctuary.class, Forest.class, HolyDay.class})
class BalaGedRecoveryTest extends BaseCardTest {

    @Test
    @DisplayName("Recovery returns the target card from your graveyard to your hand")
    void recoveryReturnsTargetCardFromGraveyardToHand() {
        Card target = new HolyDay();
        BalaGedRecovery recovery = new BalaGedRecovery();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(recovery));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castModalSorcery(player1, 0, 0, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(target.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(target.getId()))
                .anyMatch(card -> card.getId().equals(recovery.getId()));
    }

    @Test
    @DisplayName("Recovery can return a land card and leaves the other cards in the graveyard")
    void recoveryReturnsLandCardAndLeavesOtherCards() {
        Card land = new Forest();
        Card other = new BalaGedRecovery();
        Card recovery = new BalaGedRecovery();
        harness.setGraveyard(player1, List.of(other, land));
        harness.setHand(player1, List.of(recovery));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castModalSorcery(player1, 0, 0, List.of(land.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .containsExactly(land.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrder(other.getId(), recovery.getId());
    }

    @Test
    @DisplayName("Recovery cannot target itself as it is cast")
    void recoveryCannotTargetItself() {
        Card recovery = new BalaGedRecovery();
        harness.setGraveyard(player1, List.of(new Forest()));
        harness.setHand(player1, List.of(recovery));
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.castModalSorcery(player1, 0, 0, List.of(recovery.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Sanctuary enters tapped and taps for one green mana once untapped")
    void sanctuaryEntersTappedAndProducesGreenMana() {
        harness.setHand(player1, List.of(new BalaGedRecovery()));

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1).build());

        Permanent land = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(land.getCard()).isInstanceOf(BalaGedSanctuary.class);
        assertThat(land.isTapped()).isTrue();

        land.untap();
        harness.activateAbility(player1, 0, 0, null, null);

        ManaPool mana = gd.playerManaPools.get(player1.getId());
        assertThat(mana.get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Recovery cannot target a card in an opponent's graveyard")
    void recoveryCannotTargetOpponentsGraveyard() {
        Card target = new BalaGedRecovery();
        harness.setGraveyard(player2, List.of(target));
        harness.setHand(player1, List.of(new BalaGedRecovery()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.castModalSorcery(player1, 0, 0, List.of(target.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(target);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Casting without naming a target asks for one, which has to be chosen")
    void recoveryRequiresATargetEvenWhenGraveyardContainsACard() {
        Card card = new BalaGedRecovery();
        harness.setGraveyard(player1, List.of(card));
        harness.setHand(player1, List.of(new BalaGedRecovery()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castModalSorcery(player1, 0, 0, List.of());

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(card.getId());
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Recovery returns nothing when its target has left the graveyard")
    void recoveryDoesNotReturnAnotherCardWhenTargetLeavesGraveyard() {
        Card target = new BalaGedRecovery();
        Card other = new BalaGedRecovery();
        Card recovery = new BalaGedRecovery();
        harness.setGraveyard(player1, List.of(target, other));
        harness.setHand(player1, List.of(recovery));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castModalSorcery(player1, 0, 0, List.of(target.getId()));
        harness.setGraveyard(player1, List.of(other));
        harness.setExile(player1, List.of(target));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrder(other.getId(), recovery.getId());
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Playing Sanctuary uses the turn's land play and it cannot tap for mana while tapped")
    void sanctuaryUsesALandPlayAndCannotTapWhileTapped() {
        harness.setHand(player1, List.of(new BalaGedRecovery(), new BalaGedRecovery()));

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1).build());

        assertThat(gd.stack).isEmpty();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
    }
}
