package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.w.WalkingCorpse;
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

@CardUsed({AngelOfTheDawn.class, WalkingCorpse.class, Murder.class})
class AngelOfTheDawnTest extends BaseCardTest {

    private void castAngel() {
        harness.castFromHand(player1, new AngelOfTheDawn(), "{4}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("The ability still benefits your other creatures if Angel of the Dawn is destroyed in response")
    void resolvesAfterAngelIsDestroyed() {
        Permanent corpse = harness.addToBattlefieldAndReturn(player1, new WalkingCorpse());
        harness.castFromHand(player1, new AngelOfTheDawn(), "{4}{W}");
        harness.passBothPriorities();

        Permanent angel = findPermanent(player1, "Angel of the Dawn");
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player1, 0, angel.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(corpse);
        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, corpse)).isEqualTo(2);

        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, corpse)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, corpse)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, corpse, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("Entering boosts and grants vigilance to creatures you control, including itself")
    void boostsAndGrantsVigilance() {
        harness.addToBattlefield(player1, new WalkingCorpse());

        castAngel();

        Permanent corpse = findPermanent(player1, "Walking Corpse");
        assertThat(gqs.getEffectivePower(gd, corpse)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, corpse)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, corpse, Keyword.VIGILANCE)).isTrue();

        Permanent angel = findPermanent(player1, "Angel of the Dawn");
        assertThat(gqs.getEffectivePower(gd, angel)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, angel)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, angel, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("Does not affect opponent's creatures")
    void doesNotAffectOpponentCreatures() {
        harness.addToBattlefield(player2, new WalkingCorpse());

        castAngel();

        Permanent corpse = findPermanent(player2, "Walking Corpse");
        assertThat(gqs.getEffectivePower(gd, corpse)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, corpse, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Boost and vigilance wear off at end of turn")
    void wearsOffAtEndOfTurn() {
        harness.addToBattlefield(player1, new WalkingCorpse());

        castAngel();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        Permanent corpse = findPermanent(player1, "Walking Corpse");
        assertThat(gqs.getEffectivePower(gd, corpse)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, corpse, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Creatures entering after the trigger resolves receive neither benefit")
    void doesNotAffectCreaturesEnteringLater() {
        castAngel();

        harness.addToBattlefield(player1, new WalkingCorpse());

        Permanent corpse = findPermanent(player1, "Walking Corpse");
        assertThat(gqs.getEffectivePower(gd, corpse)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, corpse)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, corpse, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("The entering ability waits for resolution before granting its benefits")
    void benefitsBeginWhenTriggerResolves() {
        harness.castFromHand(player1, new AngelOfTheDawn(), "{4}{W}");
        harness.passBothPriorities();

        Permanent angel = findPermanent(player1, "Angel of the Dawn");
        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, angel)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, angel)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, angel, Keyword.VIGILANCE)).isFalse();

        harness.addToBattlefield(player1, new WalkingCorpse());
        harness.passBothPriorities();

        Permanent corpse = findPermanent(player1, "Walking Corpse");
        assertThat(gqs.getEffectivePower(gd, corpse)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, corpse)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, corpse, Keyword.VIGILANCE)).isTrue();
    }
}
