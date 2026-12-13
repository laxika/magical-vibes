package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ReflexiveAbilitySupportTest {

    private static final UUID CONTROLLER_ID = UUID.randomUUID();
    private static final List<CardEffect> EFFECTS = List.of(new DrawCardEffect(1));

    @Test
    @DisplayName("An accepted \"you may\" resolves under the gain its source gained the asking ability through")
    void mayAbilityRecordKeepsTheGainLink() {
        Card card = new Card();
        PendingMayAbility ability = new PendingMayAbility(card, CONTROLLER_ID, EFFECTS, GameText.plain("Draw?"))
                .withGainLink("gained:lender");

        StackEntry record = ReflexiveAbilitySupport.mayAbilityRecord(ability, EFFECTS, "Draw", null, 0);

        assertThat(record.getGainLink()).isEqualTo("gained:lender");
    }

    @Test
    @DisplayName("An accepted \"you may\" of an ability of the source's own resolves under no gain")
    void mayAbilityRecordOfOwnAbilityHasNoGainLink() {
        Card card = new Card();
        PendingMayAbility ability = new PendingMayAbility(card, CONTROLLER_ID, EFFECTS, GameText.plain("Draw?"));

        StackEntry record = ReflexiveAbilitySupport.mayAbilityRecord(ability, EFFECTS, "Draw", null, 0);

        assertThat(record.getGainLink()).isNull();
    }
}
