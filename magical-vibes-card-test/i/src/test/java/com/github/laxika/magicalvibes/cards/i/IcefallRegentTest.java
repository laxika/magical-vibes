package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.f.FinaleOfPromise;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KariZevsExpertise;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.l.LoseCalm;
import com.github.laxika.magicalvibes.cards.m.MindsDesire;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({IcefallRegent.class, GrizzlyBears.class, LightningBolt.class, LoseCalm.class})
class IcefallRegentTest extends BaseCardTest {

    @Test
    @DisplayName("When Icefall Regent enters, it taps and locks an opponent's creature")
    void entersTapsAndLocksOpponentCreature() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        castAndResolveRegent(bears);

        assertThat(bears.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The untap lock ends when Icefall Regent leaves the battlefield")
    void lockEndsWhenRegentLeavesBattlefield() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        castAndResolveRegent(bears);
        Permanent regent = findPermanent(player1, "Icefall Regent");

        advanceToNextTurn(player1);
        assertThat(bears.isTapped()).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(regent);
        advanceToNextTurn(player2);
        advanceToNextTurn(player1);

        assertThat(bears.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Icefall Regent can target only an opponent's creature")
    void canTargetOnlyOpponentCreature() {
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new IcefallRegent()));
        addRegentMana();

        assertThatThrownBy(() -> harness.castCreature(player1, 0, ownCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("An opponent's spell targeting Icefall Regent costs {2} more")
    void opponentSpellTargetingRegentCostsMore() {
        Permanent regent = addCreatureReady(player1, new IcefallRegent());
        harness.forceActivePlayer(player2);
        harness.forceStep(gd.currentStep);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, regent.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana to pay targeting tax");
    }

    @Test
    void lockEndsWhenOpponentGainsControlOfRegent() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        castAndResolveRegent(bears);
        Permanent regent = findPermanent(player1, "Icefall Regent");

        stealRegent(regent);
        harness.assertOnBattlefield(player2, "Icefall Regent");
        harness.performUntapStep(player2);

        assertThat(bears.isTapped()).isFalse();
    }

    @Test
    void lockDoesNotResumeWhenRegentReturnsToOriginalController() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        castAndResolveRegent(bears);
        Permanent regent = findPermanent(player1, "Icefall Regent");

        stealRegent(regent);
        advanceToNextTurn(player2);
        harness.assertOnBattlefield(player1, "Icefall Regent");
        harness.performUntapStep(player2);

        assertThat(bears.isTapped()).isFalse();
    }

    @Test
    void opponentsCanPayTargetingTaxToResolveSpell() {
        Permanent regent = addCreatureReady(player1, new IcefallRegent());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castAndResolveInstant(player2, 0, regent.getId());

        harness.assertInGraveyard(player1, "Icefall Regent");
    }

    @Test
    void controllersOwnSpellIsNotTaxed() {
        Permanent regent = addCreatureReady(player1, new IcefallRegent());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, regent.getId());

        harness.assertInGraveyard(player1, "Icefall Regent");
    }

