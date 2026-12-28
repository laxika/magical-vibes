package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.a.AjaniUnyielding;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.a.AetherChaser;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HeartOfKiran.class, AjaniUnyielding.class, AetherChaser.class, Ornithopter.class})
class HeartOfKiranTest extends BaseCardTest {

    @Test
    void crewsByTappingCreaturesWithTotalPowerAtLeastThree() {
        Permanent heart = addReadyHeart(player1);
        Permanent firstCreature = addCreatureReady(player1, new AetherChaser());
        Permanent secondCreature = addCreatureReady(player1, new AetherChaser());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, heart)).isTrue();
        assertThat(firstCreature.isTapped()).isTrue();
        assertThat(secondCreature.isTapped()).isTrue();
    }

    @Test
    void mayRemoveLoyaltyCounterFromAPlaneswalkerInsteadOfPayingCrew() {
        Permanent heart = addReadyHeart(player1);
        Permanent planeswalker = addPlaneswalker(player1, 3);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, heart)).isTrue();
        assertThat(planeswalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
        assertThat(planeswalker.isTapped()).isFalse();
    }

    @Test
    void alternatePaymentCannotRemoveALoyaltyCounterFromANonPlaneswalker() {
        addReadyHeart(player1);
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        artifact.setCounterCount(CounterType.LOYALTY, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No permanent you control has a counter to remove");
    }

    @Test
    void cannotCrewWithInsufficientPower() {
        Permanent heart = addReadyHeart(player1);
        Permanent creature = addCreatureReady(player1, new AetherChaser());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough creature power");

        assertThat(creature.isTapped()).isFalse();
        assertThat(gqs.isCreature(gd, heart)).isFalse();
    }

    @Test
    void summoningSickCreaturesCanPayCrewCost() {
        Permanent heart = addReadyHeart(player1);
        Permanent first = harness.addToBattlefieldAndReturn(player1, new AetherChaser());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new AetherChaser());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(first.isTapped()).isTrue();
        assertThat(second.isTapped()).isTrue();
        assertThat(gqs.isCreature(gd, heart)).isFalse();

        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, heart)).isTrue();
    }

    @Test
    void cannotUseOpponentsPlaneswalkerForAlternatePayment() {
        addReadyHeart(player1);
        Permanent planeswalker = addPlaneswalker(player2, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No permanent you control has a counter to remove");

        assertThat(planeswalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    @Test
    void canRemoveLastLoyaltyCounterAndStillResolveCrew() {
        Permanent heart = addReadyHeart(player1);
        Permanent planeswalker = addPlaneswalker(player1, 1);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, heart)).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(planeswalker);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(planeswalker.getCard());
    }

    @Test
    void canPayWithLoyaltyRepeatedlyWithoutTappingPlaneswalker() {
        Permanent heart = addReadyHeart(player1);
        Permanent planeswalker = addPlaneswalker(player1, 3);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, heart)).isTrue();
        assertThat(planeswalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        assertThat(planeswalker.isTapped()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void animationExpiresAtEndOfTurnForEitherPayment(int abilityIndex) {
        Permanent heart = addReadyHeart(player1);
        if (abilityIndex == 0) {
            addCreatureReady(player1, new AetherChaser());
            addCreatureReady(player1, new AetherChaser());
        } else {
            addPlaneswalker(player1, 3);
        }

        harness.activateAbility(player1, 0, abilityIndex, null, null);
        harness.passBothPriorities();
        assertThat(gqs.isCreature(gd, heart)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, heart)).isFalse();
    }

    @Test
    void loyaltyIsPaidBeforeAnimationResolvesDuringOpponentsTurn() {
        Permanent heart = addReadyHeart(player1);
        Permanent planeswalker = addPlaneswalker(player1, 3);
        planeswalker.tap();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(planeswalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
        assertThat(gqs.isCreature(gd, heart)).isFalse();

        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, heart)).isTrue();
        assertThat(planeswalker.isTapped()).isTrue();
    }

    private Permanent addReadyHeart(Player player) {
        Permanent heart = harness.addToBattlefieldAndReturn(player, new HeartOfKiran());
        heart.setSummoningSick(false);
        return heart;
    }

    private Permanent addPlaneswalker(Player player, int loyalty) {
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player, new AjaniUnyielding());
        planeswalker.setSummoningSick(false);
        planeswalker.setCounterCount(CounterType.LOYALTY, loyalty);
        return planeswalker;
    }

    @Test
    @DisplayName("As a commander it is cast from the command zone with tax, deals commander damage once crewed, and may go back")
    void worksAsACommander() {
        HeartOfKiran heart = new HeartOfKiran();
        heart.setOwnerId(player1.getId());
        heart.freeze();
        gd.format = DeckFormat.COMMANDER;
        gd.makeCommander(player1.getId(), heart);
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(heart)));
        castCommander(heart, 2);

        Permanent permanent = findPermanent(player1, "Heart of Kiran");
        assertThat(gd.isCommander(permanent)).isTrue();
        assertThat(gqs.isCreature(gd, permanent)).isFalse();
        addCreatureReady(player1, new AetherChaser());
        addCreatureReady(player1, new AetherChaser());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        permanent.setSummoningSick(false);
        permanent.setAttacking(true);
        gd.playerLifeTotals.put(player2.getId(), 40);
        harness.resolveCombatDamage();
        assertThat(gd.commanderDamageReceived.get(player2.getId())).containsEntry(heart.getId(), 4);

        harness.inMutationScope(() -> harness.departures().toGraveyard(gd, permanent));
        harness.runStateBasedActions();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.playerCommandZones.get(player1.getId())).containsExactly(heart);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();

        assertThatThrownBy(() -> castCommander(heart, 2)).isInstanceOf(IllegalStateException.class);
        castCommander(heart, 2);
        harness.assertOnBattlefield(player1, "Heart of Kiran");
        assertThat(gd.commanderTaxByCardId).containsEntry(heart.getId(), 4);
    }

    private void castCommander(HeartOfKiran heart, int mana) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, mana);
        gs.castCommander(gd, player1, heart.getId(), () -> gs.playCard(gd, player1, CastRequest.forCard(0).build()));
        harness.passBothPriorities();
    }
}
