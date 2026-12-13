package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.c.CallToTheNetherworld;
import com.github.laxika.magicalvibes.cards.c.CorpulentCorpse;
import com.github.laxika.magicalvibes.cards.f.FieryTemper;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.r.RavensCrime;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.t.ThunderousWrath;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * How the AI pays a madness or miracle cast it accepts when a cost increase (Thalia, Guardian of Thraben) applies to
 * the alternative cost: it taps for the taxed total, not the printed cost.
 */
@DisplayName("AI pays the cost increases of a madness or miracle offer")
class AlternativeCostOfferTaxAiTest extends HardAiDecisionEngineTestSupport {

    @Test
    @DisplayName("Medium AI taps for Thalia's tax on Call to the Netherworld's {0} madness cost and casts it")
    void mediumAiPaysThaliaTaxOnMadnessCast() {
        AiDecisionEngine ai = createMediumAi();
        Card creature = new CorpulentCorpse();
        CallToTheNetherworld call = discardCallToTheNetherworldUnderThalia(creature, 1);

        answerAll(ai);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getId).contains(creature.getId());
        assertThat(gd.playerGraveyards.get(player2.getId())).extracting(Card::getId).containsExactly(call.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Hard AI accepts Fiery Temper's {R} madness cast under Thalia and taps for the tax")
    void hardAiPaysThaliaTaxOnMadnessCast() {
        AiDecisionEngine ai = createHardAi(player2, 20);
        harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
        FieryTemper temper = new FieryTemper();
        harness.setHand(player2, List.of(temper));
        giveLands(Mountain::new, 2);
        harness.setHand(player1, List.of(new RavensCrime()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player2, 0);
        harness.passBothPriorities();
        gd.status = GameStatus.RUNNING;

        answerAll(ai);

        assertThat(gd.findExiledCard(temper.getId())).isNull();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(temper.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Medium AI taps for Thalia's tax on Thunderous Wrath's {R} miracle cost and casts it")
    void mediumAiPaysThaliaTaxOnMiracleCast() {
        AiDecisionEngine ai = createMediumAi();
        harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
        ThunderousWrath wrath = new ThunderousWrath();
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(wrath));
        giveLands(Mountain::new, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);
        gd.status = GameStatus.RUNNING;

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player2.getId()));
        harness.inMutationScope(() -> harness.getPlayerInputService().processNextMayAbility(gd));
        answerAll(ai);
        harness.passBothPriorities();
        answerAll(ai);

        assertThat(gd.playerHands.get(player2.getId())).noneMatch(card -> card.getId().equals(wrath.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId())).allMatch(Permanent::isTapped);
    }

    /**
     * Player1, under its Thalia, makes the AI (player2) discard Call to the Netherworld with Raven's Crime; the madness
     * trigger resolves and offers the cast. The AI controls {@code swamps} untapped Swamps.
     */
    private CallToTheNetherworld discardCallToTheNetherworldUnderThalia(Card creatureInGraveyard, int swamps) {
        harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
        CallToTheNetherworld call = new CallToTheNetherworld();
        harness.setGraveyard(player2, List.of(creatureInGraveyard));
        harness.setHand(player2, List.of(call));
        giveLands(Swamp::new, swamps);
        harness.setHand(player1, List.of(new RavensCrime()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player2, 0);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        gd.status = GameStatus.RUNNING;
        return call;
    }

    private void giveLands(Supplier<Card> land, int count) {
        for (int i = 0; i < count; i++) {
            Permanent permanent = new Permanent(land.get());
            permanent.setSummoningSick(false);
            gd.playerBattlefields.get(player2.getId()).add(permanent);
        }
    }

    /** Lets the AI answer every interaction it is asked, up to a few. */
    private void answerAll(AiDecisionEngine ai) {
        for (int answers = 0; answers < 5 && gd.interaction.activeInteraction() != null
                && player2.getId().equals(gd.interaction.activeInteraction().decidingPlayerId()); answers++) {
            ai.handleEvent(AiDecisionKind.INTERACTION);
        }
    }

    private MediumAiDecisionEngine createMediumAi() {
        FakeConnection aiConn = new FakeConnection("ai-medium-test");
        harness.getSessionManager().registerPlayer(aiConn, player2.getId(), player2.getUsername());
        return new MediumAiDecisionEngine(gd.id, player2, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                harness.getCastingCostService(), harness.getCastingPermissionService(),
                harness.getTargetValidationService(), harness.getTargetLegalityService());
    }
}
