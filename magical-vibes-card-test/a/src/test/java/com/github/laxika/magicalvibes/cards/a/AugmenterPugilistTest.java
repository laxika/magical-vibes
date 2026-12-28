package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.b.BayouGroff;
import com.github.laxika.magicalvibes.cards.b.BuryInBooks;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.p.PestSummoning;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.TanazirQuandrix;
import com.github.laxika.magicalvibes.cards.t.TreetopVillage;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.TestCards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AugmenterPugilist.class, Forest.class, GrizzlyBears.class, HillGiant.class,
        BayouGroff.class, BuryInBooks.class, TanazirQuandrix.class, TreetopVillage.class,
        GiantGrowth.class, PestSummoning.class, Shock.class})
class AugmenterPugilistTest extends BaseCardTest {

    @Test
    @DisplayName("Gets +5/+5 once its controller has an eighth land")
    void getsPlusFivePlusFiveWithEightLands() {
        Permanent augmenter = addCreatureReady(player1, new AugmenterPugilist());
        for (int i = 0; i < 7; i++) {
            harness.addToBattlefield(player1, new Forest());
        }

        int powerBefore = gqs.getEffectivePower(gd, augmenter);
        int toughnessBefore = gqs.getEffectiveToughness(gd, augmenter);
        harness.addToBattlefield(player1, new Forest());

        assertThat(gqs.getEffectivePower(gd, augmenter)).isEqualTo(powerBefore + 5);
        assertThat(gqs.getEffectiveToughness(gd, augmenter)).isEqualTo(toughnessBefore + 5);
    }

