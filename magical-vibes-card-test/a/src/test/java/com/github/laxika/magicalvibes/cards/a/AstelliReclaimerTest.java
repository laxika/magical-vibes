package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DarksteelForge;
import com.github.laxika.magicalvibes.cards.d.DarksteelRelic;
import com.github.laxika.magicalvibes.cards.d.DivertDisaster;
import com.github.laxika.magicalvibes.cards.d.DoubleMajor;
import com.github.laxika.magicalvibes.cards.e.EmergencyEject;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GildedLotus;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InfiniteGuidelineStation;
import com.github.laxika.magicalvibes.cards.o.Omniscience;
import com.github.laxika.magicalvibes.cards.p.PlasmaBolt;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AstelliReclaimer.class, DarksteelForge.class, Forest.class, GildedLotus.class,
        GrizzlyBears.class, AllFatesScroll.class, InfiniteGuidelineStation.class,
        EmergencyEject.class, PlasmaBolt.class, DoubleMajor.class, DarksteelRelic.class,
        DivertDisaster.class, Omniscience.class})
class AstelliReclaimerTest extends BaseCardTest {

    @Test
    @DisplayName("Cast for five mana, it can return a noncreature permanent card with mana value five but not nine")
    void returnsEligiblePermanentWithinManaSpentLimit() {
        Card eligible = new GildedLotus();
        Card tooExpensive = new DarksteelForge();
        harness.setGraveyard(player1, List.of(eligible, tooExpensive));
        castAstelli();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(eligible.getId());

        harness.handleMultipleCardsChosen(player1, List.of(eligible.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Gilded Lotus");
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .containsExactly(tooExpensive);
    }

    @Test
    @DisplayName("Creature and land cards can't be targeted")
    void doesNotTargetCreaturesOrLands() {
        Card creature = new GrizzlyBears();
        Card land = new Forest();
        harness.setGraveyard(player1, List.of(creature, land));
        castAstelli();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(creature, land);
    }

    @Test
    @DisplayName("Cast for its warp cost, X is three, and it is exiled at the next end step")
    void warpReturnsThreeManaPermanentButNotFiveManaPermanent() {
        Card eligible = new AllFatesScroll();
        Card tooExpensive = new InfiniteGuidelineStation();
        AstelliReclaimer reclaimer = new AstelliReclaimer();
        harness.setGraveyard(player1, List.of(eligible, tooExpensive));
        harness.setHand(player1, List.of(reclaimer));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(eligible.getId());
        harness.handleMultipleCardsChosen(player1, List.of(eligible.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "All-Fates Scroll");
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(tooExpensive);

        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(reclaimer.getId())).isNotNull();
        harness.assertNotOnBattlefield(player1, "Astelli Reclaimer");
        harness.assertOnBattlefield(player1, "All-Fates Scroll");
    }

    @Test
    @DisplayName("A copy of the spell has X equal to zero, while the original still counts its mana")
    void copiedSpellCannotTargetCardsUsingManaSpentOnTheOriginal() {
        Card artifact = new AllFatesScroll();
        AstelliReclaimer reclaimer = new AstelliReclaimer();
        Card doubleMajor = new DoubleMajor();
        harness.setGraveyard(player1, List.of(artifact));
        harness.setHand(player1, List.of(reclaimer, doubleMajor));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);
        harness.castInstant(player1, 0, reclaimer.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(artifact, doubleMajor);
        harness.assertNotOnBattlefield(player1, "All-Fates Scroll");

        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(artifact.getId()));
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "All-Fates Scroll");
    }

    @Test
    @DisplayName("Destroyed in response to the warp exile trigger, it stays in the graveyard")
    void canRespondToWarpExileTriggerAtTheBeginningOfTheEndStep() {
        AstelliReclaimer reclaimer = new AstelliReclaimer();
        harness.setHand(player1, List.of(reclaimer));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();

        harness.passUntil(TurnStep.END_STEP);

        harness.assertOnBattlefield(player1, "Astelli Reclaimer");
        assertThat(gd.findExiledCard(reclaimer.getId())).isNull();
        harness.setHand(player2, List.of(new EmergencyEject()));
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.castInstant(player2, 0, harness.getPermanentId(player1, "Astelli Reclaimer"));
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Astelli Reclaimer");
        assertThat(gd.findExiledCard(reclaimer.getId())).isNull();
    }

