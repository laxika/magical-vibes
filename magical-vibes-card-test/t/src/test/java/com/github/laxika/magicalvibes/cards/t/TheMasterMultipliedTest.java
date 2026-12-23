package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.v.VolunteerReserves;
import com.github.laxika.magicalvibes.cards.f.FoodChain;
import com.github.laxika.magicalvibes.cards.a.AshnodsAltar;
import com.github.laxika.magicalvibes.cards.b.BloodSpeaker;
import com.github.laxika.magicalvibes.cards.s.SidisisFaithful;
import com.github.laxika.magicalvibes.cards.f.FleshbagMarauder;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TheMasterMultiplied.class, FleshbagMarauder.class, SidisisFaithful.class, BloodSpeaker.class, AshnodsAltar.class, FoodChain.class, VolunteerReserves.class})
class TheMasterMultipliedTest extends BaseCardTest {

    @Test
    @DisplayName("Two nontoken Masters still require a legend-rule choice")
    void nontokenCopiesAreSubjectToTheLegendRule() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new TheMasterMultiplied());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new TheMasterMultiplied());

        harness.runStateBasedActions();

        assertThat(gd.interaction.permanentChoiceContext()).isInstanceOf(PermanentChoiceContext.LegendRule.class);
        harness.handlePermanentChosen(player1, first.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(first);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(second.getCard());
    }

    @Test
    void creatureTokenCopiesSurviveAlongsideOneNontokenMaster() {
        Permanent master = harness.addToBattlefieldAndReturn(player1, new TheMasterMultiplied());
        Permanent firstToken = addMasterToken(player1);
        Permanent secondToken = addMasterToken(player1);

        harness.runStateBasedActions();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(master, firstToken, secondToken);
    }

    @Test
    @DisplayName("Myriad tokens remain when a controlled triggered ability would exile them")
    void myriadTokenIsNotExiledAtEndOfCombat() {
        Player player3 = harness.addOpponent("Charlie");
        Permanent master = addCreatureReady(player1, new TheMasterMultiplied());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            declareAttackersAt(player2, master);
            resolveAllTriggers();
            harness.handleMayAbilityChosen(player1, true);
            harness.passBothPriorities();
        });

        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(token.isAttacking()).isTrue();
        assertThat(token.isTapped()).isTrue();
        assertThat(token.getAttackTarget()).isEqualTo(player3.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);

        harness.passUntil(player1, TurnStep.END_OF_COMBAT);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(token);
    }

    @Test
    void myriadCreatesNoTokensInATwoPlayerGame() {
        Permanent master = addCreatureReady(player1, new TheMasterMultiplied());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            declareAttackers(List.of(0));
            resolveAllTriggers();
        });

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(master);
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    void myriadTokenCreationCanBeDeclined() {
        harness.addOpponent("Charlie");
        Permanent master = addCreatureReady(player1, new TheMasterMultiplied());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            declareAttackersAt(player2, master);
            resolveAllTriggers();
            harness.handleMayAbilityChosen(player1, false);
            harness.passBothPriorities();
        });

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(master);
    }

    @Test
    void opponentControlledMyriadTriggerStillExilesAStolenToken() {
        harness.addOpponent("Charlie");
        Permanent master = addCreatureReady(player1, new TheMasterMultiplied());
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            declareAttackersAt(player2, master);
            resolveAllTriggers();
            harness.handleMayAbilityChosen(player1, true);
            harness.passBothPriorities();
        });
        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken()).findFirst().orElseThrow();
        setOwnerAndController(token, player1, player2);

        harness.passUntil(player1, TurnStep.END_OF_COMBAT);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(token);
    }

    @Test
    void ownSacrificeTriggerCannotOfferProtectedTokensAsChoices() {
        Permanent master = harness.addToBattlefieldAndReturn(player1, new TheMasterMultiplied());
        Permanent token = addMasterToken(player1);
        harness.setHand(player1, List.of(new FleshbagMarauder()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent marauder = findPermanent(player1, "Fleshbag Marauder");
        PendingInteraction.MultiPermanentChoice choice = gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactlyInAnyOrder(master.getId(), marauder.getId())
                .doesNotContain(token.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(marauder.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(master, token);
    }

    @Test
    void opponentSacrificeTriggerCanSacrificeCreatureTokens() {
        Permanent token = addMasterToken(player1);
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new FleshbagMarauder()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(token);
        harness.assertInGraveyard(player2, "Fleshbag Marauder");
    }

    private Permanent addMasterToken(Player controller) {
        TheMasterMultiplied card = new TheMasterMultiplied();
        card.setToken(true);
        return harness.addToBattlefieldAndReturn(controller, card);
    }

    private void declareAttackersAt(Player target, Permanent attacker) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        gs.declareAttackers(gd, player1, List.of(attackerIndex), java.util.Map.of(attackerIndex, target.getId()));
    }

    @Test
    @DisplayName("Your own exploit ability doesn't offer creature tokens")
    void ownExploitDoesNotOfferTokens() {
        Permanent master = harness.addToBattlefieldAndReturn(player1, new TheMasterMultiplied());
        Permanent token = addMasterToken(player1);
        harness.setHand(player1, List.of(new SidisisFaithful()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(master.getId())
                .doesNotContain(token.getId());
    }

    @Test
    @DisplayName("A token's \"you may sacrifice this creature\" trigger offers nothing when it can't make you sacrifice it")
    void ownMaySacrificeItselfTriggerIsNotOfferedForAToken() {
        harness.addToBattlefield(player1, new TheMasterMultiplied());
        BloodSpeaker card = new BloodSpeaker();
        card.setToken(true);
        Permanent speaker = harness.addToBattlefieldAndReturn(player1, card);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(speaker);
    }

    @Test
    @DisplayName("A token can be sacrificed as a mana ability's cost while your own triggered ability waits for a payment")
    void tokenPaysSacrificeCostDuringOwnTrigger() {
        Permanent altar = harness.addToBattlefieldAndReturn(player1, new AshnodsAltar());
        Permanent token = beginOwnUpkeepPaymentWithMasterAndToken();

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(altar), null, null);
        harness.handlePermanentChosen(player1, token.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(token);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
    }

    @Test
    @DisplayName("A token can be exiled as a mana ability's cost while your own triggered ability waits for a payment")
    void tokenPaysExileCostDuringOwnTrigger() {
        Permanent foodChain = harness.addToBattlefieldAndReturn(player1, new FoodChain());
        Permanent token = beginOwnUpkeepPaymentWithMasterAndToken();

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(foodChain), 0, null, null);
        harness.handlePermanentChosen(player1, token.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(token);
    }

    /** Stops at the cumulative upkeep payment of a permanent whose controller has The Master and a creature token. */
    private Permanent beginOwnUpkeepPaymentWithMasterAndToken() {
        harness.addToBattlefield(player1, new TheMasterMultiplied());
        harness.addToBattlefield(player1, new VolunteerReserves());
        Permanent token = addMasterToken(player1);
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        return token;
    }
}
