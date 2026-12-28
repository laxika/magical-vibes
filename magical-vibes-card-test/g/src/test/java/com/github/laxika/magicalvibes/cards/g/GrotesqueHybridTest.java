package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.s.SpiritFlare;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GrotesqueHybrid.class, Gurzigost.class, SpiritFlare.class})
class GrotesqueHybridTest extends BaseCardTest {

    @Test
    @DisplayName("Combat damage destroys the damaged creature despite a regeneration shield")
    void combatDamageDestroysWithoutRegeneration() {
        addCreatureReady(player1, new GrotesqueHybrid());
        Permanent gurzigost = addCreatureReady(player2, new Gurzigost());
        WaitingEffects.addRegenerationShields(gd, gurzigost.getId(), 1);

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(gurzigost);
    }

    @Test
    @DisplayName("The trigger does not fire for noncombat damage")
    void noncombatDamageDoesNotDestroy() {
        Permanent hybrid = addCreatureReady(player1, new GrotesqueHybrid());
        Permanent gurzigost = addCreatureReady(player2, new Gurzigost());
        gurzigost.setAttacking(true);
        harness.setHand(player1, List.of(new SpiritFlare()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveInstant(player1, 0, List.of(hybrid.getId(), gurzigost.getId()));
        resolveAllTriggers();

        assertThat(gurzigost.getMarkedDamage()).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(gurzigost);
    }

    @Test
    @DisplayName("Another creature's combat damage does not trigger the Hybrid's destruction ability")
    void otherCreatureCombatDamageDoesNotDestroy() {
        addCreatureReady(player1, new GrotesqueHybrid());
        addCreatureReady(player1, new Gurzigost());
        Permanent blocker = addCreatureReady(player2, new Gurzigost());

        declareAttackersAndPrepareBlockers(List.of(1));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(blocker.getMarkedDamage()).isEqualTo(6);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(blocker);
    }

    @Test
    @DisplayName("Protection gained after blocking prevents green combat damage while the destruction trigger still resolves")
    void protectionPreventsGreenCombatDamage() {
        Permanent hybrid = addCreatureReady(player1, new GrotesqueHybrid());
        Permanent blocker = addCreatureReady(player2, new Gurzigost());
        harness.setHand(player1, List.of(new SpiritFlare()));

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(hybrid);
        assertThat(hybrid.getMarkedDamage()).isZero();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(blocker);
    }

    @Test
    @DisplayName("Discarding a card grants flying and protection from green and white until end of turn")
    void discardGrantsFlyingAndProtection() {
        Permanent hybrid = addCreatureReady(player1, new GrotesqueHybrid());
        Card discarded = new SpiritFlare();
        harness.setHand(player1, List.of(discarded));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(PermanentGrants.keywordsOf(gd, hybrid)).contains(Keyword.FLYING);
        assertThat(PermanentGrants.protectionColorsOf(gd, hybrid))
                .containsExactlyInAnyOrder(CardColor.GREEN, CardColor.WHITE);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        assertThat(PermanentGrants.keywordsOf(gd, hybrid)).doesNotContain(Keyword.FLYING);
        assertThat(PermanentGrants.protectionColorsOf(gd, hybrid)).isEmpty();
    }
}
