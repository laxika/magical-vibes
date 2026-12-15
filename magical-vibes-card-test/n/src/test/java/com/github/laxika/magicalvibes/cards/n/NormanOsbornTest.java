package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Humble;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.d.DiregrafGhoul;
import com.github.laxika.magicalvibes.cards.r.RooftopStorm;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({NormanOsborn.class, GreenGoblin.class, GrizzlyBears.class, Humble.class, MindStone.class, Mountain.class})
class NormanOsbornTest extends BaseCardTest {

    @Test
    @DisplayName("Cannot be blocked by creatures")
    void cannotBeBlocked() {
        Permanent norman = addFrontReady(player1);
        norman.setAttacking(true);
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        prepareDeclareBlockers();

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(blockerIndex, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be blocked");
    }

    @Test
    @DisplayName("Transforms into the back face at sorcery speed")
    void transformsIntoBackFace() {
        Permanent norman = addFrontReady(player1);
        prepareMainPhase();
        addTransformationMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(norman.isTransformed()).isTrue();
    }

    @Test
    @DisplayName("Connives after dealing combat damage to a player")
    void connivesOnCombatDamage() {
        Permanent norman = addFrontReady(player1);
        Mountain mountain = new Mountain();
        GrizzlyBears drawn = new GrizzlyBears();
        harness.setHand(player1, new ArrayList<>(List.of(mountain)));
        harness.setLibrary(player1, List.of(drawn));

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, gd.playerHands.get(player1.getId()).indexOf(drawn));

        assertThat(norman.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(mountain);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(drawn);
    }

    @Test
    @DisplayName("Mayhem casts a nonland card discarded this turn for two less")
    void mayhemCastsDiscardedCardWithReduction() {
        addBackReady(player1);
        MindStone stone = new MindStone();
        harness.setGraveyard(player1, List.of(stone));
        gd.cardsDiscardedOrCycledThisTurn.put(player1.getId(), new HashSet<>(Set.of(stone.getId())));
        prepareMainPhase();

        harness.castFromGraveyard(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(
                permanent -> permanent.getCard().getId().equals(stone.getId()));
    }

    @Test
    @DisplayName("Mayhem requires the card to have been discarded this turn")
    void mayhemRequiresDiscardThisTurn() {
        addBackReady(player1);
        harness.setGraveyard(player1, List.of(new MindStone()));
        prepareMainPhase();

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void discardingLandDuringConniveDoesNotAddCounter() {
        Permanent norman = addFrontReady(player1);
        Mountain land = new Mountain();
        GrizzlyBears drawn = new GrizzlyBears();
        harness.setHand(player1, List.of(land));
        harness.setLibrary(player1, List.of(drawn));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleCardChosen(player1, gd.playerHands.get(player1.getId()).indexOf(land));

        assertThat(norman.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(land);
    }

    @Test
    void greenGoblinCannotBeBlockedByGroundCreature() {
        Permanent goblin = addBackReady(player1);
        goblin.setAttacking(true);
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        prepareDeclareBlockers();

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(blockerIndex, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("flying");
    }

    @Test
    void greenGoblinCannotBeBlockedByOnlyOneFlyingCreature() {
        Permanent goblin = addBackReady(player1);
        goblin.setAttacking(true);
        Permanent blocker = addBackReady(player2);
        prepareDeclareBlockers();

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(blockerIndex, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be blocked except by two or more creatures");
    }

    @Test
    void transformationPreservesCountersAndTappedState() {
        Permanent norman = addFrontReady(player1);
        norman.tap();
        norman.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        prepareMainPhase();
        addTransformationMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(norman.isTransformed()).isTrue();
        assertThat(norman.isTapped()).isTrue();
        assertThat(norman.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    void cannotTransformDuringCombat() {
        addFrontReady(player1);
        prepareMainPhase();
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        addTransformationMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void mayhemDoesNotReduceColoredMana() {
        addBackReady(player1);
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        gd.cardsDiscardedOrCycledThisTurn.put(player1.getId(), new HashSet<>(Set.of(bears.getId())));
        prepareMainPhase();

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castFromGraveyard(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(bears.getId()));
    }

    @Test
    void mayhemDoesNotAllowArtifactsAtInstantSpeed() {
        addBackReady(player1);
        MindStone stone = new MindStone();
        harness.setGraveyard(player1, List.of(stone));
        gd.cardsDiscardedOrCycledThisTurn.put(player1.getId(), new HashSet<>(Set.of(stone.getId())));
        prepareMainPhase();
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void mayhemDoesNotAllowLands() {
        addBackReady(player1);
        Mountain land = new Mountain();
        harness.setGraveyard(player1, List.of(land));
        gd.cardsDiscardedOrCycledThisTurn.put(player1.getId(), new HashSet<>(Set.of(land.getId())));
        prepareMainPhase();

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void graveyardReductionDoesNotApplyToHand() {
        addBackReady(player1);
        harness.setHand(player1, List.of(new MindStone()));
        prepareMainPhase();

        assertThatThrownBy(() -> harness.castArtifact(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void opponentDoesNotReceiveMayhem() {
        addBackReady(player2);
        MindStone stone = new MindStone();
        harness.setGraveyard(player1, List.of(stone));
        gd.cardsDiscardedOrCycledThisTurn.put(player1.getId(), new HashSet<>(Set.of(stone.getId())));
        prepareMainPhase();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void losingAbilitiesRemovesMayhemPermission() {
        Permanent goblin = addBackReady(player1);
        MindStone stone = new MindStone();
        harness.setGraveyard(player1, List.of(stone));
        gd.cardsDiscardedOrCycledThisTurn.put(player1.getId(), new HashSet<>(Set.of(stone.getId())));
        prepareMainPhase();
        harness.setHand(player1, List.of(new Humble()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, goblin.getId());
        prepareMainPhase();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    private void addTransformationMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
    }

    private Permanent addFrontReady(Player player) {
        return addCreatureReady(player, new NormanOsborn());
    }

    private Permanent addBackReady(Player player) {
        NormanOsborn card = new NormanOsborn();
        Permanent permanent = addCreatureReady(player, card);
        permanent.setCard(card.getBackFaceCard());
        permanent.setTransformed(true);
        return permanent;
    }

    private void prepareMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Mayhem judges a graveyard card by its current types: one that became a land doesn't have it")
    void mayhemReadsCurrentTypes() {
        addBackReady(player1);
        MindStone stone = new MindStone();
        harness.setGraveyard(player1, List.of(stone));
        gd.cardsDiscardedOrCycledThisTurn.put(player1.getId(), new HashSet<>(Set.of(stone.getId())));
        gd.perpetualCardTypes.put(stone.getId(), Set.of(CardType.LAND));
        prepareMainPhase();

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({RooftopStorm.class, DiregrafGhoul.class})
    @DisplayName("Mayhem is an alternative cost, so Rooftop Storm's {0} can't be paid instead of it")
    void grantedMayhemDoesNotCombineWithRooftopStorm() {
        addBackReady(player1);
        harness.addToBattlefield(player1, new RooftopStorm());
        DiregrafGhoul ghoul = new DiregrafGhoul();
        harness.setGraveyard(player1, List.of(ghoul));
        gd.cardsDiscardedOrCycledThisTurn.put(player1.getId(), new HashSet<>(Set.of(ghoul.getId())));
        prepareMainPhase();

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).build()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInGraveyard(player1, "Diregraf Ghoul");
        assertThat(gd.stack).isEmpty();
    }
}
