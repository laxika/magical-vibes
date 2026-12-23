package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.CastRequest;
import java.util.EnumSet;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.cards.m.MosscoatGoriak;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BrokkosApexOfForever.class, MosscoatGoriak.class})
class BrokkosApexOfForeverTest extends BaseCardTest {

    @Test
    @DisplayName("Cannot cast Brokkos from the graveyard without a mutate target")
    void cannotCastFromGraveyardWithoutMutateTarget() {
        harness.setGraveyard(player1, List.of(new BrokkosApexOfForever()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Requires the mutate cost when cast from the graveyard")
    void requiresMutateCostFromGraveyard() {
        var target = harness.addToBattlefieldAndReturn(player1, new MosscoatGoriak());
        harness.setGraveyard(player1, List.of(new BrokkosApexOfForever()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castFromGraveyardTargeting(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot mutate Brokkos from the graveyard onto a creature another player owns")
    void cannotMutateOntoOpponentsCreature() {
        var target = harness.addToBattlefieldAndReturn(player2, new MosscoatGoriak());
        harness.setGraveyard(player1, List.of(new BrokkosApexOfForever()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castFromGraveyardTargeting(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can cast Brokkos normally from hand without a mutate target")
    void canCastNormallyFromHand() {
        harness.castFromHand(player1, new BrokkosApexOfForever(), "{2}{B}{G}{U}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Brokkos, Apex of Forever");
    }

    @Test
    @DisplayName("Can be cast from the graveyard for its mutate cost, merging with a creature its owner controls")
    void mutatesFromGraveyard() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new MosscoatGoriak());
        Card brokkos = new BrokkosApexOfForever();
        harness.setGraveyard(player1, List.of(brokkos));
        addMutateMana();

        harness.castFromGraveyardTargeting(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "TOP");

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(target);
        assertThat(target.getCard().getName()).isEqualTo("Brokkos, Apex of Forever");
        assertThat(target.cardsLeavingBattlefield()).extracting(Card::getId)
                .containsExactly(brokkos.getId(), target.getOriginalCard().getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Resolves as a creature spell when the mutate target left before it resolved")
    void resolvesAsCreatureWhenTargetIsGone() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new MosscoatGoriak());
        harness.setGraveyard(player1, List.of(new BrokkosApexOfForever()));
        addMutateMana();

        harness.castFromGraveyardTargeting(player1, 0, target.getId());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, target));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Brokkos, Apex of Forever");
    }

    private void addMutateMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.GREEN, 2);
    }

    @Test
    @DisplayName("A frozen card mutates from the graveyard, and leaves the frozen card as printed")
    void frozenCardMutatesFromGraveyard() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new MosscoatGoriak());
        Card brokkos = new BrokkosApexOfForever();
        brokkos.freeze();
        harness.setGraveyard(player1, List.of(brokkos));
        addMutateMana();

        harness.castFromGraveyardTargeting(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "TOP");

        assertThat(target.getCard().getName()).isEqualTo("Brokkos, Apex of Forever");
        assertThat(brokkos.getCastTimeTargetFilter()).isNull();
    }

    @Test
    @DisplayName("Cast step by step from hand for its mutate cost, a frozen card asks for the creature to mutate onto")
    void stepwiseMutateCastFromHandAsksForItsTarget() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new MosscoatGoriak());
        harness.addToBattlefield(player2, new MosscoatGoriak());
        Card brokkos = new BrokkosApexOfForever();
        brokkos.freeze();
        harness.setHand(player1, List.of(brokkos));
        addMutateMana();
        harness.ensurePriority(player1);

        gs.playCard(gd, player1, CastRequest.forCard(0).forceAlternateCost(true)
                .openSteps(EnumSet.allOf(CastStep.class)).build());

        assertThat(gd.interaction.activeInteraction()).isInstanceOfSatisfying(
                PendingInteraction.PermanentChoice.class,
                choice -> assertThat(choice.validIds()).containsExactly(target.getId()));
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "TOP");

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(target);
        assertThat(target.getCard().getName()).isEqualTo("Brokkos, Apex of Forever");
    }
}
