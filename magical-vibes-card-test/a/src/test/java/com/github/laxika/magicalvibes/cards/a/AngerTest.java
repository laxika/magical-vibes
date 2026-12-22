package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Humble;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.PygmyPyrosaur;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.Taiga;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Anger.class, GrizzlyBears.class, Humble.class, Mountain.class, PygmyPyrosaur.class, Shock.class,
        Taiga.class})
class AngerTest extends BaseCardTest {

    @Test
    @DisplayName("An Anger in the graveyard gives your creatures haste while you control a Mountain")
    void grantsHasteFromGraveyardWithMountain() {
        harness.setGraveyard(player1, List.of(new Anger()));
        harness.addToBattlefield(player1, new Mountain());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opponentBears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Anger's graveyard ability turns off without a Mountain or after Anger leaves the graveyard")
    void graveyardAbilityTurnsOffWhenConditionChanges() {
        Anger anger = new Anger();
        harness.setGraveyard(player1, List.of(anger));
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();

        Mountain mountain = new Mountain();
        harness.addToBattlefield(player1, mountain);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();

        gd.playerBattlefields.get(player1.getId()).removeIf(permanent -> permanent.getCard() == mountain);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();

        harness.setGraveyard(player1, List.of());
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Anger requires its graveyard card's controller to control a Mountain")
    void mountainMustBeControlledByGraveyardCardController() {
        harness.setGraveyard(player1, List.of(new Anger()));
        harness.addToBattlefield(player2, new Mountain());
        Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, ownBears, Keyword.HASTE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentBears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Anger does not grant its graveyard ability from the battlefield")
    void battlefieldAngerDoesNotGrantGraveyardAbility() {
        harness.addToBattlefield(player1, new Anger());
        harness.addToBattlefield(player1, new Mountain());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("An opponent's Mountain does not satisfy Anger's graveyard condition")
    void requiresMountainControlledByAngerController() {
        gd.playerGraveyards.get(player1.getId()).add(new Anger());
        harness.addToBattlefield(player2, new Mountain());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new PygmyPyrosaur());

        assertThat(gqs.hasKeyword(gd, creature, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Haste is lost when Anger leaves the graveyard even if its owner still controls a Mountain")
    void losesHasteWhenAngerLeavesGraveyardWithMountainRemaining() {
        harness.setGraveyard(player1, List.of(new Anger()));
        harness.addToBattlefield(player1, new Mountain());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();

        harness.setGraveyard(player1, List.of());

        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Anger in hand or exile does not grant haste")
    void handAndExileAngersDoNotGrantHaste() {
        harness.setHand(player1, List.of(new Anger()));
        harness.setExile(player1, List.of(new Anger()));
        harness.addToBattlefield(player1, new Mountain());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Another Anger in the graveyard keeps granting haste when one leaves")
    void remainingAngerContinuesGrantingHaste() {
        Anger remainingAnger = new Anger();
        harness.setGraveyard(player1, List.of(new Anger(), remainingAnger));
        harness.addToBattlefield(player1, new Mountain());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();

        harness.setGraveyard(player1, List.of(remainingAnger));

        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("A nonbasic land with the Mountain type satisfies Anger's condition")
    void nonbasicMountainSatisfiesCondition() {
        harness.setGraveyard(player1, List.of(new Anger()));
        harness.addToBattlefield(player1, new Taiga());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("A creature that loses all abilities after Anger was put into the graveyard loses haste")
    void laterAbilityLossRemovesHaste() {
        Permanent anger = harness.addToBattlefieldAndReturn(player1, new Anger());
        harness.addToBattlefield(player1, new Mountain());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        castShock(anger);
        harness.assertInGraveyard(player1, "Anger");
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();

        castHumble(bears);

        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Anger put into the graveyard after a creature lost all abilities gives that creature haste")
    void angerDyingAfterAbilityLossGrantsHaste() {
        Permanent anger = harness.addToBattlefieldAndReturn(player1, new Anger());
        harness.addToBattlefield(player1, new Mountain());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        castHumble(bears);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();

        castShock(anger);

        harness.assertInGraveyard(player1, "Anger");
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();
    }

    private void castHumble(Permanent target) {
        harness.setHand(player1, List.of(new Humble()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    private void castShock(Permanent target) {
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }
}
