package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.FleshToDust;
import com.github.laxika.magicalvibes.cards.i.InGarruksWake;
import com.github.laxika.magicalvibes.cards.r.RazorfootGriffin;
import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.cards.w.WelkinTern;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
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

@CardUsed({AltacBloodseeker.class, FleshToDust.class, InGarruksWake.class, RazorfootGriffin.class,
        RuneclawBear.class, WelkinTern.class})
class AltacBloodseekerTest extends BaseCardTest {

    @Test
    @DisplayName("Opponent's creature dying gives +2/+0, first strike and haste together")
    void pumpsWhenOpponentCreatureDies() {
        harness.addToBattlefield(player1, new AltacBloodseeker());
        harness.addToBattlefield(player2, new RuneclawBear());

        destroyBear();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        Permanent bloodseeker = findBloodseeker();
        assertThat(PermanentGrants.powerBoostOf(gd, bloodseeker)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bloodseeker)).isEqualTo(0);
        assertThat(PermanentGrants.keywordsOf(gd, bloodseeker)).contains(Keyword.FIRST_STRIKE, Keyword.HASTE);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Does not trigger when the controller's own creature dies")
    void doesNotTriggerOnOwnCreatureDeath() {
        harness.addToBattlefield(player1, new AltacBloodseeker());
        harness.addToBattlefield(player1, new RuneclawBear());

        harness.setHand(player1, List.of(new FleshToDust()));
        harness.addMana(player1, ManaColor.BLACK, 5);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Runeclaw Bear"));

        harness.assertInGraveyard(player1, "Runeclaw Bear");
        assertThat(gd.stack).isEmpty();
        Permanent bloodseeker = findBloodseeker();
        assertThat(PermanentGrants.powerBoostOf(gd, bloodseeker)).isEqualTo(0);
        assertThat(PermanentGrants.keywordsOf(gd, bloodseeker)).doesNotContain(Keyword.FIRST_STRIKE, Keyword.HASTE);
    }

    @Test
    @DisplayName("Boost and keywords last through the end step and wear off at cleanup")
    void wearsOffAtEndOfTurn() {
        harness.addToBattlefield(player1, new AltacBloodseeker());
        harness.addToBattlefield(player2, new RuneclawBear());

        destroyBear();
        resolveAllTriggers();
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);

        Permanent bloodseeker = findBloodseeker();
        assertThat(PermanentGrants.powerBoostOf(gd, bloodseeker)).isEqualTo(2);
        assertThat(PermanentGrants.keywordsOf(gd, bloodseeker)).contains(Keyword.FIRST_STRIKE, Keyword.HASTE);

        harness.passUntil(TurnStep.UPKEEP);

        assertThat(PermanentGrants.powerBoostOf(gd, bloodseeker)).isEqualTo(0);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bloodseeker)).isEqualTo(0);
        assertThat(PermanentGrants.keywordsOf(gd, bloodseeker)).doesNotContain(Keyword.FIRST_STRIKE, Keyword.HASTE);
    }

    @Test
    @DisplayName("Each opponent creature death adds another +2/+0")
    void multipleDeathsAccumulateBoosts() {
        harness.addToBattlefield(player1, new AltacBloodseeker());
        harness.addToBattlefield(player2, new RuneclawBear());
        destroyBear();
        resolveAllTriggers();
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);

        harness.addToBattlefield(player2, new RuneclawBear());
        destroyBear();
        assertThat(gd.stack).hasSize(1);
        harness.withAutoStop(TurnStep.END_STEP, harness::passBothPriorities);

        Permanent bloodseeker = findBloodseeker();
        assertThat(PermanentGrants.powerBoostOf(gd, bloodseeker)).isEqualTo(4);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bloodseeker)).isEqualTo(0);
        assertThat(PermanentGrants.keywordsOf(gd, bloodseeker)).contains(Keyword.FIRST_STRIKE, Keyword.HASTE);
    }

    @Test
    @DisplayName("A pending death trigger does not boost a replacement Bloodseeker")
    void pendingTriggerDoesNotAffectNewPermanent() {
        harness.addToBattlefield(player1, new AltacBloodseeker());
        harness.addToBattlefield(player2, new RuneclawBear());
        destroyBear();

        harness.setHand(player1, List.of(new FleshToDust()));
        harness.addMana(player1, ManaColor.BLACK, 5);
        harness.castAndResolveInstant(player1, 0, findBloodseeker().getId());
        harness.assertInGraveyard(player1, "Altac Bloodseeker");
        harness.addToBattlefield(player1, new AltacBloodseeker());
        harness.passUntil(TurnStep.END_STEP);

        Permanent replacement = findBloodseeker();
        assertThat(PermanentGrants.powerBoostOf(gd, replacement)).isEqualTo(0);
        assertThat(PermanentGrants.keywordsOf(gd, replacement)).doesNotContain(Keyword.FIRST_STRIKE, Keyword.HASTE);
    }

    @Test
    @DisplayName("Two opposing creatures dying simultaneously trigger the ability twice")
    @CardUsed({AltacBloodseeker.class, InGarruksWake.class, RuneclawBear.class})
    void simultaneousDeathsTriggerSeparately() {
        harness.addToBattlefield(player1, new AltacBloodseeker());
        harness.addToBattlefield(player2, new RuneclawBear());
        harness.addToBattlefield(player2, new RuneclawBear());

        harness.setHand(player1, List.of(new InGarruksWake()));
        harness.addMana(player1, ManaColor.BLACK, 9);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(2);
        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);

        Permanent bloodseeker = findBloodseeker();
        assertThat(PermanentGrants.powerBoostOf(gd, bloodseeker)).isEqualTo(4);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bloodseeker)).isEqualTo(0);
    }

    @Test
    @DisplayName("Gaining first strike during the first combat damage step still lets it deal damage in the second")
    @CardUsed({AltacBloodseeker.class, RazorfootGriffin.class, WelkinTern.class})
    void gainingFirstStrikeAfterFirstDamageStepStillDealsRegularDamage() {
        addCreatureReady(player1, new RazorfootGriffin());
        Permanent bloodseeker = addCreatureReady(player1, new AltacBloodseeker());
        addCreatureReady(player2, new WelkinTern());

        declareAttackersAndPrepareBlockers(List.of(0, 1));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        harness.assertInGraveyard(player2, "Welkin Tern");
        harness.assertLife(player2, 20);
        assertThat(gd.stack).hasSize(1);

        harness.passUntil(TurnStep.END_OF_COMBAT);

        assertThat(PermanentGrants.keywordsOf(gd, bloodseeker)).contains(Keyword.FIRST_STRIKE);
        harness.assertLife(player2, 16);
    }

    private void destroyBear() {
        harness.setHand(player1, List.of(new FleshToDust()));
        harness.addMana(player1, ManaColor.BLACK, 5);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player2, "Runeclaw Bear"));
        harness.assertInGraveyard(player2, "Runeclaw Bear");
    }

    private Permanent findBloodseeker() {
        return findPermanent(player1, "Altac Bloodseeker");
    }
}
