package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BalefulBeholder.class, GloriousAnthem.class, GrizzlyBears.class})
class BalefulBeholderTest extends BaseCardTest {

    @Test
    @DisplayName("Antimagic Cone has the opponent choose which of their enchantments to sacrifice")
    void antimagicConeHasEachOpponentSacrificeAnEnchantment() {
        Permanent firstEnchantment = harness.addToBattlefieldAndReturn(player2, new GloriousAnthem());
        Permanent secondEnchantment = harness.addToBattlefieldAndReturn(player2, new GloriousAnthem());
        harness.addToBattlefield(player2, new GrizzlyBears());

        castBeholder();
        harness.handleListChoice(player1,
                "Antimagic Cone — Each opponent sacrifices an enchantment of their choice");
        harness.passBothPriorities();

        GameData gameData = harness.getGameData();
        PendingInteraction.MultiPermanentChoice choice =
                gameData.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.maxCount()).isEqualTo(1);
        assertThat(choice.context()).isInstanceOf(MultiPermanentChoiceContext.ForcedSacrifice.class);
        assertThat(choice.validIds()).containsExactlyInAnyOrder(firstEnchantment.getId(), secondEnchantment.getId());

        harness.handleMultiplePermanentsChosen(player2, List.of(firstEnchantment.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).extracting(Permanent::getId)
                .doesNotContain(firstEnchantment.getId())
                .contains(secondEnchantment.getId());
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Fear Ray gives only creatures you control menace, until end of turn")
    void fearRayGrantsMenaceToYourCreaturesUntilEndOfTurn() {
        Permanent otherCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castBeholder();
        harness.handleListChoice(player1,
                "Fear Ray — Creatures you control gain menace until end of turn");
        harness.passBothPriorities();

        Permanent beholder = findPermanent(player1, "Baleful Beholder");
        assertThat(gqs.hasKeyword(gd, beholder, Keyword.MENACE)).isTrue();
        assertThat(gqs.hasKeyword(gd, otherCreature, Keyword.MENACE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.MENACE)).isFalse();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, beholder, Keyword.MENACE)).isFalse();
        assertThat(gqs.hasKeyword(gd, otherCreature, Keyword.MENACE)).isFalse();
    }

    @Test
    @DisplayName("Antimagic Cone does nothing when only you control an enchantment")
    void antimagicConeDoesNotSacrificeYourEnchantmentWhenOpponentHasNone() {
        harness.addToBattlefield(player1, new GloriousAnthem());
        harness.addToBattlefield(player2, new GrizzlyBears());

        castBeholder();
        harness.handleListChoice(player1,
                "Antimagic Cone — Each opponent sacrifices an enchantment of their choice");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Glorious Anthem");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
    }

    @Test
    @DisplayName("Antimagic Cone takes the opponent's only enchantment and leaves yours")
    void antimagicConeSacrificesOpponentsOnlyEnchantmentAndLeavesYours() {
        harness.addToBattlefield(player1, new GloriousAnthem());
        harness.addToBattlefield(player2, new GloriousAnthem());

        castBeholder();
        harness.handleListChoice(player1,
                "Antimagic Cone — Each opponent sacrifices an enchantment of their choice");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Glorious Anthem");
        harness.assertNotOnBattlefield(player2, "Glorious Anthem");
        harness.assertInGraveyard(player2, "Glorious Anthem");
    }

    @Test
    @DisplayName("Fear Ray affects creatures you control as it resolves, not ones that arrive later")
    void fearRayOnlyGrantsMenaceToCreaturesPresentWhenItResolves() {
        castBeholder();
        harness.handleListChoice(player1,
                "Fear Ray — Creatures you control gain menace until end of turn");
        Permanent beforeResolution = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        assertThat(gqs.hasKeyword(gd, beforeResolution, Keyword.MENACE)).isFalse();

        harness.passBothPriorities();
        Permanent afterResolution = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, beforeResolution, Keyword.MENACE)).isTrue();
        assertThat(gqs.hasKeyword(gd, afterResolution, Keyword.MENACE)).isFalse();
    }

    @Test
    @DisplayName("After Fear Ray, your creature can't be blocked by one creature but can be blocked by two")
    void fearRayMenaceRequiresTwoBlockers() {
        addCreatureReady(player1, new GrizzlyBears());
        Permanent firstBlocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent secondBlocker = addCreatureReady(player2, new GrizzlyBears());

        castBeholder();
        harness.handleListChoice(player1,
                "Fear Ray — Creatures you control gain menace until end of turn");
        harness.passBothPriorities();
        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("two or more creatures");
        assertThat(firstBlocker.isBlocking()).isFalse();

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0), new BlockerAssignment(1, 0))));
        assertThat(firstBlocker.isBlocking()).isTrue();
        assertThat(secondBlocker.isBlocking()).isTrue();
    }

    private void castBeholder() {
        harness.setHand(player1, List.of(new BalefulBeholder()));
        harness.addMana(player1, ManaColor.BLACK, 6);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }
}
