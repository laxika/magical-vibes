package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.c.CacklingCounterpart;
import com.github.laxika.magicalvibes.cards.c.Cloudshift;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.PristineTalisman;
import com.github.laxika.magicalvibes.cards.p.Panharmonicon;
import com.github.laxika.magicalvibes.cards.q.QueensCommission;
import com.github.laxika.magicalvibes.cards.t.TreasureDredger;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BaronBertramGraywater.class, QueensCommission.class, GrizzlyBears.class,
        PristineTalisman.class, TreasureDredger.class, Panharmonicon.class,
        CacklingCounterpart.class, Cloudshift.class})
class BaronBertramGraywaterTest extends BaseCardTest {

    @Test
    void createsOneLifelinkVampireRogueWhenTokensEnter() {
        addCreatureReady(player1, new BaronBertramGraywater());
        harness.setHand(player1, List.of(new QueensCommission()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castSorcery(player1, 0, 0);
        resolveAllTriggers();

        Permanent token = findPermanent(player1, "Vampire Rogue");
        assertThat(gqs.hasKeyword(gd, token, Keyword.LIFELINK)).isTrue();
        assertThat(countPermanents(player1, "Vampire Rogue")).isEqualTo(1);
    }

    @Test
    void tokenTriggerFiresOnlyOnceEachTurn() {
        addCreatureReady(player1, new BaronBertramGraywater());
        harness.setHand(player1, List.of(new QueensCommission(), new QueensCommission()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castSorcery(player1, 0, 0);
        resolveAllTriggers();
        harness.castSorcery(player1, 0, 0);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Vampire Rogue")).isEqualTo(1);
    }

    @Test
    void sacrificesAnotherCreatureAndDrawsACard() {
        addCreatureReady(player1, new BaronBertramGraywater());
        addCreatureReady(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();

        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore + 1);
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    void sacrificesAnArtifactAndDrawsACard() {
        addCreatureReady(player1, new BaronBertramGraywater());
        harness.addToBattlefield(player1, new PristineTalisman());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();

        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore + 1);
        harness.assertInGraveyard(player1, "Pristine Talisman");
    }

    @Test
    void noncreatureTokenAlsoCreatesAVampireRogue() {
        addCreatureReady(player1, new BaronBertramGraywater());
        addCreatureReady(player1, new TreasureDredger());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 1, null, null);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
        assertThat(countPermanents(player1, "Vampire Rogue")).isEqualTo(1);
    }

    @Test
    void opposingTokensDoNotTriggerOrConsumeTheTurnLimit() {
        addCreatureReady(player1, new BaronBertramGraywater());
        addCreatureReady(player1, new TreasureDredger());
        addCreatureReady(player2, new TreasureDredger());
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.activateAbility(player2, 0, null, null);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Vampire Rogue")).isZero();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 1, null, null);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Vampire Rogue")).isEqualTo(1);
    }

    @Test
    void triggerBecomesAvailableAgainDuringOpponentsTurn() {
        addCreatureReady(player1, new BaronBertramGraywater());
        addCreatureReady(player1, new TreasureDredger());
        addCreatureReady(player1, new TreasureDredger());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 1, null, null);
        resolveAllTriggers();
        assertThat(countPermanents(player1, "Vampire Rogue")).isEqualTo(1);

        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 2, null, null);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Vampire Rogue")).isEqualTo(2);
    }

    @Test
    void cannotSacrificeBaronToItsOwnAbility() {
        addCreatureReady(player1, new BaronBertramGraywater());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Baron Bertram Graywater");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void cannotSacrificeOpponentsCreature() {
        addCreatureReady(player1, new BaronBertramGraywater());
        addCreatureReady(player2, new BaronBertramGraywater());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player2, "Baron Bertram Graywater");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void sacrificeIsPaidBeforeTheDrawResolves() {
        addCreatureReady(player1, new BaronBertramGraywater());
        addCreatureReady(player1, new TreasureDredger());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new BaronBertramGraywater()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);

        harness.assertInGraveyard(player1, "Treasure Dredger");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        resolveAllTriggers();
        harness.assertInHand(player1, "Baron Bertram Graywater");
    }

    @Test
    @DisplayName("A nontoken creature entering doesn't create a Vampire Rogue or use up the turn's trigger")
    void nontokenCreatureDoesNotTrigger() {
        addCreatureReady(player1, new BaronBertramGraywater());
        Permanent dredger = addCreatureReady(player1, new TreasureDredger());
        harness.castFromHand(player1, new TreasureDredger(), "{1}{B}");
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Treasure Dredger")).isEqualTo(2);
        assertThat(countPermanents(player1, "Vampire Rogue")).isZero();

        createTreasure(dredger);
        assertThat(countPermanents(player1, "Vampire Rogue")).isEqualTo(1);
    }

    @Test
    @DisplayName("A token copy of Baron triggers for itself, and so does the original that sees it enter")
    void tokenCopyOfBaronTriggersForItself() {
        Permanent baron = addCreatureReady(player1, new BaronBertramGraywater());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, baron.getId());
        assertThat(gd.interaction.permanentChoiceContext())
                .isInstanceOf(PermanentChoiceContext.LegendRule.class);
        harness.handlePermanentChosen(player1, baron.getId());
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Baron Bertram Graywater")).containsExactly(baron);
        assertThat(countPermanents(player1, "Vampire Rogue")).isEqualTo(2);
    }

    @Test
    @DisplayName("Baron can trigger again in the same turn after returning to the battlefield as a new object")
    void returnedBaronHasItsOwnTurnLimit() {
        Permanent baron = addCreatureReady(player1, new BaronBertramGraywater());
        Permanent firstDredger = addCreatureReady(player1, new TreasureDredger());
        Permanent secondDredger = addCreatureReady(player1, new TreasureDredger());
        createTreasure(firstDredger);
        assertThat(countPermanents(player1, "Vampire Rogue")).isEqualTo(1);

        harness.setHand(player1, List.of(new Cloudshift()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, baron.getId());
        createTreasure(secondDredger);

        assertThat(countPermanents(player1, "Vampire Rogue")).isEqualTo(2);
    }

    @Test
    @DisplayName("The controller chooses which creature or artifact to sacrifice, and it can be the Vampire Rogue token")
    void canChooseToSacrificeTheVampireRogueToken() {
        addCreatureReady(player1, new BaronBertramGraywater());
        Permanent dredger = addCreatureReady(player1, new TreasureDredger());
        createTreasure(dredger);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new TreasureDredger()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handlePermanentChosen(player1, findPermanent(player1, "Vampire Rogue").getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Vampire Rogue");
        harness.assertOnBattlefield(player1, "Treasure Dredger");
        harness.assertOnBattlefield(player1, "Treasure");
        harness.assertInHand(player1, "Treasure Dredger");
    }

    private void createTreasure(Permanent dredger) {
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(dredger), null, null);
        resolveAllTriggers();
    }

    @Test
    void panharmoniconCannotBypassTheOncePerTurnRestriction() {
        addCreatureReady(player1, new BaronBertramGraywater());
        addCreatureReady(player1, new TreasureDredger());
        harness.addToBattlefield(player1, new Panharmonicon());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 1, null, null);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
        assertThat(countPermanents(player1, "Vampire Rogue")).isEqualTo(1);
    }
}
