package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.CardCatalog;
import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.cards.CatalogEntry;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LisetteDeanOfTheRoot;
import com.github.laxika.magicalvibes.cards.v.ValentinDeanOfTheVein;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.OracleData;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@link DiscordRandomCardCopyEffectHandler}'s name pool: a modal double-faced card's nonland back face has a name
 * that may be chosen (CR 712.16), and the copy of a card with that name has only that face's characteristics.
 */
class DiscordRandomCardCopyEffectHandlerTest {

    private static final String VALENTIN = "Valentin, Dean of the Vein";
    private static final String LISETTE = "Lisette, Dean of the Root";

    private final CardCatalog cardCatalog = mock(CardCatalog.class);
    private final DiscordRandomCardCopyEffectHandler handler = new DiscordRandomCardCopyEffectHandler(
            cardCatalog, new CopySupport(), mock(ExileService.class), mock(ExileSupport.class),
            mock(GameLogService.class));

    @BeforeAll
    static void registerOracleData() {
        Card.registerOracleIfAbsent(ValentinDeanOfTheVein.class.getSimpleName(),
                oracle(VALENTIN, CardType.CREATURE, "{B}"));
        Card.registerOracleIfAbsent(LisetteDeanOfTheRoot.class.getSimpleName(),
                oracle(LISETTE, CardType.CREATURE, "{2}{G}{G}"));
    }

    @Test
    @DisplayName("Offers both names of a modal double-faced card")
    void offersBothFacesOfModalDoubleFacedCard() {
        when(cardCatalog.getEntries()).thenReturn(List.of(new CatalogEntry(valentinPrinting(),
                oracle(VALENTIN, CardType.CREATURE, "{B}"), oracle(LISETTE, CardType.CREATURE, "{2}{G}{G}"))));

        assertThat(handler.nonlandNamePool()).extracting(DiscordRandomCardCopyEffectHandler.CardName::backFace)
                .containsExactly(false, true);
    }

    @Test
    @DisplayName("Doesn't offer a land back face's name, nor the back face of a card that isn't modal")
    void skipsLandAndNonModalBackFaces() {
        when(cardCatalog.getEntries()).thenReturn(List.of(
                new CatalogEntry(valentinPrinting(), oracle(VALENTIN, CardType.CREATURE, "{B}"),
                        oracle(LISETTE, CardType.LAND, null)),
                new CatalogEntry(new CardPrinting("M10", "189", GrizzlyBears.class.getName(),
                        GrizzlyBears.class.getSimpleName(), true, GrizzlyBears::new),
                        oracle("Grizzly Bears", CardType.CREATURE, "{1}{G}"),
                        oracle("Bear Back", CardType.CREATURE, "{1}"))));

        assertThat(handler.nonlandNamePool()).extracting(DiscordRandomCardCopyEffectHandler.CardName::backFace)
                .containsExactly(false, false);
    }

    @Test
    @DisplayName("A copy with a back face's name is that face alone, and one with the front face's name has no back face")
    void copyHasOnlyTheNamedFace() {
        Card back = handler.copyNamed(new DiscordRandomCardCopyEffectHandler.CardName(valentinPrinting(), true));
        Card front = handler.copyNamed(new DiscordRandomCardCopyEffectHandler.CardName(valentinPrinting(), false));

        assertThat(back.getName()).isEqualTo(LISETTE);
        assertThat(back.getManaCost()).isEqualTo("{2}{G}{G}");
        assertThat(back.getBackFaceCard()).isNull();
        assertThat(front.getName()).isEqualTo(VALENTIN);
        assertThat(front.getBackFaceCard()).isNull();
    }

    private static CardPrinting valentinPrinting() {
        return new CardPrinting("STX", "161", ValentinDeanOfTheVein.class.getName(),
                ValentinDeanOfTheVein.class.getSimpleName(), true, ValentinDeanOfTheVein::new);
    }

    private static OracleData oracle(String name, CardType type, String manaCost) {
        return new OracleData(name, type, Set.of(), manaCost, null, List.of(), List.of(),
                Set.of(), List.of(), null, null, null, Set.of(), null, null, null, null);
    }
}
