package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.m.MerfolkTrickster;
import com.github.laxika.magicalvibes.cards.p.PsychicPaper;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AwestruckCygnet.class, AceFlockbringer.class, PsychicPaper.class, MerfolkTrickster.class, Shock.class, Humility.class})
class AwestruckCygnetTest extends BaseCardTest {

    @Test
    @DisplayName("Starts as a 2/1 without flying, vigilance, or the transformed name")
    void startsUntransformed() {
        Permanent cygnet = harness.addToBattlefieldAndReturn(player1, new AwestruckCygnet());

        assertThat(gqs.getEffectivePower(gd, cygnet)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, cygnet)).isEqualTo(1);
        assertThat(gqs.getEffectiveName(gd, cygnet)).isEqualTo("Awestruck Cygnet");
        assertThat(gqs.hasKeyword(gd, cygnet, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, cygnet, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Each untransformed copy triggers and pending triggers stop after transformation")
    void eachCopyTriggersAndPendingTriggersStopAfterTransformation() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new AwestruckCygnet());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new AwestruckCygnet());

        castFlyingCreature(player1);

        assertThat(gd.cardIntensities.getOrDefault(first.getCard().getId(), 0)).isEqualTo(2);
        assertThat(gd.cardIntensities.getOrDefault(second.getCard().getId(), 0)).isEqualTo(2);
        castFlyingCreature(player1);

