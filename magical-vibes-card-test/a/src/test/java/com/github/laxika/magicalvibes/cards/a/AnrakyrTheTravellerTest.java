package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Biotransference;
import com.github.laxika.magicalvibes.cards.c.CanoptekWraith;
import com.github.laxika.magicalvibes.cards.e.EncroachingMycosynth;
import com.github.laxika.magicalvibes.cards.e.EverflowingChalice;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.cards.s.SisterOfSilence;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.w.WildGrowth;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.t.TeferiTimeRaveler;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnrakyrTheTraveller.class, MindStone.class, SisterOfSilence.class,
        Biotransference.class, GrafdiggersCage.class, ThaliaGuardianOfThraben.class,
        CanoptekWraith.class, EverflowingChalice.class})
class AnrakyrTheTravellerTest extends BaseCardTest {

    @Test
    void attacksOfferArtifactFromHandForLifeEqualToManaValue() {
        harness.setLife(player1, 10);
        MindStone mindStone = new MindStone();
        harness.setHand(player1, List.of(mindStone));
        addReadyAnrakyr();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();

        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(8);
        harness.assertOnBattlefield(player1, "Mind Stone");
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(mindStone);
    }

    @Test
    void attacksOfferArtifactFromGraveyardForLifeEqualToManaValue() {
        harness.setLife(player1, 10);
        harness.setHand(player1, List.of());
        MindStone mindStone = new MindStone();
        harness.setGraveyard(player1, List.of(mindStone));
        addReadyAnrakyr();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();

        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(8);
        harness.assertOnBattlefield(player1, "Mind Stone");
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(mindStone);
    }

    @Test
    void attacksDoNotOfferNonArtifactCards() {
        harness.setHand(player1, List.of(new SisterOfSilence()));
        addReadyAnrakyr();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    void mayDeclineWithoutPayingLifeOrMovingTheArtifact() {
        harness.setLife(player1, 10);
        MindStone mindStone = new MindStone();
        harness.setHand(player1, List.of(mindStone));
        addReadyAnrakyr();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertLife(player1, 10);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(mindStone);
        harness.assertNotOnBattlefield(player1, "Mind Stone");
    }

    @Test
    void cannotPayMoreLifeThanAvailable() {
        harness.setLife(player1, 1);
        MindStone mindStone = new MindStone();
        harness.setHand(player1, List.of(mindStone));
        addReadyAnrakyr();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        harness.assertLife(player1, 1);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(mindStone);
    }

    @Test
    void oneAttackCastsOnlyOneArtifactAcrossBothZones() {
        harness.setLife(player1, 10);
        MindStone handCard = new MindStone();
        MindStone graveyardCard = new MindStone();
        harness.setHand(player1, List.of(handCard));
        harness.setGraveyard(player1, List.of(graveyardCard));
        addReadyAnrakyr();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertLife(player1, 8);
        assertThat(countPermanents(player1, "Mind Stone")).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerHands.get(player1.getId()).size()
                + gd.playerGraveyards.get(player1.getId()).size()).isEqualTo(1);
    }

    @Test
    void biotransferenceAllowsCreatureCardFromHand() {
        harness.setLife(player1, 10);
        harness.setHand(player1, List.of(new SisterOfSilence()));
        addReadyAnrakyr();
        harness.addToBattlefield(player1, new Biotransference());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Sister of Silence");
        harness.assertLife(player1, 4);
    }

