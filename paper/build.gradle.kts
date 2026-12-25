plugins {
    java
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.19"
}

version = "0.2.0"
java { toolchain.languageVersion.set(JavaLanguageVersion.of(21)) }

sourceSets.main { java.srcDirs("../core/src/main/java", "../common/src/main/java") }

dependencies { paperweight.paperDevBundle("1.21.11-R0.1-SNAPSHOT") }

paperweight.reobfArtifactConfiguration = io.papermc.paperweight.userdev.ReobfArtifactConfiguration.MOJANG_PRODUCTION

tasks.withType<JavaCompile> { options.encoding = "UTF-8" }
tasks.processResources { filteringCharset = "UTF-8" }
