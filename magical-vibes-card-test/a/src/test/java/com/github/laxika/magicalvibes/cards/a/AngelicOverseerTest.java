package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BlasphemousAct;
import com.github.laxika.magicalvibes.cards.e.EliteVanguard;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Moonmist;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.v.VillageIronsmith;
import com.github.laxika.magicalvibes.cards.w.WrathOfGod;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AngelicOverseer.class, BlasphemousAct.class, EliteVanguard.class, GrizzlyBears.class, Moonmist.class,
        Shock.class, VillageIronsmith.class, WrathOfGod.class})
class AngelicOverseerTest extends BaseCardTest {

    // ===== Conditional hexproof and indestructible with Human =====

    @Test
    @DisplayName("Angelic Overseer has hexproof and indestructible when controller controls a Human")
    void hasHexproofAndIndestructibleWithHuman() {
        harness.addToBattlefield(player1, new AngelicOverseer());
        harness.addToBattlefield(player1, new EliteVanguard()); // Human Soldier

        Permanent overseer = findPermanent(player1, "Angelic Overseer");

        assertThat(gqs.hasKeyword(gd, overseer, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Angelic Overseer does NOT have hexproof or indestructible without a Human")
    void noHexproofOrIndestructibleWithoutHuman() {
        harness.addToBattlefield(player1, new AngelicOverseer());
        harness.addToBattlefield(player1, new GrizzlyBears()); // Bear, not Human

        Permanent overseer = findPermanent(player1, "Angelic Overseer");

        assertThat(gqs.hasKeyword(gd, overseer, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Angelic Overseer alone does NOT have hexproof or indestructible")
    void noHexproofOrIndestructibleAlone() {
        harness.addToBattlefield(player1, new AngelicOverseer());

        Permanent overseer = findPermanent(player1, "Angelic Overseer");

        assertThat(gqs.hasKeyword(gd, overseer, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    // ===== Loses keywords when Human leaves =====

    @Test
    @DisplayName("Angelic Overseer loses hexproof and indestructible when the Human leaves the battlefield")
    void losesKeywordsWhenHumanLeaves() {
        harness.addToBattlefield(player1, new AngelicOverseer());
        harness.addToBattlefield(player1, new EliteVanguard());

        Permanent overseer = findPermanent(player1, "Angelic Overseer");

        assertThat(gqs.hasKeyword(gd, overseer, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.INDESTRUCTIBLE)).isTrue();

        // Remove the Human from battlefield
        gd.playerBattlefields.get(player1.getId())
                .removeIf(p -> p.getCard().getName().equals("Elite Vanguard"));

        // Keywords should be gone immediately (computed on the fly)
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    // ===== Opponent's Humans don't count =====

    @Test
    @DisplayName("Opponent's Human does not grant hexproof or indestructible")
    void opponentHumanDoesNotCount() {
        harness.addToBattlefield(player1, new AngelicOverseer());
        harness.addToBattlefield(player2, new EliteVanguard()); // Opponent's Human

        Permanent overseer = findPermanent(player1, "Angelic Overseer");

        assertThat(gqs.hasKeyword(gd, overseer, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    // ===== Hexproof prevents opponent targeting =====

    @Test
    @DisplayName("Opponent cannot target Angelic Overseer with spells when it has hexproof")
    void opponentCannotTargetWithHexproof() {
        harness.addToBattlefield(player1, new AngelicOverseer());
        harness.addToBattlefield(player1, new EliteVanguard());

        Permanent overseer = findPermanent(player1, "Angelic Overseer");

        // Verify hexproof
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.HEXPROOF)).isTrue();

        // Player2 tries to Shock the Angelic Overseer
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, overseer.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("hexproof");
    }

    @Test
    @DisplayName("Opponent can target Angelic Overseer when it does NOT have hexproof")
    void opponentCanTargetWithoutHexproof() {
        harness.addToBattlefield(player1, new AngelicOverseer());
        // No Human — no hexproof

        Permanent overseer = findPermanent(player1, "Angelic Overseer");
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.HEXPROOF)).isFalse();

        // Player2 can target with Shock
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        // Should not throw — targeting is allowed without hexproof
        harness.castInstant(player2, 0, overseer.getId());
        assertThat(gd.stack).hasSize(1);
    }

    // ===== Indestructible prevents destroy effects =====

    @Test
    @DisplayName("Indestructible Angelic Overseer survives Wrath of God")
    void indestructibleSurvivesWrathOfGod() {
        harness.addToBattlefield(player1, new AngelicOverseer());
        harness.addToBattlefield(player1, new EliteVanguard());
        harness.addToBattlefield(player2, new GrizzlyBears());

        Permanent overseer = findPermanent(player1, "Angelic Overseer");
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.INDESTRUCTIBLE)).isTrue();

        // Cast Wrath of God
        harness.setHand(player2, List.of(new WrathOfGod()));
        harness.addMana(player2, ManaColor.WHITE, 4);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveSorcery(player2, 0, 0);

        // Angelic Overseer should survive (indestructible at time of Wrath resolving)
        // Note: The Human (Elite Vanguard) dies to Wrath, but the Overseer was indestructible
        // when Wrath resolved because the Human was still on the battlefield at that moment.
        harness.assertOnBattlefield(player1, "Angelic Overseer");

        // Elite Vanguard should be destroyed
        harness.assertInGraveyard(player1, "Elite Vanguard");

        // Opponent's bears should be destroyed
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    // ===== Static bonus survives end-of-turn reset =====

    @Test
    @DisplayName("Static hexproof and indestructible survive end-of-turn modifier reset")
    void staticKeywordsSurviveEndOfTurnReset() {
        harness.addToBattlefield(player1, new AngelicOverseer());
        harness.addToBattlefield(player1, new EliteVanguard());

        Permanent overseer = findPermanent(player1, "Angelic Overseer");

        assertThat(gqs.hasKeyword(gd, overseer, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.INDESTRUCTIBLE)).isTrue();

        // Simulate end-of-turn cleanup
        gd.rulesEvents.occur(new TurnEvent.Cleanup(gd.activePlayerId));

        // Static keywords should still be computed
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    // ===== Multiple Humans =====

    @Test
    @DisplayName("Losing one Human while controlling another still grants hexproof and indestructible")
    void stillProtectedWithMultipleHumans() {
        harness.addToBattlefield(player1, new AngelicOverseer());
        harness.addToBattlefield(player1, new EliteVanguard());
        harness.addToBattlefield(player1, new EliteVanguard());

        Permanent overseer = findPermanent(player1, "Angelic Overseer");

        assertThat(gqs.hasKeyword(gd, overseer, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.INDESTRUCTIBLE)).isTrue();

        // Remove one Human
        Permanent firstVanguard = findPermanent(player1, "Elite Vanguard");
        gd.playerBattlefields.get(player1.getId()).remove(firstVanguard);

        // Still has a Human — keywords remain
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Controller can target its protected Overseer and lethal damage kills it after its last Human dies")
    void lethalDamageKillsOverseerAfterLastHumanDies() {
        harness.addToBattlefield(player1, new AngelicOverseer());
        harness.addToBattlefield(player1, new EliteVanguard());
        Permanent overseer = findPermanent(player1, "Angelic Overseer");
        Permanent human = findPermanent(player1, "Elite Vanguard");
        harness.setHand(player1, List.of(new Shock(), new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, overseer.getId());
        harness.castAndResolveInstant(player1, 0, overseer.getId());
        harness.assertOnBattlefield(player1, "Angelic Overseer");

        harness.castAndResolveInstant(player1, 0, human.getId());

        harness.assertInGraveyard(player1, "Elite Vanguard");
        harness.assertInGraveyard(player1, "Angelic Overseer");
        harness.assertNotOnBattlefield(player1, "Angelic Overseer");
    }

    @Test
    @DisplayName("Gaining a Human before an opponent's spell resolves makes Overseer an illegal target")
    void gainingHumanInvalidatesOpponentSpellTarget() {
        harness.addToBattlefield(player1, new AngelicOverseer());
        Permanent overseer = findPermanent(player1, "Angelic Overseer");
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, overseer.getId());

        harness.addToBattlefield(player1, new EliteVanguard());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Angelic Overseer");
        assertThat(overseer.getMarkedDamage()).isZero();
        harness.assertInGraveyard(player2, "Shock");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Lethal damage dealt to Overseer and its only Human at once destroys the Human first and then Overseer")
    void simultaneousLethalDamageKillsHumanThenOverseer() {
        harness.addToBattlefield(player1, new AngelicOverseer());
        harness.addToBattlefield(player1, new VillageIronsmith());
        harness.setHand(player2, List.of(new BlasphemousAct()));
        harness.addMana(player2, ManaColor.RED, 7);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveSorcery(player2, 0, 0);

        harness.assertInGraveyard(player1, "Village Ironsmith");
        harness.assertInGraveyard(player1, "Angelic Overseer");
        harness.assertNotOnBattlefield(player1, "Angelic Overseer");
    }

    @Test
    @DisplayName("Overseer loses hexproof and indestructible when its only Human transforms into a non-Human Werewolf")
    void losesKeywordsWhenHumanTransformsIntoWerewolf() {
        Permanent overseer = harness.addToBattlefieldAndReturn(player1, new AngelicOverseer());
        Permanent ironsmith = harness.addToBattlefieldAndReturn(player1, new VillageIronsmith());
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.INDESTRUCTIBLE)).isTrue();

        harness.castFromHand(player1, new Moonmist(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(ironsmith.isTransformed()).isTrue();
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Simultaneous destruction preserves Overseer even when its Human precedes it on the battlefield")
    void simultaneousDestructionDoesNotDependOnBattlefieldOrder() {
        harness.addToBattlefield(player1, new EliteVanguard());
        harness.addToBattlefield(player1, new AngelicOverseer());
        harness.setHand(player1, List.of(new WrathOfGod()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.assertInGraveyard(player1, "Elite Vanguard");
        harness.assertOnBattlefield(player1, "Angelic Overseer");
        Permanent overseer = findPermanent(player1, "Angelic Overseer");
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, overseer, Keyword.INDESTRUCTIBLE)).isFalse();
    }
}
