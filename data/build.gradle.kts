import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
}

val datasetBaseUrl = providers.gradleProperty("compareai.datasetBaseUrl").get()

android {
    namespace = "br.ufu.facom.compareai.data"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 26
        buildConfigField("String", "DATASET_BASE_URL", "\"$datasetBaseUrl\"")
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

/** Copia o dataset canônico para os assets, para o embarcado nunca divergir do publicado. */
abstract class CopyDatasetTask : DefaultTask() {
    @get:InputFile
    abstract val source: RegularFileProperty

    @get:InputDirectory
    abstract val images: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun copy() {
        val out = outputDirectory.get().asFile
        out.mkdirs()
        source.get().asFile.copyTo(out.resolve("categorias.json"), overwrite = true)
        images.get().asFile.copyRecursively(out.resolve("images"), overwrite = true)
    }
}

val copyDataset = tasks.register<CopyDatasetTask>("copyDataset") {
    source.set(rootProject.layout.projectDirectory.file("dataset/categorias.json"))
    images.set(rootProject.layout.projectDirectory.dir("dataset-images"))
    outputDirectory.set(layout.buildDirectory.dir("generated/datasetAssets"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(copyDataset, CopyDatasetTask::outputDirectory)
    }
}

tasks.withType<Test>().configureEach {
    systemProperty("compareai.dataset", rootProject.file("dataset/categorias.json").absolutePath)
}

dependencies {
    api(project(":domain"))
    implementation(libs.retrofit)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
