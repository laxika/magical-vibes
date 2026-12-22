package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GarthOneEye;
import com.github.laxika.magicalvibes.cards.g.GatherSpecimens;
import com.github.laxika.magicalvibes.cards.g.Gravecrawler;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SenTriplets;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlexWilderRunaway.class, GarthOneEye.class, GatherSpecimens.class, Gravecrawler.class,
        GrizzlyBears.class, SenTriplets.class, ShivanDragon.class})
class AlexWilderRunawayTest extends BaseCardTest {

    @Test
    @DisplayName("An escaped Alex gets +2/+0 and haste")
    void escapedAlexGetsBoostAndHaste() {
        AlexWilderRunaway alex = new AlexWilderRunaway();
        harness.setGraveyard(player1, List.of(
                alex, new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castFromGraveyard(player1, 0, List.of(1, 2, 3));
        resolveAllTriggers();

        Permanent escapedAlex = findPermanent(player1, "Alex Wilder, Runaway");
        assertThat(escapedAlex.isEscaped()).isTrue();
        assertThat(gqs.getEffectivePower(gd, escapedAlex)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, escapedAlex)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, escapedAlex, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("A creature you cast from your hand isn't boosted")
    void creatureCastFromHandDoesNotGetBoosted() {
        harness.addToBattlefield(player1, new AlexWilderRunaway());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("A creature cast from an opponent's hand under Sen Triplets wasn't cast from your hand and is boosted")
    void creatureCastFromOpponentsHandGetsBoosted() {
        harness.addToBattlefield(player1, new AlexWilderRunaway());
        harness.addToBattlefield(player1, new SenTriplets());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 2);

        gs.playFromHandOf(gd, player1, player2.getId(), () -> harness.castCreature(player1, 0));
        harness.passBothPriorities();
        resolveAllTriggers();

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Alex isn't boosted when cast from hand")
    void AlexCastFromHandDoesNotBoostItself() {
        harness.setHand(player1, List.of(new AlexWilderRunaway()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent alex = findPermanent(player1, "Alex Wilder, Runaway");
        assertThat(gqs.getEffectivePower(gd, alex)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, alex, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("A creature put onto the battlefield without being cast isn't boosted")
    void creaturePutOntoBattlefieldWithoutCastingDoesNotGetBoosted() {
        harness.addToBattlefield(player1, new AlexWilderRunaway());

        Permanent bears = harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Alex isn't boosted when put onto the battlefield without being cast")
    void AlexPutOntoBattlefieldWithoutCastingDoesNotBoostItself() {
        Permanent alex = harness.enterBattlefieldAndReturn(player1, new AlexWilderRunaway());
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, alex)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, alex)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, alex, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("The +2/+0 and haste last until end of turn, and escaping exiles three other cards")
    void escapedAlexBoostAndHasteExpireAtEndOfTurn() {
        harness.setGraveyard(player1, List.of(
                new AlexWilderRunaway(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castFromGraveyard(player1, 0, List.of(1, 2, 3));
        resolveAllTriggers();

        Permanent alex = findPermanent(player1, "Alex Wilder, Runaway");
        assertThat(gqs.getEffectivePower(gd, alex)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, alex, Keyword.HASTE)).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.exiledCards).hasSize(3);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, alex)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, alex, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Another creature you cast from your graveyard gets +2/+0 and haste, and Alex doesn't")
    void anotherCreatureCastFromGraveyardGetsBoosted() {
        Permanent alex = harness.addToBattlefieldAndReturn(player1, new AlexWilderRunaway());
        Permanent firstCrawler = harness.addToBattlefieldAndReturn(player1, new Gravecrawler());
        harness.setGraveyard(player1, List.of(new Gravecrawler()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castFromGraveyard(player1, 0);
        resolveAllTriggers();

        Permanent castCrawler = findPermanents(player1, "Gravecrawler").getLast();
        assertThat(castCrawler).isNotSameAs(firstCrawler);
        assertThat(gqs.getEffectivePower(gd, castCrawler)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, castCrawler)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, castCrawler, Keyword.HASTE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, firstCrawler)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, alex)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, alex, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("A creature an opponent casts from their graveyard and controls isn't boosted")
    void opponentsCreatureCastFromGraveyardIsNotBoosted() {
        harness.addToBattlefield(player1, new AlexWilderRunaway());
        harness.addToBattlefield(player2, new Gravecrawler());
        harness.setGraveyard(player2, List.of(new Gravecrawler()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.castFromGraveyard(player2, 0);
        resolveAllTriggers();

        Permanent castCrawler = findPermanents(player2, "Gravecrawler").getLast();
        assertThat(countPermanents(player2, "Gravecrawler")).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, castCrawler)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, castCrawler, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("An Alex an opponent escaped that enters under your control isn't boosted, because you didn't cast it")
    void creatureCastByOpponentEnteringUnderYourControlIsNotBoosted() {
        harness.castFromHand(player1, new GatherSpecimens(), "{3}{U}{U}{U}");
        harness.passBothPriorities();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setGraveyard(player2, List.of(
                new AlexWilderRunaway(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player2, ManaColor.RED, 3);

        harness.castFromGraveyard(player2, 0, List.of(1, 2, 3));
        resolveAllTriggers();

        Permanent alex = findPermanent(player1, "Alex Wilder, Runaway");
        assertThat(gqs.getEffectivePower(gd, alex)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, alex, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("A copy of a creature card you cast from exile is boosted even though it enters as a token")
    void castCopyOfCreatureCardGetsBoosted() {
        addCreatureReady(player1, new GarthOneEye());
        harness.addToBattlefield(player1, new AlexWilderRunaway());
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Shivan Dragon");
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        Permanent dragon = findPermanent(player1, "Shivan Dragon");
        assertThat(gqs.getEffectivePower(gd, dragon)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, dragon)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, dragon, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Escaping needs three other cards in the graveyard")
    void escapeRequiresThreeOtherCards() {
        harness.setGraveyard(player1, List.of(
                new AlexWilderRunaway(), new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0, List.of(1, 2)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Escaping costs {2}{R}, not the printed {1}{R}")
    void escapeRequiresItsOwnManaCost() {
        harness.setGraveyard(player1, List.of(
                new AlexWilderRunaway(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0, List.of(1, 2, 3)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }
}