    @Test
    @DisplayName("Echoing Equation turns only your other creatures into nonlegendary copies until end of turn")
    void echoingEquationCopiesOnlyOtherControlledCreaturesWithoutLegendary() {
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        TestCards.mutableCard(target).setSupertypes(Set.of(CardSupertype.LEGENDARY));
        Permanent other = addCreatureReady(player1, new HillGiant());
        Permanent opponentCreature = addCreatureReady(player2, new HillGiant());

        harness.setHand(player1, List.of(new AugmenterPugilist()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castModalSorcery(player1, 0, 1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(target.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(other.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(other.getCard().getSupertypes()).doesNotContain(CardSupertype.LEGENDARY);
        assertThat(opponentCreature.getCard().getName()).isEqualTo("Hill Giant");

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(other.getCard().getName()).isEqualTo("Hill Giant");
    }

    @Test
    @DisplayName("Echoing Equation can't target an opponent's creature")
    void echoingEquationCannotTargetAnOpponentCreature() {
        Permanent opponentCreature = addCreatureReady(player2, new HillGiant());
        harness.setHand(player1, List.of(new AugmenterPugilist()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castModalSorcery(
                player1, 0, 1, List.of(opponentCreature.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature you control");
    }

    @Test
    @DisplayName("The creature face can be cast for its own mana cost")
    void frontFaceCanBeCastForItsOwnManaCost() {
        harness.castFromHand(player1, new AugmenterPugilist(), "{1}{G}{G}");
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Augmenter Pugilist")).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The +5/+5 bonus ends below eight lands and doesn't count an opponent's lands")
    void bonusDisappearsBelowEightLandsAndIgnoresOpponentsLands() {
        Permanent augmenter = addCreatureReady(player1, new AugmenterPugilist());
        int basePower = gqs.getEffectivePower(gd, augmenter);
        int baseToughness = gqs.getEffectiveToughness(gd, augmenter);
        for (int i = 0; i < 8; i++) {
            harness.addToBattlefield(player1, new Forest());
            harness.addToBattlefield(player2, new Forest());
        }
        assertThat(gqs.getEffectivePower(gd, augmenter)).isEqualTo(basePower + 5);
        assertThat(gqs.getEffectiveToughness(gd, augmenter)).isEqualTo(baseToughness + 5);

        gd.playerBattlefields.get(player1.getId()).removeLast();

        assertThat(gqs.getEffectivePower(gd, augmenter)).isEqualTo(basePower);
        assertThat(gqs.getEffectiveToughness(gd, augmenter)).isEqualTo(baseToughness);
    }

    @Test
    @DisplayName("Copying a legend copies no counters, triggers no enters ability and ends at cleanup")
    void copiesRealLegendWithoutCopyingCountersOrTriggeringEnterAbilities() {
        Permanent target = addCreatureReady(player1, new TanazirQuandrix());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent other = addCreatureReady(player1, new BayouGroff());
        other.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        other.tap();
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());

        harness.setHand(player1, List.of(new AugmenterPugilist()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castModalSorcery(player1, 0, 1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(target.getCard().getSupertypes()).contains(CardSupertype.LEGENDARY);
        assertThat(other.getCard().getName()).isEqualTo("Tanazir Quandrix");
        assertThat(other.getCard().getSupertypes()).doesNotContain(CardSupertype.LEGENDARY);
        assertThat(other.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(6);
        assertThat(other.isTapped()).isTrue();
        assertThat(land.getCard().getName()).isEqualTo("Forest");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();

        Permanent laterCreature = addCreatureReady(player1, new BayouGroff());
        assertThat(laterCreature.getCard().getName()).isEqualTo("Bayou Groff");
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        assertThat(other.getCard().getName()).isEqualTo("Tanazir Quandrix");
        harness.passBothPriorities();
        assertThat(other.getCard().getName()).isEqualTo("Bayou Groff");
        assertThat(other.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("A copy of Augmenter Pugilist has the land-count ability and gets its bonus only once")
    void copiesLandDependentAbilityWithoutCopyingItsCurrentBonusTwice() {
        Permanent target = addCreatureReady(player1, new AugmenterPugilist());
        Permanent other = addCreatureReady(player1, new BayouGroff());
        for (int i = 0; i < 8; i++) {
            harness.addToBattlefield(player1, new Forest());
        }
        harness.setHand(player1, List.of(new AugmenterPugilist()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castModalSorcery(player1, 0, 1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(8);
        gd.playerBattlefields.get(player1.getId()).removeLast();
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(3);
    }

    @Test
    @DisplayName("Echoing Equation does nothing if its target leaves before it resolves")
    void doesNotCopyWhenTheOnlyTargetLeavesBeforeResolution() {
        Permanent target = addCreatureReady(player1, new AugmenterPugilist());
        Permanent other = addCreatureReady(player1, new BayouGroff());
        harness.setHand(player1, List.of(new AugmenterPugilist()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castModalSorcery(player1, 0, 1, List.of(target.getId()));

        harness.setHand(player2, List.of(new BuryInBooks()));
        harness.addMana(player2, ManaColor.COLORLESS, 4);
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castInstant(player2, 0, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(target);
        assertThat(other.getCard().getName()).isEqualTo("Bayou Groff");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Choosing an animated land turns the other creatures into noncreature lands")
    void copyingAnAnimatedLandDoesNotCopyTheAnimation() {
        Permanent village = harness.addToBattlefieldAndReturn(player1, new TreetopVillage());
        Permanent other = addCreatureReady(player1, new BayouGroff());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.isCreature(gd, village)).isTrue();

        castEchoingEquation(village);

        assertThat(gqs.isCreature(gd, village)).isTrue();
        assertThat(other.getCard().getName()).isEqualTo("Treetop Village");
        assertThat(gqs.isCreature(gd, other)).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(other);
    }

    @Test
    @DisplayName("A power and toughness boost stays on a creature that becomes a copy and isn't copied from the target")
    void boostsStayWithTheirOwnCreature() {
        Permanent target = addCreatureReady(player1, new BayouGroff());
        Permanent boosted = addCreatureReady(player1, new GrizzlyBears());
        Permanent other = addCreatureReady(player1, new HillGiant());
        int targetPower = gqs.getEffectivePower(gd, target);
        int targetToughness = gqs.getEffectiveToughness(gd, target);
        for (Permanent creature : List.of(target, boosted)) {
            harness.setHand(player1, List.of(new GiantGrowth()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.castAndResolveInstant(player1, 0, creature.getId());
        }

        castEchoingEquation(target);

        assertThat(gqs.getEffectivePower(gd, boosted)).isEqualTo(targetPower + 3);
        assertThat(gqs.getEffectiveToughness(gd, boosted)).isEqualTo(targetToughness + 3);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(targetPower);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(targetToughness);
    }

    @Test
    @DisplayName("A nontoken creature that copies a token stays a nontoken and gets the token's ability")
    void nontokenCopyingATokenStaysNontoken() {
        Permanent other = addCreatureReady(player1, new BayouGroff());
        Permanent pest = createPests().getFirst();

        castEchoingEquation(pest);

        assertThat(other.getCard().getName()).isEqualTo("Pest");
        assertThat(other.getCard().isToken()).isFalse();

        int lifeBefore = gd.getLife(player1.getId());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, other.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 1);
        harness.assertInGraveyard(player1, "Augmenter Pugilist");
        harness.assertInGraveyard(player1, "Bayou Groff");
    }

    @Test
    @DisplayName("Tokens that copy a nontoken creature are still tokens")
    void tokensCopyingANontokenStayTokens() {
        Permanent target = addCreatureReady(player1, new BayouGroff());
        List<Permanent> pests = createPests();

        castEchoingEquation(target);

        assertThat(pests).hasSize(2).allSatisfy(pest -> {
            assertThat(pest.getCard().getName()).isEqualTo("Bayou Groff");
            assertThat(pest.getCard().isToken()).isTrue();
        });
        assertThat(target.getCard().isToken()).isFalse();
    }

    private List<Permanent> createPests() {
        harness.setHand(player1, List.of(new PestSummoning()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Pest"))
                .toList();
    }

    private void castEchoingEquation(Permanent target) {
        harness.setHand(player1, List.of(new AugmenterPugilist()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castModalSorcery(player1, 0, 1, List.of(target.getId()));
        harness.passBothPriorities();
    }
}
