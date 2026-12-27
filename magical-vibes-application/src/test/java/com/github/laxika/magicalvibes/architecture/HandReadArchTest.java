package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetPredicateEvaluationService;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaFieldAccess;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * A spell's cost is determined after it left the hand it is cast from (CR 601.2a, 601.2f), so it is priced as though
 * that hand were one card smaller. {@link LayerSystemService#handOf} answers for that hand; the live
 * {@code GameData.playerHands} doesn't. Whatever judges an amount, a condition, a filter, a static ability or a cost
 * change can be asked while a spell is priced, so none of it may read the live map.
 */
class HandReadArchTest {

    private static final Set<Class<?>> JUDGES = Set.of(AmountEvaluationService.class, ConditionEvaluationService.class,
            PredicateEvaluationService.class, TargetPredicateEvaluationService.class, GameQueryService.class,
            LayerSystemService.class);

    private static final Set<String> JUDGE_PACKAGES = Set.of(
            "com.github.laxika.magicalvibes.service.effect.staticfx",
            "com.github.laxika.magicalvibes.service.cast.costmod");

    private static boolean isJudge(JavaClass type) {
        String outermost = type.getName().replaceAll("\\$.*", "");
        return JUDGES.stream().anyMatch(judge -> judge.getName().equals(outermost))
                || outermost.endsWith("ConditionEvaluator")
                || JUDGE_PACKAGES.contains(type.getPackageName());
    }

    private static boolean readsLiveHands(JavaFieldAccess access) {
        return access.getTargetOwner().isEquivalentTo(GameData.class) && access.getName().equals("playerHands")
                && !(access.getOriginOwner().isEquivalentTo(LayerSystemService.class)
                && access.getOrigin().getName().equals("handOf"));
    }

    @Test
    @DisplayName("Amounts, conditions, filters, static abilities and cost changes read hands through LayerSystemService.handOf")
    void judgesReadHandsThroughTheAccessor() {
        JavaClasses classes = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.github.laxika.magicalvibes.service");

        noClasses().that(DescribedPredicate.describe("judge what a spell's price can depend on",
                        HandReadArchTest::isJudge))
                .should().accessFieldWhere(DescribedPredicate.describe("the live hands", HandReadArchTest::readsLiveHands))
                .because("a spell being priced has left its hand; LayerSystemService.handOf leaves it out")
                .check(classes);
    }
}
