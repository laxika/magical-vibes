package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.Disentomb;
import com.github.laxika.magicalvibes.cards.e.ExplosiveDerailment;
import com.github.laxika.magicalvibes.cards.f.FaithlessLooting;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.n.Naturalize;
import com.github.laxika.magicalvibes.cards.t.TearAsunder;
import com.github.laxika.magicalvibes.cards.t.TormodsCrypt;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AdvancedReconstruction.class, Disentomb.class, ExplosiveDerailment.class, FaithlessLooting.class,
        GrizzlyBears.class, Mountain.class, Naturalize.class, TormodsCrypt.class})
class AdvancedReconstructionTest extends BaseCardTest {

    @Test
    @DisplayName("With an empty library, the main phase ability still exiles a card already in the graveyard")
    void emptyLibraryStillExilesACardFromTheGraveyard() {
        harness.addToBattlefield(player1, new AdvancedReconstruction());
        harness.setLibrary(player1, List.of());
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        advanceToFirstMainPhaseFromDraw();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(bears);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(bears.getId(), player1.getId());
    }

    @Test
    @DisplayName("The main phase ability exiles only one card of a graveyard holding several")
    void exilesOnlyOneCardFromALargerGraveyard() {
        harness.addToBattlefield(player1, new AdvancedReconstruction());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        advanceToFirstMainPhaseFromDraw();
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(1);
        assertThat(ExilePlayPermissions.holders(gd))
                .containsOnlyKeys(gd.getPlayerExiledCards(player1.getId()).getFirst().getId());
    }

