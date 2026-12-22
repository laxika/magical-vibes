package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.w.WetlandSambar;
import com.github.laxika.magicalvibes.cards.w.WoollyLoxodon;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnkleShanker.class, WetlandSambar.class, WoollyLoxodon.class})
class AnkleShankerTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking gives first strike and deathtouch to its controller's creatures only")
    void attackGrantsFirstStrikeAndDeathtouchToOwnCreatures() {
        Permanent ankleShanker = addCreatureReady(player1, new AnkleShanker());
        Permanent ownCreature = addCreatureReady(player1, new WetlandSambar());
        Permanent opponentCreature = addCreatureReady(player2, new WetlandSambar());

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, ankleShanker, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, ankleShanker, Keyword.DEATHTOUCH)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.DEATHTOUCH)).isTrue();
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.FIRST_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.DEATHTOUCH)).isFalse();
    }

    @Test
    @DisplayName("Another attacker kills a much larger blocker before it deals combat damage")
    void otherAttackerKillsLargerBlockerWithoutTakingDamage() {
        addCreatureReady(player1, new AnkleShanker());
        addCreatureReady(player1, new WetlandSambar());
        addCreatureReady(player2, new WoollyLoxodon());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            resolveAllTriggers();
        });
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        harness.passUntil(TurnStep.END_OF_COMBAT);

        harness.assertInGraveyard(player2, "Woolly Loxodon");
        harness.assertOnBattlefield(player1, "Wetland Sambar");
        harness.assertOnBattlefield(player1, "Ankle Shanker");
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("The granted first strike and deathtouch wear off at end of turn")
    void grantedKeywordsWearOffAtEndOfTurn() {
        Permanent ankleShanker = addCreatureReady(player1, new AnkleShanker());
        Permanent ownCreature = addCreatureReady(player1, new WetlandSambar());

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, ankleShanker, Keyword.FIRST_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, ankleShanker, Keyword.DEATHTOUCH)).isFalse();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.FIRST_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.DEATHTOUCH)).isFalse();
    }

    @Test
    @DisplayName("Creatures gain the keywords only once the attack trigger resolves")
    void keywordsAreNotGrantedUntilAttackTriggerResolves() {
        Permanent ankleShanker = addCreatureReady(player1, new AnkleShanker());
        Permanent ownCreature = addCreatureReady(player1, new WetlandSambar());

        declareAttackers(List.of(0));

        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.hasKeyword(gd, ankleShanker, Keyword.FIRST_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, ankleShanker, Keyword.DEATHTOUCH)).isFalse();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.FIRST_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.DEATHTOUCH)).isFalse();

        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.DEATHTOUCH)).isTrue();
    }

    @Test
    @DisplayName("A creature entering before the trigger resolves gains the keywords, one entering afterwards does not")
    void creaturesEnteringBeforeResolutionGainKeywordsButLaterCreaturesDoNot() {
        addCreatureReady(player1, new AnkleShanker());

        declareAttackers(List.of(0));
        assertThat(gd.stack).hasSize(1);
        Permanent beforeResolution = harness.addToBattlefieldAndReturn(player1, new WetlandSambar());
        resolveAllTriggers();
        Permanent afterResolution = harness.addToBattlefieldAndReturn(player1, new WetlandSambar());

        assertThat(gqs.hasKeyword(gd, beforeResolution, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, beforeResolution, Keyword.DEATHTOUCH)).isTrue();
        assertThat(gqs.hasKeyword(gd, afterResolution, Keyword.FIRST_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, afterResolution, Keyword.DEATHTOUCH)).isFalse();
    }

    @Test
    @DisplayName("The attack trigger still resolves after Ankle Shanker leaves the battlefield")
    void attackTriggerResolvesEvenIfAnkleShankerLeavesBattlefield() {
        Permanent ankleShanker = addCreatureReady(player1, new AnkleShanker());
        Permanent ownCreature = addCreatureReady(player1, new WetlandSambar());

        declareAttackers(List.of(0));
        assertThat(gd.stack).hasSize(1);
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, ankleShanker);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Ankle Shanker");
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.DEATHTOUCH)).isTrue();
    }

    @Test
    @DisplayName("Attacking with only another creature does not trigger Ankle Shanker")
    void attackingWithAnotherCreatureDoesNotTriggerAnkleShanker() {
        Permanent ankleShanker = addCreatureReady(player1, new AnkleShanker());
        Permanent ownCreature = addCreatureReady(player1, new WetlandSambar());
        addCreatureReady(player2, new WetlandSambar());

        declareAttackers(List.of(1));
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.hasKeyword(gd, ankleShanker, Keyword.FIRST_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, ankleShanker, Keyword.DEATHTOUCH)).isFalse();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.FIRST_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.DEATHTOUCH)).isFalse();
    }
}
