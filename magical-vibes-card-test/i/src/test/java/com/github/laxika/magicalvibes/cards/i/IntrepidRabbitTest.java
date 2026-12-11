package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.b.BloodstoneGoblin;
import com.github.laxika.magicalvibes.cards.b.BraveKinDuo;
import com.github.laxika.magicalvibes.cards.s.Savor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({IntrepidRabbit.class, BraveKinDuo.class, Savor.class, BloodstoneGoblin.class})
class IntrepidRabbitTest extends BaseCardTest {

    @Test
    @DisplayName("Paying its offspring cost doesn't kick the spell")
    void payingOffspringDoesNotKickTheSpell() {
        Permanent goblin = harness.addToBattlefieldAndReturn(player1, new BloodstoneGoblin());
        harness.setHand(player1, List.of(new IntrepidRabbit()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castKickedCreature(player1, 0);

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isKicked()).isTrue());
        assertThat(gqs.getEffectivePower(gd, goblin)).isEqualTo(2);
    }

    @Test
    void canBoostItselfAndBoostExpiresAtEndOfTurn() {
        harness.setHand(player1, List.of(new IntrepidRabbit()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        Permanent rabbit = findPermanent(player1, "Intrepid Rabbit");
        harness.handlePermanentChosen(player1, rabbit.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, rabbit)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, rabbit)).isEqualTo(3);
        harness.passUntil(TurnStep.UPKEEP);
        assertThat(gqs.getEffectivePower(gd, rabbit)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, rabbit)).isEqualTo(2);
    }

    @Test
    void offspringStillCreatesCopyWhenBoostTargetDies() {
        Permanent duo = harness.addToBattlefieldAndReturn(player1, new BraveKinDuo());
        harness.setHand(player1, List.of(new IntrepidRabbit()));
        harness.setHand(player2, List.of(new Savor()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castKickedCreature(player1, 0, duo.getId());
        harness.passBothPriorities();
        harness.castAndResolveInstant(player2, 0, duo.getId());
        harness.assertNotOnBattlefield(player1, "Brave-Kin Duo");
        harness.passBothPriorities();
        if (gd.interaction.isAwaitingInput()) {
            harness.handlePermanentChosen(player1, findPermanent(player1, "Intrepid Rabbit").getId());
            harness.passBothPriorities();
        }
        if (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }

        assertThat(findPermanents(player1, "Intrepid Rabbit"))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(1);
    }

    @Test
    void entersAndBoostsTargetCreatureYouControl() {
        Permanent duo = harness.addToBattlefieldAndReturn(player1, new BraveKinDuo());
        harness.setHand(player1, List.of(new IntrepidRabbit()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0, List.of(duo.getId()));
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, duo)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, duo)).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    void offspringCreatesOneOneTokenCopyWhenPaid() {
        Permanent duo = harness.addToBattlefieldAndReturn(player1, new BraveKinDuo());
        harness.setHand(player1, List.of(new IntrepidRabbit()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castKickedCreature(player1, 0, duo.getId());
        harness.passBothPriorities();
        // Offspring and the boost are separate abilities (CR 603.3): both resolve before the token copy's own
        // "when this enters" target is chosen.
        resolveAllTriggers();
        harness.handlePermanentChosen(player1, duo.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> tokens = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
        assertThat(tokens).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, tokens.getFirst())).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, tokens.getFirst())).isEqualTo(1);
        Permanent currentDuo = findPermanent(player1, "Brave-Kin Duo");
        assertThat(gqs.getEffectivePower(gd, currentDuo)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, currentDuo)).isEqualTo(3);
    }
}