    @Test
    void biotransferenceAllowsCreatureCardFromGraveyard() {
        harness.setLife(player1, 10);
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(new SisterOfSilence()));
        addReadyAnrakyr();
        harness.addToBattlefield(player1, new Biotransference());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Sister of Silence");
        harness.assertLife(player1, 4);
    }

    @Test
    void grafdiggersCagePreventsCastingFromGraveyard() {
        harness.setLife(player1, 10);
        harness.setHand(player1, List.of());
        MindStone mindStone = new MindStone();
        harness.setGraveyard(player1, List.of(mindStone));
        addReadyAnrakyr();
        harness.addToBattlefield(player2, new GrafdiggersCage());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) != null) {
            harness.handleMayAbilityChosen(player1, true);
            harness.passBothPriorities();
        }

        harness.assertLife(player1, 10);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(mindStone);
        harness.assertNotOnBattlefield(player1, "Mind Stone");
    }

    @Test
    void thaliaTaxMustBePaidEvenWhenManaCostIsReplacedByLife() {
        harness.setLife(player1, 10);
        MindStone mindStone = new MindStone();
        harness.setHand(player1, List.of(mindStone));
        addReadyAnrakyr();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) != null) {
            harness.handleMayAbilityChosen(player1, true);
            harness.passBothPriorities();
        }

        harness.assertLife(player1, 10);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(mindStone);
        harness.assertNotOnBattlefield(player1, "Mind Stone");
    }

    @Test
    void canCastArtifactCreatureFromGraveyard() {
        harness.setLife(player1, 10);
        harness.setHand(player1, List.of());
        CanoptekWraith wraith = new CanoptekWraith();
        harness.setGraveyard(player1, List.of(wraith));
        addReadyAnrakyr();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertLife(player1, 7);
        harness.assertOnBattlefield(player1, "Canoptek Wraith");
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(wraith);
    }

    @Test
    void canCastZeroManaValueArtifactWithoutLosingLife() {
        harness.setLife(player1, 10);
        harness.setHand(player1, List.of(new EverflowingChalice()));
        addReadyAnrakyr();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertLife(player1, 10);
        harness.assertOnBattlefield(player1, "Everflowing Chalice");
        assertThat(findPermanent(player1, "Everflowing Chalice").getCounterCount(CounterType.CHARGE)).isZero();
    }

    @Test
    @CardUsed({EncroachingMycosynth.class, WildGrowth.class})
    @DisplayName("An artifact Aura with nothing to enchant stays in hand and no life is paid")
    void artifactAuraWithoutLegalTargetPaysNoLife() {
        harness.setLife(player1, 10);
        WildGrowth wildGrowth = new WildGrowth();
        harness.setHand(player1, List.of(wildGrowth));
        addReadyAnrakyr();
        harness.addToBattlefield(player1, new EncroachingMycosynth());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        harness.assertLife(player1, 10);
        assertThat(gd.playerHands.get(player1.getId())).contains(wildGrowth);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == wildGrowth);
    }

    @Test
    @CardUsed({EncroachingMycosynth.class, WildGrowth.class, Forest.class})
    @DisplayName("An artifact Aura cast from the graveyard chooses a permanent to enchant and enters attached to it")
    void graveyardArtifactAuraChoosesItsEnchantTarget() {
        harness.setLife(player1, 10);
        harness.setHand(player1, List.of());
        WildGrowth wildGrowth = new WildGrowth();
        harness.setGraveyard(player1, List.of(wildGrowth));
        addReadyAnrakyr();
        harness.addToBattlefield(player1, new EncroachingMycosynth());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
        // Its target is chosen before its life is paid (CR 601.2c, 601.2h).
        harness.assertLife(player1, 10);
        harness.handlePermanentChosen(player1, forest.getId());
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == wildGrowth
                && forest.getId().equals(entry.getTargetId()));
        harness.assertLife(player1, 9);
        harness.passBothPriorities();

        harness.assertLife(player1, 9);
        assertThat(findPermanent(player1, "Wild Growth").getAttachedTo()).isEqualTo(forest.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(wildGrowth);
    }

    @Test
    @CardUsed({EncroachingMycosynth.class, WildGrowth.class, Forest.class})
    @DisplayName("An artifact Aura cast from hand pays its life only once its enchant target is chosen")
    void handArtifactAuraPaysLifeAfterItsTarget() {
        harness.setLife(player1, 10);
        WildGrowth wildGrowth = new WildGrowth();
        harness.setHand(player1, List.of(wildGrowth));
        addReadyAnrakyr();
        harness.addToBattlefield(player1, new EncroachingMycosynth());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
        harness.assertLife(player1, 10);

        harness.handlePermanentChosen(player1, forest.getId());

        harness.assertLife(player1, 9);
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == wildGrowth
                && forest.getId().equals(entry.getTargetId()));
    }

    @Test
    @CardUsed({EncroachingMycosynth.class, WildGrowth.class})
    @DisplayName("An artifact Aura in the graveyard with nothing to enchant stays there and no life is paid")
    void graveyardArtifactAuraWithoutLegalTargetPaysNoLife() {
        harness.setLife(player1, 10);
        harness.setHand(player1, List.of());
        WildGrowth wildGrowth = new WildGrowth();
        harness.setGraveyard(player1, List.of(wildGrowth));
        addReadyAnrakyr();
        harness.addToBattlefield(player1, new EncroachingMycosynth());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        harness.assertLife(player1, 10);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(wildGrowth);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == wildGrowth);
    }

    private void addReadyAnrakyr() {
        addCreatureReady(player1, new AnrakyrTheTraveller());
    }

    @Test
    @CardUsed({TeferiTimeRaveler.class})
    @DisplayName("An opponent's Teferi, Time Raveler stops the cast, so no life is paid and the artifact stays in hand")
    void opponentsTeferiStopsTheCast() {
        harness.setLife(player1, 10);
        MindStone mindStone = new MindStone();
        harness.setHand(player1, List.of(mindStone));
        harness.addToBattlefieldAndReturn(player2, new TeferiTimeRaveler()).setCounterCount(CounterType.LOYALTY, 4);
        addReadyAnrakyr();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(mindStone.getId()));
        assertThat(gd.getLife(player1.getId())).isEqualTo(10);
        assertThat(gd.playerHands.get(player1.getId())).contains(mindStone);
    }
}
