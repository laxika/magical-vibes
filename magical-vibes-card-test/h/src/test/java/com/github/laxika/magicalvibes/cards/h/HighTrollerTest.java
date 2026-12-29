package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BattleOfHooverDam;
import com.github.laxika.magicalvibes.cards.c.ChandrasPyrohelix;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plummet;
import com.github.laxika.magicalvibes.cards.z.ZuranEnchanter;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameRandom;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AirElemental.class, BattleOfHooverDam.class, ChandrasPyrohelix.class, GrizzlyBears.class, HighTroller.class, Plummet.class,
        ZuranEnchanter.class})
class HighTrollerTest extends BaseCardTest {

    @Test
    @DisplayName("An opponent's targeted spell costs {2} less and keeps its only legal target")
    void reducesTargetedSpellAndChoosesItsOnlyLegalTargetWithoutATrigger() {
        harness.addToBattlefield(player1, new HighTroller());
        var target = harness.addToBattlefieldAndReturn(player1, new AirElemental());

        harness.setHand(player2, List.of(new Plummet()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castInstant(player2, 0, target.getId());

        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Air Elemental");
        harness.assertNotOnBattlefield(player1, "Air Elemental");
    }

    @Test
    @DisplayName("A targeted activated ability of any player costs {2} less")
    void reducesTargetedActivatedAbilityForAnyPlayer() {
        harness.addToBattlefield(player1, new HighTroller());
        var enchanter = harness.addToBattlefieldAndReturn(player2, new ZuranEnchanter());
        enchanter.setSummoningSick(false);
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.activateAbility(player2, 0, null, player1.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A targeted spell affordable only with the reduction shows as playable")
    void targetedSpellAffordableOnlyWithReductionIsPlayable() {
        harness.addToBattlefield(player1, new HighTroller());
        harness.addToBattlefield(player2, new AirElemental());
        harness.setHand(player1, List.of(new Plummet()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).contains(0);
    }

    @Test
    @DisplayName("A spell without targets is not reduced")
    void doesNotReduceNonTargetedSpells() {
        harness.addToBattlefield(player1, new HighTroller());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Its controller's targeted spell costs {2} less too")
    void reducesItsControllersTargetedSpell() {
        harness.addToBattlefield(player1, new HighTroller());
        var target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new Plummet()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castInstant(player1, 0, target.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The reduction cannot pay the colored part of the cost")
    void cannotReduceTheColoredManaRequirement() {
        harness.addToBattlefield(player1, new HighTroller());
        var target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new Plummet()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A spell with several targets is reduced once and needs no randomizing trigger")
    void choosesMultipleTargetsWithoutCreatingARandomizationTrigger() {
        harness.addToBattlefield(player1, new HighTroller());
        harness.setHand(player1, List.of(new ChandrasPyrohelix()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castInstant(player1, 0, Map.of(player1.getId(), 1, player2.getId(), 1));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetIds()).hasSize(2).doesNotHaveDuplicates();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Losing all abilities removes the reduction")
    void doesNotReduceSpellCostsAfterLosingItsAbilities() {
        var troller = harness.addToBattlefieldAndReturn(player1, new HighTroller());
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, troller);
        var target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new Plummet()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Losing all abilities stops the random target choice")
    void doesNotRandomizeTargetsAfterLosingItsAbilities() {
        var troller = harness.addToBattlefieldAndReturn(player1, new HighTroller());
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, troller);
        var target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new Plummet()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castInstant(player1, 0, target.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Chooses the graveyard card a triggered ability targets at random")
    void choosesGraveyardCardTargetOfTriggeredAbilityAtRandom() {
        harness.addToBattlefield(player1, new HighTroller());
        Card announced = new GrizzlyBears();
        Card picked = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(announced, picked));
        gd.random = new GameRandom(1) {
            @Override
            public <T> T pick(List<T> candidates) {
                return candidates.getLast();
            }
        };

        putBattleOfHooverDamTriggerOnStack(announced);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetCardIds()).containsExactly(picked.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(picked.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(announced);
    }

    private void putBattleOfHooverDamTriggerOnStack(Card target) {
        harness.setHand(player1, List.of(new BattleOfHooverDam()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "NCR");
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
    }
}
