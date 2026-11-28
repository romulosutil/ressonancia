plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.junit)
}

// Opt-in harness knobs given to Gradle (e.g. -Dpt2.ruleset=5.0-T.1 -Dpt2.seeds=400) reach the test JVM.
// Only pt*/PT* names followed by '.' or '_' (pt2.seeds, PT2_SEEDS); none set, nothing changes.
tasks.test {
    val harnessName = Regex("(?i)pt[0-9]*[._].+")
    (providers.systemPropertiesPrefixedBy("pt").get() + providers.systemPropertiesPrefixedBy("PT").get())
        .filterKeys { it.matches(harnessName) }
        .forEach { (name, value) -> systemProperty(name, value) }
    // 0.6.0 Etapa 9 (opt-in): the sidegrade parity harness keeps every measured fight in memory; SIDEGRADE_HEAP (e.g. 8g) raises the
    // test JVM heap for those runs only. Unset = Gradle's default, as before (the battery never sets it).
    providers.environmentVariable("SIDEGRADE_HEAP").orNull?.let { maxHeapSize = it }
}

tasks.register<JavaExec>("botCoordinationProbe") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("br.com.ressonancia.core.BotCoordinationProbe")
    args(rootProject.file(providers.gradleProperty("coordinationOutput").getOrElse(
        "../entregas/evidencias-0.1.21/verificacao/coordination-after.txt")).absolutePath)
    maxHeapSize = "1g"
}

// Historical investigation uses frozen 0.1.21 planning, independent of the shipped bot.
tasks.register<JavaExec>("promotionTargetStudy") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("br.com.ressonancia.core.PromotionTargetStudy")
    args(rootProject.file("../entregas/estudo-promocoes-0.1.21").absolutePath,
        providers.gradleProperty("promotionStudyPhase").getOrElse("exploration"))
    maxHeapSize = "1g"
}

tasks.register<JavaExec>("botPromotionIntegrationProbe") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("br.com.ressonancia.core.BotPromotionIntegrationProbe")
    args(rootProject.file("../entregas/evidencias-0.1.22/comparacao").absolutePath)
    maxHeapSize = "1g"
}

tasks.register<JavaExec>("remainingPromotionIntegrationProbe") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("br.com.ressonancia.core.RemainingPromotionIntegrationProbe")
    args(rootProject.file("../entregas/evidencias-0.1.23/comparacao").absolutePath)
    maxHeapSize = "1g"
}

tasks.register<JavaExec>("windowPromotionIntegrationProbe") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("br.com.ressonancia.core.WindowPromotionIntegrationProbe")
    args(rootProject.file("../entregas/evidencias-0.1.24/comparacao").absolutePath)
    maxHeapSize = "1g"
}

tasks.register<JavaExec>("fourPromotionStudy") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("br.com.ressonancia.core.FourPromotionStudy")
    args(rootProject.file("../entregas/estudo-quatro-promocoes-0.1.24").absolutePath,
        providers.gradleProperty("fourPhase").getOrElse("diagnosis"))
    maxHeapSize = "1g"
}

tasks.register<JavaExec>("eightPromotionStudy") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("br.com.ressonancia.core.EightPromotionStudy")
    args(rootProject.file("../entregas/estudo-oito-promocoes-0.1.23").absolutePath,
        providers.gradleProperty("eightPhase").getOrElse("diagnosis"))
    maxHeapSize = "1g"
}

tasks.register<JavaExec>("remainingPromotionStudy") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("br.com.ressonancia.core.RemainingPromotionStudy")
    args(rootProject.file("../entregas/estudo-promocoes-restantes-0.1.22").absolutePath,
        providers.gradleProperty("remainingPhase").getOrElse("diagnosis"))
    maxHeapSize = "1g"
}

// Opt-in exploration, separate from reference scenarios and the normal test suite.
tasks.register<JavaExec>("kaelBalanceProbe") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("br.com.ressonancia.core.KaelBalanceProbe")
    args(layout.buildDirectory.dir("reports/kael-balance").get().asFile.absolutePath,
        providers.gradleProperty("probeLabel").getOrElse("current"),
        providers.gradleProperty("probeSeeds").getOrElse("32"),
        providers.gradleProperty("probeSeedStart").getOrElse("1"),
        providers.gradleProperty("probeHp").getOrElse("340,420,480,540,600,640,680"),
        providers.gradleProperty("probePolicies").getOrElse("BOT,BOT_PONTE"))
    maxHeapSize = "1g"
}

