package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CarrionFeeder;
import com.github.laxika.magicalvibes.cards.c.CybermanPatrol;
import com.github.laxika.magicalvibes.cards.e.EncroachingMycosynth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HowlingMine;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CopyControllerCastSpellEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AshadTheLoneCyberman.class, AcesBaseballBat.class, CarrionFeeder.class, CybermanPatrol.class,
        EncroachingMycosynth.class, GrizzlyBears.class, HowlingMine.class, MarchOfTheMachines.class, MindStone.class})
class AshadTheLoneCybermanTest extends BaseCardTest {

    @Test
    @DisplayName("The first nonlegendary artifact spell each turn gets casualty 2")
    void firstNonlegendaryArtifactSpellGetsCasualtyTwo() {
        Permanent ashad = harness.addToBattlefieldAndReturn(player1, new AshadTheLoneCyberman());
        Permanent fodder = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new HowlingMine()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castWithCasualty(player1, 0, null, List.of(fodder.getId()));
        assertThat(gd.stack).anyMatch(entry -> entry.getEffectsToResolve().stream()
                .anyMatch(CopyControllerCastSpellEffect.class::isInstance));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Howling Mine"))
                .hasSize(2);
        assertThat(ashad.getCounters()).containsEntry(com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE, 1);
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getId().equals(fodder.getId()));
    }

    @Test
    @DisplayName("Only the first matching artifact spell each turn gets casualty")
    void onlyFirstMatchingArtifactSpellGetsCasualty() {
        harness.addToBattlefield(player1, new AshadTheLoneCyberman());
        Permanent firstFodder = addCreatureReady(player1, new GrizzlyBears());
        Permanent secondFodder = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new HowlingMine(), new HowlingMine()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castWithCasualty(player1, 0, null, List.of(firstFodder.getId()));
        resolveAllTriggers();

        assertThatThrownBy(() -> harness.castWithCasualty(player1, 0, null, List.of(secondFodder.getId())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("The spell has no cost CASUALTY 0 to pay");
    }

    @Test
    @DisplayName("Nonartifact spells do not use Ashad's casualty allowance")
    void nonartifactSpellDoesNotUseCasualtyAllowance() {
        harness.addToBattlefield(player1, new AshadTheLoneCyberman());
        Permanent fodder = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears(), new HowlingMine()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        harness.castWithCasualty(player1, 0, null, List.of(fodder.getId()));
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getId().equals(fodder.getId()));
    }

    @Test
    @DisplayName("Declining casualty still consumes the first artifact spell allowance")
    void decliningCasualtyConsumesAllowance() {
        Permanent ashad = harness.addToBattlefieldAndReturn(player1, new AshadTheLoneCyberman());
        Permanent fodder = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new HowlingMine(), new HowlingMine()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        assertThat(ashad.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThatThrownBy(() -> harness.castWithCasualty(player1, 0, null, List.of(fodder.getId())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("The spell has no cost CASUALTY 0 to pay");
    }

    @Test
    @DisplayName("An artifact cast before Ashad enters still consumes the allowance")
    void earlierArtifactCastPreventsCasualty() {
        harness.setHand(player1, List.of(new HowlingMine(), new HowlingMine()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        harness.addToBattlefield(player1, new AshadTheLoneCyberman());
        Permanent fodder = addCreatureReady(player1, new GrizzlyBears());

        assertThatThrownBy(() -> harness.castWithCasualty(player1, 0, null, List.of(fodder.getId())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("The spell has no cost CASUALTY 0 to pay");
    }

    @Test
    @DisplayName("Legendary artifact spells do not receive casualty")
    void legendaryArtifactDoesNotReceiveCasualty() {
        harness.addToBattlefield(player1, new AshadTheLoneCyberman());
        Permanent fodder = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AshadTheLoneCyberman()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castWithCasualty(player1, 0, null, List.of(fodder.getId())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("The spell has no cost CASUALTY 0 to pay");
    }

    @Test
    @DisplayName("Sacrificing Ashad removes granted casualty before its cast trigger can trigger")
    void sacrificingAshadDoesNotCopySpell() {
        Permanent ashad = harness.addToBattlefieldAndReturn(player1, new AshadTheLoneCyberman());
        harness.setHand(player1, List.of(new HowlingMine()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castWithCasualty(player1, 0, null, List.of(ashad.getId()));
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Ashad, the Lone Cyberman");
        harness.assertNotOnBattlefield(player1, "Ashad, the Lone Cyberman");
        assertThat(findPermanents(player1, "Howling Mine"))
                .hasSize(1);
    }

    @Test
    @DisplayName("Sacrificing an animated artifact creature puts a counter on Ashad")
    void sacrificingAnimatedArtifactTriggersCounter() {
        Permanent ashad = harness.addToBattlefieldAndReturn(player1, new AshadTheLoneCyberman());
        harness.addToBattlefield(player1, new MarchOfTheMachines());
        Permanent fodder = harness.addToBattlefieldAndReturn(player1, new HowlingMine());
        harness.setHand(player1, List.of(new HowlingMine()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castWithCasualty(player1, 0, null, List.of(fodder.getId()));
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Howling Mine");
        assertThat(ashad.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Casualty 2 can't be paid with a creature with power 1")
    void casualtyRequiresPowerTwo() {
        harness.addToBattlefield(player1, new AshadTheLoneCyberman());
        Permanent fodder = addCreatureReady(player1, new CarrionFeeder());
        harness.setHand(player1, List.of(new MindStone()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castWithCasualty(player1, 0, null, List.of(fodder.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("power 2");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(fodder);
    }

    @Test
    @DisplayName("A casualty copy of an artifact creature spell resolves as a token before the original")
    void artifactCreatureCopyResolvesFirstAsToken() {
        harness.addToBattlefield(player1, new AshadTheLoneCyberman());
        Permanent fodder = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new CybermanPatrol()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castWithCasualty(player1, 0, null, List.of(fodder.getId()));
        while (gd.stack.size() > 1) {
            harness.passBothPriorities();
        }

        assertThat(findPermanents(player1, "Cyberman Patrol"))
                .singleElement()
                .satisfies(permanent -> assertThat(permanent.getCard().isToken()).isTrue());
        resolveAllTriggers();
        assertThat(findPermanents(player1, "Cyberman Patrol")).hasSize(2);
    }

    @Test
    @DisplayName("A legendary artifact spell doesn't use up the first nonlegendary artifact spell")
    void legendaryArtifactDoesNotUseCasualtyAllowance() {
        harness.addToBattlefield(player1, new AshadTheLoneCyberman());
        Permanent fodder = addCreatureReady(player1, new GrizzlyBears());
        harness.castFromHand(player1, new AcesBaseballBat(), "{2}");
        resolveAllTriggers();
        harness.setHand(player1, List.of(new MindStone()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castWithCasualty(player1, 0, null, List.of(fodder.getId()));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Mind Stone")).hasSize(2);
    }

    @Test
    @DisplayName("The first nonlegendary artifact spell of a later turn has casualty again")
    void casualtyIsAvailableAgainOnALaterTurn() {
        harness.addToBattlefield(player1, new AshadTheLoneCyberman());
        Permanent fodder = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.castFromHand(player1, new MindStone(), "{2}");
        resolveAllTriggers();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        harness.passUntilWithNoAttackers(player1, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new MindStone()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castWithCasualty(player1, 0, null, List.of(fodder.getId()));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Mind Stone")).hasSize(3);
    }

    @Test
    @DisplayName("Sacrificing another creature for an activated ability puts a counter on Ashad")
    void sacrificeForAnAbilityTriggersCounter() {
        Permanent feeder = addCreatureReady(player1, new CarrionFeeder());
        Permanent ashad = addCreatureReady(player1, new AshadTheLoneCyberman());
        Permanent fodder = addCreatureReady(player1, new GrizzlyBears());

        harness.activateAbility(player1, 0, null, null);
        harness.handlePermanentChosen(player1, fodder.getId());
        resolveAllTriggers();

        assertThat(ashad.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(feeder.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Sacrificing a noncreature artifact doesn't put a counter on Ashad")
    void sacrificingNoncreatureArtifactDoesNotTrigger() {
        harness.addToBattlefield(player1, new MindStone());
        Permanent ashad = addCreatureReady(player1, new AshadTheLoneCyberman());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 1, null, null);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Mind Stone");
        assertThat(ashad.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A creature spell that Encroaching Mycosynth made an artifact spell is the first artifact spell of the turn")
    void grantedArtifactSpellUsesCasualtyAllowance() {
        harness.addToBattlefield(player1, new AshadTheLoneCyberman());
        harness.addToBattlefield(player1, new EncroachingMycosynth());
        Permanent fodder = addCreatureReady(player1, new GrizzlyBears());
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        resolveAllTriggers();
        harness.setHand(player1, List.of(new MindStone()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castWithCasualty(player1, 0, null, List.of(fodder.getId())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("The spell has no cost CASUALTY 0 to pay");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(fodder);
    }

    @Test
    @DisplayName("A casualty copy of an artifact resolves as a token")
    void artifactCopyBecomesToken() {
        harness.addToBattlefield(player1, new AshadTheLoneCyberman());
        Permanent fodder = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new HowlingMine()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castWithCasualty(player1, 0, null, List.of(fodder.getId()));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Howling Mine"))
                .hasSize(2)
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(1);
    }
}
