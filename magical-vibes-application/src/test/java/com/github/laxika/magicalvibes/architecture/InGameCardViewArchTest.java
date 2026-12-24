package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Keeps new prompts and projections from showing a card in a game with its printed values: {@link CardViewFactory} knows
 * only the printed card, so whoever calls it has to add the perpetual changes and the color chosen for a commander, which
 * are kept in {@code GameData}. The few methods that do are listed here; everything else in the engine calls them.
 */
class InGameCardViewArchTest {

    private static final Set<String> PRINTED_VIEW_METHODS = Set.of("create", "createForGraveyard");

    /** Methods, as {@code SimpleClassName#method}, that may build a card's printed view. */
    private static final Set<String> ALLOWED_METHODS = Set.of(
            "GameViewProjectionFactory#inGameCardView", // adds the in-game characteristics
            "GameViewProjectionFactory#getGraveyardViews", // adds the in-game characteristics
            "GameViewProjectionFactory#getRevealedOpponentHand", // adds the in-game characteristics
            "GameViewProjectionFactory#createHandCardView", // adds the in-game characteristics
            "InteractionPromptProjectionRegistry#cardView", // adds the in-game characteristics
            "InteractionPromptProjectionRegistry#projectPermanentChoice", // adds what is public of a card
            "PrivateInformationProjectionFactory#createReveal", // adds the in-game characteristics
            "PlanechaseViewService#create" // a face-up planar card, which nothing changes perpetually
    );

    private static boolean isAllowed(JavaAccess<?> access) {
        String outermost = access.getOriginOwner().getName().replaceAll("\\$.*", "");
        String method = access.getOrigin().getName().replaceAll("^lambda\\$(.*)\\$\\d+$", "$1");
        return ALLOWED_METHODS.contains(outermost.substring(outermost.lastIndexOf('.') + 1) + "#" + method);
    }

    @Test
    @DisplayName("Engine code builds the view of a card in a game through the methods that add its in-game characteristics")
    void engineShowsCardsAsTheyAreInTheGame() {
        JavaClasses classes = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .withImportOption(location -> !location.contains("test-fixtures")
                        && !location.contains("testFixtures")
                        && !location.contains("/classes/java/test/"))
                .importPackages("com.github.laxika.magicalvibes.service");

        noClasses()
                .should().accessTargetWhere(DescribedPredicate.describe(
                        "build a card's printed view (a call or a method reference)",
                        (JavaAccess<?> access) -> access.getTargetOwner().isEquivalentTo(CardViewFactory.class)
                                && PRINTED_VIEW_METHODS.contains(access.getName())
                                && !isAllowed(access)))
                .because("CardViewFactory shows only the printed card; use InteractionPromptProjectionRegistry.cardView in a "
                        + "prompt, GameViewProjectionFactory.withPerpetualCharacteristics elsewhere, or "
                        + "withPublicCharacteristics where the card may be hidden by now")
                .check(classes);
    }
}
