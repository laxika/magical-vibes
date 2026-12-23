package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayHaveItEnterTappedEffect;
import com.github.laxika.magicalvibes.model.effect.RevealSubtypeOrEntersWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.TributeEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PendingMayAbilityEntryRequestCopyTest {

    private final Permanent entering = new Permanent(new Card());
    private final BattlefieldEntryRequest request = new BattlefieldEntryRequest(UUID.randomUUID(), entering,
            Set.of(), List.of(), 0, false, List.of(), 0, null, null, null, null);

    @Test
    @DisplayName("A copied tribute question pauses a copy of the entering permanent, with its counters")
    void tributeQuestionCopiesItsPausedEntry() {
        PendingMayAbility copy = ask(new TributeEffect(3).forEntry(request)).deepCopyEntryRequests();

        TributeEffect copied = (TributeEffect) copy.effects().getFirst();
        assertThat(copied.counterCount()).isEqualTo(3);
        assertThat(copied.entryRequest().permanent()).isNotSameAs(entering);
        assertThat(copied.entryRequest().permanent().getId()).isEqualTo(entering.getId());
    }

    @Test
    @DisplayName("A copied \"have it enter tapped\" question pauses a copy of the entering permanent")
    void enterTappedQuestionCopiesItsPausedEntry() {
        MayHaveItEnterTappedEffect question = MayHaveItEnterTappedEffect.ifYouDo(new DrawCardEffect(1))
                .forEntry(request);

        PendingMayAbility copy = ask(question).deepCopyEntryRequests();

        MayHaveItEnterTappedEffect copied = (MayHaveItEnterTappedEffect) copy.effects().getFirst();
        assertThat(copied.ifYouDo()).isEqualTo(question.ifYouDo());
        assertThat(copied.entryRequest().permanent()).isNotSameAs(entering);
        assertThat(copied.entryRequest().permanent().getId()).isEqualTo(entering.getId());
    }

    @Test
    @DisplayName("A copied \"reveal a card for a counter\" question pauses a copy of the entering permanent")
    void revealQuestionCopiesItsPausedEntry() {
        PendingMayAbility copy = ask(new RevealSubtypeOrEntersWithCountersEffect(CardSubtype.DRAGON,
                CounterType.PLUS_ONE_PLUS_ONE, 1).forEntry(request)).deepCopyEntryRequests();

        RevealSubtypeOrEntersWithCountersEffect copied =
                (RevealSubtypeOrEntersWithCountersEffect) copy.effects().getFirst();
        assertThat(copied.subtypes()).containsExactly(CardSubtype.DRAGON);
        assertThat(copied.entryRequest().permanent()).isNotSameAs(entering);
        assertThat(copied.entryRequest().permanent().getId()).isEqualTo(entering.getId());
    }

    private static PendingMayAbility ask(CardEffect effect) {
        return new PendingMayAbility(new Card(), UUID.randomUUID(), List.of(effect), GameText.plain("Pay tribute?"));
    }
}
