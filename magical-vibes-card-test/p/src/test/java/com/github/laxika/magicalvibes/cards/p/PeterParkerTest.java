package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.d.DailyBugleReporters;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JhoirasFamiliar;
import com.github.laxika.magicalvibes.cards.l.LodestoneGolem;
import com.github.laxika.magicalvibes.cards.s.ScarletSpiderBenReilly;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({PeterParker.class, DailyBugleReporters.class, GrizzlyBears.class, ScarletSpiderBenReilly.class,
        LodestoneGolem.class, JhoirasFamiliar.class})
class PeterParkerTest extends BaseCardTest {

    @Test
    @DisplayName("Peter Parker creates a Spider token when entering the battlefield")
    void enteringCreatesSpiderToken() {
        harness.setHand(player1, List.of(new PeterParker()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0, 0);
        resolveAllTriggers();

        Permanent spider = findPermanent(player1, "Spider");
        assertThat(spider.getCard().getKeywords()).contains(Keyword.REACH);
        assertThat(gqs.getEffectivePower(gd, spider)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, spider)).isEqualTo(1);
    }

    @Test
    @DisplayName("Peter Parker can transform into Amazing Spider-Man at sorcery speed")
    void transformsIntoAmazingSpiderMan() {
        addCreatureReady(player1, new PeterParker());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Amazing Spider-Man");
        assertThat(countPermanents(player1, "Spider")).isZero();
    }

