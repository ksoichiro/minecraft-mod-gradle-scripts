# minecraft-mod-gradle-scripts

Reusable Gradle scripts for multi-version Minecraft mod development with Architectury.

## Files

| File | Description |
|------|-------------|
| `multi-version-tasks.gradle` | Clean, build, test, run, and release tasks for all supported MC versions |
| `resource-validation.gradle` | JSON syntax validation and asset cross-reference checks (blockstate/model/texture) |
| `data-validation.gradle` | Data-pack cross-reference checks (tag entries, recipe references, 1.21.4+ client items coverage) |
| `prod-run.gradle` | Production-like environment runner for Fabric and NeoForge |
| `changelog-utils.gradle` | Shared changelog extraction helper (used by release scripts) |
| `version-utils.gradle` | Shared version-aware JAR ordering helper (used by release scripts) |
| `release-modrinth.gradle` | Release JARs to Modrinth |
| `release-curseforge.gradle` | Release JARs to CurseForge |
| `release-all.gradle` | `releaseAll` task (applied automatically by the release scripts) |
| `convert_nbt_1_21_to_1_20.py` | NBT structure converter from 1.21.1 to 1.20.1 format (see [README_NBT_CONVERSION.md](README_NBT_CONVERSION.md)) |

## Integration

### Option A: Composite Build (Plugin)

#### 1. Add as a Git submodule

```bash
git submodule add https://github.com/ksoichiro/minecraft-mod-gradle-scripts.git gradle/shared
```

#### 2. Include as a Composite Build in your `settings.gradle`

```groovy
includeBuild 'gradle/shared'
```

#### 3. Apply the plugin in your root `build.gradle`

```groovy
plugins {
    id 'com.github.ksoichiro.mcmod'
}

mcmod {
    // Shared properties
    archivesName = 'mymod'
    modVersion = '1.0.0'
    supportedVersions = ['1.20.1', '1.21.1', '1.21.2', '1.21.4']
    hotfixVersions = ['1.21.3': '1.21.2']
    fabricOnlyVersions = ['1.20.1']
    projectDisplayName = 'My Mod'

    // Feature toggles (defaults shown)
    multiVersion {
        enabled = true
    }
    resourceValidation {
        enabled = true
        // sharedResourceDirs = ['common/shared/src/main/resources']
        // entityIdFile = 'common/shared/src/main/java/.../ModEntityId.java'
        // itemIdFile = 'common/shared/src/main/java/.../ModItemId.java'
        // excludedEntities = ['gear_projectile']
    }
    prodRun {
        enabled = false
        // baseDir = "${rootDir}/run-prod"
    }
    releaseModrinth {
        enabled = false
        // projectId = 'yEsoyNev'
        // depArchitecturyId = 'lhGA9TYQ'
        // depFabricApiId = 'P7dR8mSH'
    }
    releaseCurseForge {
        enabled = false
        // projectId = '1414198'
        // Required by CurseForge (Environment version group). No default on purpose:
        // an incorrect guess would publish the mod tagged for the wrong side.
        // environments = ['Client']
    }
}
```

Any property not set in the `mcmod` block falls back to the corresponding value in `gradle.properties` (e.g., `supported_mc_versions`, `archives_name`).

---

### Option B: Script (Legacy)

### 1. Add as a Git submodule

```bash
git submodule add https://github.com/ksoichiro/minecraft-mod-gradle-scripts.git gradle/shared
```

### 2. Apply scripts in your root `build.gradle`

```groovy
// Submodule existence check
if (!file('gradle/shared/multi-version-tasks.gradle').exists()) {
    throw new GradleException(
        "Shared Gradle scripts not found. Run: git submodule update --init"
    )
}

// Multi-version build tasks
apply from: 'gradle/shared/multi-version-tasks.gradle'

// Resource validation
apply from: 'gradle/shared/resource-validation.gradle'

// Release tasks (optional)
apply from: 'gradle/shared/release-modrinth.gradle'
apply from: 'gradle/shared/release-curseforge.gradle'
```

For platform subprojects (fabric/neoforge):

```groovy
if (project.name in ['fabric', 'neoforge']) {
    apply from: "${rootDir}/gradle/shared/prod-run.gradle"
}
```

### 3. Configure `gradle.properties`

#### Required properties

