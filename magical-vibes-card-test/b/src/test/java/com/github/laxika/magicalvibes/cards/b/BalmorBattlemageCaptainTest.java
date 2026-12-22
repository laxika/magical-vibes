package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BalmorBattlemageCaptain.class, Divination.class, GrizzlyBears.class, Shock.class})
class BalmorBattlemageCaptainTest extends BaseCardTest {

    @Test
    @DisplayName("Casting an instant boosts your creatures and grants them trample")
    void instantBoostsOwnCreaturesAndGrantsTrample() {
        Permanent balmor = harness.addToBattlefieldAndReturn(player1, new BalmorBattlemageCaptain());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gqs.getEffectivePower(gd, balmor)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, ownCreature)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, opponentCreature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, balmor, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.TRAMPLE)).isFalse();

        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(TurnStep.CLEANUP);

        assertThat(gqs.getEffectivePower(gd, balmor)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, ownCreature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, balmor, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Casting a sorcery triggers Balmor's ability")
    void sorceryTriggersAbility() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new BalmorBattlemageCaptain());
        harness.setHand(player1, List.of(new Divination()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gqs.getEffectivePower(gd, ownCreature)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Casting a creature does not trigger Balmor's ability")
    void creatureDoesNotTriggerAbility() {
        Permanent balmor = harness.addToBattlefieldAndReturn(player1, new BalmorBattlemageCaptain());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, balmor)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, balmor, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("An opponent's instant does not trigger Balmor")
    void opponentInstantDoesNotTriggerAbility() {
        Permanent balmor = harness.addToBattlefieldAndReturn(player1, new BalmorBattlemageCaptain());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, player1.getId());

        assertThat(gqs.getEffectivePower(gd, balmor)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, balmor, Keyword.TRAMPLE)).isFalse();
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Each instant cast adds another power boost without increasing toughness")
    void repeatedCastsStackPowerBoosts() {
        Permanent balmor = harness.addToBattlefieldAndReturn(player1, new BalmorBattlemageCaptain());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gqs.getEffectivePower(gd, balmor)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, balmor)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Creatures entering before the trigger resolves receive the boost")
    void creatureEnteringBeforeResolutionIsBoosted() {
        harness.addToBattlefield(player1, new BalmorBattlemageCaptain());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Creatures entering after the trigger resolves receive neither boost nor trample")
    void creatureEnteringAfterResolutionIsNotBoosted() {
        harness.addToBattlefield(player1, new BalmorBattlemageCaptain());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Balmor's ability resolves before the spell that caused it to trigger")
    void abilityResolvesBeforeSpell() {
        Permanent balmor = harness.addToBattlefieldAndReturn(player1, new BalmorBattlemageCaptain());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, balmor)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, balmor, Keyword.TRAMPLE)).isTrue();
        assertThat(gd.stack).hasSize(1);
        harness.assertLife(player2, 20);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player2, 18);
    }

    @Test
    @CardUsed(Cancel.class)
    @DisplayName("Balmor's ability still resolves when the spell that triggered it is countered")
    void abilityResolvesAfterSpellIsCountered() {
        Permanent balmor = harness.addToBattlefieldAndReturn(player1, new BalmorBattlemageCaptain());
        Shock shock = new Shock();
        harness.setHand(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, shock.getId());

        harness.assertInGraveyard(player1, "Shock");
        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, balmor)).isEqualTo(1);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, balmor)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, balmor, Keyword.TRAMPLE)).isTrue();
        harness.assertLife(player2, 20);
    }

    @Test
    @CardUsed(Unsummon.class)
    @DisplayName("Your other creatures still get the bonus when Balmor leaves before the ability resolves")
    void abilityResolvesAfterBalmorLeaves() {
        Permanent balmor = harness.addToBattlefieldAndReturn(player1, new BalmorBattlemageCaptain());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, balmor.getId());

        harness.assertInHand(player1, "Balmor, Battlemage Captain");
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);

        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isTrue();
    }
}
