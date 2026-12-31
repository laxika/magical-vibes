package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PerpetualChangesTest {

    private final GameData gameData = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "player");
    private final UUID cardId = UUID.randomUUID();

    @Test
    @DisplayName("A card nothing changed has no entry, also after changes that cancel out")
    void noEntryWithoutChanges() {
        assertThat(gameData.perpetual(cardId)).isSameAs(PerpetualChanges.NONE);

        gameData.changePerpetually(cardId, changes -> changes.withGenericCostIncrease(-2));
        assertThat(gameData.perpetualChanges).containsKey(cardId);
        gameData.changePerpetually(cardId, changes -> changes.withGenericCostIncrease(0));

        assertThat(gameData.perpetualChanges).isEmpty();
    }

    @Test
    @DisplayName("Boosts add up, and a boost that cancels an earlier one is still a change")
    void boostsAddUp() {
        PerpetualChanges changes = PerpetualChanges.NONE.boosted(2, 1).boosted(-2, -1);

        assertThat(changes.powerToughnessModifier()).isEqualTo(new CardPowerToughnessModifier(0, 0));
    }

    @Test
    @DisplayName("Regaining a lost keyword ends the loss; regaining one it has gives another instance")
    void regainingKeywords() {
        PerpetualChanges lost = PerpetualChanges.NONE.gainKeywords(Set.of(Keyword.EXALTED))
                .regainKeyword(Keyword.EXALTED, true).loseKeyword(Keyword.EXALTED);
        assertThat(lost.lostKeywords()).containsExactly(Keyword.EXALTED);
        assertThat(lost.extraKeywordInstances()).isEmpty();

        PerpetualChanges regained = lost.regainKeyword(Keyword.EXALTED, true);
        assertThat(regained.lostKeywords()).isEmpty();
        assertThat(regained.extraKeywordInstances()).isEmpty();

        assertThat(regained.regainKeyword(Keyword.EXALTED, true).regainKeyword(Keyword.EXALTED, true)
                .extraKeywordInstances()).containsEntry(Keyword.EXALTED, 2);
        assertThat(regained.regainKeyword(Keyword.FLYING, false)).isSameAs(regained);
    }

    @Test
    @DisplayName("Becoming a creature type takes the creature types it gained before and keeps its other subtypes")
    void losingCreatureTypes() {
        PerpetualChanges changes = PerpetualChanges.NONE
                .gainSubtypes(Set.of(CardSubtype.GOBLIN, CardSubtype.FOOD)).loseCreatureTypes();

        assertThat(changes.creatureTypesReplaced()).isTrue();
        assertThat(changes.subtypes()).containsExactly(CardSubtype.FOOD);
    }

    @Test
    @DisplayName("A mana cost the card becomes takes the place of what it incorporated before")
    void newManaCostDropsIncorporatedMana() {
        Card card = new Card();
        gameData.changePerpetually(card.getId(), changes -> changes.incorporate(new ManaCost("{R}")));

        gameData.setPerpetualManaCost(card, "{5}");

        assertThat(gameData.perpetual(card.getId()).manaCostIncrease()).isNull();
        assertThat(gameData.perpetual(card.getId()).manaCost())
                .isEqualTo(new PerpetualChanges.ReplacedManaCost(null, "{5}"));
    }

    @Test
    @DisplayName("Gained effects keep their order and stack")
    void gainedEffectsStack() {
        PerpetualChanges changes = PerpetualChanges.NONE.gainBattlefieldEffects(List.of(new DrawCardEffect(1)))
                .gainBattlefieldEffects(List.of(new DrawCardEffect(2), new DrawCardEffect(1)));

        assertThat(changes.battlefieldEffects())
                .containsExactly(new DrawCardEffect(1), new DrawCardEffect(2), new DrawCardEffect(1));
    }
}
