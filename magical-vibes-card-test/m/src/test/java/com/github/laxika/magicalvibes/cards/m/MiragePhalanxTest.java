package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MiragePhalanx.class, GrizzlyBears.class, MoonlitMeditation.class})
class MiragePhalanxTest extends BaseCardTest {

    @Test
    @DisplayName("Each paired creature creates a hasty copy at the beginning of combat")
    void createsHastyCopyForEachPairedCreature() {
        Permanent bears = castAndPairWithBears();

        advanceToBeginningOfCombat();
        resolveAllTriggers();

        List<Permanent> mirageCopies = findPermanents(player1, "Mirage Phalanx").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
        List<Permanent> bearCopies = findPermanents(player1, "Grizzly Bears").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();

        assertThat(mirageCopies).hasSize(1);
        assertThat(bearCopies).hasSize(1);
        assertThat(mirageCopies.getFirst().getCard().getKeywords()).contains(Keyword.HASTE)
                .doesNotContain(Keyword.SOULBOND);
        assertThat(bearCopies.getFirst().getCard().getKeywords()).contains(Keyword.HASTE);
        assertThat(bears.getPairedWithId()).isNotNull();
    }

    @Test
    @DisplayName("The temporary copies are exiled at end of combat")
    void copiesAreExiledAtEndOfCombat() {
        castAndPairWithBears();
        advanceToBeginningOfCombat();
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Mirage Phalanx"))
                .filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
        assertThat(findPermanents(player1, "Grizzly Bears"))
                .filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);

        harness.passUntilWithNoAttackers(player1, TurnStep.END_OF_COMBAT);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Mirage Phalanx"))
                .filteredOn(permanent -> permanent.getCard().isToken()).isEmpty();
        assertThat(findPermanents(player1, "Grizzly Bears"))
                .filteredOn(permanent -> permanent.getCard().isToken()).isEmpty();
    }

    @Test
    @DisplayName("Moonlit Meditation's substitute for a copy is exiled at end of combat too")
    void moonlitMeditationSubstituteIsExiledAtEndOfCombat() {
        Permanent bears = castAndPairWithBears();
        Permanent meditation = harness.addToBattlefieldAndReturn(player1, new MoonlitMeditation());
        meditation.setAttachedTo(bears.getId());
        advanceToBeginningOfCombat();

        boolean offered = false;
        for (int i = 0; i < 10 && (!gd.stack.isEmpty() || gd.interaction.activeInteraction() != null); i++) {
            if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
                harness.handleMayAbilityChosen(player1, true);
                offered = true;
            } else {
                harness.passBothPriorities();
            }
        }

        assertThat(offered).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).hasSize(2);
        assertThat(findPermanents(player1, "Grizzly Bears"))
                .filteredOn(permanent -> permanent.getCard().isToken()).isNotEmpty();

        harness.passUntilWithNoAttackers(player1, TurnStep.END_OF_COMBAT);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).isEmpty();
    }

    private Permanent castAndPairWithBears() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new MiragePhalanx()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());
        return bears;
    }

    private void advanceToBeginningOfCombat() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.BEGINNING_OF_COMBAT);
    }

    @Test
    @CardUsed(com.github.laxika.magicalvibes.cards.m.MindwrackHarpy.class)
    @DisplayName("The granted copy ability and the partner's printed combat ability are separate objects")
    void grantedAndPrintedCombatAbilitiesAreSeparate() {
        Permanent harpy = harness.addToBattlefieldAndReturn(player1,
                new com.github.laxika.magicalvibes.cards.m.MindwrackHarpy());
        harness.setHand(player1, List.of(new MiragePhalanx()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, harpy.getId());

        advanceToBeginningOfCombat();

        assertThat(gd.stack).hasSize(3);
        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getName().equals("Mindwrack Harpy"))
                .hasSize(2);
    }
}
