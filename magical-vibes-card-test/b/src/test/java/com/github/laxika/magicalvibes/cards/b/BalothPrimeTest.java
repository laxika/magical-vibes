package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.p.PathrazerOfUlamog;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BalothPrime.class, Forest.class, PathrazerOfUlamog.class})
class BalothPrimeTest extends BaseCardTest {

    @Test
    @DisplayName("Baloth Prime enters tapped with six stun counters")
    void entersTappedWithStunCounters() {
        harness.setHand(player1, List.of(new BalothPrime()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent baloth = findPermanent(player1, "Baloth Prime");
        assertThat(baloth.isTapped()).isTrue();
        assertThat(baloth.getCounterCount(CounterType.STUN)).isEqualTo(6);
    }

    @Test
    @DisplayName("Sacrificing a land creates a tapped Beast, untaps Baloth Prime, and gains life")
    void sacrificingLandCreatesBeastUntapsAndGainsLife() {
        Permanent baloth = addCreatureReady(player1, new BalothPrime());
        baloth.tap();
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.setLife(player1, 10);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(baloth),
                0, null, null);
        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(12);
        harness.assertInGraveyard(player1, "Forest");
        assertThat(baloth.isTapped()).isFalse();

        Permanent beast = findPermanent(player1, "Beast");
        assertThat(beast.getCard().isToken()).isTrue();
        assertThat(beast.isTapped()).isTrue();
        assertThat(beast.getCard().getColors()).containsExactly(CardColor.GREEN);
        assertThat(beast.getCard().getSubtypes()).containsExactly(CardSubtype.BEAST);
        assertThat(gqs.getEffectivePower(gd, beast)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, beast)).isEqualTo(4);
    }

    @Test
    @DisplayName("The trigger resolves before the life gain and removes one stun counter instead of untapping")
    void triggerRemovesStunCounterInsteadOfUntapping() {
        Permanent baloth = harness.enterBattlefieldAndReturn(player1, new BalothPrime());
        harness.addToBattlefield(player1, new Forest());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.setLife(player1, 10);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(baloth),
                0, null, null);
        harness.assertInGraveyard(player1, "Forest");
        assertThat(baloth.getCounterCount(CounterType.STUN)).isEqualTo(6);

        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Beast")).hasSize(1);
        assertThat(baloth.isTapped()).isTrue();
        assertThat(baloth.getCounterCount(CounterType.STUN)).isEqualTo(5);
        assertThat(gd.getLife(player1.getId())).isEqualTo(10);

        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(12);
        assertThat(findPermanents(player1, "Beast")).hasSize(1);
    }

    @Test
    @DisplayName("Triggers for each land sacrificed at the same time as Baloth Prime")
    void triggersForEachLandSacrificedSimultaneously() {
        addCreatureReady(player1, new PathrazerOfUlamog());
        harness.addToBattlefield(player2, new BalothPrime());
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Forest());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Baloth Prime");
        assertThat(findPermanents(player2, "Forest")).isEmpty();
        assertThat(findPermanents(player2, "Beast")).hasSize(2)
                .allSatisfy(beast -> assertThat(beast.isTapped()).isTrue());
        assertThat(findPermanents(player1, "Beast")).isEmpty();
    }

    @Test
    @DisplayName("Does not trigger when an opponent sacrifices a land")
    void doesNotTriggerForOpponentsSacrifice() {
        Permanent sacrificer = addCreatureReady(player1, new BalothPrime());
        harness.addToBattlefield(player1, new Forest());
        Permanent watcher = addCreatureReady(player2, new BalothPrime());
        watcher.tap();
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(sacrificer),
                0, null, null);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Beast")).hasSize(1);
        assertThat(findPermanents(player2, "Beast")).isEmpty();
        assertThat(watcher.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Does not trigger when its controller sacrifices only nonland permanents")
    void doesNotTriggerForNonlandSacrifice() {
        addCreatureReady(player1, new PathrazerOfUlamog());
        harness.addToBattlefield(player2, new BalothPrime());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Baloth Prime");
        assertThat(findPermanents(player2, "Beast")).isEmpty();
    }
}
