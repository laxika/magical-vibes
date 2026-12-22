package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FaerieDreamthief;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AlelaCunningConqueror.class, FaerieDreamthief.class, GrizzlyBears.class, Shock.class})
class AlelaCunningConquerorTest extends BaseCardTest {

    @Test
    @DisplayName("The first spell during an opponent's turn creates a black Faerie Rogue")
    void firstSpellDuringOpponentsTurnCreatesFaerie() {
        harness.addToBattlefield(player1, new AlelaCunningConqueror());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Faerie Rogue");
        assertThat(token.getCard().getPower()).isEqualTo(1);
        assertThat(token.getCard().getToughness()).isEqualTo(1);
        assertThat(token.getCard().getColor()).isEqualTo(CardColor.BLACK);
        assertThat(token.getCard().getSubtypes())
                .containsExactlyInAnyOrder(CardSubtype.FAERIE, CardSubtype.ROGUE);
        assertThat(gqs.hasKeyword(gd, token, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Alela creates only one token for the first spell during an opponent's turn")
    void onlyFirstSpellCreatesFaerie() {
        harness.addToBattlefield(player1, new AlelaCunningConqueror());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Faerie Rogue")).isEqualTo(1);
    }

    @Test
    @DisplayName("Faerie combat damage goads a creature controlled by the damaged player")
    void faerieCombatDamageGoadsDamagedPlayersCreature() {
        addCreatureReady(player1, new AlelaCunningConqueror());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(player1, List.of(0));
        resolveCombat();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(target.getId());
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        assertThat(als.getMustAttackRequirementCount(gd, target)).isEqualTo(1);
    }

    @Test
    @DisplayName("The first spell cast during its controller's own turn creates no token")
    void spellDuringOwnTurnCreatesNoFaerie() {
        harness.addToBattlefield(player1, new AlelaCunningConqueror());
        prepareMainPhase(player1);
        castShock(player1, player2);

        assertThat(countPermanents(player1, "Faerie Rogue")).isZero();
    }

    @Test
    @DisplayName("An opponent's first spell during their own turn creates no token")
    void opponentsSpellCreatesNoFaerie() {
        harness.addToBattlefield(player1, new AlelaCunningConqueror());
        prepareMainPhase(player2);
        castShock(player2, player1);

        assertThat(countPermanents(player1, "Faerie Rogue")).isZero();
        assertThat(countPermanents(player2, "Faerie Rogue")).isZero();
    }

    @Test
    @DisplayName("A spell cast before Alela entered counts, so the second spell of the turn creates no token")
    void spellCastBeforeAlelaEnteredCounts() {
        prepareMainPhase(player2);
        castShock(player1, player2);
        harness.addToBattlefield(player1, new AlelaCunningConqueror());
        castShock(player1, player2);

        assertThat(countPermanents(player1, "Faerie Rogue")).isZero();
    }

    @Test
    @DisplayName("The token is created even though the spell that triggered Alela is still on the stack")
    void tokenIsCreatedBeforeTheSpellResolves() {
        harness.addToBattlefield(player1, new AlelaCunningConqueror());
        prepareMainPhase(player2);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Faerie Rogue")).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @CardUsed({AlelaCunningConqueror.class, FaerieDreamthief.class, GrizzlyBears.class})
    @DisplayName("Two Faeries dealing combat damage together goad only one creature")
    void twoFaeriesTriggerOnce() {
        addCreatureReady(player1, new AlelaCunningConqueror());
        addCreatureReady(player1, new FaerieDreamthief());
        Permanent first = addCreatureReady(player2, new GrizzlyBears());
        Permanent second = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(player1, List.of(0, 1));
        resolveCombat();
        harness.handlePermanentChosen(player1, first.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        harness.assertLife(player2, 17);
        assertThat(gqs.isGoaded(gd, first)).isTrue();
        assertThat(gqs.isGoaded(gd, second)).isFalse();
    }

    @Test
    @CardUsed({AlelaCunningConqueror.class, FaerieDreamthief.class, GrizzlyBears.class})
    @DisplayName("Another Faerie dealing combat damage goads a creature while Alela stays home")
    void anotherFaerieTriggers() {
        addCreatureReady(player1, new AlelaCunningConqueror());
        addCreatureReady(player1, new FaerieDreamthief());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(player1, List.of(1));
        resolveCombat();
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        assertThat(gqs.isGoaded(gd, target)).isTrue();
    }

    @Test
    @DisplayName("Combat damage from a creature that isn't a Faerie goads nothing")
    void nonFaerieDoesNotTrigger() {
        addCreatureReady(player1, new AlelaCunningConqueror());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        target.tap();

        declareAttackers(player1, List.of(1));
        resolveCombat();
        resolveAllTriggers();

        harness.assertLife(player2, 18);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(gqs.isGoaded(gd, target)).isFalse();
    }

    @Test
    @DisplayName("The goad ability is removed when the damaged player controls no creature")
    void noLegalTargetRemovesTheAbility() {
        Permanent alela = addCreatureReady(player1, new AlelaCunningConqueror());

        declareAttackers(player1, List.of(0));
        resolveCombat();
        resolveAllTriggers();

        harness.assertLife(player2, 18);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gqs.isGoaded(gd, alela)).isFalse();
    }

    private void prepareMainPhase(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void castShock(Player caster, Player target) {
        harness.setHand(caster, List.of(new Shock()));
        harness.addMana(caster, ManaColor.RED, 1);
        harness.castInstant(caster, 0, target.getId());
        resolveAllTriggers();
    }
}