        assertThat(gd.cardIntensities.getOrDefault(first.getCard().getId(), 0)).isEqualTo(3);
        assertThat(gd.cardIntensities.getOrDefault(second.getCard().getId(), 0)).isEqualTo(3);
        assertTransformed(first);
        assertTransformed(second);
    }

    @Test
    @DisplayName("Does not intensify an opponent's copy")
    void doesNotIntensifyOpponentsCopy() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new AwestruckCygnet());
        Permanent opponent = harness.addToBattlefieldAndReturn(player2, new AwestruckCygnet());

        castFlyingCreature(player1);

        assertThat(gd.cardIntensities.getOrDefault(own.getCard().getId(), 0)).isEqualTo(1);
        assertThat(gd.cardIntensities.getOrDefault(opponent.getCard().getId(), 0)).isZero();
    }

    @Test
    @DisplayName("Transforms after three flying creatures enter, and later flying creatures don't intensify it")
    void threeFlyingEntriesTransformAndFurtherEntriesDoNotTrigger() {
        Permanent cygnet = harness.addToBattlefieldAndReturn(player1, new AwestruckCygnet());

        castFlyingCreature(player1);
        castFlyingCreature(player1);
        assertThat(gd.cardIntensities.getOrDefault(cygnet.getCard().getId(), 0)).isEqualTo(2);
        assertThat(gqs.getEffectiveName(gd, cygnet)).isEqualTo("Awestruck Cygnet");
        assertThat(gqs.hasKeyword(gd, cygnet, Keyword.FLYING)).isFalse();

        castFlyingCreature(player1);
        assertTransformed(cygnet);
        castFlyingCreature(player1);
        assertThat(gd.cardIntensities.getOrDefault(cygnet.getCard().getId(), 0)).isEqualTo(3);
    }

    @Test
    @DisplayName("A creature without flying and an opponent's flying creature don't trigger it")
    void nonFlyingCreatureAndOpponentsFlyingCreatureDoNotTrigger() {
        Permanent cygnet = harness.addToBattlefieldAndReturn(player1, new AwestruckCygnet());

        harness.enterBattlefieldAndReturn(player1, new AwestruckCygnet());
        resolveAllTriggers();
        harness.enterBattlefieldAndReturn(player2, new AceFlockbringer());
        resolveAllTriggers();

        assertThat(gd.cardIntensities.getOrDefault(cygnet.getCard().getId(), 0)).isZero();
    }

    @Test
    @DisplayName("Intensifies owned copies in hand, library, graveyard and exile, and they keep that intensity on entering")
    void intensifiesOwnedCardsInOtherZonesAndIntensitySurvivesEntering() {
        harness.addToBattlefield(player1, new AwestruckCygnet());
        AwestruckCygnet hand = new AwestruckCygnet();
        AwestruckCygnet library = new AwestruckCygnet();
        AwestruckCygnet graveyard = new AwestruckCygnet();
        AwestruckCygnet exile = new AwestruckCygnet();
        harness.setHand(player1, List.of(hand));
        harness.setLibrary(player1, List.of(library));
        harness.setGraveyard(player1, List.of(graveyard));
        harness.setExile(player1, List.of(exile));

        for (int i = 0; i < 3; i++) {
            harness.enterBattlefieldAndReturn(player1, new AceFlockbringer());
            resolveAllTriggers();
        }

        for (AwestruckCygnet card : List.of(hand, library, graveyard, exile)) {
            assertThat(gd.cardIntensities.getOrDefault(card.getId(), 0)).isEqualTo(3);
        }
        harness.setHand(player1, List.of());
        Permanent swan = harness.enterBattlefieldAndReturn(player1, hand);
        resolveAllTriggers();
        assertTransformed(swan);
        assertThat(gd.cardIntensities.getOrDefault(hand.getId(), 0)).isEqualTo(3);
    }

    @Test
    @DisplayName("An entering Radiant Swan has flying, so it triggers another Cygnet but isn't intensified itself")
    void enteringRadiantSwanTriggersAnotherCygnetButDoesNotIntensifyItself() {
        Permanent cygnet = harness.addToBattlefieldAndReturn(player1, new AwestruckCygnet());
        AwestruckCygnet transformed = new AwestruckCygnet();
        gd.intensifyCard(transformed, 3);

        Permanent swan = harness.enterBattlefieldAndReturn(player1, transformed);
        resolveAllTriggers();

        assertTransformed(swan);
        assertThat(gd.cardIntensities.getOrDefault(cygnet.getCard().getId(), 0)).isEqualTo(1);
        assertThat(gd.cardIntensities.getOrDefault(transformed.getId(), 0)).isEqualTo(3);
    }

    @Test
    @DisplayName("Doesn't trigger while another effect gives it a different name")
    void renamedCygnetDoesNotTrigger() {
        Permanent cygnet = harness.addToBattlefieldAndReturn(player1, new AwestruckCygnet());
        Permanent paper = harness.addToBattlefieldAndReturn(player1, new PsychicPaper());
        paper.setAttachedTo(cygnet.getId());
        paper.setChosenName("Ace Flockbringer");
        assertThat(gqs.getEffectiveName(gd, cygnet)).isEqualTo("Ace Flockbringer");

        harness.enterBattlefieldAndReturn(player1, new AceFlockbringer());

        assertThat(gd.stack).isEmpty();
        resolveAllTriggers();
        assertThat(gd.cardIntensities.getOrDefault(cygnet.getCard().getId(), 0)).isZero();
    }

    @Test
    @DisplayName("A pending trigger does nothing if the creature has a different name as it resolves")
    void rechecksNameWhenPendingTriggerResolves() {
        Permanent cygnet = harness.addToBattlefieldAndReturn(player1, new AwestruckCygnet());
        Permanent paper = harness.addToBattlefieldAndReturn(player1, new PsychicPaper());
        harness.enterBattlefieldAndReturn(player1, new AceFlockbringer());
        assertThat(gd.stack).hasSize(1);

        paper.setAttachedTo(cygnet.getId());
        paper.setChosenName("Ace Flockbringer");
        assertThat(gqs.getEffectiveName(gd, cygnet)).isEqualTo("Ace Flockbringer");
        resolveAllTriggers();

        assertThat(gd.cardIntensities.getOrDefault(cygnet.getCard().getId(), 0)).isZero();
    }

    @Test
    @CardUsed({AwestruckCygnet.class, AceFlockbringer.class, Shock.class})
    @DisplayName("A pending trigger still intensifies owned copies after the Cygnet that triggered has died")
    void pendingTriggerResolvesAfterSourceDies() {
        AwestruckCygnet source = new AwestruckCygnet();
        AwestruckCygnet inHand = new AwestruckCygnet();
        Permanent cygnet = harness.addToBattlefieldAndReturn(player1, source);
        harness.enterBattlefieldAndReturn(player1, new AceFlockbringer());
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of(new Shock(), inHand));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, cygnet.getId());
        harness.assertInGraveyard(player1, "Awestruck Cygnet");
        resolveAllTriggers();

        assertThat(gd.cardIntensities.getOrDefault(inHand.getId(), 0)).isEqualTo(1);
        assertThat(gd.cardIntensities.getOrDefault(source.getId(), 0)).isEqualTo(1);
    }

    @Test
    @CardUsed({AwestruckCygnet.class, MerfolkTrickster.class})
    @DisplayName("Radiant Swan keeps its name and base 4/4 but not its keywords when it loses all abilities")
    void losingAllAbilitiesKeepsNameAndBasePowerToughness() {
        AwestruckCygnet card = new AwestruckCygnet();
        gd.intensifyCard(card, 3);
        Permanent swan = harness.addToBattlefieldAndReturn(player2, card);
        assertTransformed(swan);

        harness.setHand(player1, List.of(new MerfolkTrickster()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castCreature(player1, 0, 0, swan.getId());
        resolveAllTriggers();

        assertThat(swan.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, swan, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, swan, Keyword.VIGILANCE)).isFalse();
        assertThat(gqs.getEffectiveName(gd, swan)).isEqualTo("Radiant Swan");
        assertThat(gqs.getEffectivePower(gd, swan)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, swan)).isEqualTo(4);
    }

    private void assertTransformed(Permanent cygnet) {
        assertThat(gqs.getEffectivePower(gd, cygnet)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, cygnet)).isEqualTo(4);
        assertThat(gqs.getEffectiveName(gd, cygnet)).isEqualTo("Radiant Swan");
        assertThat(gqs.hasKeyword(gd, cygnet, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, cygnet, Keyword.VIGILANCE)).isTrue();
    }

    private void castFlyingCreature(Player player) {
        harness.castFromHand(player, new AceFlockbringer(), "{1}{W}{U}");
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Radiant Swan is a 4/4 with flying and vigilance despite an earlier Humility")
    void radiantSwanAppliesAfterEarlierHumility() {
        harness.addToBattlefield(player2, new Humility());
        AwestruckCygnet card = new AwestruckCygnet();
        gd.intensifyCard(card, 3);

        assertTransformed(harness.addToBattlefieldAndReturn(player1, card));
    }
}