    @Test
    @DisplayName("Entering without being cast, it can't return a card with mana value above zero")
    void enteringWithoutBeingCastCannotReturnPositiveManaValueCard() {
        Card artifact = new AllFatesScroll();
        harness.setGraveyard(player1, List.of(artifact));

        harness.enterBattlefieldAndReturn(player1, new AstelliReclaimer());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(artifact);
        harness.assertNotOnBattlefield(player1, "All-Fates Scroll");
    }

    @Test
    @DisplayName("Nonpermanent cards and cards in an opponent's graveyard can't be targeted")
    void cannotTargetNonpermanentCardsOrOpponentsGraveyard() {
        Card sorcery = new PlasmaBolt();
        Card opponentsArtifact = new AllFatesScroll();
        harness.setGraveyard(player1, List.of(sorcery));
        harness.setGraveyard(player2, List.of(opponentsArtifact));

        castAstelli();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(sorcery);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opponentsArtifact);
        harness.assertNotOnBattlefield(player1, "All-Fates Scroll");
    }

    @Test
    @DisplayName("The target is returned even if Reclaimer leaves the battlefield before the ability resolves")
    void returnsTargetEvenIfReclaimerLeavesBeforeAbilityResolves() {
        Card artifact = new AllFatesScroll();
        harness.setGraveyard(player1, List.of(artifact));
        castAstelli();
        harness.handleMultipleCardsChosen(player1, List.of(artifact.getId()));

        harness.setHand(player2, List.of(new EmergencyEject()));
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.castInstant(player2, 0, harness.getPermanentId(player1, "Astelli Reclaimer"));
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Astelli Reclaimer");
        harness.assertNotOnBattlefield(player1, "All-Fates Scroll");

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "All-Fates Scroll");
        harness.assertNotInGraveyard(player1, "All-Fates Scroll");
    }

    @Test
    @DisplayName("Entering without being cast, it can return a card with mana value zero")
    void enteringWithoutBeingCastReturnsZeroManaValueCard() {
        Card relic = new DarksteelRelic();
        Card scroll = new AllFatesScroll();
        harness.setGraveyard(player1, List.of(relic, scroll));

        harness.enterBattlefieldAndReturn(player1, new AstelliReclaimer());

        chooseOnlyLegalTarget(relic);
        harness.assertOnBattlefield(player1, "Darksteel Relic");
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(scroll);
    }

    @Test
    @DisplayName("Cast without paying its mana cost, X is zero")
    void freeCastHasXEqualToZero() {
        Card relic = new DarksteelRelic();
        Card scroll = new AllFatesScroll();
        harness.addToBattlefield(player1, new Omniscience());
        harness.setGraveyard(player1, List.of(relic, scroll));
        harness.setHand(player1, List.of(new AstelliReclaimer()));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        chooseOnlyLegalTarget(relic);
        harness.assertOnBattlefield(player1, "Darksteel Relic");
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(scroll);
    }

    @Test
    @DisplayName("Mana paid to keep the spell from being countered doesn't add to X")
    void manaPaidToPreventCounteringIsNotCounted() {
        Card scroll = new AllFatesScroll();
        Card station = new InfiniteGuidelineStation();
        AstelliReclaimer reclaimer = new AstelliReclaimer();
        harness.setGraveyard(player1, List.of(scroll, station));
        harness.setHand(player1, List.of(reclaimer));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.setHand(player2, List.of(new DivertDisaster()));
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, reclaimer.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        chooseOnlyLegalTarget(scroll);
        harness.assertOnBattlefield(player1, "All-Fates Scroll");
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(station);
    }

    @Test
    @DisplayName("Cast from exile for its mana cost after being warped, X is five and it isn't exiled again")
    void castFromExileCountsTheNewPaymentAndStays() {
        AstelliReclaimer reclaimer = new AstelliReclaimer();
        harness.setHand(player1, List.of(reclaimer));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();
        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        harness.withAutoStop(TurnStep.END_STEP, harness::passBothPriorities);
        assertThat(gd.findExiledCard(reclaimer.getId())).isNotNull();

        Card lotus = new GildedLotus();
        Card forge = new DarksteelForge();
        harness.setGraveyard(player1, List.of(lotus, forge));
        harness.passUntilWithNoAttackers(player1, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castFromExile(player1, reclaimer.getId());
        harness.passBothPriorities();

        chooseOnlyLegalTarget(lotus);
        harness.assertOnBattlefield(player1, "Gilded Lotus");
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(forge);

        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Astelli Reclaimer");
    }

    private void chooseOnlyLegalTarget(Card target) {
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(target.getId());
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();
    }

    private void castAstelli() {
        harness.setHand(player1, List.of(new AstelliReclaimer()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }
}
