package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.SenTripletsUpkeepEffect;
import com.github.laxika.magicalvibes.cards.a.AvatarOfWill;
import com.github.laxika.magicalvibes.cards.d.DrannithMagistrate;
import com.github.laxika.magicalvibes.cards.e.Evangelize;
import com.github.laxika.magicalvibes.cards.e.ExperimentalFrenzy;
import com.github.laxika.magicalvibes.cards.h.HiddenNursery;
import com.github.laxika.magicalvibes.cards.j.JungleBasin;
import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.cards.v.Vesuva;
import com.github.laxika.magicalvibes.cards.v.VolcanicOffering;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.turn.TurnCleanupService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SenTriplets.class, Shock.class, ProdigalPyromancer.class, Forest.class, GrizzlyBears.class,
        Evangelize.class, VolcanicOffering.class, JungleBasin.class, ExperimentalFrenzy.class,
        DrannithMagistrate.class, HiddenNursery.class, AvatarOfWill.class, Spelunking.class, Vesuva.class})
class SenTripletsTest extends BaseCardTest {

    /** Resolve Sen Triplets' upkeep trigger with {@code target} chosen; play1 controls Sen. */
    private void lockOpponent(Player target) {
        harness.addToBattlefield(player1, new SenTriplets());
        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities(); // resolve the upkeep trigger
    }

    @Test
    @DisplayName("Upkeep trigger only offers opponents as valid targets")
    void upkeepTriggerOnlyTargetsOpponents() {
        harness.addToBattlefield(player1, new SenTriplets());

        advanceToUpkeep(player1);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .doesNotContain(player1.getId())
                .containsExactly(player2.getId());
    }

