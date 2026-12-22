pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        // Mirrors of Maven Central / Google Maven. CI runners share IPs and can hit HTTP 429
        // on repo.maven.apache.org; these give Gradle healthy fallbacks before the origin.
        maven("https://maven-central.storage-download.googleapis.com/maven2/") {
            name = "MavenCentralGoogleMirror"
        }
        maven("https://repo.huaweicloud.com/repository/maven/") {
            name = "HuaweiCloudMirror"
        }
        maven("https://mirrors.cloud.tencent.com/nexus/repository/maven-public/") {
            name = "TencentCloudMirror"
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2/") {
            name = "MavenCentralGoogleMirror"
        }
        maven("https://repo.huaweicloud.com/repository/maven/") {
            name = "HuaweiCloudMirror"
        }
        maven("https://mirrors.cloud.tencent.com/nexus/repository/maven-public/") {
            name = "TencentCloudMirror"
        }
        mavenCentral()
    }
}

rootProject.name = "Kaveh"
include(":app")