// Balance 0.1.18: fixed paired exploration + holdout, isolated changes and combined candidate.
tasks.register<JavaExec>("balance018Probe") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("br.com.ressonancia.core.Balance018Probe")
    args(rootProject.file("../entregas/evidencias-0.1.18/balanceamento").absolutePath)
    maxHeapSize = "1g"
}

// Paired exploratory comparison of experimental Impacto and B.3 with one current bot policy.
tasks.register<JavaExec>("impactoComparisonProbe") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("br.com.ressonancia.core.ImpactoComparisonProbe")
    args(rootProject.file("../entregas/evidencias-0.1.20/comparacao").absolutePath)
    maxHeapSize = "1g"
}

// Opt-in PT3 coop playtest harness (restored in the 5.0-T.3 candidate study; D1 §7 P0.1). Not part of :core:test.
// ./gradlew --offline :core:pt3Playtest -Pt3Out=build/reports/pt3 -Pt3Variants=T2,T3-MIN -Pt3Seeds=150 -Pt3SeedStart=1 [-Pt3Noise=0.2]
tasks.register<JavaExec>("pt3Playtest") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("br.com.ressonancia.core.playtest.CoopPlaytestHarness")
    args(layout.projectDirectory.dir(providers.gradleProperty("pt3Out").getOrElse("build/reports/pt3")).asFile.absolutePath,
        providers.gradleProperty("pt3Variants").getOrElse("T2"),
        providers.gradleProperty("pt3Seeds").getOrElse("150"),
        providers.gradleProperty("pt3SeedStart").getOrElse("1"),
        providers.gradleProperty("pt3Pairs").getOrElse("bot+bot,nov+nov,nov+bot,bot+nov,coop+coop,ego+ego,coop+ego,ego+coop,caut+caut,coop+bot,bot+coop,nov+coop,caut+nov,ego+bot"),
        providers.gradleProperty("pt3Camps").getOrElse("descansar,ponte"),
        providers.gradleProperty("pt3Noise").getOrElse("default"),
        providers.gradleProperty("pt3Threads").getOrElse(Runtime.getRuntime().availableProcessors().toString()))
    maxHeapSize = "4g"
}

// Jornada 0.3.0 (5.0-J.1) simulation harness (JourneyPlaytestHarness). Not part of :core:test.
// ./gradlew --offline :core:journeyPlaytest -PjourneyOut=build/reports/journey -PjourneySeeds=100 -PjourneySeedStart=1 \
//     -PjourneyPairs=bot+bot,nov+nov -PjourneyModes=solo,duo -PjourneyDecks=default,random -PjourneyOwned=base,all [-PjourneyNoise=0.2] [-PjourneyKaelPerks=all]
tasks.register<JavaExec>("journeyPlaytest") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("br.com.ressonancia.core.playtest.JourneyPlaytestHarness")
    jvmArgs("-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8")
    args(layout.projectDirectory.dir(providers.gradleProperty("journeyOut").getOrElse("build/reports/journey")).asFile.absolutePath,
        providers.gradleProperty("journeySeeds").getOrElse("50"),
        providers.gradleProperty("journeySeedStart").getOrElse("1"),
        providers.gradleProperty("journeyPairs").getOrElse("bot+bot,nov+nov,coop+coop"),
        providers.gradleProperty("journeyModes").getOrElse("solo,duo"),
        providers.gradleProperty("journeyDecks").getOrElse("default,random"),
        providers.gradleProperty("journeyOwned").getOrElse("base,all"),
        providers.gradleProperty("journeyThreads").getOrElse(Runtime.getRuntime().availableProcessors().toString()),
        providers.gradleProperty("journeyNoise").getOrElse("default"),
        providers.gradleProperty("journeyKaelPerks").getOrElse("off"))
    maxHeapSize = "4g"
}
