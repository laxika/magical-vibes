package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.service.spell.SpellCastFinalizer;
import com.github.laxika.magicalvibes.service.trigger.pipeline.SpellEvents;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Build-time backstop for the one "spell becomes cast" step (CR 601.2i): every cast route, the hand's cast pipeline and
 * each effect that casts a spell while it resolves, hands its spell to {@link SpellCastFinalizer}, which stamps what
 * the spell was cast as, records the cast and emits the cast event. A route that records the cast or emits the event
 * itself skips the finalizer's stamps (the Dragon, Faerie, Mount and modified creature controlled as it was cast, the
 * main phase it was cast in, its becomes-the-target event and the rest).
 */
class SpellCastFinalizerArchTest {

    @Test
    @DisplayName("Only the spell cast finalizer records a spell cast and emits the cast event")
    void onlyTheFinalizerRecordsACast() {
        JavaClasses classes = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .withImportOption(location -> !location.contains("test-fixtures")
                        && !location.contains("testFixtures")
                        && !location.contains("/classes/java/test/"))
                .withImportOption(location -> !location.contains("/com/github/laxika/magicalvibes/cards/"))
                .importPackages("com.github.laxika.magicalvibes");

        noClasses()
                .that().doNotBelongToAnyOf(SpellCastFinalizer.class, SpellEvents.class)
                .should().accessTargetWhere(DescribedPredicate.describe(
                        "record a spell cast (GameData.recordSpellCast) or emit the cast event (SpellEvents.cast)",
                        (JavaAccess<?> access) -> isRecordSpellCast(access) || isCastEvent(access)))
                .because("a spell becomes cast through SpellCastFinalizer.becomesCast, so every cast route gets the "
                        + "same CR 601.2i stamps; put the spell on the stack and call the finalizer instead")
                .check(classes);
    }

    private static boolean isRecordSpellCast(JavaAccess<?> access) {
        return access.getTargetOwner().isEquivalentTo(GameData.class) && access.getName().equals("recordSpellCast");
    }

    private static boolean isCastEvent(JavaAccess<?> access) {
        return access.getTargetOwner().isEquivalentTo(SpellEvents.class) && access.getName().equals("cast");
    }
}
