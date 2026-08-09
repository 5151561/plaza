pluginManagement {
    // The convention plugins that carry the Android configuration every module shares.
    includeBuild("build-logic")

    repositories {
        google {
            content {
                includeGroupByRegex("androidx.*")
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            content {
                includeGroupByRegex("androidx.*")
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
            }
        }
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "Plaza"

// The module below is still called `:bbs1`, and its applicationId is still `io.github.bbs1`. That is
// deliberate rather than forgotten: the *project* has a name now, but `io.github.plaza.*` is already
// the namespace of the two library modules, so moving the app onto it is a decision about how to
// partition that namespace — not a rename. Settle it before the first release tag; afterwards the
// applicationId cannot change without orphaning every install.

// The application: a multi-instance client for the bbs1org forum software, where the user adds sites
// by domain and the data comes from each site's JSON API plugin rather than from scraped HTML.
include(":bbs1")

// Compose theme and components with no knowledge of any particular forum. Kept as its own module so
// the compiler, not a review convention, is what stops site-specific types leaking into it.
//
// `:designsys` and `:core` below started life in the Nodyssey repository
// (https://github.com/5151561/nodyssey) and were copied here when the two apps split into separate
// repositories. There is no automatic sync: a fix that matters to both has to be applied on both
// sides by hand, and the two copies are free to diverge. That was the point of splitting — the
// alternative was a published artifact or a submodule, and neither was worth the friction for a
// dependency this stable. See README.md.
include(":designsys")

// The non-visual half of the same boundary: HTTP, the shared cookie/OkHttp plumbing, and the rich
// text AST. Everything a particular site knows about itself arrives as configuration rather than as
// a constant in here.
include(":core")
