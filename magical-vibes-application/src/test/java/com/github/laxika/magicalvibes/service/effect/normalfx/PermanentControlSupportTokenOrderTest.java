package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingTokenEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PermanentControlSupportTokenOrderTest {

    private final UUID playerId = UUID.randomUUID();
    private final CreateTokenEffect token = new CreateTokenEffect("Soldier", 1, 1, CardColor.WHITE,
            List.of(CardSubtype.SOLDIER), Set.of(), Set.of());
    private GameData gd;
    private StackEntry entry;

    @BeforeEach
    void setUp() {
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        Card source = new Card();
        source.setName("Soldiers");
        entry = new StackEntry(StackEntryType.SORCERY_SPELL, source, playerId, "Soldiers", List.of(token), 0);
    }

    @Test
    @DisplayName("A first run of a creating effect resumes no creator")
    void firstRunResumesNoCreator() {
        gd.rerunCurrentEffectAfterInteraction = true;

        assertThat(PermanentControlSupport.resumedTokenCreator(gd)).isNull();
        assertThat(gd.rerunCurrentEffectAfterInteraction).isTrue();
    }

    @Test
    @DisplayName("A creating effect waits while one of its tokens makes an as-enters choice")
    void waitsForATokensAsEntersChoice() {
        Permanent soldier = new Permanent(new Card());
        gd.pendingBattlefieldEntryBatch = new PermanentChoiceContext.AuraEntryBatchChoice(List.of(), List.of(), false,
                List.of(), PendingTokenEntry.of(orderedEvent(), List.of(new BattlefieldEntryRequest(playerId, soldier,
                Set.of(), List.of(), 0, false, List.of()))));

        assertThat(PermanentControlSupport.awaitsTokenCreationOrder(gd)).isFalse();
        gd.interaction.beginInteraction(new PendingInteraction.ColorChoice(playerId, null, null, null,
                List.of(), GameText.plain("Tapped or untapped?")));

        assertThat(PermanentControlSupport.awaitsTokenCreationOrder(gd)).isTrue();
    }

    @Test
    @DisplayName("A run after an order answer resumes the ordering creator and is no longer marked to run again")
    void runAfterOrderAnswerResumesTheOrderingCreator() {
        gd.orderedTokenCreation = orderedEvent();
        gd.rerunCurrentEffectAfterInteraction = true;

        assertThat(PermanentControlSupport.resumedTokenCreator(gd)).isEqualTo(playerId);
        assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
        assertThat(gd.orderedTokenCreation).isNotNull();
    }

    @Test
    @DisplayName("A creation stopped for its replacement order makes the resolving effect wait to run again")
    void creationStoppedForOrderWaits() {
        gd.effectResolutionDepth = 1;
        gd.resolvingEntry = entry;
        askOrder();

        assertThat(PermanentControlSupport.waitForTokenCreationOrder(gd, entry)).isTrue();
        assertThat(gd.rerunCurrentEffectAfterInteraction).isTrue();
    }

    @Test
    @DisplayName("A creation outside the effect's own resolution does not wait")
    void creationOutsideResolutionDoesNotWait() {
        askOrder();

        assertThat(PermanentControlSupport.waitForTokenCreationOrder(gd, entry)).isFalse();
        assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
    }

    @Test
    @DisplayName("A creation that finished without asking does not wait")
    void finishedCreationDoesNotWait() {
        gd.effectResolutionDepth = 1;
        gd.resolvingEntry = entry;

        assertThat(PermanentControlSupport.waitForTokenCreationOrder(gd, entry)).isFalse();
        assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
    }

    private TokenCreationEvent orderedEvent() {
        return new TokenCreationEvent(playerId, 2, Set.of(), token, 1, 1, "M10", List.of(), true);
    }

    private void askOrder() {
        gd.interaction.beginInteraction(new PendingInteraction.ColorChoice(playerId, null, null,
                new ChoiceContext.ReplacementEffectOrder(orderedEvent(), List.of(), List.of()),
                List.of(), GameText.plain("Order")));
    }
}
