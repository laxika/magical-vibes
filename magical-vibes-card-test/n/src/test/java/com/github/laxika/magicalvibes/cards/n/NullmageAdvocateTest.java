package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.b.Bonesplitter;
import com.github.laxika.magicalvibes.cards.f.FuneralPyre;
import com.github.laxika.magicalvibes.cards.g.GiantWarthog;
import com.github.laxika.magicalvibes.cards.h.HuntingGrounds;
import com.github.laxika.magicalvibes.cards.k.KeepWatch;
import com.github.laxika.magicalvibes.cards.w.WebOfInertia;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Bonesplitter.class, FuneralPyre.class, GiantWarthog.class, HuntingGrounds.class, KeepWatch.class, NullmageAdvocate.class, WebOfInertia.class})
class NullmageAdvocateTest extends BaseCardTest {

    @Test
    void returnsTwoCardsFromOpponentsGraveyardAndDestroysArtifact() {
        Permanent advocate = addCreatureReady(player1, new NullmageAdvocate());
        Card first = new GiantWarthog();
        Card second = new GiantWarthog();
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new Bonesplitter());
        harness.setGraveyard(player2, List.of(first, second));

        harness.activateAbilityWithMultiTargets(player1, battlefieldIndex(advocate), 0,
                List.of(first.getId(), second.getId(), artifact.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getId)
                .contains(first.getId(), second.getId());
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(artifact.getId()));
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(card -> card.getId().equals(artifact.getCard().getId()));
        assertThat(advocate.isTapped()).isTrue();
    }

    @Test
    void returnsTwoCardsAndDestroysEnchantment() {
        Permanent advocate = addCreatureReady(player1, new NullmageAdvocate());
        Card first = new GiantWarthog();
        Card second = new GiantWarthog();
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new HuntingGrounds());
        harness.setGraveyard(player2, List.of(first, second));

        harness.activateAbilityWithMultiTargets(player1, battlefieldIndex(advocate), 0,
                List.of(first.getId(), second.getId(), enchantment.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(enchantment.getId()));
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(card -> card.getId().equals(enchantment.getCard().getId()));
    }

    @Test
    void rejectsCardFromControllersGraveyard() {
        Permanent advocate = addCreatureReady(player1, new NullmageAdvocate());
        Card ownCard = new GiantWarthog();
        Card first = new GiantWarthog();
        Card second = new GiantWarthog();
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new Bonesplitter());
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(first, second));

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(player1, battlefieldIndex(advocate), 0,
                List.of(ownCard.getId(), first.getId(), artifact.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(advocate.isTapped()).isFalse();
    }

    @Test
    void requiresTwoDistinctCardsFromOpponentsGraveyard() {
        Permanent advocate = addCreatureReady(player1, new NullmageAdvocate());
        Card onlyCard = new GiantWarthog();
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new Bonesplitter());
        harness.setGraveyard(player2, List.of(onlyCard));

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(player1, battlefieldIndex(advocate), 0,
                List.of(onlyCard.getId(), onlyCard.getId(), artifact.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(advocate.isTapped()).isFalse();
    }

    @Test
    void resolvesRemainingEffectsWhenGraveyardTargetLeavesBeforeResolution() {
        Permanent advocate = addCreatureReady(player1, new NullmageAdvocate());
        Card first = new GiantWarthog();
        Card second = new GiantWarthog();
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new Bonesplitter());
        harness.setGraveyard(player2, List.of(first, second));

        harness.activateAbilityWithMultiTargets(player1, battlefieldIndex(advocate), 0,
                List.of(first.getId(), second.getId(), artifact.getId()));
        harness.setGraveyard(player2, List.of(second));
        harness.setHand(player2, List.of(first));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getId)
                .contains(first.getId(), second.getId());
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(artifact.getId()));
    }

    @Test
    void rejectsCreatureAsTheDestructionTarget() {
        Permanent advocate = addCreatureReady(player1, new NullmageAdvocate());
        Card first = new GiantWarthog();
        Card second = new GiantWarthog();
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GiantWarthog());
        harness.setGraveyard(player2, List.of(first, second));

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(player1, battlefieldIndex(advocate), 0,
                List.of(first.getId(), second.getId(), creature.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(advocate.isTapped()).isFalse();
    }

    @Test
    void returnsTwoCardsFromOpponentsGraveyardAndDestroysEnchantment() {
        Permanent advocate = addCreatureReady(player1, new NullmageAdvocate());
        Card first = new FuneralPyre();
        Card second = new KeepWatch();
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new WebOfInertia());
        harness.setGraveyard(player2, List.of(first, second));

        harness.activateAbilityWithMultiTargets(player1, battlefieldIndex(advocate), 0,
                List.of(first.getId(), second.getId(), enchantment.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getId)
                .contains(first.getId(), second.getId());
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(enchantment.getId()));
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(card -> card.getId().equals(enchantment.getCard().getId()));
        assertThat(advocate.isTapped()).isTrue();
    }

    @Test
    void rejectsCardsFromControllerGraveyard() {
        Permanent advocate = addCreatureReady(player1, new NullmageAdvocate());
        Card first = new FuneralPyre();
        Card second = new KeepWatch();
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new WebOfInertia());
        harness.setGraveyard(player1, List.of(first, second));

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(player1, battlefieldIndex(advocate), 0,
                List.of(first.getId(), second.getId(), enchantment.getId())))
                .isInstanceOf(IllegalStateException.class);
    }


    @Test
    void stillDestroysEnchantmentWhenBothGraveyardTargetsLeave() {
        Permanent advocate = addCreatureReady(player1, new NullmageAdvocate());
        Card first = new FuneralPyre();
        Card second = new KeepWatch();
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new WebOfInertia());
        harness.setGraveyard(player2, List.of(first, second));

        harness.activateAbilityWithMultiTargets(player1, battlefieldIndex(advocate), 0,
                List.of(first.getId(), second.getId(), enchantment.getId()));
        harness.setGraveyard(player2, List.of());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Web of Inertia");
        harness.assertInGraveyard(player2, "Web of Inertia");
        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getId)
                .doesNotContain(first.getId(), second.getId());
    }

    @Test
    void stillReturnsCardsWhenDestructionTargetLeaves() {
        Permanent advocate = addCreatureReady(player1, new NullmageAdvocate());
        Card first = new FuneralPyre();
        Card second = new KeepWatch();
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new WebOfInertia());
        harness.setGraveyard(player2, List.of(first, second));

        harness.activateAbilityWithMultiTargets(player1, battlefieldIndex(advocate), 0,
                List.of(first.getId(), second.getId(), enchantment.getId()));
        gd.playerBattlefields.get(player2.getId()).remove(enchantment);
        harness.setHand(player2, List.of(enchantment.getCard()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getId)
                .contains(first.getId(), second.getId(), enchantment.getCard().getId());
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    void canDestroyControllersEnchantment() {
        Permanent advocate = addCreatureReady(player1, new NullmageAdvocate());
        Card first = new FuneralPyre();
        Card second = new KeepWatch();
        Permanent enchantment = harness.addToBattlefieldAndReturn(player1, new WebOfInertia());
        harness.setGraveyard(player2, List.of(first, second));

        harness.activateAbilityWithMultiTargets(player1, battlefieldIndex(advocate), 0,
                List.of(first.getId(), second.getId(), enchantment.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Web of Inertia");
        harness.assertInGraveyard(player1, "Web of Inertia");
        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getId)
                .contains(first.getId(), second.getId());
    }

    @Test
    void cannotActivateWhileSummoningSick() {
        Permanent advocate = harness.addToBattlefieldAndReturn(player1, new NullmageAdvocate());
        advocate.setSummoningSick(true);
        Card first = new FuneralPyre();
        Card second = new KeepWatch();
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new WebOfInertia());
        harness.setGraveyard(player2, List.of(first, second));

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(player1, battlefieldIndex(advocate), 0,
                List.of(first.getId(), second.getId(), enchantment.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(advocate.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }
}