    @Test
    @DisplayName("A land card exiled by the main phase ability can be played that turn")
    void exiledLandCanBePlayed() {
        harness.addToBattlefield(player1, new AdvancedReconstruction());
        Card mountain = new Mountain();
        harness.setLibrary(player1, List.of(mountain));
        advanceToFirstMainPhaseFromDraw();
        harness.passBothPriorities();

        harness.castFromExile(player1, mountain.getId());

        harness.assertOnBattlefield(player1, "Mountain");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Several cards leaving your graveyard at the same time deal 2 damage only once")
    void simultaneousDeparturesTriggerOnce() {
        Permanent reconstruction = harness.addToBattlefieldAndReturn(player1, new AdvancedReconstruction());
        levelUpToTwo(reconstruction);
        Permanent crypt = harness.addToBattlefieldAndReturn(player1, new TormodsCrypt());
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        harness.activateAbility(player1, battlefieldIndex(crypt), null, player1.getId());
        harness.passBothPriorities();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Cards leaving an opponent's graveyard don't trigger the level 2 ability")
    void opponentsGraveyardDoesNotTrigger() {
        Permanent reconstruction = harness.addToBattlefieldAndReturn(player1, new AdvancedReconstruction());
        levelUpToTwo(reconstruction);
        Permanent crypt = harness.addToBattlefieldAndReturn(player1, new TormodsCrypt());
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));

        harness.activateAbility(player1, battlefieldIndex(crypt), null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Level 3 reduces a flashback cost by its generic mana")
    void levelThreeReducesFlashbackCost() {
        Permanent reconstruction = harness.addToBattlefieldAndReturn(player1, new AdvancedReconstruction());
        levelUpToThree(reconstruction);
        prepareForSorcery();
        Card looting = new FaithlessLooting();
        harness.setGraveyard(player1, List.of(looting));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castFlashback(player1, 0);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(looting.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Level 3's reduction counts when a spree spell cast from exile step by step offers its modes")
    void levelThreeReductionCountsForSpreeModesOffered() {
        Permanent reconstruction = harness.addToBattlefieldAndReturn(player1, new AdvancedReconstruction());
        levelUpToThree(reconstruction);
        prepareForSorcery();
        harness.addToBattlefield(player2, new GrizzlyBears());
        Card derailment = exileWithPlayPermission(player1, new ExplosiveDerailment());
        // {R} plus the mode's {2}, less {2}.
        harness.addMana(player1, ManaColor.RED, 1);
        harness.ensurePriority(player1);

        gs.playCardFromExile(gd, player1, CastRequest.forCard(derailment.getId())
                .openSteps(EnumSet.allOf(CastStep.class)).build());

        assertThat(gd.interaction.activeInteraction()).isInstanceOfSatisfying(PendingInteraction.ColorChoice.class,
                choice -> assertThat(choice.keys())
                        .contains("Explosive Derailment deals 4 damage to target creature"));
    }

    @Test
    @DisplayName("Level 3's reduction counts for spree modes paid with mana an untapped land could make")
    void levelThreeReductionCountsForSpreeModesPaidWithLands() {
        Permanent reconstruction = harness.addToBattlefieldAndReturn(player1, new AdvancedReconstruction());
        levelUpToThree(reconstruction);
        prepareForSorcery();
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player2, new GrizzlyBears());
        Card derailment = exileWithPlayPermission(player1, new ExplosiveDerailment());
        harness.ensurePriority(player1);

        gs.playCardFromExile(gd, player1, CastRequest.forCard(derailment.getId())
                .openSteps(EnumSet.allOf(CastStep.class)).build());

        assertThat(gd.interaction.activeInteraction()).isInstanceOfSatisfying(PendingInteraction.ColorChoice.class,
                choice -> assertThat(choice.keys())
                        .contains("Explosive Derailment deals 4 damage to target creature"));
    }

    @Test
    @CardUsed({TearAsunder.class})
    @DisplayName("Level 3's reduction counts when a spell cast from exile step by step offers its kicker")
    void levelThreeReductionCountsForKickerOffered() {
        Permanent reconstruction = harness.addToBattlefieldAndReturn(player1, new AdvancedReconstruction());
        levelUpToThree(reconstruction);
        prepareForSorcery();
        harness.addToBattlefield(player2, new GrizzlyBears());
        Card tearAsunder = exileWithPlayPermission(player1, new TearAsunder());
        // {1}{G} kicked with {1}{B}, less {2}.
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.ensurePriority(player1);

        gs.playCardFromExile(gd, player1, CastRequest.forCard(tearAsunder.getId())
                .openSteps(EnumSet.allOf(CastStep.class)).build());

        assertThat(gd.interaction.activeInteraction()).isInstanceOfSatisfying(PendingInteraction.ColorChoice.class,
                choice -> assertThat(choice.keys()).contains("Pay the kicker cost ({1}{B})"));
    }

    @Test
    @DisplayName("The level 2 ability can't be activated again once the Class is level 2")
    void levelTwoCannotBeActivatedTwice() {
        Permanent reconstruction = harness.addToBattlefieldAndReturn(player1, new AdvancedReconstruction());
        levelUpToTwo(reconstruction);
        prepareForSorcery();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(reconstruction), 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The first main phase ability mills a card, exiles it and lets you play it")
    void firstMainPhaseMillsThenExilesTheMilledCardWithPlayPermission() {
        harness.addToBattlefield(player1, new AdvancedReconstruction());
        Card milled = new GrizzlyBears();
        harness.setLibrary(player1, List.of(milled));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UNTAP);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(milled);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(milled.getId(), player1.getId());
    }

    @Test
    @DisplayName("At level 2, a card leaving your graveyard deals 2 damage to each opponent")
    void levelTwoDealsDamageWhenCardsLeaveTheControllersGraveyard() {
        Permanent reconstruction = harness.addToBattlefieldAndReturn(player1, new AdvancedReconstruction());
        levelUpToTwo(reconstruction);

        harness.setLife(player2, 20);
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new Disentomb()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveSorcery(player1, 0, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Level 3 reduces the cost of a spell cast from the graveyard but not one cast from hand")
    void levelThreeReducesNonHandSpellCostsButNotHandSpellCosts() {
        Permanent reconstruction = harness.addToBattlefieldAndReturn(player1, new AdvancedReconstruction());
        levelUpToThree(reconstruction);

        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        grantGraveyardPlay(creature.getId(), player1.getId());
        gd.playerManaPools.get(player1.getId()).clear();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castFromGraveyard(player1, 0);
        // The card leaving the graveyard to be cast triggers level 2's ability, which goes on the stack above it.
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("At level 1, a card leaving your graveyard deals no damage")
    void levelOneDoesNotDealDamageWhenACardLeavesItsGraveyard() {
        harness.addToBattlefield(player1, new AdvancedReconstruction());
        prepareForSorcery();
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new Disentomb()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveSorcery(player1, 0, creature.getId());

        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertLife(player2, 20);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("At level 3, the card exiled by the main phase ability costs {2} less to cast")
    void levelThreeCanCastTheCardExiledByItsMainPhaseAbilityForTwoLess() {
        Permanent reconstruction = harness.addToBattlefieldAndReturn(player1, new AdvancedReconstruction());
        levelUpToThree(reconstruction);
        Card milled = new AdvancedReconstruction();
        harness.setLibrary(player1, List.of(milled));
        harness.forceStep(TurnStep.UNTAP);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        harness.assertLife(player1, 20);
        gd.playerManaPools.get(player1.getId()).clear();
        harness.addMana(player1, ManaColor.RED, 1);
        assertThatThrownBy(() -> harness.castFromExile(player1, milled.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromExile(player1, milled.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(milled);
    }

    @Test
    @DisplayName("The level 2 trigger still deals damage after the Class is destroyed in response")
    void damageTriggerStillResolvesAfterTheClassIsDestroyed() {
        Permanent reconstruction = harness.addToBattlefieldAndReturn(player1, new AdvancedReconstruction());
        levelUpToTwo(reconstruction);
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new Disentomb()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castAndResolveSorcery(player1, 0, creature.getId());

        harness.setHand(player1, List.of(new Naturalize()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, reconstruction.getId());
        harness.assertNotOnBattlefield(player1, "Advanced Reconstruction");
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("The level 3 ability can't be activated while the Class is level 1")
    void levelThreeCannotBeActivatedBeforeLevelTwo() {
        Permanent reconstruction = harness.addToBattlefieldAndReturn(player1, new AdvancedReconstruction());
        prepareForSorcery();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(reconstruction), 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("At level 1, the exiled card must be cast for its full mana cost")
    void levelOneExiledCardRequiresItsNormalManaCost() {
        harness.addToBattlefield(player1, new AdvancedReconstruction());
        Card milled = new AdvancedReconstruction();
        harness.setLibrary(player1, List.of(milled));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        assertThatThrownBy(() -> harness.castFromExile(player1, milled.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromExile(player1, milled.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The permission to play the exiled card ends with the turn")
    void exiledCardPermissionExpiresAtTheEndOfTheTurn() {
        harness.addToBattlefield(player1, new AdvancedReconstruction());
        Card milled = new AdvancedReconstruction();
        harness.setLibrary(player1, List.of(milled));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.passBothPriorities();
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(milled);
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(milled.getId());
    }

    private void levelUpToTwo(Permanent reconstruction) {
        prepareForSorcery();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.activateAbility(player1, battlefieldIndex(reconstruction), 0, null, null);
        harness.passBothPriorities();
    }

    private void levelUpToThree(Permanent reconstruction) {
        levelUpToTwo(reconstruction);
        prepareForSorcery();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.activateAbility(player1, battlefieldIndex(reconstruction), 1, null, null);
        harness.passBothPriorities();
    }

    private void advanceToFirstMainPhaseFromDraw() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
    }

    private void prepareForSorcery() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private int battlefieldIndex(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }
}
