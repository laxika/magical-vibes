package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.p.PsychicPurge;
import com.github.laxika.magicalvibes.cards.h.Humble;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.PermanentStatusHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ClergyOfTheHolyNimbus.class, PsychicPurge.class, Humble.class})
class ClergyOfTheHolyNimbusTest extends BaseCardTest {

    @Test
    @DisplayName("Intrinsic regeneration saves Clergy of the Holy Nimbus from destruction")
    void intrinsicRegenerationSavesFromDestruction() {
        Permanent clergy = addCreatureReady(player1, new ClergyOfTheHolyNimbus());

        harness.setHand(player2, List.of(new PsychicPurge()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        addPsychicPurgeMana();

        harness.castAndResolveSorcery(player2, 0, clergy.getId());

        harness.assertOnBattlefield(player1, "Clergy of the Holy Nimbus");
        assertThat(clergy.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(clergy.getId())).isZero();
    }

    @Test
    @DisplayName("Only an opponent can activate the regeneration-prevention ability")
    void onlyOpponentCanActivateAbility() {
        addCreatureReady(player1, new ClergyOfTheHolyNimbus());

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Only your opponents may activate this ability");

        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        Permanent clergy = findPermanent(player1, "Clergy of the Holy Nimbus");
        assertThat(gd.cantBeRegenerated(clergy.getId())).isTrue();
    }

    @Test
    @DisplayName("Regeneration prevention expires at the end of the turn")
    void abilityPreventionExpiresAtEndOfTurn() {
        Permanent clergy = addCreatureReady(player1, new ClergyOfTheHolyNimbus());

        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.cantBeRegenerated(clergy.getId())).isTrue();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.cantBeRegenerated(clergy.getId())).isFalse();
    }

    @Test
    @DisplayName("The opponent's ability prevents intrinsic regeneration this turn")
    void abilityPreventsIntrinsicRegeneration() {
        Permanent clergy = addCreatureReady(player1, new ClergyOfTheHolyNimbus());

        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        harness.setHand(player2, List.of(new PsychicPurge()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        addPsychicPurgeMana();
        harness.castAndResolveSorcery(player2, 0, clergy.getId());

        harness.assertNotOnBattlefield(player1, "Clergy of the Holy Nimbus");
        harness.assertInGraveyard(player1, "Clergy of the Holy Nimbus");
    }

    private void addPsychicPurgeMana() {
        harness.addMana(player2, ManaColor.BLUE, 1);
    }

    @Test
    @DisplayName("Intrinsic regeneration works repeatedly even while already tapped")
    void regeneratesRepeatedlyWhileTapped() {
        Permanent clergy = addCreatureReady(player1, new ClergyOfTheHolyNimbus());
        harness.setHand(player2, List.of(new PsychicPurge(), new PsychicPurge()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castAndResolveSorcery(player2, 0, clergy.getId());
        harness.castAndResolveSorcery(player2, 0, clergy.getId());

        harness.assertOnBattlefield(player1, "Clergy of the Holy Nimbus");
        assertThat(clergy.isTapped()).isTrue();
        assertThat(clergy.getMarkedDamage()).isZero();
        assertThat(PermanentStatusHistory.timesRegenerated(gd.turnHistory(), clergy.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Disabling one Clergy does not disable another Clergy")
    void preventionAppliesOnlyToSourcePermanent() {
        Permanent disabled = addCreatureReady(player1, new ClergyOfTheHolyNimbus());
        Permanent other = addCreatureReady(player1, new ClergyOfTheHolyNimbus());
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        harness.setHand(player2, List.of(new PsychicPurge(), new PsychicPurge()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castAndResolveSorcery(player2, 0, other.getId());
        assertThat(other.isTapped()).isTrue();
        assertThat(other.getMarkedDamage()).isZero();
        harness.castAndResolveSorcery(player2, 0, disabled.getId());

        assertThat(findPermanents(player1, "Clergy of the Holy Nimbus")).containsExactly(other);
        harness.assertInGraveyard(player1, "Clergy of the Holy Nimbus");
    }

    @Test
    @CardUsed({ClergyOfTheHolyNimbus.class, Humble.class, PsychicPurge.class})
    @DisplayName("Losing all abilities removes intrinsic regeneration")
    void losingAllAbilitiesRemovesIntrinsicRegeneration() {
        Permanent clergy = addCreatureReady(player1, new ClergyOfTheHolyNimbus());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Humble(), new PsychicPurge()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player2, 0, clergy.getId());
        harness.castAndResolveSorcery(player2, 0, clergy.getId());

        harness.assertNotOnBattlefield(player1, "Clergy of the Holy Nimbus");
        harness.assertInGraveyard(player1, "Clergy of the Holy Nimbus");
    }
}
