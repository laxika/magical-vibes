package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaSpentOnCast;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.amount.TreasureManaSpentToCast;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * What was paid to cast a spell is recorded under its physical card's id, which the spell keeps whichever face is up
 * (CR 712.8c); {@link AmountEvaluationService} and {@link ConditionEvaluationService} read it for a permanent that
 * entered showing its back face.
 */
class SpellPaymentCardIdTest {

    private AmountEvaluationService amountEvaluationService;
    private ConditionEvaluationService conditionEvaluationService;
    private GameData gd;
    private UUID controllerId;

    @BeforeEach
    void setUp() {
        PredicateEvaluationService predicateEvaluationService = mock(PredicateEvaluationService.class);
        GameQueryService gameQueryService = mock(GameQueryService.class);
        amountEvaluationService = new AmountEvaluationService(predicateEvaluationService, gameQueryService);
        conditionEvaluationService = new ConditionEvaluationService(gameQueryService, predicateEvaluationService);
        controllerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
    }

    @Test
    @DisplayName("A permanent showing its back face reads the Treasure mana spent on the spell it was")
    void backFacePermanentReadsPhysicalCardPayment() {
        Card physical = card("Front");
        Card backFace = card("Back");
        Permanent permanent = new Permanent(physical);
        permanent.setCard(backFace);
        permanent.setManaSpentOnCast(new ManaSpentOnCast(Map.of(), 0, 2, 2, 0, 0));

        assertThat(amountEvaluationService.evaluate(gd, new TreasureManaSpentToCast(),
                AmountContext.forEnteringPermanent(controllerId, permanent, 0))).isEqualTo(2);
        assertThat(conditionEvaluationService.isMet(gd,
                new com.github.laxika.magicalvibes.model.condition.TreasureManaSpentToCast(),
                ConditionContext.forPermanent(permanent, controllerId))).isTrue();
    }

    @Test
    @DisplayName("A permanent that wasn't cast doesn't read a payment recorded for a spell with its card")
    void uncastPermanentReadsNoPayment() {
        Card physical = card("Front");
        Card backFace = card("Back");
        Permanent permanent = new Permanent(physical);
        permanent.setCard(backFace);
        gd.addSpellCastTreasureManaSpent(physical.getId(), 2);
        gd.addSpellCastTreasureManaSpent(backFace.getId(), 2);

        assertThat(amountEvaluationService.evaluate(gd, new TreasureManaSpentToCast(),
                AmountContext.forEnteringPermanent(controllerId, permanent, 0))).isZero();
    }

    @Test
    @DisplayName("A spell with its back face up reads its physical card's payment without a source permanent")
    void backFaceSpellReadsPhysicalCardPaymentWithoutSourcePermanent() {
        Card physical = card("Front");
        physical.setBackFaceCard(card("Back"));
        Card spell = physical.createRuntimeCopyWithFace(physical.getBackFaceCard());
        gd.addSpellCastTreasureManaSpent(physical.getId(), 2);

        assertThat(amountEvaluationService.evaluate(gd, new TreasureManaSpentToCast(),
                AmountContext.forCasting(controllerId, 0, spell))).isEqualTo(2);
        assertThat(conditionEvaluationService.isMet(gd,
                new com.github.laxika.magicalvibes.model.condition.TreasureManaSpentToCast(),
                ConditionContext.forCard(spell, controllerId))).isTrue();
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        return card;
    }
}
