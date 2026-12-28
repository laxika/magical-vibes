package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({PrototypeX8.class, GrizzlyBears.class, Unsummon.class, ThayanEvokers.class})
class PrototypeX8Test extends BaseCardTest {

    @Test
    @DisplayName("Costs {2} less for each creature card in its controller's graveyard")
    void costsTwoLessForEachCreatureCardInItsControllersGraveyard() {
        harness.setHand(player1, List.of(new PrototypeX8()));
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Prototype X-8");
    }

    @Test
    @DisplayName("Sacrifices a creature you cast and conjures a nontoken duplicate that perpetually becomes a Robot artifact")
    void sacrificesACastCreatureAndConjuresANonTokenRobotArtifactDuplicate() {
        GrizzlyBears bearCard = new GrizzlyBears();
        harness.setHand(player1, List.of(new PrototypeX8(), bearCard));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 9);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.castCreature(player1, 0);
        while (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bearCard);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Grizzly Bears"))
                .singleElement()
                .satisfies(duplicate -> {
                    assertThat(duplicate.getCard().isToken()).isFalse();
                    assertThat(duplicate.getCard().getId()).isNotEqualTo(bearCard.getId());
                    assertThat(gqs.isArtifact(gd, duplicate)).isTrue();
                    assertThat(gqs.effectiveCreatureSubtypes(gd, duplicate))
                            .contains(CardSubtype.BEAR, CardSubtype.ROBOT);
                });
    }

    @Test
    @DisplayName("Does not trigger for a creature that entered without being cast")
    void doesNotTriggerForACreatureThatEnteredWithoutBeingCast() {
        harness.addToBattlefield(player1, new PrototypeX8());

        Permanent bear = harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bear);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Grizzly Bears"))
                .hasSize(1);
    }

    @Test
    @DisplayName("The reduction never pays the colored part of its cost")
    void reductionDoesNotPayColoredManaEvenWithMoreThanFourCreatureCards() {
        harness.setHand(player1, List.of(new PrototypeX8()));
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castCreature(player1, 0);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Prototype X-8");
        assertThat(gd.stack).isEmpty();
        harness.assertNotInGraveyard(player1, "Prototype X-8");
    }

    @Test
    @DisplayName("The reduction counts only creature cards in its controller's graveyard")
    void reductionIgnoresNoncreatureCardsAndTheOpponentsGraveyard() {
        harness.setHand(player1, List.of(new PrototypeX8()));
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new Unsummon()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 8);

        harness.castCreature(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Prototype X-8");
    }

    @Test
    @DisplayName("The duplicate keeps being a Robot artifact after it returns to hand")
    void duplicateRetainsItsRobotArtifactTypesAfterReturningToHand() {
        harness.addToBattlefield(player1, new PrototypeX8());
        harness.setHand(player1, List.of(new GrizzlyBears(), new Unsummon()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Grizzly Bears"));

        assertThat(gd.playerHands.get(player1.getId())).singleElement().satisfies(duplicate -> {
            assertThat(duplicate.isToken()).isFalse();
            assertThat(gqs.cardHasType(duplicate, CardType.ARTIFACT, gd, player1.getId())).isTrue();
            assertThat(gqs.cardHasSubtype(duplicate, CardSubtype.BEAR, gd, player1.getId())).isTrue();
            assertThat(gqs.cardHasSubtype(duplicate, CardSubtype.ROBOT, gd, player1.getId())).isTrue();
        });
    }

    @Test
    @DisplayName("Does not trigger when a card cast earlier this turn reenters without being cast")
    void doesNotTriggerForANoncastReentryOfACardCastEarlierThisTurn() {
        GrizzlyBears bearCard = new GrizzlyBears();
        harness.setHand(player1, List.of(bearCard, new Unsummon()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Grizzly Bears"));
        harness.addToBattlefield(player1, new PrototypeX8());
        harness.setHand(player1, List.of());

        Permanent returnedBear = harness.enterBattlefieldAndReturn(player1, bearCard);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(returnedBear);
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Still conjures the duplicate when the cast creature left before the trigger resolves")
    void stillConjuresWhenTheCastCreatureLeavesBeforeTheTriggerResolves() {
        harness.addToBattlefield(player1, new PrototypeX8());
        harness.setHand(player1, List.of(new GrizzlyBears(), new Unsummon()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Grizzly Bears"));

        harness.passBothPriorities();

        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Grizzly Bears"))
                .singleElement().satisfies(duplicate -> {
                    assertThat(duplicate.getCard().isToken()).isFalse();
                    assertThat(gqs.isArtifact(gd, duplicate)).isTrue();
                    assertThat(gqs.effectiveCreatureSubtypes(gd, duplicate))
                            .contains(CardSubtype.BEAR, CardSubtype.ROBOT);
                });
    }

    @Test
    @DisplayName("Conjuring the duplicate triggers conjure abilities")
    void conjuringTheDuplicateTriggersConjureAbilities() {
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        harness.setHand(player1, List.of(new PrototypeX8(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 9);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getName().equals("Grizzly Bears"));
        assertThat(evokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }
}
