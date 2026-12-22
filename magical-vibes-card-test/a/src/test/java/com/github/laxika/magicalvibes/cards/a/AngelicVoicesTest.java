package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BronzeHorse;
import com.github.laxika.magicalvibes.cards.h.HeavensGate;
import com.github.laxika.magicalvibes.cards.k.KeepersOfTheFaith;
import com.github.laxika.magicalvibes.cards.k.KoboldsOfKherKeep;
import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.cards.u.Urborg;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AngelicVoices.class, KeepersOfTheFaith.class, BronzeHorse.class,
        KoboldsOfKherKeep.class, Urborg.class, Opalescence.class, AyeshaTanaka.class,
        AshnodsTransmogrant.class, HeavensGate.class})
class AngelicVoicesTest extends BaseCardTest {

    @Test
    @DisplayName("Boosts own white and artifact creatures when the condition is met")
    void boostsOwnWhiteAndArtifactCreatures() {
        harness.addToBattlefield(player1, new AngelicVoices());
        Permanent keepers = harness.addToBattlefieldAndReturn(player1, new KeepersOfTheFaith());
        Permanent bronzeHorse = harness.addToBattlefieldAndReturn(player1, new BronzeHorse());

        assertThat(gqs.getEffectivePower(gd, keepers)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, keepers)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, bronzeHorse)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, bronzeHorse)).isEqualTo(5);
    }

    @Test
    @DisplayName("Does not boost own creatures while controlling a nonartifact nonwhite creature")
    void conditionTurnsOffForNonartifactNonwhiteCreature() {
        harness.addToBattlefield(player1, new AngelicVoices());
        Permanent keepers = harness.addToBattlefieldAndReturn(player1, new KeepersOfTheFaith());
        Permanent bronzeHorse = harness.addToBattlefieldAndReturn(player1, new BronzeHorse());
        Permanent kobolds = harness.addToBattlefieldAndReturn(player1, new KoboldsOfKherKeep());

        assertThat(gqs.getEffectivePower(gd, keepers)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, keepers)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, bronzeHorse)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, bronzeHorse)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, kobolds)).isEqualTo(0);
        assertThat(gqs.getEffectiveToughness(gd, kobolds)).isEqualTo(1);
    }

    @Test
    @DisplayName("Does not boost creatures controlled by an opponent")
    void doesNotBoostOpponentCreatures() {
        harness.addToBattlefield(player1, new AngelicVoices());
        Permanent keepers = harness.addToBattlefieldAndReturn(player1, new KeepersOfTheFaith());
        Permanent opponentKobolds = harness.addToBattlefieldAndReturn(player2, new KoboldsOfKherKeep());

        assertThat(gqs.getEffectivePower(gd, keepers)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, keepers)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, opponentKobolds)).isEqualTo(0);
        assertThat(gqs.getEffectiveToughness(gd, opponentKobolds)).isEqualTo(1);
    }

    @Test
    @DisplayName("A nonartifact nonwhite noncreature does not turn off the boost")
    void conditionIgnoresNoncreaturePermanents() {
        harness.addToBattlefield(player1, new AngelicVoices());
        Permanent keepers = harness.addToBattlefieldAndReturn(player1, new KeepersOfTheFaith());
        Permanent bronzeHorse = harness.addToBattlefieldAndReturn(player1, new BronzeHorse());
        harness.addToBattlefield(player1, new Urborg());

        assertThat(gqs.getEffectivePower(gd, keepers)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, keepers)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, bronzeHorse)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, bronzeHorse)).isEqualTo(5);
    }

    @Test
    @DisplayName("Boosts itself when Opalescence makes it a creature")
    void boostsItselfWhenItBecomesACreature() {
        harness.addToBattlefield(player1, new Opalescence());
        Permanent voices = harness.addToBattlefieldAndReturn(player1, new AngelicVoices());

        assertThat(gqs.isCreature(gd, voices)).isTrue();
        assertThat(gqs.getEffectivePower(gd, voices)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, voices)).isEqualTo(5);
    }

    @Test
    @DisplayName("A multicolored white creature receives the boost and does not disable it")
    void boostsMulticoloredWhiteCreature() {
        harness.addToBattlefield(player1, new AngelicVoices());
        Permanent ayesha = harness.addToBattlefieldAndReturn(player1, new AyeshaTanaka());

        assertThat(gqs.getEffectivePower(gd, ayesha)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, ayesha)).isEqualTo(3);
    }

    @Test
    @DisplayName("A red creature that becomes an artifact receives the boost and stops disabling it")
    void redCreatureBecomingArtifactRestoresBoost() {
        harness.addToBattlefield(player1, new AshnodsTransmogrant());
        harness.addToBattlefield(player1, new AngelicVoices());
        Permanent keepers = harness.addToBattlefieldAndReturn(player1, new KeepersOfTheFaith());
        Permanent kobolds = harness.addToBattlefieldAndReturn(player1, new KoboldsOfKherKeep());

        assertThat(gqs.getEffectivePower(gd, keepers)).isEqualTo(2);

        harness.activateAbility(player1, 0, null, kobolds.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, keepers)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, keepers)).isEqualTo(4);
        // 0/1 with a +1/+1 counter and the boost.
        assertThat(gqs.getEffectivePower(gd, kobolds)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, kobolds)).isEqualTo(3);
    }

    @Test
    @DisplayName("A red creature made white enables the boost only until the color change ends")
    void redCreatureBecomingWhiteRestoresBoostUntilEndOfTurn() {
        harness.addToBattlefield(player1, new AngelicVoices());
        Permanent keepers = harness.addToBattlefieldAndReturn(player1, new KeepersOfTheFaith());
        Permanent kobolds = harness.addToBattlefieldAndReturn(player1, new KoboldsOfKherKeep());
        harness.setHand(player1, List.of(new HeavensGate()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThat(gqs.getEffectivePower(gd, keepers)).isEqualTo(2);

        harness.castAndResolveInstant(player1, 0, List.of(kobolds.getId()));

        assertThat(gqs.getEffectivePower(gd, keepers)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, keepers)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, kobolds)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, kobolds)).isEqualTo(2);

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, keepers)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, keepers)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, kobolds)).isEqualTo(0);
        assertThat(gqs.getEffectiveToughness(gd, kobolds)).isEqualTo(1);
    }

    @Test
    @DisplayName("The boost turns off and back on as a disqualifying creature enters and leaves")
    void conditionUpdatesWithBattlefieldChanges() {
        harness.addToBattlefield(player1, new AngelicVoices());
        Permanent keepers = harness.addToBattlefieldAndReturn(player1, new KeepersOfTheFaith());

        assertThat(gqs.getEffectivePower(gd, keepers)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, keepers)).isEqualTo(4);

        Permanent kobolds = harness.addToBattlefieldAndReturn(player1, new KoboldsOfKherKeep());

        assertThat(gqs.getEffectivePower(gd, keepers)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, keepers)).isEqualTo(3);

        gd.playerBattlefields.get(player1.getId()).remove(kobolds);

        assertThat(gqs.getEffectivePower(gd, keepers)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, keepers)).isEqualTo(4);
    }
}