    @Test
    void opponentSpellTargetingAnotherCreatureIsNotTaxed() {
        addCreatureReady(player1, new IcefallRegent());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, bears.getId());

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Icefall Regent");
    }

    @Test
    void targetIsTappedButNotLockedWhenRegentLeavesBeforeTriggerResolves() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new IcefallRegent(), new LightningBolt()));
        addRegentMana();
        harness.castCreature(player1, 0, bears.getId());
        harness.passBothPriorities();
        Permanent regent = findPermanent(player1, "Icefall Regent");
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, regent.getId());
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(bears.isTapped()).isFalse();
    }

    @Test
    void alreadyTappedCreatureIsStillLocked() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        bears.tap();

        castAndResolveRegent(bears);
        harness.performUntapStep(player2);

        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @CardUsed({KariZevsExpertise.class, Shock.class})
    @DisplayName("An opponent's spell cast from hand without paying its mana cost pays {2} to target Icefall Regent")
    void freeHandCastTargetingRegentPaysTheTax() {
        Permanent regent = addCreatureReady(player2, new IcefallRegent());
        Shock shock = new Shock();
        castKariZevsExpertise(shock, 2);

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, regent.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(shock);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @CardUsed({KariZevsExpertise.class, Shock.class})
    @DisplayName("Without mana for the tax, a spell cast from hand without paying its mana cost isn't cast at Icefall Regent")
    void freeHandCastTargetingRegentWithoutManaIsNotCast() {
        Permanent regent = addCreatureReady(player2, new IcefallRegent());
        Shock shock = new Shock();
        castKariZevsExpertise(shock, 0);

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, regent.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(shock);
        assertThat(regent.getMarkedDamage()).isZero();
    }

    @Test
    @CardUsed({KariZevsExpertise.class, Shock.class, Mountain.class})
    @DisplayName("The tax of a spell cast from hand without paying its mana cost may be paid by tapping lands after its target")
    void freeHandCastTargetingRegentAsksForTheTaxAfterItsTarget() {
        Permanent regent = addCreatureReady(player2, new IcefallRegent());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Shock shock = new Shock();
        castKariZevsExpertise(shock, 0);

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, regent.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(first));
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(second));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(shock);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @CardUsed({FinaleOfPromise.class, Shock.class})
    @DisplayName("An opponent's spell cast from a graveyard without paying its mana cost pays {2} to target Icefall Regent")
    void freeGraveyardCastTargetingRegentPaysTheTax() {
        Permanent regent = addCreatureReady(player2, new IcefallRegent());
        Shock shock = new Shock();
        castFinaleOfPromise(shock, 2);

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, regent.getId());
        harness.passBothPriorities();

        assertThat(regent.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @CardUsed({FinaleOfPromise.class, Shock.class})
    @DisplayName("Without mana for the tax, a spell cast from a graveyard without paying its mana cost isn't cast at Icefall Regent")
    void freeGraveyardCastTargetingRegentWithoutManaIsNotCast() {
        Permanent regent = addCreatureReady(player2, new IcefallRegent());
        Shock shock = new Shock();
        castFinaleOfPromise(shock, 0);

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, regent.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(shock);
        assertThat(regent.getMarkedDamage()).isZero();
    }

    @Test
    @CardUsed({MindsDesire.class, Shock.class})
    @DisplayName("An opponent's spell cast from exile without paying its mana cost pays {2} to target Icefall Regent")
    void freeExileCastTargetingRegentPaysTheTax() {
        Permanent regent = addCreatureReady(player2, new IcefallRegent());
        Shock shock = exileShockWithMindsDesire();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castFromExile(player1, shock.getId(), regent.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(shock);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @CardUsed({MindsDesire.class, Shock.class})
    @DisplayName("Without mana for the tax, a spell cast from exile without paying its mana cost can't target Icefall Regent")
    void freeExileCastTargetingRegentWithoutManaIsNotCast() {
        Permanent regent = addCreatureReady(player2, new IcefallRegent());
        Shock shock = exileShockWithMindsDesire();

        assertThatThrownBy(() -> harness.castFromExile(player1, shock.getId(), regent.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(shock);
    }

    private void castKariZevsExpertise(Shock shock, int extraMana) {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new KariZevsExpertise(), shock));
        harness.addMana(player1, ManaColor.RED, 3 + extraMana);
        harness.castSorcery(player1, 0, bears.getId());
        harness.passBothPriorities();
    }

    private void castFinaleOfPromise(Shock shock, int extraMana) {
        harness.setHand(player1, List.of(new FinaleOfPromise()));
        harness.setGraveyard(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 3 + extraMana);
        harness.castSorcery(player1, 0, 1, List.of(shock.getId()));
        harness.passBothPriorities();
    }

    private Shock exileShockWithMindsDesire() {
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock));
        harness.castFromHand(player1, new MindsDesire(), "{4}{U}{U}");
        resolveAllTriggers();
        return shock;
    }

    private void stealRegent(Permanent regent) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new LoseCalm()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 5);
        harness.castAndResolveSorcery(player2, 0, regent.getId());
    }

    private void castAndResolveRegent(Permanent target) {
        harness.setHand(player1, List.of(new IcefallRegent()));
        addRegentMana();
        harness.castCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private void addRegentMana() {
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }

    private void advanceToNextTurn(Player currentActivePlayer) {
        harness.forceActivePlayer(currentActivePlayer);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }

    @Test
    @CardUsed({FutureSight.class, Shock.class})
    @DisplayName("A spell cast from the top of a library targeting an opponent's Icefall Regent costs {2} more")
    void libraryTopSpellTargetingRegentCostsMore() {
        Permanent regent = addCreatureReady(player2, new IcefallRegent());
        harness.addToBattlefield(player1, new FutureSight());
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1, regent.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(shock);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("A spell cast from exile targeting an opponent's Icefall Regent costs {2} more")
    void exileSpellTargetingRegentCostsMore() {
        Permanent regent = addCreatureReady(player2, new IcefallRegent());
        Shock shock = exileWithPlayPermission(player1, new Shock());
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castFromExile(player1, shock.getId(), regent.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(shock.getId())).isNotNull();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }
}
