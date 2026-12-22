package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArgivianAvenger.class})
class ArgivianAvengerTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving gives -1/-1 and grants chosen flying until end of turn")
    void resolvingGrantsMinusAndFlying() {
        Permanent avenger = addAvengerReady();
        int power = gqs.getEffectivePower(gd, avenger);
        int toughness = gqs.getEffectiveToughness(gd, avenger);

        activateAvenger();
        harness.passBothPriorities();
        harness.handleListChoice(player1, "FLYING");

        assertThat(gqs.getEffectivePower(gd, avenger)).isEqualTo(power - 1);
        assertThat(gqs.getEffectiveToughness(gd, avenger)).isEqualTo(toughness - 1);
        assertThat(gqs.hasKeyword(gd, avenger, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Can choose vigilance, deathtouch, or haste")
    void canChooseOtherKeywords() {
        assertChosenKeyword(Keyword.VIGILANCE);
        assertChosenKeyword(Keyword.DEATHTOUCH);
        assertChosenKeyword(Keyword.HASTE);
    }

    @Test
    @DisplayName("The -1/-1 and granted keyword wear off at end of turn")
    void wearsOffAtEndOfTurn() {
        Permanent avenger = addAvengerReady();
        int power = gqs.getEffectivePower(gd, avenger);

        activateAvenger();
        harness.passBothPriorities();
        harness.handleListChoice(player1, "HASTE");

        assertThat(gqs.getEffectivePower(gd, avenger)).isEqualTo(power - 1);
        assertThat(gqs.hasKeyword(gd, avenger, Keyword.HASTE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, avenger)).isEqualTo(power);
        assertThat(gqs.hasKeyword(gd, avenger, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Repeated activations accumulate penalties and can grant the same keyword again")
    void repeatedActivationsAccumulate() {
        Permanent avenger = addAvengerReady();
        int power = gqs.getEffectivePower(gd, avenger);
        int toughness = gqs.getEffectiveToughness(gd, avenger);

        for (Keyword keyword : new Keyword[]{Keyword.FLYING, Keyword.DEATHTOUCH, Keyword.FLYING}) {
            activateAvenger();
            harness.passBothPriorities();
            harness.handleListChoice(player1, keyword.name());
        }

        assertThat(gqs.getEffectivePower(gd, avenger)).isEqualTo(power - 3);
        assertThat(gqs.getEffectiveToughness(gd, avenger)).isEqualTo(toughness - 3);
        assertThat(gqs.hasKeyword(gd, avenger, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, avenger, Keyword.DEATHTOUCH)).isTrue();
        assertThat(gqs.hasKeyword(gd, avenger, Keyword.VIGILANCE)).isFalse();
        assertThat(gqs.hasKeyword(gd, avenger, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("The ability can be activated while tapped and summoning sick")
    void activatesWhileTappedAndSummoningSick() {
        Permanent avenger = harness.addToBattlefieldAndReturn(player1, new ArgivianAvenger());
        avenger.setSummoningSick(true);
        avenger.tap();
        int toughness = gqs.getEffectiveToughness(gd, avenger);

        activateAvenger();
        harness.passBothPriorities();
        harness.handleListChoice(player1, "VIGILANCE");

        assertThat(gqs.getEffectiveToughness(gd, avenger)).isEqualTo(toughness - 1);
        assertThat(gqs.hasKeyword(gd, avenger, Keyword.VIGILANCE)).isTrue();
        assertThat(avenger.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A fifth activation puts the Avenger into the graveyard for zero toughness")
    void repeatedActivationsCanKillAvenger() {
        addAvengerReady();

        for (int activation = 0; activation < 5; activation++) {
            activateAvenger();
            harness.passBothPriorities();
            harness.handleListChoice(player1, "FLYING");
        }

        harness.assertNotOnBattlefield(player1, "Argivian Avenger");
        harness.assertInGraveyard(player1, "Argivian Avenger");
    }

    @Test
    @DisplayName("A keyword the ability doesn't list can't be chosen")
    void rejectsUnlistedKeyword() {
        Permanent avenger = addAvengerReady();

        activateAvenger();
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleListChoice(player1, "TRAMPLE"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(gqs.hasKeyword(gd, avenger, Keyword.TRAMPLE)).isFalse();

        harness.handleListChoice(player1, "DEATHTOUCH");
        assertThat(gqs.hasKeyword(gd, avenger, Keyword.DEATHTOUCH)).isTrue();
    }

    @Test
    @DisplayName("Only the Avenger whose ability was activated is affected")
    void affectsOnlyItsSource() {
        Permanent other = addAvengerReady();
        Permanent activated = addAvengerReady();
        int toughness = gqs.getEffectiveToughness(gd, other);

        activateAvenger(1);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "FLYING");

        assertThat(gqs.getEffectiveToughness(gd, activated)).isEqualTo(toughness - 1);
        assertThat(gqs.hasKeyword(gd, activated, Keyword.FLYING)).isTrue();
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(toughness);
        assertThat(gqs.hasKeyword(gd, other, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("The ability does nothing if the Avenger left the battlefield before it resolves")
    void doesNothingWhenSourceLeft() {
        Permanent other = addAvengerReady();
        Permanent activated = addAvengerReady();
        int toughness = gqs.getEffectiveToughness(gd, other);

        activateAvenger(1);
        gd.playerBattlefields.get(player1.getId()).remove(activated);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(toughness);
    }

    private void assertChosenKeyword(Keyword keyword) {
        Permanent avenger = addAvengerReady();
        int permanentIndex = gd.playerBattlefields.get(player1.getId()).size() - 1;

        activateAvenger(permanentIndex);
        harness.passBothPriorities();
        harness.handleListChoice(player1, keyword.name());

        assertThat(gqs.hasKeyword(gd, avenger, keyword)).isTrue();
    }

    private Permanent addAvengerReady() {
        return addCreatureReady(player1, new ArgivianAvenger());
    }

    private void activateAvenger() {
        activateAvenger(0);
    }

    private void activateAvenger(int permanentIndex) {
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, permanentIndex, 0, null, null);
    }
}