    @Test
    @DisplayName("Does not trigger during the opponent's upkeep")
    void doesNotTriggerDuringOpponentsUpkeep() {
        harness.addToBattlefield(player1, new SenTriplets());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.handPlayableBy(player1.getId())).isNull();
        assertThat(silencedPlayers()).isEmpty();
    }

    @Test
    @DisplayName("Resolving the trigger silences the opponent, blocks their abilities, and opens the sen window")
    void resolvingLocksTargetOpponent() {
        lockOpponent(player2);

        assertThat(silencedPlayers()).contains(player2.getId()).doesNotContain(player1.getId());
        assertThat(playersAffectedBy(SenTripletsUpkeepEffect.class)).contains(player2.getId());
        assertThat(gd.handPlayableBy(player1.getId())).isEqualTo(player2.getId());
        assertThat(gd.canPlayFromHandOf(player1.getId(), player2.getId())).isTrue();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .anyMatch(log -> log.contains("plays with their hand revealed"));
    }

    @Test
    @DisplayName("Locked opponent cannot cast spells")
    void lockedOpponentCannotCastSpells() {
        lockOpponent(player2);

        // Use an instant so the only reason it's uncastable is the lock (not sorcery-speed/off-turn).
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Locked opponent cannot activate abilities")
    void lockedOpponentCannotActivateAbilities() {
        harness.addToBattlefield(player2, new ProdigalPyromancer());
        Permanent pyro = findPermanent(player2, "Prodigal Pyromancer");
        pyro.setSummoningSick(false);

        lockOpponent(player2);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, null, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Sen Triplets' controller can still cast their own spells")
    void controllerCanStillCast() {
        lockOpponent(player2);

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The lock and sen window are cleared at end of turn")
    void locksClearedAtEndOfTurn() {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1.getId(),
                new SenTripletsUpkeepEffect(), player2.getId(), Duration.UNTIL_END_OF_TURN));

        GameTestEngineContext.get().getBean(TurnCleanupService.class).resetEndOfTurnModifiers(gd);

        assertThat(silencedPlayers()).isEmpty();
        assertThat(playersAffectedBy(SenTripletsUpkeepEffect.class)).isEmpty();
        assertThat(gd.handPlayableBy(player1.getId())).isNull();
    }

    @Test
    void controllerCanCastSpellFromOpponentsHand() {
        harness.setHand(player1, List.of());
        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock));
        lockOpponent(player2);
        harness.addMana(player1, ManaColor.RED, 1);

        gs.playFromHandOf(gd, player1, player2.getId(), () -> harness.castInstant(player1, 0, player2.getId()));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(shock);
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player2, "Shock");
    }

    @Test
    @DisplayName("The spell cast from the opponent's hand has left it when its cost asks how many cards they hold")
    void costOfSpellFromOpponentsHandCountsThatHandWithoutIt() {
        harness.setHand(player1, List.of(new Forest()));
        harness.setHand(player2, List.of(new AvatarOfWill()));
        lockOpponent(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThat(GameTestEngineContext.get().getBean(GameActionAvailabilityService.class)
                .getPlayableIndicesFromHandOf(gd, player1.getId(), player2.getId())).containsExactly(0);
        gs.playFromHandOf(gd, player1, player2.getId(), () -> harness.castCreature(player1, 0));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A spell cast from the opponent's hand isn't cheaper for an empty hand while another card is left there")
    void costOfSpellFromOpponentsHandCountsTheCardsLeft() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new AvatarOfWill(), new Forest()));
        lockOpponent(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThat(GameTestEngineContext.get().getBean(GameActionAvailabilityService.class)
                .getPlayableIndicesFromHandOf(gd, player1.getId(), player2.getId())).doesNotContain(0);
        assertThatThrownBy(() -> gs.playFromHandOf(gd, player1, player2.getId(),
                () -> harness.castCreature(player1, 0))).hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Experimental Frenzy's \"your hand\" doesn't stop a spell cast from the opponent's hand")
    void experimentalFrenzyDoesNotStopCastingFromOpponentsHand() {
        harness.addToBattlefield(player1, new ExperimentalFrenzy());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Shock()));
        lockOpponent(player2);
        harness.addMana(player1, ManaColor.RED, 1);

        gs.playFromHandOf(gd, player1, player2.getId(), () -> harness.castInstant(player1, 0, player2.getId()));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Experimental Frenzy's \"your hand\" doesn't stop a land played from the opponent's hand")
    void experimentalFrenzyDoesNotStopPlayingLandFromOpponentsHand() {
        harness.addToBattlefield(player1, new ExperimentalFrenzy());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Forest()));
        lockOpponent(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        gs.playFromHandOf(gd, player1, player2.getId(), () -> harness.playLand(player1, 0));

        harness.assertOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("Drannith Magistrate's \"anywhere other than their hands\" stops a spell cast from another player's hand")
    void drannithMagistrateStopsCastingFromOpponentsHand() {
        harness.addToBattlefield(player2, new DrannithMagistrate());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Shock()));
        lockOpponent(player2);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> gs.playFromHandOf(gd, player1, player2.getId(),
                () -> harness.castInstant(player1, 0, player2.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void controllerCanPlayLandFromOpponentsHand() {
        harness.setHand(player1, List.of());
        Forest forest = new Forest();
        harness.setHand(player2, List.of(forest));
        lockOpponent(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        gs.playFromHandOf(gd, player1, player2.getId(), () -> harness.playLand(player1, 0));

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(forest);
        Permanent played = findPermanent(player1, "Forest");
        assertThat(gd.deriveControllerOf(played.getId())).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("A land played from the opponent's hand uses the controller's land play")
    void landFromOpponentsHandUsesControllersLandPlay() {
        Forest own = new Forest();
        harness.setHand(player1, List.of(own));
        harness.setHand(player2, List.of(new Forest()));
        lockOpponent(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        gs.playFromHandOf(gd, player1, player2.getId(), () -> harness.playLand(player1, 0));

        assertThatThrownBy(() -> harness.playLand(player1, 0)).isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(own);
    }

    @Test
    @DisplayName("A creature cast from the opponent's hand enters under the caster's control and keeps its owner")
    void creatureFromOpponentsHandEntersUnderCastersControl() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        lockOpponent(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 2);

        gs.playFromHandOf(gd, player1, player2.getId(), () -> harness.castCreature(player1, 0));
        harness.passBothPriorities();

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(gd.deriveControllerOf(bears.getId())).isEqualTo(player1.getId());
        assertThat(gd.stolenCreatures).containsEntry(bears.getId(), player2.getId());
    }

    @Test
    @DisplayName("The controller's playable cards in the opponent's hand are offered while the window is open")
    void offersPlayableCardsFromOpponentsHand() {
        harness.setHand(player2, List.of(new GrizzlyBears(), new Shock()));
        lockOpponent(player2);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThat(GameTestEngineContext.get().getBean(GameActionAvailabilityService.class)
                .getPlayableIndicesFromHandOf(gd, player1.getId(), player2.getId())).contains(1);
        assertThat(GameTestEngineContext.get().getBean(GameActionAvailabilityService.class)
                .getPlayableIndicesFromHandOf(gd, player2.getId(), player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Without the Sen Triplets window no one can play from another player's hand")
    void cannotPlayFromOpponentsHandWithoutWindow() {
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> gs.playFromHandOf(gd, player1, player2.getId(),
                () -> harness.castInstant(player1, 0, player2.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A spell whose creature target an opponent chooses can be cast from the opponent's hand")
    void opponentChosenTargetSpellFromOpponentsHand() {
        Shock ownCard = new Shock();
        harness.setHand(player1, List.of(ownCard));
        Evangelize evangelize = new Evangelize();
        harness.setHand(player2, List.of(evangelize));
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        lockOpponent(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        gs.playFromHandOf(gd, player1, player2.getId(), () -> harness.castSorcery(player1, 0, player2.getId()));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player2, bears.getId());

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(evangelize);
            assertThat(entry.getControllerId()).isEqualTo(player1.getId());
            assertThat(entry.getOpponentChosenTargetPlayerId()).isEqualTo(player2.getId());
        });
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ownCard);
        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(evangelize);

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
        harness.assertInGraveyard(player2, "Evangelize");
        harness.assertNotInGraveyard(player1, "Evangelize");
    }

    @Test
    @DisplayName("Buyback on a spell cast from the opponent's hand returns it to its owner's hand")
    void opponentChosenTargetSpellWithBuybackReturnsToOwner() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Evangelize()));
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        lockOpponent(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        gs.playFromHandOf(gd, player1, player2.getId(),
                () -> harness.castSorceryWithBuyback(player1, 0, player2.getId()));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player2, bears.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
        assertThat(gd.playerHands.get(player2.getId())).singleElement().isInstanceOf(Evangelize.class);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A spell with some opponent-chosen targets can be cast from the opponent's hand")
    void opponentChosenTargetsSpellFromOpponentsHand() {
        Shock ownCard = new Shock();
        harness.setHand(player1, List.of(ownCard));
        harness.setHand(player2, List.of(new VolcanicOffering()));
        Permanent land = harness.addToBattlefieldAndReturn(player2, new JungleBasin());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        lockOpponent(player2);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        gs.playFromHandOf(gd, player1, player2.getId(),
                () -> harness.castInstant(player1, 0, List.of(land.getId(), creature.getId())));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player2, land.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player2, creature.getId());

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isInstanceOf(VolcanicOffering.class);
            assertThat(entry.getControllerId()).isEqualTo(player1.getId());
        });
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ownCard);

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(land, creature);
        harness.assertInGraveyard(player2, "Volcanic Offering");
        harness.assertNotInGraveyard(player1, "Volcanic Offering");
    }

    @Test
    void newlyDrawnCardsRemainRevealedAfterSourceLeaves() {
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new Shock()));
        lockOpponent(player2);
        gd.playerBattlefields.get(player1.getId()).clear();

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player2.getId()));
        harness.clearMessages();
        harness.publishState();

        assertThat(harness.getConn1().getMessagesContaining("\"opponentHand\""))
                .anyMatch(message -> message.contains("Shock"));
    }

    @Test
    @DisplayName("A land from the opponent's hand that asks how it enters stays with the player who played it")
    void landFromOpponentsHandThatPausesItsEntryIsStillTheirs() {
        HiddenNursery nursery = new HiddenNursery();
        playOpponentsLand(nursery, new Spelunking());
        harness.handleListChoice(player1, "Untapped");

        assertPlayedLandStaysAndKeepsItsOwner(findPermanent(player1, "Hidden Nursery"), nursery);
    }

    @Test
    @DisplayName("A copying land from the opponent's hand stays with the player who played it")
    void copyingLandFromOpponentsHandIsStillTheirs() {
        Vesuva vesuva = new Vesuva();
        Permanent forest = playOpponentsLand(vesuva, new Forest());
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, forest.getId());

        Permanent copy = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard() == vesuva).findFirst().orElseThrow();
        assertPlayedLandStaysAndKeepsItsOwner(copy, vesuva);
    }

    /** {@code land}, owned by the opponent, played from their hand with {@code own} on the player's battlefield. */
    private Permanent playOpponentsLand(Card land, Card own) {
        land.setOwnerId(player2.getId());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(land));
        lockOpponent(player2);
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, own);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        gs.playFromHandOf(gd, player1, player2.getId(), () -> harness.playLand(player1, 0));
        return permanent;
    }

    private void assertPlayedLandStaysAndKeepsItsOwner(Permanent played, Card land) {
        assertThat(gd.deriveControllerOf(played.getId())).isEqualTo(player1.getId());
        assertThat(gd.defaultControllerOf(played.getId())).isEqualTo(player2.getId());
        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(land);
    }
}
