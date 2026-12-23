package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.b.BaithookAngler;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RimrockKnight;
import com.github.laxika.magicalvibes.cards.s.SaguWildling;
import com.github.laxika.magicalvibes.cards.v.ValentinDeanOfTheVein;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link CopySupport#createCardCopyToCast}: a copy of a card to be cast keeps a modal double-faced card's back face, so
 * its caster may choose either face (CR 712.8b).
 */
class CopySupportCardCopyToCastTest {

    private final CopySupport copySupport = new CopySupport();

    @Test
    @DisplayName("A copy of a modal double-faced card keeps its back face")
    void modalDoubleFacedCopyKeepsItsBackFace() {
        Card valentin = new ValentinDeanOfTheVein();

        Card copy = copySupport.createCardCopyToCast(valentin);

        assertThat(copy.getId()).isNotEqualTo(valentin.getId());
        assertThat(copy.isModalDoubleFaced()).isTrue();
        assertThat(copy.getBackFaceCard()).isSameAs(valentin.getBackFaceCard());
    }

    @Test
    @DisplayName("A copy of a card with an Adventure or an Omen keeps it")
    void insetSpellIsKept() {
        for (Card original : List.of(new RimrockKnight(), new SaguWildling())) {
            Card copy = copySupport.createCardCopyToCast(original);

            assertThat(copy.isModalDoubleFaced()).isFalse();
            assertThat(copy.hasInsetSpell()).isTrue();
            assertThat(copy.getBackFaceCard()).isSameAs(original.getBackFaceCard());
        }
    }

    @Test
    @DisplayName("A copy of a single-faced card gets no back face")
    void otherCopyGetsNoBackFace() {
        Card copy = copySupport.createCardCopyToCast(new GrizzlyBears());

        assertThat(copy.isModalDoubleFaced()).isFalse();
        assertThat(copy.getBackFaceCard()).isNull();
    }

    @Test
    @DisplayName("The copy of a double-faced permanent spell has both faces, each a token once it resolves")
    void permanentSpellCopyHasBothFaces() {
        BaithookAngler angler = new BaithookAngler();
        angler.setName("Baithook Angler");
        angler.getBackFaceCard().setName("Hook-Haunt Drifter");
        StackEntry spell = new StackEntry(StackEntryType.CREATURE_SPELL, angler, UUID.randomUUID(),
                "Hook-Haunt Drifter", List.of());
        spell.setCastCard(angler.getBackFaceCard());
        spell.setCastTransformed(true);

        Card token = copySupport.createTokenCopyCard(spell);

        assertThat(token.isToken()).isTrue();
        assertThat(token.getName()).isEqualTo("Baithook Angler");
        assertThat(token.getBackFaceCard().getName()).isEqualTo("Hook-Haunt Drifter");
        assertThat(token.getBackFaceCard().isToken()).isTrue();
    }
}
