package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DayOfBlackSun;
import com.github.laxika.magicalvibes.cards.d.Demystify;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.l.LightningStrike;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Annex.class, AvatarKyoshiEarthbender.class, DayOfBlackSun.class, Demystify.class, Forest.class,
        LightningStrike.class})
class AvatarKyoshiEarthbenderTest extends BaseCardTest {

    @Test
    @DisplayName("At the beginning of combat on your turn, the target land becomes an 8/8 land creature and untaps")
    void earthbendsAndUntapsTargetLandAtBeginningOfOwnCombat() {
        harness.addToBattlefield(player1, new AvatarKyoshiEarthbender());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        land.tap();

        advanceToBeginningOfCombat(player1);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(land.getId());
        harness.handlePermanentChosen(player1, land.getId());
        harness.passBothPriorities();

        assertThat(gqs.isLand(gd, land)).isTrue();
        assertThat(gqs.isCreature(gd, land)).isTrue();
        assertThat(gqs.getEffectivePower(gd, land)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, land)).isEqualTo(8);
        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(8);
        assertThat(land.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Does not trigger at the beginning of combat on an opponent's turn")
    void doesNotTriggerOnOpponentTurn() {
        harness.addToBattlefield(player1, new AvatarKyoshiEarthbender());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());

        advanceToBeginningOfCombat(player2);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gqs.isCreature(gd, land)).isFalse();
    }

    @Test
    @DisplayName("Has hexproof only during its controller's turn")
    void hasHexproofOnlyDuringItsControllerTurn() {
        Permanent avatar = harness.addToBattlefieldAndReturn(player1, new AvatarKyoshiEarthbender());

        harness.forceActivePlayer(player1);
        assertThat(gqs.hasKeyword(gd, avatar, Keyword.HEXPROOF)).isTrue();

        harness.forceActivePlayer(player2);
        assertThat(gqs.hasKeyword(gd, avatar, Keyword.HEXPROOF)).isFalse();
    }

    @Test
    @DisplayName("Can target only a land you control")
    void onlyOffersLandsControlledByTheAbilityController() {
        harness.addToBattlefield(player1, new AvatarKyoshiEarthbender());
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.addToBattlefield(player2, new Forest());

        advanceToBeginningOfCombat(player1);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(ownLand.getId());
    }

    @Test
    @DisplayName("Earthbending the same land again adds eight more counters and untaps it")
    void earthbendingTheSameLandAgainAddsEightMoreCounters() {
        harness.addToBattlefield(player1, new AvatarKyoshiEarthbender());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        earthbend(land);
        land.tap();
        earthbend(land);

        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(16);
        assertThat(gqs.getEffectivePower(gd, land)).isEqualTo(16);
        assertThat(land.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The land is still a creature with haste on the next turn")
    void animationAndHastePersistOnTheNextTurn() {
        harness.addToBattlefield(player1, new AvatarKyoshiEarthbender());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        earthbend(land);
        harness.passUntil(TurnStep.DECLARE_ATTACKERS);
        gs.declareAttackers(gd, player1, List.of());
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.isCreature(gd, land)).isTrue();
        assertThat(gqs.getEffectivePower(gd, land)).isEqualTo(8);
        assertThat(gqs.hasKeyword(gd, land, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("An earthbended land that dies returns tapped as an ordinary land")
    void earthbendedLandReturnsTappedAfterDying() {
        harness.addToBattlefield(player1, new AvatarKyoshiEarthbender());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        earthbend(land);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().destroyPermanentToGraveyard(gd, land));
        resolveAllTriggers();

        assertReturnedAsOrdinaryTappedLand();
    }

    @Test
    @DisplayName("An earthbended land that is exiled returns tapped as an ordinary land")
    void earthbendedLandReturnsTappedAfterExile() {
        harness.addToBattlefield(player1, new AvatarKyoshiEarthbender());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        earthbend(land);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToExile(gd, land));
        resolveAllTriggers();

        assertReturnedAsOrdinaryTappedLand();
    }

    @Test
    @DisplayName("An earthbended land that lost its abilities still returns after it dies")
    void losingAbilitiesDoesNotRemoveTheEarthbendDelayedReturn() {
        harness.addToBattlefield(player1, new AvatarKyoshiEarthbender());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        earthbend(land);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.setHand(player1, List.of(new DayOfBlackSun()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        assertReturnedAsOrdinaryTappedLand();
    }

    @Test
    @DisplayName("An opponent can't target Avatar Kyoshi during its controller's turn but can during their own")
    void opponentCanTargetItOnlyOutsideItsControllersTurn() {
        Permanent avatar = harness.addToBattlefieldAndReturn(player1, new AvatarKyoshiEarthbender());
        harness.setHand(player2, List.of(new LightningStrike()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castInstant(player2, 0, avatar.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("hexproof");

        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.castInstant(player2, 0, avatar.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(avatar.getId());
    }

    @Test
    @DisplayName("A land that dies before the ability resolves is not earthbended and does not return")
    void landThatDiesInResponseDoesNotReturn() {
        harness.addToBattlefield(player1, new AvatarKyoshiEarthbender());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        advanceToBeginningOfCombat(player1);
        harness.handlePermanentChosen(player1, land.getId());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().destroyPermanentToGraveyard(gd, land));
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Forest");
        harness.assertNotOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("An earthbended land returned to its owner's hand does not return to the battlefield")
    void earthbendedLandReturnedToHandStaysThere() {
        harness.addToBattlefield(player1, new AvatarKyoshiEarthbender());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        earthbend(land);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, land));
        resolveAllTriggers();

        harness.assertInHand(player1, "Forest");
        harness.assertNotOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("An earthbended land returns after Avatar Kyoshi has left the battlefield")
    void earthbendedLandReturnsAfterAvatarKyoshiLeft() {
        Permanent avatar = harness.addToBattlefieldAndReturn(player1, new AvatarKyoshiEarthbender());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        earthbend(land);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().destroyPermanentToGraveyard(gd, avatar));
        assertThat(gqs.isCreature(gd, land)).isTrue();
        harness.inMutationScope(() -> harness.getPermanentRemovalService().destroyPermanentToGraveyard(gd, land));
        resolveAllTriggers();

        assertReturnedAsOrdinaryTappedLand();
    }

    @Test
    @DisplayName("An opponent's land returned by earthbend goes back to the earthbender after its owner's Annex is destroyed")
    void opponentsReturnedLandComesBackAfterOwnersControlEffectEnds() {
        harness.addToBattlefield(player1, new AvatarKyoshiEarthbender());
        Forest forest = new Forest();
        forest.setOwnerId(player2.getId());
        Permanent land = harness.addToBattlefieldAndReturn(player2, forest);
        castAnnex(player1, land);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(land);
        earthbend(land);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.inMutationScope(() -> harness.getPermanentRemovalService().destroyPermanentToGraveyard(gd, land));
        resolveAllTriggers();
        assertReturnedAsOrdinaryTappedLand();
        Permanent returned = findPermanent(player1, "Forest");

        castAnnex(player2, returned);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(returned);
        harness.setHand(player2, List.of(new Demystify()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player2, 0, findPermanent(player2, "Annex").getId());

        harness.assertInGraveyard(player2, "Annex");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(returned);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(returned);
    }

    private void castAnnex(Player caster, Permanent land) {
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(caster, List.of(new Annex()));
        harness.addMana(caster, ManaColor.BLUE, 4);
        harness.castEnchantment(caster, 0, land.getId());
        harness.passBothPriorities();
    }

    private void earthbend(Permanent land) {
        advanceToBeginningOfCombat(player1);
        harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, () -> {
            harness.handlePermanentChosen(player1, land.getId());
            harness.passBothPriorities();
        });
    }

    private void assertReturnedAsOrdinaryTappedLand() {
        Permanent returned = gqs.findPermanentById(gd, harness.getPermanentId(player1, "Forest"));
        assertThat(returned.isTapped()).isTrue();
        assertThat(gqs.isCreature(gd, returned)).isFalse();
        assertThat(returned.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.assertNotInGraveyard(player1, "Forest");
    }

    private void advanceToBeginningOfCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(activePlayer, TurnStep.BEGINNING_OF_COMBAT);
    }
}