    @Test
    @DisplayName("Peter Parker can be cast as Amazing Spider-Man")
    void castsBackFace() {
        harness.setHand(player1, List.of(new PeterParker()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0, 1);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Amazing Spider-Man");
        assertThat(countPermanents(player1, "Spider")).isZero();
    }

    @Test
    @DisplayName("Amazing Spider-Man lets a legendary colored spell use web-slinging")
    void castsWithWebSlinging() {
        PeterParker source = new PeterParker();
        harness.addToBattlefieldAndReturn(player1, source.getBackFaceCard());
        Permanent tappedCreature = harness.addToBattlefieldAndReturn(player1, new DailyBugleReporters());
        tappedCreature.tap();
        harness.setHand(player1, List.of(new PeterParker()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castForAlternativeCost(player1, 0, "granted-web-slinging", List.of(tappedCreature.getId()));
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Peter Parker");
        harness.assertInHand(player1, "Daily Bugle Reporters");
    }

    @Test
    @DisplayName("Web-slinging requires a tapped creature")
    void webSlingingRequiresTappedCreature() {
        PeterParker source = new PeterParker();
        harness.addToBattlefieldAndReturn(player1, source.getBackFaceCard());
        Permanent untappedCreature = harness.addToBattlefieldAndReturn(player1, new DailyBugleReporters());
        harness.setHand(player1, List.of(new PeterParker()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castForAlternativeCost(
                player1, 0, "granted-web-slinging", List.of(untappedCreature.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("does not match");
    }

    @Test
    @DisplayName("Peter Parker can't transform during combat")
    void cannotTransformDuringCombat() {
        addCreatureReady(player1, new PeterParker());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        addTransformMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        harness.assertOnBattlefield(player1, "Peter Parker");
    }

    @Test
    @DisplayName("Peter Parker can't transform during an opponent's main phase")
    void cannotTransformDuringOpponentsMainPhase() {
        addCreatureReady(player1, new PeterParker());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        addTransformMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        harness.assertOnBattlefield(player1, "Peter Parker");
    }

    @Test
    @DisplayName("Peter Parker can't transform while an ability is on the stack")
    void cannotTransformWithAnAbilityOnTheStack() {
        addCreatureReady(player1, new PeterParker());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        addTransformMana();
        addTransformMana();
        harness.activateAbility(player1, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Amazing Spider-Man gives no web-slinging to a nonlegendary spell")
    void webSlingingDoesNotApplyToNonlegendaryColoredSpells() {
        harness.addToBattlefield(player1, new PeterParker().getBackFaceCard());
        Permanent tappedCreature = harness.addToBattlefieldAndReturn(player1, new DailyBugleReporters());
        tappedCreature.tap();
        harness.setHand(player1, List.of(new DailyBugleReporters()));
        addTransformMana();

        assertThatThrownBy(() -> harness.castForAlternativeCost(
                player1, 0, "granted-web-slinging", List.of(tappedCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Granted web-slinging can't return an opponent's tapped creature")
    void webSlingingCannotReturnAnOpponentsTappedCreature() {
        harness.addToBattlefield(player1, new PeterParker().getBackFaceCard());
        Permanent tappedCreature = harness.addToBattlefieldAndReturn(player2, new DailyBugleReporters());
        tappedCreature.tap();
        harness.setHand(player1, List.of(new PeterParker()));
        addTransformMana();

        assertThatThrownBy(() -> harness.castForAlternativeCost(
                player1, 0, "granted-web-slinging", List.of(tappedCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    private void addTransformMana() {
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }

    @Test
    @DisplayName("Amazing Spider-Man that lost its abilities gives no web-slinging")
    void lostAbilitiesRemoveWebSlinging() {
        Permanent spiderMan = harness.addToBattlefieldAndReturn(player1, new PeterParker().getBackFaceCard());
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, spiderMan);
        Permanent tappedCreature = harness.addToBattlefieldAndReturn(player1, new DailyBugleReporters());
        tappedCreature.tap();
        harness.setHand(player1, List.of(new PeterParker()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castForAlternativeCost(
                player1, 0, "granted-web-slinging", List.of(tappedCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(tappedCreature.isTapped()).isTrue();
    }

    @Nested
    @DisplayName("Granted web-slinging")
    class GrantedWebSlinging {

        @Test
        @DisplayName("A spell with its own web-slinging can be cast for the granted web-slinging cost instead")
        void spellWithPrintedWebSlingingCanUseTheGrantedOne() {
            harness.addToBattlefield(player1, new PeterParker().getBackFaceCard());
            Permanent tappedCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            tappedCreature.tap();
            harness.setHand(player1, List.of(new ScarletSpiderBenReilly()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.addMana(player1, ManaColor.BLUE, 1);

            harness.castForAlternativeCost(player1, 0, "granted-web-slinging", List.of(tappedCreature.getId()));

            harness.assertInHand(player1, "Grizzly Bears");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A cast for the granted cost is a web-slinging cast, read by Scarlet Spider's Sensational Save")
        void grantedCastIsAWebSlingingCast() {
            harness.addToBattlefield(player1, new PeterParker().getBackFaceCard());
            Permanent tappedCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            tappedCreature.tap();
            harness.setHand(player1, List.of(new ScarletSpiderBenReilly()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.addMana(player1, ManaColor.BLUE, 1);

            harness.castForAlternativeCost(player1, 0, "granted-web-slinging", List.of(tappedCreature.getId()));
            harness.passBothPriorities();

            Permanent scarletSpider = findPermanent(player1, "Scarlet Spider, Ben Reilly");
            assertThat(scarletSpider.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        }

        @Test
        @DisplayName("The spell's cost increases apply to the granted web-slinging cost")
        void costIncreasesApply() {
            harness.addToBattlefield(player1, new PeterParker().getBackFaceCard());
            harness.addToBattlefield(player2, new LodestoneGolem());
            Permanent tappedCreature = harness.addToBattlefieldAndReturn(player1, new DailyBugleReporters());
            tappedCreature.tap();
            harness.setHand(player1, List.of(new PeterParker()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.addMana(player1, ManaColor.BLUE, 1);

            assertThatThrownBy(() -> harness.castForAlternativeCost(
                    player1, 0, "granted-web-slinging", List.of(tappedCreature.getId())))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(tappedCreature.isTapped()).isTrue();

            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.castForAlternativeCost(player1, 0, "granted-web-slinging", List.of(tappedCreature.getId()));

            harness.assertInHand(player1, "Daily Bugle Reporters");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("The spell's cost reductions apply to the granted web-slinging cost")
        void costReductionsApply() {
            harness.addToBattlefield(player1, new PeterParker().getBackFaceCard());
            harness.addToBattlefield(player1, new JhoirasFamiliar());
            harness.addToBattlefield(player2, new LodestoneGolem());
            Permanent tappedCreature = harness.addToBattlefieldAndReturn(player1, new DailyBugleReporters());
            tappedCreature.tap();
            harness.setHand(player1, List.of(new PeterParker()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.addMana(player1, ManaColor.BLUE, 1);

            harness.castForAlternativeCost(player1, 0, "granted-web-slinging", List.of(tappedCreature.getId()));

            harness.assertInHand(player1, "Daily Bugle Reporters");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }
    }
}
