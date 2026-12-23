package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.AlternativeCostKind;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("A copy of a spell keeps the costs paid for the original")
class CopySupportCastDecisionsCopyTest {

    private final CopySupport copySupport = new CopySupport();

    private final StackEntry original = new StackEntry(StackEntryType.CREATURE_SPELL, card("Spell"),
            UUID.randomUUID(), "Spell", List.of());

    private StackEntry copy() {
        return copySupport.createCopyStackEntry(original, copySupport.createCopyCard(original.getCard()),
                original.getControllerId(), original.getTargetId());
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    @Test
    @DisplayName("Which alternative cost was paid is copied")
    void alternativeCostsAreCopied() {
        original.setAlternativeCost(AlternativeCostKind.OTHER);
        original.setEvoked(true);
        original.setProwl(true);
        original.setSpectacle(true);
        original.setMadness(true);
        original.setOverloaded(true);
        original.setCastWithWarp(true);
        original.setWebSlingingReturnedCreatureManaValue(3);

        StackEntry copy = copy();

        assertThat(copy.isAlternateCost()).isTrue();
        assertThat(copy.isEvoked()).isTrue();
        assertThat(copy.isProwl()).isTrue();
        assertThat(copy.isSpectacle()).isTrue();
        assertThat(copy.isMadness()).isTrue();
        assertThat(copy.isOverloaded()).isTrue();
        assertThat(copy.isCastWithWarp()).isTrue();
        assertThat(copy.getWebSlingingReturnedCreatureManaValue()).isEqualTo(3);
        assertThat(copy.isEntersTapped()).isFalse();
    }

    @Test
    @DisplayName("A sneak spell's copy enters tapped and attacking what the original does")
    void sneakIsCopiedWithWhatItAttacks() {
        UUID attacked = UUID.randomUUID();
        original.setSneak(true);
        original.setEntersTapped(true);
        original.setAttackedTargetId(attacked);

        StackEntry copy = copy();

        assertThat(copy.isSneak()).isTrue();
        assertThat(copy.isEntersTapped()).isTrue();
        assertThat(copy.getAttackedTargetId()).isEqualTo(attacked);
    }

    @Test
    @DisplayName("An effect that makes only the original enter tapped isn't copied")
    void enteringTappedByAnotherEffectIsNotCopied() {
        original.setEntersTapped(true);

        assertThat(copy().isEntersTapped()).isFalse();
    }

    @Test
    @DisplayName("The objects used to pay the original's costs are the copy's too")
    void objectsUsedToPayAreCopied() {
        Card sacrificed = card("Sacrificed");
        Card exiled = card("Exiled");
        Card delved = card("Delved");
        Card revealed = card("Revealed");
        original.setSacrificedCardId(sacrificed.getId());
        original.setSacrificedCard(sacrificed);
        original.setSacrificedPower(4);
        original.setSacrificedToughness(5);
        original.setExiledCostCardId(exiled.getId());
        original.setExiledCostCardSnapshot(exiled);
        original.setDelvedCardIds(List.of(delved.getId()));
        original.setDelvedCards(List.of(delved));
        original.setRevealedPowerCostCard(revealed);
        original.setRevealedPowerCostCardLastKnownPower(6);

        StackEntry copy = copy();

        assertThat(copy.getSacrificedCardId()).isEqualTo(sacrificed.getId());
        assertThat(copy.getSacrificedCard()).isSameAs(sacrificed);
        assertThat(copy.getSacrificedPower()).isEqualTo(4);
        assertThat(copy.getSacrificedToughness()).isEqualTo(5);
        assertThat(copy.getExiledCostCardId()).isEqualTo(exiled.getId());
        assertThat(copy.getExiledCostCardSnapshot()).isSameAs(exiled);
        assertThat(copy.getDelvedCardIds()).containsExactly(delved.getId());
        assertThat(copy.getDelvedCards()).containsExactly(delved);
        assertThat(copy.getRevealedPowerCostCard()).isSameAs(revealed);
        assertThat(copy.getRevealedPowerCostCardLastKnownPower()).isEqualTo(6);
    }

    @Test
    @DisplayName("The card beheld and exiled, with its exile stay, is kept by a spell copy and by a simulation's copy")
    void beheldCardAndItsExileStayAreCopied() {
        Card beheld = card("Beheld");
        UUID ownerId = UUID.randomUUID();
        original.setBeheldCard(beheld);
        original.setBeheldCardOwnerId(ownerId);
        original.setBeheldCardExileEntryVersion(4);

        assertThat(List.of(copy(), new StackEntry(original))).allSatisfy(copy -> {
            assertThat(copy.getBeheldCard()).isSameAs(beheld);
            assertThat(copy.getBeheldCardOwnerId()).isEqualTo(ownerId);
            assertThat(copy.getBeheldCardExileEntryVersion()).isEqualTo(4);
        });
    }
}
