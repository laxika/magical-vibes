package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.k.KazanduMammoth;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.b.BlindPhantasm;
import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.n.Nihilith;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExiledCards;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({KazanduMammoth.class, JhoiraOfTheGhitu.class, BlindPhantasm.class, DryadArbor.class, Nihilith.class})
class JhoiraOfTheGhituTest extends BaseCardTest {

    @Test
    void exilesNonlandCardAndPutsFourTimeCountersOnIt() {
        Permanent jhoira = jhoira();
        BlindPhantasm first = new BlindPhantasm();

        harness.setHand(player1, List.of(first));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        activate(jhoira, 0);

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(first);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(first);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(first.getId(), 4);
    }

    @Test
    void separateActivationsSuspendTheCardPaidForEachActivation() {
        Permanent jhoira = jhoira();
        BlindPhantasm first = new BlindPhantasm();
        BlindPhantasm second = new BlindPhantasm();

        harness.setHand(player1, List.of(first, second));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        activate(jhoira, 0);
        activate(jhoira, 0);

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME))
                .containsEntry(first.getId(), 4)
                .containsEntry(second.getId(), 4);
    }

    @Test
    void lastTimeCounterOffersAFreeCastWithHaste() {
        Permanent jhoira = jhoira();
        BlindPhantasm card = new BlindPhantasm();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        activate(jhoira, 0);

        for (int i = 0; i < 3; i++) {
            advanceToUpkeep(player1);
            harness.passBothPriorities();
        }
        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).doesNotContainKey(card.getId());
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        Permanent castPermanent = findPermanent(player1, "Blind Phantasm");
        assertThat(gqs.hasKeyword(gd, castPermanent, Keyword.HASTE)).isTrue();
    }

    @Test
    void decliningLastTimeCounterCastLeavesCardExiledWithoutCounters() {
        Permanent jhoira = jhoira();
        BlindPhantasm card = new BlindPhantasm();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        activate(jhoira, 0);

        for (int i = 0; i < 4; i++) {
            advanceToUpkeep(player1);
            harness.passBothPriorities();
        }
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).doesNotContainKey(card.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(card);
        assertThat(findPermanents(player1, "Blind Phantasm")).isEmpty();
    }

    @Test
    void cannotExileALandAsTheActivationCost() {
        Permanent jhoira = jhoira();
        DryadArbor landCreature = new DryadArbor();
        harness.setHand(player1, List.of(landCreature));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(landCreature);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(landCreature);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
    }

    @Test
    void exileIsPaidBeforeTimeCountersAreAddedAtResolution() {
        jhoira();
        BlindPhantasm card = new BlindPhantasm();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(card);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).doesNotContainKey(card.getId());

        resolveAllTriggers();

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 4);
    }

    @Test
    void overlappingActivationsRememberTheirOwnExiledCards() {
        jhoira();
        BlindPhantasm first = new BlindPhantasm();
        BlindPhantasm second = new BlindPhantasm();
        harness.setHand(player1, List.of(first, second));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(first, second);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME))
                .doesNotContainKey(first.getId())
                .doesNotContainKey(second.getId());

        resolveAllTriggers();

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME))
                .containsEntry(first.getId(), 4)
                .containsEntry(second.getId(), 4);
    }

    @Test
    void opponentsUpkeepDoesNotRemoveATimeCounter() {
        Permanent jhoira = jhoira();
        BlindPhantasm card = new BlindPhantasm();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        activate(jhoira, 0);

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 4);

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 3);
    }

    @Test
    void cardWithSuspendGetsFourCountersAndOnlyOneUpkeepTrigger() {
        Permanent jhoira = jhoira();
        Nihilith card = new Nihilith();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        activate(jhoira, 0);

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 4);

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 3);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
    }

    private Permanent jhoira() {
        return harness.addToBattlefieldAndReturn(player1, new JhoiraOfTheGhitu());
    }

    private void activate(Permanent jhoira, int handCardIndex) {
        int jhoiraIndex = gd.playerBattlefields.get(player1.getId()).indexOf(jhoira);
        harness.activateAbility(player1, jhoiraIndex, null, null);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardCostChoice.class);
        harness.handleCardChosen(player1, handCardIndex);
        harness.passBothPriorities();
    }

    /** Kazandu Mammoth has its last time counter removed in {@code player1}'s upkeep, who accepts to play it. */
    private KazanduMammoth acceptTheLastCounterOfKazanduMammoth() {
        Permanent jhoira = jhoira();
        KazanduMammoth mammoth = new KazanduMammoth();
        harness.setHand(player1, List.of(mammoth));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        activate(jhoira, 0);
        for (int i = 0; i < 4; i++) {
            advanceToUpkeep(player1);
            harness.passBothPriorities();
        }
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        return mammoth;
    }

    @Test
    @DisplayName("A suspended creature card with a land back face can be played as that land")
    void suspendedCardIsPlayedAsItsLandBackFace() {
        KazanduMammoth mammoth = acceptTheLastCounterOfKazanduMammoth();
        harness.handleListChoice(player1, "Play Kazandu Valley");

        assertThat(findPermanent(player1, "Kazandu Valley").getOriginalCard()).isSameAs(mammoth);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(mammoth);
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A suspended creature card with a land back face can be cast as the creature, which gains haste")
    void suspendedCardWithLandBackFaceIsCastInstead() {
        acceptTheLastCounterOfKazanduMammoth();
        harness.handleListChoice(player1, "Cast Kazandu Mammoth");
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Kazandu Mammoth"), Keyword.HASTE)).isTrue();
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isZero();
    }
}