```properties
# Comma-separated list of all supported Minecraft versions
supported_mc_versions=1.20.1,1.21.1,1.21.2,1.21.3,1.21.4

# Mod archive name (used as namespace for assets)
archives_name=mymod

# Mod version (used for JAR file naming in collectJars)
mod_version=1.0.0
```

#### Optional properties

```properties
# Project display name for Gradle task groups (defaults to project.name)
release_project_name=My Mod

# Hotfix versions that share modules with a base version (format: hotfix=base)
hotfix_mc_versions=1.21.3=1.21.2

# Versions that only support Fabric (no NeoForge)
# Used only as a fallback when a version's props file does not declare
# enabled_platforms (see below).
fabric_only_mc_versions=1.20.1

# Tasks disabled in the per-version builds of buildAll/build<VERSION>
# (comma-separated task names; names missing in a version are ignored).
# Useful for a GameTest run that Fabric API's configureTests wires into
# `check`, or sources jars that are never released.
build_skipped_tasks=runGameTest,sourcesJar,remapSourcesJar

# Base directory for production run files (default: ${rootDir}/run-prod)
prod_base_dir=${rootDir}/run-prod

# Directory for downloaded production runtime files only (Minecraft client,
# libraries, assets, loader installers). Default: ${prod_base_dir}/cache.
# Set the same absolute path in several checkouts to share downloads while
# ${prod_base_dir}/instances (mods and worlds) stays per checkout.
# Warm it from one checkout first: concurrent first-time downloads can race.
# prod_cache_dir=/absolute/path/to/prod-cache

# Make prodSmokeTest also fail on WARN/ERROR/FATAL server log lines that no
# ignore pattern matches (default: false). Noise caused by the smoke-test
# harness itself (offline mode banner, etc.) is always ignored.
prod_smoke_log_check=true

# Project ignore list for prod_smoke_log_check: one Java regex per line,
# matched anywhere in the log line. '#' comments and blank lines are skipped.
prod_smoke_log_ignore_file=${rootDir}/prod-smoke-log-ignore.txt

# Shared resource directories for validation (auto-detected if not set)
shared_resource_dirs=common/shared/src/main/resources,common/shared-1.21.1+/src/main/resources

# Entity/item ID files for translation validation
entity_id_file=common/shared/src/main/java/com/mymod/registry/ModEntityId.java
item_id_file=common/shared/src/main/java/com/mymod/registry/ModItemId.java

# Technical entities excluded from translation validation
excluded_entities=gear_projectile,time_arrow

# Versions to validate translations for (defaults to supported_mc_versions)
translation_versions=1.20.1,1.21.1,1.21.2,1.21.3

# Hotfix version mapping for translation validation (defaults to hotfix_mc_versions)
translation_hotfix_versions=1.21.3=1.21.2
```

#### Per-version platforms (`props/<version>.properties`)

Each version's properties file may declare which loaders it supports:

```properties
# Any combination of fabric, neoforge, forge
enabled_platforms=fabric,neoforge,forge
```

`collectJars`, `cleanAll`, and the `runClient<Loader><VERSION>` tasks use this list
to know which platform modules exist for a version, enabling **Forge** support
alongside Fabric/NeoForge. When a version's props file does not declare
`enabled_platforms`, the legacy `fabric_only_mc_versions` model is used as a
fallback (fabric, plus neoforge unless the version is fabric-only), so existing
projects are unaffected.

> GameTests (`gameTestAll`) cover Fabric/NeoForge only; Forge modules are skipped.

#### Release properties (for release-modrinth/curseforge)

```properties
# Modrinth project ID
modrinth_project_id=yEsoyNev

# CurseForge project ID
curseforge_project_id=1414198

# Architectury API dependency is auto-detected via architectury_api_version property.
# Default Modrinth dependency IDs (override if needed):
# modrinth_dep_architectury=lhGA9TYQ
# modrinth_dep_fabric_api=P7dR8mSH

# Also tag Fabric builds as Quilt-compatible on Modrinth/CurseForge (default: false)
release_quilt_compatible=true

# CurseForge Environment version group (comma-separated: Client, Server).
# Required — CurseForge rejects uploads without it (error 1021: "You must select at least
# one version from the environment group of versions"). No default on purpose: an incorrect
# guess would publish the mod tagged for the wrong side.
release_curseforge_environments=Client
```

