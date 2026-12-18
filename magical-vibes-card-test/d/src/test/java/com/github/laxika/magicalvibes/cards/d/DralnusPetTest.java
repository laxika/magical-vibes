package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.a.ArcticMerfolk;
import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.m.MeteorCrater;
import com.github.laxika.magicalvibes.cards.m.MerfolkLooter;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DralnusPet.class, ArcticMerfolk.class, MeteorCrater.class, MerfolkLooter.class})
class DralnusPetTest extends BaseCardTest {

    @Test
    void entersWithoutKickerBenefits() {
        ArcticMerfolk retained = new ArcticMerfolk();
        harness.setHand(player1, List.of(new DralnusPet(), retained));
        addBaseMana();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent pet = findPermanent(player1, "Dralnu's Pet");
        assertThat(pet.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.hasKeyword(gd, pet, Keyword.FLYING)).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(retained);
    }

    @Test
    void kickedCreatureIsDiscardedAndItsManaValueBecomesCounters() {
        ArcticMerfolk discarded = new ArcticMerfolk();
        harness.setHand(player1, List.of(new DralnusPet(), discarded));
        addBaseMana();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        gs.playCard(gd, player1, CastRequest.forCard(0).kicked(true)
                .pay(CostPayment.handCard(CostKey.kicker(0), 1)).build());
        harness.passBothPriorities();

        Permanent pet = findPermanent(player1, "Dralnu's Pet");
        assertThat(pet.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, pet, Keyword.FLYING)).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
    }

    @Test
    void kickedCastRejectsNonCreatureDiscard() {
        DralnusPet pet = new DralnusPet();
        MeteorCrater discarded = new MeteorCrater();
        harness.setHand(player1, List.of(pet, discarded));
        addBaseMana();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0).kicked(true)
                .pay(CostPayment.handCard(CostKey.kicker(0), 1)).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(pet, discarded);
    }

    @Test
    void kickedCastRequiresAdditionalMana() {
        DralnusPet pet = new DralnusPet();
        ArcticMerfolk discarded = new ArcticMerfolk();
        harness.setHand(player1, List.of(pet, discarded));
        addBaseMana();

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0).kicked(true)
                .pay(CostPayment.handCard(CostKey.kicker(0), 1)).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(pet, discarded);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(discarded);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void kickedCastCannotDiscardItself() {
        DralnusPet pet = new DralnusPet();
        harness.setHand(player1, List.of(pet));
        addBaseMana();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0).kicked(true)
                .pay(CostPayment.handCard(CostKey.kicker(0), 0)).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(pet);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void anotherDiscardBeforeResolutionDoesNotChangeKickerCounters() {
        addCreatureReady(player2, new MerfolkLooter());
        MeteorCrater laterDiscard = new MeteorCrater();
        harness.setHand(player2, List.of(laterDiscard));
        harness.setLibrary(player2, List.of(new ArcticMerfolk()));
        ArcticMerfolk kickerDiscard = new ArcticMerfolk();
        harness.setHand(player1, List.of(new DralnusPet(), kickerDiscard));
        addBaseMana();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        gs.playCard(gd, player1, CastRequest.forCard(0).kicked(true)
                .pay(CostPayment.handCard(CostKey.kicker(0), 1)).build());
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(laterDiscard);
        harness.passBothPriorities();

        Permanent pet = findPermanent(player1, "Dralnu's Pet");
        assertThat(pet.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, pet, Keyword.FLYING)).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(kickerDiscard);
    }

    private void addBaseMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 2);
    }

    @Nested
    @DisplayName("Cast without paying its mana cost")
    @CardUsed({DralnusPet.class, ArcticMerfolk.class, BloodbraidElf.class})
    class FreeCast {

        @Test
        @DisplayName("A cascade cast offers the kicker, pays its {2}{B} and discards the chosen creature card")
        void cascadeCastIsKickedByPayingManaAndDiscarding() {
            ArcticMerfolk discarded = new ArcticMerfolk();
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.setLibrary(player1, List.of(new DralnusPet()));
            harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
            harness.setHand(player1, List.of(discarded));
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.addMana(player1, ManaColor.BLACK, 1);
            harness.passBothPriorities();
            harness.handleCardChosen(player1, 0);

            assertThat(harness.optionLabels(player1)).containsExactly(
                    "Pay the kicker cost ({2}{B}, discard a creature card)", "Don't pay the kicker cost");
            // Its only creature card is discarded for the kicker unasked.
            harness.handleListChoice(player1, "Pay the kicker cost ({2}{B}, discard a creature card)");

            assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();
            Permanent pet = findPermanent(player1, "Dralnu's Pet");
            assertThat(pet.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
            assertThat(gqs.hasKeyword(gd, pet, Keyword.FLYING)).isTrue();
        }
    }
}
