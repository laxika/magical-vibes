package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DoomBlade;
import com.github.laxika.magicalvibes.cards.g.GoblinPiker;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.w.WoodlandChangeling;
import com.github.laxika.magicalvibes.model.CardSubtype;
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

@CardUsed({AndTheyShallKnowNoFear.class, GrizzlyBears.class, GoblinPiker.class, WoodlandChangeling.class,
        DoomBlade.class})
class AndTheyShallKnowNoFearTest extends BaseCardTest {

    @Test
    @DisplayName("Creatures you control of the chosen type get +1/+0 and indestructible; other creatures do not")
    void boostsAndGrantsIndestructibleToMatchingCreaturesYouControl() {
        Permanent ownBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent ownGoblin = harness.addToBattlefieldAndReturn(player1, new GoblinPiker());
        Permanent opposingBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AndTheyShallKnowNoFear()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0);
        harness.handleListChoice(player1, CardSubtype.BEAR.name());

        assertThat(gqs.getEffectivePower(gd, ownBear)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, ownBear)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, ownBear, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, ownGoblin)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, ownGoblin, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.getEffectivePower(gd, opposingBear)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, opposingBear, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("The boost and indestructible wear off at end of turn")
    void boostAndIndestructibleWearOffAtEndOfTurn() {
        Permanent ownBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AndTheyShallKnowNoFear()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0);
        harness.handleListChoice(player1, CardSubtype.BEAR.name());
        assertThat(gqs.getEffectivePower(gd, ownBear)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, ownBear, Keyword.INDESTRUCTIBLE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, ownBear)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, ownBear, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Every matching creature is affected, but not one entering after resolution")
    void affectsEveryMatchingCreatureButNotCreaturesEnteringLater() {
        Permanent firstBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent secondBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AndTheyShallKnowNoFear()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0);
        harness.handleListChoice(player1, CardSubtype.BEAR.name());
        Permanent laterBear = harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());

        for (Permanent bear : List.of(firstBear, secondBear)) {
            assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(3);
            assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(2);
            assertThat(gqs.hasKeyword(gd, bear, Keyword.INDESTRUCTIBLE)).isTrue();
        }
        assertThat(gqs.getEffectivePower(gd, laterBear)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, laterBear, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("A creature type absent from the battlefield can be chosen")
    void canChooseACreatureTypeNotPresentOnTheBattlefield() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AndTheyShallKnowNoFear()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0);
        harness.handleListChoice(player1, CardSubtype.GOBLIN.name());

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, bear, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "And They Shall Know No Fear");
    }

    @Test
    @CardUsed({AndTheyShallKnowNoFear.class, WoodlandChangeling.class})
    @DisplayName("A creature with changeling is affected whichever creature type is chosen")
    void affectsChangelings() {
        Permanent changeling = harness.addToBattlefieldAndReturn(player1, new WoodlandChangeling());
        harness.setHand(player1, List.of(new AndTheyShallKnowNoFear()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0);
        harness.handleListChoice(player1, CardSubtype.ASTARTES.name());

        assertThat(gqs.getEffectivePower(gd, changeling)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, changeling)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, changeling, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("A matching creature that enters while the spell is on the stack is affected")
    void affectsCreatureEnteringBeforeResolution() {
        harness.setHand(player1, List.of(new AndTheyShallKnowNoFear()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0);
        Permanent bear = harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.BEAR.name());

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bear, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @CardUsed({AndTheyShallKnowNoFear.class, GrizzlyBears.class, DoomBlade.class})
    @DisplayName("An affected creature survives a destroy effect later in the turn")
    void affectedCreatureSurvivesDestroyEffect() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AndTheyShallKnowNoFear(), new DoomBlade()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0);
        harness.handleListChoice(player1, CardSubtype.BEAR.name());
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castAndResolveInstant(player1, 0, bear.getId());

        harness.assertInGraveyard(player1, "Doom Blade");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }
}