API tokens are read from environment variables: `MODRINTH_TOKEN`, `CURSEFORGE_TOKEN`.

## Generated Tasks

### multi-version-tasks.gradle

- `clean<VERSION>` - Clean build outputs for a specific MC version
- `cleanAll` - Clean all release versions (deletes the `build/` directories of `common/<VERSION>` and `<platform>/<VERSION>` directly, without starting Gradle per version)
- `build<VERSION>` - Build for a specific MC version
- `buildAll` - Parallel build for all release versions
- `runClient<Loader><VERSION>` - Run client for a specific loader and version
- `testAll` - Run unit tests for all release versions
- `gameTestAll` - Run GameTests for all versions (with hotfix grouping)
- `checkAll` - Run full verification pipeline (clean, validate, build, test, gametest)
- `collectJars` - Collect release JARs into `build/release/`
- `release` - Full release pipeline (clean, build, collect)

### resource-validation.gradle

- `validateResources` - Check JSON syntax and blockstate/model/texture cross-references
- `validateTranslations` - Validate entity/item translation keys across versions

### prod-run.gradle

- `downloadMinecraft` - Download vanilla client, libraries, and assets
- `downloadFabricLoader` - Download Fabric Loader dependencies (Fabric only)
- `installNeoForge` - Install NeoForge via installer (NeoForge only)
- `setupProdMods` - Copy built mod and dependencies to instance
- `runProd` - Launch Minecraft in production-like environment
- `installFabricServerSmoke` / `installNeoForgeServerSmoke` - Install a headless dedicated-server runtime for `prodSmokeTest` (Fabric/NeoForge only; not supported for Forge)
- `prodSmokeTest` - Headless world-creation smoke test: boots a real dedicated server with the built mod and fails if it doesn't reach "Done (...)!" within 5 minutes. No display required. Uses `build/prod-smoke/<loader>-<version>/`, separate from `prod_base_dir`, so it never touches a manually-verified `runProd` instance. With `prod_smoke_log_check=true` it also fails on unexpected WARN/ERROR/FATAL lines in the server log

JARs are uploaded in ascending version order (newest last) so the latest version
becomes the platform's default/main file. A SemVer pre-release suffix on the mod
version (e.g. `mod_version=0.2.0-beta`) is honored: it sorts below the released
version and sets the release channel automatically — `-alpha*` → alpha, any other
suffix (`-beta`, `-rc`, `-pre`, ...) → beta, no suffix → release.

### release-modrinth.gradle

- `releaseModrinth` - Release all JARs in `build/release/` to Modrinth (or `-Pjar=filename.jar` for a single JAR)

### release-curseforge.gradle

- `releaseCurseForge` - Release all JARs in `build/release/` to CurseForge (or `-Pjar=filename.jar` for a single JAR)

### release-all.gradle

- `releaseAll` - Run `releaseModrinth` and `releaseCurseForge`, whichever are configured

This script is applied by `release-modrinth.gradle` and `release-curseforge.gradle`,
so there is no need to apply it yourself. If your `build.gradle` already registers
its own `releaseAll` task, remove it when updating the submodule. Otherwise the
build fails with a duplicate task error.

## Caveats

### Shared cross-version module directories

`buildAll` (and therefore `release`) builds each Minecraft version
concurrently in a **separate Gradle process**. Each process gets its own
`--project-cache-dir`, but that isolates only the `.gradle` cache — **not**
the per-subproject `build/` output directory.

If your project has a subproject whose directory is **shared across multiple
MC versions** (e.g. a `-base` module mapped to `<platform>/base`), concurrent
`clean build` processes will race on the same `build/` output and fail
intermittently with `Could not store compilation result`.

**Required mitigation (consumer side):** give such shared modules a
version-specific build directory in your root `build.gradle`:

```gradle
subprojects {
    if (project.name.endsWith('-base')) {
        layout.buildDirectory.set(
            file("${projectDir}/build/${project.property('target_mc_version')}"))
    }
}
```

Version-specific modules (`<platform>/<version>`, `common/<version>`) already
use per-version directories and need no change. `collectJars`/release tasks
read those version modules, not `-base`, so the relocation is safe.

## License

LGPL-3.0
