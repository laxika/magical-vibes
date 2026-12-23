package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.condition.CastDuringMainPhase;
import com.github.laxika.magicalvibes.model.condition.WasCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.CastFromZone;
import com.github.laxika.magicalvibes.model.condition.CastNotFromHand;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link CastFromZone} and {@link CastNotFromHand} as {@link ConditionEvaluationService} judges them for a hand: only the
 * caster's own hand counts as "your hand", so a spell cast from another player's hand (Sen Triplets), or the permanent it
 * made, wasn't cast from hand.
 */
@ExtendWith(MockitoExtension.class)
class ConditionEvaluationServiceCastFromHandTest {

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    private ConditionEvaluationService service;
    private GameData gd;
    private UUID casterId;
    private UUID otherPlayerId;

    @BeforeEach
    void setUp() {
        service = new ConditionEvaluationService(gameQueryService, predicateEvaluationService);
        casterId = UUID.randomUUID();
        otherPlayerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", casterId, "Player1");
    }

    @Test
    @DisplayName("A spell cast from its caster's hand was cast from hand")
    void spellFromOwnHandIsCastFromHand() {
        ConditionContext ctx = ConditionContext.forStackEntry(spellFromHand(null));

        assertThat(service.isMet(gd, new CastFromZone(Zone.HAND), ctx)).isTrue();
        assertThat(service.isMet(gd, new CastNotFromHand(), ctx)).isFalse();
    }

    @Test
    @DisplayName("A spell cast from another player's hand wasn't cast from its caster's hand")
    void spellFromAnotherPlayersHandIsNotCastFromHand() {
        ConditionContext ctx = ConditionContext.forStackEntry(spellFromHand(otherPlayerId));

        assertThat(service.isMet(gd, new CastFromZone(Zone.HAND), ctx)).isFalse();
        assertThat(service.isMet(gd, new CastNotFromHand(), ctx)).isTrue();
    }

    @Test
    @DisplayName("A permanent's trigger reads whether its spell was cast from its caster's hand")
    void permanentTriggerReadsCastFromAnotherPlayersHand() {
        Permanent fromOwnHand = castPermanentFromHand(false);
        Permanent fromOtherHand = castPermanentFromHand(true);

        assertThat(service.isMet(gd, new CastFromZone(Zone.HAND), triggerOf(fromOwnHand))).isTrue();
        assertThat(service.isMet(gd, new CastFromZone(Zone.HAND), triggerOf(fromOtherHand))).isFalse();
    }

    @Test
    @DisplayName("A copy of a card cast from exile was cast from there, while a copy put onto the stack wasn't cast")
    void copyOfACardThatWasCastCountsAsCast() {
        StackEntry copy = spellFromHand(null);
        copy.setSourceZone(Zone.EXILE);
        copy.setCopy(true);

        assertThat(service.isMet(gd, new CastFromZone(Zone.EXILE), ConditionContext.forStackEntry(copy))).isFalse();
        assertThat(service.isMet(gd, new CastNotFromHand(), ConditionContext.forStackEntry(copy))).isFalse();

        copy.setCastCopy(true);

        assertThat(service.isMet(gd, new CastFromZone(Zone.EXILE), ConditionContext.forStackEntry(copy))).isTrue();
        assertThat(service.isMet(gd, new CastNotFromHand(), ConditionContext.forStackEntry(copy))).isTrue();
    }

    @Test
    @DisplayName("A player who gained control of a spell or of what it became didn't cast it")
    void newControllerDidNotCastIt() {
        StackEntry spell = spellFromHand(null);
        spell.setCastDuringMainPhase(true);
        assertThat(service.isMet(gd, new WasCast(true), ConditionContext.forStackEntry(spell))).isTrue();
        assertThat(service.isMet(gd, new CastDuringMainPhase(), ConditionContext.forStackEntry(spell))).isTrue();

        spell.gainControl(otherPlayerId);
        Permanent permanent = castPermanentFromHand(false);
        permanent.setCastControllerId(otherPlayerId);

        assertThat(service.isMet(gd, new WasCast(true), ConditionContext.forStackEntry(spell))).isFalse();
        assertThat(service.isMet(gd, new CastDuringMainPhase(), ConditionContext.forStackEntry(spell))).isFalse();
        assertThat(service.isMet(gd, new CastFromZone(Zone.HAND), ConditionContext.forStackEntry(spell))).isFalse();
        assertThat(service.isMet(gd, new CastFromZone(Zone.HAND), triggerOf(permanent))).isFalse();
    }

    private StackEntry spellFromHand(UUID ownerIdOverride) {
        StackEntry spell = new StackEntry(StackEntryType.SORCERY_SPELL, card(CardType.SORCERY), casterId, "Spell",
                List.of());
        spell.setSourceZone(Zone.HAND);
        spell.setOwnerIdOverride(ownerIdOverride);
        return spell;
    }

    private Permanent castPermanentFromHand(boolean fromAnotherPlayersHand) {
        Permanent permanent = new Permanent(card(CardType.CREATURE));
        permanent.setCast(true);
        permanent.setCastControllerId(casterId);
        permanent.setCastFromZone(Zone.HAND);
        permanent.setCastFromAnotherPlayersHand(fromAnotherPlayersHand);
        return permanent;
    }

    private ConditionContext triggerOf(Permanent permanent) {
        StackEntry trigger = TestStackDoor.triggered(permanent.getCard(), casterId, "Trigger", List.of());
        trigger.setSourcePermanentSnapshot(permanent);
        return ConditionContext.forStackEntry(trigger);
    }

    private static Card card(CardType type) {
        Card card = new Card();
        card.setName("Test Card");
        card.setType(type);
        return card;
    }
}
